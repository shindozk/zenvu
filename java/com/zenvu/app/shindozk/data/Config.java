package com.zenvu.app.shindozk.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.zenvu.app.shindozk.ui.components.Theme;

/**
 * Configuração completa e editável do projeto Zenvu, com persistência automática.
 */
public final class Config {

    // Estilos de visualizer
    public static final int STYLE_NCS        = 0; // Circular/radial clássico NCS
    public static final int STYLE_TRAP       = 1; // TrapNation: ondas radiais em camadas + embers
    public static final int STYLE_CHILL      = 2; // ChillNation: onda orgânica suave + bokeh
    public static final int STYLE_BARS       = 3; // Barras de estúdio espelhadas com peak dots
    public static final int STYLE_ORBIT      = 4; // Órbita minimalista Material You
    public static final int STYLE_MIRROR     = 5; // Espelho duplo com núcleo luminoso
    public static final int STYLE_RINGS      = 6; // Anéis concêntricos reativos

    public static final String[] STYLE_NAMES = {
            "NCS Radial", "TrapNation", "ChillNation", "Barras", "Órbita", "Espelho", "Anéis"
    };

    // Estilos de partículas
    public static final int PARTICLE_DUST    = 0;
    public static final int PARTICLE_SPARKS  = 1;
    public static final int PARTICLE_BOKEH   = 2;
    public static final int PARTICLE_STARS   = 3;
    public static final int PARTICLE_RAIN    = 4;
    public static final int PARTICLE_ORBIT   = 5;
    public static final int PARTICLE_CONFETTI = 6;

    public static final String[] PARTICLE_NAMES = {
            "Poeira", "Faíscas", "Bokeh", "Estrelas", "Chuva", "Órbita", "Confete"
    };

    // Proporções de vídeo
    public static final int RATIO_9_16 = 0; // Reels / TikTok / Shorts
    public static final int RATIO_16_9 = 1; // YouTube
    public static final int RATIO_1_1  = 2; // Feed / Capa

    public static final String[] RATIO_NAMES = {"9:16", "16:9", "1:1"};
    public static final String[] RATIO_LABELS = {"Vertical 9:16", "Widescreen 16:9", "Quadrado 1:1"};

    // Posições do texto
    public static final int TEXT_BOTTOM = 0;
    public static final int TEXT_CENTER = 1;
    public static final int TEXT_TOP    = 2;

    public static final String[] TEXT_POS_NAMES = {"Inferior", "Centro", "Superior"};

    // Paletas curadas
    public static final String[] PALETTE_NAMES = {
            "NCS Neon", "Trap Gold", "Chill Sunset", "Cyber", "Emerald", "Mono", "Material You"
    };
    public static final int[] PALETTE_PRIMARY = {
            0xFF38BDF8, 0xFFFBBF24, 0xFFFB7185, 0xFFEC4899, 0xFF34D399, 0xFFF3F4F6, 0xFFB8C4FF
    };
    public static final int[] PALETTE_SECONDARY = {
            0xFF818CF8, 0xFFFB923C, 0xFFA78BFA, 0xFF22D3EE, 0xFF2DD4BF, 0xFF9CA3AF, 0xFFE6BADA
    };
    public static final int[] PALETTE_BG = {
            0xFF070B14, 0xFF0F0B06, 0xFF120912, 0xFF0B0614, 0xFF061210, 0xFF0B0C0E, 0xFF0E1015
    };

    // --- Campos editáveis ---
    public int style = STYLE_NCS;
    public int paletteIndex = 0;
    public int primaryColor = PALETTE_PRIMARY[0];
    public int secondaryColor = PALETTE_SECONDARY[0];
    public int bgColor = PALETTE_BG[0];
    public boolean glowEnabled = true;
    public float glowStrength = 0.75f;     // 0..1.5
    public float sensitivity = 1.0f;       // 0.4..2.0
    public float barThickness = 1.0f;      // 0.5..1.8
    public float smoothing = 0.72f;        // 0.2..0.92
    public float rotationSpeed = 0.35f;    // 0..1.5
    public float scale = 1.0f;             // 0.6..1.4
    public float verticalOffset = 0.0f;    // -0.3..0.3
    public int barCount = 64;              // 32..96

