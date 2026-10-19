package com.launcher.antiadiccion.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.launcher.antiadiccion.R

/** Colores propios del diseño que no existen en Material 3. */
data class LauncherColors(
    val mint: Color,
    val onMint: Color,
    val blue: Color,
    val softBlue: Color,
    val panelAlt: Color,
    val line: Color,
    val navigation: Color,
    val heroGradient: Brush,
    val challengeGradient: Brush,
    val progressGradient: Brush,
    val todayBarGradient: Brush,
    val barTrack: Color,
    val barFill: Color,
)

private val HeroGradient = Brush.linearGradient(
    listOf(Color(0xFF325BCD), Color(0xFF537CE2), Color(0xFF6AA5C9)),
)
private val ChallengeGradient = Brush.linearGradient(
    listOf(Color(0xFF3658AA), Color(0xFF7558AD)),
)

private val LightColors = LauncherColors(
    mint = Color(0xFF0F956D),
    onMint = Color(0xFFFFFFFF),
    blue = Color(0xFF4169D9),
    softBlue = Color(0xFFE2E9FF),
    panelAlt = Color(0xFFE9F0FB),
    line = Color(0xFFE2E9F5),
    navigation = Color(0xFFFFFFFF),
    heroGradient = HeroGradient,
    challengeGradient = ChallengeGradient,
    progressGradient = Brush.horizontalGradient(listOf(Color(0xFF70BDF0), Color(0xFF83EDC3))),
    todayBarGradient = Brush.verticalGradient(listOf(Color(0xFF8BF0C4), Color(0xFF62A5E5))),
    barTrack = Color(0xFFE9F0FB),
    barFill = Color(0xFF5D76B8),
)

private val DarkColors = LauncherColors(
    mint = Color(0xFF8AF0C3),
    onMint = Color(0xFF0D2830),
    blue = Color(0xFF759EFF),
    softBlue = Color(0xFF253956),
    panelAlt = Color(0xFF1B2738),
    line = Color(0xFF27364A),
    navigation = Color(0xFF161F2E),
    heroGradient = HeroGradient,
    challengeGradient = ChallengeGradient,
    progressGradient = Brush.horizontalGradient(listOf(Color(0xFF70BDF0), Color(0xFF83EDC3))),
    todayBarGradient = Brush.verticalGradient(listOf(Color(0xFF8BF0C4), Color(0xFF62A5E5))),
    barTrack = Color(0xFF1B2738),
    barFill = Color(0xFF5D76B8),
)

internal val LocalLauncherColors = staticCompositionLocalOf { LightColors }

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun variableFont(resId: Int, weight: Int) = Font(
    resId = resId,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val OutfitFamily = FontFamily(
    variableFont(R.font.outfit, 400),
    variableFont(R.font.outfit, 500),
    variableFont(R.font.outfit, 600),
    variableFont(R.font.outfit, 700),
    variableFont(R.font.outfit, 800),
)

private val DmSansFamily = FontFamily(
    variableFont(R.font.dm_sans, 400),
    variableFont(R.font.dm_sans, 500),
    variableFont(R.font.dm_sans, 600),
    variableFont(R.font.dm_sans, 700),
    variableFont(R.font.dm_sans, 800),
)

object LauncherTokens {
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
        val small: Dp = 12.dp
        val medium: Dp = 20.dp
        val large: Dp = 26.dp
    }

    object Elevation {
        val card: Dp = 0.dp
        val groupedCard: Dp = 0.dp
        val dialog: Dp = 8.dp
    }

    object Visualization {
        val usageChartHeight: Dp = 160.dp
    }

    object Opacity {
        const val inactiveNavigation = 0.9f
    }

    val colors: LauncherColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLauncherColors.current

    private val lightScheme = lightColorScheme(
        primary = LightColors.mint,
        onPrimary = LightColors.onMint,
        primaryContainer = LightColors.softBlue,
        onPrimaryContainer = LightColors.blue,
        secondary = LightColors.blue,
        onSecondary = Color.White,
        secondaryContainer = LightColors.softBlue,
        onSecondaryContainer = LightColors.blue,
        background = Color(0xFFF4F7FD),
        onBackground = Color(0xFF172238),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF172238),
        surfaceVariant = LightColors.panelAlt,
        onSurfaceVariant = Color(0xFF6F7B90),
        outline = Color(0xFF6F7B90),
        outlineVariant = LightColors.line,
    )

    private val darkScheme = darkColorScheme(
        primary = DarkColors.mint,
        onPrimary = DarkColors.onMint,
        primaryContainer = DarkColors.softBlue,
        onPrimaryContainer = DarkColors.blue,
        secondary = DarkColors.blue,
        onSecondary = Color(0xFF0B111C),
        secondaryContainer = DarkColors.softBlue,
        onSecondaryContainer = DarkColors.blue,
        background = Color(0xFF0B111C),
        onBackground = Color(0xFFF2F6FF),
        surface = Color(0xFF161F2E),
        onSurface = Color(0xFFF2F6FF),
        surfaceVariant = DarkColors.panelAlt,
        onSurfaceVariant = Color(0xFF8593AA),
        outline = Color(0xFF8593AA),
        outlineVariant = DarkColors.line,
    )

    val colorScheme: ColorScheme get() = lightScheme
    val darkColorScheme: ColorScheme get() = darkScheme

    val typography: Typography = Typography().let { base ->
        fun TextStyle.outfit() = copy(fontFamily = OutfitFamily)
        fun TextStyle.dmSans() = copy(fontFamily = DmSansFamily)
        base.copy(
            displayLarge = base.displayLarge.outfit(),
            displayMedium = base.displayMedium.outfit(),
            displaySmall = base.displaySmall.outfit(),
            headlineLarge = base.headlineLarge.outfit().copy(fontWeight = FontWeight.Bold),
            headlineMedium = base.headlineMedium.outfit().copy(fontWeight = FontWeight.Bold),
            headlineSmall = base.headlineSmall.outfit().copy(fontWeight = FontWeight.Bold),
            titleLarge = base.titleLarge.outfit().copy(fontWeight = FontWeight.Bold),
            titleMedium = base.titleMedium.outfit().copy(fontWeight = FontWeight.Bold),
            titleSmall = base.titleSmall.dmSans().copy(fontWeight = FontWeight.Bold),
            bodyLarge = base.bodyLarge.dmSans(),
            bodyMedium = base.bodyMedium.dmSans(),
            bodySmall = base.bodySmall.dmSans(),
            labelLarge = base.labelLarge.dmSans().copy(fontWeight = FontWeight.Bold),
            labelMedium = base.labelMedium.dmSans().copy(fontWeight = FontWeight.Bold),
            labelSmall = base.labelSmall.dmSans().copy(fontWeight = FontWeight.Bold),
        )
    }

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
    androidx.compose.runtime.CompositionLocalProvider(
        LocalLauncherColors provides if (darkTheme) DarkColors else LightColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) LauncherTokens.darkColorScheme else LauncherTokens.colorScheme,
            typography = LauncherTokens.typography,
            shapes = LauncherTokens.shapes,
            content = content,
        )
    }
}
