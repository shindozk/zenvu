package com.zenvu.app.shindozk.core;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Movie;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.MediaMetadataRetriever;

import java.util.Locale;
import java.util.Random;
import com.zenvu.app.shindozk.data.Config;
import com.zenvu.app.shindozk.data.EffectClip;
import com.zenvu.app.shindozk.ui.components.Theme;

/**
 * Renderizador compartilhado entre o Preview em tempo real (60 fps) e a
 * Exportação de vídeo MP4. Cada instância mantém suas próprias partículas e
 * estados de suavização para que a exportação não interfira no preview.
 */
public final class VisualizerRenderer {

    private static final int MAX_PARTICLES = 180;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path path2 = new Path();
    private final RectF rf = new RectF();
    private final Random rng = new Random(42L);

    // Buffers de análise
    private final float[] rawBins = new float[AudioEngine.BINS];
    private final float[] smoothBins = new float[AudioEngine.BINS];
    private final float[] slowBins = new float[AudioEngine.BINS];     // rastro p/ TrapNation
    private final float[] slowerBins = new float[AudioEngine.BINS];   // camada mais lenta
    private final float[] peakBins = new float[AudioEngine.BINS];     // peak dots p/ barras
    private final float[] rawWave = new float[AudioEngine.WAVE_PTS];
    private final float[] smoothWave = new float[AudioEngine.WAVE_PTS];
    private final float[] bands = new float[4];                       // sub, bass, mid, high

    // Detector de batida / shake / pulse
    private float avgBass = 0.25f;
    private float bassEnergy = 0f;
    private float shake = 0f;          // 0..1 decai após kick
    private float pulse = 0f;          // 0..1 zoom suave
    private float flash = 0f;          // 0..1 flash opcional
    private float chroma = 0f;         // 0..1 RGB split no grave
    private float rotAngle = 0f;
    private float shakePhase = 0f;
    private long lastBeatMs = -1000;
    private float animTime = 0f;

    // Detecção de batida por fluxo espectral (onset)
    private final float[] prevBins = new float[AudioEngine.BINS];
    private final float[] fluxHistory = new float[48];
    private int fluxIndex = 0;
    private float beatEnergy = 0f;

    // Ondas de choque na batida
    private static final int MAX_RINGS = 5;
    private final float[] ringAge = new float[MAX_RINGS];
    private final float[] ringPower = new float[MAX_RINGS];
    private int ringIndex = 0;

    // Fundo animado (GIF ou vídeo mudo)
    private Movie gifMovie = null;
    private String gifMoviePath = null;
    private Bitmap gifBitmap = null;
    private int gifTime = -1;

    private VideoFrameSource videoSource;

    // Mídia personalizada no centro (imagem ou GIF)
    private Bitmap centerImg = null;
    private String centerImgPath = null;
    private Movie centerGifMovie = null;
    private String centerGifPath = null;
    private Bitmap centerGifBitmap = null;
    private int centerGifTime = -1;
    private long posMsNow = 0;
    private final Path centerClip = new Path();

    // Marca d'água (logo)

    private Bitmap cachedLogo = null;
    private String cachedLogoPath = null;
    private final Path logoClip = new Path();

    // Clipes de efeito da linha do tempo
    private java.util.List<EffectClip> effectList = null;
    private String effectSrc = null;
    private long lastFxBurstMs = -1000;

    private final Random grainRng = new Random(11);
    private final float[] grainPts = new float[2400];

    // Cache de imagem de fundo borrada
    private Bitmap lastBgSource = null;
    private float lastBgBlur = -1f;
    private Bitmap cachedBlurredBg = null;

    // Cache de capa circular
    private Bitmap lastCoverSource = null;
    private BitmapShader coverShader = null;
    private final Matrix coverMatrix = new Matrix();

    // Partículas (pool fixo sem alocação por frame)
    private final float[] px = new float[MAX_PARTICLES];
    private final float[] py = new float[MAX_PARTICLES];
    private final float[] pvx = new float[MAX_PARTICLES];
    private final float[] pvy = new float[MAX_PARTICLES];
    private final float[] pSize = new float[MAX_PARTICLES];
    private final float[] pLife = new float[MAX_PARTICLES];
    private final float[] pMaxLife = new float[MAX_PARTICLES];
    private final float[] pDepth = new float[MAX_PARTICLES];
    private final boolean[] pIsBurst = new boolean[MAX_PARTICLES];
    private int activeParticles = 0;
    private int lastW = 0, lastH = 0;

    public VisualizerRenderer() {
        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(0xFFFFFFFF);

        subTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        subTextPaint.setTextAlign(Paint.Align.CENTER);
        subTextPaint.setColor(0xCCFFFFFF);
    }

    public void resetState() {
        for (int i = 0; i < AudioEngine.BINS; i++) {
            smoothBins[i] = 0f;
            slowBins[i] = 0f;
            slowerBins[i] = 0f;
            peakBins[i] = 0f;
        }
        for (int i = 0; i < AudioEngine.WAVE_PTS; i++) smoothWave[i] = 0f;
        shake = 0f; pulse = 0f; flash = 0f; chroma = 0f;
        avgBass = 0.25f; lastBeatMs = -1000;
        activeParticles = 0;
        for (int i = 0; i < prevBins.length; i++) prevBins[i] = 0f;
        for (int i = 0; i < fluxHistory.length; i++) fluxHistory[i] = 0f;
        for (int i = 0; i < MAX_RINGS; i++) { ringAge[i] = 0f; ringPower[i] = 0f; }
        beatEnergy = 0f;
        cachedLogo = null;
        cachedLogoPath = null;
    }

