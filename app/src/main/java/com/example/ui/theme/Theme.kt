package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GoldMateDarkColorScheme = darkColorScheme(
    primary = MetallicGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = ChampagneGold,
    secondary = SilverMetallic,
    onSecondary = ObsidianBlack,
    secondaryContainer = SoftGraphite,
    onSecondaryContainer = Color(0xFFE7E8EC),
    tertiary = ChampagneGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = Color(0xFFF6F4EE),
    surface = MatteCharcoal,
    onSurface = Color(0xFFF6F4EE),
    surfaceVariant = ElevatedCarbon,
    onSurfaceVariant = WarmSilverGray,
    outline = HairlineGoldBorder,
    outlineVariant = Color(0xFF2B2A26),
    error = CrimsonAlert,
    onError = Color.White
)

private val GoldMateLightColorScheme = lightColorScheme(
    primary = AntiqueGoldDark,
    onPrimary = PearlWhite,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = InkBlack,
    secondary = Color(0xFF545A63),
    onSecondary = PearlWhite,
    secondaryContainer = WarmSand,
    onSecondaryContainer = InkBlack,
    tertiary = DeepBullionGold,
    onTertiary = PearlWhite,
    background = IvoryCanvas,
    onBackground = InkBlack,
    surface = PearlWhite,
    onSurface = InkBlack,
    surfaceVariant = WarmSand,
    onSurfaceVariant = MutedBronzeGray,
    outline = StoneDivider,
    outlineVariant = Color(0xFFEAE3D5),
    error = CrimsonAlert,
    onError = PearlWhite
)

val GoldMateShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class GoldMateExtraColors(
    val goldGradient: Brush,
    val cardAccentGradient: Brush,
    val silverAccent: Color,
    val success: Color,
    val warning: Color,
    val isDark: Boolean
)

val LocalGoldMateExtraColors = staticCompositionLocalOf {
    GoldMateExtraColors(
        goldGradient = Brush.linearGradient(listOf(ChampagneGold, MetallicGold, DeepBullionGold)),
        cardAccentGradient = Brush.linearGradient(listOf(Color(0xFF262013), Color(0xFF151519))),
        silverAccent = SilverMetallic,
        success = EmeraldSuccess,
        warning = AmberWarning,
        isDark = true
    )
}

@Composable
fun GoldMateTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GoldMateDarkColorScheme else GoldMateLightColorScheme
    val extras = if (darkTheme) {
        GoldMateExtraColors(
            goldGradient = Brush.linearGradient(listOf(ChampagneGold, MetallicGold, DeepBullionGold)),
            cardAccentGradient = Brush.linearGradient(listOf(Color(0xFF272115), Color(0xFF141418))),
            silverAccent = SilverMetallic,
            success = EmeraldSuccess,
            warning = AmberWarning,
            isDark = true
        )
    } else {
        GoldMateExtraColors(
            goldGradient = Brush.linearGradient(listOf(MetallicGold, DeepBullionGold, AntiqueGoldDark)),
            cardAccentGradient = Brush.linearGradient(listOf(Color(0xFFFDF7E7), Color(0xFFF4EBD1))),
            silverAccent = Color(0xFF67707D),
            success = EmeraldSuccess,
            warning = AmberWarning,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalGoldMateExtraColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GoldMateTypography,
            shapes = GoldMateShapes,
            content = content
        )
    }
}
