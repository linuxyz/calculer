package local.paricalc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import local.paricalc.settings.ThemeMode
import local.paricalc.theme.ThemeColors
import local.paricalc.theme.ThemeFontFamily
import local.paricalc.theme.ThemePolarity
import local.paricalc.theme.ThemePresets
import local.paricalc.theme.UiTheme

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

data class CalculerThemeTokens(
    val ui: UiTheme,
    val palette: CalculerPalette,
    val inputFont: FontFamily,
    val resultFont: FontFamily,
    val keyboardFont: FontFamily,
    val codeFont: FontFamily,
    val inputSize: TextUnit,
    val resultSize: TextUnit,
    val keyboardSize: TextUnit,
    val functionKeySize: TextUnit,
    val codeSize: TextUnit,
    val inputColor: Color,
    val resultColor: Color,
    val errorColor: Color,
    val codeBg: Color,
    val codeText: Color,
    val digitBg: Color,
    val digitText: Color,
    val operatorBg: Color,
    val operatorText: Color,
    val functionBg: Color,
    val functionText: Color,
    val actionBg: Color,
    val actionText: Color,
    val landscapeOpacity: Float,
    val cornerHint: Color,
)

fun contrastRatio(foreground: Color, background: Color): Float {
    val lighter = maxOf(foreground.luminance(), background.luminance())
    val darker = minOf(foreground.luminance(), background.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

fun Color.withMinimumContrast(background: Color, minimum: Float = 4.5f): Color {
    if (contrastRatio(this, background) >= minimum) return this
    val target = if (background.luminance() > 0.5f) Color.Black else Color.White
    var amount = 0.08f
    var candidate = this
    while (amount <= 1f) {
        candidate = lerp(this, target, amount)
        if (contrastRatio(candidate, background) >= minimum) return candidate
        amount += 0.08f
    }
    return target
}

fun themeColor(hex: String): Color {
    val (r, g, b) = ThemeColors.rgb(hex)
    return Color(r, g, b)
}

fun ThemeFontFamily.toCompose(): FontFamily = when (this) {
    ThemeFontFamily.SANS -> FontFamily.SansSerif
    ThemeFontFamily.MONO -> FontFamily.Monospace
    ThemeFontFamily.SERIF -> FontFamily.Serif
    ThemeFontFamily.MATH -> CalculerMathFontFamily
}

fun UiTheme.toPalette(): CalculerPalette {
    val dark = mode == ThemePolarity.DARK
    val bgHex = global.background
    val surfaceHex = global.surface
    val textHex = display.resultColor
    val accentHex = global.accent
    val elevatedHex = if (dark) {
        ThemeColors.mix(surfaceHex, "#FFFFFF", 0.08f)
    } else {
        ThemeColors.mix(surfaceHex, "#FFFFFF", 0.72f)
    }
    val secondaryHex = ThemeColors.mix(textHex, bgHex, 0.38f)
    val tertiaryHex = ThemeColors.mix(textHex, bgHex, 0.55f)
    val borderStrongHex = ThemeColors.mix(global.border, textHex, 0.28f)
    val accent = themeColor(accentHex)
    val danger = themeColor(display.errorColor)
    return CalculerPalette(
        bg = themeColor(bgHex),
        surface = themeColor(surfaceHex),
        elevated = themeColor(elevatedHex),
        scrim = if (dark) Color(0x9E05080E) else Color(0x6B0F172A),
        textPrimary = themeColor(textHex),
        textSecondary = themeColor(secondaryHex),
        textTertiary = themeColor(tertiaryHex),
        borderSubtle = themeColor(ThemeColors.mix(global.border, bgHex, 0.35f)),
        borderDefault = themeColor(global.border),
        borderStrong = themeColor(borderStrongHex),
        accent = accent,
        accentBg = accent.copy(alpha = if (dark) 0.16f else 0.10f),
        onAccent = themeColor(ThemeColors.onAccent(accentHex)),
        danger = danger,
        dangerBg = danger.copy(alpha = 0.16f),
    )
}

fun UiTheme.toTokens(): CalculerThemeTokens {
    val theme = sanitized()
    val functionBg = themeColor(theme.keyboard.functionBg)
    val hintBase = themeColor(ThemeColors.mix(theme.display.resultColor, theme.global.background, 0.28f))
    return CalculerThemeTokens(
        ui = theme,
        palette = theme.toPalette(),
        inputFont = theme.display.inputFont.toCompose(),
        resultFont = theme.display.resultFont.toCompose(),
        keyboardFont = theme.keyboard.fontFamily.toCompose(),
        codeFont = theme.code.fontFamily.toCompose(),
        inputSize = theme.display.inputSizeSp.sp,
        resultSize = theme.display.resultSizeSp.sp,
        keyboardSize = theme.keyboard.fontSizeSp.sp,
        functionKeySize = (theme.keyboard.fontSizeSp - 1f).coerceAtLeast(15f).sp,
        codeSize = theme.code.fontSizeSp.sp,
        inputColor = themeColor(theme.display.inputColor),
        resultColor = themeColor(theme.display.resultColor),
        errorColor = themeColor(theme.display.errorColor),
        codeBg = themeColor(theme.code.background),
        codeText = themeColor(theme.code.textColor),
        digitBg = themeColor(theme.keyboard.digitBg),
        digitText = themeColor(theme.keyboard.digitText),
        operatorBg = themeColor(theme.keyboard.operatorBg),
        operatorText = themeColor(theme.keyboard.operatorText),
        functionBg = themeColor(theme.keyboard.functionBg),
        functionText = themeColor(theme.keyboard.functionText),
        actionBg = themeColor(theme.keyboard.actionBg),
        actionText = themeColor(theme.keyboard.actionText),
        landscapeOpacity = theme.keyboard.landscapeOpacity,
        cornerHint = hintBase.withMinimumContrast(functionBg, 4.5f),
    )
}

val DarkPalette = ThemePresets.midnightDark.toPalette()
val LightPalette = ThemePresets.classicLight.toPalette()

val LocalCalculerPalette = staticCompositionLocalOf { DarkPalette }
val LocalCalculerTheme = staticCompositionLocalOf { ThemePresets.midnightDark.toTokens() }

@Composable
fun PariCalcTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    uiTheme: UiTheme? = null,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val resolved = uiTheme ?: if (dark) ThemePresets.midnightDark else ThemePresets.classicLight
    val tokens = resolved.toTokens()
    val palette = tokens.palette
    val scheme = calculerColorScheme(resolved.mode == ThemePolarity.DARK, palette)
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
    val typography = Typography(
        titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = palette.textPrimary),
        titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = palette.textPrimary),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    )
    CompositionLocalProvider(
        LocalCalculerPalette provides palette,
        LocalCalculerTheme provides tokens,
    ) {
        MaterialTheme(colorScheme = scheme, shapes = shapes, typography = typography, content = content)
    }
}