    // Batida / Shake / Chromatic
    public boolean bassShake = false;
    public float shakeStrength = 0.65f;    // 0..1.5
    public float zoomPunch = 0.70f;        // 0..1.5
    public boolean chromaticEnabled = false;
    public float chromaticStrength = 0.55f;// 0..1.5
    public boolean beatFlash = false;
    public float beatSensitivity = 0.60f;  // 0.2..1.0

    // Partículas
    public boolean particlesEnabled = false;
    public int particleStyle = PARTICLE_SPARKS;
    public float particleDensity = 0.70f;  // 0.2..1.5
    public float particleSpeed = 1.0f;     // 0.3..2.0
    public boolean particleBurst = true;

    // Fundo
    // Mídia de fundo (vídeo mudo ou GIF)
    public static final int BG_MEDIA_NONE = 0;
    public static final int BG_MEDIA_GIF = 1;
    public static final int BG_MEDIA_VIDEO = 2;

    public boolean useBgImage = true;
    public int bgMediaKind = BG_MEDIA_NONE;
    public String bgMediaPath = "";
    public boolean bgMediaLoop = true;
    public boolean useAlbumArtAsBg = true;
    public boolean animatedBg = true;
    public float bgBlur = 0.55f;           // 0..1
    public float bgDim = 0.55f;            // 0..0.9
    public float vignette = 0.65f;         // 0..1
    public boolean bgBeatZoom = true;      // zoom do fundo sincronizado com a batida
    public float bgBeatStrength = 0.75f;   // 0..1.5

    // Centro (capa / logo)
    public boolean showCenterCover = true;
    public float centerSize = 1.0f;        // 0.6..1.4
    /** Imagem ou GIF personalizado no centro do visualizador (vazio = capa/gradiente). */
    public String centerImagePath = "";

    // Texto overlay
    public boolean showText = true;
    public String titleText = "ZENVU";
    public String artistText = "Audio Visualizer";
    public int textPosition = TEXT_BOTTOM;

    // Fontes e animações do texto
    public static final String[] TEXT_FONT_NAMES = {
            "Sans", "Leve", "Condensada", "Black", "Serifa", "Serifa itál.", "Mono", "Casual",
            "Serifa mono", "Small caps", "Cursiva", "Fina"
    };
    public static final String[] TEXT_FONT_FAMILIES = {
            "sans-serif", "sans-serif-light", "sans-serif-condensed", "sans-serif-black",
            "serif", "serif", "monospace", "casual",
            "serif-monospace", "sans-serif-smallcaps", "cursive", "sans-serif-thin"
    };
    public static final boolean[] TEXT_FONT_ITALIC = {
            false, false, false, false, false, true, false, false, false, false, false, false
    };
    public static final String[] TEXT_ANIM_NAMES = {
            "Nenhuma", "Pulso", "Bounce", "Fade", "Slide", "Neon", "Glitch", "Onda", "Zoom"
    };

    public static final String[] TEXT_STYLE_NAMES = {"Preenchido", "Contornado", "Neon"};

    public int textFont = 0;
    public int textAnim = 0;
    public int textStyle = 0;
    public float textSize = 1.0f;          // 0.6..1.6

    // Formato & Exportação
    public int aspectRatio = RATIO_9_16;
    public boolean export1080p = false;    // false = 720p, true = 1080p
    public int exportFps = 30;             // 30 ou 60
    public boolean loopAudio = true;

    // Marca d'água / logo
    public static final int LOGO_TOP_LEFT = 0;
    public static final int LOGO_TOP_RIGHT = 1;
    public static final int LOGO_BOTTOM_LEFT = 2;
    public static final int LOGO_BOTTOM_RIGHT = 3;
    public static final String[] LOGO_POS_NAMES = {"Sup. esq.", "Sup. dir.", "Inf. esq.", "Inf. dir."};

