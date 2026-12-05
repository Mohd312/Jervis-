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
import androidx.compose.ui.unit.dp

@Immutable
data class JarvisExtendedColors(
    val glassBorder: Color,
    val orbCore: Color,
    val orbHalo: Color,
    val goldAccent: Color,
    val success: Color,
    val panelGradientTop: Color,
    val panelGradientBottom: Color
)

val LocalJarvisColors = staticCompositionLocalOf {
    JarvisExtendedColors(
        glassBorder = GlassStrokeDark,
        orbCore = ArcCyan,
        orbHalo = SapphirePulse,
        goldAccent = StarkGold,
        success = EmeraldStatus,
        panelGradientTop = DeepTelemetry,
        panelGradientBottom = ObsidianVoid
    )
}

private val JarvisDarkColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ElevatedConsole,
    onPrimaryContainer = ArcCyan,
    secondary = SapphirePulse,
    onSecondary = IceWhite,
    secondaryContainer = Color(0xFF172847),
    onSecondaryContainer = IceWhite,
    tertiary = StarkGold,
    onTertiary = ObsidianVoid,
    tertiaryContainer = Color(0xFF2B220B),
    onTertiaryContainer = StarkGold,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = DeepTelemetry,
    onSurface = IceWhite,
    surfaceVariant = ElevatedConsole,
    onSurfaceVariant = MistSlate,
    outline = GlassStrokeDark,
    error = CoralAlert,
    onError = ObsidianVoid
)

private val JarvisLightColorScheme = lightColorScheme(
    primary = DeepArcCyan,
    onPrimary = PurePanel,
    primaryContainer = Color(0xFFD6F5FF),
    onPrimaryContainer = Color(0xFF003647),
    secondary = DeepSapphire,
    onSecondary = PurePanel,
    secondaryContainer = SoftConsole,
    onSecondaryContainer = DeepSlate,
    tertiary = WarmAmber,
    onTertiary = PurePanel,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = TitaniumFrost,
    onBackground = DeepSlate,
    surface = PurePanel,
    onSurface = DeepSlate,
    surfaceVariant = SoftConsole,
    onSurfaceVariant = MutedSlate,
    outline = GlassStrokeLight,
    error = Color(0xFFDC2626),
    onError = PurePanel
)

val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) JarvisDarkColorScheme else JarvisLightColorScheme
    val extendedColors = if (darkTheme) {
        JarvisExtendedColors(
            glassBorder = GlassStrokeDark,
            orbCore = ArcCyan,
            orbHalo = SapphirePulse,
            goldAccent = StarkGold,
            success = EmeraldStatus,
            panelGradientTop = DeepTelemetry,
            panelGradientBottom = ObsidianVoid
        )
    } else {
        JarvisExtendedColors(
            glassBorder = GlassStrokeLight,
            orbCore = DeepArcCyan,
            orbHalo = DeepSapphire,
            goldAccent = WarmAmber,
            success = Color(0xFF059669),
            panelGradientTop = PurePanel,
            panelGradientBottom = TitaniumFrost
        )
    }

    CompositionLocalProvider(LocalJarvisColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JarvisTypography,
            shapes = JarvisShapes,
            content = content
        )
    }
}
