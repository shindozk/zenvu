package com.zenvu.app.shindozk.gpu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.os.SystemClock
import android.view.TextureView
import com.zenvu.app.shindozk.core.AudioEngine
import com.zenvu.app.shindozk.data.Config
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Superfície OpenGL ES 3.0 baseada em TextureView + EGL14 para o preview estilo CapCut.
 * O uso de TextureView evita conflitos de BLASTBufferQueue durante animações de redimensionamento
 * do Compose (ex.: abertura/fechamento do inspetor ou arraste da timeline) e respeita recorte
 * de cantos arredondados sem punch-through.
 */
class GlPreviewView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {

    interface PlaybackPositionProvider {
        fun getPlaybackPositionMs(): Long
        fun isPlayingNow(): Boolean
    }

    @Volatile var audioEngine: AudioEngine? = null
    @Volatile var configSnapshot: Config = Config()
    @Volatile var customBg: Bitmap? = null
    @Volatile var customCover: Bitmap? = null
    @Volatile var positionProvider: PlaybackPositionProvider? = null
    @Volatile var previewScale: Float = 1.0f
    @Volatile var maxFps: Int = 60

    private val queue = ConcurrentLinkedQueue<() -> Unit>()
    private val threadLock = Object()
    private var renderThread: RenderThread? = null

    @Volatile private var surfW: Int = 0
    @Volatile private var surfH: Int = 0
    @Volatile private var sizeDirty: Boolean = false
    @Volatile private var sceneRef: GlSceneRenderer? = null

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun resetSceneState() {
        queue.add {
            sceneRef?.resetState()
        }
    }

    fun releaseResources() {
        queue.add {
            sceneRef?.releaseGl()
        }
    }

