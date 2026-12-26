package local.paricalc.pari

/**
 * Parses PARI raw matrix / column-vector text such as `[1,2;3,4]` or `[-2;1]`.
 */
object MatrixFormat {
    fun parse(text: String): List<List<String>>? {
        val trimmed = text.trim().removeSuffix("~").trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            return null
        }
        val inner = trimmed.substring(1, trimmed.length - 1).trim()
        if (inner.isEmpty()) {
            return emptyList()
        }
        if (!inner.contains(';') && !inner.contains(',')) {
            return listOf(listOf(inner))
        }
        val rows = splitTopLevel(inner, ';')
        if (rows.isEmpty()) {
            return null
        }
        val grid = rows.map { row ->
            splitTopLevel(row, ',').map { it.trim() }.filter { it.isNotEmpty() }
        }
        if (grid.any { it.isEmpty() }) {
            return null
        }
        val width = grid.first().size
        if (grid.any { it.size != width }) {
            return null
        }
        // A plain vector `[1, 2, 3]` is not a 2D matrix unless it used `;`.
        if (!inner.contains(';') && grid.size == 1 && width > 1 && !text.trim().endsWith("~")) {
            return null
        }
        if (!inner.contains(';') && text.trim().endsWith("~")) {
            return grid.first().map { listOf(it) }
        }
        return grid
    }

    fun looksLikeMatrix(typeName: String, raw: String): Boolean {
        if (typeName.startsWith("t_MAT") || typeName.startsWith("t_COL")) {
            return true
        }
        return parse(raw) != null
    }

    private fun splitTopLevel(text: String, delimiter: Char): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0
        var inString = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == '"' && (i == 0 || text[i - 1] != '\\') -> {
                    inString = !inString
                    current.append(c)
                }
                inString -> current.append(c)
                c == '[' || c == '(' || c == '{' -> {
                    depth += 1
                    current.append(c)
                }
                c == ']' || c == ')' || c == '}' -> {
                    depth -= 1
                    current.append(c)
                }
                c == delimiter && depth == 0 -> {
                    parts += current.toString()
                    current.clear()
                }
                else -> current.append(c)
            }
            i += 1
        }
        parts += current.toString()
        return parts
    }
}
