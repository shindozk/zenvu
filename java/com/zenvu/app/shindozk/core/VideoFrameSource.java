package com.zenvu.app.shindozk.core;

import android.graphics.Bitmap;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Surface;

import java.nio.ByteBuffer;

/**
 * Quadros do vídeo de fundo por decodificação de hardware (MediaCodec).
 *
 * Preview (não bloqueante): a thread dedicada decodifica só o quadro pedido,
 * em baixa resolução (o fundo é desfocado de qualquer forma), reutiliza
 * buffers e nunca repete a decodificação do mesmo instante. A interface
 * apenas lê o último quadro pronto.
 *
 * Exportação (bloqueante): decodifica na hora e devolve o quadro exato.
 */
public final class VideoFrameSource {

    /** Alinhamento do tempo em buckets de 30 FPS. */
    static final long BUCKET_US = 1_000_000L / 30L;
    /** Lado maior do bitmap no preview (o fundo é borrado e escurecido). */
    static final int PREVIEW_MAX_SIDE = 360;
    /** Lado maior na exportação: qualidade nativa do vídeo (até 1080p). */
    static final int EXPORT_MAX_SIDE = 1920;
    static final long SEEK_BACK_US = 500_000L;
    static final long SEEK_AHEAD_US = 1_000_000L;

    /* ---------------- Estado do decoder ---------------- */
    private final Object lock = new Object();
    private MediaExtractor extractor;
    private MediaCodec codec;
    private ImageReader reader;
    private Surface surface;
    private String path;
    private int videoWidth, videoHeight;
    private int outWidth, outHeight;
    private int rotation;
    private int openMaxSide = -1;
    private long durationUs;
    private long lastPtsUs = -1;
    private boolean inputDone;
    private boolean eosReceived;

    /* ---------------- Preview ---------------- */
    private volatile long requestUs = -1;
    private volatile String requestedPath;
    private volatile boolean loopRequested = true;
    private volatile Bitmap latest;
    private Thread worker;
    private long lastDecodedTarget = -1;
    private int[] argbBuf;
    private Bitmap[] framePool = new Bitmap[2];
    private int frameIndex;

    /**
     * Quadro do vídeo no tempo pedido.
     *
     * @param blocking true na exportação (decodifica na hora, quadro exato);
     *                 false no preview (só pede à thread e devolve o último pronto).
     */
    public Bitmap get(String path, long posMs, boolean blocking, boolean loop) {
        if (path == null || path.isEmpty()) return null;
        long targetUs = Math.max(0, posMs) * 1000L / BUCKET_US * BUCKET_US;

        if (blocking) {
            synchronized (lock) {
                if (!open(path, EXPORT_MAX_SIDE)) return null;
                long t = loop && durationUs > 0 ? targetUs % durationUs : targetUs;
                if (!loop && durationUs > 0) t = Math.min(t, durationUs - 1);
                return decodeTo(t);
            }
        }
        requestedPath = path;
        loopRequested = loop;
        requestUs = targetUs;
        startWorker();
        return latest;
    }

    /* ---------------- decoder ---------------- */

    private boolean open(String p, int maxSide) {
        if (p.equals(path) && codec != null && openMaxSide == maxSide) return true;
        close();

        MediaExtractor ex = new MediaExtractor();
        try {
            ex.setDataSource(p);
            int track = -1;
            MediaFormat format = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("video/")) {
                    track = i;
                    format = f;
                    break;
                }
            }
            if (track < 0 || format == null) {
                ex.release();
                return false;
            }
            ex.selectTrack(track);
            videoWidth = Math.max(2, format.getInteger(MediaFormat.KEY_WIDTH));
            videoHeight = Math.max(2, format.getInteger(MediaFormat.KEY_HEIGHT));
            rotation = format.containsKey(MediaFormat.KEY_ROTATION)
                    ? format.getInteger(MediaFormat.KEY_ROTATION) : 0;
            durationUs = format.containsKey(MediaFormat.KEY_DURATION)
                    ? format.getLong(MediaFormat.KEY_DURATION) : 0;

