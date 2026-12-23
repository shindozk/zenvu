package com.zenvu.app.shindozk.export;

import android.content.Context;
import android.content.SharedPreferences;

import com.zenvu.app.shindozk.core.GpuInfo;
import com.zenvu.app.shindozk.data.Config;

/**
 * Estimativa do tempo de exportação: quadros a renderizar × custo por quadro,
 * calibrado pelo desempenho da GPU/CPU do aparelho e pelas exportações reais
 * já concluídas (média móvel salva em preferências).
 */
public final class ExportEstimator {

    public static final String PREFS = "zenvu_settings";
    static final String KEY_MS_PER_MP = "export_ms_per_mp";

    /** Custo base por megapixel por quadro (ms), antes do fator do aparelho. */
    static final float BASE_MS_PER_MP = 27f;

    private ExportEstimator() { }

    public static int totalFrames(long durationMs, int fps) {
        return Math.max(1, (int) Math.ceil((durationMs / 1000.0) * Math.max(1, fps)));
    }

    public static int fpsOf(Config cfg) {
        return cfg.exportFps == 60 ? 60 : 30;
    }

    /** Tempo total estimado da exportação, em milissegundos. */
    public static long estimateMs(Context ctx, Config cfg, long durationMs) {
        int fps = fpsOf(cfg);
        int frames = totalFrames(durationMs, fps);
        float megapixels = Math.max(0.1f,
                (cfg.getExportWidth() * (float) cfg.getExportHeight()) / 1_000_000f);

        float msPerMp = learnedMsPerMp(ctx);
        if (msPerMp <= 0f) {
            float gpu = GpuInfo.performanceFactor();
            int cores = Runtime.getRuntime().availableProcessors();
            float cpu = cores >= 8 ? 0.95f : cores >= 6 ? 1f : cores >= 4 ? 1.15f : 1.3f;
            msPerMp = BASE_MS_PER_MP * gpu * cpu;
        }

        float msPerFrame = Math.max(6f, msPerMp * megapixels);
        long total = (long) (msPerFrame * frames);
        total += 1800; // preparação, áudio e finalização do MP4
        return Math.max(2000, total);
    }

    static float learnedMsPerMp(Context ctx) {
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            return p.getFloat(KEY_MS_PER_MP, 0f);
        } catch (Throwable t) {
            return 0f;
        }
    }

    /** Guarda o desempenho real medido numa exportação concluída (média móvel). */
    public static void recordMeasured(Context ctx, long elapsedMs, int frames, int w, int h) {
        if (frames < 24 || elapsedMs <= 0 || w <= 0 || h <= 0) return;
        float megapixels = Math.max(0.1f, (w * (float) h) / 1_000_000f);
        float msPerMp = elapsedMs / (float) frames / megapixels;
        if (msPerMp <= 0f || msPerMp > 400f) return;
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            float old = p.getFloat(KEY_MS_PER_MP, 0f);
            float next = old <= 0f ? msPerMp : old * 0.65f + msPerMp * 0.35f;
            p.edit().putFloat(KEY_MS_PER_MP, next).apply();
        } catch (Throwable ignored) { }
    }

    /** "45 s", "2 min 10 s", "1 h 4 min". */
    public static String formatDuration(long ms) {
        long sec = Math.max(1, Math.round(ms / 1000.0));
        if (sec < 60) return sec + " s";
        long min = sec / 60;
        long rest = sec % 60;
        if (min < 60) {
            if (rest == 0) return min + " min";
            return min + " min " + rest + " s";
        }
        long hour = min / 60;
        long minRest = min % 60;
        return minRest == 0 ? hour + " h" : hour + " h " + minRest + " min";
    }
}
