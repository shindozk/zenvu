package com.zenvu.app.shindozk.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Semantic Material You studio tokens adapted automatically to wallpaper palette and dark/light mode.
 */
@Immutable
data class ZenvuStudioPalette(
    val canvas: Color,
    val deckSurface: Color,
    val panelSurface: Color,
    val panelElevated: Color,
    val panelHighest: Color,
    val circleButton: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val laneAudio: Color,
    val laneAudioContent: Color,
    val laneText: Color,
    val laneTextContent: Color,
    val laneFx: Color,
    val laneFxContent: Color,
    val laneMediaStart: Color,
    val laneMediaEnd: Color,
    val timelineBg: Color,
    val isDark: Boolean
)

val LocalStudioPalette = staticCompositionLocalOf {
    ZenvuStudioPalette(
        canvas = Color.Unspecified,
        deckSurface = Color.Unspecified,
        panelSurface = Color.Unspecified,
        panelElevated = Color.Unspecified,
        panelHighest = Color.Unspecified,
        circleButton = Color.Unspecified,
        hairline = Color.Unspecified,
        hairlineStrong = Color.Unspecified,
        laneAudio = Color.Unspecified,
        laneAudioContent = Color.Unspecified,
        laneText = Color.Unspecified,
        laneTextContent = Color.Unspecified,
        laneFx = Color.Unspecified,
        laneFxContent = Color.Unspecified,
        laneMediaStart = Color.Unspecified,
        laneMediaEnd = Color.Unspecified,
        timelineBg = Color.Unspecified,
        isDark = true
    )
}

val ZenvuShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

fun buildStudioColorScheme(accentIdx: Int, dark: Boolean): ColorScheme {
    val seedPrimary: Color
    val seedSecondary: Color
    val seedTertiary: Color

    when (accentIdx) {
        1 -> {
            seedPrimary = Color(0xFF2563EB)
            seedSecondary = Color(0xFF7C3AED)
            seedTertiary = Color(0xFF0EA5E9)
        }
        2 -> {
            seedPrimary = Color(0xFF7C3AED)
            seedSecondary = Color(0xFF0EA5E9)
            seedTertiary = Color(0xFFEA580C)
        }
        3 -> {
            seedPrimary = Color(0xFFE11D48)
            seedSecondary = Color(0xFFEA580C)
            seedTertiary = Color(0xFF0284C7)
        }
        4 -> {
            seedPrimary = Color(0xFF059669)
            seedSecondary = Color(0xFF0284C7)
            seedTertiary = Color(0xFFD97706)
        }
        else -> {
            seedPrimary = Color(0xFF4F6BFF)
            seedSecondary = Color(0xFF7B5EA7)
            seedTertiary = Color(0xFFB55D7A)
        }
    }

    return if (dark) {
        darkColorScheme(
            primary = when (accentIdx) {
                2 -> Color(0xFFCBB6FF)
                3 -> Color(0xFFFFB2BE)
                4 -> Color(0xFF7CD9B2)
                1 -> Color(0xFFAEC6FF)
                else -> Color(0xFFB9C3FF)
            },
            onPrimary = when (accentIdx) {
                2 -> Color(0xFF331B75)
                3 -> Color(0xFF660020)
                4 -> Color(0xFF003824)
                1 -> Color(0xFF002D6E)
                else -> Color(0xFF1F2A6B)
            },
            primaryContainer = when (accentIdx) {
                2 -> Color(0xFF4B358D)
                3 -> Color(0xFF8E1437)
                4 -> Color(0xFF005136)
                1 -> Color(0xFF0F449C)
                else -> Color(0xFF364283)
            },
            onPrimaryContainer = Color(0xFFECEEFF),
            secondary = when (accentIdx) {
                2 -> Color(0xFF9AD0F5)
                3 -> Color(0xFFFFB891)
                4 -> Color(0xFF8ED1F0)
                1 -> Color(0xFFCFBCFF)
                else -> Color(0xFFC9C3DC)
            },
            onSecondary = Color(0xFF281F3D),
            secondaryContainer = Color(0xFF3A344B),
            onSecondaryContainer = Color(0xFFEAE2FF),
            tertiary = when (accentIdx) {
                2 -> Color(0xFFFFB593)
                3 -> Color(0xFF93CCFF)
                4 -> Color(0xFFF6C46D)
                1 -> Color(0xFF8FD3F4)
                else -> Color(0xFFECB8CA)
            },
            onTertiary = Color(0xFF472531),
            tertiaryContainer = Color(0xFF5D3846),
            onTertiaryContainer = Color(0xFFFFD9E5),
            background = Color(0xFF111318),
            onBackground = Color(0xFFE2E2E9),
            surface = Color(0xFF111318),
            onSurface = Color(0xFFE2E2E9),
            surfaceVariant = Color(0xFF44474F),
            onSurfaceVariant = Color(0xFFC4C6D0),
            surfaceContainerLowest = Color(0xFF0C0E13),
            surfaceContainerLow = Color(0xFF191B20),
            surfaceContainer = Color(0xFF1D2026),
            surfaceContainerHigh = Color(0xFF282A2F),
            surfaceContainerHighest = Color(0xFF33353A),
            outline = Color(0xFF8E9099),
            outlineVariant = Color(0xFF44474F)
        )
    } else {
        lightColorScheme(
            primary = seedPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE0E6FF),
            onPrimaryContainer = Color(0xFF0B1C54),
            secondary = seedSecondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEDE7FF),
            onSecondaryContainer = Color(0xFF27184A),
            tertiary = seedTertiary,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFFD9E3),
            onTertiaryContainer = Color(0xFF3D0C20),
            background = Color(0xFFF9F9FF),
            onBackground = Color(0xFF191C22),
            surface = Color(0xFFF9F9FF),
            onSurface = Color(0xFF191C22),
            surfaceVariant = Color(0xFFE1E2EC),
            onSurfaceVariant = Color(0xFF44474F),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF3F3FA),
            surfaceContainer = Color(0xFFEDEDF4),
            surfaceContainerHigh = Color(0xFFE7E8EF),
            surfaceContainerHighest = Color(0xFFE1E2E9),
            outline = Color(0xFF74777F),
            outlineVariant = Color(0xFFC4C6D0)
        )
    }
}

