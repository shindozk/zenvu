package com.zenvu.app.shindozk.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

@Immutable
data class ZenvuStudioPalette(
    val canvasObsidian: Color = Color(0xFF090A0F),
    val panelSurface: Color = Color(0xFF12141C),
    val panelElevated: Color = Color(0xFF191C26),
    val panelHighest: Color = Color(0xFF232734),
    val hairline: Color = Color(0x1FFFFFFF),
    val hairlineStrong: Color = Color(0x36FFFFFF),
    val accentCyan: Color = Color(0xFF38BDF8),
    val accentLime: Color = Color(0xFFD9F26B),
    val accentCoral: Color = Color(0xFFF28AB2),
    val timelineBg: Color = Color(0xFF0E1016),
    val timelineGrid: Color = Color(0x14FFFFFF)
)

val LocalStudioPalette = staticCompositionLocalOf { ZenvuStudioPalette() }

val ZenvuShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val AccentNames = listOf(
    "Violeta Neon",
    "Cobalto Ice",
    "Sunset Coral",
    "Esmeralda Studio",
    "Material You"
)

fun buildStudioColorScheme(accentIdx: Int): ColorScheme {
    val primary: Color
    val onPrimary: Color
    val primaryContainer: Color
    val onPrimaryContainer: Color
    val secondary: Color
    val secondaryContainer: Color
    val tertiary: Color

    when (accentIdx.coerceIn(0, 3)) {
        1 -> {
            primary = Color(0xFF4D8BFF)
            onPrimary = Color(0xFF031538)
            primaryContainer = Color(0xFF172C57)
            onPrimaryContainer = Color(0xFFD6E4FF)
            secondary = Color(0xFF38BDF8)
            secondaryContainer = Color(0xFF122B3B)
            tertiary = Color(0xFFA78BFA)
        }
        2 -> {
            primary = Color(0xFFFF6B9A)
            onPrimary = Color(0xFF3B0619)
            primaryContainer = Color(0xFF4C1429)
            onPrimaryContainer = Color(0xFFFFD8E4)
            secondary = Color(0xFFFFB86B)
            secondaryContainer = Color(0xFF3C2611)
            tertiary = Color(0xFF7DE8E0)
        }
        3 -> {
            primary = Color(0xFF34D399)
            onPrimary = Color(0xFF032A1C)
            primaryContainer = Color(0xFF0F3D2D)
            onPrimaryContainer = Color(0xFFBCF8DF)
            secondary = Color(0xFFD9F26B)
            secondaryContainer = Color(0xFF283412)
            tertiary = Color(0xFF38BDF8)
        }
        else -> {
            primary = Color(0xFFB8A1FF)
            onPrimary = Color(0xFF1B0E47)
            primaryContainer = Color(0xFF2E215E)
            onPrimaryContainer = Color(0xFFE7DEFF)
            secondary = Color(0xFF38BDF8)
            secondaryContainer = Color(0xFF142D3F)
            tertiary = Color(0xFFE6BADA)
        }
    }

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = Color(0xFF071A24),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = Color(0xFFD4F1FF),
        tertiary = tertiary,
        onTertiary = Color(0xFF181020),
        tertiaryContainer = Color(0xFF2D2036),
        onTertiaryContainer = Color(0xFFF6D9EE),
        background = Color(0xFF090A0F),
        onBackground = Color(0xFFF2F4FA),
        surface = Color(0xFF101219),
        onSurface = Color(0xFFF2F4FA),
        surfaceVariant = Color(0xFF1B1E28),
        onSurfaceVariant = Color(0xFFA8B0C2),
        surfaceContainerLowest = Color(0xFF07080C),
        surfaceContainerLow = Color(0xFF11131B),
        surfaceContainer = Color(0xFF161923),
        surfaceContainerHigh = Color(0xFF1E222F),
        surfaceContainerHighest = Color(0xFF262B3A),
        outline = Color(0xFF3A4052),
        outlineVariant = Color(0xFF252936),
        error = Color(0xFFFF6B7A),
        onError = Color(0xFF3C040D),
        errorContainer = Color(0xFF4D121B),
        onErrorContainer = Color(0xFFFFDAD9)
    )
}

@Composable
fun ZenvuTheme(
    accentIndex: Int = 0,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = if (accentIndex == 4 && Build.VERSION.SDK_INT >= 31) {
        val dyn = dynamicDarkColorScheme(context)
        dyn.copy(
            background = Color(0xFF090A0F),
            surface = Color(0xFF101219),
            surfaceContainerLowest = Color(0xFF07080C),
            surfaceContainerLow = Color(0xFF11131B),
            surfaceContainer = Color(0xFF161923),
            surfaceContainerHigh = Color(0xFF1E222F),
            surfaceContainerHighest = Color(0xFF262B3A)
        )
    } else {
        buildStudioColorScheme(accentIndex)
    }

    val studioPalette = ZenvuStudioPalette()
    CompositionLocalProvider(LocalStudioPalette provides studioPalette) {
        MaterialTheme(
            colorScheme = baseScheme,
            typography = ZenvuTypography,
            shapes = ZenvuShapes,
            content = content
        )
    }
}