    public void render(Canvas c, int w, int h, AudioEngine audio, Config cfg,
                       Bitmap customBg, Bitmap customCover,
                       long posMs, float dtSec, boolean isPlaying) {
        if (w <= 0 || h <= 0) return;
        posMsNow = posMs;
        if (dtSec <= 0f || dtSec > 0.1f) dtSec = 1f / 60f;
        animTime += dtSec;

        if (w != lastW || h != lastH) {
            lastW = w;
            lastH = h;
            if (activeParticles == 0) seedParticles(w, h, cfg);
        }

        // 1. Consulta espectro em tempo exato
        audio.getSpectrumAt(posMs, rawBins, rawWave, bands);
        float sens = cfg.sensitivity;
        float sm = cfg.smoothing;
        float fastMix = Math.max(0.08f, Math.min(0.65f, 1f - sm));

        for (int i = 0; i < AudioEngine.BINS; i++) {
            float target = Math.min(1.45f, rawBins[i] * sens);
            smoothBins[i] += (target - smoothBins[i]) * (target > smoothBins[i] ? Math.min(1f, fastMix * 1.45f) : fastMix * 0.55f);
            slowBins[i] += (smoothBins[i] - slowBins[i]) * 0.22f;
            slowerBins[i] += (slowBins[i] - slowerBins[i]) * 0.14f;
            if (smoothBins[i] > peakBins[i]) peakBins[i] = smoothBins[i];
            else peakBins[i] = Math.max(0f, peakBins[i] - dtSec * 0.45f);
        }
        for (int i = 0; i < AudioEngine.WAVE_PTS; i++) {
            float target = Math.max(-1.4f, Math.min(1.4f, rawWave[i] * sens));
            smoothWave[i] += (target - smoothWave[i]) * 0.42f;
        }

        // 2. Detecção de batida por fluxo espectral + limiar adaptativo
        boolean beatHit = detectBeat(cfg, isPlaying, posMs, dtSec);
        if (beatHit) {
            if (cfg.particlesEnabled && cfg.particleBurst) spawnBurst(w, h, cfg, 16);
            if (cfg.shockwave) spawnRing();
        }

        // Decaimento suave
        shake *= (float) Math.pow(0.015, dtSec);
        pulse *= (float) Math.pow(0.045, dtSec);
        flash *= (float) Math.pow(0.025, dtSec);
        chroma *= (float) Math.pow(0.02, dtSec);
        shakePhase += dtSec * 52f;
        rotAngle += dtSec * (0.12f + bassEnergy * 0.45f) * cfg.rotationSpeed;
        for (int i = 0; i < MAX_RINGS; i++) {
            if (ringAge[i] > 0f) ringAge[i] = Math.max(0f, ringAge[i] - dtSec);
        }

        // Efeitos posicionados na timeline (estilo CapCut)
        float fxShake = 0f, fxZoom = 0f, fxFlash = 0f, fxChroma = 0f, fxSpin = 0f, fxColor = 0f;
        float fxGlitch = 0f, fxWave = 0f, fxDolly = 0f;
        boolean fxParticles = false;
        if (cfg.effectClips != null && !cfg.effectClips.equals(effectSrc)) {
            effectSrc = cfg.effectClips;
            effectList = EffectClip.parse(cfg.effectClips);
        }
        if (effectList != null) {
            for (EffectClip e : effectList) {
                if (posMs < e.startMs || posMs > e.endMs) continue;
                float len = Math.max(1, e.endMs - e.startMs);
                float u = (posMs - e.startMs) / len;
                float env = Math.min(1f, Math.min(u, 1f - u) * 7f);
                switch (e.type) {
                    case EffectClip.SHAKE: fxShake = Math.max(fxShake, env); break;
                    case EffectClip.ZOOM: fxZoom = Math.max(fxZoom, env); break;
                    case EffectClip.FLASH: fxFlash = Math.max(fxFlash, env); break;
                    case EffectClip.CHROMA: fxChroma = Math.max(fxChroma, env); break;
                    case EffectClip.SPIN: fxSpin = Math.max(fxSpin, env); break;
                    case EffectClip.COLOR: fxColor = Math.max(fxColor, env); break;
                    case EffectClip.GLITCH: fxGlitch = Math.max(fxGlitch, env); break;
                    case EffectClip.WAVE: fxWave = Math.max(fxWave, env); break;
                    case EffectClip.DOLLY: fxDolly = Math.max(fxDolly, env); break;
                    case EffectClip.BURST:
                        fxParticles = true;
                        if (posMs - lastFxBurstMs > 140) {
                            lastFxBurstMs = posMs;
                            if (cfg.particlesEnabled) spawnBurst(w, h, cfg, 8);
                        }
                        break;
                }
            }
        }

        // 3. Fundo (cor / gradiente animado / imagem borrada / vinheta)
        Bitmap bgSrc = null;
        if (cfg.useBgImage) {
            if (customBg != null) bgSrc = customBg;
            else if (cfg.useAlbumArtAsBg && audio.albumArt != null) bgSrc = audio.albumArt;
        }
        if (cfg.bgMediaKind != Config.BG_MEDIA_NONE && cfg.bgMediaPath != null
                && !cfg.bgMediaPath.isEmpty()) {
            gifLoop = cfg.bgMediaLoop;
            Bitmap media = cfg.bgMediaKind == Config.BG_MEDIA_VIDEO
                    ? videoFrame(cfg.bgMediaPath, posMs, cfg.bgMediaLoop)
                    : gifFrame(cfg.bgMediaPath, posMs);
            if (media != null && !media.isRecycled()) bgSrc = media;
        }
        drawBackground(c, w, h, cfg, bgSrc);

        // 4. Partículas de fundo (antes do visualizer para profundidade)
        if (cfg.particlesEnabled || fxParticles) {
            updateAndDrawParticles(c, w, h, cfg, dtSec, isPlaying);
        }

        // 5. Calcula centro + escala/shake de grave
        float cx = w * 0.5f;
        float cy = h * (0.47f + cfg.verticalOffset);
        float baseUnit = Math.min(w, h) * cfg.scale;

        float zoomFactor = 1f;
        float tx = 0f, ty = 0f, tilt = 0f;
        if (cfg.bassShake) {
            zoomFactor += (pulse * 0.085f * cfg.zoomPunch) + (bassEnergy * 0.028f * cfg.zoomPunch);
            float sh = shake * Math.min(w, h) * 0.016f * cfg.shakeStrength;
            tx = (float) Math.sin(shakePhase * 1.13f) * sh;
            ty = (float) Math.cos(shakePhase * 0.91f) * sh;
            tilt = (float) Math.sin(shakePhase * 0.7f) * shake * 1.1f * cfg.shakeStrength;
        }

        // Efeitos da timeline (independentes dos ajustes de batida)
        if (fxZoom > 0f) {
            zoomFactor += fxZoom * 0.11f * (0.6f + 0.4f * (float) Math.abs(Math.sin(posMs * 0.005)));
        }
        if (fxShake > 0f) {
            float sh = fxShake * Math.min(w, h) * 0.02f;
            tx += (float) Math.sin(posMs * 0.09f) * sh;
            ty += (float) Math.cos(posMs * 0.075f) * sh;
            tilt += (float) Math.sin(posMs * 0.06f) * fxShake * 2.5f;
        }
        if (fxSpin > 0f) {
            tilt += fxSpin * 22f * (float) Math.sin(posMs * 0.002);
        }
        if (fxDolly > 0f) {
            zoomFactor *= (1f - fxDolly * 0.22f);
        }
        if (fxWave > 0f) {
            tilt += (float) Math.sin(posMs * 0.004) * fxWave * 9f;
        }
        if (fxGlitch > 0f) {
            tx += (rng.nextFloat() - 0.5f) * fxGlitch * Math.min(w, h) * 0.025f;
            chroma = Math.max(chroma, fxGlitch);
        }

        // 6. Capa circular para modos radiais
        Bitmap coverSrc = customCover != null ? customCover : audio.albumArt;

        // Cor que pulsa na batida
        int col1 = cfg.primaryColor;
        int col2 = cfg.secondaryColor;
        if (fxColor > 0f) {
            col1 = Theme.blend(col1, 0xFFF2A08C, fxColor * 0.75f);
            col2 = Theme.blend(col2, 0xFF7DE8E0, fxColor * 0.75f);
        }
        if (cfg.colorOnBeat && pulse > 0.03f) {
            float mix = Math.min(0.8f, pulse * 0.8f);
            col1 = Theme.blend(cfg.primaryColor, cfg.secondaryColor, mix);
            col2 = Theme.blend(cfg.secondaryColor, cfg.primaryColor, mix * 0.7f);
        }

        // 7. Passada de aberração cromática (RGB split nos picos de grave!)
        if (fxChroma > 0f) chroma = Math.max(chroma, fxChroma);
        if (cfg.chromaticEnabled && chroma * cfg.chromaticStrength > 0.06f) {
            float offset = chroma * cfg.chromaticStrength * baseUnit * 0.024f;
            c.save();
            c.translate(cx + tx - offset, cy + ty);
            c.rotate(tilt);
            c.scale(zoomFactor, zoomFactor);
            drawVisualizerMode(c, w, h, baseUnit, cfg, coverSrc, 0xFFFF2E63, 0xFFFF2E63, 0.34f, false);
            c.restore();

            c.save();
            c.translate(cx + tx + offset, cy + ty);
            c.rotate(tilt);
            c.scale(zoomFactor, zoomFactor);
            drawVisualizerMode(c, w, h, baseUnit, cfg, coverSrc, 0xFF00F0FF, 0xFF00F0FF, 0.34f, false);
            c.restore();
        }

        // 8. Passada principal do visualizer
        c.save();
        c.translate(cx + tx, cy + ty);
        c.rotate(tilt);
        c.scale(zoomFactor, zoomFactor);
        drawVisualizerMode(c, w, h, baseUnit, cfg, coverSrc, col1, col2, 1f, true);
        c.restore();

        // 8b. Ondas de choque expansivas na batida
        drawRings(c, cx + tx, cy + ty, baseUnit, cfg);

        // 9. Texto overlay (Título + Artista)
        if (cfg.showText) {
            drawTextOverlay(c, w, h, cfg, audio);
        }

        // 10. Flash sutil de batida
        if ((cfg.beatFlash || fxFlash > 0.01f) && flash > 0.02f) {
            int a = Math.min(90, Math.round(flash * 52f));
            c.drawColor(Theme.withAlpha(0xFFFFFFFF, a));
        }

        // 11. Textura e marca d'água
        if (cfg.grainEnabled) drawGrain(c, w, h, cfg);
        if (cfg.logoEnabled) drawLogo(c, w, h, cfg);
    }

    /* ========================================================================
       BATIDA: fluxo espectral com limiar adaptativo (média + desvio)
       ======================================================================== */
    private boolean detectBeat(Config cfg, boolean isPlaying, long posMs, float dtSec) {
        float flux = 0f;
        for (int i = 0; i < AudioEngine.BINS; i++) {
            float d = smoothBins[i] - prevBins[i];
            if (d > 0f) flux += d;
            prevBins[i] = smoothBins[i];
        }
        flux /= AudioEngine.BINS;

        float mean = 0f;
        for (float f : fluxHistory) mean += f;
        mean /= fluxHistory.length;
        float var = 0f;
        for (float f : fluxHistory) var += (f - mean) * (f - mean);
        float std = (float) Math.sqrt(var / fluxHistory.length);

        fluxHistory[fluxIndex] = flux;
        fluxIndex = (fluxIndex + 1) % fluxHistory.length;

        float bassNow = (bands[0] * 0.6f + bands[1] * 0.4f) * cfg.sensitivity;
        bassEnergy += (bassNow - bassEnergy) * 0.35f;

        float k = 1.9f - cfg.beatSensitivity * 1.15f;
        float threshold = mean + std * k + 0.0022f;
        boolean refractory = (posMs - lastBeatMs) < 150 && posMs >= lastBeatMs;

        boolean hit = isPlaying && flux > threshold && bassNow > 0.10f && !refractory;
        if (hit) {
            lastBeatMs = posMs;
            float strength = Math.min(1f,
                    (flux / Math.max(0.0001f, threshold)) * 0.42f + bassNow * 0.55f);
            shake = Math.max(shake, Math.max(0.5f, strength));
            pulse = Math.max(pulse, Math.max(0.6f, strength));
            flash = Math.max(flash, 0.8f);
            chroma = Math.max(chroma, Math.max(0.55f, strength));
            beatEnergy = Math.max(beatEnergy, strength);
        }
        beatEnergy *= (float) Math.pow(0.02, dtSec);
        return hit;
    }

