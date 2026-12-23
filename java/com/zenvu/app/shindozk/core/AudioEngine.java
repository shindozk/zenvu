package com.zenvu.app.shindozk.core;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.provider.OpenableColumns;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Motor de análise de áudio offline (sem precisar de permissão RECORD_AUDIO).
 * Decodifica o áudio via MediaExtractor + MediaCodec e calcula FFT 1024 pontos
 * em tempo real em background a 30 fps para sincronia perfeita tanto no preview
 * quanto na exportação de vídeo MP4.
 *
 * Também traz um Beat Demo sintetizado (124 BPM) para testar o app na hora.
 */
public final class AudioEngine {

    public static final int BINS = 48;
    public static final int WAVE_PTS = 32;
    public static final int FRAME_RATE = 30;
    public static final int TIMELINE_PEAKS = 240;
    private static final int FFT_SIZE = 1024;
    private static final int MAX_DURATION_MS = 12 * 60 * 1000; // cap 12 min em RAM

    public interface Callback {
        void onMetadataReady(String title, String artist, long durationMs, Bitmap albumArt);
        void onTimelineUpdated(float[] peaks);
        void onAnalysisProgress(float progress);
        void onAnalysisDone();
    }

    // Metadados da faixa
    public volatile String title = "Sem áudio";
    public volatile String artist = "";
    public volatile long durationMs = 0;
    public volatile Bitmap albumArt = null;
    public volatile Uri sourceUri = null;
    public volatile boolean isDemo = false;
    public volatile boolean analyzing = false;
    public volatile boolean analysisComplete = false;
    public volatile float analysisProgress = 0f;

    // Buffers de análise (byte 0..255 para bins e -127..127 para wave)
    private byte[] fftFrames;       // maxFrames * BINS
    private byte[] waveFrames;      // maxFrames * WAVE_PTS
    private volatile int analyzedFrames = 0;
    private int maxFrames = 0;
    private final float[] timelinePeaks = new float[TIMELINE_PEAKS];

    // Controle de thread
    private volatile boolean cancelFlag = false;
    private Thread decodeThread;
    private final Object lock = new Object();

    // Tabelas FFT pré-calculadas
    private static final float[] HANN = new float[FFT_SIZE];
    private static final float[] COS_TABLE = new float[FFT_SIZE / 2];
    private static final float[] SIN_TABLE = new float[FFT_SIZE / 2];
    private static final int[] BIT_REV = new int[FFT_SIZE];

    static {
        for (int i = 0; i < FFT_SIZE; i++) {
            HANN[i] = 0.5f * (1f - (float) Math.cos(2.0 * Math.PI * i / (FFT_SIZE - 1)));
            int rev = 0;
            int x = i;
            for (int b = 0; b < 10; b++) { // log2(1024) = 10
                rev = (rev << 1) | (x & 1);
                x >>= 1;
            }
            BIT_REV[i] = rev;
        }
        for (int i = 0; i < FFT_SIZE / 2; i++) {
            double ang = -2.0 * Math.PI * i / FFT_SIZE;
            COS_TABLE[i] = (float) Math.cos(ang);
            SIN_TABLE[i] = (float) Math.sin(ang);
        }
    }

    // Demo synthesizer
    private volatile boolean demoPlaying = false;
    private volatile long demoStartNs = 0;
    private volatile long demoPausedPosMs = 0;
    private Thread demoAudioThread;
    private AudioTrack demoTrack;
    public static final long DEMO_DURATION_MS = 64000; // 64s loop @ 124 BPM
    private static final float DEMO_BPM = 124f;

    public float[] getTimelinePeaks() {
        synchronized (lock) {
            return timelinePeaks.clone();
        }
    }

    public void stopAnalysis() {
        cancelFlag = true;
        if (decodeThread != null) {
            try { decodeThread.interrupt(); } catch (Throwable ignored) {}
            decodeThread = null;
        }
        analyzing = false;
    }

