package local.paricalc.theme

import local.paricalc.json.JsonLite

data class ThemeImportResult(
    val ok: Boolean,
    val theme: UiTheme? = null,
    val usedFallback: Boolean = false,
    val error: String? = null,
)

object ThemeJson {
    fun encode(theme: UiTheme): String {
        val t = theme.sanitized()
        return buildString {
            append("{\n")
            append("  \"schemaVersion\": ${t.schemaVersion},\n")
            append("  \"id\": ${quote(t.id)},\n")
            append("  \"name\": ${quote(t.name)},\n")
            append("  \"mode\": ${quote(t.mode.jsonName)},\n")
            append("  \"global\": {\n")
            append("    \"background\": ${quote(t.global.background)},\n")
            append("    \"surface\": ${quote(t.global.surface)},\n")
            append("    \"border\": ${quote(t.global.border)},\n")
            append("    \"accent\": ${quote(t.global.accent)}\n")
            append("  },\n")
            append("  \"display\": {\n")
            append("    \"inputFont\": ${quote(t.display.inputFont.jsonName)},\n")
            append("    \"inputSizeSp\": ${num(t.display.inputSizeSp)},\n")
            append("    \"inputColor\": ${quote(t.display.inputColor)},\n")
            append("    \"resultFont\": ${quote(t.display.resultFont.jsonName)},\n")
            append("    \"resultSizeSp\": ${num(t.display.resultSizeSp)},\n")
            append("    \"resultColor\": ${quote(t.display.resultColor)},\n")
            append("    \"errorColor\": ${quote(t.display.errorColor)}\n")
            append("  },\n")
            append("  \"keyboard\": {\n")
            append("    \"fontFamily\": ${quote(t.keyboard.fontFamily.jsonName)},\n")
            append("    \"fontSizeSp\": ${num(t.keyboard.fontSizeSp)},\n")
            append("    \"digitBg\": ${quote(t.keyboard.digitBg)},\n")
            append("    \"digitText\": ${quote(t.keyboard.digitText)},\n")
            append("    \"operatorBg\": ${quote(t.keyboard.operatorBg)},\n")
            append("    \"operatorText\": ${quote(t.keyboard.operatorText)},\n")
            append("    \"functionBg\": ${quote(t.keyboard.functionBg)},\n")
            append("    \"functionText\": ${quote(t.keyboard.functionText)},\n")
            append("    \"actionBg\": ${quote(t.keyboard.actionBg)},\n")
            append("    \"actionText\": ${quote(t.keyboard.actionText)},\n")
            append("    \"landscapeOpacity\": ${num(t.keyboard.landscapeOpacity)}\n")
            append("  },\n")
            append("  \"code\": {\n")
            append("    \"fontFamily\": ${quote(t.code.fontFamily.jsonName)},\n")
            append("    \"fontSizeSp\": ${num(t.code.fontSizeSp)},\n")
            append("    \"background\": ${quote(t.code.background)},\n")
            append("    \"textColor\": ${quote(t.code.textColor)}\n")
            append("  }\n")
            append("}\n")
        }
    }

    fun encodeCatalog(themes: List<UiTheme>): String {
        val custom = themes.filter { !it.builtIn }
        return buildString {
            append("[\n")
            custom.forEachIndexed { index, theme ->
                val encoded = encode(theme).trimEnd().prependIndent("  ")
                append(encoded)
                if (index != custom.lastIndex) append(',')
                append('\n')
            }
            append("]\n")
        }
    }

    fun decodeCatalog(text: String): List<UiTheme> {
        if (text.isBlank()) return emptyList()
        val parsed = runCatching { JsonLite.parse(text) }.getOrNull() ?: return emptyList()
        return JsonLite.arr(parsed).mapNotNull { item ->
            decodeObject(JsonLite.obj(item), fallbackMode = ThemePolarity.LIGHT).theme
                ?.copy(builtIn = false)
                ?.takeIf { !ThemePresets.isBuiltIn(it.id) }
        }
    }

