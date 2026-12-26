package com.zenvu.app.shindozk.gpu

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.zenvu.app.shindozk.core.AudioEngine
import com.zenvu.app.shindozk.core.VideoFrameSource
import com.zenvu.app.shindozk.data.ColorUtils
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.EffectClip
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Estado calculado por frame para alimentar os shaders OpenGL ES 3.0 (partículas,
 * fundo, câmera, bloom, aberração cromática, ondas de choque, glitch e flash).
 */
data class FrameUniforms(
    val bassEnergy: Float,
    val pulse: Float,
    val shake: Float,
    val flashAlpha: Float,
    val chromaAmount: Float,
    val highBand: Float,
    val animTime: Float,
    val col1: Int,
    val col2: Int,
    val txNorm: Float,
    val tyNorm: Float,
    val tiltDeg: Float,
    val zoomFactor: Float,
    val bgScale: Float,
    val fxGlitch: Float,
    val fxWave: Float,
    val fxColor: Float,
    val spawnBurstCount: Int,
    val bgBitmap: Bitmap?,
    val centerXNorm: Float,
    val centerYNorm: Float,
    val ringRadii: FloatArray,
    val ringAlphas: FloatArray,
    val frameTimeSec: Float
)

/**
 * Calcula análise espectral, detecção de batida por fluxo espectral, desenha o
 * visualizer vetorial + capa central na camada de visualizer e texto/logo na camada HUD,
 * entregando todos os parâmetros em tempo real para o pipeline GLSL ES 3.0.
 */
@Suppress("DEPRECATION")
class VisualizerOverlayPainter {

    companion object {
        const val MAX_RINGS = 5
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        color = 0xFFFFFFFF.toInt()
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        color = 0xCCFFFFFF.toInt()
    }
    private val path = Path()
    private val path2 = Path()
    private val rf = RectF()

    // Buffers de análise
    private val rawBins = FloatArray(AudioEngine.BINS)
    private val smoothBins = FloatArray(AudioEngine.BINS)
    private val slowBins = FloatArray(AudioEngine.BINS)
    private val slowerBins = FloatArray(AudioEngine.BINS)
    private val peakBins = FloatArray(AudioEngine.BINS)
    private val rawWave = FloatArray(AudioEngine.WAVE_PTS)
    private val smoothWave = FloatArray(AudioEngine.WAVE_PTS)
    private val bands = FloatArray(4)

    // Estado reativo à batida
    private var bassEnergy = 0f
    private var shake = 0f
    private var pulse = 0f
    private var flash = 0f
    private var chroma = 0f
    private var rotAngle = 0f
    private var shakePhase = 0f
    private var lastBeatMs = -1000L
    private var animTime = 0f

    private val prevBins = FloatArray(AudioEngine.BINS)
    private val fluxHistory = FloatArray(48)
    private var fluxIndex = 0
    private var beatEnergy = 0f

    private val ringAge = FloatArray(MAX_RINGS)
    private val ringPower = FloatArray(MAX_RINGS)
    private var ringIndex = 0
    private val ringRadiiOut = FloatArray(MAX_RINGS)
    private val ringAlphasOut = FloatArray(MAX_RINGS)

    // Cache de fundo animado (GIF ou vídeo)
    private var gifMovie: Movie? = null
    private var gifMoviePath: String? = null
    private var gifBitmap: Bitmap? = null
    private var gifTime = -1
    private var gifLoop = true
    private var videoSource: VideoFrameSource? = null

    // Cache de mídia central (imagem ou GIF)
    private var centerImg: Bitmap? = null
    private var centerImgPath: String? = null
    private var centerGifMovie: Movie? = null
    private var centerGifPath: String? = null
    private var centerGifBitmap: Bitmap? = null
    private var centerGifTime = -1
    private var posMsNow = 0L
    private val centerClip = Path()

    // Cache de marca d'água
    private var cachedLogo: Bitmap? = null
    private var cachedLogoPath: String? = null
    private val logoClip = Path()

    // Clipes da timeline
    private var effectList: List<EffectClip>? = null
    private var effectSrc: String? = null
    private var lastFxBurstMs = -1000L

    // Cache de capa circular
    private var lastCoverSource: Bitmap? = null
    private var coverShader: BitmapShader? = null
    private val coverMatrix = Matrix()

    @Volatile
    var exactVideoFrames: Boolean = false

    fun resetState() {
        smoothBins.fill(0f)
        slowBins.fill(0f)
        slowerBins.fill(0f)
        peakBins.fill(0f)
        smoothWave.fill(0f)
        shake = 0f
        pulse = 0f
        flash = 0f
        chroma = 0f
        bassEnergy = 0f
        rotAngle = 0f
        shakePhase = 0f
        animTime = 0f
        lastBeatMs = -1000L
        prevBins.fill(0f)
        fluxHistory.fill(0f)
        fluxIndex = 0
        ringAge.fill(0f)
        ringPower.fill(0f)
        beatEnergy = 0f
        lastFxBurstMs = -1000L
        cachedLogo = null
        cachedLogoPath = null
    }

    fun release() {
        videoSource?.release()
        videoSource = null
    }

