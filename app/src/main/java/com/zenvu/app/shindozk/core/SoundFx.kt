package com.zenvu.app.shindozk.core

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sons táteis sintetizados em PCM/WAV no cache local e reproduzidos via SoundPool.
 */
class SoundFx(ctx: Context) {

    companion object {
        const val TAP = 0
        const val TICK = 1
        const val TOGGLE_ON = 2
        const val TOGGLE_OFF = 3
        const val CHIP = 4
        const val SHEET_OPEN = 5
        const val SHEET_CLOSE = 6
        const val OPEN = 7
        const val SUCCESS = 8
        const val ERROR = 9
        const val SLIDER = 10
        const val DELETE = 11
        const val EXPORT = 12

        private val NAMES = arrayOf(
            "tap", "tick", "on", "off", "chip", "open", "close", "project",
            "success", "error", "slider", "delete", "export"
        )
        private const val SR = 22050
    }

    private var pool: SoundPool?
    private val ids: IntArray
    @Volatile
    var enabled: Boolean = true

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        pool = SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build()
        ids = IntArray(NAMES.size)

        val dir = File(ctx.cacheDir, "zenvu_sfx")
        if (!dir.exists()) dir.mkdirs()
        for (i in NAMES.indices) {
            val f = File(dir, "${NAMES[i]}.wav")
            if (!f.exists() || f.length() < 100L) {
                writeWav(f, render(i))
            }
            ids[i] = pool?.load(f.absolutePath, 1) ?: 0
        }
    }

    fun play(sound: Int) {
        val p = pool ?: return
        if (!enabled || sound !in ids.indices) return
        try {
            p.play(ids[sound], 0.55f, 0.55f, 1, 0, 1f)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            pool?.release()
        } catch (_: Throwable) {
        }
        pool = null
    }

    private fun mix(durSec: Float) = IntArray(max(1, (durSec * SR).toInt()))

    private fun sine(out: IntArray, startSec: Float, freq: Float, durSec: Float, amp: Float, decay: Float) {
        val start = (startSec * SR).toInt()
        val n = (durSec * SR).toInt()
        for (i in 0 until n) {
            val idx = start + i
            if (idx !in out.indices) continue
            val t = i / SR.toFloat()
            val env = exp(-t / decay) * (1f - i / n.toFloat())
            out[idx] += (sin(2.0 * PI * freq * t) * env * amp * 32000.0).toInt()
        }
    }

    private fun sweep(out: IntArray, startSec: Float, f0: Float, f1: Float, durSec: Float, amp: Float, decay: Float) {
        val start = (startSec * SR).toInt()
        val n = (durSec * SR).toInt()
        var phase = 0.0
        for (i in 0 until n) {
            val idx = start + i
            if (idx !in out.indices) continue
            val t = i / SR.toFloat()
            val u = i / n.toFloat()
            val f = f0 + (f1 - f0) * u
            phase += 2.0 * PI * f / SR
            val env = exp(-t / decay) * (1f - u)
            out[idx] += (sin(phase) * env * amp * 32000.0).toInt()
        }
    }

    private fun noise(out: IntArray, startSec: Float, durSec: Float, amp: Float, decay: Float) {
        val start = (startSec * SR).toInt()
        val n = (durSec * SR).toInt()
        val rng = Random(7)
        for (i in 0 until n) {
            val idx = start + i
            if (idx !in out.indices) continue
            val t = i / SR.toFloat()
            val env = exp(-t / decay) * (1f - i / n.toFloat())
            out[idx] += ((rng.nextFloat() * 2f - 1f) * env * amp * 32000f).toInt()
        }
    }

    private fun render(sound: Int): IntArray {
        return when (sound) {
            TAP -> mix(0.05f).also {
                sine(it, 0f, 1050f, 0.03f, 0.30f, 0.006f)
                sine(it, 0f, 2100f, 0.012f, 0.10f, 0.003f)
            }
            TICK -> mix(0.03f).also { sine(it, 0f, 2200f, 0.018f, 0.16f, 0.004f) }
            TOGGLE_ON -> mix(0.13f).also {
                sine(it, 0f, 540f, 0.06f, 0.22f, 0.02f)
                sine(it, 0.045f, 810f, 0.075f, 0.22f, 0.025f)
            }
            TOGGLE_OFF -> mix(0.13f).also {
                sine(it, 0f, 810f, 0.06f, 0.20f, 0.02f)
                sine(it, 0.045f, 470f, 0.075f, 0.20f, 0.025f)
            }
            CHIP -> mix(0.06f).also { sine(it, 0f, 1450f, 0.04f, 0.20f, 0.008f) }
            SHEET_OPEN -> mix(0.18f).also {
                sweep(it, 0f, 260f, 980f, 0.16f, 0.16f, 0.05f)
                noise(it, 0f, 0.09f, 0.025f, 0.02f)
            }
            SHEET_CLOSE -> mix(0.16f).also { sweep(it, 0f, 900f, 240f, 0.14f, 0.14f, 0.04f) }
            OPEN -> mix(0.30f).also {
                sine(it, 0f, 392f, 0.16f, 0.20f, 0.05f)
                sine(it, 0.05f, 587f, 0.20f, 0.18f, 0.06f)
            }
            SUCCESS -> mix(0.34f).also {
                sine(it, 0f, 523f, 0.14f, 0.18f, 0.04f)
                sine(it, 0.07f, 659f, 0.14f, 0.18f, 0.045f)
                sine(it, 0.14f, 784f, 0.18f, 0.20f, 0.06f)
            }
            ERROR -> mix(0.18f).also {
                sine(it, 0f, 190f, 0.09f, 0.30f, 0.03f)
                sine(it, 0.07f, 150f, 0.10f, 0.28f, 0.035f)
            }
            SLIDER -> mix(0.025f).also { sine(it, 0f, 2700f, 0.014f, 0.10f, 0.003f) }
            DELETE -> mix(0.20f).also { sweep(it, 0f, 380f, 110f, 0.18f, 0.30f, 0.05f) }
            EXPORT -> mix(0.32f).also {
                sweep(it, 0f, 300f, 1100f, 0.28f, 0.16f, 0.08f)
                sine(it, 0.16f, 880f, 0.12f, 0.12f, 0.04f)
            }
            else -> mix(0.05f)
        }
    }

    private fun writeWav(f: File, mix: IntArray) {
        val pcm = ShortArray(mix.size) { i -> max(-32768, min(32767, mix[i])).toShort() }
        val dataLen = pcm.size * 2
        try {
            DataOutputStream(FileOutputStream(f)).use { o ->
                writeAscii(o, "RIFF")
                writeIntLE(o, 36 + dataLen)
                writeAscii(o, "WAVE")
                writeAscii(o, "fmt ")
                writeIntLE(o, 16)
                writeShortLE(o, 1)
                writeShortLE(o, 1)
                writeIntLE(o, SR)
                writeIntLE(o, SR * 2)
                writeShortLE(o, 2)
                writeShortLE(o, 16)
                writeAscii(o, "data")
                writeIntLE(o, dataLen)
                for (s in pcm) {
                    val v = s.toInt()
                    o.write(v and 0xFF)
                    o.write((v shr 8) and 0xFF)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun writeAscii(o: DataOutputStream, s: String) {
        for (c in s) o.write(c.code)
    }

    private fun writeIntLE(o: DataOutputStream, v: Int) {
        o.write(v and 0xFF)
        o.write((v shr 8) and 0xFF)
        o.write((v shr 16) and 0xFF)
        o.write((v shr 24) and 0xFF)
    }

    private fun writeShortLE(o: DataOutputStream, v: Int) {
        o.write(v and 0xFF)
        o.write((v shr 8) and 0xFF)
    }
}
