package local.paricalc.json

/**
 * Minimal JSON reader for the bundled examples pack. Works on JVM unit tests
 * without Android's org.json stubs.
 */
object JsonLite {
    fun parse(text: String): Any? = Parser(text).parseValue()

    @Suppress("UNCHECKED_CAST")
    fun obj(value: Any?): Map<String, Any?> = value as? Map<String, Any?> ?: emptyMap()

    @Suppress("UNCHECKED_CAST")
    fun arr(value: Any?): List<Any?> = value as? List<Any?> ?: emptyList()

    fun str(value: Any?, fallback: String = ""): String = when (value) {
        null -> fallback
        is String -> value
        else -> value.toString()
    }

    fun bool(value: Any?, fallback: Boolean = false): Boolean = value as? Boolean ?: fallback

    fun num(value: Any?): Double? = when (value) {
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull()
        else -> null
    }

    fun long(value: Any?, fallback: Long = 0L): Long = when (value) {
        is Number -> value.toLong()
        is String -> value.toLongOrNull() ?: fallback
        else -> fallback
    }

    fun stringify(value: Any?): String = buildString { writeJson(value) }

    private fun StringBuilder.writeJson(value: Any?) {
        when (value) {
            null -> append("null")
            is Boolean -> append(value)
            is Number -> append(value.toString())
            is String -> writeString(value)
            is Map<*, *> -> {
                append('{')
                var first = true
                value.forEach { (key, item) ->
                    if (!first) append(',')
                    first = false
                    writeString(key.toString())
                    append(':')
                    writeJson(item)
                }
                append('}')
            }
            is Iterable<*> -> {
                append('[')
                var first = true
                value.forEach { item ->
                    if (!first) append(',')
                    first = false
                    writeJson(item)
                }
                append(']')
            }
            is Array<*> -> writeJson(value.toList())
            else -> writeString(value.toString())
        }
    }

    private fun StringBuilder.writeString(value: String) {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private class Parser(private val text: String) {
        private var i = 0

        fun parseValue(): Any? {
            skipWs()
            if (i >= text.length) return null
            return when (text[i]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> {
                    expect("true"); true
                }
                'f' -> {
                    expect("false"); false
                }
                'n' -> {
                    expect("null"); null
                }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect("{")
            val map = linkedMapOf<String, Any?>()
            skipWs()
            if (peek('}')) {
                i += 1
                return map
            }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(":")
                map[key] = parseValue()
                skipWs()
                when {
                    peek(',') -> i += 1
                    peek('}') -> {
                        i += 1
                        return map
                    }
                    else -> error("Expected ',' or '}' at $i")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect("[")
            val list = mutableListOf<Any?>()
            skipWs()
            if (peek(']')) {
                i += 1
                return list
            }
            while (true) {
                list += parseValue()
                skipWs()
                when {
                    peek(',') -> i += 1
                    peek(']') -> {
                        i += 1
                        return list
                    }
                    else -> error("Expected ',' or ']' at $i")
                }
            }
        }

        private fun parseString(): String {
            expect("\"")
            val out = StringBuilder()
            while (i < text.length) {
                val c = text[i++]
                when (c) {
                    '"' -> return out.toString()
                    '\\' -> {
                        if (i >= text.length) error("Unterminated escape")
                        when (val e = text[i++]) {
                            '"', '\\', '/' -> out.append(e)
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                val hex = text.substring(i, i + 4)
                                out.append(hex.toInt(16).toChar())
                                i += 4
                            }
                            else -> out.append(e)
                        }
                    }
                    else -> out.append(c)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = i
            if (peek('-')) i += 1
            while (i < text.length && (text[i].isDigit() || text[i] == '.' || text[i] == 'e' || text[i] == 'E' || text[i] == '+' || text[i] == '-')) {
                i += 1
            }
            val raw = text.substring(start, i)
            return if (raw.contains('.') || raw.contains('e') || raw.contains('E')) raw.toDouble() else raw.toLong()
        }

        private fun skipWs() {
            while (i < text.length && text[i].isWhitespace()) i += 1
        }

        private fun peek(c: Char): Boolean = i < text.length && text[i] == c

        private fun expect(token: String) {
            skipWs()
            if (!text.startsWith(token, i)) {
                error("Expected '$token' at $i")
            }
            i += token.length
        }
    }
}
