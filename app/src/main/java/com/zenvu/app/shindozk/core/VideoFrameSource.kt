package com.zenvu.app.shindozk.core

import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.media.Image
import android.media.ImageReader
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import android.view.Surface
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Decodificador de quadros de vídeo de fundo via MediaCodec hardware.
 * Suporta leitura não bloqueante para o preview OpenGL ES e decodificação exata
 * quadro-a-quadro para exportação MP4.
 */
class VideoFrameSource {

    companion object {
        private const val BUCKET_US = 1_000_000L / 30L
        private const val PREVIEW_MAX_SIDE = 420
        private const val EXPORT_MAX_SIDE = 1920
        private const val SEEK_BACK_US = 500_000L
        private const val SEEK_AHEAD_US = 1_000_000L
    }

    private val lock = Any()
    private var extractor: MediaExtractor? = null
    private var codec: MediaCodec? = null
    private var reader: ImageReader? = null
    private var surface: Surface? = null
    private var path: String? = null
    private var videoWidth = 0
    private var videoHeight = 0
    private var outWidth = 0
    private var outHeight = 0
    private var rotation = 0
    private var openMaxSide = -1
    private var durationUs = 0L
    private var lastPtsUs = -1L
    private var inputDone = false
    private var eosReceived = false

    @Volatile
    private var requestUs = -1L

    @Volatile
    private var requestedPath: String? = null

    @Volatile
    private var loopRequested = true

    @Volatile
    private var latest: Bitmap? = null

    private var worker: Thread? = null
    private var lastDecodedTarget = -1L
    private var argbBuf: IntArray = IntArray(0)
    private val framePool = arrayOfNulls<Bitmap>(2)
    private var frameIndex = 0

    fun get(videoPath: String?, posMs: Long, blocking: Boolean, loop: Boolean): Bitmap? {
        if (videoPath.isNullOrEmpty()) return null
        val targetUs = (max(0L, posMs) * 1000L / BUCKET_US) * BUCKET_US

        if (blocking) {
            synchronized(lock) {
                if (!open(videoPath, EXPORT_MAX_SIDE)) return null
                var t = if (loop && durationUs > 0L) targetUs % durationUs else targetUs
                if (!loop && durationUs > 0L) t = min(t, durationUs - 1L)
                return decodeTo(t)
            }
        }
        requestedPath = videoPath
        loopRequested = loop
        requestUs = targetUs
        startWorker()
        return latest
    }