    public void loadUri(final Context ctx, final Uri uri, final Callback cb) {
        stopDemo();
        stopAnalysis();
        cancelFlag = false;
        isDemo = false;
        sourceUri = uri;
        analysisComplete = false;
        analysisProgress = 0f;
        analyzedFrames = 0;
        analyzing = true;

        decodeThread = new Thread(() -> {
            // 1. Lê metadados e capa embutida
            String metaTitle = queryDisplayName(ctx, uri);
            String metaArtist = "";
            long dur = 0;
            Bitmap art = null;

            MediaMetadataRetriever mmr = new MediaMetadataRetriever();
            try {
                mmr.setDataSource(ctx, uri);
                String t = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
                String a = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
                String d = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                if (t != null && !t.trim().isEmpty()) metaTitle = t.trim();
                if (a != null && !a.trim().isEmpty()) metaArtist = a.trim();
                if (d != null) dur = Long.parseLong(d);
                byte[] pic = mmr.getEmbeddedPicture();
                if (pic != null && pic.length > 0) {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inJustDecodeBounds = true;
                    BitmapFactory.decodeByteArray(pic, 0, pic.length, opts);
                    int sample = 1;
                    while (Math.max(opts.outWidth, opts.outHeight) / sample > 720) sample *= 2;
                    opts.inJustDecodeBounds = false;
                    opts.inSampleSize = sample;
                    art = BitmapFactory.decodeByteArray(pic, 0, pic.length, opts);
                }
            } catch (Throwable ignored) {
            } finally {
                try { mmr.release(); } catch (Throwable ignored) {}
            }

            // Limpa extensão do título se veio do nome do arquivo
            if (metaTitle.contains(".")) {
                int dot = metaTitle.lastIndexOf('.');
                if (dot > 0) metaTitle = metaTitle.substring(0, dot);
            }
            if (metaTitle.isEmpty()) metaTitle = "Minha Faixa";

            title = metaTitle;
            artist = metaArtist;
            durationMs = dur;
            albumArt = art;

            int capDur = (int) Math.min(Math.max(dur, 1000), MAX_DURATION_MS);
            synchronized (lock) {
                maxFrames = Math.max(30, (capDur * FRAME_RATE) / 1000 + 30);
                fftFrames = new byte[maxFrames * BINS];
                waveFrames = new byte[maxFrames * WAVE_PTS];
                for (int i = 0; i < TIMELINE_PEAKS; i++) timelinePeaks[i] = 0f;
            }

            if (cb != null) cb.onMetadataReady(title, artist, durationMs, albumArt);
            if (cancelFlag) return;

            // 2. Decodifica PCM e calcula FFT frame a frame
            decodeAndAnalyze(ctx, uri, cb);
        }, "lume-audio-analyzer");
        decodeThread.start();
    }

    private void decodeAndAnalyze(Context ctx, Uri uri, Callback cb) {
        MediaExtractor extractor = null;
        MediaCodec codec = null;
        try {
            extractor = new MediaExtractor();
            extractor.setDataSource(ctx, uri, null);

            int audioTrack = -1;
            MediaFormat format = null;
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                MediaFormat f = extractor.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    audioTrack = i;
                    format = f;
                    break;
                }
            }
            if (audioTrack < 0 || format == null) {
                analyzing = false;
                if (cb != null) cb.onAnalysisDone();
                return;
            }

            extractor.selectTrack(audioTrack);
            String mime = format.getString(MediaFormat.KEY_MIME);
            int sampleRate = format.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                    ? format.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
            int channels = format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                    ? format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
            if (durationMs <= 0 && format.containsKey(MediaFormat.KEY_DURATION)) {
                durationMs = format.getLong(MediaFormat.KEY_DURATION) / 1000L;
            }

            // Reajusta buffers se duração veio do extractor
            int capDur = (int) Math.min(Math.max(durationMs, 1000), MAX_DURATION_MS);
            int targetFrames = Math.max(30, (capDur * FRAME_RATE) / 1000 + 30);
            if (targetFrames != maxFrames) {
                synchronized (lock) {
                    maxFrames = targetFrames;
                    fftFrames = new byte[maxFrames * BINS];
                    waveFrames = new byte[maxFrames * WAVE_PTS];
                }
            }

            codec = MediaCodec.createDecoderByType(mime);
            codec.configure(format, null, null, 0);
            codec.start();

