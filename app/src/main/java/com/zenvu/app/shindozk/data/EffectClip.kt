package com.zenvu.app.shindozk.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Clipe de efeito posicionado na linha do tempo (estilo CapCut).
 * Aplicado pelo renderizador GPU somente durante [startMs, endMs].
 */
data class EffectClip(
    var type: Int,
    var startMs: Long,
    var endMs: Long,
    var intensity: Float = 0.30f,
    var fadeMs: Long = 0L
) {
    fun name(): String = NAMES[type.coerceIn(0, NAMES.lastIndex)]

    fun colorInt(): Int = COLORS[type.coerceIn(0, COLORS.lastIndex)]

    /**
     * Smoothstep time-bounded envelope in [0, 1] scaled by [intensity].
     * When [fadeMs] is 0, picks an automatic crisp fade (up to 180 ms or 22% of clip length).
     */
    fun envelopeAt(posMs: Long): Float {
        if (posMs < startMs || posMs > endMs) return 0f
        val len = max(1L, endMs - startMs).toFloat()
        val fade = if (fadeMs > 0L) {
            min(len * 0.5f, fadeMs.toFloat())
        } else {
            min(len * 0.22f, 180f)
        }
        val env = if (fade <= 0.5f) {
            1f
        } else {
            val fromStart = (posMs - startMs).toFloat()
            val fromEnd = (endMs - posMs).toFloat()
            val tIn = (fromStart / fade).coerceIn(0f, 1f)
            val tOut = (fromEnd / fade).coerceIn(0f, 1f)
            val sIn = tIn * tIn * (3f - 2f * tIn)
            val sOut = tOut * tOut * (3f - 2f * tOut)
            min(sIn, sOut)
        }
        return env * intensity.coerceIn(0.1f, 2.0f)
    }

    companion object {
        const val SHAKE = 0
        const val ZOOM = 1
        const val FLASH = 2
        const val CHROMA = 3
        const val SPIN = 4
        const val BURST = 5
        const val COLOR = 6
        const val GLITCH = 7
        const val WAVE = 8
        const val DOLLY = 9

        val NAMES = arrayOf(
            "Shake", "Zoom", "Flash", "Cromático", "Giro",
            "Partículas", "Cor", "Glitch", "Onda", "Dolly"
        )

        val COLORS = intArrayOf(
            0xFFC9A7FF.toInt(),
            0xFFD9F26B.toInt(),
            0xFFF2A08C.toInt(),
            0xFF7DE8E0.toInt(),
            0xFFFFB86B.toInt(),
            0xFFB8A1FF.toInt(),
            0xFFF28AB2.toInt(),
            0xFFFF6B9A.toInt(),
            0xFF8BE8C0.toInt(),
            0xFFFFD166.toInt()
        )

        val CATEGORIES = arrayOf("Todos", "Movimento", "Luz", "Distorção", "Estilo")

        val EFFECT_CATEGORY = intArrayOf(
            1, // Shake -> Movimento
            1, // Zoom -> Movimento
            2, // Flash -> Luz
            3, // Cromático -> Distorção
            1, // Giro -> Movimento
            4, // Partículas -> Estilo
            2, // Cor -> Luz
            3, // Glitch -> Distorção
            3, // Onda -> Distorção
            1  // Dolly -> Movimento
        )

        fun parse(raw: String?): MutableList<EffectClip> {
            val list = mutableListOf<EffectClip>()
            if (raw.isNullOrEmpty()) return list
            for (part in raw.split(";")) {
                val f = part.split(",")
                if (f.size < 3) continue
                try {
                    val type = f[0].toInt()
                    val start = max(0L, f[1].toLong())
                    val end = max(start + 1L, f[2].toLong())
                    val intensity = if (f.size >= 4) f[3].toFloat().coerceIn(0.1f, 2.0f) else 0.30f
                    val fadeMs = if (f.size >= 5) f[4].toLong().coerceIn(0L, 2000L) else 0L
                    list.add(EffectClip(type, start, end, intensity, fadeMs))
                } catch (_: Exception) {
                }
            }
            return list
        }

        fun serialize(list: List<EffectClip>): String {
            return list.joinToString(";") { e ->
                val s = e.startMs.coerceAtLeast(0L)
                val end = max(s + 1L, e.endMs)
                val inten = e.intensity.coerceIn(0.1f, 2.0f)
                val fade = e.fadeMs.coerceIn(0L, 2000L)
                if (abs(inten - 0.30f) < 0.005f && fade == 0L) {
                    "${e.type},$s,$end"
                } else {
                    "${e.type},$s,$end,${String.format(Locale.US, "%.2f", inten)},$fade"
                }
            }
        }

        /**
         * Assigns each EffectClip to the lowest horizontal lane (0, 1, 2, ...) where it does not
         * overlap in time with any earlier clip on that same lane, matching CapCut multi-track lanes.
         */
        fun assignLanes(clips: List<EffectClip>): List<Int> {
            if (clips.isEmpty()) return emptyList()
            val laneIntervals = mutableListOf<MutableList<Pair<Long, Long>>>()
            val result = ArrayList<Int>(clips.size)
            for (clip in clips) {
                val s = clip.startMs
                val e = maxOf(s + 1L, clip.endMs)
                var placedLane = -1
                for (laneIdx in laneIntervals.indices) {
                    val occupied = laneIntervals[laneIdx]
                    val overlaps = occupied.any { (os, oe) -> s < oe && e > os }
                    if (!overlaps) {
                        occupied.add(s to e)
                        placedLane = laneIdx
                        break
                    }
                }
                if (placedLane < 0) {
                    laneIntervals.add(mutableListOf(s to e))
                    placedLane = laneIntervals.lastIndex
                }
                result.add(placedLane)
            }
            return result
        }
    }
}