    private fun open(p: String, maxSide: Int): Boolean {
        if (p == path && codec != null && openMaxSide == maxSide) return true
        close()

        val ex = MediaExtractor()
        return try {
            ex.setDataSource(p)
            var track = -1
            var format: MediaFormat? = null
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("video/")) {
                    track = i
                    format = f
                    break
                }
            }
            if (track < 0 || format == null) {
                ex.release()
                return false
            }
            ex.selectTrack(track)
            videoWidth = max(2, format.getInteger(MediaFormat.KEY_WIDTH))
            videoHeight = max(2, format.getInteger(MediaFormat.KEY_HEIGHT))
            rotation = if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                format.getInteger(MediaFormat.KEY_ROTATION)
            } else 0
            durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            val scale = min(1f, maxSide / max(videoWidth, videoHeight).toFloat())
            outWidth = even(max(2, (videoWidth * scale).roundToInt()))
            outHeight = even(max(2, (videoHeight * scale).roundToInt()))
            argbBuf = IntArray(outWidth * outHeight)

            val ir = ImageReader.newInstance(videoWidth, videoHeight, ImageFormat.YUV_420_888, 4)
            val s = ir.surface
            val dec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME) ?: "video/avc")
            dec.configure(format, s, null, 0)
            dec.start()

            extractor = ex
            reader = ir
            surface = s
            codec = dec
            path = p
            lastPtsUs = -1L
            inputDone = false
            eosReceived = false
            lastDecodedTarget = -1L
            openMaxSide = maxSide
            true
        } catch (_: Throwable) {
            try { ex.release() } catch (_: Throwable) {}
            close()
            false
        }
    }

    private fun close() {
        try { codec?.stop() } catch (_: Throwable) {}
        try { codec?.release() } catch (_: Throwable) {}
        try { surface?.release() } catch (_: Throwable) {}
        try { reader?.close() } catch (_: Throwable) {}
        try { extractor?.release() } catch (_: Throwable) {}
        codec = null
        surface = null
        reader = null
        extractor = null
        path = null
        lastPtsUs = -1L
        inputDone = false
        eosReceived = false
        lastDecodedTarget = -1L
    }

    fun release() {
        worker?.let { w ->
            w.interrupt()
            try { w.join(120) } catch (_: InterruptedException) {}
        }
        worker = null
        synchronized(lock) { close() }
    }

    private fun decodeTo(targetUs: Long): Bitmap? {
        val dec = codec ?: return null
        val ex = extractor ?: return null

        if (lastPtsUs >= 0L) {
            val delta = targetUs - lastPtsUs
            if (delta < -SEEK_BACK_US || delta > SEEK_AHEAD_US) {
                seek(targetUs)
            } else if (delta <= 0L) {
                return latest
            }
        }

        val info = MediaCodec.BufferInfo()
        var idleSince = -1L
        while (!eosReceived) {
            var worked = false
            if (!inputDone) {
                val inIdx = dec.dequeueInputBuffer(2000)
                if (inIdx >= 0) {
                    val ib = dec.getInputBuffer(inIdx)
                    val size = if (ib == null) -1 else ex.readSampleData(ib, 0)
                    if (size < 0) {
                        dec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        dec.queueInputBuffer(inIdx, 0, size, ex.sampleTime, 0)
                        ex.advance()
                    }
                    worked = true
                }
            }

            val outIdx = dec.dequeueOutputBuffer(info, 2000)
            if (outIdx >= 0) {
                val eos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                dec.releaseOutputBuffer(outIdx, true)
                if (eos) eosReceived = true
                worked = true
            } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                worked = true
            }

            if (drainImages()) worked = true
            if (lastPtsUs >= targetUs) return latest

            if (!worked) {
                val now = SystemClock.elapsedRealtime()
                if (idleSince < 0L) idleSince = now
                else if (now - idleSince > 2000L) return latest
            } else {
                idleSince = -1L
            }
        }
        return latest
    }

    private fun drainImages(): Boolean {
        val r = reader ?: return false
        var got = false
        while (true) {
            val img = r.acquireLatestImage() ?: break
            try {
                val pts = img.timestamp / 1000L
                if (lastPtsUs < 0L || pts >= lastPtsUs) {
                    lastPtsUs = pts
                    latest = convert(img)
                    got = true
                }
            } finally {
                img.close()
            }
        }
        return got
    }

    private fun seek(us: Long) {
        try {
            extractor?.seekTo(max(0L, us), MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            codec?.flush()
        } catch (_: Throwable) {
        }
        inputDone = false
        eosReceived = false
        lastPtsUs = -1L
        val r = reader ?: return
        while (true) {
            val img = r.acquireLatestImage() ?: break
            img.close()
        }
    }

    private fun convert(img: Image): Bitmap? {
        return try {
            val planes = img.planes
            val yb = planes[0].buffer
            val ub = planes[1].buffer
            val vb = planes[2].buffer
            val yRow = planes[0].rowStride
            val yPix = planes[0].pixelStride
            val uRow = planes[1].rowStride
            val uPix = planes[1].pixelStride
            val vRow = planes[2].rowStride
            val vPix = planes[2].pixelStride
            val sw = img.width
            val sh = img.height
            val ow = outWidth
            val oh = outHeight
            val argb = argbBuf

            for (y in 0 until oh) {
                val sy = (y.toLong() * sh / oh).toInt()
                val rowOut = y * ow
                for (x in 0 until ow) {
                    val sx = (x.toLong() * sw / ow).toInt()
                    val yy = yb.get(sy * yRow + sx * yPix).toInt() and 0xFF
                    val uu = ub.get((sy shr 1) * uRow + (sx shr 1) * uPix).toInt() and 0xFF
                    val vv = vb.get((sy shr 1) * vRow + (sx shr 1) * vPix).toInt() and 0xFF
                    val r = clamp((298 * (yy - 16) + 409 * (vv - 128) + 128) shr 8)
                    val g = clamp((298 * (yy - 16) - 100 * (uu - 128) - 208 * (vv - 128) + 128) shr 8)
                    val b = clamp((298 * (yy - 16) + 516 * (uu - 128) + 128) shr 8)
                    argb[rowOut + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }

            frameIndex = (frameIndex + 1) and 1
            var bmp = framePool[frameIndex]
            if (bmp == null || bmp.width != ow || bmp.height != oh) {
                bmp = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888)
                framePool[frameIndex] = bmp
            }
            bmp.setPixels(argb, 0, ow, 0, 0, ow, oh)

            if (rotation != 0) {
                val m = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(bmp, 0, 0, ow, oh, m, true)
                if (rotated != bmp) framePool[frameIndex] = rotated
                bmp = rotated
            }
            bmp
        } catch (_: Throwable) {
            latest
        }
    }

    private fun startWorker() {
        if (worker != null) return
        worker = Thread({
            while (!Thread.currentThread().isInterrupted) {
                val req = requestUs
                val p = requestedPath
                if (req < 0L || p == null) {
                    try { Thread.sleep(16) } catch (_: InterruptedException) { return@Thread }
                    continue
                }
                if (req == lastDecodedTarget) {
                    try { Thread.sleep(8) } catch (_: InterruptedException) { return@Thread }
                    continue
                }
                try {
                    synchronized(lock) {
                        if (!open(p, PREVIEW_MAX_SIDE)) return@synchronized
                        var target = if (loopRequested && durationUs > 0L) req % durationUs else req
                        if (!loopRequested && durationUs > 0L) target = min(target, durationUs - 1L)
                        decodeTo(target)
                        lastDecodedTarget = req
                    }
                } catch (_: Throwable) {
                }
            }
        }, "zenvu-video-bg").apply {
            isDaemon = true
            start()
        }
    }

    private fun even(v: Int): Int = v - (v and 1)
    private fun clamp(v: Int): Int = if (v < 0) 0 else if (v > 255) 255 else v
}