    fun renderFrame(
        vizCanvas: Canvas,
        hudCanvas: Canvas,
        w: Int,
        h: Int,
        audio: AudioEngine,
        cfg: Config,
        customBg: Bitmap?,
        customCover: Bitmap?,
        posMs: Long,
        dtSecRaw: Float,
        isPlaying: Boolean
    ): FrameUniforms {
        posMsNow = posMs
        val dtSec = if (dtSecRaw <= 0f || dtSecRaw > 0.1f) 1f / 60f else dtSecRaw
        animTime += dtSec

        // 1. Espectro e suavização
        audio.getSpectrumAt(posMs, rawBins, rawWave, bands)
        val sens = cfg.sensitivity
        val fastMix = (1f - cfg.smoothing).coerceIn(0.08f, 0.65f)
        val slowRate = expSmoothFactor(0.22f, dtSec)
        val slowerRate = expSmoothFactor(0.14f, dtSec)
        for (i in 0 until AudioEngine.BINS) {
            val target = min(1.45f, rawBins[i] * sens)
            val rate60 = if (target > smoothBins[i]) min(0.99f, fastMix * 1.45f) else fastMix * 0.55f
            val rate = expSmoothFactor(rate60, dtSec)
            smoothBins[i] += (target - smoothBins[i]) * rate
            slowBins[i] += (smoothBins[i] - slowBins[i]) * slowRate
            slowerBins[i] += (slowBins[i] - slowerBins[i]) * slowerRate
            if (smoothBins[i] > peakBins[i]) peakBins[i] = smoothBins[i]
            else peakBins[i] = max(0f, peakBins[i] - dtSec * 0.45f)
        }
        val waveRate = expSmoothFactor(0.42f, dtSec)
        for (i in 0 until AudioEngine.WAVE_PTS) {
            val target = (rawWave[i] * sens).coerceIn(-1.4f, 1.4f)
            smoothWave[i] += (target - smoothWave[i]) * waveRate
        }

        // 2. Detecção de batida
        val beatHit = detectBeat(cfg, isPlaying, posMs, dtSec)
        var burstCount = 0
        if (beatHit) {
            if (cfg.particlesEnabled && cfg.particleBurst) burstCount += 16
            if (cfg.shockwave) spawnRing()
        }

        shake *= 0.015.pow(dtSec.toDouble()).toFloat()
        pulse *= 0.045.pow(dtSec.toDouble()).toFloat()
        flash *= 0.025.pow(dtSec.toDouble()).toFloat()
        chroma *= 0.02.pow(dtSec.toDouble()).toFloat()
        shakePhase += dtSec * 52f
        rotAngle += dtSec * (0.12f + bassEnergy * 0.45f) * cfg.rotationSpeed
        for (i in 0 until MAX_RINGS) {
            if (ringAge[i] > 0f) ringAge[i] = max(0f, ringAge[i] - dtSec)
        }

        // 3. Clipes da timeline
        var fxShake = 0f; var fxZoom = 0f; var fxFlash = 0f; var fxChroma = 0f
        var fxSpin = 0f; var fxColor = 0f; var fxGlitch = 0f; var fxWave = 0f; var fxDolly = 0f
        if (cfg.effectClips != effectSrc) {
            effectSrc = cfg.effectClips
            effectList = EffectClip.parse(cfg.effectClips)
        }
        if (posMs < lastFxBurstMs || posMs - lastFxBurstMs > 1000L) {
            lastFxBurstMs = posMs - 200L
        }
        effectList?.forEach { e ->
            if (posMs in e.startMs..e.endMs) {
                val env = e.envelopeAt(posMs)
                when (e.type) {
                    EffectClip.SHAKE -> fxShake = max(fxShake, env)
                    EffectClip.ZOOM -> fxZoom = max(fxZoom, env)
                    EffectClip.FLASH -> fxFlash = max(fxFlash, env)
                    EffectClip.CHROMA -> fxChroma = max(fxChroma, env)
                    EffectClip.SPIN -> fxSpin = max(fxSpin, env)
                    EffectClip.COLOR -> fxColor = max(fxColor, env)
                    EffectClip.GLITCH -> fxGlitch = max(fxGlitch, env)
                    EffectClip.WAVE -> fxWave = max(fxWave, env)
                    EffectClip.DOLLY -> fxDolly = max(fxDolly, env)
                    EffectClip.BURST -> {
                        if (posMs - lastFxBurstMs >= 140L) {
                            lastFxBurstMs = posMs
                            if (cfg.particlesEnabled) {
                                burstCount += max(2, (8 * e.intensity.coerceIn(0.25f, 2.0f)).roundToInt())
                            }
                        }
                    }
                }
            }
        }

        // 4. Fundo resolvido para upload na GPU
        var bgSrc: Bitmap? = null
        if (cfg.useBgImage) {
            bgSrc = when {
                customBg != null -> customBg
                cfg.useAlbumArtAsBg && audio.albumArt != null -> audio.albumArt
                else -> null
            }
        }
        if (cfg.bgMediaKind != Config.BG_MEDIA_NONE && cfg.bgMediaPath.isNotEmpty()) {
            gifLoop = cfg.bgMediaLoop
            val media = if (cfg.bgMediaKind == Config.BG_MEDIA_VIDEO) {
                videoFrame(cfg.bgMediaPath, posMs, cfg.bgMediaLoop)
            } else {
                gifFrame(cfg.bgMediaPath, posMs)
            }
            if (media != null && !media.isRecycled) bgSrc = media
        }

        val bgScale = 1.06f +
            (if (cfg.bassShake) pulse * 0.05f * cfg.zoomPunch else 0f) +
            (if (cfg.bgBeatZoom) pulse * 0.09f * cfg.bgBeatStrength else 0f)

        // 5. Parâmetros de câmera e cor para os shaders
        val centerYNorm = 0.47f + cfg.verticalOffset
        val cx = w * 0.5f
        val cy = h * centerYNorm
        val minDim = min(w, h).toFloat()
        val baseUnit = minDim * cfg.scale

        var zoomFactor = 1f
        var tx = 0f; var ty = 0f; var tilt = 0f
        if (cfg.bassShake) {
            zoomFactor += (pulse * 0.085f * cfg.zoomPunch) + (bassEnergy * 0.028f * cfg.zoomPunch)
            val sh = shake * minDim * 0.016f * cfg.shakeStrength
            tx = sin(shakePhase * 1.13f) * sh
            ty = cos(shakePhase * 0.91f) * sh
            tilt = sin(shakePhase * 0.7f) * shake * 1.1f * cfg.shakeStrength
        }
        if (fxZoom > 0f) {
            zoomFactor += fxZoom * 0.11f * (0.6f + 0.4f * abs(sin(posMs * 0.005)).toFloat())
        }
        if (fxShake > 0f) {
            val sh = fxShake * minDim * 0.02f
            tx += sin(posMs * 0.09).toFloat() * sh
            ty += cos(posMs * 0.075).toFloat() * sh
            tilt += sin(posMs * 0.06).toFloat() * fxShake * 2.5f
        }
        if (fxSpin > 0f) tilt += fxSpin * 22f * sin(posMs * 0.002).toFloat()
        if (fxDolly > 0f) zoomFactor *= (1f - fxDolly * 0.22f)
        if (fxWave > 0f) tilt += sin(posMs * 0.004).toFloat() * fxWave * 9f
        if (fxGlitch > 0f) {
            val jitter = deterministicHash(posMs / 33L) - 0.5f
            tx += jitter * fxGlitch * minDim * 0.025f
        }

        var col1 = cfg.primaryColor
        var col2 = cfg.secondaryColor
        if (fxColor > 0f) {
            col1 = ColorUtils.blend(col1, 0xFFF2A08C.toInt(), (fxColor * 0.75f).coerceIn(0f, 1f))
            col2 = ColorUtils.blend(col2, 0xFF7DE8E0.toInt(), (fxColor * 0.75f).coerceIn(0f, 1f))
        }
        if (cfg.colorOnBeat && pulse > 0.03f) {
            val mix = min(0.8f, pulse * 0.8f)
            col1 = ColorUtils.blend(cfg.primaryColor, cfg.secondaryColor, mix)
            col2 = ColorUtils.blend(cfg.secondaryColor, cfg.primaryColor, mix * 0.7f)
        }

        // 6. Renderiza camada do visualizer (transparente para compor no FBO OpenGL)
        vizCanvas.drawColor(0, PorterDuff.Mode.CLEAR)
        val coverSrc = customCover ?: audio.albumArt
        vizCanvas.save()
        vizCanvas.translate(cx, cy)
        drawVisualizerMode(vizCanvas, w, h, baseUnit, cfg, coverSrc, col1, col2)
        vizCanvas.restore()

        // 7. Renderiza camada HUD (Texto + Marca d'água nítidos no topo)
        hudCanvas.drawColor(0, PorterDuff.Mode.CLEAR)
        if (cfg.showText) drawTextOverlay(hudCanvas, w, h, cfg, audio)
        if (cfg.logoEnabled) drawLogo(hudCanvas, w, h, cfg)

        // 8. Shockwave rings para shader Pass 2
        for (i in 0 until MAX_RINGS) {
            if (cfg.shockwave && ringAge[i] > 0f) {
                val u = 1f - ringAge[i] / 0.55f
                ringRadiiOut[i] = (0.10f + u * 0.70f) * (baseUnit / max(1f, minDim))
                ringAlphasOut[i] = ((1f - u) * (1f - u) * 0.75f * ringPower[i] * cfg.shockwaveStrength)
                    .coerceIn(0f, 1f)
            } else {
                ringRadiiOut[i] = -1f
                ringAlphasOut[i] = 0f
            }
        }

        val beatChroma = if (cfg.chromaticEnabled) chroma * cfg.chromaticStrength else 0f
        val effectiveChroma = max(beatChroma, max(fxChroma, fxGlitch * 0.85f))
        val chromaAmt = if (effectiveChroma > 0.04f) {
            min(0.055f, effectiveChroma * 0.018f)
        } else 0f

        val beatFlashAlpha = if (cfg.beatFlash && flash > 0.02f) {
            min(0.32f, flash * 0.22f)
        } else 0f
        val clipFlashAlpha = if (fxFlash > 0.01f) {
            min(0.45f, fxFlash * 0.34f)
        } else 0f
        val flashAlpha = min(0.48f, max(beatFlashAlpha, clipFlashAlpha))

        val frameTimeSec = if (exactVideoFrames) posMs / 1000f else animTime

        return FrameUniforms(
            bassEnergy = bassEnergy,
            pulse = pulse,
            shake = shake,
            flashAlpha = flashAlpha,
            chromaAmount = chromaAmt,
            highBand = bands[3],
            animTime = animTime,
            col1 = col1,
            col2 = col2,
            txNorm = tx / max(1, w).toFloat(),
            tyNorm = ty / max(1, h).toFloat(),
            tiltDeg = tilt,
            zoomFactor = zoomFactor,
            bgScale = bgScale,
            fxGlitch = fxGlitch,
            fxWave = fxWave,
            fxColor = fxColor,
            spawnBurstCount = burstCount,
            bgBitmap = bgSrc,
            centerXNorm = 0.5f,
            centerYNorm = centerYNorm,
            ringRadii = ringRadiiOut.copyOf(),
            ringAlphas = ringAlphasOut.copyOf(),
            frameTimeSec = frameTimeSec
        )
    }

