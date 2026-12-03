package com.timer.ashora.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.timer.ashora.data.model.ThemeMode

private val White = Color(0xFFFFFFFF)

private val LightColors = lightColorScheme(
    primary = Caramel,
    onPrimary = White,
    primaryContainer = Color(0xFFF3D8BE),
    onPrimaryContainer = Color(0xFF4A2E1B),
    secondary = Sage,
    onSecondary = White,
    secondaryContainer = Color(0xFFDCE7D7),
    onSecondaryContainer = Color(0xFF2C3A29),
    tertiary = Peach,
    onTertiary = Color(0xFF40220F),
    tertiaryContainer = Color(0xFFFADCC7),
    onTertiaryContainer = Color(0xFF4A2A17),
    background = Cream,
    onBackground = InkBrown,
    surface = Parchment,
    onSurface = InkBrown,
    surfaceVariant = Sand,
    onSurfaceVariant = Color(0xFF6B5B4C),
    outline = Color(0xFFD9C8B4),
    outlineVariant = Color(0xFFEADCC9),
    error = Color(0xFFB3564A),
    onError = White,
    errorContainer = Color(0xFFF7DAD5),
    onErrorContainer = Color(0xFF4A1710),
    inverseSurface = Color(0xFF3A322B),
    inverseOnSurface = Cream,
    surfaceTint = Caramel,
    scrim = Color.Black,
)

private val DarkColors = darkColorScheme(
    primary = CaramelLight,
    onPrimary = Color(0xFF3A2210),
    primaryContainer = Color(0xFF4A3325),
    onPrimaryContainer = Color(0xFFF7DBC4),
    secondary = SageLight,
    onSecondary = Color(0xFF22301F),
    secondaryContainer = Color(0xFF33422F),
    onSecondaryContainer = Color(0xFFD8E7D1),
    tertiary = Color(0xFFE5B694),
    onTertiary = Color(0xFF3A2113),
    tertiaryContainer = Color(0xFF4A3225),
    onTertiaryContainer = Color(0xFFF8DCC8),
    background = Charcoal,
    onBackground = WarmHighlight,
    surface = CharcoalSurface,
    onSurface = WarmHighlight,
    surfaceVariant = Taupe,
    onSurfaceVariant = Color(0xFFC5B6A6),
    outline = Color(0xFF5C5048),
    outlineVariant = TowelSand,
    error = Color(0xFFE5A096),
    onError = Color(0xFF3A110C),
    errorContainer = Color(0xFF5B2C25),
    onErrorContainer = Color(0xFFFBDAD3),
    inverseSurface = WarmHighlight,
    inverseOnSurface = Color(0xFF322B24),
    surfaceTint = CaramelLight,
    scrim = Color.Black,
)

/**
 * Re-derives Ashora's primary colours from the shade the user picked, keeping the
 * warm cream / charcoal surfaces and the soft container tones untouched.
 */
private fun ColorScheme.withAccent(accent: Color, dark: Boolean): ColorScheme {
    val primary = when {
        dark && accent.luminance() < 0.3f -> lerp(accent, Color.White, 0.36f)
        !dark && accent.luminance() > 0.7f -> lerp(accent, Color.Black, 0.26f)
        else -> accent
    }
    val onPrimary = if (primary.luminance() > 0.55f) Color(0xFF2A201A) else Color.White
    val container = if (dark) {
        lerp(primary, background, 0.72f)
    } else {
        lerp(primary, Color.White, 0.76f)
    }
    val onContainer = if (container.luminance() > 0.55f) Color(0xFF2A201A) else Color(0xFFFDF6EC)
    return copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        surfaceTint = primary,
    )
}

private val AshoraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun AshoraTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accent: Int = 0,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val base = if (dark) DarkColors else LightColors
    val scheme = if (accent == 0) base else base.withAccent(Color(accent), dark)
    CompositionLocalProvider(LocalAshoraExtras provides ashoraExtras(dark)) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AshoraTypography,
            shapes = AshoraShapes,
            content = content,
        )
    }
}