            // Pré-calcula mapeamento logarítmico de bins FFT -> BINS barras (32Hz..14kHz)
            int[] binStart = new int[BINS];
            int[] binEnd = new int[BINS];
            float fMin = 34f;
            float fMax = Math.min(14000f, sampleRate * 0.48f);
            for (int b = 0; b < BINS; b++) {
                float t0 = b / (float) BINS;
                float t1 = (b + 1) / (float) BINS;
                float freq0 = fMin * (float) Math.pow(fMax / fMin, t0);
                float freq1 = fMin * (float) Math.pow(fMax / fMin, t1);
                int i0 = Math.max(1, Math.min(FFT_SIZE / 2 - 1, Math.round(freq0 * FFT_SIZE / sampleRate)));
                int i1 = Math.max(i0 + 1, Math.min(FFT_SIZE / 2, Math.round(freq1 * FFT_SIZE / sampleRate) + 1));
                binStart[b] = i0;
                binEnd[b] = i1;
            }

            int samplesPerFrame = Math.max(256, sampleRate / FRAME_RATE);
            float[] ring = new float[FFT_SIZE];
            int ringPos = 0;
            int sinceLastFrame = 0;
            int frameIdx = 0;
            int lastNotifyFrame = 0;
            float[] re = new float[FFT_SIZE];
            float[] im = new float[FFT_SIZE];
            float[] mag = new float[FFT_SIZE / 2];

            boolean inputDone = false;
            boolean outputDone = false;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean isFloatPcm = false;
            if (Build.VERSION.SDK_INT >= 24 && format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                isFloatPcm = (format.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT);
            }

            while (!outputDone && !cancelFlag && frameIdx < maxFrames) {
                if (!inputDone) {
                    int inIdx = codec.dequeueInputBuffer(5000);
                    if (inIdx >= 0) {
                        ByteBuffer inBuf = codec.getInputBuffer(inIdx);
                        if (inBuf != null) {
                            int sz = extractor.readSampleData(inBuf, 0);
                            if (sz < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                                inputDone = true;
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sz, extractor.getSampleTime(), 0);
                                extractor.advance();
                            }
                        }
                    }
                }