/**
 * Atmospheric Material You ambient color gradient backdrop matching the Home hero look,
 * designed to give every page (Profile, Settings, Editor, Home) unified depth and warmth.
 */
@Composable
fun ZenvuGradientBackdrop(
    modifier: Modifier = Modifier,
    intense: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val background = MaterialTheme.colorScheme.background

    val topAlpha = if (intense) 0.85f else 0.68f
    val midAlpha = if (intense) 0.42f else 0.30f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to primaryContainer.copy(alpha = topAlpha),
                        0.32f to tertiaryContainer.copy(alpha = midAlpha),
                        0.68f to secondaryContainer.copy(alpha = 0.16f),
                        1.0f to background
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryContainer.copy(alpha = if (intense) 0.44f else 0.32f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.10f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.85f, h * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiaryContainer.copy(alpha = if (intense) 0.34f else 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.14f, h * 0.28f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.14f, h * 0.28f)
            )
        }
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground
        ) {
            content()
        }
    }
}

@Composable
fun ZenvuTheme(
    accentIndex: Int = 0,
    themeMode: Int = 0, // 0=System, 1=Dark, 2=Light
    languageCode: String = "auto",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        1 -> true
        2 -> false
        else -> systemDark
    }
    val context = LocalContext.current

    val colorScheme = if (accentIndex == 0 && Build.VERSION.SDK_INT >= 31) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        buildStudioColorScheme(accentIndex, useDark)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val studioPalette = ZenvuStudioPalette(
        canvas = colorScheme.background,
        deckSurface = colorScheme.surfaceContainerLow,
        panelSurface = colorScheme.surfaceContainer,
        panelElevated = colorScheme.surfaceContainerHigh,
        panelHighest = colorScheme.surfaceContainerHighest,
        circleButton = colorScheme.surfaceContainerHigh,
        hairline = colorScheme.outlineVariant.copy(alpha = if (useDark) 0.38f else 0.55f),
        hairlineStrong = colorScheme.outline.copy(alpha = if (useDark) 0.42f else 0.48f),
        laneAudio = colorScheme.primary,
        laneAudioContent = colorScheme.onPrimary,
        laneText = colorScheme.secondary,
        laneTextContent = colorScheme.onSecondary,
        laneFx = colorScheme.tertiary,
        laneFxContent = colorScheme.onTertiary,
        laneMediaStart = colorScheme.primaryContainer,
        laneMediaEnd = colorScheme.tertiaryContainer,
        timelineBg = colorScheme.surfaceContainerLow,
        isDark = useDark
    )

    val effectiveLang = StudioLanguage.resolveEffectiveCode(languageCode)
    val studioStrings = remember(effectiveLang) { studioStringsFor(effectiveLang) }
    val layoutDirection = if (StudioLanguage.isRtlCode(effectiveLang)) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalStudioPalette provides studioPalette,
        LocalStudioStrings provides studioStrings,
        LocalLayoutDirection provides layoutDirection,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ZenvuTypography,
            shapes = ZenvuShapes,
            content = content
        )
    }
}
