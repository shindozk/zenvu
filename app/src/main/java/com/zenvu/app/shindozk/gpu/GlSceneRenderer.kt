package com.zenvu.app.shindozk.gpu

import android.graphics.Bitmap
import android.graphics.Canvas
import android.opengl.GLES30
import android.opengl.GLUtils
import com.zenvu.app.shindozk.core.AudioEngine
import com.zenvu.app.shindozk.data.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.max

/**
 * Motor gráfico OpenGL ES 3.0 multi-pass do Zenvu:
 * - Pass 1 (FBO): Fundo animado + imagem/GIF/vídeo com desfoque GPU (9-tap blur),
 *   dim e vinheta + Partículas GPU (`GL_POINTS`) + Visualizer vetorial;
 * - Pass 2 (Post-Process Shader): Câmera reativa (shake/zoom/rotação/dolly/wave),
 *   bloom/glow radial, aberração cromática RGB, 5 ondas de choque expansivas,
 *   glitch scanlines, tint reativo, flash de batida e granulação cinematográfica;
 * - Pass 3: Sobreposição nítida HUD (Título, Artista e Marca d'água).
 */
class GlSceneRenderer {

    private val overlayPainter = VisualizerOverlayPainter()
    private val particlePass = GlParticlePass()

    private var initialized = false
    private var width = 0
    private var height = 0

    // Shaders & Programs
    private var bgProgram = 0
    private var blitProgram = 0
    private var postProgram = 0

    // Quad VBO: pos.x, pos.y, bitmapUv.x, bitmapUv.y, fboUv.x, fboUv.y
    private var quadVbo = 0
    private val quadBuffer: FloatBuffer = GlShaderUtils.createFloatBuffer(
        floatArrayOf(
            -1f, -1f,  0f, 1f,  0f, 0f,
             1f, -1f,  1f, 1f,  1f, 0f,
            -1f,  1f,  0f, 0f,  0f, 1f,
             1f,  1f,  1f, 0f,  1f, 1f
        )
    )

    // FBO + textures
    private var sceneFbo = 0
    private var sceneTex = 0
    private var fboW = 0
    private var fboH = 0

    private var bgTex = 0
    private var bgTexW = 0
    private var bgTexH = 0
    private var lastUploadedBg: Bitmap? = null

    private var vizTex = 0
    private var vizTexW = 0
    private var vizTexH = 0

    private var hudTex = 0
    private var hudTexW = 0
    private var hudTexH = 0

    // Offscreen bitmaps for vector visualizer & crisp HUD overlay
    private var vizBitmap: Bitmap? = null
    private var vizCanvas: Canvas? = null
    private var hudBitmap: Bitmap? = null
    private var hudCanvas: Canvas? = null

    private val rgbTmp = FloatArray(3)

    // Uniform locations - bgProgram
    private var bgUHasTex = 0
    private var bgUTex = 0
    private var bgUBgSize = 0
    private var bgUViewSize = 0
    private var bgUBgScale = 0
    private var bgUBlur = 0
    private var bgUDim = 0
    private var bgUVignette = 0
    private var bgUAnimBg = 0
    private var bgUTime = 0
    private var bgUBass = 0
    private var bgUPulse = 0
    private var bgUBgColor = 0
    private var bgUCol1 = 0
    private var bgUCol2 = 0

    // Uniform locations - blitProgram
    private var blitUTex = 0

    // Uniform locations - postProgram
    private var postUTex = 0
    private var postUAspect = 0
    private var postUTime = 0
    private var postUShake = 0
    private var postUTiltRad = 0
    private var postUZoom = 0
    private var postUChroma = 0
    private var postUBloom = 0
    private var postUFlash = 0
    private var postUGlitch = 0
    private var postUWave = 0
    private var postUGrain = 0
    private var postUTint = 0
    private var postUCol1 = 0
    private var postUCol2 = 0
    private var postUCenter = 0
    private var postURingRadii = 0
    private var postURingAlphas = 0

    var exactVideoFrames: Boolean
        get() = overlayPainter.exactVideoFrames
        set(value) {
            overlayPainter.exactVideoFrames = value
        }

