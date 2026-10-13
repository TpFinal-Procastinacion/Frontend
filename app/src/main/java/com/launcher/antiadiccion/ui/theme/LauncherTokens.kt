package com.launcher.antiadiccion.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object LauncherTokens {
    object Colors {
        val canvas = Color(0xFFF8F5EE)
        val surface = Color(0xFFF1EEE8)
        val surfaceMuted = Color(0xFFD9D9D9)
        val surfaceRaised = Color(0xFFC4C4C4)
        val navigation = Color(0xFF6A6A6A)
        val text = Color(0xFF2E2E2C)
        val textMuted = Color(0xFF6A6A6A)
        val accent = Color(0xFF5D768C)
        val accentStrong = Color(0xFF405F7A)
        val accentSurface = Color(0xFFE8F8FD)
        val onDarkSurface = Color(0xFFF8F5EE)
        val outline = Color(0xFFC4C4C4)
        val darkCanvas = Color(0xFF20201E)
        val darkSurface = Color(0xFF2B2B29)
        val darkSurfaceMuted = Color(0xFF41413E)
        val darkText = Color(0xFFF8F5EE)
        val darkTextMuted = Color(0xFFD9D9D9)
    }

    object Spacing {
        val xSmall: Dp = 4.dp
        val small: Dp = 8.dp
        val medium: Dp = 12.dp
        val standard: Dp = 16.dp
        val large: Dp = 24.dp
        val xLarge: Dp = 32.dp
        val touchTarget: Dp = 48.dp
    }

    object Corners {
        val small: Dp = 8.dp
        val medium: Dp = 16.dp
        val large: Dp = 24.dp
    }

    object Elevation {
        val card: Dp = 2.dp
        val groupedCard: Dp = 4.dp
        val dialog: Dp = 8.dp
    }

    object Visualization {
        val usageChartHeight: Dp = 128.dp
    }

    object Opacity {
        const val inactiveNavigation = 0.72f
    }

    val colorScheme = lightColorScheme(
        primary = Colors.navigation,
        onPrimary = Colors.onDarkSurface,
        primaryContainer = Colors.surfaceMuted,
        onPrimaryContainer = Colors.text,
        secondary = Colors.accent,
        onSecondary = Colors.onDarkSurface,
        secondaryContainer = Colors.accentSurface,
        onSecondaryContainer = Colors.accentStrong,
        background = Colors.canvas,
        onBackground = Colors.text,
        surface = Colors.surface,
        onSurface = Colors.text,
        surfaceVariant = Colors.surfaceMuted,
        onSurfaceVariant = Colors.textMuted,
        outline = Colors.outline,
    )

    val darkColorScheme = darkColorScheme(
        primary = Colors.accent,
        onPrimary = Colors.onDarkSurface,
        primaryContainer = Colors.darkSurfaceMuted,
        onPrimaryContainer = Colors.darkText,
        secondary = Colors.accent,
        onSecondary = Colors.onDarkSurface,
        secondaryContainer = Colors.accentStrong,
        onSecondaryContainer = Colors.darkText,
        background = Colors.darkCanvas,
        onBackground = Colors.darkText,
        surface = Colors.darkSurface,
        onSurface = Colors.darkText,
        surfaceVariant = Colors.darkSurfaceMuted,
        onSurfaceVariant = Colors.darkTextMuted,
        outline = Colors.darkTextMuted,
    )

    val typography = Typography()

    val shapes = Shapes(
        small = RoundedCornerShape(Corners.small),
        medium = RoundedCornerShape(Corners.medium),
        large = RoundedCornerShape(Corners.large),
    )
}

@Composable
fun LauncherTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) LauncherTokens.darkColorScheme else LauncherTokens.colorScheme,
        typography = LauncherTokens.typography,
        shapes = LauncherTokens.shapes,
        content = content,
    )
}
