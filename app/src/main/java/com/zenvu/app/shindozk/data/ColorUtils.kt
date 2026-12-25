package com.zenvu.app.shindozk.data

import android.content.Context
import android.os.Build
import kotlin.math.roundToInt

/**
 * Paleta e utilitários de cor compartilhados entre o motor OpenGL ES 3.0 e o Compose Material You.
 */
data class StudioPaletteSeed(
    val primary: Int,
    val tertiary: Int,
    val background: Int
)

object ColorUtils {
    fun withAlpha(color: Int, alpha: Int): Int {
        val a = alpha.coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    fun blend(c1: Int, c2: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val a1 = (c1 ushr 24) and 0xFF
        val r1 = (c1 ushr 16) and 0xFF
        val g1 = (c1 ushr 8) and 0xFF
        val b1 = c1 and 0xFF
        val a2 = (c2 ushr 24) and 0xFF
        val r2 = (c2 ushr 16) and 0xFF
        val g2 = (c2 ushr 8) and 0xFF
        val b2 = c2 and 0xFF
        val a = (a1 + (a2 - a1) * f).roundToInt()
        val r = (r1 + (r2 - r1) * f).roundToInt()
        val g = (g1 + (g2 - g1) * f).roundToInt()
        val b = (b1 + (b2 - b1) * f).roundToInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun resolveDynamicSeed(ctx: Context, accentIdx: Int): StudioPaletteSeed {
        val fallbackPrimary = when (accentIdx.coerceIn(0, 3)) {
            1 -> 0xFF4D8BFF.toInt()
            2 -> 0xFFFF5C8A.toInt()
            3 -> 0xFF3DDC97.toInt()
            else -> 0xFF9D7BFF.toInt()
        }
        val fallbackTertiary = when (accentIdx.coerceIn(0, 3)) {
            1 -> 0xFF22D3EE.toInt()
            2 -> 0xFFFFB86B.toInt()
            3 -> 0xFFD9F26B.toInt()
            else -> 0xFFE6BADA.toInt()
        }
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                val p = ctx.getColor(android.R.color.system_accent1_200)
                val t = ctx.getColor(android.R.color.system_accent3_200)
                return StudioPaletteSeed(p, t, 0xFF0A0B0F.toInt())
            } catch (_: Throwable) {
            }
        }
        return StudioPaletteSeed(fallbackPrimary, fallbackTertiary, 0xFF0A0B0F.toInt())
    }
}