    fun initGl() {
        if (initialized) return
        bgProgram = GlShaderUtils.linkProgram(FULLSCREEN_VERT, BG_FRAG)
        blitProgram = GlShaderUtils.linkProgram(FULLSCREEN_VERT, BLIT_FRAG)
        postProgram = GlShaderUtils.linkProgram(FULLSCREEN_VERT, POST_FRAG)

        // bg uniforms
        bgUHasTex = GLES30.glGetUniformLocation(bgProgram, "uHasTex")
        bgUTex = GLES30.glGetUniformLocation(bgProgram, "uTex")
        bgUBgSize = GLES30.glGetUniformLocation(bgProgram, "uBgSize")
        bgUViewSize = GLES30.glGetUniformLocation(bgProgram, "uViewSize")
        bgUBgScale = GLES30.glGetUniformLocation(bgProgram, "uBgScale")
        bgUBlur = GLES30.glGetUniformLocation(bgProgram, "uBlur")
        bgUDim = GLES30.glGetUniformLocation(bgProgram, "uDim")
        bgUVignette = GLES30.glGetUniformLocation(bgProgram, "uVignette")
        bgUAnimBg = GLES30.glGetUniformLocation(bgProgram, "uAnimBg")
        bgUTime = GLES30.glGetUniformLocation(bgProgram, "uTime")
        bgUBass = GLES30.glGetUniformLocation(bgProgram, "uBass")
        bgUPulse = GLES30.glGetUniformLocation(bgProgram, "uPulse")
        bgUBgColor = GLES30.glGetUniformLocation(bgProgram, "uBgColor")
        bgUCol1 = GLES30.glGetUniformLocation(bgProgram, "uCol1")
        bgUCol2 = GLES30.glGetUniformLocation(bgProgram, "uCol2")

        // blit uniforms
        blitUTex = GLES30.glGetUniformLocation(blitProgram, "uTex")

        // post uniforms
        postUTex = GLES30.glGetUniformLocation(postProgram, "uTex")
        postUAspect = GLES30.glGetUniformLocation(postProgram, "uAspect")
        postUTime = GLES30.glGetUniformLocation(postProgram, "uTime")
        postUShake = GLES30.glGetUniformLocation(postProgram, "uShake")
        postUTiltRad = GLES30.glGetUniformLocation(postProgram, "uTiltRad")
        postUZoom = GLES30.glGetUniformLocation(postProgram, "uZoom")
        postUChroma = GLES30.glGetUniformLocation(postProgram, "uChroma")
        postUBloom = GLES30.glGetUniformLocation(postProgram, "uBloom")
        postUFlash = GLES30.glGetUniformLocation(postProgram, "uFlash")
        postUGlitch = GLES30.glGetUniformLocation(postProgram, "uGlitch")
        postUWave = GLES30.glGetUniformLocation(postProgram, "uWave")
        postUGrain = GLES30.glGetUniformLocation(postProgram, "uGrain")
        postUTint = GLES30.glGetUniformLocation(postProgram, "uTint")
        postUCol1 = GLES30.glGetUniformLocation(postProgram, "uCol1")
        postUCol2 = GLES30.glGetUniformLocation(postProgram, "uCol2")
        postUCenter = GLES30.glGetUniformLocation(postProgram, "uCenter")
        postURingRadii = GLES30.glGetUniformLocation(postProgram, "uRingRadii")
        postURingAlphas = GLES30.glGetUniformLocation(postProgram, "uRingAlphas")

        val bufs = IntArray(1)
        GLES30.glGenBuffers(1, bufs, 0)
        quadVbo = bufs[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, 24 * 4, quadBuffer, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)

        bgTex = GlShaderUtils.createTexture()
        vizTex = GlShaderUtils.createTexture()
        hudTex = GlShaderUtils.createTexture()

        particlePass.initGl()
        initialized = true
    }