    public boolean logoEnabled = false;
    public String logoPath = "";
    public int logoPosition = LOGO_TOP_RIGHT;
    public float logoSize = 1.0f;          // 0.5..2.2
    public float logoOpacity = 0.9f;       // 0.15..1
    public float logoCorner = 0f;          // 0..1 arredondamento dos cantos da logo

    // Efeitos de batida e textura
    public boolean shockwave = false;
    public float shockwaveStrength = 0.75f;
    public boolean colorOnBeat = false;
    public boolean grainEnabled = false;
    public float grainAmount = 0.25f;
    public boolean textBeat = false;

    // Clipes de efeito na linha do tempo ("tipo,início,fim;...")
    public String effectClips = "";

    private static final String PREFS = "lume_config_v2";

    public void applyPalette(int idx, Theme theme) {
        paletteIndex = Math.max(0, Math.min(PALETTE_NAMES.length - 1, idx));
        if (paletteIndex == PALETTE_NAMES.length - 1 && theme != null) {
            primaryColor = theme.primary;
            secondaryColor = theme.tertiary;
            bgColor = theme.background;
        } else {
            primaryColor = PALETTE_PRIMARY[paletteIndex];
            secondaryColor = PALETTE_SECONDARY[paletteIndex];
            bgColor = PALETTE_BG[paletteIndex];
        }
    }

    /** Aplica um preset completo (estilo + paleta + efeitos). */
    public void applyPreset(int preset, Theme theme) {
        switch (preset) {
            case 0: // NCS Classic
                style = STYLE_NCS;
                applyPalette(0, theme);
                particleStyle = PARTICLE_SPARKS;
                particlesEnabled = true;
                particleBurst = true;
                bassShake = true;
                shakeStrength = 0.55f;
                zoomPunch = 0.75f;
                chromaticEnabled = true;
                chromaticStrength = 0.50f;
                glowEnabled = true;
                glowStrength = 0.85f;
                rotationSpeed = 0.40f;
                break;
            case 1: // TrapNation
                style = STYLE_TRAP;
                applyPalette(1, theme);
                particleStyle = PARTICLE_SPARKS;
                particlesEnabled = true;
                particleBurst = true;
                bassShake = true;
                shakeStrength = 0.85f;
                zoomPunch = 0.95f;
                chromaticEnabled = true;
                chromaticStrength = 0.65f;
                glowEnabled = true;
                glowStrength = 0.90f;
                rotationSpeed = 0.25f;
                break;
            case 2: // ChillNation
                style = STYLE_CHILL;
                applyPalette(2, theme);
                particleStyle = PARTICLE_BOKEH;
                particlesEnabled = true;
                particleBurst = false;
                bassShake = true;
                shakeStrength = 0.22f;
                zoomPunch = 0.35f;
                chromaticEnabled = false;
                glowEnabled = true;
                glowStrength = 0.65f;
                rotationSpeed = 0.15f;
                break;
            case 3: // Minimal You
                style = STYLE_ORBIT;
                applyPalette(6, theme);
                particleStyle = PARTICLE_DUST;
                particlesEnabled = true;
                particleBurst = false;
                bassShake = true;
                shakeStrength = 0.20f;
                zoomPunch = 0.45f;
                chromaticEnabled = false;
                glowEnabled = true;
                glowStrength = 0.45f;
                rotationSpeed = 0.30f;
                break;
        }
    }

    public int getExportWidth() {
        int shortSide = export1080p ? 1080 : 720;
        int longSide = export1080p ? 1920 : 1280;
        switch (aspectRatio) {
            case RATIO_16_9: return longSide;
            case RATIO_1_1:  return shortSide;
            default:         return shortSide;
        }
    }