private fun calculerColorScheme(dark: Boolean, palette: CalculerPalette) = if (dark) {
    darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentBg,
        onPrimaryContainer = palette.accent,
        secondary = palette.accent,
        onSecondary = palette.onAccent,
        secondaryContainer = palette.elevated,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.accent,
        onTertiary = palette.onAccent,
        background = palette.bg,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.elevated,
        onSurfaceVariant = palette.textSecondary,
        surfaceContainerLowest = palette.bg,
        surfaceContainerLow = palette.surface,
        surfaceContainer = palette.surface,
        surfaceContainerHigh = palette.elevated,
        surfaceContainerHighest = palette.elevated,
        outline = palette.borderDefault,
        outlineVariant = palette.borderSubtle,
        error = palette.danger,
        onError = palette.onAccent,
        scrim = palette.scrim,
    )
} else {
    lightColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentBg,
        onPrimaryContainer = palette.accent,
        secondary = palette.accent,
        onSecondary = palette.onAccent,
        secondaryContainer = palette.elevated,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.accent,
        onTertiary = palette.onAccent,
        background = palette.bg,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.elevated,
        onSurfaceVariant = palette.textSecondary,
        surfaceContainerLowest = palette.bg,
        surfaceContainerLow = palette.surface,
        surfaceContainer = palette.surface,
        surfaceContainerHigh = palette.elevated,
        surfaceContainerHighest = palette.elevated,
        outline = palette.borderDefault,
        outlineVariant = palette.borderSubtle,
        error = palette.danger,
        onError = palette.onAccent,
        scrim = palette.scrim,
    )
}

@Composable
fun CalculerTheme(
    uiTheme: UiTheme,
    content: @Composable () -> Unit,
) {
    PariCalcTheme(
        themeMode = if (uiTheme.mode == ThemePolarity.DARK) ThemeMode.DARK else ThemeMode.LIGHT,
        uiTheme = uiTheme,
        content = content,
    )
}
