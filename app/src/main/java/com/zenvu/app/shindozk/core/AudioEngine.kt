package com.zenvu.app.shindozk.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Motor de análise espectral offline (sem necessidade de RECORD_AUDIO).
 * Decodifica áudio via MediaExtractor + MediaCodec e calcula FFT 1024 pontos a 30fps,
 * garantindo sincronia exata entre o preview OpenGL ES 3.0 e a exportação MP4.
 * Inclui o sintetizador Beat Demo a 124 BPM para experimentação instantânea.
 */
class AudioEngine {

    companion object {
        const val BINS = 48
        const val WAVE_PTS = 32
        const val FRAME_RATE = 30
        const val TIMELINE_PEAKS = 240
        const val DEMO_DURATION_MS = 64_000L
        private const val FFT_SIZE = 1024
        private const val MAX_DURATION_MS = 12 * 60 * 1000
        private const val DEMO_BPM = 124f

        private val HANN = FloatArray(FFT_SIZE)
        private val COS_TABLE = FloatArray(FFT_SIZE / 2)
        private val SIN_TABLE = FloatArray(FFT_SIZE / 2)
        private val BIT_REV = IntArray(FFT_SIZE)

        init {
            for (i in 0 until FFT_SIZE) {
                HANN[i] = 0.5f * (1f - cos(2.0 * PI * i / (FFT_SIZE - 1)).toFloat())
                var rev = 0
                var x = i
                for (b in 0 until 10) {
                    rev = (rev shl 1) or (x and 1)
                    x = x shr 1
                }
                BIT_REV[i] = rev
            }
            for (i in 0 until FFT_SIZE / 2) {
                val ang = -2.0 * PI * i / FFT_SIZE
                COS_TABLE[i] = cos(ang).toFloat()
                SIN_TABLE[i] = sin(ang).toFloat()
            }
        }

        private fun fft(re: FloatArray, im: FloatArray) {
            for (i in 0 until FFT_SIZE) {
                val j = BIT_REV[i]
                if (j > i) {
                    val tr = re[i]; re[i] = re[j]; re[j] = tr
                    val ti = im[i]; im[i] = im[j]; im[j] = ti
                }
            }
            var len = 2
            while (len <= FFT_SIZE) {
                val half = len shr 1
                val step = FFT_SIZE / len
                var i = 0
                while (i < FFT_SIZE) {
                    for (k in 0 until half) {
                        val tw = k * step
                        val wr = COS_TABLE[tw]
                        val wi = SIN_TABLE[tw]
                        val even = i + k
                        val odd = even + half
                        val xr = re[odd] * wr - im[odd] * wi
                        val xi = re[odd] * wi + im[odd] * wr
                        re[odd] = re[even] - xr
                        im[odd] = im[even] - xi
                        re[even] += xr
                        im[even] += xi
                    }
                    i += len
                }
                len = len shl 1
            }
        }

        private fun queryDisplayName(ctx: Context, uri: Uri): String {
            try {
                ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val n = c.getString(0)?.trim()
                        if (!n.isNullOrEmpty()) return n
                    }
                }
            } catch (_: Throwable) {
            }
            val p = uri.lastPathSegment
            if (!p.isNullOrEmpty()) {
                val slash = p.lastIndexOf('/')
                return if (slash >= 0) p.substring(slash + 1) else p
            }
            return "Minha Faixa"
        }
    }

    interface Callback {
        fun onMetadataReady(title: String, artist: String, durationMs: Long, albumArt: Bitmap?)
        fun onTimelineUpdated(peaks: FloatArray)
        fun onAnalysisProgress(progress: Float)
        fun onAnalysisDone()
    }

    @Volatile var title: String = "Sem áudio"
    @Volatile var artist: String = ""
    @Volatile var durationMs: Long = 0L
    @Volatile var albumArt: Bitmap? = null
    @Volatile var sourceUri: Uri? = null
    @Volatile var isDemo: Boolean = false
    @Volatile var analyzing: Boolean = false
    @Volatile var analysisComplete: Boolean = false
    @Volatile var analysisProgress: Float = 0f

    private var fftFrames: ByteArray? = null
    private var waveFrames: ByteArray? = null
    @Volatile private var analyzedFrames = 0
    private var maxFrames = 0
    private val timelinePeaks = FloatArray(TIMELINE_PEAKS)

    @Volatile private var cancelFlag = false
    private var decodeThread: Thread? = null
    private val lock = Any()

    @Volatile private var demoPlaying = false
    @Volatile private var demoStartNs = 0L
    @Volatile private var demoPausedPosMs = 0L
    private var demoAudioThread: Thread? = null
    private var demoTrack: AudioTrack? = null

    fun getTimelinePeaks(): FloatArray = synchronized(lock) { timelinePeaks.clone() }

    fun stopAnalysis() {
        cancelFlag = true
        try { decodeThread?.interrupt() } catch (_: Throwable) {}
        decodeThread = null
        analyzing = false
    }

    fun loadUri(ctx: Context, uri: Uri, cb: Callback?) {
        stopDemo()
        stopAnalysis()
        cancelFlag = false
        isDemo = false
        sourceUri = uri
        analysisComplete = false
        analysisProgress = 0f
        analyzedFrames = 0
        analyzing = true

        decodeThread = Thread({
            var metaTitle = queryDisplayName(ctx, uri)
            var metaArtist = ""
            var dur = 0L
            var art: Bitmap? = null

            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(ctx, uri)
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotEmpty() }?.let { metaTitle = it }
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()?.takeIf { it.isNotEmpty() }?.let { metaArtist = it }
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { dur = it }
                val pic = mmr.embeddedPicture
                if (pic != null && pic.isNotEmpty()) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(pic, 0, pic.size, opts)
                    var sample = 1
                    while (max(opts.outWidth, opts.outHeight) / sample > 720) sample *= 2
                    opts.inJustDecodeBounds = false
                    opts.inSampleSize = sample
                    art = BitmapFactory.decodeByteArray(pic, 0, pic.size, opts)
                }
            } catch (_: Throwable) {
            } finally {
                try { mmr.release() } catch (_: Throwable) {}
            }

            if (metaTitle.contains('.')) {
                val dot = metaTitle.lastIndexOf('.')
                if (dot > 0) metaTitle = metaTitle.substring(0, dot)
            }
            if (metaTitle.isEmpty()) metaTitle = "Minha Faixa"

            title = metaTitle
            artist = metaArtist
            durationMs = dur
            albumArt = art

            val capDur = min(max(dur, 1000L), MAX_DURATION_MS.toLong()).toInt()
            synchronized(lock) {
                maxFrames = max(30, (capDur * FRAME_RATE) / 1000 + 30)
                fftFrames = ByteArray(maxFrames * BINS)
                waveFrames = ByteArray(maxFrames * WAVE_PTS)
                timelinePeaks.fill(0f)
            }

            cb?.onMetadataReady(title, artist, durationMs, albumArt)
            if (cancelFlag) return@Thread

            decodeAndAnalyze(ctx, uri, cb)
        }, "zenvu-audio-analyzer").apply { start() }
    }

    private fun decodeAndAnalyze(ctx: Context, uri: Uri, cb: Callback?) {
        var extractor: MediaExtractor? = null
        var codec: MediaCodec? = null
        try {
            extractor = MediaExtractor().apply { setDataSource(ctx, uri, null) }
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) {
                analyzing = false
                cb?.onAnalysisDone()
                return
            }

            extractor.selectTrack(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: "audio/mpeg"
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 2
            if (durationMs <= 0L && format.containsKey(MediaFormat.KEY_DURATION)) {
                durationMs = format.getLong(MediaFormat.KEY_DURATION) / 1000L
            }

            val capDur = min(max(durationMs, 1000L), MAX_DURATION_MS.toLong()).toInt()
            val targetFrames = max(30, (capDur * FRAME_RATE) / 1000 + 30)
            if (targetFrames != maxFrames) {
                synchronized(lock) {
                    maxFrames = targetFrames
                    fftFrames = ByteArray(maxFrames * BINS)
                    waveFrames = ByteArray(maxFrames * WAVE_PTS)
                }
            }

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val binStart = IntArray(BINS)
            val binEnd = IntArray(BINS)
            val fMin = 34f
            val fMax = min(14000f, sampleRate * 0.48f)
            for (b in 0 until BINS) {
                val t0 = b / BINS.toFloat()
                val t1 = (b + 1) / BINS.toFloat()
                val freq0 = fMin * (fMax / fMin).pow(t0)
                val freq1 = fMin * (fMax / fMin).pow(t1)
                val i0 = max(1, min(FFT_SIZE / 2 - 1, (freq0 * FFT_SIZE / sampleRate).roundToInt()))
                val i1 = max(i0 + 1, min(FFT_SIZE / 2, (freq1 * FFT_SIZE / sampleRate).roundToInt() + 1))
                binStart[b] = i0
                binEnd[b] = i1
            }

            var samplesPerFrame = max(256, sampleRate / FRAME_RATE)
            val ring = FloatArray(FFT_SIZE)
            var ringPos = 0
            var sinceLastFrame = 0
            var frameIdx = 0
            var lastNotifyFrame = 0
            val re = FloatArray(FFT_SIZE)
            val im = FloatArray(FFT_SIZE)
            val mag = FloatArray(FFT_SIZE / 2)

            var inputDone = false
            var outputDone = false
            val info = MediaCodec.BufferInfo()
            var isFloatPcm = Build.VERSION.SDK_INT >= 24 &&
                format.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                format.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT

            while (!outputDone && !cancelFlag && frameIdx < maxFrames) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sz = extractor.readSampleData(inBuf, 0)
                            if (sz < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 5000)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val of = codec.outputFormat
                    if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sampleRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    if (Build.VERSION.SDK_INT >= 24 && of.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        isFloatPcm = of.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                    }
                    samplesPerFrame = max(256, sampleRate / FRAME_RATE)
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        outBuf.order(java.nio.ByteOrder.LITTLE_ENDIAN)

                        val bytesPerSample = if (isFloatPcm) 4 else 2
                        val frameBytes = bytesPerSample * max(1, channels)
                        val sampleCount = info.size / frameBytes

                        for (s in 0 until sampleCount) {
                            if (frameIdx >= maxFrames) break
                            var mono = 0f
                            if (isFloatPcm) {
                                for (ch in 0 until channels) mono += outBuf.getFloat()
                            } else {
                                for (ch in 0 until channels) mono += outBuf.getShort() / 32768f
                            }
                            mono /= max(1, channels)

                            ring[ringPos] = mono
                            ringPos = (ringPos + 1) and (FFT_SIZE - 1)
                            sinceLastFrame++

                            if (sinceLastFrame >= samplesPerFrame) {
                                sinceLastFrame = 0
                                computeFrame(ring, ringPos, re, im, mag, binStart, binEnd, frameIdx)
                                frameIdx++
                                if (frameIdx - lastNotifyFrame >= 90) {
                                    lastNotifyFrame = frameIdx
                                    analyzedFrames = frameIdx
                                    analysisProgress = min(1f, frameIdx / max(1, maxFrames - 30).toFloat())
                                    cb?.onAnalysisProgress(analysisProgress)
                                    cb?.onTimelineUpdated(getTimelinePeaks())
                                }
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }

            synchronized(lock) {
                analyzedFrames = frameIdx
                var peakMax = 0.001f
                for (v in timelinePeaks) if (v > peakMax) peakMax = v
                for (i in 0 until TIMELINE_PEAKS) {
                    timelinePeaks[i] = min(1f, timelinePeaks[i] / peakMax)
                }
            }
            analysisProgress = 1f
            analysisComplete = true
            if (!cancelFlag) {
                cb?.onTimelineUpdated(getTimelinePeaks())
                cb?.onAnalysisProgress(1f)
                cb?.onAnalysisDone()
            }
        } catch (_: Throwable) {
            analysisComplete = false
            if (!cancelFlag) cb?.onAnalysisDone()
        } finally {
            analyzing = false
            try { codec?.stop() } catch (_: Throwable) {}
            try { codec?.release() } catch (_: Throwable) {}
            try { extractor?.release() } catch (_: Throwable) {}
        }
    }

    private fun computeFrame(
        ring: FloatArray,
        ringPos: Int,
        re: FloatArray,
        im: FloatArray,
        mag: FloatArray,
        binStart: IntArray,
        binEnd: IntArray,
        frameIdx: Int
    ) {
        var peak = 0f
        for (i in 0 until FFT_SIZE) {
            val sample = ring[(ringPos + i) and (FFT_SIZE - 1)]
            re[i] = sample * HANN[i]
            im[i] = 0f
            val absVal = abs(sample)
            if (absVal > peak) peak = absVal
        }
        fft(re, im)
        for (i in 0 until FFT_SIZE / 2) {
            mag[i] = sqrt(re[i] * re[i] + im[i] * im[i]) / (FFT_SIZE * 0.25f)
        }

        val fftOff = frameIdx * BINS
        val waveOff = frameIdx * WAVE_PTS
        synchronized(lock) {
            val ff = fftFrames ?: return
            val wf = waveFrames ?: return
            if (fftOff + BINS > ff.size) return

            for (b in 0 until BINS) {
                var sum = 0f
                val s0 = binStart[b]
                val s1 = binEnd[b]
                var maxB = 0f
                for (i in s0 until s1) {
                    val v = mag[i]
                    sum += v
                    if (v > maxB) maxB = v
                }
                val avg = if (s1 > s0) sum / (s1 - s0) else 0f
                var valF = avg * 0.45f + maxB * 0.55f
                val tilt = 0.72f + (b / BINS.toFloat()) * 1.45f
                valF *= tilt
                val scaled = (ln(1.0 + valF * 3.8) / ln(1.0 + 4.8)).toFloat().coerceIn(0f, 1f)
                ff[fftOff + b] = (scaled * 255f).roundToInt().toByte()
            }

            for (w in 0 until WAVE_PTS) {
                val idx = (ringPos + (w * FFT_SIZE) / WAVE_PTS) and (FFT_SIZE - 1)
                val bVal = (ring[idx] * 1.35f).coerceIn(-1f, 1f) * 127f
                wf[waveOff + w] = bVal.roundToInt().toByte()
            }

            val ti = (frameIdx * TIMELINE_PEAKS) / max(1, maxFrames - 30)
            if (ti in 0 until TIMELINE_PEAKS && peak > timelinePeaks[ti]) {
                timelinePeaks[ti] = peak
            }
        }
    }

    fun getSpectrumAt(posMs: Long, outBins: FloatArray, outWave: FloatArray, outBands: FloatArray) {
        if (isDemo || sourceUri == null) {
            fillProcedural(posMs, outBins, outWave, outBands, isDemo)
            return
        }

        val frameIdx = ((posMs / 1000f) * FRAME_RATE).roundToInt()
        synchronized(lock) {
            val ff = fftFrames
            val wf = waveFrames
            if (ff != null && wf != null && frameIdx in 0 until analyzedFrames) {
                val fOff = frameIdx * BINS
                val wOff = frameIdx * WAVE_PTS
                for (i in 0 until BINS) outBins[i] = (ff[fOff + i].toInt() and 0xFF) / 255f
                for (i in 0 until WAVE_PTS) outWave[i] = wf[wOff + i] / 127f
                computeBands(outBins, outBands)
                return
            }
        }
        fillProcedural(posMs, outBins, outWave, outBands, false)
    }

    private fun computeBands(bins: FloatArray, bands: FloatArray) {
        var sub = 0f; var bass = 0f; var mid = 0f; var high = 0f
        for (i in 0 until 6) sub += bins[i]
        for (i in 4 until 14) bass += bins[i]
        for (i in 14 until 32) mid += bins[i]
        for (i in 32 until BINS) high += bins[i]
        bands[0] = sub / 6f
        bands[1] = bass / 10f
        bands[2] = mid / 18f
        bands[3] = high / (BINS - 32f)
    }

    private fun fillProcedural(
        posMs: Long,
        outBins: FloatArray,
        outWave: FloatArray,
        outBands: FloatArray,
        activeBeat: Boolean
    ) {
        val t = posMs / 1000.0
        if (!activeBeat) {
            for (i in 0 until BINS) {
                val u = i / BINS.toFloat()
                val w = (sin(t * 2.1 + u * 5.2) * 0.5 + 0.5).toFloat()
                val env = sin(u * PI).toFloat()
                outBins[i] = (0.06f + 0.14f * w) * (0.5f + 0.5f * env)
            }
            for (i in 0 until WAVE_PTS) {
                val u = i / WAVE_PTS.toFloat()
                outWave[i] = (sin(t * 2.6 + u * PI * 2.0) * 0.12).toFloat()
            }
            computeBands(outBins, outBands)
            return
        }

        val beatDur = 60.0 / DEMO_BPM
        val beatPos = (t % beatDur) / beatDur
        val beatNum = floor(t / beatDur).toInt() % 16
        var kick = exp(-beatPos * 7.5)
        val isDrop = beatNum >= 4
        if (!isDrop) kick *= 0.45

        val halfBeat = ((t * 2.0) % beatDur) / beatDur
        val snare = if ((beatNum % 2 == 1) && isDrop) exp(-beatPos * 10.0) * 0.85 else 0.0
        val hat = exp(-halfBeat * 18.0) * (if (isDrop) 0.65 else 0.28)
        val sidechain = 1.0 - kick * 0.55

        for (i in 0 until BINS) {
            val u = i / BINS.toFloat()
            var valF = 0f
            if (u < 0.22f) {
                val shape = 1f - (u / 0.22f) * 0.35f
                valF += kick.toFloat() * 0.95f * shape
            }
            if (u in 0.14f..0.62f) {
                val pad = (0.36 + 0.28 * sin(t * 1.6 + u * 8.0 + (beatNum / 4) * 1.2)).toFloat()
                valF += pad * sidechain.toFloat() * (if (isDrop) 0.85f else 0.55f)
                valF += snare.toFloat() * 0.55f * exp(-((u - 0.38f) / 0.16f).pow(2)).toFloat()
            }
            if (u > 0.55f) {
                val shimmer = (0.5 + 0.5 * sin(t * 15.0 + i * 1.7)).toFloat()
                valF += hat.toFloat() * (0.65f + 0.35f * shimmer)
            }
            outBins[i] = valF.coerceIn(0f, 1f)
        }

        for (i in 0 until WAVE_PTS) {
            val u = i / (WAVE_PTS - 1).toFloat()
            val w = (sin(u * PI * 2.0 + t * 18.0) * kick * 0.55 +
                sin(u * PI * 6.0 - t * 24.0) * sidechain * 0.24 +
                sin(u * PI * 14.0 + t * 40.0) * hat * 0.15).toFloat()
            outWave[i] = w.coerceIn(-1f, 1f)
        }
        computeBands(outBins, outBands)
    }

    fun startDemo(cb: Callback?) {
        stopAnalysis()
        stopDemo()
        sourceUri = null
        albumArt = null
        isDemo = true
        title = "Midnight Pulse"
        artist = "Zenvu Demo · 124 BPM"
        durationMs = DEMO_DURATION_MS
        analysisComplete = true
        analysisProgress = 1f

        synchronized(lock) {
            for (i in 0 until TIMELINE_PEAKS) {
                val u = i / TIMELINE_PEAKS.toFloat()
                val drop = u in 0.12f..0.94f
                val beat = abs(sin(u * PI * 32.0)).toFloat()
                timelinePeaks[i] = if (drop) (0.35f + 0.62f * beat) else (0.18f + 0.25f * beat)
            }
        }
        cb?.onMetadataReady(title, artist, durationMs, null)
        cb?.onTimelineUpdated(getTimelinePeaks())
        cb?.onAnalysisDone()
    }

    fun playDemo(fromPosMs: Long) {
        stopDemoAudioOnly()
        demoPausedPosMs = fromPosMs % DEMO_DURATION_MS
        demoStartNs = System.nanoTime() - demoPausedPosMs * 1_000_000L
        demoPlaying = true

        demoAudioThread = Thread({
            val sr = 44100
            val bufSamples = 1024
            val pcm = ShortArray(bufSamples)
            try {
                val minBuf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                demoTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(max(minBuf, bufSamples * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                demoTrack?.play()

                var sampleIdx = (demoPausedPosMs * sr) / 1000L
                val beatSec = 60.0 / DEMO_BPM
                val chordRoots = doubleArrayOf(110.0, 87.31, 98.0, 130.81)
                var noiseSeed = 12345.0

                while (demoPlaying) {
                    for (i in 0 until bufSamples) {
                        val t = sampleIdx / sr.toDouble()
                        val beatPos = (t % beatSec) / beatSec
                        val beatNum = floor(t / beatSec).toInt()
                        val isDrop = (beatNum % 16) >= 4

                        val kickEnv = exp(-beatPos * 9.5)
                        val kickFreq = 46.0 + 110.0 * exp(-beatPos * 26.0)
                        val kick = sin(2.0 * PI * kickFreq * (t % beatSec)) * kickEnv * (if (isDrop) 0.62 else 0.30)

                        val root = chordRoots[(beatNum / 4) % 4]
                        val sc = 1.0 - kickEnv * 0.65
                        val pad = (sin(2.0 * PI * root * t) * 0.45 +
                            sin(2.0 * PI * root * 1.5 * t) * 0.25 +
                            sin(2.0 * PI * root * 2.0 * t) * 0.14) * sc * 0.28

                        val halfBeat = ((t * 2.0) % beatSec) / beatSec
                        noiseSeed = (noiseSeed * 16807.0) % 2147483647.0
                        val noise = (noiseSeed / 1073741823.5) - 1.0
                        val hat = noise * exp(-halfBeat * 34.0) * (if (isDrop) 0.12 else 0.05)

                        val snare = if ((beatNum % 2 == 1) && isDrop) {
                            noise * exp(-beatPos * 16.0) * 0.18
                        } else 0.0

                        val mix = tanh((kick + pad + hat + snare) * 1.15)
                        pcm[i] = (mix * 28000.0).roundToInt().toShort()
                        sampleIdx++
                    }
                    if (!demoPlaying) break
                    demoTrack?.write(pcm, 0, bufSamples)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    demoTrack?.pause()
                    demoTrack?.flush()
                    demoTrack?.release()
                } catch (_: Throwable) {
                }
                demoTrack = null
            }
        }, "zenvu-demo-audio").apply { start() }
    }

    fun pauseDemo() {
        if (!demoPlaying) return
        demoPausedPosMs = getDemoPositionMs()
        stopDemoAudioOnly()
    }

    fun seekDemo(posMs: Long) {
        demoPausedPosMs = posMs.coerceIn(0L, DEMO_DURATION_MS)
        if (demoPlaying) playDemo(demoPausedPosMs)
    }

    fun getDemoPositionMs(): Long {
        if (!demoPlaying) return demoPausedPosMs
        val elapsed = (System.nanoTime() - demoStartNs) / 1_000_000L
        return elapsed % DEMO_DURATION_MS
    }

    fun isDemoPlaying(): Boolean = demoPlaying

    private fun stopDemoAudioOnly() {
        demoPlaying = false
        try { demoAudioThread?.interrupt() } catch (_: Throwable) {}
        demoAudioThread = null
    }

    fun stopDemo() {
        stopDemoAudioOnly()
        isDemo = false
        demoPausedPosMs = 0L
    }

    fun clear() {
        stopDemo()
        stopAnalysis()
        sourceUri = null
        title = "Sem áudio"
        artist = ""
        durationMs = 0L
        albumArt = null
        analysisComplete = false
        analysisProgress = 0f
        analyzing = false
        synchronized(lock) {
            fftFrames = null
            waveFrames = null
            analyzedFrames = 0
        }
    }

    fun release() {
        stopDemo()
        stopAnalysis()
    }
}
