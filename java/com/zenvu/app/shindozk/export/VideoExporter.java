package com.zenvu.app.shindozk.export;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.view.Surface;

import java.io.File;
import java.io.FileDescriptor;
import java.nio.ByteBuffer;
import com.zenvu.app.shindozk.core.AudioEngine;
import com.zenvu.app.shindozk.core.VisualizerRenderer;
import com.zenvu.app.shindozk.data.Config;
import com.zenvu.app.shindozk.data.ProjectStore;

/**
 * Exportador de vídeo MP4 (H.264 + Áudio AAC) usando MediaCodec com buffers YUV
 * e timestamps exatos por frame. Renderiza o mesmo VisualizerRenderer do preview,
 * inclui o áudio real da música (copia se já for AAC ou converte para AAC) e
 * salva diretamente na Galeria (Movies/Zenvu).
 */
public final class VideoExporter {

    public interface Callback {
        void onProgress(int percent, String status);
        void onComplete(Uri savedUri, String displayPath);
        void onError(String message);
    }

    private volatile boolean cancelled = false;

    public void cancel() {
        cancelled = true;
    }

    public void exportAsync(final Context ctx,
                            final AudioEngine audio,
                            final Config cfgSnapshot,
                            final Bitmap customBg,
                            final Bitmap customCover,
                            final long maxDurationMs,
                            final long startMs,
                            final Callback cb) {
        cancelled = false;
        new Thread(() -> {
            Uri outUri = null;
            String displayPath = "";
            ParcelFileDescriptor pfd = null;
            File tempFile = null;
            MediaMuxer muxer = null;
            MediaCodec vCodec = null;
            Surface inputSurface = null;
            MediaExtractor aExtractor = null;

            try {
                int w = cfgSnapshot.getExportWidth();
                int h = cfgSnapshot.getExportHeight();
                int fps = cfgSnapshot.exportFps == 60 ? 60 : 30;
                int bitrate = cfgSnapshot.export1080p ? (fps == 60 ? 12_000_000 : 8_000_000) : 5_000_000;
                long durMs = maxDurationMs > 0 ? maxDurationMs : (audio.durationMs > 0 ? audio.durationMs : 15000);
                final long startOffset = Math.max(0, startMs);
                // Garante dimensões pares exigidas por H.264
                w &= ~1;
                h &= ~1;

                String fileName = ProjectStore.defaultName() + ".mp4";

                // 1. Cria destino (MediaStore no Android 10+, arquivo local no 8-9)
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Video.Media.DISPLAY_NAME, fileName);
                    values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
                    values.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Zenvu");
                    values.put(MediaStore.Video.Media.IS_PENDING, 1);
                    ContentResolver cr = ctx.getContentResolver();
                    outUri = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
                    if (outUri == null) throw new Exception("Não foi possível criar o arquivo na Galeria.");
                    pfd = cr.openFileDescriptor(outUri, "rw");
                    if (pfd == null) throw new Exception("Não foi possível abrir o destino de vídeo.");
                    muxer = new MediaMuxer(pfd.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                    displayPath = "Movies/Zenvu/" + fileName;
                } else {
                    File dir = new File(ctx.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Zenvu");
                    if (!dir.exists()) dir.mkdirs();
                    tempFile = new File(dir, fileName);
                    muxer = new MediaMuxer(tempFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                    outUri = Uri.fromFile(tempFile);
                    displayPath = tempFile.getAbsolutePath();
                }

                // 2. Configura codificador de vídeo H.264
                cb.onProgress(1, "Preparando renderização…");
                MediaFormat vFmt = MediaFormat.createVideoFormat("video/avc", w, h);
                int colorFormat = pickColorFormat("video/avc");
                if (colorFormat < 0) throw new Exception("Codificador H.264 sem formato YUV suportado.");
                vFmt.setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat);
                vFmt.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
                vFmt.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
                vFmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);

                vCodec = MediaCodec.createEncoderByType("video/avc");
                vCodec.configure(vFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
                vCodec.start();

                // 3. Prepara trilha de áudio (copia direta se AAC, ou transcodifica para AAC)
                boolean hasAudioPassthrough = false;
                boolean needsAudioTranscode = false;
                int srcAudioTrackIdx = -1;
                MediaFormat srcAudioFmt = null;
                if (!audio.isDemo && audio.sourceUri != null) {
                    try {
                        aExtractor = new MediaExtractor();
                        aExtractor.setDataSource(ctx, audio.sourceUri, null);
                        for (int i = 0; i < aExtractor.getTrackCount(); i++) {
                            MediaFormat f = aExtractor.getTrackFormat(i);
                            String m = f.getString(MediaFormat.KEY_MIME);
                            if (m != null && m.startsWith("audio/")) {
                                srcAudioTrackIdx = i;
                                srcAudioFmt = f;
                                if ("audio/mp4a-latm".equalsIgnoreCase(m)) {
                                    hasAudioPassthrough = true;
                                } else {
                                    needsAudioTranscode = true;
                                }
                                break;
                            }
                        }
                    } catch (Throwable ignored) {
                        hasAudioPassthrough = false;
                        needsAudioTranscode = false;
                    }
                }

                int totalFrames = Math.max(1, (int) Math.ceil((durMs / 1000.0) * fps));
                long frameDurUs = 1_000_000L / fps;
                VisualizerRenderer renderer = new VisualizerRenderer();
                renderer.exactVideoFrames = true;

                // Se precisar converter MP3 -> AAC, prepara arquivo AAC temporário primeiro
                File aacTemp = null;
                MediaExtractor aacTempExt = null;
                if (needsAudioTranscode && srcAudioFmt != null && srcAudioTrackIdx >= 0) {
                    cb.onProgress(3, "Convertendo áudio para AAC…");
                    aacTemp = new File(ctx.getCacheDir(), "lume_audio_" + System.currentTimeMillis() + ".m4a");
                    boolean ok = transcodeAudioToAac(ctx, audio.sourceUri, srcAudioTrackIdx, aacTemp, durMs, startOffset);
                    if (ok && aacTemp.exists() && aacTemp.length() > 100) {
                        aacTempExt = new MediaExtractor();
                        aacTempExt.setDataSource(aacTemp.getAbsolutePath());
                        for (int i = 0; i < aacTempExt.getTrackCount(); i++) {
                            MediaFormat f = aacTempExt.getTrackFormat(i);
                            String m = f.getString(MediaFormat.KEY_MIME);
                            if (m != null && "audio/mp4a-latm".equalsIgnoreCase(m)) {
                                aacTempExt.selectTrack(i);
                                srcAudioFmt = f;
                                hasAudioPassthrough = true;
                                aExtractor.release();
                                aExtractor = aacTempExt;
                                aacTempExt = null;
                                break;
                            }
                        }
                    }
                } else if (hasAudioPassthrough && aExtractor != null && srcAudioTrackIdx >= 0) {
                    aExtractor.selectTrack(srcAudioTrackIdx);
                }

                // 4. Loop de renderização dos frames de vídeo (timestamps exatos)
                MediaCodec.BufferInfo vInfo = new MediaCodec.BufferInfo();
                int muxVideoTrack = -1;
                int muxAudioTrack = -1;
                boolean muxerStarted = false;
                float dtSec = 1f / fps;

                Bitmap frameBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas frameCanvas = new Canvas(frameBmp);
                int[] pixels = new int[w * h];
                byte[] yuv = new byte[w * h * 3 / 2];

                long perfStart = android.os.SystemClock.elapsedRealtime();
                for (int frame = 0; frame < totalFrames && !cancelled; frame++) {
                    long posMs = startOffset + (frame * 1000L) / fps;
                    renderer.render(frameCanvas, w, h, audio, cfgSnapshot, customBg, customCover,
                            posMs, dtSec, true);
                    frameBmp.getPixels(pixels, 0, w, 0, 0, w, h);
                    argbToYuv(pixels, yuv, w, h, colorFormat);

                    int inIdx = vCodec.dequeueInputBuffer(10000);
                    if (inIdx >= 0) {
                        ByteBuffer ib = vCodec.getInputBuffer(inIdx);
                        if (ib != null) {
                            ib.clear();
                            ib.put(yuv);
                            vCodec.queueInputBuffer(inIdx, 0, yuv.length, frame * frameDurUs, 0);
                        }
                    }

                    // Drena buffers codificados
                    while (true) {
                        int outIdx = vCodec.dequeueOutputBuffer(vInfo, 2500);
                        if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                            break;
                        } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            if (muxerStarted) throw new Exception("Formato de saída alterou após iniciar muxer.");
                            muxVideoTrack = muxer.addTrack(vCodec.getOutputFormat());
                            if (hasAudioPassthrough && srcAudioFmt != null) {
                                try {
                                    muxAudioTrack = muxer.addTrack(srcAudioFmt);
                                } catch (Throwable ignored) {
                                    muxAudioTrack = -1;
                                    hasAudioPassthrough = false;
                                }
                            }
                            muxer.start();
                            muxerStarted = true;
                        } else if (outIdx >= 0) {
                            ByteBuffer buf = vCodec.getOutputBuffer(outIdx);
                            if (buf != null && (vInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && vInfo.size > 0) {
                                if (muxerStarted) {
                                    buf.position(vInfo.offset);
                                    buf.limit(vInfo.offset + vInfo.size);
                                    muxer.writeSampleData(muxVideoTrack, buf, vInfo);
                                }
                            }
                            vCodec.releaseOutputBuffer(outIdx, false);
                            if ((vInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                        }
                    }

                    if (frame % 4 == 0 || frame == totalFrames - 1) {
                        int pct = 5 + Math.round((frame / (float) totalFrames) * 85f);
                        String eta = "";
                        if (frame > 15) {
                            long elapsed = android.os.SystemClock.elapsedRealtime() - perfStart;
                            long remain = (long) (elapsed / (double) (frame + 1)
                                    * (totalFrames - frame - 1));
                            eta = " · ~" + ExportEstimator.formatDuration(remain) + " restantes";
                        }
                        cb.onProgress(pct, "Renderizando " + (frame + 1) + "/"
                                + totalFrames + " frames" + eta);
                    }
                }

                if (!cancelled) {
                    long perfElapsed = android.os.SystemClock.elapsedRealtime() - perfStart;
                    ExportEstimator.recordMeasured(ctx, perfElapsed, totalFrames, w, h);
                }

                // Finaliza stream de vídeo
                if (!cancelled) {
                    int eosIdx = vCodec.dequeueInputBuffer(20000);
                    if (eosIdx >= 0) {
                        vCodec.queueInputBuffer(eosIdx, 0, 0, totalFrames * frameDurUs,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                    }
                    long deadline = System.currentTimeMillis() + 5000;
                    while (System.currentTimeMillis() < deadline) {
                        int outIdx = vCodec.dequeueOutputBuffer(vInfo, 10000);
                        if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            if (!muxerStarted) {
                                muxVideoTrack = muxer.addTrack(vCodec.getOutputFormat());
                                if (hasAudioPassthrough && srcAudioFmt != null) {
                                    try { muxAudioTrack = muxer.addTrack(srcAudioFmt); }
                                    catch (Throwable ignored) { muxAudioTrack = -1; hasAudioPassthrough = false; }
                                }
                                muxer.start();
                                muxerStarted = true;
                            }
                        } else if (outIdx >= 0) {
                            ByteBuffer buf = vCodec.getOutputBuffer(outIdx);
                            if (buf != null && (vInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && vInfo.size > 0 && muxerStarted) {
                                buf.position(vInfo.offset);
                                buf.limit(vInfo.offset + vInfo.size);
                                muxer.writeSampleData(muxVideoTrack, buf, vInfo);
                            }
                            vCodec.releaseOutputBuffer(outIdx, false);
                            if ((vInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                        }
                    }
                }

                // 5. Copia a trilha de áudio AAC sincronizada para o MP4 final
                if (!cancelled && muxerStarted && hasAudioPassthrough && muxAudioTrack >= 0 && aExtractor != null) {
                    cb.onProgress(93, "Mixando áudio no vídeo…");
                    ByteBuffer aBuf = ByteBuffer.allocate(256 * 1024);
                    MediaCodec.BufferInfo aInfo = new MediaCodec.BufferInfo();
                    // O arquivo AAC temporário já começa no trecho escolhido; o original não.
                    long audioStartUs = aacTemp != null ? 0 : startOffset * 1000L;
                    long maxUs = audioStartUs + durMs * 1000L;
                    try {
                        aExtractor.seekTo(audioStartUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                    } catch (Throwable ignored) { }
                    while (!cancelled) {
                        aBuf.clear();
                        int sz = aExtractor.readSampleData(aBuf, 0);
                        if (sz < 0) break;
                        long pts = aExtractor.getSampleTime();
                        if (pts > maxUs) break;
                        aInfo.offset = 0;
                        aInfo.size = sz;
                        aInfo.presentationTimeUs = Math.max(0, pts - audioStartUs);
                        aInfo.flags = aExtractor.getSampleFlags();
                        muxer.writeSampleData(muxAudioTrack, aBuf, aInfo);
                        aExtractor.advance();
                    }
                }

                if (muxerStarted) muxer.stop();
                muxer.release();
                muxer = null;

                if (cancelled) {
                    if (Build.VERSION.SDK_INT >= 29 && outUri != null) {
                        ctx.getContentResolver().delete(outUri, null, null);
                    } else if (tempFile != null) {
                        tempFile.delete();
                    }
                    if (aacTemp != null) aacTemp.delete();
                    cb.onError("Exportação cancelada.");
                    return;
                }

                if (Build.VERSION.SDK_INT >= 29 && outUri != null) {
                    ContentValues done = new ContentValues();
                    done.put(MediaStore.Video.Media.IS_PENDING, 0);
                    ctx.getContentResolver().update(outUri, done, null, null);
                }
                if (aacTemp != null) aacTemp.delete();

                cb.onProgress(100, "Concluído!");
                cb.onComplete(outUri, displayPath);

            } catch (Throwable t) {
                if (Build.VERSION.SDK_INT >= 29 && outUri != null) {
                    try { ctx.getContentResolver().delete(outUri, null, null); } catch (Throwable ignored) {}
                } else if (tempFile != null) {
                    try { tempFile.delete(); } catch (Throwable ignored) {}
                }
                cb.onError(t.getMessage() != null ? t.getMessage() : "Erro inesperado ao exportar.");
            } finally {
                if (vCodec != null) {
                    try { vCodec.stop(); } catch (Throwable ignored) {}
                    try { vCodec.release(); } catch (Throwable ignored) {}
                }
                if (inputSurface != null) {
                    try { inputSurface.release(); } catch (Throwable ignored) {}
                }
                if (muxer != null) {
                    try { muxer.release(); } catch (Throwable ignored) {}
                }
                if (aExtractor != null) {
                    try { aExtractor.release(); } catch (Throwable ignored) {}
                }
                if (pfd != null) {
                    try { pfd.close(); } catch (Throwable ignored) {}
                }
            }
        }, "lume-exporter").start();
    }

    /**
     * Escolhe um formato YUV suportado pelo codificador H.264 (NV12 preferido, I420 depois).
     */
    static int pickColorFormat(String mime) {
        MediaCodecInfo info = null;
        int n = android.media.MediaCodecList.getCodecCount();
        for (int i = 0; i < n && info == null; i++) {
            MediaCodecInfo ci = android.media.MediaCodecList.getCodecInfoAt(i);
            if (!ci.isEncoder()) continue;
            for (String t : ci.getSupportedTypes()) {
                if (t.equalsIgnoreCase(mime)) { info = ci; break; }
            }
        }
        if (info == null) return -1;
        int planar = -1;
        for (int cf : info.getCapabilitiesForType(mime).colorFormats) {
            if (cf == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar) return cf;
            if (cf == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar && planar < 0) planar = cf;
        }
        return planar;
    }

    /**
     * Converte ARGB para YUV 4:2:0 (NV12 semi-planar ou I420 planar), BT.601.
     */
    static void argbToYuv(int[] argb, byte[] out, int w, int h, int colorFormat) {
        int ySize = w * h;
        for (int i = 0; i < ySize; i++) {
            int p = argb[i];
            int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
            int y = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
            out[i] = (byte) clamp(y);
        }
        boolean semi = colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar;
        int uvIdx = ySize;
        int uIdx = ySize;
        int vIdx = ySize + ySize / 4;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                int r = 0, g = 0, b = 0;
                for (int dy = 0; dy < 2; dy++) {
                    int row = (y + dy) * w;
                    for (int dx = 0; dx < 2; dx++) {
                        int p = argb[row + x + dx];
                        r += (p >> 16) & 0xFF;
                        g += (p >> 8) & 0xFF;
                        b += p & 0xFF;
                    }
                }
                r >>= 2; g >>= 2; b >>= 2;
                int u = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
                int v = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;
                if (semi) {
                    out[uvIdx++] = (byte) clamp(u);
                    out[uvIdx++] = (byte) clamp(v);
                } else {
                    out[uIdx++] = (byte) clamp(u);
                    out[vIdx++] = (byte) clamp(v);
                }
            }
        }
    }

    static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    /**
     * Converte MP3/OGG/WAV/FLAC para AAC (audio/mp4a-latm) num container M4A temporário
     * para poder ser muxado perfeitamente com o H.264 no MP4 final.
     */
    private boolean transcodeAudioToAac(Context ctx, Uri srcUri, int trackIdx, File dstFile,
                                        long maxDurMs, long startMs) {
        MediaExtractor ext = null;
        MediaCodec dec = null;
        MediaCodec enc = null;
        MediaMuxer mux = null;
        try {
            ext = new MediaExtractor();
            ext.setDataSource(ctx, srcUri, null);
            ext.selectTrack(trackIdx);
            MediaFormat inFmt = ext.getTrackFormat(trackIdx);
            String inMime = inFmt.getString(MediaFormat.KEY_MIME);
            int sampleRate = inFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE) ? inFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
            int channels = inFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT) ? inFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
            if (channels > 2) channels = 2;

            dec = MediaCodec.createDecoderByType(inMime);
            dec.configure(inFmt, null, null, 0);
            dec.start();

            MediaFormat encFmt = MediaFormat.createAudioFormat("audio/mp4a-latm", sampleRate, channels);
            encFmt.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
            encFmt.setInteger(MediaFormat.KEY_BIT_RATE, 192_000);
            encFmt.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384);

            enc = MediaCodec.createEncoderByType("audio/mp4a-latm");
            enc.configure(encFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            enc.start();

            mux = new MediaMuxer(dstFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int outTrack = -1;
            boolean muxStarted = false;

            MediaCodec.BufferInfo decInfo = new MediaCodec.BufferInfo();
            MediaCodec.BufferInfo encInfo = new MediaCodec.BufferInfo();
            boolean extDone = false, decDone = false, encDone = false;
            long baseUs = Math.max(0, startMs) * 1000L;
            long maxUs = baseUs + maxDurMs * 1000L;
            if (baseUs > 0) {
                try { ext.seekTo(baseUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC); }
                catch (Throwable ignored) { }
            }
            int bytesPerSec = Math.max(1, sampleRate * channels * 2);

            // Bloco de saída do decodificador ainda não enviado ao codificador
            int pendingIdx = -1;
            ByteBuffer pendingBuf = null;
            long pendingPts = 0;
            boolean pendingEos = false;
            boolean needEncEos = false;
            boolean encEosQueued = false;

            while (!encDone && !cancelled) {
                // 1. Alimenta o decodificador
                if (!extDone) {
                    int inIdx = dec.dequeueInputBuffer(2000);
                    if (inIdx >= 0) {
                        ByteBuffer ib = dec.getInputBuffer(inIdx);
                        if (ib != null) {
                            int sz = ext.readSampleData(ib, 0);
                            long pts = ext.getSampleTime();
                            if (sz < 0 || pts > maxUs) {
                                dec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                                extDone = true;
                            } else {
                                dec.queueInputBuffer(inIdx, 0, sz, pts, 0);
                                ext.advance();
                            }
                        }
                    }
                }

                // 2. Pega a saída do decodificador (uma por vez)
                if (!decDone && pendingIdx < 0) {
                    int outIdx = dec.dequeueOutputBuffer(decInfo, 1000);
                    if (outIdx >= 0) {
                        pendingIdx = outIdx;
                        pendingEos = (decInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                        pendingPts = decInfo.presentationTimeUs;
                        pendingBuf = dec.getOutputBuffer(outIdx);
                        if (pendingBuf != null) {
                            pendingBuf.position(decInfo.offset);
                            pendingBuf.limit(decInfo.offset + decInfo.size);
                            if (!pendingBuf.hasRemaining()) {
                                dec.releaseOutputBuffer(pendingIdx, false);
                                pendingIdx = -1;
                                pendingBuf = null;
                                if (pendingEos) { decDone = true; needEncEos = true; }
                            }
                        } else {
                            dec.releaseOutputBuffer(pendingIdx, false);
                            pendingIdx = -1;
                            if (pendingEos) { decDone = true; needEncEos = true; }
                        }
                    }
                }

                // 3. Envia o pendente ao codificador, sem travar se ele estiver cheio
                if (pendingBuf != null) {
                    int encIn = enc.dequeueInputBuffer(0);
                    if (encIn >= 0) {
                        ByteBuffer eb = enc.getInputBuffer(encIn);
                        if (eb != null) {
                            eb.clear();
                            int copy = Math.min(eb.remaining(), pendingBuf.remaining());
                            int oldLim = pendingBuf.limit();
                            pendingBuf.limit(pendingBuf.position() + copy);
                            eb.put(pendingBuf);
                            pendingBuf.limit(oldLim);
                            boolean lastChunk = pendingEos && !pendingBuf.hasRemaining();
                            enc.queueInputBuffer(encIn, 0, copy, Math.max(0, pendingPts - baseUs),
                                    lastChunk ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                            if (lastChunk) encEosQueued = true;
                            pendingPts += (copy * 1_000_000L) / bytesPerSec;
                            if (!pendingBuf.hasRemaining()) {
                                dec.releaseOutputBuffer(pendingIdx, false);
                                pendingIdx = -1;
                                pendingBuf = null;
                                if (pendingEos) decDone = true;
                            }
                        }
                    }
                }

                // 3b. EOS vazio do decodificador: sinaliza fim ao codificador
                if (needEncEos && !encEosQueued) {
                    int encIn = enc.dequeueInputBuffer(0);
                    if (encIn >= 0) {
                        enc.queueInputBuffer(encIn, 0, 0, pendingPts,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        encEosQueued = true;
                    }
                }

                // 4. Drena a saída do codificador
                int eo = enc.dequeueOutputBuffer(encInfo, 2000);
                if (eo == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxStarted) {
                        outTrack = mux.addTrack(enc.getOutputFormat());
                        mux.start();
                        muxStarted = true;
                    }
                } else if (eo >= 0) {
                    ByteBuffer ob = enc.getOutputBuffer(eo);
                    if (ob != null && (encInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                            && encInfo.size > 0 && muxStarted) {
                        ob.position(encInfo.offset);
                        ob.limit(encInfo.offset + encInfo.size);
                        mux.writeSampleData(outTrack, ob, encInfo);
                    }
                    enc.releaseOutputBuffer(eo, false);
                    if ((encInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) encDone = true;
                }
            }

            if (muxStarted) mux.stop();
            return muxStarted;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (dec != null) { try { dec.stop(); } catch (Throwable ignored) {} try { dec.release(); } catch (Throwable ignored) {} }
            if (enc != null) { try { enc.stop(); } catch (Throwable ignored) {} try { enc.release(); } catch (Throwable ignored) {} }
            if (mux != null) { try { mux.release(); } catch (Throwable ignored) {} }
            if (ext != null) { try { ext.release(); } catch (Throwable ignored) {} }
        }
    }
}
