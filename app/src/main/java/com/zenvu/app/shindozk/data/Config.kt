package com.zenvu.app.shindozk.data

import android.content.Context

/**
 * Configuração completa e editável do projeto Zenvu, com persistência automática.
 */
data class Config(
    var style: Int = STYLE_NCS,
    var paletteIndex: Int = 0,
    var primaryColor: Int = PALETTE_PRIMARY[0],
    var secondaryColor: Int = PALETTE_SECONDARY[0],
    var bgColor: Int = PALETTE_BG[0],
    var glowEnabled: Boolean = true,
    var glowStrength: Float = 0.30f,
    var sensitivity: Float = 1.0f,
    var barThickness: Float = 1.0f,
    var smoothing: Float = 0.72f,
    var rotationSpeed: Float = 0.35f,
    var scale: Float = 1.0f,
    var verticalOffset: Float = 0.0f,
    var barCount: Int = 64,

    // Batida / Shake / Chromatic
    var bassShake: Boolean = true,
    var shakeStrength: Float = 0.30f,
    var zoomPunch: Float = 0.30f,
    var chromaticEnabled: Boolean = true,
    var chromaticStrength: Float = 0.30f,
    var beatFlash: Boolean = false,
    var beatSensitivity: Float = 0.60f,

    // Partículas
    var particlesEnabled: Boolean = true,
    var particleStyle: Int = PARTICLE_SPARKS,
    var particleDensity: Float = 0.30f,
    var particleSpeed: Float = 1.0f,
    var particleBurst: Boolean = true,

    // Fundo
    var useBgImage: Boolean = true,
    var bgMediaKind: Int = BG_MEDIA_NONE,
    var bgMediaPath: String = "",
    var bgMediaLoop: Boolean = true,
    var useAlbumArtAsBg: Boolean = true,
    var animatedBg: Boolean = true,
    var bgBlur: Float = 0.55f,
    var bgDim: Float = 0.55f,
    var vignette: Float = 0.65f,
    var bgBeatZoom: Boolean = true,
    var bgBeatStrength: Float = 0.75f,

    // Centro (capa / logo)
    var showCenterCover: Boolean = true,
    var centerSize: Float = 1.0f,
    var centerImagePath: String = "",

    // Texto overlay
    var showText: Boolean = true,
    var titleText: String = "ZENVU",
    var artistText: String = "Audio Visualizer",
    var textPosition: Int = TEXT_BOTTOM,
    var textFont: Int = 0,
    var textAnim: Int = 0,
    var textStyle: Int = 0,
    var textSize: Float = 1.0f,

    // Formato & Exportação
    var aspectRatio: Int = RATIO_9_16,
    var export1080p: Boolean = false,
    var exportFps: Int = 30,
    var loopAudio: Boolean = true,

    // Marca d'água / logo
    var logoEnabled: Boolean = false,
    var logoPath: String = "",
    var logoPosition: Int = LOGO_TOP_RIGHT,
    var logoSize: Float = 1.0f,
    var logoOpacity: Float = 0.9f,
    var logoCorner: Float = 0f,

    // Efeitos de batida e textura
    var shockwave: Boolean = true,
    var shockwaveStrength: Float = 0.30f,
    var colorOnBeat: Boolean = true,
    var grainEnabled: Boolean = false,
    var grainAmount: Float = 0.30f,
    var textBeat: Boolean = true,

    // Clipes de efeito na linha do tempo ("tipo,início,fim;...")
    var effectClips: String = ""
) {
    fun applyPalette(idx: Int, seed: StudioPaletteSeed? = null) {
        paletteIndex = idx.coerceIn(0, PALETTE_NAMES.lastIndex)
        if (paletteIndex == PALETTE_NAMES.lastIndex && seed != null) {
            primaryColor = seed.primary
            secondaryColor = seed.tertiary
            bgColor = seed.background
        } else {
            primaryColor = PALETTE_PRIMARY[paletteIndex]
            secondaryColor = PALETTE_SECONDARY[paletteIndex]
            bgColor = PALETTE_BG[paletteIndex]
        }
    }

    fun applyPreset(preset: Int, seed: StudioPaletteSeed? = null) {
        when (preset) {
            0 -> {
                style = STYLE_NCS
                applyPalette(0, seed)
                particleStyle = PARTICLE_SPARKS
                particlesEnabled = true
                particleBurst = true
                bassShake = true
                shakeStrength = 0.55f
                zoomPunch = 0.75f
                chromaticEnabled = true
                chromaticStrength = 0.50f
                glowEnabled = true
                glowStrength = 0.85f
                rotationSpeed = 0.40f
            }
            1 -> {
                style = STYLE_TRAP
                applyPalette(1, seed)
                particleStyle = PARTICLE_SPARKS
                particlesEnabled = true
                particleBurst = true
                bassShake = true
                shakeStrength = 0.85f
                zoomPunch = 0.95f
                chromaticEnabled = true
                chromaticStrength = 0.65f
                glowEnabled = true
                glowStrength = 0.90f
                rotationSpeed = 0.25f
            }
            2 -> {
                style = STYLE_CHILL
                applyPalette(2, seed)
                particleStyle = PARTICLE_BOKEH
                particlesEnabled = true
                particleBurst = false
                bassShake = true
                shakeStrength = 0.22f
                zoomPunch = 0.35f
                chromaticEnabled = false
                glowEnabled = true
                glowStrength = 0.65f
                rotationSpeed = 0.15f
            }
            3 -> {
                style = STYLE_ORBIT
                applyPalette(6, seed)
                particleStyle = PARTICLE_DUST
                particlesEnabled = true
                particleBurst = false
                bassShake = true
                shakeStrength = 0.20f
                zoomPunch = 0.45f
                chromaticEnabled = false
                glowEnabled = true
                glowStrength = 0.45f
                rotationSpeed = 0.30f
            }
        }
    }

    fun getExportWidth(): Int {
        val shortSide = if (export1080p) 1080 else 720
        val longSide = if (export1080p) 1920 else 1280
        return when (aspectRatio) {
            RATIO_16_9 -> longSide
            RATIO_1_1 -> shortSide
            else -> shortSide
        }
    }

    fun getExportHeight(): Int {
        val shortSide = if (export1080p) 1080 else 720
        val longSide = if (export1080p) 1920 else 1280
        return when (aspectRatio) {
            RATIO_16_9 -> shortSide
            RATIO_1_1 -> shortSide
            else -> longSide
        }
    }

    fun getAspectFloat(): Float = when (aspectRatio) {
        RATIO_16_9 -> 16f / 9f
        RATIO_1_1 -> 1f
        else -> 9f / 16f
    }

    fun save(ctx: Context) = saveTo(ctx, PREFS)

    fun saveTo(ctx: Context, prefsName: String) {
        ctx.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().apply {
            putInt("style", style)
            putInt("paletteIndex", paletteIndex)
            putInt("primaryColor", primaryColor)
            putInt("secondaryColor", secondaryColor)
            putInt("bgColor", bgColor)
            putBoolean("glowEnabled", glowEnabled)
            putFloat("glowStrength", glowStrength)
            putFloat("sensitivity", sensitivity)
            putFloat("barThickness", barThickness)
            putFloat("smoothing", smoothing)
            putFloat("rotationSpeed", rotationSpeed)
            putFloat("scale", scale)
            putFloat("verticalOffset", verticalOffset)
            putInt("barCount", barCount)
            putBoolean("bassShake", bassShake)
            putFloat("shakeStrength", shakeStrength)
            putFloat("zoomPunch", zoomPunch)
            putBoolean("chromaticEnabled", chromaticEnabled)
            putFloat("chromaticStrength", chromaticStrength)
            putBoolean("beatFlash", beatFlash)
            putFloat("beatSensitivity", beatSensitivity)
            putBoolean("particlesEnabled", particlesEnabled)
            putInt("particleStyle", particleStyle)
            putFloat("particleDensity", particleDensity)
            putFloat("particleSpeed", particleSpeed)
            putBoolean("particleBurst", particleBurst)
            putBoolean("useBgImage", useBgImage)
            putInt("bgMediaKind", bgMediaKind)
            putString("bgMediaPath", bgMediaPath)
            putBoolean("bgMediaLoop", bgMediaLoop)
            putBoolean("useAlbumArtAsBg", useAlbumArtAsBg)
            putBoolean("animatedBg", animatedBg)
            putFloat("bgBlur", bgBlur)
            putFloat("bgDim", bgDim)
            putFloat("vignette", vignette)
            putInt("textStyle", textStyle)
            putFloat("bgBeatStrength", bgBeatStrength)
            putBoolean("bgBeatZoom", bgBeatZoom)
            putBoolean("showCenterCover", showCenterCover)
            putFloat("centerSize", centerSize)
            putString("centerImagePath", centerImagePath)
            putBoolean("showText", showText)
            putString("titleText", titleText)
            putString("artistText", artistText)
            putInt("textPosition", textPosition)
            putInt("textFont", textFont)
            putInt("textAnim", textAnim)
            putFloat("textSize", textSize)
            putInt("aspectRatio", aspectRatio)
            putBoolean("export1080p", export1080p)
            putInt("exportFps", exportFps)
            putBoolean("loopAudio", loopAudio)
            putBoolean("logoEnabled", logoEnabled)
            putString("logoPath", logoPath)
            putInt("logoPosition", logoPosition)
            putFloat("logoSize", logoSize)
            putFloat("logoOpacity", logoOpacity)
            putFloat("logoCorner", logoCorner)
            putBoolean("shockwave", shockwave)
            putFloat("shockwaveStrength", shockwaveStrength)
            putBoolean("colorOnBeat", colorOnBeat)
            putBoolean("grainEnabled", grainEnabled)
            putFloat("grainAmount", grainAmount)
            putBoolean("textBeat", textBeat)
            putString("effectClips", effectClips)
            apply()
        }
    }

    fun load(ctx: Context, seed: StudioPaletteSeed? = null) = loadFrom(ctx, seed, PREFS)

    fun loadFrom(ctx: Context, seed: StudioPaletteSeed? = null, prefsName: String) {
        val p = ctx.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        style = p.getInt("style", STYLE_NCS)
        paletteIndex = p.getInt("paletteIndex", 0)
        primaryColor = p.getInt("primaryColor", PALETTE_PRIMARY[0])
        secondaryColor = p.getInt("secondaryColor", PALETTE_SECONDARY[0])
        bgColor = p.getInt("bgColor", PALETTE_BG[0])
        if (paletteIndex == PALETTE_NAMES.lastIndex && seed != null) {
            primaryColor = seed.primary
            secondaryColor = seed.tertiary
            bgColor = seed.background
        }
        glowEnabled = p.getBoolean("glowEnabled", true)
        glowStrength = p.getFloat("glowStrength", 0.75f)
        sensitivity = p.getFloat("sensitivity", 1.0f)
        barThickness = p.getFloat("barThickness", 1.0f)
        smoothing = p.getFloat("smoothing", 0.72f)
        rotationSpeed = p.getFloat("rotationSpeed", 0.35f)
        scale = p.getFloat("scale", 1.0f)
        verticalOffset = p.getFloat("verticalOffset", 0.0f)
        barCount = p.getInt("barCount", 64)
        bassShake = p.getBoolean("bassShake", true)
        shakeStrength = p.getFloat("shakeStrength", 0.65f)
        zoomPunch = p.getFloat("zoomPunch", 0.70f)
        chromaticEnabled = p.getBoolean("chromaticEnabled", true)
        chromaticStrength = p.getFloat("chromaticStrength", 0.55f)
        beatFlash = p.getBoolean("beatFlash", false)
        beatSensitivity = p.getFloat("beatSensitivity", 0.60f)
        particlesEnabled = p.getBoolean("particlesEnabled", true)
        particleStyle = p.getInt("particleStyle", PARTICLE_SPARKS)
        particleDensity = p.getFloat("particleDensity", 0.70f)
        particleSpeed = p.getFloat("particleSpeed", 1.0f)
        particleBurst = p.getBoolean("particleBurst", true)
        useBgImage = p.getBoolean("useBgImage", true)
        bgMediaKind = p.getInt("bgMediaKind", BG_MEDIA_NONE)
        bgMediaPath = p.getString("bgMediaPath", "") ?: ""
        bgMediaLoop = p.getBoolean("bgMediaLoop", true)
        useAlbumArtAsBg = p.getBoolean("useAlbumArtAsBg", true)
        animatedBg = p.getBoolean("animatedBg", true)
        bgBlur = p.getFloat("bgBlur", 0.55f)
        bgDim = p.getFloat("bgDim", 0.55f)
        vignette = p.getFloat("vignette", 0.65f)
        textStyle = p.getInt("textStyle", 0)
        bgBeatStrength = p.getFloat("bgBeatStrength", 0.75f)
        bgBeatZoom = p.getBoolean("bgBeatZoom", true)
        showCenterCover = p.getBoolean("showCenterCover", true)
        centerSize = p.getFloat("centerSize", 1.0f)
        centerImagePath = p.getString("centerImagePath", "") ?: ""
        showText = p.getBoolean("showText", true)
        titleText = p.getString("titleText", "ZENVU") ?: "ZENVU"
        artistText = p.getString("artistText", "Audio Visualizer") ?: "Audio Visualizer"
        textPosition = p.getInt("textPosition", TEXT_BOTTOM)
        textFont = p.getInt("textFont", 0)
        textAnim = p.getInt("textAnim", 0)
        textSize = p.getFloat("textSize", 1.0f)
        aspectRatio = p.getInt("aspectRatio", RATIO_9_16)
        export1080p = p.getBoolean("export1080p", false)
        exportFps = p.getInt("exportFps", 30)
        loopAudio = p.getBoolean("loopAudio", true)
        logoEnabled = p.getBoolean("logoEnabled", false)
        logoPath = p.getString("logoPath", "") ?: ""
        logoPosition = p.getInt("logoPosition", LOGO_TOP_RIGHT)
        logoSize = p.getFloat("logoSize", 1.0f)
        logoOpacity = p.getFloat("logoOpacity", 0.9f)
        logoCorner = p.getFloat("logoCorner", 0f)
        shockwave = p.getBoolean("shockwave", true)
        shockwaveStrength = p.getFloat("shockwaveStrength", 0.75f)
        colorOnBeat = p.getBoolean("colorOnBeat", true)
        grainEnabled = p.getBoolean("grainEnabled", false)
        grainAmount = p.getFloat("grainAmount", 0.25f)
        textBeat = p.getBoolean("textBeat", true)
        effectClips = p.getString("effectClips", "") ?: ""
        if (titleText.trim().equals("LUME", ignoreCase = true)) {
            titleText = "ZENVU"
        }
    }

    companion object {
        const val STYLE_NCS = 0
        const val STYLE_TRAP = 1
        const val STYLE_CHILL = 2
        const val STYLE_BARS = 3
        const val STYLE_ORBIT = 4
        const val STYLE_MIRROR = 5
        const val STYLE_RINGS = 6

        val STYLE_NAMES = arrayOf(
            "NCS Radial", "TrapNation", "ChillNation", "Barras", "Órbita", "Espelho", "Anéis"
        )

        const val PARTICLE_DUST = 0
        const val PARTICLE_SPARKS = 1
        const val PARTICLE_BOKEH = 2
        const val PARTICLE_STARS = 3
        const val PARTICLE_RAIN = 4
        const val PARTICLE_ORBIT = 5
        const val PARTICLE_CONFETTI = 6

        val PARTICLE_NAMES = arrayOf(
            "Poeira", "Faíscas", "Bokeh", "Estrelas", "Chuva", "Órbita", "Confete"
        )

        const val RATIO_9_16 = 0
        const val RATIO_16_9 = 1
        const val RATIO_1_1 = 2

        val RATIO_NAMES = arrayOf("9:16", "16:9", "1:1")
        val RATIO_LABELS = arrayOf("Vertical 9:16", "Widescreen 16:9", "Quadrado 1:1")

        const val TEXT_BOTTOM = 0
        const val TEXT_CENTER = 1
        const val TEXT_TOP = 2
        val TEXT_POS_NAMES = arrayOf("Inferior", "Centro", "Superior")

        val PALETTE_NAMES = arrayOf(
            "NCS Neon", "Trap Gold", "Chill Sunset", "Cyber", "Emerald", "Mono", "Material You"
        )
        val PALETTE_PRIMARY = intArrayOf(
            0xFF38BDF8.toInt(),
            0xFFFBBF24.toInt(),
            0xFFFB7185.toInt(),
            0xFFEC4899.toInt(),
            0xFF34D399.toInt(),
            0xFFF3F4F6.toInt(),
            0xFFB8C4FF.toInt()
        )
        val PALETTE_SECONDARY = intArrayOf(
            0xFF818CF8.toInt(),
            0xFFFB923C.toInt(),
            0xFFA78BFA.toInt(),
            0xFF22D3EE.toInt(),
            0xFF2DD4BF.toInt(),
            0xFF9CA3AF.toInt(),
            0xFFE6BADA.toInt()
        )
        val PALETTE_BG = intArrayOf(
            0xFF070B14.toInt(),
            0xFF0F0B06.toInt(),
            0xFF120912.toInt(),
            0xFF0B0614.toInt(),
            0xFF061210.toInt(),
            0xFF0B0C0E.toInt(),
            0xFF0E1015.toInt()
        )

        const val BG_MEDIA_NONE = 0
        const val BG_MEDIA_GIF = 1
        const val BG_MEDIA_VIDEO = 2

        val TEXT_FONT_NAMES = arrayOf(
            "Sans", "Leve", "Condensada", "Black", "Serifa", "Serifa itál.", "Mono", "Casual",
            "Serifa mono", "Small caps", "Cursiva", "Fina"
        )
        val TEXT_FONT_FAMILIES = arrayOf(
            "sans-serif", "sans-serif-light", "sans-serif-condensed", "sans-serif-black",
            "serif", "serif", "monospace", "casual",
            "serif-monospace", "sans-serif-smallcaps", "cursive", "sans-serif-thin"
        )
        val TEXT_FONT_ITALIC = booleanArrayOf(
            false, false, false, false, false, true, false, false, false, false, false, false
        )
        val TEXT_ANIM_NAMES = arrayOf(
            "Nenhuma", "Pulso", "Bounce", "Fade", "Slide", "Neon", "Glitch", "Onda", "Zoom"
        )
        val TEXT_STYLE_NAMES = arrayOf("Preenchido", "Contornado", "Neon")

        const val LOGO_TOP_LEFT = 0
        const val LOGO_TOP_RIGHT = 1
        const val LOGO_BOTTOM_LEFT = 2
        const val LOGO_BOTTOM_RIGHT = 3
        val LOGO_POS_NAMES = arrayOf("Sup. esq.", "Sup. dir.", "Inf. esq.", "Inf. dir.")

        private const val PREFS = "lume_config_v2"
    }
}