    fun captureSnapshot(): Bitmap? {
        val thread = renderThread ?: return null
        if (!thread.isRunning || surfW <= 0 || surfH <= 0) return null
        val latch = CountDownLatch(1)
        var out: Bitmap? = null
        queue.add {
            try {
                val scene = sceneRef
                val audio = audioEngine
                val w = surfW
                val h = surfH
                if (scene != null && audio != null && w > 0 && h > 0) {
                    val posMs = positionProvider?.getPlaybackPositionMs() ?: 0L
                    val playing = positionProvider?.isPlayingNow() ?: false
                    scene.renderFrame(
                        w = w,
                        h = h,
                        audio = audio,
                        cfg = configSnapshot,
                        customBg = customBg,
                        customCover = customCover,
                        posMs = posMs,
                        dtSec = 1f / 60f,
                        isPlaying = playing,
                        targetFbo = 0,
                        screenW = w,
                        screenH = h
                    )
                    out = scene.captureRgbBitmap(w, h)
                }
            } finally {
                latch.countDown()
            }
        }
        try {
            latch.await(350, TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
        }
        return out
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        synchronized(threadLock) {
            surfW = max(2, width)
            surfH = max(2, height)
            sizeDirty = true
            stopThreadLocked()
            renderThread = RenderThread(surface).also { it.start() }
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        surfW = max(2, width)
        surfH = max(2, height)
        sizeDirty = true
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        synchronized(threadLock) {
            stopThreadLocked()
        }
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        // Atualização de frame consumida pelo Compose/HWUI
    }

    private fun stopThreadLocked() {
        val t = renderThread ?: return
        t.requestStop()
        renderThread = null
        try {
            t.join(500)
        } catch (_: InterruptedException) {
        }
    }

    private inner class RenderThread(private val surfaceTexture: SurfaceTexture) : Thread("zenvu-gl-preview") {
        @Volatile var isRunning = true
        @Volatile private var stopRequested = false

        private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        private val scene = GlSceneRenderer()

        fun requestStop() {
            stopRequested = true
            isRunning = false
            interrupt()
        }

        override fun run() {
            if (!initEgl()) {
                isRunning = false
                releaseEgl()
                return
            }
            sceneRef = scene
            scene.initGl()
            var curW = surfW
            var curH = surfH
            sizeDirty = false
            var lastFrameNs = SystemClock.elapsedRealtimeNanos()

            try {
                while (!stopRequested) {
                    while (true) {
                        val task = queue.poll() ?: break
                        try {
                            task()
                        } catch (_: Throwable) {
                        }
                    }

                    val targetW = surfW
                    val targetH = surfH
                    if (targetW <= 0 || targetH <= 0) {
                        sleepQuiet(16)
                        continue
                    }

                    if (sizeDirty || targetW != curW || targetH != curH) {
                        curW = targetW
                        curH = targetH
                        sizeDirty = false
                    }

                    val targetFps = if (maxFps <= 30) 30 else 60
                    val minFrameSec = if (targetFps <= 30) 0.032f else 0.0155f
                    val nowNs = SystemClock.elapsedRealtimeNanos()
                    val dtSec = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.08f)
                    if (dtSec < minFrameSec) {
                        val waitMs = ((minFrameSec - dtSec) * 1000f).roundToInt().toLong()
                        if (waitMs in 1..30) sleepQuiet(waitMs)
                    }
                    if (stopRequested) break

                    val frameNow = SystemClock.elapsedRealtimeNanos()
                    val frameDt = ((frameNow - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.08f)
                    lastFrameNs = frameNow

                    val audio = audioEngine
                    if (audio != null) {
                        val scale = previewScale.coerceIn(0.45f, 1.0f)
                        val rw = max(120, (curW * scale).roundToInt() and 1.inv())
                        val rh = max(120, (curH * scale).roundToInt() and 1.inv())
                        val posMs = positionProvider?.getPlaybackPositionMs() ?: 0L
                        val playing = positionProvider?.isPlayingNow() ?: false

                        scene.renderFrame(
                            w = rw,
                            h = rh,
                            audio = audio,
                            cfg = configSnapshot,
                            customBg = customBg,
                            customCover = customCover,
                            posMs = posMs,
                            dtSec = frameDt,
                            isPlaying = playing,
                            targetFbo = 0,
                            screenW = curW,
                            screenH = curH
                        )
                        if (!EGL14.eglSwapBuffers(display, eglSurface)) {
                            val err = EGL14.eglGetError()
                            if (err == EGL14.EGL_CONTEXT_LOST) break
                        }
                    } else {
                        sleepQuiet(16)
                    }
                }
            } finally {
                isRunning = false
                sceneRef = null
                try {
                    scene.releaseGl()
                } catch (_: Throwable) {
                }
                releaseEgl()
            }
        }

        private fun sleepQuiet(ms: Long) {
            try {
                sleep(ms)
            } catch (_: InterruptedException) {
            }
        }

        private fun initEgl(): Boolean {
            return try {
                display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
                if (display == EGL14.EGL_NO_DISPLAY) return false
                val vers = IntArray(2)
                if (!EGL14.eglInitialize(display, vers, 0, vers, 1)) return false

                val cfgAttribs = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_NONE
                )
                val configs = arrayOfNulls<EGLConfig>(1)
                val num = IntArray(1)
                if (!EGL14.eglChooseConfig(display, cfgAttribs, 0, configs, 0, 1, num, 0) || num[0] <= 0) {
                    return false
                }
                val cfg = configs[0] ?: return false

                val ctxAttribs3 = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
                eglContext = EGL14.eglCreateContext(display, cfg, EGL14.EGL_NO_CONTEXT, ctxAttribs3, 0)
                if (eglContext == EGL14.EGL_NO_CONTEXT) {
                    val ctxAttribs2 = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
                    eglContext = EGL14.eglCreateContext(display, cfg, EGL14.EGL_NO_CONTEXT, ctxAttribs2, 0)
                }
                if (eglContext == EGL14.EGL_NO_CONTEXT) return false

                val surfAttribs = intArrayOf(EGL14.EGL_NONE)
                eglSurface = EGL14.eglCreateWindowSurface(display, cfg, surfaceTexture, surfAttribs, 0)
                if (eglSurface == EGL14.EGL_NO_SURFACE) return false

                EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)
            } catch (_: Throwable) {
                false
            }
        }

        private fun releaseEgl() {
            try {
                if (display != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, eglSurface)
                    if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, eglContext)
                    EGL14.eglTerminate(display)
                }
            } catch (_: Throwable) {
            } finally {
                eglSurface = EGL14.EGL_NO_SURFACE
                eglContext = EGL14.EGL_NO_CONTEXT
                display = EGL14.EGL_NO_DISPLAY
            }
        }
    }
}
