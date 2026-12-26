package local.paricalc.pari

object MathOutput {
    private val replacements = listOf(
        Regex("""(?<![A-Za-z0-9_])Pi(?![A-Za-z0-9_])""") to "π",
        Regex("""(?<![A-Za-z0-9_])oo(?![A-Za-z0-9_])""") to "∞",
        Regex("""\+/-""") to "±",
        Regex("""\+-""") to "±",
        Regex("""<=""") to "≤",
        Regex(""">=""") to "≥",
        Regex("""!=""") to "≠",
    )

    fun forDisplay(text: String): String {
        if (text.isEmpty()) return text
        var out = text
        replacements.forEach { (pattern, replacement) ->
            out = pattern.replace(out, replacement)
        }
        return out
            .replace('*', '×')
            .replace('-', '−')
    }
}