    private fun detectBeat(cfg: Config, isPlaying: Boolean, posMs: Long, dtSec: Float): Boolean {
        var flux = 0f
        for (i in 0 until AudioEngine.BINS) {
            val d = smoothBins[i] - prevBins[i]
            if (d > 0f) flux += d
            prevBins[i] = smoothBins[i]
        }
        flux /= AudioEngine.BINS

        var mean = 0f
        for (f in fluxHistory) mean += f
        mean /= fluxHistory.size
        var variance = 0f
        for (f in fluxHistory) variance += (f - mean) * (f - mean)
        val std = sqrt(variance / fluxHistory.size)

        fluxHistory[fluxIndex] = flux
        fluxIndex = (fluxIndex + 1) % fluxHistory.size

        if (posMs < lastBeatMs) {
            lastBeatMs = posMs - 200L
        }
        val bassNow = (bands[0] * 0.6f + bands[1] * 0.4f) * cfg.sensitivity
        bassEnergy += (bassNow - bassEnergy) * expSmoothFactor(0.35f, dtSec)

        val k = 1.9f - cfg.beatSensitivity * 1.15f
        val threshold = mean + std * k + 0.0022f
        val refractory = (posMs - lastBeatMs) < 150L

        val hit = isPlaying && flux > threshold && bassNow > 0.10f && !refractory
        if (hit) {
            lastBeatMs = posMs
            val strength = min(1f, (flux / max(0.0001f, threshold)) * 0.42f + bassNow * 0.55f)
            shake = max(shake, max(0.5f, strength))
            pulse = max(pulse, max(0.6f, strength))
            flash = max(flash, 0.8f)
            chroma = max(chroma, max(0.55f, strength))
            beatEnergy = max(beatEnergy, strength)
        }
        beatEnergy *= 0.02.pow(dtSec.toDouble()).toFloat()
        return hit
    }

    private fun spawnRing() {
        ringAge[ringIndex] = 0.55f
        ringPower[ringIndex] = 0.45f + min(0.55f, pulse)
        ringIndex = (ringIndex + 1) % MAX_RINGS
    }