    public int getExportHeight() {
        int shortSide = export1080p ? 1080 : 720;
        int longSide = export1080p ? 1920 : 1280;
        switch (aspectRatio) {
            case RATIO_16_9: return shortSide;
            case RATIO_1_1:  return shortSide;
            default:         return longSide;
        }
    }

    public float getAspectFloat() {
        switch (aspectRatio) {
            case RATIO_16_9: return 16f / 9f;
            case RATIO_1_1:  return 1f;
            default:         return 9f / 16f;
        }
    }

    public void save(Context ctx) { saveTo(ctx, PREFS); }

    public void saveTo(Context ctx, String prefsName) {
        SharedPreferences.Editor e = ctx.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit();
        e.putInt("style", style);
        e.putInt("paletteIndex", paletteIndex);
        e.putInt("primaryColor", primaryColor);
        e.putInt("secondaryColor", secondaryColor);
        e.putInt("bgColor", bgColor);
        e.putBoolean("glowEnabled", glowEnabled);
        e.putFloat("glowStrength", glowStrength);
        e.putFloat("sensitivity", sensitivity);
        e.putFloat("barThickness", barThickness);
        e.putFloat("smoothing", smoothing);
        e.putFloat("rotationSpeed", rotationSpeed);
        e.putFloat("scale", scale);
        e.putFloat("verticalOffset", verticalOffset);
        e.putInt("barCount", barCount);
        e.putBoolean("bassShake", bassShake);
        e.putFloat("shakeStrength", shakeStrength);
        e.putFloat("zoomPunch", zoomPunch);
        e.putBoolean("chromaticEnabled", chromaticEnabled);
        e.putFloat("chromaticStrength", chromaticStrength);
        e.putBoolean("beatFlash", beatFlash);
        e.putFloat("beatSensitivity", beatSensitivity);
        e.putBoolean("particlesEnabled", particlesEnabled);
        e.putInt("particleStyle", particleStyle);
        e.putFloat("particleDensity", particleDensity);
        e.putFloat("particleSpeed", particleSpeed);
        e.putBoolean("particleBurst", particleBurst);
        e.putBoolean("useBgImage", useBgImage);
        e.putInt("bgMediaKind", bgMediaKind);
        e.putString("bgMediaPath", bgMediaPath);
        e.putBoolean("bgMediaLoop", bgMediaLoop);
        e.putBoolean("useAlbumArtAsBg", useAlbumArtAsBg);
        e.putBoolean("animatedBg", animatedBg);
        e.putFloat("bgBlur", bgBlur);
        e.putFloat("bgDim", bgDim);
        e.putFloat("vignette", vignette);
        e.putInt("textStyle", textStyle);
        e.putFloat("bgBeatStrength", bgBeatStrength);
        e.putBoolean("bgBeatZoom", bgBeatZoom);
        e.putBoolean("showCenterCover", showCenterCover);
        e.putFloat("centerSize", centerSize);
        e.putString("centerImagePath", centerImagePath);
        e.putBoolean("showText", showText);
        e.putString("titleText", titleText);
        e.putString("artistText", artistText);
        e.putInt("textPosition", textPosition);
        e.putInt("textFont", textFont);
        e.putInt("textAnim", textAnim);
        e.putFloat("textSize", textSize);
        e.putInt("aspectRatio", aspectRatio);
        e.putBoolean("export1080p", export1080p);
        e.putInt("exportFps", exportFps);
        e.putBoolean("loopAudio", loopAudio);
        e.putBoolean("logoEnabled", logoEnabled);
        e.putString("logoPath", logoPath);
        e.putInt("logoPosition", logoPosition);
        e.putFloat("logoSize", logoSize);
        e.putFloat("logoOpacity", logoOpacity);
        e.putFloat("logoCorner", logoCorner);
        e.putBoolean("shockwave", shockwave);
        e.putFloat("shockwaveStrength", shockwaveStrength);
        e.putBoolean("colorOnBeat", colorOnBeat);
        e.putBoolean("grainEnabled", grainEnabled);
        e.putFloat("grainAmount", grainAmount);
        e.putBoolean("textBeat", textBeat);
        e.putString("effectClips", effectClips);
        e.apply();
    }

