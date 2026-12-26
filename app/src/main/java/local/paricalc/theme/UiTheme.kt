package local.paricalc.theme

enum class ThemePolarity {
    LIGHT,
    DARK,
    ;

    val jsonName: String get() = name.lowercase()

    companion object {
        fun fromJson(value: String?): ThemePolarity? = when (value?.trim()?.lowercase()) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> null
        }
    }
}

enum class ThemeFontFamily {
    SANS,
    MONO,
    SERIF,
    ;

    val jsonName: String
        get() = when (this) {
            SANS -> "sans"
            MONO -> "monospace"
            SERIF -> "serif"
        }

    companion object {
        fun fromJson(value: String?): ThemeFontFamily? = when (value?.trim()?.lowercase()) {
            "sans", "system", "system sans", "sans-serif", "sansserif" -> SANS
            "mono", "monospace", "monospaced" -> MONO
            "serif" -> SERIF
            else -> null
        }
    }
}

data class ThemeGlobal(
    val background: String,
    val surface: String,
    val border: String,
    val accent: String,
)

data class ThemeDisplay(
    val inputFont: ThemeFontFamily,
    val inputSizeSp: Float,
    val inputColor: String,
    val resultFont: ThemeFontFamily,
    val resultSizeSp: Float,
    val resultColor: String,
    val errorColor: String,
)

data class ThemeKeyboard(
    val fontFamily: ThemeFontFamily,
    val fontSizeSp: Float,
    val digitBg: String,
    val digitText: String,
    val operatorBg: String,
    val operatorText: String,
    val functionBg: String,
    val functionText: String,
    val actionBg: String,
    val actionText: String,
    val landscapeOpacity: Float,
)

data class ThemeCode(
    val fontFamily: ThemeFontFamily,
    val fontSizeSp: Float,
    val background: String,
    val textColor: String,
)

data class UiTheme(
    val schemaVersion: Int = SCHEMA_VERSION,
    val id: String,
    val name: String,
    val mode: ThemePolarity,
    val builtIn: Boolean = false,
    val global: ThemeGlobal,
    val display: ThemeDisplay,
    val keyboard: ThemeKeyboard,
    val code: ThemeCode,
) {
    fun sanitized(): UiTheme {
        val fallback = ThemePresets.defaultFor(mode)
        return copy(
            schemaVersion = SCHEMA_VERSION,
            id = id.ifBlank { fallback.id },
            name = name.ifBlank { fallback.name },
            global = ThemeGlobal(
                background = ThemeColors.normalize(global.background, fallback.global.background),
                surface = ThemeColors.normalize(global.surface, fallback.global.surface),
                border = ThemeColors.normalize(global.border, fallback.global.border),
                accent = ThemeColors.normalize(global.accent, fallback.global.accent),
            ),
            display = display.copy(
                inputSizeSp = display.inputSizeSp.coerceIn(INPUT_SIZE_MIN, INPUT_SIZE_MAX),
                inputColor = ThemeColors.normalize(display.inputColor, fallback.display.inputColor),
                resultSizeSp = display.resultSizeSp.coerceIn(RESULT_SIZE_MIN, RESULT_SIZE_MAX),
                resultColor = ThemeColors.normalize(display.resultColor, fallback.display.resultColor),
                errorColor = ThemeColors.normalize(display.errorColor, fallback.display.errorColor),
            ),
            keyboard = keyboard.copy(
                fontSizeSp = keyboard.fontSizeSp.coerceIn(KEY_SIZE_MIN, KEY_SIZE_MAX),
                digitBg = ThemeColors.normalize(keyboard.digitBg, fallback.keyboard.digitBg),
                digitText = ThemeColors.normalize(keyboard.digitText, fallback.keyboard.digitText),
                operatorBg = ThemeColors.normalize(keyboard.operatorBg, fallback.keyboard.operatorBg),
                operatorText = ThemeColors.normalize(keyboard.operatorText, fallback.keyboard.operatorText),
                functionBg = ThemeColors.normalize(keyboard.functionBg, fallback.keyboard.functionBg),
                functionText = ThemeColors.normalize(keyboard.functionText, fallback.keyboard.functionText),
                actionBg = ThemeColors.normalize(keyboard.actionBg, fallback.keyboard.actionBg),
                actionText = ThemeColors.normalize(keyboard.actionText, fallback.keyboard.actionText),
                landscapeOpacity = keyboard.landscapeOpacity.coerceIn(OPACITY_MIN, OPACITY_MAX),
            ),
            code = code.copy(
                fontSizeSp = code.fontSizeSp.coerceIn(CODE_SIZE_MIN, CODE_SIZE_MAX),
                background = ThemeColors.normalize(code.background, fallback.code.background),
                textColor = ThemeColors.normalize(code.textColor, fallback.code.textColor),
            ),
        )
    }

    companion object {
        const val SCHEMA_VERSION = 1
        const val INPUT_SIZE_MIN = 12f
        const val INPUT_SIZE_MAX = 24f
        const val RESULT_SIZE_MIN = 11f
        const val RESULT_SIZE_MAX = 28f
        const val KEY_SIZE_MIN = 10f
        const val KEY_SIZE_MAX = 22f
        const val CODE_SIZE_MIN = 10f
        const val CODE_SIZE_MAX = 20f
        const val OPACITY_MIN = 0.70f
        const val OPACITY_MAX = 1.00f
    }
}