    private fun drawVisualizerMode(
        c: Canvas,
        w: Int,
        h: Int,
        unit: Float,
        cfg: Config,
        coverSrc: Bitmap?,
        col1: Int,
        col2: Int
    ) {
        when (cfg.style) {
            Config.STYLE_TRAP -> drawTrapNation(c, unit, cfg, coverSrc, col1, col2)
            Config.STYLE_CHILL -> drawChillNation(c, w, unit, cfg, col1, col2)
            Config.STYLE_BARS -> drawStudioBars(c, w, unit, cfg, col1, col2)
            Config.STYLE_ORBIT -> drawOrbit(c, unit, cfg, coverSrc, col1, col2)
            Config.STYLE_MIRROR -> drawMirrorWave(c, w, unit, col1, col2)
            Config.STYLE_RINGS -> drawRingsStyle(c, unit, cfg, col1, col2)
            else -> drawNcsRadial(c, unit, cfg, coverSrc, col1, col2)
        }
    }

    private fun drawRingsStyle(c: Canvas, unit: Float, cfg: Config, col1: Int, col2: Int) {
        paint.style = Paint.Style.STROKE
        for (ring in 0 until 4) {
            val band = bands[min(3, ring)] * cfg.sensitivity
            val r = unit * (0.09f + ring * 0.075f) * (0.85f + band * 1.1f)
            paint.strokeWidth = unit * (0.016f - ring * 0.0022f)
            paint.color = ColorUtils.withAlpha(if (ring % 2 == 0) col1 else col2, 200 - ring * 30)
            c.drawCircle(0f, 0f, r, paint)
        }

        paint.style = Paint.Style.FILL
        val dots = 20
        val rr = unit * 0.31f * (1f + bands[1] * 0.30f)
        for (i in 0 until dots) {
            val a = i * PI * 2.0 / dots + rotAngle
            paint.color = ColorUtils.withAlpha(if (i % 2 == 0) col2 else col1, 170)
            c.drawCircle(cos(a).toFloat() * rr, sin(a).toFloat() * rr, unit * 0.008f, paint)
        }
        paint.color = ColorUtils.withAlpha(col1, 210)
        c.drawCircle(0f, 0f, unit * 0.03f + bassEnergy * unit * 0.05f, paint)
    }

