package local.paricalc.help

object FunctionDetector {
    fun functionAt(text: String, cursor: Int, known: Set<String>): String? {
        if (text.isEmpty() || known.isEmpty()) {
            return null
        }
        val index = cursor.coerceIn(0, text.length)
        identifierAt(text, index, known)?.let { return it }
        enclosingCall(text, index, known)?.let { return it }
        return known
            .filter { name -> text.contains(name) }
            .maxByOrNull { it.length }
            ?.takeIf { text.contains(it) && isKnownCall(text, it) }
    }

    private fun identifierAt(text: String, cursor: Int, known: Set<String>): String? {
        var start = cursor
        var end = cursor
        while (start > 0 && isIdentChar(text[start - 1])) start -= 1
        while (end < text.length && isIdentChar(text[end])) end += 1
        if (start == end) return null
        val ident = text.substring(start, end)
        return ident.takeIf { known.contains(it) }
    }

    private fun enclosingCall(text: String, cursor: Int, known: Set<String>): String? {
        var depth = 0
        var i = cursor - 1
        while (i >= 0) {
            when (text[i]) {
                ')' -> depth += 1
                '(' -> {
                    if (depth == 0) {
                        var end = i
                        var start = i
                        while (start > 0 && isIdentChar(text[start - 1])) start -= 1
                        if (start < end) {
                            val ident = text.substring(start, end)
                            if (known.contains(ident)) return ident
                        }
                    } else {
                        depth -= 1
                    }
                }
            }
            i -= 1
        }
        return null
    }

    private fun isKnownCall(text: String, name: String): Boolean {
        val idx = text.indexOf(name)
        if (idx < 0) return false
        val after = idx + name.length
        return after < text.length && text[after] == '('
    }

    private fun isIdentChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'
}
