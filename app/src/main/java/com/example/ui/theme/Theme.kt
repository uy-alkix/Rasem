package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = AzurePrimary,
    onPrimary = Color.White,
    primaryContainer = AzureContainer,
    onPrimaryContainer = OnAzureContainer,
    secondary = EtlesTeal,
    onSecondary = Color.White,
    secondaryContainer = EtlesTealContainer,
    onSecondaryContainer = OnEtlesTealContainer,
    tertiary = EtlesGold,
    onTertiary = Color.White,
    tertiaryContainer = EtlesGoldContainer,
    onTertiaryContainer = OnEtlesGoldContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.6f),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = NightAzure,
    onPrimary = Color(0xFF00274A),
    primaryContainer = NightAzureContainer,
    onPrimaryContainer = NightOnAzureContainer,
    secondary = NightTeal,
    onSecondary = Color(0xFF002F35),
    secondaryContainer = NightTealContainer,
    onSecondaryContainer = NightOnTealContainer,
    tertiary = NightGold,
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = NightGoldContainer,
    onTertiaryContainer = NightOnGoldContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.6f),
    error = DangerRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFECACA)
)

@Immutable
data class GlassTokens(
    val cardBackground: Color,
    val cardBorder: Color,
    val subtlePatternColor: Color,
    val goldAccent: Color,
    val isDark: Boolean
)

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        cardBackground = Color.White.copy(alpha = 0.84f),
        cardBorder = LightOutline,
        subtlePatternColor = AzurePrimary.copy(alpha = 0.08f),
        goldAccent = EtlesGold,
        isDark = false
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ResimAmbiriTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val glassTokens = if (useDark) {
        GlassTokens(
            cardBackground = DarkSurface.copy(alpha = 0.82f),
            cardBorder = DarkOutline.copy(alpha = 0.85f),
            subtlePatternColor = NightAzure.copy(alpha = 0.09f),
            goldAccent = NightGold,
            isDark = true
        )
    } else {
        GlassTokens(
            cardBackground = Color.White.copy(alpha = 0.82f),
            cardBorder = LightOutline.copy(alpha = 0.9f),
            subtlePatternColor = AzurePrimary.copy(alpha = 0.07f),
            goldAccent = EtlesGold,
            isDark = false
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalGlassTokens provides glassTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