    private void spawnRing() {
        ringAge[ringIndex] = 0.55f;
        ringPower[ringIndex] = 0.45f + Math.min(0.55f, pulse);
        ringIndex = (ringIndex + 1) % MAX_RINGS;
    }

    private void drawRings(Canvas c, float cx, float cy, float unit, Config cfg) {
        if (!cfg.shockwave) return;
        glowPaint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < MAX_RINGS; i++) {
            if (ringAge[i] <= 0f) continue;
            float u = 1f - ringAge[i] / 0.55f;       // 0 -> 1
            float r = unit * (0.10f + u * 0.70f);
            int a = (int) ((1f - u) * (1f - u) * 170 * ringPower[i] * cfg.shockwaveStrength);
            if (a <= 0) continue;
            glowPaint.setStrokeWidth(unit * (0.006f + (1f - u) * 0.014f));
            glowPaint.setColor(Theme.withAlpha(cfg.primaryColor, Math.min(255, a)));
            c.drawCircle(cx, cy, r, glowPaint);
            glowPaint.setColor(Theme.withAlpha(cfg.secondaryColor, Math.min(255, a / 2)));
            c.drawCircle(cx, cy, r * 0.86f, glowPaint);
        }
    }

    private void drawGrain(Canvas c, int w, int h, Config cfg) {
        int count = (int) Math.min(800, (w * (long) h) / 6000 * cfg.grainAmount * 4);
        if (count < 8) return;
        for (int i = 0; i < count; i++) {
            grainPts[i * 2] = grainRng.nextFloat() * w;
            grainPts[i * 2 + 1] = grainRng.nextFloat() * h;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Theme.withAlpha(0xFFFFFFFF, 22));
        c.drawPoints(grainPts, 0, count * 2, paint);
    }

    private void drawLogo(Canvas c, int w, int h, Config cfg) {
        if (cfg.logoPath == null || cfg.logoPath.isEmpty()) return;
        if (cachedLogoPath == null || !cachedLogoPath.equals(cfg.logoPath)) {
            cachedLogoPath = cfg.logoPath;
            cachedLogo = null;
            try { cachedLogo = BitmapFactory.decodeFile(cfg.logoPath); }
            catch (Throwable ignored) { cachedLogo = null; }
        }
        if (cachedLogo == null || cachedLogo.isRecycled()) return;

        float margin = Math.min(w, h) * 0.045f;
        float maxSide = Math.min(w, h) * 0.16f * cfg.logoSize;
        float scale = Math.min(maxSide / Math.max(1, cachedLogo.getWidth()),
                maxSide / Math.max(1, cachedLogo.getHeight()));
        float lw = cachedLogo.getWidth() * scale;
        float lh = cachedLogo.getHeight() * scale;

        boolean left = cfg.logoPosition == Config.LOGO_TOP_LEFT || cfg.logoPosition == Config.LOGO_BOTTOM_LEFT;
        boolean top = cfg.logoPosition == Config.LOGO_TOP_LEFT || cfg.logoPosition == Config.LOGO_TOP_RIGHT;
        float x = left ? margin : w - margin - lw;
        float y = top ? margin : h - margin - lh;

        imgPaint.setFilterBitmap(true);
        imgPaint.setAlpha((int) (Math.max(0.05f, Math.min(1f, cfg.logoOpacity)) * 255));
        rf.set(x, y, x + lw, y + lh);
        float radius = Math.min(lw, lh) * 0.5f * Math.max(0f, Math.min(1f, cfg.logoCorner));
        if (radius > 0.5f) {
            logoClip.reset();
            logoClip.addRoundRect(rf, radius, radius, Path.Direction.CW);
            c.save();
            c.clipPath(logoClip);
            c.drawBitmap(cachedLogo, null, rf, imgPaint);
            c.restore();
        } else {
            c.drawBitmap(cachedLogo, null, rf, imgPaint);
        }
        imgPaint.setAlpha(255);
    }

    /* ========================================================================
       FUNDO (gradiente animado + imagem borrada + dim + vinheta)
       ======================================================================== */
    private void drawBackground(Canvas c, int w, int h, Config cfg, Bitmap bgSrc) {
        c.drawColor(cfg.bgColor);

        if (bgSrc != null && !bgSrc.isRecycled()) {
            Bitmap drawBmp = getBlurredBg(bgSrc, cfg.bgBlur, w);
            // Zoom leve no fundo sincronizado com o grave
            float bgScale = 1.06f
                    + (cfg.bassShake ? pulse * 0.05f * cfg.zoomPunch : 0f)
                    + (cfg.bgBeatZoom ? pulse * 0.09f * cfg.bgBeatStrength : 0f);
            float bw = drawBmp.getWidth();
            float bh = drawBmp.getHeight();
            float coverScale = Math.max(w / bw, h / bh) * bgScale;
            float dw = bw * coverScale;
            float dh = bh * coverScale;
            rf.set((w - dw) * 0.5f, (h - dh) * 0.5f, (w + dw) * 0.5f, (h + dh) * 0.5f);
            imgPaint.setAlpha(255);
            c.drawBitmap(drawBmp, null, rf, imgPaint);

            // Overlay escuro (dim)
            int dimA = Math.round(Math.max(0f, Math.min(0.92f, cfg.bgDim)) * 255f);
            c.drawColor(Theme.withAlpha(cfg.bgColor, dimA));
        }

        // Gradiente radial respirando com a música
        if (cfg.animatedBg) {
            float cx = w * 0.5f + (float) Math.sin(animTime * 0.35f) * w * 0.08f;
            float cy = h * 0.46f + (float) Math.cos(animTime * 0.27f) * h * 0.05f;
            float rad = Math.max(w, h) * (0.62f + bassEnergy * 0.22f + pulse * 0.14f);
            int glowA = Math.min(115, Math.round(42 + bassEnergy * 55 + pulse * 30));
            RadialGradient rg = new RadialGradient(cx, cy, Math.max(10f, rad),
                    new int[]{Theme.withAlpha(cfg.primaryColor, glowA),
                              Theme.withAlpha(cfg.secondaryColor, glowA / 3),
                              0x00000000},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(rg);
            c.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
        }

        // Vinheta cinematográfica
        if (cfg.vignette > 0.01f) {
            int vigA = Math.round(cfg.vignette * 215f);
            RadialGradient vg = new RadialGradient(w * 0.5f, h * 0.5f, Math.max(w, h) * 0.78f,
                    new int[]{0x00000000, Theme.withAlpha(0xFF000000, vigA / 2), Theme.withAlpha(0xFF000000, vigA)},
                    new float[]{0.35f, 0.78f, 1f}, Shader.TileMode.CLAMP);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(vg);
            c.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
        }
    }

    private Bitmap getBlurredBg(Bitmap src, float blurAmount, int targetW) {
        if (blurAmount <= 0.05f) return src;
        // Resolução do desfoque acompanha a tela (antes era fixa em 128 px,
        // o que deixava o fundo serrilhado/embaçado demais). No preview fica
        // mais leve; na exportação usa a resolução cheia para máxima qualidade.
        int cap = exactVideoFrames ? 1080 : 360;
        int tw = Math.max(320, Math.min(cap, targetW));
        tw = Math.min(tw, src.getWidth());
        if (src == lastBgSource && Math.abs(blurAmount - lastBgBlur) < 0.05f
                && cachedBlurredBg != null && cachedBlurredBg.getWidth() == tw) {
            return cachedBlurredBg;
        }
        try {
            // Downscale + box blur em 2 passadas -> rápido e bem suave
            int th = Math.max(64, Math.round(src.getHeight() * (tw / (float) Math.max(1, src.getWidth()))));
            Bitmap small = Bitmap.createScaledBitmap(src, tw, th, true);
            int radius = Math.max(1, Math.round(blurAmount * 14f * tw / 128f));
            Bitmap out = fastBoxBlur(small, radius);
            if (small != src && small != out) small.recycle();
            if (cachedBlurredBg != null && cachedBlurredBg != out
                    && cachedBlurredBg != src && !cachedBlurredBg.isRecycled()) {
                cachedBlurredBg.recycle();
            }
            lastBgSource = src;
            lastBgBlur = blurAmount;
            cachedBlurredBg = out;
            return out;
        } catch (Throwable t) {
            return src;
        }
    }

    private static Bitmap fastBoxBlur(Bitmap src, int radius) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] pix = new int[w * h];
        int[] tmp = new int[w * h];
        src.getPixels(pix, 0, w, 0, 0, w, h);

        for (int pass = 0; pass < 2; pass++) {
            // Horizontal
            for (int y = 0; y < h; y++) {
                int rSum = 0, gSum = 0, bSum = 0;
                int count = 0;
                int row = y * w;
                for (int x = -radius; x <= radius; x++) {
                    int cx = Math.max(0, Math.min(w - 1, x));
                    int p = pix[row + cx];
                    rSum += (p >> 16) & 0xFF;
                    gSum += (p >> 8) & 0xFF;
                    bSum += p & 0xFF;
                    count++;
                }
                for (int x = 0; x < w; x++) {
                    tmp[row + x] = Color.rgb(rSum / count, gSum / count, bSum / count);
                    int remX = Math.max(0, x - radius);
                    int addX = Math.min(w - 1, x + radius + 1);
                    int pr = pix[row + remX];
                    int pa = pix[row + addX];
                    rSum += ((pa >> 16) & 0xFF) - ((pr >> 16) & 0xFF);
                    gSum += ((pa >> 8) & 0xFF) - ((pr >> 8) & 0xFF);
                    bSum += (pa & 0xFF) - (pr & 0xFF);
                }
            }
            // Vertical
            for (int x = 0; x < w; x++) {
                int rSum = 0, gSum = 0, bSum = 0;
                int count = 0;
                for (int y = -radius; y <= radius; y++) {
                    int cy = Math.max(0, Math.min(h - 1, y));
                    int p = tmp[cy * w + x];
                    rSum += (p >> 16) & 0xFF;
                    gSum += (p >> 8) & 0xFF;
                    bSum += p & 0xFF;
                    count++;
                }
                for (int y = 0; y < h; y++) {
                    pix[y * w + x] = Color.rgb(rSum / count, gSum / count, bSum / count);
                    int remY = Math.max(0, y - radius);
                    int addY = Math.min(h - 1, y + radius + 1);
                    int pr = tmp[remY * w + x];
                    int pa = tmp[addY * w + x];
                    rSum += ((pa >> 16) & 0xFF) - ((pr >> 16) & 0xFF);
                    gSum += ((pa >> 8) & 0xFF) - ((pr >> 8) & 0xFF);
                    bSum += (pa & 0xFF) - (pr & 0xFF);
                }
            }
        }
        Bitmap res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        res.setPixels(pix, 0, w, 0, 0, w, h);
        return res;
    }

    /* ========================================================================
       ESTILOS DE VISUALIZER
       ======================================================================== */
    private void drawVisualizerMode(Canvas c, int w, int h, float unit, Config cfg,
                                    Bitmap coverSrc, int col1, int col2, float alphaMul, boolean drawCenter) {
        switch (cfg.style) {
            case Config.STYLE_TRAP:
                drawTrapNation(c, unit, cfg, coverSrc, col1, col2, alphaMul, drawCenter);
                break;
            case Config.STYLE_CHILL:
                drawChillNation(c, w, h, unit, cfg, col1, col2, alphaMul);
                break;
            case Config.STYLE_BARS:
                drawStudioBars(c, w, h, unit, cfg, col1, col2, alphaMul);
                break;
            case Config.STYLE_ORBIT:
                drawOrbit(c, unit, cfg, coverSrc, col1, col2, alphaMul, drawCenter);
                break;
            case Config.STYLE_MIRROR:
                drawMirrorWave(c, w, h, unit, cfg, col1, col2, alphaMul);
                break;
            case Config.STYLE_RINGS:
                drawRingsStyle(c, unit, cfg, col1, col2, alphaMul);
                break;
            default:
                drawNcsRadial(c, unit, cfg, coverSrc, col1, col2, alphaMul, drawCenter);
                break;
        }
    }

    /* ---- 0: NCS Radial (círculo clássico com barras radiantes + aura + capa) ---- */
    /** Anéis concêntricos reagindo às bandas. */
    private void drawRingsStyle(Canvas c, float unit, Config cfg, int col1, int col2, float alphaMul) {
        paint.setStyle(Paint.Style.STROKE);
        for (int ring = 0; ring < 4; ring++) {
            float band = bands[Math.min(3, ring)] * cfg.sensitivity;
            float r = unit * (0.09f + ring * 0.075f) * (0.85f + band * 1.1f);
            paint.setStrokeWidth(unit * (0.016f - ring * 0.0022f));
            paint.setColor(Theme.withAlpha(ring % 2 == 0 ? col1 : col2,
                    Math.round((200 - ring * 30) * alphaMul)));
            c.drawCircle(0, 0, r, paint);
        }

        paint.setStyle(Paint.Style.FILL);
        int dots = 20;
        float rr = unit * 0.31f * (1f + bands[1] * 0.30f);
        for (int i = 0; i < dots; i++) {
            double a = i * Math.PI * 2 / dots + rotAngle;
            paint.setColor(Theme.withAlpha(i % 2 == 0 ? col2 : col1, Math.round(170 * alphaMul)));
            c.drawCircle((float) Math.cos(a) * rr, (float) Math.sin(a) * rr, unit * 0.008f, paint);
        }
        paint.setColor(Theme.withAlpha(col1, Math.round(210 * alphaMul)));
        c.drawCircle(0, 0, unit * 0.03f + bassEnergy * unit * 0.05f, paint);
    }

    private void drawNcsRadial(Canvas c, float unit, Config cfg, Bitmap coverSrc,
                               int col1, int col2, float alphaMul, boolean drawCenter) {
        float innerR = unit * 0.21f * cfg.centerSize + pulse * unit * 0.022f;
        float maxBarLen = unit * 0.22f;
        int bars = Math.max(32, Math.min(96, cfg.barCount));
        if (bars % 2 != 0) bars++;
        float strokeW = (float) (2.0 * Math.PI * innerR / bars) * 0.44f * cfg.barThickness;

        // Halo de glow atrás do anel
        if (drawCenter && cfg.glowEnabled && cfg.glowStrength > 0.02f) {
            float haloR = innerR + maxBarLen * (0.55f + bassEnergy * 0.45f);
            RadialGradient rg = new RadialGradient(0, 0, Math.max(10f, haloR),
                    new int[]{Theme.withAlpha(col1, Math.round(90 * cfg.glowStrength)),
                              Theme.withAlpha(col2, Math.round(32 * cfg.glowStrength)),
                              0x00000000},
                    new float[]{0.32f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(rg);
            c.drawCircle(0, 0, haloR, paint);
            paint.setShader(null);
        }

        // Espelha espectro ao redor dos 360 graus (simetria perfeita estilo NCS)
        int half = bars / 2;
        paint.setStyle(Paint.Style.STROKE);
        glowPaint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < bars; i++) {
            int mirror = i < half ? i : (bars - 1 - i);
            float binF = (mirror / (float) Math.max(1, half - 1)) * (AudioEngine.BINS - 6);
            float val = sampleSmooth(smoothBins, binF);
            // Curva de realce
            float len = Math.max(unit * 0.012f, (float) Math.pow(val, 1.15f) * maxBarLen);
            float ang = (float) (i * (2.0 * Math.PI / bars) - Math.PI / 2.0 + rotAngle);
            float cos = (float) Math.cos(ang);
            float sin = (float) Math.sin(ang);

            float t = mirror / (float) Math.max(1, half - 1);
            int barCol = Theme.blend(col1, col2, t);
            float r0 = innerR + unit * 0.014f;
            float r1 = r0 + len;

            // Glow da barra
            if (cfg.glowEnabled && cfg.glowStrength > 0.05f && drawCenter) {
                glowPaint.setStrokeWidth(strokeW * 2.1f);
                glowPaint.setColor(Theme.withAlpha(barCol, Math.round(55 * cfg.glowStrength * alphaMul)));
                c.drawLine(cos * r0, sin * r0, cos * r1, sin * r1, glowPaint);
            }

            // Barra nítida
            paint.setStrokeWidth(strokeW);
            paint.setColor(Theme.withAlpha(barCol, Math.round(235 * alphaMul)));
            c.drawLine(cos * r0, sin * r0, cos * r1, sin * r1, paint);

            // Ponta branca brilhante
            if (drawCenter && val > 0.25f) {
                float rTip = r1 - Math.min(len * 0.18f, unit * 0.01f);
                paint.setColor(Theme.withAlpha(0xFFFFFFFF, Math.round(180 * Math.min(1f, val) * alphaMul)));
                c.drawLine(cos * rTip, sin * rTip, cos * r1, sin * r1, paint);
            }

            // Micro barra interna (espelho sutil)
            float innerLen = len * 0.20f;
            paint.setStrokeWidth(strokeW * 0.6f);
            paint.setColor(Theme.withAlpha(barCol, Math.round(115 * alphaMul)));
            c.drawLine(cos * (innerR - unit * 0.008f), sin * (innerR - unit * 0.008f),
                    cos * (innerR - unit * 0.008f - innerLen), sin * (innerR - unit * 0.008f - innerLen), paint);
        }

        if (drawCenter) {
            drawCenterEmblem(c, innerR, cfg, coverSrc, col1, col2);
        }
    }

    /* ---- 1: TrapNation (camadas orgânicas radiais sobrepostas + embers) ---- */
    private void drawTrapNation(Canvas c, float unit, Config cfg, Bitmap coverSrc,
                                int col1, int col2, float alphaMul, boolean drawCenter) {
        float baseR = unit * 0.205f * cfg.centerSize + pulse * unit * 0.028f;
        float amp = unit * 0.18f;

        // 4 camadas sobrepostas com atraso temporal (marca registrada do TrapNation!)
        drawRadialBlob(c, baseR, amp * 1.18f, slowerBins, rotAngle * 0.5f,
                Theme.withAlpha(col2, Math.round(150 * alphaMul)), cfg.glowEnabled && drawCenter, cfg.glowStrength);
        drawRadialBlob(c, baseR, amp * 0.96f, slowBins, rotAngle * 0.5f + 0.08f,
                Theme.withAlpha(col1, Math.round(195 * alphaMul)), false, 0f);
        drawRadialBlob(c, baseR, amp * 0.72f, smoothBins, rotAngle * 0.5f - 0.05f,
                Theme.withAlpha(Theme.blend(col1, 0xFFFFFFFF, 0.45f), Math.round(215 * alphaMul)), false, 0f);
        if (drawCenter) {
            drawRadialBlob(c, baseR, amp * 0.46f, smoothBins, rotAngle * 0.5f,
                    0xEEFFFFFF, false, 0f);
            drawCenterEmblem(c, baseR * 0.98f, cfg, coverSrc, col1, col2);
        }
    }

    private void drawRadialBlob(Canvas c, float baseR, float amp, float[] bins,
                                float rot, int color, boolean glow, float glowStrength) {
        int pts = 72;
        int half = pts / 2;
        float[] xs = new float[pts];
        float[] ys = new float[pts];
        for (int i = 0; i < pts; i++) {
            int mirror = i < half ? i : (pts - 1 - i);
            float u = mirror / (float) Math.max(1, half - 1);
            // Foca graves na parte inferior/superior dando forma de "asa" orgânica
            float val = sampleSmooth(bins, u * (AudioEngine.BINS - 8));
            float r = baseR + (float) Math.pow(val, 1.05f) * amp;
            float ang = (float) (i * (2.0 * Math.PI / pts) - Math.PI / 2.0 + rot);
            xs[i] = (float) Math.cos(ang) * r;
            ys[i] = (float) Math.sin(ang) * r;
        }

        path.reset();
        float startX = (xs[pts - 1] + xs[0]) * 0.5f;
        float startY = (ys[pts - 1] + ys[0]) * 0.5f;
        path.moveTo(startX, startY);
        for (int i = 0; i < pts; i++) {
            int next = (i + 1) % pts;
            float mx = (xs[i] + xs[next]) * 0.5f;
            float my = (ys[i] + ys[next]) * 0.5f;
            path.quadTo(xs[i], ys[i], mx, my);
        }
        path.close();

        if (glow && glowStrength > 0.05f) {
            glowPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStrokeWidth(baseR * 0.22f);
            glowPaint.setColor(Theme.withAlpha(color, Math.round(60 * glowStrength)));
            c.drawPath(path, glowPaint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        c.drawPath(path, paint);
    }

    /* ---- 2: ChillNation (onda orgânica horizontal + glow sunset + reflexo) ---- */
    private void drawChillNation(Canvas c, int w, int h, float unit, Config cfg,
                                 int col1, int col2, float alphaMul) {
        float spanW = w * 0.90f;
        float halfW = spanW * 0.5f;
        float amp = unit * 0.22f;
        int pts = 64;

        // Glow ambiente suave atrás da onda
        if (cfg.glowEnabled && cfg.glowStrength > 0.05f && alphaMul > 0.9f) {
            LinearGradient fillGrad = new LinearGradient(-halfW, -amp, halfW, amp,
                    Theme.withAlpha(col1, Math.round(135 * alphaMul)),
                    Theme.withAlpha(col2, Math.round(135 * alphaMul)),
                    Shader.TileMode.CLAMP);
            paint.setShader(fillGrad);
        } else {
            paint.setShader(null);
            paint.setColor(Theme.withAlpha(col1, Math.round(125 * alphaMul)));
        }

        // Constrói curva suave simétrica (envelope tipo ChillNation)
        path.reset();
        path2.reset();
        float[] xs = new float[pts];
        float[] ys = new float[pts];
        for (int i = 0; i < pts; i++) {
            float u = i / (float) (pts - 1);
            float sym = Math.abs(u - 0.5f) * 2f; // 0 no centro, 1 nas bordas
            float envelope = (float) Math.pow(Math.sin(u * Math.PI), 0.75);
            float binF = sym * (AudioEngine.BINS - 10);
            float val = sampleSmooth(smoothBins, binF);
            float wave = sampleSmooth(smoothWave, u * (AudioEngine.WAVE_PTS - 1)) * 0.22f;
            float yOff = Math.max(unit * 0.008f, (val + Math.abs(wave)) * amp * envelope);
            xs[i] = -halfW + u * spanW;
            ys[i] = yOff;
        }

        // Ribbon superior
        path.moveTo(xs[0], 0);
        for (int i = 0; i < pts - 1; i++) {
            float mx = (xs[i] + xs[i + 1]) * 0.5f;
            float my = (-ys[i] - ys[i + 1]) * 0.5f;
            path.quadTo(xs[i], -ys[i], mx, my);
        }
        path.lineTo(xs[pts - 1], 0);
        // Reflexo inferior mais suave
        for (int i = pts - 1; i > 0; i--) {
            float mx = (xs[i] + xs[i - 1]) * 0.5f;
            float my = (ys[i] + ys[i - 1]) * 0.28f;
            path.quadTo(xs[i], ys[i] * 0.56f, mx, my);
        }
        path.close();

        paint.setStyle(Paint.Style.FILL);
        c.drawPath(path, paint);
        paint.setShader(null);

        // Linha brilhante no contorno superior
        path2.moveTo(xs[0], -ys[0]);
        for (int i = 0; i < pts - 1; i++) {
            float mx = (xs[i] + xs[i + 1]) * 0.5f;
            float my = (-ys[i] - ys[i + 1]) * 0.5f;
            path2.quadTo(xs[i], -ys[i], mx, my);
        }
        if (cfg.glowEnabled && cfg.glowStrength > 0.05f && alphaMul > 0.9f) {
            glowPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStrokeWidth(unit * 0.022f * cfg.barThickness);
            glowPaint.setColor(Theme.withAlpha(col1, Math.round(95 * cfg.glowStrength)));
            c.drawPath(path2, glowPaint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(unit * 0.007f * cfg.barThickness);
        paint.setColor(Theme.withAlpha(0xFFFFFFFF, Math.round(235 * alphaMul)));
        c.drawPath(path2, paint);

        // Linha horizonte central
        paint.setStrokeWidth(unit * 0.003f);
        paint.setColor(Theme.withAlpha(col2, Math.round(130 * alphaMul)));
        c.drawLine(-halfW, 0, halfW, 0, paint);
    }

    /* ---- 3: Barras de estúdio espelhadas com peak dots ---- */
    private void drawStudioBars(Canvas c, int w, int h, float unit, Config cfg,
                                int col1, int col2, float alphaMul) {
        int bars = Math.max(24, Math.min(64, cfg.barCount / 2 + 12));
        float totalW = w * 0.86f;
        float step = totalW / bars;
        float bw = step * 0.58f * Math.min(1.4f, cfg.barThickness);
        float maxH = unit * 0.30f;
        float baseY = unit * 0.14f;

        if (alphaMul > 0.9f) {
            LinearGradient grad = new LinearGradient(0, baseY - maxH, 0, baseY,
                    col2, col1, Shader.TileMode.CLAMP);
            paint.setShader(grad);
        } else {
            paint.setShader(null);
            paint.setColor(Theme.withAlpha(col1, Math.round(190 * alphaMul)));
        }

        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < bars; i++) {
            float u = i / (float) Math.max(1, bars - 1);
            // Simétrica do centro para fora (graves no centro!)
            float sym = Math.abs(u - 0.5f) * 2f;
            float binF = sym * (AudioEngine.BINS - 6);
            float val = sampleSmooth(smoothBins, binF);
            float peak = sampleSmooth(peakBins, binF);

            float bh = Math.max(unit * 0.014f, (float) Math.pow(val, 1.1f) * maxH);
            float x = -totalW * 0.5f + i * step + (step - bw) * 0.5f;

            // Glow atrás
            if (cfg.glowEnabled && cfg.glowStrength > 0.05f && alphaMul > 0.9f) {
                glowPaint.setStyle(Paint.Style.FILL);
                glowPaint.setColor(Theme.withAlpha(Theme.blend(col1, col2, sym), Math.round(48 * cfg.glowStrength)));
                rf.set(x - bw * 0.35f, baseY - bh - bw * 0.35f, x + bw * 1.35f, baseY + bw * 0.2f);
                c.drawRoundRect(rf, bw, bw, glowPaint);
            }

            // Barra principal
            rf.set(x, baseY - bh, x + bw, baseY);
            c.drawRoundRect(rf, bw * 0.45f, bw * 0.45f, paint);

            // Reflexo inferior sutil
            if (alphaMul > 0.9f) {
                paint.setAlpha(60);
                rf.set(x, baseY + unit * 0.008f, x + bw, baseY + unit * 0.008f + bh * 0.36f);
                c.drawRoundRect(rf, bw * 0.45f, bw * 0.45f, paint);
                paint.setAlpha(255);
            }

            // Peak-hold dot flutuante
            if (alphaMul > 0.9f) {
                paint.setShader(null);
                paint.setColor(0xEEFFFFFF);
                float pyDot = baseY - Math.max(unit * 0.025f, (float) Math.pow(peak, 1.1f) * maxH) - unit * 0.018f;
                c.drawCircle(x + bw * 0.5f, pyDot, bw * 0.38f, paint);
                LinearGradient grad = new LinearGradient(0, baseY - maxH, 0, baseY,
                        col2, col1, Shader.TileMode.CLAMP);
                paint.setShader(grad);
            }
        }
        paint.setShader(null);
    }

    /* ---- 4: Órbita (minimalista Material You: anéis harmônicos + nós orbitais) ---- */
    private void drawOrbit(Canvas c, float unit, Config cfg, Bitmap coverSrc,
                           int col1, int col2, float alphaMul, boolean drawCenter) {
        float baseR = unit * 0.16f * cfg.centerSize + pulse * unit * 0.022f;

        // 3 anéis de frequência orgânicos (Graves, Médios, Agudos)
        for (int ring = 0; ring < 3; ring++) {
            float rRing = baseR + unit * (0.065f + ring * 0.068f);
            float e = ring == 0 ? bands[0] : (ring == 1 ? bands[2] : bands[3]);
            int rCol = ring == 0 ? col1 : (ring == 1 ? Theme.blend(col1, col2, 0.5f) : col2);
            int pts = 64;
            path.reset();
            for (int i = 0; i <= pts; i++) {
                float u = i / (float) pts;
                float ang = (float) (u * 2.0 * Math.PI + rotAngle * (ring % 2 == 0 ? 1f : -0.7f));
                float wave = (float) Math.sin(u * Math.PI * (4 + ring * 2) + animTime * (2.5f + ring)) * e * unit * 0.042f * cfg.sensitivity;
                float r = rRing + wave;
                float x = (float) Math.cos(ang) * r;
                float y = (float) Math.sin(ang) * r;
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            path.close();

            if (cfg.glowEnabled && cfg.glowStrength > 0.05f && drawCenter) {
                glowPaint.setStyle(Paint.Style.STROKE);
                glowPaint.setStrokeWidth(unit * 0.022f * cfg.barThickness);
                glowPaint.setColor(Theme.withAlpha(rCol, Math.round(65 * cfg.glowStrength)));
                c.drawPath(path, glowPaint);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(unit * (0.0085f - ring * 0.0014f) * cfg.barThickness);
            paint.setColor(Theme.withAlpha(rCol, Math.round((225 - ring * 35) * alphaMul)));
            c.drawPath(path, paint);

            // Nós orbitais brilhantes
            if (drawCenter) {
                int nodes = 2 + ring;
                paint.setStyle(Paint.Style.FILL);
                for (int n = 0; n < nodes; n++) {
                    float a = rotAngle * (ring % 2 == 0 ? 1.5f : -1.2f) + (float) (n * 2.0 * Math.PI / nodes);
                    float nx = (float) Math.cos(a) * rRing;
                    float ny = (float) Math.sin(a) * rRing;
                    float nr = unit * (0.011f + e * 0.012f);
                    paint.setColor(Theme.withAlpha(0xFFFFFFFF, 235));
                    c.drawCircle(nx, ny, nr, paint);
                }
            }
        }

        if (drawCenter) {
            drawCenterEmblem(c, baseR, cfg, coverSrc, col1, col2);
        }
    }

    /* ---- 5: Espelho (ondas simétricas duplas + núcleo de energia) ---- */
    private void drawMirrorWave(Canvas c, int w, int h, float unit, Config cfg,
                                int col1, int col2, float alphaMul) {
        float spanW = w * 0.90f;
        float halfW = spanW * 0.5f;
        float amp = unit * 0.23f;
        int pts = 60;

        float[] xs = new float[pts];
        float[] ys = new float[pts];
        for (int i = 0; i < pts; i++) {
            float u = i / (float) (pts - 1);
            float env = (float) Math.sin(u * Math.PI);
            float binF = Math.abs(u - 0.5f) * 2f * (AudioEngine.BINS - 8);
            float val = sampleSmooth(smoothBins, binF);
            xs[i] = -halfW + u * spanW;
            ys[i] = Math.max(unit * 0.006f, val * amp * (0.35f + 0.65f * env));
        }

        path.reset();
        path.moveTo(xs[0], -ys[0]);
        for (int i = 1; i < pts; i++) path.lineTo(xs[i], -ys[i]);
        for (int i = pts - 1; i >= 0; i--) path.lineTo(xs[i], ys[i]);
        path.close();

        if (alphaMul > 0.9f) {
            LinearGradient lg = new LinearGradient(-halfW, 0, halfW, 0,
                    Theme.withAlpha(col1, 185), Theme.withAlpha(col2, 185), Shader.TileMode.CLAMP);
            paint.setShader(lg);
        } else {
            paint.setShader(null);
            paint.setColor(Theme.withAlpha(col1, Math.round(135 * alphaMul)));
        }
        paint.setStyle(Paint.Style.FILL);
        c.drawPath(path, paint);
        paint.setShader(null);

        // Linha brilhante central
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(unit * (0.005f + pulse * 0.006f));
        paint.setColor(Theme.withAlpha(0xFFFFFFFF, Math.round(230 * alphaMul)));
        c.drawLine(-halfW, 0, halfW, 0, paint);
    }

    /* ========================================================================
       EMBLEMA CENTRAL / CAPA DO ÁLBUM CIRCULAR
       ======================================================================== */
    private void drawCenterEmblem(Canvas c, float radius, Config cfg, Bitmap coverSrc, int col1, int col2) {
        if (!cfg.showCenterCover) return;

        // Mídia personalizada (imagem ou GIF) escolhida pelo usuário
        Bitmap custom = centerMedia(cfg);
        if (custom != null && !custom.isRecycled() && radius > 1f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(0xFF0A0C12);
            c.drawCircle(0, 0, radius, paint);

            float scale = (radius * 2f) / Math.min(custom.getWidth(), custom.getHeight());
            float dw = custom.getWidth() * scale;
            float dh = custom.getHeight() * scale;
            rf.set(-dw * 0.5f, -dh * 0.5f, dw * 0.5f, dh * 0.5f);

            centerClip.reset();
            centerClip.addCircle(0, 0, radius, Path.Direction.CW);
            c.save();
            c.clipPath(centerClip);
            imgPaint.setAlpha(255);
            imgPaint.setShader(null);
            c.drawBitmap(custom, null, rf, imgPaint);
            c.restore();

            // Borda luminosa
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2f, radius * 0.045f));
            paint.setColor(Theme.withAlpha(Theme.blend(col1, 0xFFFFFFFF, 0.55f), 220));
            c.drawCircle(0, 0, radius, paint);
            paint.setStyle(Paint.Style.FILL);
            return;
        }

        // Fundo escuro circular
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(0xFF0A0C12);
        c.drawCircle(0, 0, radius, paint);

        if (coverSrc != null && !coverSrc.isRecycled()) {
            if (coverSrc != lastCoverSource || coverShader == null) {
                lastCoverSource = coverSrc;
                coverShader = new BitmapShader(coverSrc, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            }
            float bw = coverSrc.getWidth();
            float bh = coverSrc.getHeight();
            float scale = (radius * 2f) / Math.min(bw, bh);
            coverMatrix.reset();
            coverMatrix.postTranslate(-bw * 0.5f, -bh * 0.5f);
            coverMatrix.postScale(scale, scale);
            coverShader.setLocalMatrix(coverMatrix);
            imgPaint.setShader(coverShader);
            imgPaint.setAlpha(255);
            c.drawCircle(0, 0, radius, imgPaint);
            imgPaint.setShader(null);
        } else {
            // Gradiente interno minimalista (esfera limpa, sem monograma)
            RadialGradient rg = new RadialGradient(0, -radius * 0.25f, radius * 1.25f,
                    new int[]{Theme.blend(cfg.bgColor, col1, 0.36f), cfg.bgColor},
                    null, Shader.TileMode.CLAMP);
            paint.setShader(rg);
            c.drawCircle(0, 0, radius, paint);
            paint.setShader(null);
        }

        // Borda luminosa minimalista
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2f, radius * 0.045f));
        paint.setColor(Theme.withAlpha(Theme.blend(col1, 0xFFFFFFFF, 0.55f), 220));
        c.drawCircle(0, 0, radius, paint);
    }

    /* ========================================================================
       PARTÍCULAS / PROFUNDIDADE (Poeira, Faíscas, Bokeh, Estrelas)
       ======================================================================== */
    private void seedParticles(int w, int h, Config cfg) {
        activeParticles = Math.min(MAX_PARTICLES, Math.round(68 * Math.max(0.2f, cfg.particleDensity)));
        for (int i = 0; i < activeParticles; i++) {
            respawnAmbient(i, w, h, true);
        }
    }

    private void respawnAmbient(int i, int w, int h, boolean randomY) {
        px[i] = rng.nextFloat() * w;
        py[i] = randomY ? rng.nextFloat() * h : (h + 24f);
        pDepth[i] = 0.35f + rng.nextFloat() * 0.9f;
        pvx[i] = (rng.nextFloat() - 0.5f) * 28f * pDepth[i];
        pvy[i] = -(22f + rng.nextFloat() * 48f) * pDepth[i];
        pSize[i] = 1.6f + rng.nextFloat() * 4.5f;
        pMaxLife[i] = 4f + rng.nextFloat() * 6f;
        pLife[i] = randomY ? rng.nextFloat() * pMaxLife[i] : pMaxLife[i];
        pIsBurst[i] = false;
    }

    private void spawnBurst(int w, int h, Config cfg, int count) {
        float cx = w * 0.5f;
        float cy = h * (0.47f + cfg.verticalOffset);
        int limit = Math.min(MAX_PARTICLES, activeParticles + count);
        for (int i = activeParticles; i < limit; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float spd = (120f + rng.nextFloat() * 240f) * cfg.particleSpeed;
            px[i] = cx + (float) Math.cos(ang) * (Math.min(w, h) * 0.14f);
            py[i] = cy + (float) Math.sin(ang) * (Math.min(w, h) * 0.14f);
            pvx[i] = (float) Math.cos(ang) * spd;
            pvy[i] = (float) Math.sin(ang) * spd;
            pDepth[i] = 0.8f + rng.nextFloat() * 0.6f;
            pSize[i] = 2f + rng.nextFloat() * 4.2f;
            pMaxLife[i] = 0.85f + rng.nextFloat() * 0.7f;
            pLife[i] = pMaxLife[i];
            pIsBurst[i] = true;
        }
        activeParticles = limit;
    }

    private void updateAndDrawParticles(Canvas c, int w, int h, Config cfg, float dt, boolean isPlaying) {
        int desired = Math.min(MAX_PARTICLES, Math.round(68 * Math.max(0.2f, cfg.particleDensity)));
        while (activeParticles < desired) {
            respawnAmbient(activeParticles, w, h, true);
            activeParticles++;
        }

        float bassBoost = isPlaying ? (1f + bassEnergy * 2.4f + pulse * 1.8f) : 0.45f;
        float unitScale = Math.min(w, h) / 720f;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);

        for (int i = activeParticles - 1; i >= 0; i--) {
            float spdMul = cfg.particleSpeed * (pIsBurst[i] ? 1f : bassBoost);
            px[i] += pvx[i] * dt * spdMul;
            py[i] += pvy[i] * dt * spdMul;
            pLife[i] -= dt;

            if (pIsBurst[i]) {
                pvx[i] *= (float) Math.pow(0.45, dt);
                pvy[i] *= (float) Math.pow(0.45, dt);
                if (pLife[i] <= 0f) {
                    activeParticles--;
                    if (i < activeParticles) {
                        px[i] = px[activeParticles]; py[i] = py[activeParticles];
                        pvx[i] = pvx[activeParticles]; pvy[i] = pvy[activeParticles];
                        pSize[i] = pSize[activeParticles]; pLife[i] = pLife[activeParticles];
                        pMaxLife[i] = pMaxLife[activeParticles]; pDepth[i] = pDepth[activeParticles];
                        pIsBurst[i] = pIsBurst[activeParticles];
                    }
                    continue;
                }
            } else {
                if (py[i] < -40 || px[i] < -40 || px[i] > w + 40 || pLife[i] <= 0) {
                    if (activeParticles > desired && !pIsBurst[i]) {
                        activeParticles--;
                        continue;
                    }
                    respawnAmbient(i, w, h, false);
                }
            }

            float lifeFrac = Math.max(0f, Math.min(1f, pLife[i] / Math.max(0.01f, pMaxLife[i])));
            float fade = pIsBurst[i] ? lifeFrac : (float) Math.sin(lifeFrac * Math.PI);
            int pCol = (i % 3 == 0) ? cfg.primaryColor : ((i % 3 == 1) ? cfg.secondaryColor : 0xFFFFFFFF);
            float sz = pSize[i] * unitScale;

            switch (cfg.particleStyle) {
                case Config.PARTICLE_BOKEH: {
                    float r = sz * (3.8f + pDepth[i] * 2.5f);
                    paint.setColor(Theme.withAlpha(pCol, Math.round(fade * 52)));
                    c.drawCircle(px[i], py[i], r, paint);
                    paint.setColor(Theme.withAlpha(pCol, Math.round(fade * 28)));
                    c.drawCircle(px[i], py[i], r * 1.45f, paint);
                    break;
                }
                case Config.PARTICLE_SPARKS: {
                    paint.setColor(Theme.withAlpha(pCol, Math.round(fade * 215)));
                    float len = sz * (1.2f + bassBoost * 0.55f);
                    float vMag = (float) Math.sqrt(pvx[i] * pvx[i] + pvy[i] * pvy[i]);
                    if (vMag > 1f) {
                        paint.setStrokeWidth(Math.max(1.5f, sz * 0.65f));
                        c.drawLine(px[i], py[i],
                                px[i] - (pvx[i] / vMag) * len,
                                py[i] - (pvy[i] / vMag) * len, paint);
                    } else {
                        c.drawCircle(px[i], py[i], sz * 0.7f, paint);
                    }
                    break;
                }
                case Config.PARTICLE_RAIN: {
                    paint.setColor(Theme.withAlpha(pCol, Math.round(fade * 120)));
                    paint.setStrokeWidth(Math.max(1f, sz * 0.35f));
                    c.drawLine(px[i], py[i], px[i], py[i] + sz * (3f + pDepth[i] * 2f), paint);
                    break;
                }
                case Config.PARTICLE_ORBIT: {
                    float ang = animTime * 0.7f + i * 0.5f;
                    float r = Math.min(w, h) * (0.12f + (i % 5) * 0.055f);
                    float ox = w * 0.5f + (float) Math.cos(ang) * r;
                    float oy = h * (0.47f + cfg.verticalOffset) + (float) Math.sin(ang) * r;
                    paint.setColor(Theme.withAlpha(pCol, Math.round(fade * 190)));
                    c.drawCircle(ox, oy, sz * (0.5f + pDepth[i] * 0.4f), paint);
                    break;
                }
                case Config.PARTICLE_CONFETTI: {
                    float rot = animTime * (1.5f + i % 3) + i;
                    paint.setColor(Theme.withAlpha(pCol, Math.round(fade * 210)));
                    c.save();
                    c.rotate((float) Math.toDegrees(rot), px[i], py[i]);
                    float cw = sz * 1.6f, ch = sz * 0.8f;
                    c.drawRect(px[i] - cw / 2, py[i] - ch / 2, px[i] + cw / 2, py[i] + ch / 2, paint);
                    c.restore();
                    break;
                }
                case Config.PARTICLE_STARS: {
                    float twinkle = (float) (0.55 + 0.45 * Math.sin(animTime * 6f + i * 1.7f));
                    int a = Math.round(fade * twinkle * (160 + bands[3] * 95));
                    paint.setColor(Theme.withAlpha(0xFFFFFFFF, Math.min(255, a)));
                    c.drawCircle(px[i], py[i], sz * 0.75f, paint);
                    paint.setColor(Theme.withAlpha(pCol, Math.min(180, a / 2)));
                    c.drawCircle(px[i], py[i], sz * 2.0f, paint);
                    break;
                }
                default: { // Poeira suave
                    paint.setColor(Theme.withAlpha(pCol, Math.round(fade * 145)));
                    c.drawCircle(px[i], py[i], sz * 0.85f, paint);
                    break;
                }
            }
        }
    }

    /* ========================================================================
       TEXTO OVERLAY (Título da música + Artista)
       ======================================================================== */
    private void drawTextOverlay(Canvas c, int w, int h, Config cfg, AudioEngine audio) {
        String title = (cfg.titleText != null && !cfg.titleText.trim().isEmpty())
                ? cfg.titleText.trim() : audio.title;
        String artist = cfg.artistText != null ? cfg.artistText.trim() : audio.artist;
        if ((title == null || title.isEmpty()) && (artist == null || artist.isEmpty())) return;

        float unit = Math.min(w, h);
        float titleSz = unit * 0.056f * cfg.textSize;
        float artistSz = unit * 0.030f * cfg.textSize;

        int fontIdx = Math.max(0, Math.min(Config.TEXT_FONT_NAMES.length - 1, cfg.textFont));
        textPaint.setTypeface(Typeface.create(Config.TEXT_FONT_FAMILIES[fontIdx],
                Config.TEXT_FONT_ITALIC[fontIdx] ? Typeface.ITALIC : Typeface.NORMAL));
        textPaint.setTextSize(titleSz);
        subTextPaint.setTextSize(artistSz);

        float baseY;
        switch (cfg.textPosition) {
            case Config.TEXT_TOP:
                baseY = h * 0.14f;
                break;
            case Config.TEXT_CENTER:
                baseY = h * (0.49f + cfg.verticalOffset);
                break;
            default:
                baseY = h * 0.83f;
                break;
        }

        // Sombra suave legível sobre qualquer fundo
        textPaint.setShadowLayer(unit * 0.025f, 0, 2, 0xAA000000);
        subTextPaint.setShadowLayer(unit * 0.015f, 0, 1, 0xAA000000);

        boolean outlineStyle = cfg.textStyle == 1;
        boolean neonStyle = cfg.textStyle == 2;
        if (outlineStyle) {
            textPaint.setStyle(Paint.Style.STROKE);
            textPaint.setStrokeWidth(titleSz * 0.035f);
            textPaint.setShadowLayer(0, 0, 0, 0);
        } else if (neonStyle) {
            textPaint.setShadowLayer(titleSz * 0.28f, 0, 0, Theme.withAlpha(cfg.primaryColor, 220));
        }

        if (title != null && !title.isEmpty()) {
            String shownTitle = fitText(title, textPaint, w * 0.84f);
            textPaint.setColor(0xFFFFFFFF);

            float sc = 1f;
            float dx = 0f;
            float rot = 0f;
            int alpha = 255;
            switch (cfg.textAnim) {
                case 1: sc = 1f + pulse * 0.07f; break;                       // Pulso
                case 2: sc = 1f + 0.05f * Math.abs((float) Math.sin(animTime * 3.2f)); break; // Bounce
                case 3: alpha = 140 + (int) (115 * Math.abs(Math.sin(animTime * 1.6f))); break; // Fade
                case 4: dx = (float) Math.sin(animTime * 1.4f) * unit * 0.025f; break;       // Slide
                case 6: dx = (float) Math.sin(animTime * 37f) * unit * 0.012f;  // Glitch
                        alpha = 200 + (int) (55 * Math.abs(Math.sin(animTime * 9f)));
                        break;
                case 7: rot = (float) Math.sin(animTime * 2f) * 4f;             // Onda
                        break;
                case 8: sc = 1f + 0.12f * Math.abs((float) Math.sin(animTime * 1.2f)); // Zoom
                        break;
                case 5: {                                                     // Neon
                    float flick = 0.5f + 0.5f * Math.abs((float) Math.sin(animTime * 4f));
                    textPaint.setShadowLayer(unit * (0.02f + 0.03f * flick), 0, 0,
                            Theme.withAlpha(cfg.primaryColor, (int) (200 * flick)));
                    alpha = 200 + (int) (55 * flick);
                    break;
                }
                default:
                    if (cfg.textBeat && pulse > 0.02f) sc = 1f + pulse * 0.05f; // padrão antigo
                    break;
            }
            textPaint.setAlpha(alpha);
            c.save();
            c.translate(dx, 0);
            c.rotate(rot, w * 0.5f, baseY);
            c.scale(sc, sc, w * 0.5f, baseY);
            c.drawText(shownTitle, w * 0.5f, baseY, textPaint);
            c.restore();
            textPaint.setAlpha(255);

            if (outlineStyle) {
                // preenchimento interno sutil
                textPaint.setStyle(Paint.Style.FILL);
                textPaint.setColor(Theme.withAlpha(cfg.primaryColor, 90));
                c.save();
                c.translate(dx, 0);
                c.scale(sc, sc, w * 0.5f, baseY);
                c.drawText(shownTitle, w * 0.5f, baseY, textPaint);
                c.restore();
                textPaint.setStyle(Paint.Style.STROKE);
            }
            textPaint.setStyle(Paint.Style.FILL);
        }
        if (artist != null && !artist.isEmpty()) {
            String shownArtist = fitText(artist.toUpperCase(), subTextPaint, w * 0.80f);
            subTextPaint.setLetterSpacing(0.14f);
            subTextPaint.setColor(Theme.withAlpha(0xFFFFFFFF, 200));
            c.drawText(shownArtist, w * 0.5f, baseY + artistSz * 1.48f, subTextPaint);
            subTextPaint.setLetterSpacing(0f);
        }
        textPaint.clearShadowLayer();
        subTextPaint.clearShadowLayer();
    }

    /** Quadro do GIF animado no tempo pedido (com cache). */
    private Bitmap gifFrame(String path, long posMs) {
        if (gifMoviePath == null || !gifMoviePath.equals(path)) {
            gifMoviePath = path;
            gifMovie = null;
            gifBitmap = null;
            gifTime = -1;
            try { gifMovie = Movie.decodeFile(path); } catch (Throwable ignored) { gifMovie = null; }
        }
        if (gifMovie == null) return null;
        int gw = gifMovie.width(), gh = gifMovie.height();
        if (gw <= 0 || gh <= 0) return null;

        int gifDur = gifMovie.duration();
        int t = gifDur > 0 ? (int) (posMs % gifDur) : 0;
        if (!gifLoop && gifDur > 0 && posMs > gifDur) t = gifDur - 1;
        if (gifBitmap == null || gifBitmap.getWidth() != gw || gifBitmap.getHeight() != gh) {
            gifBitmap = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888);
            gifTime = -1;
        }
        if (t != gifTime) {
            gifTime = t;
            Canvas gc = new Canvas(gifBitmap);
            gc.drawColor(0, PorterDuff.Mode.CLEAR);
            gifMovie.setTime(t);
            gifMovie.draw(gc, 0, 0);
        }
        return gifBitmap;
    }

    private boolean gifLoop = true;

    /** Bitmap da mídia central escolhida (imagem estática ou quadro do GIF). */
    private Bitmap centerMedia(Config cfg) {
        String p = cfg.centerImagePath;
        if (p == null || p.isEmpty()) return null;
        if (p.toLowerCase(Locale.US).endsWith(".gif")) return centerGifFrame(p);
        if (!p.equals(centerImgPath)) {
            centerImgPath = p;
            centerImg = null;
            try { centerImg = BitmapFactory.decodeFile(p); } catch (Throwable ignored) { }
        }
        return centerImg;
    }

    /** Quadro do GIF central no tempo atual (com cache). */
    private Bitmap centerGifFrame(String path) {
        if (centerGifPath == null || !centerGifPath.equals(path)) {
            centerGifPath = path;
            centerGifMovie = null;
            centerGifBitmap = null;
            centerGifTime = -1;
            try { centerGifMovie = Movie.decodeFile(path); } catch (Throwable ignored) { }
        }
        if (centerGifMovie == null) return null;
        int gw = centerGifMovie.width();
        int gh = centerGifMovie.height();
        if (gw <= 0 || gh <= 0) return null;
        int dur = centerGifMovie.duration();
        int t = dur > 0 ? (int) (posMsNow % dur) : 0;
        if (centerGifBitmap == null || centerGifBitmap.getWidth() != gw
                || centerGifBitmap.getHeight() != gh) {
            centerGifBitmap = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888);
            centerGifTime = -1;
        }
        if (t != centerGifTime) {
            centerGifTime = t;
            Canvas gc = new Canvas(centerGifBitmap);
            gc.drawColor(0, PorterDuff.Mode.CLEAR);
            centerGifMovie.setTime(t);
            centerGifMovie.draw(gc, 0, 0);
        }
        return centerGifBitmap;
    }

    /** true na exportação: cada quadro do vídeo de fundo é decodificado exato. */
    public boolean exactVideoFrames = false;

    /** Quadro do vídeo de fundo no tempo pedido. */
    private Bitmap videoFrame(String path, long posMs, boolean loop) {
        if (videoSource == null) videoSource = new VideoFrameSource();
        return videoSource.get(path, posMs, exactVideoFrames, loop);
    }

    private static String fitText(String s, Paint p, float maxW) {
        if (p.measureText(s) <= maxW) return s;
        String ell = "…";
        int end = s.length();
        while (end > 3 && p.measureText(s.substring(0, end) + ell) > maxW) end--;
        return s.substring(0, end) + ell;
    }

    private static float sampleSmooth(float[] arr, float idx) {
        int max = arr.length - 1;
        if (idx <= 0) return arr[0];
        if (idx >= max) return arr[max];
        int i0 = (int) idx;
        float f = idx - i0;
        return arr[i0] * (1f - f) + arr[i0 + 1] * f;
    }
}