    fun decode(text: String, fallbackMode: ThemePolarity = ThemePolarity.LIGHT): ThemeImportResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return ThemeImportResult(ok = false, error = "empty")
        }
        val parsed = runCatching { JsonLite.parse(trimmed) }.getOrElse {
            return ThemeImportResult(ok = false, error = "invalid")
        }
        val obj = parsed as? Map<*, *> ?: return ThemeImportResult(ok = false, error = "invalid")
        @Suppress("UNCHECKED_CAST")
        return decodeObject(obj as Map<String, Any?>, fallbackMode)
    }

    private fun decodeObject(obj: Map<String, Any?>, fallbackMode: ThemePolarity): ThemeImportResult {
        if (obj.isEmpty()) {
            return ThemeImportResult(ok = false, error = "invalid")
        }
        var usedFallback = false
        val mode = ThemePolarity.fromJson(JsonLite.str(obj["mode"], "")).also {
            if (it == null) usedFallback = true
        } ?: fallbackMode
        val base = ThemePresets.defaultFor(mode)
        val globalObj = JsonLite.obj(obj["global"]).also { if (obj["global"] == null) usedFallback = true }
        val displayObj = JsonLite.obj(obj["display"]).also { if (obj["display"] == null) usedFallback = true }
        val keyboardObj = JsonLite.obj(obj["keyboard"]).also { if (obj["keyboard"] == null) usedFallback = true }
        val codeObj = JsonLite.obj(obj["code"]).also { if (obj["code"] == null) usedFallback = true }

        fun color(map: Map<String, Any?>, key: String, fallback: String): String {
            val raw = JsonLite.str(map[key], "")
            val normalized = ThemeColors.normalize(raw, fallback)
            if (raw.isBlank() || !ThemeColors.isValid(raw)) usedFallback = true
            return normalized
        }

        fun font(map: Map<String, Any?>, key: String, fallback: ThemeFontFamily): ThemeFontFamily {
            val parsed = ThemeFontFamily.fromJson(JsonLite.str(map[key], "").ifBlank { null })
            if (parsed == null) usedFallback = true
            return parsed ?: fallback
        }

        fun size(map: Map<String, Any?>, key: String, fallback: Float, min: Float, max: Float): Float {
            val value = JsonLite.num(map[key])?.toFloat()
            if (value == null) {
                usedFallback = true
                return fallback
            }
            val coerced = value.coerceIn(min, max)
            if (coerced != value) usedFallback = true
            return coerced
        }

        val id = JsonLite.str(obj["id"], "").ifBlank {
            usedFallback = true
            "imported-${mode.jsonName}"
        }
        val name = JsonLite.str(obj["name"], "").ifBlank {
            usedFallback = true
            base.name
        }
        val schema = JsonLite.num(obj["schemaVersion"])?.toInt()
        if (schema == null) usedFallback = true

        val theme = UiTheme(
            schemaVersion = UiTheme.SCHEMA_VERSION,
            id = id,
            name = name,
            mode = mode,
            builtIn = false,
            global = ThemeGlobal(
                background = color(globalObj, "background", base.global.background),
                surface = color(globalObj, "surface", base.global.surface),
                border = color(globalObj, "border", base.global.border),
                accent = color(globalObj, "accent", base.global.accent),
            ),
            display = ThemeDisplay(
                inputFont = font(displayObj, "inputFont", base.display.inputFont),
                inputSizeSp = size(displayObj, "inputSizeSp", base.display.inputSizeSp, UiTheme.INPUT_SIZE_MIN, UiTheme.INPUT_SIZE_MAX),
                inputColor = color(displayObj, "inputColor", base.display.inputColor),
                resultFont = font(displayObj, "resultFont", base.display.resultFont),
                resultSizeSp = size(displayObj, "resultSizeSp", base.display.resultSizeSp, UiTheme.RESULT_SIZE_MIN, UiTheme.RESULT_SIZE_MAX),
                resultColor = color(displayObj, "resultColor", base.display.resultColor),
                errorColor = color(displayObj, "errorColor", base.display.errorColor),
            ),
            keyboard = ThemeKeyboard(
                fontFamily = font(keyboardObj, "fontFamily", base.keyboard.fontFamily),
                fontSizeSp = size(keyboardObj, "fontSizeSp", base.keyboard.fontSizeSp, UiTheme.KEY_SIZE_MIN, UiTheme.KEY_SIZE_MAX),
                digitBg = color(keyboardObj, "digitBg", base.keyboard.digitBg),
                digitText = color(keyboardObj, "digitText", base.keyboard.digitText),
                operatorBg = color(keyboardObj, "operatorBg", base.keyboard.operatorBg),
                operatorText = color(keyboardObj, "operatorText", base.keyboard.operatorText),
                functionBg = color(keyboardObj, "functionBg", base.keyboard.functionBg),
                functionText = color(keyboardObj, "functionText", base.keyboard.functionText),
                actionBg = color(keyboardObj, "actionBg", base.keyboard.actionBg),
                actionText = color(keyboardObj, "actionText", base.keyboard.actionText),
                landscapeOpacity = size(keyboardObj, "landscapeOpacity", base.keyboard.landscapeOpacity, UiTheme.OPACITY_MIN, UiTheme.OPACITY_MAX),
            ),
            code = ThemeCode(
                fontFamily = font(codeObj, "fontFamily", base.code.fontFamily),
                fontSizeSp = size(codeObj, "fontSizeSp", base.code.fontSizeSp, UiTheme.CODE_SIZE_MIN, UiTheme.CODE_SIZE_MAX),
                background = color(codeObj, "background", base.code.background),
                textColor = color(codeObj, "textColor", base.code.textColor),
            ),
        ).sanitized()
        return ThemeImportResult(ok = true, theme = theme, usedFallback = usedFallback)
    }

    private fun quote(value: String): String = buildString {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun num(value: Float): String {
        val rounded = (kotlin.math.round(value * 100f) / 100f)
        return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() else rounded.toString()
    }
}
