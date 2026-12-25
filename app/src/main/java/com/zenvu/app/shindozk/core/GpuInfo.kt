package com.zenvu.app.shindozk.core

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import java.util.Locale

/**
 * Identifica a GPU do aparelho via contexto EGL/OpenGL ES 3.0 offscreen para
 * exibir no estúdio e calibrar as estimativas de tempo de exportação.
 */
object GpuInfo {

    @Volatile
    private var rendererCache: String? = null

    @Volatile
    private var vendorCache: String? = null

    @Synchronized
    fun renderer(): String {
        if (rendererCache == null) query()
        return rendererCache ?: ""
    }

    @Synchronized
    fun vendor(): String {
        if (rendererCache == null) query()
        return vendorCache ?: ""
    }

    fun performanceFactor(): Float {
        val r = renderer().lowercase(Locale.US)
        return when {
            r.contains("adreno 8") || r.contains("adreno 7") -> 0.78f
            r.contains("adreno 6") -> 0.92f
            r.contains("adreno 5") -> 1.15f
            r.contains("immortalis") -> 0.78f
            r.contains("mali-g8") || r.contains("mali-g7") -> 0.86f
            r.contains("mali-g6") -> 0.98f
            r.contains("mali-g5") || r.contains("mali-t") -> 1.20f
            r.contains("xclipse") -> 0.92f
            r.contains("powervr") -> 1.25f
            r.contains("swiftshader") || r.contains("software") -> 2.15f
            else -> {
                val cores = Runtime.getRuntime().availableProcessors()
                when {
                    cores >= 8 -> 0.92f
                    cores >= 6 -> 1.02f
                    cores >= 4 -> 1.20f
                    else -> 1.40f
                }
            }
        }
    }

    private fun query() {
        var rVal = ""
        var vVal = ""
        var display: EGLDisplay? = null
        var context: EGLContext? = null
        var surface: EGLSurface? = null
        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display != null && display != EGL14.EGL_NO_DISPLAY) {
                val version = IntArray(2)
                if (EGL14.eglInitialize(display, version, 0, version, 1)) {
                    val attribs = intArrayOf(
                        EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                        EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                        EGL14.EGL_RED_SIZE, 8,
                        EGL14.EGL_GREEN_SIZE, 8,
                        EGL14.EGL_BLUE_SIZE, 8,
                        EGL14.EGL_NONE
                    )
                    val configs = arrayOfNulls<EGLConfig>(1)
                    val num = IntArray(1)
                    if (EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, num, 0) && num[0] > 0) {
                        val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
                        context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
                        if (context == null || context == EGL14.EGL_NO_CONTEXT) {
                            val fallbackCtx = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
                            context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, fallbackCtx, 0)
                        }
                        if (context != null && context != EGL14.EGL_NO_CONTEXT) {
                            val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
                            surface = EGL14.eglCreatePbufferSurface(display, configs[0], surfAttribs, 0)
                            if (surface != null && surface != EGL14.EGL_NO_SURFACE) {
                                if (EGL14.eglMakeCurrent(display, surface, surface, context)) {
                                    rVal = GLES30.glGetString(GLES30.GL_RENDERER)?.trim().orEmpty()
                                    vVal = GLES30.glGetString(GLES30.GL_VENDOR)?.trim().orEmpty()
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Throwable) {
        } finally {
            try {
                if (display != null && display != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    if (surface != null && surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                    if (context != null && context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                    EGL14.eglTerminate(display)
                }
            } catch (_: Throwable) {
            }
        }
        rendererCache = rVal
        vendorCache = vVal
    }
}
