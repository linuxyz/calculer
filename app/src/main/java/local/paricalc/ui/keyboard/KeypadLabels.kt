package local.paricalc.ui.keyboard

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
        val hint = key.cornerHint ?: return null
        return when (mode) {
            KeypadLabelMode.SYMBOLS -> key.symbolCornerHint ?: hint
            KeypadLabelMode.FUNCTIONS -> key.functionCornerHint ?: hint
        }
    }
}