    fun resize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        width = w
        height = h
        if (initialized) ensureFboAndOverlays(w, h)
    }

    fun resetState() {
        overlayPainter.resetState()
        particlePass.reset()
        lastUploadedBg = null
    }

    fun releaseGl() {
        particlePass.releaseGl()
        overlayPainter.release()
        if (bgProgram != 0) GLES30.glDeleteProgram(bgProgram)
        if (blitProgram != 0) GLES30.glDeleteProgram(blitProgram)
        if (postProgram != 0) GLES30.glDeleteProgram(postProgram)
        if (quadVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(quadVbo), 0)
        if (sceneFbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(sceneFbo), 0)
        val texs = listOf(sceneTex, bgTex, vizTex, hudTex).filter { it != 0 }.toIntArray()
        if (texs.isNotEmpty()) GLES30.glDeleteTextures(texs.size, texs, 0)
        bgProgram = 0; blitProgram = 0; postProgram = 0
        quadVbo = 0; sceneFbo = 0; sceneTex = 0
        bgTex = 0; vizTex = 0; hudTex = 0
        fboW = 0; fboH = 0; bgTexW = 0; bgTexH = 0; vizTexW = 0; vizTexH = 0; hudTexW = 0; hudTexH = 0
        vizBitmap?.recycle(); vizBitmap = null; vizCanvas = null
        hudBitmap?.recycle(); hudBitmap = null; hudCanvas = null
        initialized = false
    }

    fun renderFrame(
        w: Int,
        h: Int,
        audio: AudioEngine,
        cfg: Config,
        customBg: Bitmap?,
        customCover: Bitmap?,
        posMs: Long,
        dtSec: Float,
        isPlaying: Boolean,
        targetFbo: Int = 0,
        screenW: Int = w,
        screenH: Int = h
    ) {
        if (w <= 0 || h <= 0) return
        if (!initialized) initGl()
        ensureFboAndOverlays(w, h)

        val vc = vizCanvas ?: return
        val hc = hudCanvas ?: return
        val vb = vizBitmap ?: return
        val hb = hudBitmap ?: return

        val uniforms = overlayPainter.renderFrame(
            vizCanvas = vc,
            hudCanvas = hc,
            w = w,
            h = h,
            audio = audio,
            cfg = cfg,
            customBg = customBg,
            customCover = customCover,
            posMs = posMs,
            dtSecRaw = dtSec,
            isPlaying = isPlaying
        )

        if (uniforms.spawnBurstCount > 0) {
            particlePass.spawnBurst(w, h, cfg, uniforms.spawnBurstCount)
        }

        // Upload textura de fundo se alterada ou se mídia animada (GIF/vídeo)
        val bgBmp = uniforms.bgBitmap
        var hasBgTex = false
        if (bgBmp != null && !bgBmp.isRecycled) {
            hasBgTex = true
            val isDynamicMedia = cfg.bgMediaKind != Config.BG_MEDIA_NONE
            if (bgBmp !== lastUploadedBg || isDynamicMedia || bgBmp.width != bgTexW || bgBmp.height != bgTexH) {
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bgTex)
                if (bgBmp.width == bgTexW && bgBmp.height == bgTexH) {
                    GLUtils.texSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0, bgBmp)
                } else {
                    GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bgBmp, 0)
                    bgTexW = bgBmp.width
                    bgTexH = bgBmp.height
                }
                lastUploadedBg = bgBmp
            }
        }

        // Upload texturas de visualizer e HUD
        uploadDynamicBitmap(vizTex, vb, vizTexW, vizTexH) { nw, nh -> vizTexW = nw; vizTexH = nh }
        uploadDynamicBitmap(hudTex, hb, hudTexW, hudTexH) { nw, nh -> hudTexW = nw; hudTexH = nh }

        // ============================================================
        // PASS 1: Fundo + Partículas GPU + Visualizer -> sceneFbo
        // ============================================================
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneFbo)
        GLES30.glViewport(0, 0, w, h)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glClearColor(0f, 0f, 0f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)

        // 1a. Background shader (blur + dim + radial glow + vignette)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glUseProgram(bgProgram)
        GLES30.glUniform1i(bgUHasTex, if (hasBgTex) 1 else 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bgTex)
        GLES30.glUniform1i(bgUTex, 0)
        GLES30.glUniform2f(bgUBgSize, max(1, bgTexW).toFloat(), max(1, bgTexH).toFloat())
        GLES30.glUniform2f(bgUViewSize, w.toFloat(), h.toFloat())
        GLES30.glUniform1f(bgUBgScale, uniforms.bgScale)
        GLES30.glUniform1f(bgUBlur, if (hasBgTex) cfg.bgBlur else 0f)
        GLES30.glUniform1f(bgUDim, if (hasBgTex) cfg.bgDim.coerceIn(0f, 0.92f) else 0f)
        GLES30.glUniform1f(bgUVignette, cfg.vignette)
        GLES30.glUniform1i(bgUAnimBg, if (cfg.animatedBg) 1 else 0)
        GLES30.glUniform1f(bgUTime, uniforms.frameTimeSec)
        GLES30.glUniform1f(bgUBass, uniforms.bassEnergy)
        GLES30.glUniform1f(bgUPulse, uniforms.pulse)

        GlShaderUtils.colorToRgb(cfg.bgColor, rgbTmp)
        GLES30.glUniform3f(bgUBgColor, rgbTmp[0], rgbTmp[1], rgbTmp[2])
        GlShaderUtils.colorToRgb(uniforms.col1, rgbTmp)
        GLES30.glUniform3f(bgUCol1, rgbTmp[0], rgbTmp[1], rgbTmp[2])
        GlShaderUtils.colorToRgb(uniforms.col2, rgbTmp)
        GLES30.glUniform3f(bgUCol2, rgbTmp[0], rgbTmp[1], rgbTmp[2])
        drawQuad()

        // 1b. Partículas GPU
        if (cfg.particlesEnabled || uniforms.spawnBurstCount > 0) {
            particlePass.updateAndDraw(
                w = w,
                h = h,
                cfg = cfg,
                dt = if (dtSec <= 0f || dtSec > 0.1f) 1f / 60f else dtSec,
                animTime = uniforms.frameTimeSec,
                bassEnergy = uniforms.bassEnergy,
                pulse = uniforms.pulse,
                highBand = uniforms.highBand,
                isPlaying = isPlaying,
                col1 = uniforms.col1,
                col2 = uniforms.col2
            )
        }

        // 1c. Visualizer vetorial alpha-composto no FBO
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUseProgram(blitProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, vizTex)
        GLES30.glUniform1i(blitUTex, 0)
        drawQuad()

        // ============================================================
        // PASS 2: Pós-processamento GPU -> targetFbo (tela ou MediaCodec)
        // ============================================================
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, targetFbo)
        GLES30.glViewport(0, 0, screenW, screenH)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glUseProgram(postProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneTex)
        GLES30.glUniform1i(postUTex, 0)
        GLES30.glUniform1f(postUAspect, w / max(1, h).toFloat())
        GLES30.glUniform1f(postUTime, uniforms.frameTimeSec)
        GLES30.glUniform2f(postUShake, uniforms.txNorm, uniforms.tyNorm)
        GLES30.glUniform1f(postUTiltRad, (uniforms.tiltDeg * PI / 180.0).toFloat())
        GLES30.glUniform1f(postUZoom, uniforms.zoomFactor)
        GLES30.glUniform1f(postUChroma, uniforms.chromaAmount)
        GLES30.glUniform1f(postUBloom, if (cfg.glowEnabled) cfg.glowStrength else 0f)
        GLES30.glUniform1f(postUFlash, uniforms.flashAlpha)
        GLES30.glUniform1f(postUGlitch, uniforms.fxGlitch)
        GLES30.glUniform1f(postUWave, uniforms.fxWave)
        GLES30.glUniform1f(postUGrain, if (cfg.grainEnabled) cfg.grainAmount else 0f)
        GLES30.glUniform1f(postUTint, uniforms.fxColor)
        GlShaderUtils.colorToRgb(uniforms.col1, rgbTmp)
        GLES30.glUniform3f(postUCol1, rgbTmp[0], rgbTmp[1], rgbTmp[2])
        GlShaderUtils.colorToRgb(uniforms.col2, rgbTmp)
        GLES30.glUniform3f(postUCol2, rgbTmp[0], rgbTmp[1], rgbTmp[2])
        GLES30.glUniform2f(postUCenter, uniforms.centerXNorm, uniforms.centerYNorm)
        GLES30.glUniform1fv(postURingRadii, VisualizerOverlayPainter.MAX_RINGS, uniforms.ringRadii, 0)
        GLES30.glUniform1fv(postURingAlphas, VisualizerOverlayPainter.MAX_RINGS, uniforms.ringAlphas, 0)
        drawQuad()

        // ============================================================
        // PASS 3: HUD Overlay nítido (Texto + Marca d'água)
        // ============================================================
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUseProgram(blitProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hudTex)
        GLES30.glUniform1i(blitUTex, 0)
        drawQuad()
    }

    fun captureRgbBitmap(w: Int, h: Int): Bitmap? {
        if (w <= 0 || h <= 0) return null
        val buf = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
        GLES30.glFinish()
        GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        val raw = IntArray(w * h)
        buf.asIntBuffer().get(raw)
        val flipped = IntArray(w * h)
        for (y in 0 until h) {
            val srcRow = (h - 1 - y) * w
            val dstRow = y * w
            for (x in 0 until w) {
                val rgba = raw[srcRow + x]
                // GL_RGBA little-endian int -> ABGR in ByteOrder.nativeOrder() -> ARGB
                val r = rgba and 0xFF
                val g = (rgba ushr 8) and 0xFF
                val b = (rgba ushr 16) and 0xFF
                val a = (rgba ushr 24) and 0xFF
                flipped[dstRow + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(flipped, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun uploadDynamicBitmap(
        texId: Int,
        bmp: Bitmap,
        curW: Int,
        curH: Int,
        onResized: (Int, Int) -> Unit
    ) {
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        if (bmp.width == curW && bmp.height == curH) {
            GLUtils.texSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0, bmp)
        } else {
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
            onResized(bmp.width, bmp.height)
        }
    }

    private fun ensureFboAndOverlays(w: Int, h: Int) {
        if (vizBitmap == null || vizBitmap?.width != w || vizBitmap?.height != h) {
            vizBitmap?.recycle()
            vizBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            vizCanvas = Canvas(vizBitmap!!)
        }
        if (hudBitmap == null || hudBitmap?.width != w || hudBitmap?.height != h) {
            hudBitmap?.recycle()
            hudBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            hudCanvas = Canvas(hudBitmap!!)
        }

        if (fboW == w && fboH == h && sceneFbo != 0 && sceneTex != 0) return

        if (sceneFbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(sceneFbo), 0)
        if (sceneTex != 0) GLES30.glDeleteTextures(1, intArrayOf(sceneTex), 0)

        sceneTex = GlShaderUtils.createTexture()
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneTex)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, w, h, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null
        )

        val fbos = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        sceneFbo = fbos[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneFbo)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0,
            GLES30.GL_TEXTURE_2D, sceneTex, 0
        )
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        fboW = w
        fboH = h
    }

    private fun drawQuad() {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo)
        val stride = 6 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, 8)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 16)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glDisableVertexAttribArray(2)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    companion object {
        private val FULLSCREEN_VERT = """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aBmpUv;
            layout(location = 2) in vec2 aFboUv;
            out vec2 vBmpUv;
            out vec2 vFboUv;
            void main() {
                gl_Position = vec4(aPos, 0.0, 1.0);
                vBmpUv = aBmpUv;
                vFboUv = aFboUv;
            }
        """.trimIndent()

        private val BG_FRAG = """
            #version 300 es
            precision mediump float;
            in vec2 vBmpUv;
            in vec2 vFboUv;
            uniform int uHasTex;
            uniform sampler2D uTex;
            uniform vec2 uBgSize;
            uniform vec2 uViewSize;
            uniform float uBgScale;
            uniform float uBlur;
            uniform float uDim;
            uniform float uVignette;
            uniform int uAnimBg;
            uniform float uTime;
            uniform float uBass;
            uniform float uPulse;
            uniform vec3 uBgColor;
            uniform vec3 uCol1;
            uniform vec3 uCol2;
            out vec4 fragColor;

            vec2 coverUv(vec2 uv) {
                vec2 p = uv - vec2(0.5);
                float viewAsp = uViewSize.x / max(1.0, uViewSize.y);
                float imgAsp = uBgSize.x / max(1.0, uBgSize.y);
                if (imgAsp > viewAsp) {
                    p.x *= viewAsp / imgAsp;
                } else {
                    p.y *= imgAsp / viewAsp;
                }
                p /= max(0.5, uBgScale);
                return clamp(p + vec2(0.5), 0.002, 0.998);
            }

            void main() {
                vec3 col = uBgColor;
                if (uHasTex == 1) {
                    vec2 uv = coverUv(vBmpUv);
                    if (uBlur > 0.03) {
                        float r = uBlur * 0.022;
                        vec3 acc = texture(uTex, uv).rgb * 0.24;
                        acc += texture(uTex, clamp(uv + vec2( r,  0.0), 0.002, 0.998)).rgb * 0.11;
                        acc += texture(uTex, clamp(uv + vec2(-r,  0.0), 0.002, 0.998)).rgb * 0.11;
                        acc += texture(uTex, clamp(uv + vec2( 0.0,  r), 0.002, 0.998)).rgb * 0.11;
                        acc += texture(uTex, clamp(uv + vec2( 0.0, -r), 0.002, 0.998)).rgb * 0.11;
                        acc += texture(uTex, clamp(uv + vec2( r*0.7,  r*0.7), 0.002, 0.998)).rgb * 0.08;
                        acc += texture(uTex, clamp(uv + vec2(-r*0.7,  r*0.7), 0.002, 0.998)).rgb * 0.08;
                        acc += texture(uTex, clamp(uv + vec2( r*0.7, -r*0.7), 0.002, 0.998)).rgb * 0.08;
                        acc += texture(uTex, clamp(uv + vec2(-r*0.7, -r*0.7), 0.002, 0.998)).rgb * 0.08;
                        col = acc;
                    } else {
                        col = texture(uTex, uv).rgb;
                    }
                    col = mix(col, uBgColor, uDim);
                }

                if (uAnimBg == 1) {
                    vec2 glowCenter = vec2(0.5 + sin(uTime * 0.35) * 0.08, 0.46 + cos(uTime * 0.27) * 0.05);
                    float d = length((vBmpUv - glowCenter) * vec2(uViewSize.x / max(1.0, uViewSize.y), 1.0));
                    float rad = 0.62 + uBass * 0.22 + uPulse * 0.14;
                    float falloff = clamp(1.0 - d / max(0.1, rad), 0.0, 1.0);
                    float glowA = min(0.45, (42.0 + uBass * 55.0 + uPulse * 30.0) / 255.0);
                    vec3 gradCol = mix(uCol2, uCol1, pow(falloff, 0.8));
                    col = mix(col, col + gradCol * 0.85, falloff * glowA);
                }

                if (uVignette > 0.01) {
                    float d = length(vBmpUv - vec2(0.5));
                    float vig = smoothstep(0.28, 0.78, d) * uVignette * 0.85;
                    col *= (1.0 - clamp(vig, 0.0, 0.92));
                }
                fragColor = vec4(col, 1.0);
            }
        """.trimIndent()

        private val BLIT_FRAG = """
            #version 300 es
            precision mediump float;
            in vec2 vBmpUv;
            uniform sampler2D uTex;
            out vec4 fragColor;
            void main() {
                fragColor = texture(uTex, vBmpUv);
            }
        """.trimIndent()

        private val POST_FRAG = """
            #version 300 es
            precision mediump float;
            in vec2 vFboUv;
            uniform sampler2D uTex;
            uniform float uAspect;
            uniform float uTime;
            uniform vec2 uShake;
            uniform float uTiltRad;
            uniform float uZoom;
            uniform float uChroma;
            uniform float uBloom;
            uniform float uFlash;
            uniform float uGlitch;
            uniform float uWave;
            uniform float uGrain;
            uniform float uTint;
            uniform vec3 uCol1;
            uniform vec3 uCol2;
            uniform vec2 uCenter;
            uniform float uRingRadii[5];
            uniform float uRingAlphas[5];
            out vec4 fragColor;

            float hash12(vec2 p) {
                vec3 p3 = fract(vec3(p.xyx) * 0.1031);
                p3 += dot(p3, p3.yzx + 33.33);
                return fract((p3.x + p3.y) * p3.z);
            }

            void main() {
                vec2 p = (vFboUv - vec2(0.5)) * vec2(uAspect, 1.0);
                p -= vec2(uShake.x * uAspect, -uShake.y);

                float c = cos(-uTiltRad);
                float s = sin(-uTiltRad);
                p = mat2(c, -s, s, c) * p;
                p /= max(0.35, uZoom);

                if (uWave > 0.01) {
                    p.x += sin(p.y * 12.0 + uTime * 7.0) * 0.016 * uWave;
                }

                vec2 uv = p / vec2(uAspect, 1.0) + vec2(0.5);

                if (uGlitch > 0.01) {
                    float band = floor(uv.y * 38.0);
                    float rnd = hash12(vec2(band, floor(uTime * 28.0))) - 0.5;
                    if (abs(rnd) > 0.28) {
                        uv.x += rnd * 0.065 * uGlitch;
                    }
                }

                uv = clamp(uv, 0.001, 0.999);

                vec3 col;
                if (uChroma > 0.0005) {
                    vec2 dir = (uv - vec2(0.5)) * uChroma * 1.45;
                    col.r = texture(uTex, clamp(uv + dir, 0.001, 0.999)).r;
                    col.g = texture(uTex, uv).g;
                    col.b = texture(uTex, clamp(uv - dir, 0.001, 0.999)).b;
                } else {
                    col = texture(uTex, uv).rgb;
                }

                if (uBloom > 0.04) {
                    float r = 0.0055;
                    vec3 bloom = vec3(0.0);
                    bloom += max(vec3(0.0), texture(uTex, clamp(uv + vec2( r,  0.0), 0.001, 0.999)).rgb - 0.22);
                    bloom += max(vec3(0.0), texture(uTex, clamp(uv + vec2(-r,  0.0), 0.001, 0.999)).rgb - 0.22);
                    bloom += max(vec3(0.0), texture(uTex, clamp(uv + vec2( 0.0,  r * uAspect), 0.001, 0.999)).rgb - 0.22);
                    bloom += max(vec3(0.0), texture(uTex, clamp(uv + vec2( 0.0, -r * uAspect), 0.001, 0.999)).rgb - 0.22);
                    col += bloom * 0.25 * uBloom * 0.42;
                }

                // Ondas de choque expansivas
                vec2 centerFbo = vec2(uCenter.x, 1.0 - uCenter.y) + vec2(uShake.x, -uShake.y);
                float dist = length((vFboUv - centerFbo) * vec2(uAspect, 1.0));
                float aspectScale = min(uAspect, 1.0);
                for (int i = 0; i < 5; i++) {
                    float ra = uRingAlphas[i];
                    float rr = uRingRadii[i] * aspectScale;
                    if (ra > 0.005 && rr > 0.0) {
                        float ring1 = exp(-pow((dist - rr) / 0.011, 2.0));
                        float ring2 = exp(-pow((dist - rr * 0.86) / 0.009, 2.0)) * 0.55;
                        col += uCol1 * ring1 * ra + uCol2 * ring2 * ra;
                    }
                }

                if (uTint > 0.01) {
                    vec3 tintCol = mix(uCol1, uCol2, uv.x);
                    col = mix(col, col * tintCol * 1.45, uTint * 0.45);
                }

                if (uFlash > 0.005) {
                    col = mix(col, vec3(1.0), clamp(uFlash, 0.0, 0.48));
                }

                if (uGrain > 0.01) {
                    float g = (hash12(vFboUv * 950.0 + fract(uTime) * 137.0) - 0.5) * uGrain * 0.14;
                    col += vec3(g);
                }

                fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """.trimIndent()
    }
}