object ThemeColors {
    private val HEX = Regex("^#?[0-9A-Fa-f]{6}$")

    fun isValid(value: String?): Boolean = value != null && HEX.matches(value.trim())

    fun normalize(value: String?, fallback: String): String {
        val raw = value?.trim().orEmpty()
        if (!HEX.matches(raw)) return fallback.uppercase().let { if (it.startsWith("#")) it else "#$it" }
        val hex = raw.removePrefix("#").uppercase()
        return "#$hex"
    }

    fun rgb(hex: String): Triple<Int, Int, Int> {
        val normalized = normalize(hex, "#000000").removePrefix("#")
        return Triple(
            normalized.substring(0, 2).toInt(16),
            normalized.substring(2, 4).toInt(16),
            normalized.substring(4, 6).toInt(16),
        )
    }

    fun mix(a: String, b: String, t: Float): String {
        val (ar, ag, ab) = rgb(a)
        val (br, bg, bb) = rgb(b)
        fun ch(x: Int, y: Int) = (x + ((y - x) * t)).toInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(ch(ar, br), ch(ag, bg), ch(ab, bb))
    }

    fun luminance(hex: String): Float {
        val (r, g, b) = rgb(hex)
        return (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
    }

    fun onAccent(accent: String): String = if (luminance(accent) > 0.62f) "#0B1220" else "#FFFFFF"

    val lightSwatches = listOf(
        "#F8FAFC", "#F1F5F9", "#FFFFFF", "#E2E8F0", "#CBD5E1", "#0F172A",
        "#2563EB", "#0F766E", "#B45309", "#BE123C", "#7C3AED", "#F7F1E3",
    )

    val darkSwatches = listOf(
        "#0F131A", "#171D27", "#1F2735", "#000000", "#111827", "#EEF2F7",
        "#60A5FA", "#34D399", "#FBBF24", "#F87171", "#C4B5FD", "#FFE600",
    )
}

object ThemePresets {
    const val CLASSIC_LIGHT_ID = "classic-light"
    const val PAPER_SERIF_LIGHT_ID = "paper-serif-light"
    const val MIDNIGHT_DARK_ID = "midnight-dark"
    const val HIGH_CONTRAST_DARK_ID = "high-contrast-dark"

    val classicLight = UiTheme(
        id = CLASSIC_LIGHT_ID,
        name = "Classic Light",
        mode = ThemePolarity.LIGHT,
        builtIn = true,
        global = ThemeGlobal("#F8FAFC", "#F1F5F9", "#CBD5E1", "#2563EB"),
        display = ThemeDisplay(
            inputFont = ThemeFontFamily.MONO,
            inputSizeSp = 16f,
            inputColor = "#0F172A",
            resultFont = ThemeFontFamily.MONO,
            resultSizeSp = 14f,
            resultColor = "#0F172A",
            errorColor = "#DC2626",
        ),
        keyboard = ThemeKeyboard(
            fontFamily = ThemeFontFamily.SANS,
            fontSizeSp = 16f,
            digitBg = "#FFFFFF",
            digitText = "#0F172A",
            operatorBg = "#DBEAFE",
            operatorText = "#2563EB",
            functionBg = "#F1F5F9",
            functionText = "#475569",
            actionBg = "#2563EB",
            actionText = "#FFFFFF",
            landscapeOpacity = 0.90f,
        ),
        code = ThemeCode(ThemeFontFamily.MONO, 13f, "#F8FAFC", "#0F172A"),
    )