    public void load(Context ctx, Theme theme) { loadFrom(ctx, theme, PREFS); }

    public void loadFrom(Context ctx, Theme theme, String prefsName) {
        SharedPreferences p = ctx.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
        style = p.getInt("style", STYLE_NCS);
        paletteIndex = p.getInt("paletteIndex", 0);
        primaryColor = p.getInt("primaryColor", PALETTE_PRIMARY[0]);
        secondaryColor = p.getInt("secondaryColor", PALETTE_SECONDARY[0]);
        bgColor = p.getInt("bgColor", PALETTE_BG[0]);
        if (paletteIndex == PALETTE_NAMES.length - 1 && theme != null) {
            primaryColor = theme.primary;
            secondaryColor = theme.tertiary;
            bgColor = theme.background;
        }
        glowEnabled = p.getBoolean("glowEnabled", true);
        glowStrength = p.getFloat("glowStrength", 0.75f);
        sensitivity = p.getFloat("sensitivity", 1.0f);
        barThickness = p.getFloat("barThickness", 1.0f);
        smoothing = p.getFloat("smoothing", 0.72f);
        rotationSpeed = p.getFloat("rotationSpeed", 0.35f);
        scale = p.getFloat("scale", 1.0f);
        verticalOffset = p.getFloat("verticalOffset", 0.0f);
        barCount = p.getInt("barCount", 64);
        bassShake = p.getBoolean("bassShake", true);
        shakeStrength = p.getFloat("shakeStrength", 0.65f);
        zoomPunch = p.getFloat("zoomPunch", 0.70f);
        chromaticEnabled = p.getBoolean("chromaticEnabled", true);
        chromaticStrength = p.getFloat("chromaticStrength", 0.55f);
        beatFlash = p.getBoolean("beatFlash", false);
        beatSensitivity = p.getFloat("beatSensitivity", 0.60f);
        particlesEnabled = p.getBoolean("particlesEnabled", true);
        particleStyle = p.getInt("particleStyle", PARTICLE_SPARKS);
        particleDensity = p.getFloat("particleDensity", 0.70f);
        particleSpeed = p.getFloat("particleSpeed", 1.0f);
        particleBurst = p.getBoolean("particleBurst", true);
        useBgImage = p.getBoolean("useBgImage", true);
        bgMediaKind = p.getInt("bgMediaKind", BG_MEDIA_NONE);
        bgMediaPath = p.getString("bgMediaPath", "");
        bgMediaLoop = p.getBoolean("bgMediaLoop", true);
        useAlbumArtAsBg = p.getBoolean("useAlbumArtAsBg", true);
        animatedBg = p.getBoolean("animatedBg", true);
        bgBlur = p.getFloat("bgBlur", 0.55f);
        bgDim = p.getFloat("bgDim", 0.55f);
        vignette = p.getFloat("vignette", 0.65f);
        textStyle = p.getInt("textStyle", 0);
        bgBeatStrength = p.getFloat("bgBeatStrength", 0.75f);
        bgBeatZoom = p.getBoolean("bgBeatZoom", true);
        showCenterCover = p.getBoolean("showCenterCover", true);
        centerSize = p.getFloat("centerSize", 1.0f);
        centerImagePath = p.getString("centerImagePath", "");
        showText = p.getBoolean("showText", true);
        titleText = p.getString("titleText", "ZENVU");
        artistText = p.getString("artistText", "Audio Visualizer");
        textPosition = p.getInt("textPosition", TEXT_BOTTOM);
        textFont = p.getInt("textFont", 0);
        textAnim = p.getInt("textAnim", 0);
        textSize = p.getFloat("textSize", 1.0f);
        aspectRatio = p.getInt("aspectRatio", RATIO_9_16);
        export1080p = p.getBoolean("export1080p", false);
        exportFps = p.getInt("exportFps", 30);
        loopAudio = p.getBoolean("loopAudio", true);
        logoEnabled = p.getBoolean("logoEnabled", false);
        logoPath = p.getString("logoPath", "");
        logoPosition = p.getInt("logoPosition", LOGO_TOP_RIGHT);
        logoSize = p.getFloat("logoSize", 1.0f);
        logoOpacity = p.getFloat("logoOpacity", 0.9f);
        logoCorner = p.getFloat("logoCorner", 0f);
        shockwave = p.getBoolean("shockwave", true);
        shockwaveStrength = p.getFloat("shockwaveStrength", 0.75f);
        colorOnBeat = p.getBoolean("colorOnBeat", true);
        grainEnabled = p.getBoolean("grainEnabled", false);
        grainAmount = p.getFloat("grainAmount", 0.25f);
        textBeat = p.getBoolean("textBeat", true);
        effectClips = p.getString("effectClips", "");
        // migração do nome antigo do app
        if (titleText != null && titleText.trim().equalsIgnoreCase("LUME")) titleText = "ZENVU";
    }

