package com.zenvu.app.shindozk.gpu

import android.graphics.Bitmap
import android.opengl.GLES30
import com.zenvu.app.shindozk.data.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Sistema de partículas GPU OpenGL ES 3.0 (GL_POINTS com shaders customizados por estilo:
 * Poeira, Faíscas, Bokeh, Estrelas, Chuva, Órbita e Confete).
 */
class GlParticlePass {

    companion object {
        const val MAX_PARTICLES = 200
        // Stride: x, y, size, r, g, b, a, extra (angle/mode)
        private const val FLOATS_PER_VERTEX = 8
    }

    private val rng = Random(42L)
    private val px = FloatArray(MAX_PARTICLES)
    private val py = FloatArray(MAX_PARTICLES)
    private val pvx = FloatArray(MAX_PARTICLES)
    private val pvy = FloatArray(MAX_PARTICLES)
    private val pSize = FloatArray(MAX_PARTICLES)
    private val pLife = FloatArray(MAX_PARTICLES)
    private val pMaxLife = FloatArray(MAX_PARTICLES)
    private val pDepth = FloatArray(MAX_PARTICLES)
    private val pIsBurst = BooleanArray(MAX_PARTICLES)

    private var activeCount = 0
    private var lastW = 0
    private var lastH = 0

    private var program = 0
    private var vbo = 0
    private val vertexArray = FloatArray(MAX_PARTICLES * FLOATS_PER_VERTEX)
    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertexArray.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private var uResolutionLoc = 0
    private var uStyleLoc = 0
    private var uTimeLoc = 0
    private var uHighBandLoc = 0