    val paperSerifLight = UiTheme(
        id = PAPER_SERIF_LIGHT_ID,
        name = "Paper Serif Light",
        mode = ThemePolarity.LIGHT,
        builtIn = true,
        global = ThemeGlobal("#F7F1E3", "#EFE6D4", "#D4C4A8", "#8B5E34"),
        display = ThemeDisplay(
            inputFont = ThemeFontFamily.SERIF,
            inputSizeSp = 17f,
            inputColor = "#3F2E1E",
            resultFont = ThemeFontFamily.SERIF,
            resultSizeSp = 15f,
            resultColor = "#3F2E1E",
            errorColor = "#9F1239",
        ),
        keyboard = ThemeKeyboard(
            fontFamily = ThemeFontFamily.SERIF,
            fontSizeSp = 16f,
            digitBg = "#FFF8EC",
            digitText = "#3F2E1E",
            operatorBg = "#E8D3B0",
            operatorText = "#8B5E34",
            functionBg = "#EFE6D4",
            functionText = "#6B5344",
            actionBg = "#8B5E34",
            actionText = "#FFF8EC",
            landscapeOpacity = 0.92f,
        ),
        code = ThemeCode(ThemeFontFamily.SERIF, 14f, "#F7F1E3", "#3F2E1E"),
    )

    val midnightDark = UiTheme(
        id = MIDNIGHT_DARK_ID,
        name = "Midnight Dark",
        mode = ThemePolarity.DARK,
        builtIn = true,
        global = ThemeGlobal("#0F131A", "#171D27", "#313C4E", "#60A5FA"),
        display = ThemeDisplay(
            inputFont = ThemeFontFamily.MONO,
            inputSizeSp = 16f,
            inputColor = "#EEF2F7",
            resultFont = ThemeFontFamily.MONO,
            resultSizeSp = 14f,
            resultColor = "#EEF2F7",
            errorColor = "#F87171",
        ),
        keyboard = ThemeKeyboard(
            fontFamily = ThemeFontFamily.SANS,
            fontSizeSp = 16f,
            digitBg = "#1F2735",
            digitText = "#EEF2F7",
            operatorBg = "#1E3A5F",
            operatorText = "#60A5FA",
            functionBg = "#171D27",
            functionText = "#AAB4C4",
            actionBg = "#60A5FA",
            actionText = "#0B1220",
            landscapeOpacity = 0.90f,
        ),
        code = ThemeCode(ThemeFontFamily.MONO, 13f, "#0F131A", "#EEF2F7"),
    )

    val highContrastDark = UiTheme(
        id = HIGH_CONTRAST_DARK_ID,
        name = "High Contrast Dark",
        mode = ThemePolarity.DARK,
        builtIn = true,
        global = ThemeGlobal("#000000", "#0A0A0A", "#FFFFFF", "#FFE600"),
        display = ThemeDisplay(
            inputFont = ThemeFontFamily.MONO,
            inputSizeSp = 17f,
            inputColor = "#FFFFFF",
            resultFont = ThemeFontFamily.MONO,
            resultSizeSp = 16f,
            resultColor = "#FFFFFF",
            errorColor = "#FF4D4D",
        ),
        keyboard = ThemeKeyboard(
            fontFamily = ThemeFontFamily.SANS,
            fontSizeSp = 16f,
            digitBg = "#111111",
            digitText = "#FFFFFF",
            operatorBg = "#1A1A00",
            operatorText = "#FFE600",
            functionBg = "#0A0A0A",
            functionText = "#FFFFFF",
            actionBg = "#FFE600",
            actionText = "#000000",
            landscapeOpacity = 1.00f,
        ),
        code = ThemeCode(ThemeFontFamily.MONO, 14f, "#000000", "#FFFFFF"),
    )

    val all: List<UiTheme> = listOf(classicLight, paperSerifLight, midnightDark, highContrastDark)

    fun defaultFor(mode: ThemePolarity): UiTheme = when (mode) {
        ThemePolarity.LIGHT -> classicLight
        ThemePolarity.DARK -> midnightDark
    }

    fun defaultId(mode: ThemePolarity): String = defaultFor(mode).id

    fun byId(id: String): UiTheme? = all.firstOrNull { it.id == id }

    fun isBuiltIn(id: String): Boolean = byId(id) != null
}