    public Config copy() {
        Config c = new Config();
        c.style = style;
        c.paletteIndex = paletteIndex;
        c.primaryColor = primaryColor;
        c.secondaryColor = secondaryColor;
        c.bgColor = bgColor;
        c.glowEnabled = glowEnabled;
        c.glowStrength = glowStrength;
        c.sensitivity = sensitivity;
        c.barThickness = barThickness;
        c.smoothing = smoothing;
        c.rotationSpeed = rotationSpeed;
        c.scale = scale;
        c.verticalOffset = verticalOffset;
        c.barCount = barCount;
        c.bassShake = bassShake;
        c.shakeStrength = shakeStrength;
        c.zoomPunch = zoomPunch;
        c.chromaticEnabled = chromaticEnabled;
        c.chromaticStrength = chromaticStrength;
        c.beatFlash = beatFlash;
        c.beatSensitivity = beatSensitivity;
        c.particlesEnabled = particlesEnabled;
        c.particleStyle = particleStyle;
        c.particleDensity = particleDensity;
        c.particleSpeed = particleSpeed;
        c.particleBurst = particleBurst;
        c.useBgImage = useBgImage;
        c.bgMediaKind = bgMediaKind;
        c.bgMediaPath = bgMediaPath;
        c.bgMediaLoop = bgMediaLoop;
        c.useAlbumArtAsBg = useAlbumArtAsBg;
        c.animatedBg = animatedBg;
        c.bgBlur = bgBlur;
        c.bgDim = bgDim;
        c.vignette = vignette;
        c.textStyle = textStyle;
        c.bgBeatStrength = bgBeatStrength;
        c.bgBeatZoom = bgBeatZoom;
        c.showCenterCover = showCenterCover;
        c.centerSize = centerSize;
        c.centerImagePath = centerImagePath;
        c.showText = showText;
        c.titleText = titleText;
        c.artistText = artistText;
        c.textPosition = textPosition;
        c.textFont = textFont;
        c.textAnim = textAnim;
        c.textSize = textSize;
        c.aspectRatio = aspectRatio;
        c.export1080p = export1080p;
        c.exportFps = exportFps;
        c.loopAudio = loopAudio;
        c.logoEnabled = logoEnabled;
        c.logoPath = logoPath;
        c.logoPosition = logoPosition;
        c.logoSize = logoSize;
        c.logoOpacity = logoOpacity;
        c.logoCorner = logoCorner;
        c.shockwave = shockwave;
        c.shockwaveStrength = shockwaveStrength;
        c.colorOnBeat = colorOnBeat;
        c.grainEnabled = grainEnabled;
        c.grainAmount = grainAmount;
        c.textBeat = textBeat;
        c.effectClips = effectClips;
        return c;
    }
}
