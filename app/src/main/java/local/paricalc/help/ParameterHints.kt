package local.paricalc.help

data class ParameterHint(
    val functionName: String,
    val params: List<String>,
    val activeIndex: Int,
) {
    val signature: String
        get() = "$functionName(${params.joinToString(", ")})"
}

object ParameterHints {
    val signatures: Map<String, List<String>> = mapOf(
        "ploth" to listOf("X=a", "b", "expr", "{flag=0}", "{n=0}"),
        "plot" to listOf("X=a", "b", "expr", "{Ymin}", "{Ymax}"),
        "plothraw" to listOf("X", "Y", "{flag=0}"),
        "plotrecth" to listOf("w", "X=a", "b", "expr", "{flag=0}", "{n=0}"),
        "plotdraw" to listOf("list", "{flag=0}"),
        "plotinit" to listOf("w", "{x}", "{y}", "{flag=0}"),
        "plotpoints" to listOf("w", "X", "Y"),
        "plotlines" to listOf("w", "X", "Y", "{flag=0}"),
        "plotbox" to listOf("w", "x2", "y2", "{filled=0}"),
        "intnum" to listOf("X=a", "b", "expr", "{tab}"),
        "sum" to listOf("X=a", "b", "expr", "{x=0}"),
        "prod" to listOf("X=a", "b", "expr", "{x=1}"),
        "sumnum" to listOf("n=a", "f", "{tab}"),
        "deriv" to listOf("x", "{v}", "{n=1}"),
        "solve" to listOf("X=a", "b", "expr"),
        "limitnum" to listOf("X=a", "expr"),
        "factor" to listOf("x", "{D}"),
        "isprime" to listOf("x", "{flag=0}"),
        "Mod" to listOf("a", "b"),
        "gcd" to listOf("x", "{y}"),
        "eulerphi" to listOf("n"),
        "matrix" to listOf("m", "n", "{X}", "{Y}", "{expr}"),
        "vector" to listOf("n", "{X}", "{expr}"),
        "matdet" to listOf("x", "{flag=0}"),
        "matsolve" to listOf("M", "B"),
        "matker" to listOf("x", "{flag=0}"),
        "matrank" to listOf("x"),
        "sqrt" to listOf("x"),
        "sin" to listOf("x"),
        "cos" to listOf("x"),
        "tan" to listOf("x"),
        "log" to listOf("x"),
        "exp" to listOf("x"),
        "polroots" to listOf("T"),
        "subst" to listOf("x", "y", "z"),
    )

    fun hintAt(text: String, cursor: Int): ParameterHint? {
        if (text.isEmpty()) return null
        val index = cursor.coerceIn(0, text.length)
        val call = enclosingCall(text, index) ?: return null
        val params = signatures[call.name] ?: return null
        val active = call.commaCount.coerceIn(0, (params.size - 1).coerceAtLeast(0))
        return ParameterHint(call.name, params, active)
    }

    internal data class EnclosingCall(
        val name: String,
        val openIndex: Int,
        val commaCount: Int,
    )

    internal fun enclosingCall(text: String, cursor: Int): EnclosingCall? {
        var searchFrom = cursor
        while (searchFrom > 0) {
            val open = findEnclosingOpen(text, searchFrom) ?: return null
            val name = identifierBefore(text, open)
            if (name != null && signatures.containsKey(name)) {
                val close = matchingClose(text, open)
                if (close != null && cursor >= close) {
                    searchFrom = open
                    continue
                }
                return EnclosingCall(
                    name = name,
                    openIndex = open,
                    commaCount = countTopLevelCommas(text, open + 1, cursor),
                )
            }
            searchFrom = open
        }
        return null
    }

    private fun findEnclosingOpen(text: String, cursor: Int): Int? {
        var depthParen = 0
        var depthBracket = 0
        var depthBrace = 0
        var i = cursor - 1
        var quote: Char? = null
        while (i >= 0) {
            val ch = text[i]
            if (quote != null) {
                if (ch == quote && (i == 0 || text[i - 1] != '\\')) quote = null
                i -= 1
                continue
            }
            when (ch) {
                '"', '\'' -> quote = ch
                ')' -> depthParen += 1
                ']' -> depthBracket += 1
                '}' -> depthBrace += 1
                '(' -> {
                    if (depthParen == 0 && depthBracket == 0 && depthBrace == 0) return i
                    if (depthParen > 0) depthParen -= 1
                }
                '[' -> if (depthBracket > 0) depthBracket -= 1
                '{' -> if (depthBrace > 0) depthBrace -= 1
            }
            i -= 1
        }
        return null
    }

    private fun identifierBefore(text: String, openIndex: Int): String? {
        var end = openIndex
        var start = openIndex
        while (start > 0 && isIdentChar(text[start - 1])) start -= 1
        if (start == end) return null
        return text.substring(start, end)
    }

    private fun matchingClose(text: String, openIndex: Int): Int? {
        var depthParen = 0
        var depthBracket = 0
        var depthBrace = 0
        var quote: Char? = null
        var i = openIndex
        while (i < text.length) {
            val ch = text[i]
            if (quote != null) {
                if (ch == quote && text[i - 1] != '\\') quote = null
                i += 1
                continue
            }
            when (ch) {
                '"', '\'' -> quote = ch
                '(' -> depthParen += 1
                ')' -> {
                    depthParen -= 1
                    if (depthParen == 0 && depthBracket == 0 && depthBrace == 0) return i
                }
                '[' -> depthBracket += 1
                ']' -> if (depthBracket > 0) depthBracket -= 1
                '{' -> depthBrace += 1
                '}' -> if (depthBrace > 0) depthBrace -= 1
            }
            i += 1
        }
        return null
    }

    private fun countTopLevelCommas(text: String, start: Int, cursor: Int): Int {
        var depthParen = 0
        var depthBracket = 0
        var depthBrace = 0
        var quote: Char? = null
        var commas = 0
        var i = start
        val end = cursor.coerceAtMost(text.length)
        while (i < end) {
            val ch = text[i]
            if (quote != null) {
                if (ch == quote && text[i - 1] != '\\') quote = null
                i += 1
                continue
            }
            when (ch) {
                '"', '\'' -> quote = ch
                '(' -> depthParen += 1
                ')' -> if (depthParen > 0) depthParen -= 1
                '[' -> depthBracket += 1
                ']' -> if (depthBracket > 0) depthBracket -= 1
                '{' -> depthBrace += 1
                '}' -> if (depthBrace > 0) depthBrace -= 1
                ',' -> if (depthParen == 0 && depthBracket == 0 && depthBrace == 0) commas += 1
            }
            i += 1
        }
        return commas
    }

    private fun isIdentChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'
}