            float scale = Math.min(1f, maxSide / (float) Math.max(videoWidth, videoHeight));
            outWidth = even(Math.max(2, Math.round(videoWidth * scale)));
            outHeight = even(Math.max(2, Math.round(videoHeight * scale)));
            argbBuf = new int[outWidth * outHeight];

            ImageReader ir = ImageReader.newInstance(videoWidth, videoHeight,
                    ImageFormat.YUV_420_888, 4);
            Surface s = ir.getSurface();

            MediaCodec dec = MediaCodec.createDecoderByType(
                    format.getString(MediaFormat.KEY_MIME));
            dec.configure(format, s, null, 0);
            dec.start();

            extractor = ex;
            reader = ir;
            surface = s;
            codec = dec;
            path = p;
            lastPtsUs = -1;
            inputDone = false;
            eosReceived = false;
            lastDecodedTarget = -1;
            openMaxSide = maxSide;
            return true;
        } catch (Throwable t) {
            try { ex.release(); } catch (Throwable ignored) { }
            close();
            return false;
        }
    }

    private void close() {
        if (codec != null) {
            try { codec.stop(); } catch (Throwable ignored) { }
            try { codec.release(); } catch (Throwable ignored) { }
        }
        if (surface != null) {
            try { surface.release(); } catch (Throwable ignored) { }
        }
        if (reader != null) {
            try { reader.close(); } catch (Throwable ignored) { }
        }
        if (extractor != null) {
            try { extractor.release(); } catch (Throwable ignored) { }
        }
        codec = null;
        surface = null;
        reader = null;
        extractor = null;
        path = null;
        lastPtsUs = -1;
        inputDone = false;
        eosReceived = false;
        lastDecodedTarget = -1;
    }

    /** Libera o worker e o decoder (fim da activity). */
    public void release() {
        if (worker != null) {
            worker.interrupt();
            try { worker.join(100); } catch (InterruptedException ignored) { }
            worker = null;
        }
        synchronized (lock) {
            close();
        }
    }

    /** Decodifica para frente até ter um quadro no tempo pedido. */
    private Bitmap decodeTo(long targetUs) {
        if (codec == null) return null;

        if (lastPtsUs >= 0) {
            long delta = targetUs - lastPtsUs;
            if (delta < -SEEK_BACK_US || delta > SEEK_AHEAD_US) seek(targetUs);
            else if (delta <= 0) return latest;
        }

        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        long idleSince = -1;
        while (!eosReceived) {
            boolean worked = false;

            if (!inputDone) {
                int inIdx = codec.dequeueInputBuffer(2000);
                if (inIdx >= 0) {
                    ByteBuffer ib = codec.getInputBuffer(inIdx);
                    int size = ib == null ? -1 : extractor.readSampleData(ib, 0);
                    if (size < 0) {
                        codec.queueInputBuffer(inIdx, 0, 0, 0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        inputDone = true;
                    } else {
                        codec.queueInputBuffer(inIdx, 0, size, extractor.getSampleTime(), 0);
                        extractor.advance();
                    }
                    worked = true;
                }
            }

            int outIdx = codec.dequeueOutputBuffer(info, 2000);
            if (outIdx >= 0) {
                boolean eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                codec.releaseOutputBuffer(outIdx, true);
                if (eos) eosReceived = true;
                worked = true;
            } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                worked = true;
            }

            if (drainImages()) worked = true;

            if (lastPtsUs >= targetUs) return latest;

            if (!worked) {
                long now = android.os.SystemClock.elapsedRealtime();
                if (idleSince < 0) idleSince = now;
                else if (now - idleSince > 2000) return latest;
            } else {
                idleSince = -1;
            }
        }
        return latest;
    }

    /** Consome as imagens prontas e converte só a última. */
    private boolean drainImages() {
        boolean got = false;
        Image img;
        while ((img = reader.acquireLatestImage()) != null) {
            try {
                long pts = img.getTimestamp() / 1000L; // nanos -> micros
                if (lastPtsUs < 0 || pts >= lastPtsUs) {
                    lastPtsUs = pts;
                    latest = convert(img);
                    got = true;
                }
            } finally {
                img.close();
            }
        }
        return got;
    }

    private void seek(long us) {
        try {
            extractor.seekTo(Math.max(0, us), MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            codec.flush();
        } catch (Throwable ignored) { }
        inputDone = false;
        eosReceived = false;
        lastPtsUs = -1;
        Image img;
        while ((img = reader.acquireLatestImage()) != null) img.close();
    }

    /** YUV_420_888 → Bitmap ARGB em MAX_SIDE, reutilizando buffers. */
    private Bitmap convert(Image img) {
        try {
            Image.Plane[] planes = img.getPlanes();
            ByteBuffer yb = planes[0].getBuffer();
            ByteBuffer ub = planes[1].getBuffer();
            ByteBuffer vb = planes[2].getBuffer();
            int yRow = planes[0].getRowStride(), yPix = planes[0].getPixelStride();
            int uRow = planes[1].getRowStride(), uPix = planes[1].getPixelStride();
            int vRow = planes[2].getRowStride(), vPix = planes[2].getPixelStride();
            int sw = img.getWidth(), sh = img.getHeight();

            int ow = outWidth, oh = outHeight;
            int[] argb = argbBuf;
            for (int y = 0; y < oh; y++) {
                int sy = (int) ((long) y * sh / oh);
                int rowOut = y * ow;
                for (int x = 0; x < ow; x++) {
                    int sx = (int) ((long) x * sw / ow);
                    int yy = yb.get(sy * yRow + sx * yPix) & 0xFF;
                    int uu = ub.get((sy >> 1) * uRow + (sx >> 1) * uPix) & 0xFF;
                    int vv = vb.get((sy >> 1) * vRow + (sx >> 1) * vPix) & 0xFF;
                    int r = clamp((298 * (yy - 16) + 409 * (vv - 128) + 128) >> 8);
                    int g = clamp((298 * (yy - 16) - 100 * (uu - 128) - 208 * (vv - 128) + 128) >> 8);
                    int b = clamp((298 * (yy - 16) + 516 * (uu - 128) + 128) >> 8);
                    argb[rowOut + x] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }

            // Alterna entre dois bitmaps para nunca sobrescrever o que a UI desenha.
            frameIndex = (frameIndex + 1) & 1;
            Bitmap bmp = framePool[frameIndex];
            if (bmp == null || bmp.getWidth() != ow || bmp.getHeight() != oh) {
                bmp = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888);
                framePool[frameIndex] = bmp;
            }
            bmp.setPixels(argb, 0, ow, 0, 0, ow, oh);

            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                Bitmap rotated = Bitmap.createBitmap(bmp, 0, 0, ow, oh, m, true);
                if (rotated != bmp) {
                    framePool[frameIndex] = rotated;
                }
                bmp = rotated;
            }
            return bmp;
        } catch (Throwable t) {
            return latest;
        }
    }

    /* ---------------- worker do preview ---------------- */

    private void startWorker() {
        if (worker != null) return;
        worker = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                long req = requestUs;
                String p = requestedPath;
                if (req < 0 || p == null) {
                    try { Thread.sleep(16); } catch (InterruptedException e) { return; }
                    continue;
                }
                if (req == lastDecodedTarget) {
                    try { Thread.sleep(8); } catch (InterruptedException e) { return; }
                    continue;
                }
                try {
                    synchronized (lock) {
                        if (!open(p, PREVIEW_MAX_SIDE)) continue;
                        long target = loopRequested && durationUs > 0 ? req % durationUs : req;
                        if (!loopRequested && durationUs > 0) target = Math.min(target, durationUs - 1);
                        decodeTo(target);
                        lastDecodedTarget = req;
                    }
                } catch (Throwable ignored) { }
            }
        }, "zenvu-video-bg");
        worker.setDaemon(true);
        worker.start();
    }

    static int even(int v) { return v - (v & 1); }

    static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
