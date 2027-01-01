package local.paricalc.ui.keyboard

import local.paricalc.i18n.UiStrings
import local.paricalc.settings.KeypadLabelMode

object KeypadLabels {
    fun keyLabel(key: KeyDef, mode: KeypadLabelMode, latestRef: String): String {
        if (key.id == "k03" || key.label == "Ans") return latestRef
        return when (mode) {
            KeypadLabelMode.SYMBOLS -> key.symbolLabel
            KeypadLabelMode.FUNCTIONS -> key.functionLabel
        }
    }

    fun altLabel(alt: AltOption, mode: KeypadLabelMode): String = when (mode) {
        KeypadLabelMode.SYMBOLS -> alt.symbolLabel
        KeypadLabelMode.FUNCTIONS -> alt.functionLabel
    }

    fun cornerHint(key: KeyDef, mode: KeypadLabelMode): String? {
        val hint = when (mode) {
            KeypadLabelMode.SYMBOLS -> key.symbolCornerHint ?: key.cornerHint
            KeypadLabelMode.FUNCTIONS -> key.functionCornerHint ?: key.cornerHint
        }?.trim().orEmpty()
        if (hint.isNotEmpty() && hint != "·") return hint
        val primary = keyLabel(key, mode, latestRef = "")
        val fallback = key.alts.firstOrNull()?.let { altLabel(it, mode) }?.trim().orEmpty()
        return fallback.takeIf { it.isNotEmpty() && it != primary }
    }

    fun contentDescription(
        key: KeyDef,
        strings: UiStrings,
        latestRef: String,
        labelMode: KeypadLabelMode = KeypadLabelMode.SYMBOLS,
    ): String {
        when (key.insert) {
            "sqrt(" -> return strings.keySqrtCd
            "^2" -> return strings.keySquareCd
            "^" -> return strings.keyPowerCd
            "Pi" -> return strings.keyPiCd
            "abs(" -> return strings.keyAbsCd
            "*" -> return strings.keyMultiplyCd
            "/" -> return strings.keyDivideCd
            "+" -> return strings.keyPlusCd
            "-" -> return strings.keyMinusCd
            "__BACK__" -> return strings.keyBackspaceCd
            "__EVAL__" -> return strings.keyEvaluateCd
            "__ABC__" -> return strings.keyAbcCd
            "__ANS__" -> return latestRef.ifBlank { strings.keyAnsCd }
            "__CLEAR__" -> return strings.keyClearCd
            "(" -> return strings.keyParenCd
            KeypadLayouts.catalogToken -> return strings.keyCatalogCd
        }
        val function = key.helpFn?.takeIf { it.isNotBlank() }
            ?: key.functionLabel.takeIf { it.isNotBlank() && it != key.symbolLabel }
        if (!function.isNullOrBlank()) return function
        val label = keyLabel(key, labelMode, latestRef).trim()
        return label.ifBlank { key.functionLabel.ifBlank { key.label } }
    }

    fun alphaContentDescription(label: String, strings: UiStrings): String = when (label) {
        "⌫" -> strings.keyBackspaceCd
        "123" -> strings.numToggle
        else -> label
    }
}
