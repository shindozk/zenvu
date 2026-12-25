package com.zenvu.app.shindozk.export

import android.content.Context
import com.zenvu.app.shindozk.core.GpuInfo
import com.zenvu.app.shindozk.data.Config
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Estimativa de tempo de exportação calibrada pelo desempenho GPU/CPU e pela
 * média móvel medida nas exportações anteriores do aparelho.
 */
object ExportEstimator {

    const val PREFS = "zenvu_settings"
    private const val KEY_MS_PER_MP = "export_ms_per_mp"
    private const val BASE_MS_PER_MP = 18f

    fun totalFrames(durationMs: Long, fps: Int): Int =
        max(1, ceil((durationMs / 1000.0) * max(1, fps)).toInt())

    fun fpsOf(cfg: Config): Int = if (cfg.exportFps == 60) 60 else 30

    fun estimateMs(ctx: Context, cfg: Config, durationMs: Long): Long {
        val fps = fpsOf(cfg)
        val frames = totalFrames(durationMs, fps)
        val megapixels = max(0.1f, (cfg.getExportWidth() * cfg.getExportHeight().toFloat()) / 1_000_000f)

        var msPerMp = learnedMsPerMp(ctx)
        if (msPerMp <= 0f) {
            val gpu = GpuInfo.performanceFactor()
            val cores = Runtime.getRuntime().availableProcessors()
            val cpu = when {
                cores >= 8 -> 0.95f
                cores >= 6 -> 1.0f
                cores >= 4 -> 1.15f
                else -> 1.3f
            }
            msPerMp = BASE_MS_PER_MP * gpu * cpu
        }
        val msPerFrame = max(4.5f, msPerMp * megapixels)
        val total = (msPerFrame * frames).toLong() + 1800L
        return max(2000L, total)
    }

    private fun learnedMsPerMp(ctx: Context): Float {
        return try {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_MS_PER_MP, 0f)
        } catch (_: Throwable) {
            0f
        }
    }

    fun recordMeasured(ctx: Context, elapsedMs: Long, frames: Int, w: Int, h: Int) {
        if (frames < 24 || elapsedMs <= 0 || w <= 0 || h <= 0) return
        val megapixels = max(0.1f, (w * h.toFloat()) / 1_000_000f)
        val msPerMp = elapsedMs / frames.toFloat() / megapixels
        if (msPerMp <= 0f || msPerMp > 400f) return
        try {
            val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val old = p.getFloat(KEY_MS_PER_MP, 0f)
            val next = if (old <= 0f) msPerMp else old * 0.65f + msPerMp * 0.35f
            p.edit().putFloat(KEY_MS_PER_MP, next).apply()
        } catch (_: Throwable) {
        }
    }

    fun formatDuration(ms: Long): String {
        val sec = max(1L, (ms / 1000.0).roundToLong())
        if (sec < 60L) return "$sec s"
        val min = sec / 60L
        val rest = sec % 60L
        if (min < 60L) return if (rest == 0L) "$min min" else "$min min $rest s"
        val hour = min / 60L
        val minRest = min % 60L
        return if (minRest == 0L) "$hour h" else "$hour h $minRest min"
    }
}