    fun initGl() {
        val vertSrc = """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in float aSize;
            layout(location = 2) in vec4 aColor;
            layout(location = 3) in float aExtra;
            uniform vec2 uResolution;
            out vec4 vColor;
            out float vExtra;
            void main() {
                vec2 ndc = (aPos / uResolution) * 2.0 - 1.0;
                ndc.y = -ndc.y;
                gl_Position = vec4(ndc, 0.0, 1.0);
                gl_PointSize = max(2.0, aSize);
                vColor = aColor;
                vExtra = aExtra;
            }
        """.trimIndent()

        val fragSrc = """
            #version 300 es
            precision mediump float;
            in vec4 vColor;
            in float vExtra;
            uniform int uStyle;
            uniform float uTime;
            uniform float uHighBand;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_PointCoord - vec2(0.5);
                float d = length(uv) * 2.0;
                float alpha = 0.0;
                if (uStyle == 2) {
                    // Bokeh: soft ring + translucent core
                    float outer = smoothstep(1.0, 0.72, d);
                    float ring = smoothstep(0.55, 0.85, d) * 0.45 + 0.55;
                    alpha = outer * ring * 0.55;
                } else if (uStyle == 1) {
                    // Sparks: directional hot core
                    float ang = vExtra;
                    mat2 rot = mat2(cos(ang), -sin(ang), sin(ang), cos(ang));
                    vec2 ruv = rot * uv;
                    float streak = length(vec2(ruv.x * 0.85, ruv.y * 2.4)) * 2.0;
                    alpha = smoothstep(1.0, 0.08, streak);
                } else if (uStyle == 3) {
                    // Stars: 4-point cross + soft halo
                    float cross = exp(-abs(uv.x) * 14.0) * exp(-abs(uv.y) * 4.5)
                                + exp(-abs(uv.y) * 14.0) * exp(-abs(uv.x) * 4.5);
                    float halo = smoothstep(1.0, 0.0, d) * 0.6;
                    alpha = clamp(cross + halo, 0.0, 1.0);
                } else if (uStyle == 4) {
                    // Rain: vertical streak
                    float streak = length(vec2(uv.x * 4.2, uv.y * 0.9)) * 2.0;
                    alpha = smoothstep(1.0, 0.1, streak) * 0.85;
                } else if (uStyle == 6) {
                    // Confetti: rotating rectangle
                    float ang = vExtra;
                    mat2 rot = mat2(cos(ang), -sin(ang), sin(ang), cos(ang));
                    vec2 ruv = abs(rot * uv);
                    if (ruv.x > 0.42 || ruv.y > 0.22) discard;
                    alpha = 1.0;
                } else {
                    // Dust / Orbit: smooth Gaussian glow point
                    alpha = smoothstep(1.0, 0.1, d);
                }
                if (alpha <= 0.005) discard;
                fragColor = vec4(vColor.rgb, vColor.a * alpha);
            }
        """.trimIndent()

        program = GlShaderUtils.linkProgram(vertSrc, fragSrc)
        uResolutionLoc = GLES30.glGetUniformLocation(program, "uResolution")
        uStyleLoc = GLES30.glGetUniformLocation(program, "uStyle")
        uTimeLoc = GLES30.glGetUniformLocation(program, "uTime")
        uHighBandLoc = GLES30.glGetUniformLocation(program, "uHighBand")

        val bufs = IntArray(1)
        GLES30.glGenBuffers(1, bufs, 0)
        vbo = bufs[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertexArray.size * 4, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    fun releaseGl() {
        if (program != 0) {
            GLES30.glDeleteProgram(program)
            program = 0
        }
        if (vbo != 0) {
            GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
            vbo = 0
        }
    }

    fun reset() {
        activeCount = 0
    }

    fun spawnBurst(w: Int, h: Int, cfg: Config, count: Int) {
        if (w <= 0 || h <= 0) return
        val cx = w * 0.5f
        val cy = h * (0.47f + cfg.verticalOffset)
        val limit = min(MAX_PARTICLES, activeCount + count)
        for (i in activeCount until limit) {
            val ang = rng.nextDouble() * PI * 2.0
            val spd = (120f + rng.nextFloat() * 240f) * cfg.particleSpeed
            px[i] = cx + cos(ang).toFloat() * (min(w, h) * 0.14f)
            py[i] = cy + sin(ang).toFloat() * (min(w, h) * 0.14f)
            pvx[i] = cos(ang).toFloat() * spd
            pvy[i] = sin(ang).toFloat() * spd
            pDepth[i] = 0.8f + rng.nextFloat() * 0.6f
            pSize[i] = 2.2f + rng.nextFloat() * 4.4f
            pMaxLife[i] = 0.85f + rng.nextFloat() * 0.7f
            pLife[i] = pMaxLife[i]
            pIsBurst[i] = true
        }
        activeCount = limit
    }

    private fun seed(w: Int, h: Int, cfg: Config) {
        activeCount = min(MAX_PARTICLES, (68 * max(0.2f, cfg.particleDensity)).roundToInt())
        for (i in 0 until activeCount) {
            respawnAmbient(i, w, h, true)
        }
    }

    private fun respawnAmbient(i: Int, w: Int, h: Int, randomY: Boolean) {
        px[i] = rng.nextFloat() * w
        py[i] = if (randomY) rng.nextFloat() * h else (h + 24f)
        pDepth[i] = 0.35f + rng.nextFloat() * 0.9f
        pvx[i] = (rng.nextFloat() - 0.5f) * 28f * pDepth[i]
        pvy[i] = -(22f + rng.nextFloat() * 48f) * pDepth[i]
        pSize[i] = 1.8f + rng.nextFloat() * 4.6f
        pMaxLife[i] = 4f + rng.nextFloat() * 6f
        pLife[i] = if (randomY) rng.nextFloat() * pMaxLife[i] else pMaxLife[i]
        pIsBurst[i] = false
    }

    fun updateAndDraw(
        w: Int,
        h: Int,
        cfg: Config,
        dt: Float,
        animTime: Float,
        bassEnergy: Float,
        pulse: Float,
        highBand: Float,
        isPlaying: Boolean,
        col1: Int,
        col2: Int
    ) {
        if (program == 0 || vbo == 0 || w <= 0 || h <= 0) return

        if (w != lastW || h != lastH) {
            lastW = w
            lastH = h
            if (activeCount == 0) seed(w, h, cfg)
        }

        val desired = min(MAX_PARTICLES, (68 * max(0.2f, cfg.particleDensity)).roundToInt())
        while (activeCount < desired) {
            respawnAmbient(activeCount, w, h, true)
            activeCount++
        }

        val bassBoost = if (isPlaying) (1f + bassEnergy * 2.4f + pulse * 1.8f) else 0.45f
        val unitScale = min(w, h) / 720f

        var i = activeCount - 1
        while (i >= 0) {
            val spdMul = cfg.particleSpeed * (if (pIsBurst[i]) 1f else bassBoost)
            if (cfg.particleStyle == Config.PARTICLE_RAIN && !pIsBurst[i]) {
                py[i] += absVelocity(pvy[i]) * dt * spdMul * 2.6f
                px[i] += pvx[i] * 0.25f * dt
            } else {
                px[i] += pvx[i] * dt * spdMul
                py[i] += pvy[i] * dt * spdMul
            }
            pLife[i] -= dt

            if (pIsBurst[i]) {
                val drag = 0.45.pow(dt.toDouble()).toFloat()
                pvx[i] *= drag
                pvy[i] *= drag
                if (pLife[i] <= 0f) {
                    activeCount--
                    if (i < activeCount) {
                        px[i] = px[activeCount]
                        py[i] = py[activeCount]
                        pvx[i] = pvx[activeCount]
                        pvy[i] = pvy[activeCount]
                        pSize[i] = pSize[activeCount]
                        pLife[i] = pLife[activeCount]
                        pMaxLife[i] = pMaxLife[activeCount]
                        pDepth[i] = pDepth[activeCount]
                        pIsBurst[i] = pIsBurst[activeCount]
                    }
                    i--
                    continue
                }
            } else {
                val outBounds = if (cfg.particleStyle == Config.PARTICLE_RAIN) {
                    py[i] > h + 40f || pLife[i] <= 0f
                } else {
                    py[i] < -40f || px[i] < -40f || px[i] > w + 40f || pLife[i] <= 0f
                }
                if (outBounds) {
                    if (activeCount > desired) {
                        activeCount--
                        i--
                        continue
                    }
                    respawnAmbient(i, w, h, false)
                    if (cfg.particleStyle == Config.PARTICLE_RAIN) py[i] = -20f
                }
            }
            i--
        }

        val count = activeCount
        if (count <= 0) return

        val c1 = FloatArray(3)
        val c2 = FloatArray(3)
        GlShaderUtils.colorToRgb(col1, c1)
        GlShaderUtils.colorToRgb(col2, c2)

        for (idx in 0 until count) {
            val lifeFrac = (pLife[idx] / max(0.01f, pMaxLife[idx])).coerceIn(0f, 1f)
            val fade = if (pIsBurst[idx]) lifeFrac else sin(lifeFrac * PI).toFloat()
            val sz = pSize[idx] * unitScale

            var drawX = px[idx]
            var drawY = py[idx]
            var pointSize = sz * 2.4f
            var alpha = fade * 0.72f
            var extra = 0f

            when (cfg.particleStyle) {
                Config.PARTICLE_BOKEH -> {
                    pointSize = sz * (7.5f + pDepth[idx] * 5f)
                    alpha = fade * 0.34f
                }
                Config.PARTICLE_SPARKS -> {
                    pointSize = sz * (3.2f + bassBoost * 1.1f)
                    alpha = fade * 0.9f
                    extra = kotlin.math.atan2(pvy[idx], pvx[idx])
                }
                Config.PARTICLE_RAIN -> {
                    pointSize = sz * (5.5f + pDepth[idx] * 3f)
                    alpha = fade * 0.58f
                }
                Config.PARTICLE_ORBIT -> {
                    val ang = animTime * 0.7f + idx * 0.5f
                    val r = min(w, h) * (0.12f + (idx % 5) * 0.055f)
                    drawX = w * 0.5f + cos(ang) * r
                    drawY = h * (0.47f + cfg.verticalOffset) + sin(ang) * r
                    pointSize = sz * (2.2f + pDepth[idx] * 1.4f)
                    alpha = fade * 0.85f
                }
                Config.PARTICLE_CONFETTI -> {
                    pointSize = sz * 3.8f
                    alpha = fade * 0.88f
                    extra = animTime * (1.5f + (idx % 3)) + idx
                }
                Config.PARTICLE_STARS -> {
                    val twinkle = (0.55 + 0.45 * sin(animTime * 6f + idx * 1.7f)).toFloat()
                    pointSize = sz * 4.2f
                    alpha = (fade * twinkle * (0.65f + highBand * 0.45f)).coerceIn(0f, 1f)
                }
                else -> {
                    pointSize = sz * 2.5f
                    alpha = fade * 0.62f
                }
            }

            val base = idx * FLOATS_PER_VERTEX
            vertexArray[base] = drawX
            vertexArray[base + 1] = drawY
            vertexArray[base + 2] = pointSize

            when (idx % 3) {
                0 -> {
                    vertexArray[base + 3] = c1[0]
                    vertexArray[base + 4] = c1[1]
                    vertexArray[base + 5] = c1[2]
                }
                1 -> {
                    vertexArray[base + 3] = c2[0]
                    vertexArray[base + 4] = c2[1]
                    vertexArray[base + 5] = c2[2]
                }
                else -> {
                    vertexArray[base + 3] = 1f
                    vertexArray[base + 4] = 1f
                    vertexArray[base + 5] = 1f
                }
            }
            vertexArray[base + 6] = alpha
            vertexArray[base + 7] = extra
        }

        vertexBuffer.clear()
        vertexBuffer.put(vertexArray, 0, count * FLOATS_PER_VERTEX)
        vertexBuffer.position(0)

        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)

        GLES30.glUseProgram(program)
        GLES30.glUniform2f(uResolutionLoc, w.toFloat(), h.toFloat())
        GLES30.glUniform1i(uStyleLoc, cfg.particleStyle)
        GLES30.glUniform1f(uTimeLoc, animTime)
        GLES30.glUniform1f(uHighBandLoc, highBand)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, count * FLOATS_PER_VERTEX * 4, vertexBuffer)

        val stride = FLOATS_PER_VERTEX * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 1, GLES30.GL_FLOAT, false, stride, 8)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 1, GLES30.GL_FLOAT, false, stride, 28)

        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, count)

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glDisableVertexAttribArray(2)
        GLES30.glDisableVertexAttribArray(3)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun absVelocity(v: Float): Float = if (v < 0f) -v else v
}