    private fun drawNcsRadial(
        c: Canvas,
        unit: Float,
        cfg: Config,
        coverSrc: Bitmap?,
        col1: Int,
        col2: Int
    ) {
        val innerR = unit * 0.21f * cfg.centerSize + pulse * unit * 0.022f
        val maxBarLen = unit * 0.22f
        var bars = cfg.barCount.coerceIn(32, 96)
        if (bars % 2 != 0) bars++
        val strokeW = (2.0 * PI * innerR / bars).toFloat() * 0.44f * cfg.barThickness

        if (cfg.glowEnabled && cfg.glowStrength > 0.02f) {
            val haloR = innerR + maxBarLen * (0.55f + bassEnergy * 0.45f)
            val rg = RadialGradient(
                0f, 0f, max(10f, haloR),
                intArrayOf(
                    ColorUtils.withAlpha(col1, (90 * cfg.glowStrength).roundToInt()),
                    ColorUtils.withAlpha(col2, (32 * cfg.glowStrength).roundToInt()),
                    0x00000000
                ),
                floatArrayOf(0.32f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            paint.style = Paint.Style.FILL
            paint.shader = rg
            c.drawCircle(0f, 0f, haloR, paint)
            paint.shader = null
        }

        val half = bars / 2
        paint.style = Paint.Style.STROKE
        glowPaint.style = Paint.Style.STROKE
        for (i in 0 until bars) {
            val mirror = if (i < half) i else (bars - 1 - i)
            val binF = (mirror / max(1, half - 1).toFloat()) * (AudioEngine.BINS - 6)
            val valS = sampleSmooth(smoothBins, binF)
            val len = max(unit * 0.012f, valS.pow(1.15f) * maxBarLen)
            val ang = (i * (2.0 * PI / bars) - PI / 2.0 + rotAngle).toFloat()
            val cosA = cos(ang)
            val sinA = sin(ang)

            val t = mirror / max(1, half - 1).toFloat()
            val barCol = ColorUtils.blend(col1, col2, t)
            val r0 = innerR + unit * 0.014f
            val r1 = r0 + len

            if (cfg.glowEnabled && cfg.glowStrength > 0.05f) {
                glowPaint.strokeWidth = strokeW * 2.1f
                glowPaint.color = ColorUtils.withAlpha(barCol, (55 * cfg.glowStrength).roundToInt())
                c.drawLine(cosA * r0, sinA * r0, cosA * r1, sinA * r1, glowPaint)
            }

            paint.strokeWidth = strokeW
            paint.color = ColorUtils.withAlpha(barCol, 235)
            c.drawLine(cosA * r0, sinA * r0, cosA * r1, sinA * r1, paint)

            if (valS > 0.25f) {
                val rTip = r1 - min(len * 0.18f, unit * 0.01f)
                paint.color = ColorUtils.withAlpha(0xFFFFFFFF.toInt(), (180 * min(1f, valS)).roundToInt())
                c.drawLine(cosA * rTip, sinA * rTip, cosA * r1, sinA * r1, paint)
            }

            val innerLen = len * 0.20f
            paint.strokeWidth = strokeW * 0.6f
            paint.color = ColorUtils.withAlpha(barCol, 115)
            val ir0 = innerR - unit * 0.008f
            c.drawLine(cosA * ir0, sinA * ir0, cosA * (ir0 - innerLen), sinA * (ir0 - innerLen), paint)
        }

        drawCenterEmblem(c, innerR, cfg, coverSrc, col1)
    }

    private fun drawTrapNation(
        c: Canvas,
        unit: Float,
        cfg: Config,
        coverSrc: Bitmap?,
        col1: Int,
        col2: Int
    ) {
        val baseR = unit * 0.205f * cfg.centerSize + pulse * unit * 0.028f
        val amp = unit * 0.18f

        drawRadialBlob(
            c, baseR, amp * 1.18f, slowerBins, rotAngle * 0.5f,
            ColorUtils.withAlpha(col2, 150), cfg.glowEnabled, cfg.glowStrength
        )
        drawRadialBlob(
            c, baseR, amp * 0.96f, slowBins, rotAngle * 0.5f + 0.08f,
            ColorUtils.withAlpha(col1, 195), false, 0f
        )
        drawRadialBlob(
            c, baseR, amp * 0.72f, smoothBins, rotAngle * 0.5f - 0.05f,
            ColorUtils.withAlpha(ColorUtils.blend(col1, 0xFFFFFFFF.toInt(), 0.45f), 215), false, 0f
        )
        drawRadialBlob(c, baseR, amp * 0.46f, smoothBins, rotAngle * 0.5f, 0xEEFFFFFF.toInt(), false, 0f)
        drawCenterEmblem(c, baseR * 0.98f, cfg, coverSrc, col1)
    }

    private fun drawRadialBlob(
        c: Canvas,
        baseR: Float,
        amp: Float,
        bins: FloatArray,
        rot: Float,
        color: Int,
        glow: Boolean,
        glowStrength: Float
    ) {
        val pts = 72
        val half = pts / 2
        val xs = FloatArray(pts)
        val ys = FloatArray(pts)
        for (i in 0 until pts) {
            val mirror = if (i < half) i else (pts - 1 - i)
            val u = mirror / max(1, half - 1).toFloat()
            val valS = sampleSmooth(bins, u * (AudioEngine.BINS - 8))
            val r = baseR + valS.pow(1.05f) * amp
            val ang = (i * (2.0 * PI / pts) - PI / 2.0 + rot).toFloat()
            xs[i] = cos(ang) * r
            ys[i] = sin(ang) * r
        }

        path.reset()
        path.moveTo((xs[pts - 1] + xs[0]) * 0.5f, (ys[pts - 1] + ys[0]) * 0.5f)
        for (i in 0 until pts) {
            val next = (i + 1) % pts
            path.quadTo(xs[i], ys[i], (xs[i] + xs[next]) * 0.5f, (ys[i] + ys[next]) * 0.5f)
        }
        path.close()

        if (glow && glowStrength > 0.05f) {
            glowPaint.style = Paint.Style.STROKE
            glowPaint.strokeWidth = baseR * 0.22f
            glowPaint.color = ColorUtils.withAlpha(color, (60 * glowStrength).roundToInt())
            c.drawPath(path, glowPaint)
        }
        paint.style = Paint.Style.FILL
        paint.color = color
        c.drawPath(path, paint)
    }

    private fun drawChillNation(c: Canvas, w: Int, unit: Float, cfg: Config, col1: Int, col2: Int) {
        val spanW = w * 0.90f
        val halfW = spanW * 0.5f
        val amp = unit * 0.22f
        val pts = 64

        if (cfg.glowEnabled && cfg.glowStrength > 0.05f) {
            paint.shader = LinearGradient(
                -halfW, -amp, halfW, amp,
                ColorUtils.withAlpha(col1, 135),
                ColorUtils.withAlpha(col2, 135),
                Shader.TileMode.CLAMP
            )
        } else {
            paint.shader = null
            paint.color = ColorUtils.withAlpha(col1, 125)
        }

        path.reset()
        path2.reset()
        val xs = FloatArray(pts)
        val ys = FloatArray(pts)
        for (i in 0 until pts) {
            val u = i / (pts - 1).toFloat()
            val sym = abs(u - 0.5f) * 2f
            val envelope = sin(u * PI).pow(0.75).toFloat()
            val binF = sym * (AudioEngine.BINS - 10)
            val valS = sampleSmooth(smoothBins, binF)
            val wave = sampleSmooth(smoothWave, u * (AudioEngine.WAVE_PTS - 1)) * 0.22f
            xs[i] = -halfW + u * spanW
            ys[i] = max(unit * 0.008f, (valS + abs(wave)) * amp * envelope)
        }

        path.moveTo(xs[0], 0f)
        for (i in 0 until pts - 1) {
            path.quadTo(xs[i], -ys[i], (xs[i] + xs[i + 1]) * 0.5f, (-ys[i] - ys[i + 1]) * 0.5f)
        }
        path.lineTo(xs[pts - 1], 0f)
        for (i in pts - 1 downTo 1) {
            path.quadTo(xs[i], ys[i] * 0.56f, (xs[i] + xs[i - 1]) * 0.5f, (ys[i] + ys[i - 1]) * 0.28f)
        }
        path.close()

        paint.style = Paint.Style.FILL
        c.drawPath(path, paint)
        paint.shader = null

        path2.moveTo(xs[0], -ys[0])
        for (i in 0 until pts - 1) {
            path2.quadTo(xs[i], -ys[i], (xs[i] + xs[i + 1]) * 0.5f, (-ys[i] - ys[i + 1]) * 0.5f)
        }
        if (cfg.glowEnabled && cfg.glowStrength > 0.05f) {
            glowPaint.style = Paint.Style.STROKE
            glowPaint.strokeWidth = unit * 0.022f * cfg.barThickness
            glowPaint.color = ColorUtils.withAlpha(col1, (95 * cfg.glowStrength).roundToInt())
            c.drawPath(path2, glowPaint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = unit * 0.007f * cfg.barThickness
        paint.color = ColorUtils.withAlpha(0xFFFFFFFF.toInt(), 235)
        c.drawPath(path2, paint)

        paint.strokeWidth = unit * 0.003f
        paint.color = ColorUtils.withAlpha(col2, 130)
        c.drawLine(-halfW, 0f, halfW, 0f, paint)
    }

    private fun drawStudioBars(c: Canvas, w: Int, unit: Float, cfg: Config, col1: Int, col2: Int) {
        val bars = (cfg.barCount / 2 + 12).coerceIn(24, 64)
        val totalW = w * 0.86f
        val step = totalW / bars
        val bw = step * 0.58f * min(1.4f, cfg.barThickness)
        val maxH = unit * 0.30f
        val baseY = unit * 0.14f
        val grad = LinearGradient(0f, baseY - maxH, 0f, baseY, col2, col1, Shader.TileMode.CLAMP)

        paint.shader = grad
        paint.style = Paint.Style.FILL
        for (i in 0 until bars) {
            val u = i / max(1, bars - 1).toFloat()
            val sym = abs(u - 0.5f) * 2f
            val binF = sym * (AudioEngine.BINS - 6)
            val valS = sampleSmooth(smoothBins, binF)
            val peak = sampleSmooth(peakBins, binF)
            val bh = max(unit * 0.014f, valS.pow(1.1f) * maxH)
            val x = -totalW * 0.5f + i * step + (step - bw) * 0.5f

            if (cfg.glowEnabled && cfg.glowStrength > 0.05f) {
                glowPaint.style = Paint.Style.FILL
                glowPaint.color = ColorUtils.withAlpha(ColorUtils.blend(col1, col2, sym), (48 * cfg.glowStrength).roundToInt())
                rf.set(x - bw * 0.35f, baseY - bh - bw * 0.35f, x + bw * 1.35f, baseY + bw * 0.2f)
                c.drawRoundRect(rf, bw, bw, glowPaint)
            }

            paint.shader = grad
            rf.set(x, baseY - bh, x + bw, baseY)
            c.drawRoundRect(rf, bw * 0.45f, bw * 0.45f, paint)

            paint.alpha = 60
            rf.set(x, baseY + unit * 0.008f, x + bw, baseY + unit * 0.008f + bh * 0.36f)
            c.drawRoundRect(rf, bw * 0.45f, bw * 0.45f, paint)
            paint.alpha = 255

            paint.shader = null
            paint.color = 0xEEFFFFFF.toInt()
            val pyDot = baseY - max(unit * 0.025f, peak.pow(1.1f) * maxH) - unit * 0.018f
            c.drawCircle(x + bw * 0.5f, pyDot, bw * 0.38f, paint)
        }
        paint.shader = null
    }

    private fun drawOrbit(
        c: Canvas,
        unit: Float,
        cfg: Config,
        coverSrc: Bitmap?,
        col1: Int,
        col2: Int
    ) {
        val baseR = unit * 0.16f * cfg.centerSize + pulse * unit * 0.022f
        for (ring in 0 until 3) {
            val rRing = baseR + unit * (0.065f + ring * 0.068f)
            val e = when (ring) {
                0 -> bands[0]
                1 -> bands[2]
                else -> bands[3]
            }
            val rCol = when (ring) {
                0 -> col1
                1 -> ColorUtils.blend(col1, col2, 0.5f)
                else -> col2
            }
            val pts = 64
            path.reset()
            for (i in 0..pts) {
                val u = i / pts.toFloat()
                val ang = (u * 2.0 * PI + rotAngle * (if (ring % 2 == 0) 1f else -0.7f)).toFloat()
                val wave = sin(u * PI.toFloat() * (4 + ring * 2) + animTime * (2.5f + ring)) * e * unit * 0.042f * cfg.sensitivity
                val r = rRing + wave
                val x = cos(ang) * r
                val y = sin(ang) * r
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()

            if (cfg.glowEnabled && cfg.glowStrength > 0.05f) {
                glowPaint.style = Paint.Style.STROKE
                glowPaint.strokeWidth = unit * 0.022f * cfg.barThickness
                glowPaint.color = ColorUtils.withAlpha(rCol, (65 * cfg.glowStrength).roundToInt())
                c.drawPath(path, glowPaint)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = unit * (0.0085f - ring * 0.0014f) * cfg.barThickness
            paint.color = ColorUtils.withAlpha(rCol, 225 - ring * 35)
            c.drawPath(path, paint)

            val nodes = 2 + ring
            paint.style = Paint.Style.FILL
            for (n in 0 until nodes) {
                val a = rotAngle * (if (ring % 2 == 0) 1.5f else -1.2f) + (n * 2.0 * PI / nodes).toFloat()
                val nr = unit * (0.011f + e * 0.012f)
                paint.color = ColorUtils.withAlpha(0xFFFFFFFF.toInt(), 235)
                c.drawCircle(cos(a) * rRing, sin(a) * rRing, nr, paint)
            }
        }
        drawCenterEmblem(c, baseR, cfg, coverSrc, col1)
    }

    private fun drawMirrorWave(c: Canvas, w: Int, unit: Float, col1: Int, col2: Int) {
        val spanW = w * 0.90f
        val halfW = spanW * 0.5f
        val amp = unit * 0.23f
        val pts = 60
        val xs = FloatArray(pts)
        val ys = FloatArray(pts)
        for (i in 0 until pts) {
            val u = i / (pts - 1).toFloat()
            val env = sin(u * PI).toFloat()
            val binF = abs(u - 0.5f) * 2f * (AudioEngine.BINS - 8)
            val valS = sampleSmooth(smoothBins, binF)
            xs[i] = -halfW + u * spanW
            ys[i] = max(unit * 0.006f, valS * amp * (0.35f + 0.65f * env))
        }

        path.reset()
        path.moveTo(xs[0], -ys[0])
        for (i in 1 until pts) path.lineTo(xs[i], -ys[i])
        for (i in pts - 1 downTo 0) path.lineTo(xs[i], ys[i])
        path.close()

        paint.shader = LinearGradient(
            -halfW, 0f, halfW, 0f,
            ColorUtils.withAlpha(col1, 185),
            ColorUtils.withAlpha(col2, 185),
            Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.FILL
        c.drawPath(path, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = unit * (0.005f + pulse * 0.006f)
        paint.color = ColorUtils.withAlpha(0xFFFFFFFF.toInt(), 230)
        c.drawLine(-halfW, 0f, halfW, 0f, paint)
    }

    private fun drawCenterEmblem(c: Canvas, radius: Float, cfg: Config, coverSrc: Bitmap?, col1: Int) {
        if (!cfg.showCenterCover || radius <= 1f) return
        val isCenterGif = cfg.centerImagePath.lowercase(Locale.US).endsWith(".gif")
        val custom = if (isCenterGif) centerMedia(cfg) else (if (cfg.centerImagePath.isNotEmpty() && coverSrc != null && !coverSrc.isRecycled) coverSrc else centerMedia(cfg))
        if (custom != null && !custom.isRecycled) {
            paint.style = Paint.Style.FILL
            paint.shader = null
            paint.color = 0xFF0A0C12.toInt()
            c.drawCircle(0f, 0f, radius, paint)

            val scale = (radius * 2f) / min(custom.width, custom.height)
            val dw = custom.width * scale
            val dh = custom.height * scale
            rf.set(-dw * 0.5f, -dh * 0.5f, dw * 0.5f, dh * 0.5f)
            centerClip.reset()
            centerClip.addCircle(0f, 0f, radius, Path.Direction.CW)
            c.save()
            c.clipPath(centerClip)
            imgPaint.alpha = 255
            imgPaint.shader = null
            c.drawBitmap(custom, null, rf, imgPaint)
            c.restore()

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = max(2f, radius * 0.045f)
            paint.color = ColorUtils.withAlpha(ColorUtils.blend(col1, 0xFFFFFFFF.toInt(), 0.55f), 220)
            c.drawCircle(0f, 0f, radius, paint)
            paint.style = Paint.Style.FILL
            return
        }

        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = 0xFF0A0C12.toInt()
        c.drawCircle(0f, 0f, radius, paint)

        if (coverSrc != null && !coverSrc.isRecycled) {
            if (coverSrc !== lastCoverSource || coverShader == null) {
                lastCoverSource = coverSrc
                coverShader = BitmapShader(coverSrc, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            val bw = coverSrc.width.toFloat()
            val bh = coverSrc.height.toFloat()
            val scale = (radius * 2f) / min(bw, bh)
            coverMatrix.reset()
            coverMatrix.postTranslate(-bw * 0.5f, -bh * 0.5f)
            coverMatrix.postScale(scale, scale)
            coverShader?.setLocalMatrix(coverMatrix)
            imgPaint.shader = coverShader
            imgPaint.alpha = 255
            c.drawCircle(0f, 0f, radius, imgPaint)
            imgPaint.shader = null
        } else {
            paint.shader = RadialGradient(
                0f, -radius * 0.25f, radius * 1.25f,
                intArrayOf(ColorUtils.blend(cfg.bgColor, col1, 0.36f), cfg.bgColor),
                null,
                Shader.TileMode.CLAMP
            )
            c.drawCircle(0f, 0f, radius, paint)
            paint.shader = null
        }

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(2f, radius * 0.045f)
        paint.color = ColorUtils.withAlpha(ColorUtils.blend(col1, 0xFFFFFFFF.toInt(), 0.55f), 220)
        c.drawCircle(0f, 0f, radius, paint)
    }

    private fun drawTextOverlay(c: Canvas, w: Int, h: Int, cfg: Config, audio: AudioEngine) {
        val title = cfg.titleText.trim().ifEmpty { audio.title }
        val artist = cfg.artistText.trim().ifEmpty { audio.artist }
        if (title.isEmpty() && artist.isEmpty()) return

        val unit = min(w, h).toFloat()
        val titleSz = unit * 0.056f * cfg.textSize
        val artistSz = unit * 0.030f * cfg.textSize
        val fontIdx = cfg.textFont.coerceIn(0, Config.TEXT_FONT_NAMES.lastIndex)
        textPaint.typeface = Typeface.create(
            Config.TEXT_FONT_FAMILIES[fontIdx],
            if (Config.TEXT_FONT_ITALIC[fontIdx]) Typeface.ITALIC else Typeface.NORMAL
        )
        textPaint.textSize = titleSz
        subTextPaint.textSize = artistSz

        val baseY = when (cfg.textPosition) {
            Config.TEXT_TOP -> h * 0.14f
            Config.TEXT_CENTER -> h * (0.49f + cfg.verticalOffset)
            else -> h * 0.83f
        }

        textPaint.setShadowLayer(unit * 0.025f, 0f, 2f, 0xAA000000.toInt())
        subTextPaint.setShadowLayer(unit * 0.015f, 0f, 1f, 0xAA000000.toInt())

        val outlineStyle = cfg.textStyle == 1
        val neonStyle = cfg.textStyle == 2
        if (outlineStyle) {
            textPaint.style = Paint.Style.STROKE
            textPaint.strokeWidth = titleSz * 0.035f
            textPaint.clearShadowLayer()
        } else if (neonStyle) {
            textPaint.setShadowLayer(titleSz * 0.28f, 0f, 0f, ColorUtils.withAlpha(cfg.primaryColor, 220))
        }

        if (title.isNotEmpty()) {
            val shownTitle = fitText(title, textPaint, w * 0.84f)
            textPaint.color = 0xFFFFFFFF.toInt()
            var sc = 1f
            var dx = 0f
            var rot = 0f
            var alpha = 255
            when (cfg.textAnim) {
                1 -> sc = 1f + pulse * 0.07f
                2 -> sc = 1f + 0.05f * abs(sin(animTime * 3.2f))
                3 -> alpha = 140 + (115 * abs(sin(animTime * 1.6f))).toInt()
                4 -> dx = sin(animTime * 1.4f) * unit * 0.025f
                5 -> {
                    val flick = 0.5f + 0.5f * abs(sin(animTime * 4f))
                    textPaint.setShadowLayer(
                        unit * (0.02f + 0.03f * flick), 0f, 0f,
                        ColorUtils.withAlpha(cfg.primaryColor, (200 * flick).toInt())
                    )
                    alpha = 200 + (55 * flick).toInt()
                }
                6 -> {
                    dx = sin(animTime * 37f) * unit * 0.012f
                    alpha = 200 + (55 * abs(sin(animTime * 9f))).toInt()
                }
                7 -> rot = sin(animTime * 2f) * 4f
                8 -> sc = 1f + 0.12f * abs(sin(animTime * 1.2f))
                else -> if (cfg.textBeat && pulse > 0.02f) sc = 1f + pulse * 0.05f
            }

            textPaint.alpha = alpha
            c.save()
            c.translate(dx, 0f)
            c.rotate(rot, w * 0.5f, baseY)
            c.scale(sc, sc, w * 0.5f, baseY)
            c.drawText(shownTitle, w * 0.5f, baseY, textPaint)
            c.restore()
            textPaint.alpha = 255

            if (outlineStyle) {
                textPaint.style = Paint.Style.FILL
                textPaint.color = ColorUtils.withAlpha(cfg.primaryColor, 90)
                c.save()
                c.translate(dx, 0f)
                c.scale(sc, sc, w * 0.5f, baseY)
                c.drawText(shownTitle, w * 0.5f, baseY, textPaint)
                c.restore()
            }
            textPaint.style = Paint.Style.FILL
        }

        if (artist.isNotEmpty()) {
            val shownArtist = fitText(artist.uppercase(Locale.getDefault()), subTextPaint, w * 0.80f)
            subTextPaint.letterSpacing = 0.14f
            subTextPaint.color = ColorUtils.withAlpha(0xFFFFFFFF.toInt(), 200)
            c.drawText(shownArtist, w * 0.5f, baseY + artistSz * 1.48f, subTextPaint)
            subTextPaint.letterSpacing = 0f
        }
        textPaint.clearShadowLayer()
        subTextPaint.clearShadowLayer()
    }

    private fun drawLogo(c: Canvas, w: Int, h: Int, cfg: Config) {
        if (cfg.logoPath.isEmpty()) return
        if (cachedLogoPath != cfg.logoPath) {
            cachedLogoPath = cfg.logoPath
            cachedLogo = try { BitmapFactory.decodeFile(cfg.logoPath) } catch (_: Throwable) { null }
        }
        val logo = cachedLogo ?: return
        if (logo.isRecycled) return

        val margin = min(w, h) * 0.045f
        val maxSide = min(w, h) * 0.16f * cfg.logoSize
        val scale = min(maxSide / max(1, logo.width), maxSide / max(1, logo.height))
        val lw = logo.width * scale
        val lh = logo.height * scale

        val left = cfg.logoPosition == Config.LOGO_TOP_LEFT || cfg.logoPosition == Config.LOGO_BOTTOM_LEFT
        val top = cfg.logoPosition == Config.LOGO_TOP_LEFT || cfg.logoPosition == Config.LOGO_TOP_RIGHT
        val x = if (left) margin else w - margin - lw
        val y = if (top) margin else h - margin - lh

        imgPaint.isFilterBitmap = true
        imgPaint.alpha = (cfg.logoOpacity.coerceIn(0.05f, 1f) * 255f).toInt()
        rf.set(x, y, x + lw, y + lh)
        val radius = min(lw, lh) * 0.5f * cfg.logoCorner.coerceIn(0f, 1f)
        if (radius > 0.5f) {
            logoClip.reset()
            logoClip.addRoundRect(rf, radius, radius, Path.Direction.CW)
            c.save()
            c.clipPath(logoClip)
            c.drawBitmap(logo, null, rf, imgPaint)
            c.restore()
        } else {
            c.drawBitmap(logo, null, rf, imgPaint)
        }
        imgPaint.alpha = 255
    }

    private fun gifFrame(path: String, posMs: Long): Bitmap? {
        if (gifMoviePath != path) {
            gifMoviePath = path
            gifMovie = try { Movie.decodeFile(path) } catch (_: Throwable) { null }
            gifBitmap = null
            gifTime = -1
        }
        val m = gifMovie ?: return null
        val gw = m.width()
        val gh = m.height()
        if (gw <= 0 || gh <= 0) return null
        val dur = m.duration()
        var t = if (dur > 0) (posMs % dur).toInt() else 0
        if (!gifLoop && dur > 0 && posMs > dur) t = dur - 1
        if (gifBitmap == null || gifBitmap?.width != gw || gifBitmap?.height != gh) {
            gifBitmap = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888)
            gifTime = -1
        }
        val bmp = gifBitmap ?: return null
        if (t != gifTime) {
            gifTime = t
            val gc = Canvas(bmp)
            gc.drawColor(0, PorterDuff.Mode.CLEAR)
            m.setTime(t)
            m.draw(gc, 0f, 0f)
        }
        return bmp
    }

    private fun centerMedia(cfg: Config): Bitmap? {
        val p = cfg.centerImagePath
        if (p.isEmpty()) return null
        if (p.lowercase(Locale.US).endsWith(".gif")) return centerGifFrame(p)
        if (p != centerImgPath) {
            centerImgPath = p
            centerImg = try { BitmapFactory.decodeFile(p) } catch (_: Throwable) { null }
        }
        return centerImg
    }

    private fun centerGifFrame(path: String): Bitmap? {
        if (centerGifPath != path) {
            centerGifPath = path
            centerGifMovie = try { Movie.decodeFile(path) } catch (_: Throwable) { null }
            centerGifBitmap = null
            centerGifTime = -1
        }
        val m = centerGifMovie ?: return null
        val gw = m.width()
        val gh = m.height()
        if (gw <= 0 || gh <= 0) return null
        val dur = m.duration()
        val t = if (dur > 0) (posMsNow % dur).toInt() else 0
        if (centerGifBitmap == null || centerGifBitmap?.width != gw || centerGifBitmap?.height != gh) {
            centerGifBitmap = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888)
            centerGifTime = -1
        }
        val bmp = centerGifBitmap ?: return null
        if (t != centerGifTime) {
            centerGifTime = t
            val gc = Canvas(bmp)
            gc.drawColor(0, PorterDuff.Mode.CLEAR)
            m.setTime(t)
            m.draw(gc, 0f, 0f)
        }
        return bmp
    }

    private fun videoFrame(path: String, posMs: Long, loop: Boolean): Bitmap? {
        if (videoSource == null) videoSource = VideoFrameSource()
        return videoSource?.get(path, posMs, exactVideoFrames, loop)
    }

    private fun fitText(s: String, p: Paint, maxW: Float): String {
        if (p.measureText(s) <= maxW) return s
        val ell = "…"
        var end = s.length
        while (end > 3 && p.measureText(s.substring(0, end) + ell) > maxW) end--
        return s.substring(0, end) + ell
    }

    private fun expSmoothFactor(rateAt60: Float, dtSec: Float): Float {
        val clamped = rateAt60.coerceIn(0f, 0.9999f)
        return (1f - (1f - clamped).pow(dtSec * 60f)).coerceIn(0f, 1f)
    }

    private fun deterministicHash(step: Long): Float {
        var x = step * 0x9E3779B97F4A7C15UL.toLong()
        x = (x xor (x ushr 30)) * (-0x40A7B892E31B1A47L)
        x = (x xor (x ushr 27)) * (-0x6B2FB644EC9C6A01L)
        x = x xor (x ushr 31)
        return ((x ushr 40) and 0xFFFFFFL).toFloat() / 0x1000000L.toFloat()
    }

    private fun sampleSmooth(arr: FloatArray, idx: Float): Float {
        val maxIdx = arr.size - 1
        if (idx <= 0f) return arr[0]
        if (idx >= maxIdx) return arr[maxIdx]
        val i0 = idx.toInt()
        val f = idx - i0
        return arr[i0] * (1f - f) + arr[i0 + 1] * f
    }
}