                int outIdx = codec.dequeueOutputBuffer(info, 5000);
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat of = codec.getOutputFormat();
                    if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sampleRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    if (Build.VERSION.SDK_INT >= 24 && of.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        isFloatPcm = (of.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT);
                    }
                    samplesPerFrame = Math.max(256, sampleRate / FRAME_RATE);
                } else if (outIdx >= 0) {
                    ByteBuffer outBuf = codec.getOutputBuffer(outIdx);
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset);
                        outBuf.limit(info.offset + info.size);
                        outBuf.order(ByteOrder.LITTLE_ENDIAN);

                        int bytesPerSample = isFloatPcm ? 4 : 2;
                        int frameBytes = bytesPerSample * Math.max(1, channels);
                        int sampleCount = info.size / frameBytes;

                        for (int s = 0; s < sampleCount && frameIdx < maxFrames; s++) {
                            float mono = 0f;
                            if (isFloatPcm) {
                                for (int ch = 0; ch < channels; ch++) {
                                    mono += outBuf.getFloat();
                                }
                            } else {
                                for (int ch = 0; ch < channels; ch++) {
                                    mono += outBuf.getShort() / 32768f;
                                }
                            }
                            mono /= Math.max(1, channels);

                            ring[ringPos] = mono;
                            ringPos = (ringPos + 1) & (FFT_SIZE - 1);
                            sinceLastFrame++;

                            if (sinceLastFrame >= samplesPerFrame) {
                                sinceLastFrame = 0;
                                computeFrame(ring, ringPos, re, im, mag, binStart, binEnd, frameIdx);
                                frameIdx++;

                                if (frameIdx - lastNotifyFrame >= 90) {
                                    lastNotifyFrame = frameIdx;
                                    analyzedFrames = frameIdx;
                                    analysisProgress = Math.min(1f, frameIdx / (float) Math.max(1, maxFrames - 30));
                                    if (cb != null) {
                                        cb.onAnalysisProgress(analysisProgress);
                                        cb.onTimelineUpdated(getTimelinePeaks());
                                    }
                                }
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true;
                    }
                }
            }

            // Normaliza picos da timeline
            synchronized (lock) {
                analyzedFrames = frameIdx;
                float peakMax = 0.001f;
                for (float v : timelinePeaks) if (v > peakMax) peakMax = v;
                for (int i = 0; i < TIMELINE_PEAKS; i++) {
                    timelinePeaks[i] = Math.min(1f, timelinePeaks[i] / peakMax);
                }
            }
            analysisProgress = 1f;
            analysisComplete = true;
            if (cb != null && !cancelFlag) {
                cb.onTimelineUpdated(getTimelinePeaks());
                cb.onAnalysisProgress(1f);
                cb.onAnalysisDone();
            }
        } catch (Throwable ignored) {
            analysisComplete = false;
            if (cb != null && !cancelFlag) cb.onAnalysisDone();
        } finally {
            analyzing = false;
            if (codec != null) {
                try { codec.stop(); } catch (Throwable ignored) {}
                try { codec.release(); } catch (Throwable ignored) {}
            }
            if (extractor != null) {
                try { extractor.release(); } catch (Throwable ignored) {}
            }
        }
    }

    private void computeFrame(float[] ring, int ringPos, float[] re, float[] im, float[] mag,
                              int[] binStart, int[] binEnd, int frameIdx) {
        // Copia com janela Hann e calcula pico RMS/wave
        float peak = 0f;
        for (int i = 0; i < FFT_SIZE; i++) {
            float sample = ring[(ringPos + i) & (FFT_SIZE - 1)];
            re[i] = sample * HANN[i];
            im[i] = 0f;
            float abs = Math.abs(sample);
            if (abs > peak) peak = abs;
        }

        // FFT Radix-2 Cooley-Tukey in-place
        fft(re, im);

        // Magnitude normalizada
        for (int i = 0; i < FFT_SIZE / 2; i++) {
            float m = (float) Math.sqrt(re[i] * re[i] + im[i] * im[i]) / (FFT_SIZE * 0.25f);
            mag[i] = m;
        }

        int fftOff = frameIdx * BINS;
        int waveOff = frameIdx * WAVE_PTS;

        synchronized (lock) {
            if (fftFrames == null || fftOff + BINS > fftFrames.length) return;

            for (int b = 0; b < BINS; b++) {
                float sum = 0f;
                int s0 = binStart[b];
                int s1 = binEnd[b];
                float maxB = 0f;
                for (int i = s0; i < s1; i++) {
                    float v = mag[i];
                    sum += v;
                    if (v > maxB) maxB = v;
                }
                float avg = (s1 > s0) ? sum / (s1 - s0) : 0f;
                float val = avg * 0.45f + maxB * 0.55f;

                // Ganho perceptual: graves mais presentes, agudos compensados
                float tilt = 0.72f + (b / (float) BINS) * 1.45f;
                val *= tilt;

                // Compressão suave (dB-like) para visual dinâmico e cheio
                float scaled = (float) (Math.log1p(val * 3.8f) / Math.log1p(4.8f));
                if (scaled < 0f) scaled = 0f;
                if (scaled > 1f) scaled = 1f;
                fftFrames[fftOff + b] = (byte) Math.round(scaled * 255f);
            }

            // Snapshot da forma de onda (32 pontos)
            for (int w = 0; w < WAVE_PTS; w++) {
                int idx = (ringPos + (w * FFT_SIZE) / WAVE_PTS) & (FFT_SIZE - 1);
                int bVal = Math.round(Math.max(-1f, Math.min(1f, ring[idx] * 1.35f)) * 127f);
                waveFrames[waveOff + w] = (byte) bVal;
            }

            // Atualiza picos da timeline
            int ti = (frameIdx * TIMELINE_PEAKS) / Math.max(1, maxFrames - 30);
            if (ti >= 0 && ti < TIMELINE_PEAKS) {
                if (peak > timelinePeaks[ti]) timelinePeaks[ti] = peak;
            }
        }
    }

    private static void fft(float[] re, float[] im) {
        // Permutação bit-reversal
        for (int i = 0; i < FFT_SIZE; i++) {
            int j = BIT_REV[i];
            if (j > i) {
                float tr = re[i]; re[i] = re[j]; re[j] = tr;
                float ti = im[i]; im[i] = im[j]; im[j] = ti;
            }
        }
        // Estágios butterfly
        for (int len = 2; len <= FFT_SIZE; len <<= 1) {
            int half = len >> 1;
            int step = FFT_SIZE / len;
            for (int i = 0; i < FFT_SIZE; i += len) {
                for (int k = 0; k < half; k++) {
                    int tw = k * step;
                    float wr = COS_TABLE[tw];
                    float wi = SIN_TABLE[tw];
                    int even = i + k;
                    int odd = even + half;
                    float xr = re[odd] * wr - im[odd] * wi;
                    float xi = re[odd] * wi + im[odd] * wr;
                    re[odd] = re[even] - xr;
                    im[odd] = im[even] - xi;
                    re[even] += xr;
                    im[even] += xi;
                }
            }
        }
    }

    /* ========================================================================
       CONSULTA DE FRAME EM TEMPO EXATO (preview + export)
       ======================================================================== */
    /**
     * Preenche outBins[48], outWave[32] e outBands[4] (subBass, bass, mid, high).
     */
    public void getSpectrumAt(long posMs, float[] outBins, float[] outWave, float[] outBands) {
        if (isDemo || sourceUri == null) {
            fillProcedural(posMs, outBins, outWave, outBands, isDemo);
            return;
        }

        int frameIdx = Math.round((posMs / 1000f) * FRAME_RATE);
        int avail;
        synchronized (lock) {
            avail = analyzedFrames;
            if (fftFrames != null && frameIdx >= 0 && frameIdx < avail) {
                int fOff = frameIdx * BINS;
                int wOff = frameIdx * WAVE_PTS;
                for (int i = 0; i < BINS; i++) {
                    outBins[i] = (fftFrames[fOff + i] & 0xFF) / 255f;
                }
                for (int i = 0; i < WAVE_PTS; i++) {
                    outWave[i] = waveFrames[wOff + i] / 127f;
                }
                computeBands(outBins, outBands);
                return;
            }
        }

        // Enquanto o decoder ainda não chegou nesse frame, usa movimento sutil
        fillProcedural(posMs, outBins, outWave, outBands, false);
    }

    private void computeBands(float[] bins, float[] bands) {
        float sub = 0, bass = 0, mid = 0, high = 0;
        for (int i = 0; i < 6; i++) sub += bins[i];
        for (int i = 4; i < 14; i++) bass += bins[i];
        for (int i = 14; i < 32; i++) mid += bins[i];
        for (int i = 32; i < BINS; i++) high += bins[i];
        bands[0] = sub / 6f;
        bands[1] = bass / 10f;
        bands[2] = mid / 18f;
        bands[3] = high / (BINS - 32f);
    }

    /**
     * Espectro procedural musical (usado no modo Beat Demo e no idle breathing).
     */
    private void fillProcedural(long posMs, float[] outBins, float[] outWave, float[] outBands, boolean activeBeat) {
        double t = posMs / 1000.0;
        if (!activeBeat) {
            // Idle respirando bem suave e elegante
            for (int i = 0; i < BINS; i++) {
                float u = i / (float) BINS;
                float w = (float) (Math.sin(t * 2.1 + u * 5.2) * 0.5 + 0.5);
                float env = (float) Math.sin(u * Math.PI);
                outBins[i] = (0.06f + 0.14f * w) * (0.5f + 0.5f * env);
            }
            for (int i = 0; i < WAVE_PTS; i++) {
                float u = i / (float) WAVE_PTS;
                outWave[i] = (float) Math.sin(t * 2.6 + u * Math.PI * 2.0) * 0.12f;
            }
            computeBands(outBins, outBands);
            return;
        }

        // Beat Demo 124 BPM (kick em todo tempo, clap no 2 e 4, hat em colcheias)
        double beatDur = 60.0 / DEMO_BPM;
        double beatPos = (t % beatDur) / beatDur;            // 0..1 dentro do beat
        int beatNum = (int) Math.floor(t / beatDur) % 16;    // compasso 16 tempos
        double kick = Math.exp(-beatPos * 7.5);
        boolean isDrop = (beatNum >= 4);
        if (!isDrop) kick *= 0.45;

        double halfBeat = ((t * 2.0) % beatDur) / beatDur;
        double snare = ((beatNum % 2 == 1) && isDrop) ? Math.exp(-beatPos * 10.0) * 0.85 : 0.0;
        double hat = Math.exp(-halfBeat * 18.0) * (isDrop ? 0.65 : 0.28);
        double sidechain = 1.0 - kick * 0.55;

        for (int i = 0; i < BINS; i++) {
            float u = i / (float) BINS;
            float val = 0f;
            if (u < 0.22f) {
                float shape = 1f - (u / 0.22f) * 0.35f;
                val += (float) kick * 0.95f * shape;
            }
            if (u > 0.14f && u < 0.62f) {
                float pad = (float) (0.36 + 0.28 * Math.sin(t * 1.6 + u * 8.0 + (beatNum / 4) * 1.2));
                val += pad * (float) sidechain * (isDrop ? 0.85f : 0.55f);
                val += (float) snare * 0.55f * (float) Math.exp(-Math.pow((u - 0.38f) / 0.16f, 2));
            }
            if (u > 0.55f) {
                float shimmer = (float) (0.5 + 0.5 * Math.sin(t * 15.0 + i * 1.7));
                val += (float) hat * (0.65f + 0.35f * shimmer);
            }
            outBins[i] = Math.max(0f, Math.min(1f, val));
        }

        for (int i = 0; i < WAVE_PTS; i++) {
            float u = i / (float) (WAVE_PTS - 1);
            float w = (float) (Math.sin(u * Math.PI * 2.0 + t * 18.0) * kick * 0.55
                    + Math.sin(u * Math.PI * 6.0 - t * 24.0) * sidechain * 0.24
                    + Math.sin(u * Math.PI * 14.0 + t * 40.0) * hat * 0.15);
            outWave[i] = Math.max(-1f, Math.min(1f, w));
        }
        computeBands(outBins, outBands);
    }

    /* ========================================================================
       MODO BEAT DEMO (sintetizador AudioTrack 124 BPM sem precisar de arquivo)
       ======================================================================== */
    public void startDemo(Callback cb) {
        stopAnalysis();
        stopDemo();
        sourceUri = null;
        albumArt = null;
        isDemo = true;
        title = "Midnight Pulse";
        artist = "Zenvu Demo · 124 BPM";
        durationMs = DEMO_DURATION_MS;
        analysisComplete = true;
        analysisProgress = 1f;

        // Preenche picos bonitos da timeline para o demo
        synchronized (lock) {
            for (int i = 0; i < TIMELINE_PEAKS; i++) {
                float u = i / (float) TIMELINE_PEAKS;
                boolean drop = u > 0.12f && u < 0.94f;
                float beat = (float) Math.abs(Math.sin(u * Math.PI * 32.0));
                timelinePeaks[i] = drop ? (0.35f + 0.62f * beat) : (0.18f + 0.25f * beat);
            }
        }
        if (cb != null) {
            cb.onMetadataReady(title, artist, durationMs, null);
            cb.onTimelineUpdated(getTimelinePeaks());
            cb.onAnalysisDone();
        }
    }

    public void playDemo(long fromPosMs) {
        stopDemoAudioOnly();
        demoPausedPosMs = fromPosMs % DEMO_DURATION_MS;
        demoStartNs = System.nanoTime() - demoPausedPosMs * 1_000_000L;
        demoPlaying = true;

        demoAudioThread = new Thread(() -> {
            final int sr = 44100;
            final int bufSamples = 1024;
            short[] pcm = new short[bufSamples];
            try {
                int minBuf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                demoTrack = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sr)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(Math.max(minBuf, bufSamples * 4))
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();
                demoTrack.play();

                long sampleIdx = (demoPausedPosMs * sr) / 1000L;
                final double beatSec = 60.0 / DEMO_BPM;
                final double[] chordRoots = {110.0, 87.31, 98.0, 130.81}; // Am - F - G - C
                double noiseSeed = 12345.0;

                while (demoPlaying) {
                    for (int i = 0; i < bufSamples; i++) {
                        double t = sampleIdx / (double) sr;
                        double beatPos = (t % beatSec) / beatSec;
                        int beatNum = (int) Math.floor(t / beatSec);
                        boolean isDrop = (beatNum % 16) >= 4;

                        // Kick drum (pitch drop sine)
                        double kickEnv = Math.exp(-beatPos * 9.5);
                        double kickFreq = 46.0 + 110.0 * Math.exp(-beatPos * 26.0);
                        double kick = Math.sin(2.0 * Math.PI * kickFreq * (t % beatSec)) * kickEnv * (isDrop ? 0.62 : 0.30);

                        // Warm sidechained bass/pad chord
                        double root = chordRoots[(beatNum / 4) % 4];
                        double sc = 1.0 - kickEnv * 0.65;
                        double pad = (Math.sin(2.0 * Math.PI * root * t) * 0.45
                                + Math.sin(2.0 * Math.PI * root * 1.5 * t) * 0.25
                                + Math.sin(2.0 * Math.PI * root * 2.0 * t) * 0.14) * sc * 0.28;

                        // Crisp offbeat hi-hat
                        double halfBeat = ((t * 2.0) % beatSec) / beatSec;
                        noiseSeed = (noiseSeed * 16807.0) % 2147483647.0;
                        double noise = (noiseSeed / 1073741823.5) - 1.0;
                        double hat = noise * Math.exp(-halfBeat * 34.0) * (isDrop ? 0.12 : 0.05);

                        // Soft snare on 2 & 4
                        double snare = 0.0;
                        if ((beatNum % 2 == 1) && isDrop) {
                            snare = noise * Math.exp(-beatPos * 16.0) * 0.18;
                        }

                        double mix = kick + pad + hat + snare;
                        mix = Math.tanh(mix * 1.15);
                        pcm[i] = (short) Math.round(mix * 28000.0);
                        sampleIdx++;
                    }
                    if (!demoPlaying) break;
                    demoTrack.write(pcm, 0, bufSamples);
                }
            } catch (Throwable ignored) {
            } finally {
                if (demoTrack != null) {
                    try { demoTrack.pause(); demoTrack.flush(); demoTrack.release(); } catch (Throwable ignored) {}
                    demoTrack = null;
                }
            }
        }, "lume-demo-audio");
        demoAudioThread.start();
    }

    public void pauseDemo() {
        if (!demoPlaying) return;
        demoPausedPosMs = getDemoPositionMs();
        stopDemoAudioOnly();
    }

    public void seekDemo(long posMs) {
        demoPausedPosMs = Math.max(0, Math.min(DEMO_DURATION_MS, posMs));
        if (demoPlaying) {
            playDemo(demoPausedPosMs);
        }
    }

    public long getDemoPositionMs() {
        if (!demoPlaying) return demoPausedPosMs;
        long elapsed = (System.nanoTime() - demoStartNs) / 1_000_000L;
        return elapsed % DEMO_DURATION_MS;
    }

    public boolean isDemoPlaying() {
        return demoPlaying;
    }

    private void stopDemoAudioOnly() {
        demoPlaying = false;
        if (demoAudioThread != null) {
            try { demoAudioThread.interrupt(); } catch (Throwable ignored) {}
            demoAudioThread = null;
        }
    }

    public void stopDemo() {
        stopDemoAudioOnly();
        isDemo = false;
        demoPausedPosMs = 0;
    }

    /** Deixa o motor limpo, sem faixa carregada (projeto novo). */
    public void clear() {
        stopDemo();
        stopAnalysis();
        sourceUri = null;
        title = "Sem áudio";
        artist = "";
        durationMs = 0;
        albumArt = null;
        analysisComplete = false;
        analysisProgress = 0f;
        analyzing = false;
        synchronized (lock) {
            fftFrames = null;
            waveFrames = null;
            analyzedFrames = 0;
        }
    }

    public void release() {
        stopDemo();
        stopAnalysis();
    }

    private static String queryDisplayName(Context ctx, Uri uri) {
        try {
            Cursor c = ctx.getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null) {
                try {
                    if (c.moveToFirst()) {
                        String n = c.getString(0);
                        if (n != null && !n.trim().isEmpty()) return n.trim();
                    }
                } finally {
                    c.close();
                }
            }
        } catch (Throwable ignored) {}
        String p = uri.getLastPathSegment();
        if (p != null) {
            int slash = p.lastIndexOf('/');
            return slash >= 0 ? p.substring(slash + 1) : p;
        }
        return "Minha Faixa";
    }
}
