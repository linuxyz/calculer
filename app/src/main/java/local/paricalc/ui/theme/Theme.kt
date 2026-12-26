package local.paricalc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import local.paricalc.settings.ThemeMode

data class CalculerPalette(
    val bg: Color,
    val surface: Color,
    val elevated: Color,
    val scrim: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val borderSubtle: Color,
    val borderDefault: Color,
    val borderStrong: Color,
    val accent: Color,
    val accentBg: Color,
    val onAccent: Color,
    val danger: Color,
    val dangerBg: Color,
)

val DarkPalette = CalculerPalette(
    bg = Color(0xFF0F131A),
    surface = Color(0xFF171D27),
    elevated = Color(0xFF1F2735),
    scrim = Color(0x9E05080E),
    textPrimary = Color(0xFFEEF2F7),
    textSecondary = Color(0xFFAAB4C4),
    textTertiary = Color(0xFF768399),
    borderSubtle = Color(0xFF252E3D),
    borderDefault = Color(0xFF313C4E),
    borderStrong = Color(0xFF49576E),
    accent = Color(0xFF60A5FA),
    accentBg = Color(0x2960A5FA),
    onAccent = Color(0xFF0B1220),
    danger = Color(0xFFF87171),
    dangerBg = Color(0x29F87171),
)

val LightPalette = CalculerPalette(
    bg = Color(0xFFF8FAFC),
    surface = Color(0xFFF1F5F9),
    elevated = Color(0xFFFFFFFF),
    scrim = Color(0x6B0F172A),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textTertiary = Color(0xFF64748B),
    borderSubtle = Color(0xFFE2E8F0),
    borderDefault = Color(0xFFCBD5E1),
    borderStrong = Color(0xFF94A3B8),
    accent = Color(0xFF2563EB),
    accentBg = Color(0x1A2563EB),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFFDC2626),
    dangerBg = Color(0x1ADC2626),
)

val LocalCalculerPalette = staticCompositionLocalOf { DarkPalette }

@Composable
fun PariCalcTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bg,
            surface = palette.surface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bg,
            surface = palette.surface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.danger,
        )
    }
    CompositionLocalProvider(LocalCalculerPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
