package com.zenvu.app.shindozk.data

/**
 * Clipe de efeito posicionado na linha do tempo (estilo CapCut).
 * Aplicado pelo renderizador GPU somente durante [startMs, endMs].
 */
data class EffectClip(
    var type: Int,
    var startMs: Long,
    var endMs: Long
) {
    fun name(): String = NAMES[type.coerceIn(0, NAMES.lastIndex)]

    fun colorInt(): Int = COLORS[type.coerceIn(0, COLORS.lastIndex)]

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
                if (f.size != 3) continue
                try {
                    list.add(EffectClip(f[0].toInt(), f[1].toLong(), f[2].toLong()))
                } catch (_: Exception) {
                }
            }
            return list
        }

        fun serialize(list: List<EffectClip>): String {
            return list.joinToString(";") { e ->
                "${e.type},${e.startMs.coerceAtLeast(0L)},${e.endMs}"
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

