package com.zenvu.app.shindozk.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.MediaStore
import android.view.Surface
import com.zenvu.app.shindozk.core.AudioEngine
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.ProjectStore
import com.zenvu.app.shindozk.gpu.GlSceneRenderer
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Exportador MP4 (H.264 + AAC) acelerado por GPU:
 * Renderiza cada quadro via OpenGL ES 3.0 (GlSceneRenderer) diretamente sobre a
 * Surface de entrada hardware do MediaCodec (`COLOR_FormatSurface`) usando EGL14
 * + `EGLExt.eglPresentationTimeANDROID`, garantindo paridade 1:1 com o preview.
 */
class VideoExporter {

    interface Callback {
        fun onProgress(percent: Int, status: String)
        fun onComplete(savedUri: Uri?, displayPath: String)
        fun onError(message: String)
    }

    @Volatile
    private var cancelled = false

    fun cancel() {
        cancelled = true
    }

    fun exportAsync(
        ctx: Context,
        audio: AudioEngine,
        cfgSnapshot: Config,
        customBg: Bitmap?,
        customCover: Bitmap?,
        maxDurationMs: Long,
        startMs: Long,
        cb: Callback
    ) {
        cancelled = false
        Thread({
            var outUri: Uri? = null
            var displayPath = ""
            var pfd: ParcelFileDescriptor? = null
            var tempFile: File? = null
            var muxer: MediaMuxer? = null
            var vCodec: MediaCodec? = null
            var inputSurface: Surface? = null
            var aExtractor: MediaExtractor? = null
            var aacTemp: File? = null
            var egl: EglInputSurface? = null
            var glRenderer: GlSceneRenderer? = null

            try {
                var w = cfgSnapshot.getExportWidth() and 1.inv()
                var h = cfgSnapshot.getExportHeight() and 1.inv()
                w = max(2, w)
                h = max(2, h)
                val fps = if (cfgSnapshot.exportFps == 60) 60 else 30
                val bitrate = if (cfgSnapshot.export1080p) {
                    if (fps == 60) 12_000_000 else 8_000_000
                } else {
                    if (fps == 60) 7_000_000 else 5_000_000
                }
                val durMs = when {
                    maxDurationMs > 0 -> maxDurationMs
                    audio.durationMs > 0 -> audio.durationMs
                    else -> 15_000L
                }
                val startOffset = max(0L, startMs)
                val fileName = "${ProjectStore.defaultName()}.mp4"

                // 1. Destino no MediaStore (Android 10+) ou arquivo externo no 8-9
                if (Build.VERSION.SDK_INT >= 29) {
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Zenvu")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                    val cr = ctx.contentResolver
                    outUri = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw Exception("Não foi possível criar o arquivo na Galeria.")
                    pfd = cr.openFileDescriptor(outUri, "rw")
                        ?: throw Exception("Não foi possível abrir o destino de vídeo.")
                    muxer = MediaMuxer(pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                    displayPath = "Movies/Zenvu/$fileName"
                } else {
                    val dir = File(ctx.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Zenvu")
                    if (!dir.exists()) dir.mkdirs()
                    tempFile = File(dir, fileName)
                    muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                    outUri = Uri.fromFile(tempFile)
                    displayPath = tempFile.absolutePath
                }

                // 2. Encoder H.264 com Surface OpenGL ES
                cb.onProgress(1, "Inicializando pipeline OpenGL ES 3.0…")
                val vFmt = MediaFormat.createVideoFormat("video/avc", w, h).apply {
                    setInteger(
                        MediaFormat.KEY_COLOR_FORMAT,
                        MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                    )
                    setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                    setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                    setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
                }

                vCodec = MediaCodec.createEncoderByType("video/avc")
                vCodec.configure(vFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                inputSurface = vCodec.createInputSurface()
                vCodec.start()

                egl = EglInputSurface(inputSurface).also { it.makeCurrent() }
                glRenderer = GlSceneRenderer().apply {
                    initGl()
                    resize(w, h)
                    exactVideoFrames = true
                }

                // 3. Áudio (cópia direta se AAC ou transcodificação para AAC)
                var hasAudioPassthrough = false
                var needsAudioTranscode = false
                var srcAudioTrackIdx = -1
                var srcAudioFmt: MediaFormat? = null
                if (!audio.isDemo && audio.sourceUri != null) {
                    try {
                        val ex = MediaExtractor()
                        ex.setDataSource(ctx, audio.sourceUri!!, null)
                        aExtractor = ex
                        for (i in 0 until ex.trackCount) {
                            val f = ex.getTrackFormat(i)
                            val m = f.getString(MediaFormat.KEY_MIME)
                            if (m != null && m.startsWith("audio/")) {
                                srcAudioTrackIdx = i
                                srcAudioFmt = f
                                if ("audio/mp4a-latm".equals(m, ignoreCase = true)) {
                                    hasAudioPassthrough = true
                                } else {
                                    needsAudioTranscode = true
                                }
                                break
                            }
                        }
                    } catch (_: Throwable) {
                        hasAudioPassthrough = false
                        needsAudioTranscode = false
                    }
                }

                if (needsAudioTranscode && srcAudioFmt != null && srcAudioTrackIdx >= 0 && audio.sourceUri != null) {
                    cb.onProgress(3, "Convertendo áudio para AAC…")
                    aacTemp = File(ctx.cacheDir, "zenvu_audio_${System.currentTimeMillis()}.m4a")
                    val ok = transcodeAudioToAac(ctx, audio.sourceUri!!, srcAudioTrackIdx, aacTemp, durMs, startOffset)
                    if (ok && aacTemp.exists() && aacTemp.length() > 100L) {
                        val aacExt = MediaExtractor()
                        aacExt.setDataSource(aacTemp.absolutePath)
                        for (i in 0 until aacExt.trackCount) {
                            val f = aacExt.getTrackFormat(i)
                            val m = f.getString(MediaFormat.KEY_MIME)
                            if ("audio/mp4a-latm".equals(m, ignoreCase = true)) {
                                aacExt.selectTrack(i)
                                srcAudioFmt = f
                                hasAudioPassthrough = true
                                try { aExtractor?.release() } catch (_: Throwable) {}
                                aExtractor = aacExt
                                break
                            }
                        }
                    }
                } else if (hasAudioPassthrough && aExtractor != null && srcAudioTrackIdx >= 0) {
                    aExtractor.selectTrack(srcAudioTrackIdx)
                }

                // 4. Loop de renderização GPU -> EGL -> MediaCodec
                val totalFrames = max(1, ceil((durMs / 1000.0) * fps).toInt())
                val dtSec = 1f / fps
                val vInfo = MediaCodec.BufferInfo()
                var muxVideoTrack = -1
                var muxAudioTrack = -1
                var muxerStarted = false

                fun drainEncoder(endOfStream: Boolean) {
                    if (endOfStream) {
                        vCodec.signalEndOfInputStream()
                    }
                    val deadline = System.currentTimeMillis() + if (endOfStream) 6000L else 0L
                    while (true) {
                        val outIdx = vCodec.dequeueOutputBuffer(vInfo, if (endOfStream) 10_000L else 2500L)
                        if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                            if (!endOfStream || System.currentTimeMillis() >= deadline) break
                        } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            if (muxerStarted) throw Exception("Formato de saída alterou após iniciar muxer.")
                            val activeMuxer = muxer!!
                            muxVideoTrack = activeMuxer.addTrack(vCodec.outputFormat)
                            if (hasAudioPassthrough && srcAudioFmt != null) {
                                try {
                                    muxAudioTrack = activeMuxer.addTrack(srcAudioFmt!!)
                                } catch (_: Throwable) {
                                    muxAudioTrack = -1
                                    hasAudioPassthrough = false
                                }
                            }
                            activeMuxer.start()
                            muxerStarted = true
                        } else if (outIdx >= 0) {
                            val buf = vCodec.getOutputBuffer(outIdx)
                            if (buf != null && (vInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && vInfo.size > 0) {
                                if (muxerStarted) {
                                    buf.position(vInfo.offset)
                                    buf.limit(vInfo.offset + vInfo.size)
                                    muxer!!.writeSampleData(muxVideoTrack, buf, vInfo)
                                }
                            }
                            vCodec.releaseOutputBuffer(outIdx, false)
                            if ((vInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }

                val perfStart = SystemClock.elapsedRealtime()
                for (frame in 0 until totalFrames) {
                    if (cancelled) break
                    val posUs = (frame * 1_000_000L) / fps
                    val posMs = startOffset + (posUs + 500L) / 1000L
                    glRenderer.renderFrame(
                        w = w,
                        h = h,
                        audio = audio,
                        cfg = cfgSnapshot,
                        customBg = customBg,
                        customCover = customCover,
                        posMs = posMs,
                        dtSec = dtSec,
                        isPlaying = true,
                        targetFbo = 0
                    )
                    egl.setPresentationTime(posUs * 1000L)
                    egl.swapBuffers()
                    drainEncoder(false)

                    if (frame % 4 == 0 || frame == totalFrames - 1) {
                        val pct = 5 + ((frame / totalFrames.toFloat()) * 85f).roundToInt()
                        val eta = if (frame > 15) {
                            val elapsed = SystemClock.elapsedRealtime() - perfStart
                            val remain = (elapsed / (frame + 1).toDouble() * (totalFrames - frame - 1)).toLong()
                            " · ~${ExportEstimator.formatDuration(remain)} restantes"
                        } else ""
                        cb.onProgress(pct, "Renderizando GPU ${frame + 1}/$totalFrames$eta")
                    }
                }

                if (!cancelled) {
                    val perfElapsed = SystemClock.elapsedRealtime() - perfStart
                    ExportEstimator.recordMeasured(ctx, perfElapsed, totalFrames, w, h)
                    drainEncoder(true)
                }

                // 5. Muxa áudio AAC sincronizado
                if (!cancelled && muxerStarted && hasAudioPassthrough && muxAudioTrack >= 0 && aExtractor != null) {
                    cb.onProgress(93, "Mixando áudio no MP4…")
                    val aBuf = ByteBuffer.allocate(256 * 1024)
                    val aInfo = MediaCodec.BufferInfo()
                    val audioStartUs = if (aacTemp != null) 0L else startOffset * 1000L
                    val maxUs = audioStartUs + durMs * 1000L
                    try {
                        aExtractor.seekTo(audioStartUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    } catch (_: Throwable) {
                    }
                    while (!cancelled) {
                        aBuf.clear()
                        val sz = aExtractor.readSampleData(aBuf, 0)
                        if (sz < 0) break
                        val pts = aExtractor.sampleTime
                        if (pts > maxUs) break
                        aInfo.offset = 0
                        aInfo.size = sz
                        aInfo.presentationTimeUs = max(0L, pts - audioStartUs)
                        aInfo.flags = aExtractor.sampleFlags
                        muxer.writeSampleData(muxAudioTrack, aBuf, aInfo)
                        aExtractor.advance()
                    }
                }

                if (muxerStarted) muxer.stop()
                muxer.release()
                muxer = null

                if (cancelled) {
                    cleanupOutput(ctx, outUri, tempFile)
                    aacTemp?.delete()
                    cb.onError("Exportação cancelada.")
                    return@Thread
                }

                if (Build.VERSION.SDK_INT >= 29 && outUri != null) {
                    val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                    ctx.contentResolver.update(outUri, done, null, null)
                }
                aacTemp?.delete()

                cb.onProgress(100, "Concluído!")
                cb.onComplete(outUri, displayPath)
            } catch (t: Throwable) {
                cleanupOutput(ctx, outUri, tempFile)
                cb.onError(t.message ?: "Erro inesperado ao exportar.")
            } finally {
                try { glRenderer?.releaseGl() } catch (_: Throwable) {}
                try { egl?.release() } catch (_: Throwable) {}
                try { vCodec?.stop() } catch (_: Throwable) {}
                try { vCodec?.release() } catch (_: Throwable) {}
                try { inputSurface?.release() } catch (_: Throwable) {}
                try { muxer?.release() } catch (_: Throwable) {}
                try { aExtractor?.release() } catch (_: Throwable) {}
                try { pfd?.close() } catch (_: Throwable) {}
                try { aacTemp?.delete() } catch (_: Throwable) {}
            }
        }, "zenvu-gl-exporter").start()
    }

    private fun cleanupOutput(ctx: Context, outUri: Uri?, tempFile: File?) {
        if (Build.VERSION.SDK_INT >= 29 && outUri != null) {
            try { ctx.contentResolver.delete(outUri, null, null) } catch (_: Throwable) {}
        } else if (tempFile != null) {
            try { tempFile.delete() } catch (_: Throwable) {}
        }
    }

    private fun transcodeAudioToAac(
        ctx: Context,
        srcUri: Uri,
        trackIdx: Int,
        dstFile: File,
        maxDurMs: Long,
        startMs: Long
    ): Boolean {
        var ext: MediaExtractor? = null
        var dec: MediaCodec? = null
        var enc: MediaCodec? = null
        var mux: MediaMuxer? = null
        return try {
            ext = MediaExtractor().apply {
                setDataSource(ctx, srcUri, null)
                selectTrack(trackIdx)
            }
            val inFmt = ext.getTrackFormat(trackIdx)
            val inMime = inFmt.getString(MediaFormat.KEY_MIME) ?: return false
            val sampleRate = if (inFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) inFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            var channels = if (inFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) inFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 2
            channels = min(2, max(1, channels))

            dec = MediaCodec.createDecoderByType(inMime).apply {
                configure(inFmt, null, null, 0)
                start()
            }

            val encFmt = MediaFormat.createAudioFormat("audio/mp4a-latm", sampleRate, channels).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }
            enc = MediaCodec.createEncoderByType("audio/mp4a-latm").apply {
                configure(encFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            mux = MediaMuxer(dstFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var outTrack = -1
            var muxStarted = false

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            var extDone = false
            var decDone = false
            var encDone = false
            val baseUs = max(0L, startMs) * 1000L
            val maxUs = baseUs + maxDurMs * 1000L
            if (baseUs > 0L) {
                try { ext.seekTo(baseUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC) } catch (_: Throwable) {}
            }
            val bytesPerSec = max(1, sampleRate * channels * 2)

            var pendingIdx = -1
            var pendingBuf: ByteBuffer? = null
            var pendingPts = 0L
            var pendingEos = false
            var needEncEos = false
            var encEosQueued = false

            while (!encDone && !cancelled) {
                if (!extDone) {
                    val inIdx = dec.dequeueInputBuffer(2000)
                    if (inIdx >= 0) {
                        val ib = dec.getInputBuffer(inIdx)
                        if (ib != null) {
                            val sz = ext.readSampleData(ib, 0)
                            val pts = ext.sampleTime
                            if (sz < 0 || pts > maxUs) {
                                dec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                extDone = true
                            } else {
                                dec.queueInputBuffer(inIdx, 0, sz, pts, 0)
                                ext.advance()
                            }
                        }
                    }
                }

                if (!decDone && pendingIdx < 0) {
                    val outIdx = dec.dequeueOutputBuffer(decInfo, 1000)
                    if (outIdx >= 0) {
                        pendingIdx = outIdx
                        pendingEos = (decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        pendingPts = decInfo.presentationTimeUs
                        pendingBuf = dec.getOutputBuffer(outIdx)
                        if (pendingBuf != null) {
                            pendingBuf.position(decInfo.offset)
                            pendingBuf.limit(decInfo.offset + decInfo.size)
                            if (!pendingBuf.hasRemaining()) {
                                dec.releaseOutputBuffer(pendingIdx, false)
                                pendingIdx = -1
                                pendingBuf = null
                                if (pendingEos) { decDone = true; needEncEos = true }
                            }
                        } else {
                            dec.releaseOutputBuffer(pendingIdx, false)
                            pendingIdx = -1
                            if (pendingEos) { decDone = true; needEncEos = true }
                        }
                    }
                }

                val pb = pendingBuf
                if (pb != null) {
                    val encIn = enc.dequeueInputBuffer(0)
                    if (encIn >= 0) {
                        val eb = enc.getInputBuffer(encIn)
                        if (eb != null) {
                            eb.clear()
                            val copy = min(eb.remaining(), pb.remaining())
                            val oldLim = pb.limit()
                            pb.limit(pb.position() + copy)
                            eb.put(pb)
                            pb.limit(oldLim)
                            val lastChunk = pendingEos && !pb.hasRemaining()
                            enc.queueInputBuffer(
                                encIn, 0, copy, max(0L, pendingPts - baseUs),
                                if (lastChunk) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                            )
                            if (lastChunk) encEosQueued = true
                            pendingPts += (copy * 1_000_000L) / bytesPerSec
                            if (!pb.hasRemaining()) {
                                dec.releaseOutputBuffer(pendingIdx, false)
                                pendingIdx = -1
                                pendingBuf = null
                                if (pendingEos) decDone = true
                            }
                        }
                    }
                }

                if (needEncEos && !encEosQueued) {
                    val encIn = enc.dequeueInputBuffer(0)
                    if (encIn >= 0) {
                        enc.queueInputBuffer(encIn, 0, 0, pendingPts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        encEosQueued = true
                    }
                }

                val eo = enc.dequeueOutputBuffer(encInfo, 2000)
                if (eo == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxStarted) {
                        outTrack = mux.addTrack(enc.outputFormat)
                        mux.start()
                        muxStarted = true
                    }
                } else if (eo >= 0) {
                    val ob = enc.getOutputBuffer(eo)
                    if (ob != null && (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                        encInfo.size > 0 && muxStarted
                    ) {
                        ob.position(encInfo.offset)
                        ob.limit(encInfo.offset + encInfo.size)
                        mux.writeSampleData(outTrack, ob, encInfo)
                    }
                    enc.releaseOutputBuffer(eo, false)
                    if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) encDone = true
                }
            }
            if (muxStarted) mux.stop()
            muxStarted
        } catch (_: Throwable) {
            false
        } finally {
            try { dec?.stop() } catch (_: Throwable) {}
            try { dec?.release() } catch (_: Throwable) {}
            try { enc?.stop() } catch (_: Throwable) {}
            try { enc?.release() } catch (_: Throwable) {}
            try { mux?.release() } catch (_: Throwable) {}
            try { ext?.release() } catch (_: Throwable) {}
        }
    }

    /** Contexto EGL14 + WindowSurface dedicado para renderização OpenGL ES 3.0 no MediaCodec. */
    private class EglInputSurface(surface: Surface) {
        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

        init {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) throw RuntimeException("EGL_NO_DISPLAY")
            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
                throw RuntimeException("eglInitialize failed")
            }

            val config = chooseConfig(withRecordable = true) ?: chooseConfig(withRecordable = false)
                ?: throw RuntimeException("No EGLConfig for OpenGL ES 3.0")

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
            eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT) throw RuntimeException("eglCreateContext ES3 failed")

            val surfAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config, surface, surfAttribs, 0)
            if (eglSurface == EGL14.EGL_NO_SURFACE) throw RuntimeException("eglCreateWindowSurface failed")
        }

        private fun chooseConfig(withRecordable: Boolean): EGLConfig? {
            val attribs = if (withRecordable) {
                intArrayOf(
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT or 0x0040,
                    0x3142, 1, // EGL_RECORDABLE_ANDROID
                    EGL14.EGL_NONE
                )
            } else {
                intArrayOf(
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_NONE
                )
            }
            val configs = arrayOfNulls<EGLConfig>(1)
            val num = IntArray(1)
            return if (EGL14.eglChooseConfig(eglDisplay, attribs, 0, configs, 0, 1, num, 0) && num[0] > 0) {
                configs[0]
            } else null
        }

        fun makeCurrent() {
            if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                throw RuntimeException("eglMakeCurrent failed")
            }
        }

        fun setPresentationTime(nsecs: Long) {
            EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, nsecs)
        }

        fun swapBuffers(): Boolean = EGL14.eglSwapBuffers(eglDisplay, eglSurface)

        fun release() {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                EGL14.eglTerminate(eglDisplay)
            }
            eglDisplay = EGL14.EGL_NO_DISPLAY
            eglContext = EGL14.EGL_NO_CONTEXT
            eglSurface = EGL14.EGL_NO_SURFACE
        }
    }
}
