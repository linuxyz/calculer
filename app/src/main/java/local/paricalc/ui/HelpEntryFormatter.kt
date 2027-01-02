package local.paricalc.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

internal data class ParsedHelpEntry(
    val prototype: String,
    val summary: String,
    val flagHeading: String?,
    val flags: List<Pair<String, String>>,
    val trailingNotes: List<String>,
)

internal data class HelpSplit(val prototype: String, val body: String)

internal fun splitHelpEntry(raw: String): HelpSplit {
    var depth = 0
    for (i in raw.indices) {
        when (val c = raw[i]) {
            '(', '[', '{' -> depth++
            ')', ']', '}' -> if (depth > 0) depth--
            else -> if (c == ':' && depth == 0) {
                return HelpSplit(raw.substring(0, i).trim(), raw.substring(i + 1).trim())
            }
        }
    }
    return HelpSplit("", raw.trim())
}

private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'

private fun nextDepth(depth: Int, c: Char): Int = when (c) {
    '(', '[', '{' -> depth + 1
    ')', ']', '}' -> if (depth > 0) depth - 1 else 0
    else -> depth
}

private fun isSentenceEnd(s: String, i: Int): Boolean {
    val c = s[i]
    if (c == '\n') return true
    return (c == '.' || c == '!' || c == '?') &&
        (i + 1 == s.length || s[i + 1].isWhitespace())
}

/** Index immediately after a numeric flag key and its separator, or -1. */
private fun flagMarkerEnd(s: String, start: Int, allowColon: Boolean): Int {
    if (start > 0) {
        val p = s[start - 1]
        if (isWordChar(p) || p == '.' || p == '-' || p == '=' || p == '<' || p == '>') return -1
    }
    var i = start
    if (i < s.length && s[i] == '-') i++
    val digits = i
    while (i < s.length && s[i].isDigit()) i++
    if (i == digits) return -1
    while (i < s.length && s[i] == ' ') i++
    if (i >= s.length) return -1
    if (s[i] == '=') {
        if (i + 1 < s.length && s[i + 1] == '=') return -1
        return i + 1
    }
    if (allowColon && s[i] == ':' && i + 1 < s.length && s[i + 1].isWhitespace()) return i + 1
    return -1
}

private fun previousNonSpace(s: String, i: Int): Char {
    var j = i - 1
    while (j >= 0 && s[j] == ' ') j--
    return if (j >= 0) s[j] else '\n'
}

private fun helpParagraphs(text: String): List<String> {
    val s = text.trim()
    if (s.isEmpty()) return emptyList()
    var result: MutableList<String>? = null
    var start = 0
    var depth = 0
    var i = 0
    while (i < s.length) {
        depth = nextDepth(depth, s[i])
        if (depth == 0 && s[i] != '\n' && isSentenceEnd(s, i)) {
            var j = i + 1
            while (j < s.length && s[j].isWhitespace()) j++
            val returns = s.startsWith("Returns ", j) || s.startsWith("Return ", j)
            if (j > i + 1 && returns && j < s.length) {
                if (result == null) result = ArrayList()
                val part = s.substring(start, i + 1).trim()
                if (part.isNotEmpty()) result.add(part)
                start = j
                i = j
                continue
            }
        }
        i++
    }
    if (result == null) return listOf(s)
    val last = s.substring(start).trim()
    if (last.isNotEmpty()) result.add(last)
    return result
}

private data class FlagMark(val start: Int, val value: Int)

internal fun parseHelpEntry(raw: String): ParsedHelpEntry {
    val split = splitHelpEntry(raw)
    val body = split.body
    val allowColon = body.contains("flag", ignoreCase = true)

    var i = 0
    var depth = 0
    while (i < body.length) {
        val c = body[i]
        depth = nextDepth(depth, c)
        if (depth == 0 && (c.isDigit() || c == '-') &&
            flagMarkerEnd(body, i, allowColon) >= 0
        ) {
            val listStart = i
            val firstKindColon = body[flagMarkerEnd(body, i, allowColon) - 1] == ':'
            val marks = ArrayList<FlagMark>()
            marks.add(FlagMark(i, flagMarkerEnd(body, i, allowColon)))
            var end = body.length
            var after = body.length
            var j = marks[0].value
            var innerDepth = 0
            while (j < body.length) {
                val ch = body[j]
                if (innerDepth == 0 && isSentenceEnd(body, j)) {
                    end = j
                    after = j + 1
                    break
                }
                if (innerDepth == 0 && (ch.isDigit() || ch == '-')) {
                    val prev = previousNonSpace(body, j)
                    if (prev == ',' || prev == ';') {
                        val marker = flagMarkerEnd(body, j, allowColon)
                        if (marker >= 0 && (body[marker - 1] == ':') == firstKindColon) {
                            marks.add(FlagMark(j, marker))
                            j = marker
                            continue
                        }
                    }
                }
                innerDepth = nextDepth(innerDepth, ch)
                j++
            }

            if (marks.size >= 2) {
                val flags = ArrayList<Pair<String, String>>(marks.size)
                for (k in marks.indices) {
                    val mark = marks[k]
                    val labelEnd = if (k + 1 < marks.size) marks[k + 1].start else end
                    var keyEnd = mark.start
                    if (body[keyEnd] == '-') keyEnd++
                    while (keyEnd < body.length && body[keyEnd].isDigit()) keyEnd++
                    var label = body.substring(mark.value, labelEnd).trim()
                    label = label.trimEnd { it == ',' || it == ';' || it.isWhitespace() }
                    flags.add(body.substring(mark.start, keyEnd) to label)
                }

                var prefix = body.substring(0, listStart).trim()
                var heading: String? = null
                if (prefix.isNotEmpty() && !isSentenceEnd(prefix, prefix.lastIndex) && prefix.last() != ';' && prefix.last() != ',') {
                    if (prefix.endsWith(":")) prefix = prefix.dropLast(1).trimEnd()
                    var headingStart = 0
                    var d = 0
                    for (k in prefix.indices) {
                        d = nextDepth(d, prefix[k])
                        if (d == 0 && (prefix[k] == ':' || isSentenceEnd(prefix, k))) {
                            headingStart = k + 1
                        }
                    }
                    heading = prefix.substring(headingStart).trim().ifEmpty { null }
                    prefix = prefix.substring(0, headingStart).trim()
                }

                return ParsedHelpEntry(
                    prototype = split.prototype,
                    summary = helpParagraphs(prefix).joinToString("\n\n"),
                    flagHeading = heading?.let { "$it:" },
                    flags = flags,
                    trailingNotes = if (after < body.length) helpParagraphs(body.substring(after)) else emptyList(),
                )
            }

            // Do not rescan a sentence that contains only a single numeric assignment.
            i = after
            depth = 0
            continue
        }
        // Skip the remainder of a word or number so only token starts are examined.
        if (isWordChar(c)) {
            i++
            while (i < body.length && isWordChar(body[i])) i++
        } else {
            i++
        }
    }

    val paragraphs = helpParagraphs(body)
    return ParsedHelpEntry(
        prototype = split.prototype,
        summary = paragraphs.firstOrNull().orEmpty(),
        flagHeading = null,
        flags = emptyList(),
        trailingNotes = if (paragraphs.size > 1) paragraphs.subList(1, paragraphs.size) else emptyList(),
    )
}

internal fun helpReferenceInsertion(name: String, prototype: String): String {
    // Constants are documented as Pi=Pi(), but are entered simply as Pi.
    if (prototype.startsWith(name) && prototype.getOrNull(name.length) == '=') return name
    return if (prototype.contains('(')) "$name(" else name
}

internal data class HelpFormatColors(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
)

internal fun formatHelpPrototype(
    prototype: String,
    colors: HelpFormatColors,
    codeFont: FontFamily = FontFamily.Monospace,
): AnnotatedString = buildAnnotatedString {
    val normal = SpanStyle(color = colors.primary, fontFamily = codeFont, fontWeight = FontWeight.Normal)
    withStyle(normal) {
        val open = prototype.indexOf('(')
        var function = open > 0
        if (function) {
            for (i in 0 until open) {
                if (!isWordChar(prototype[i])) {
                    function = false
                    break
                }
            }
        }
        val nameEnd = if (function) open else prototype.length
        withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.Bold)) {
            append(prototype.substring(0, nameEnd))
        }
        var i = nameEnd
        while (i < prototype.length) {
            val start = i
            if (prototype[i] == '{') {
                var depth = 0
                do {
                    if (prototype[i] == '{') depth++
                    else if (prototype[i] == '}') depth--
                    i++
                } while (i < prototype.length && depth > 0)
                withStyle(SpanStyle(color = colors.secondary)) { append(prototype.substring(start, i)) }
            } else {
                i++
                while (i < prototype.length && prototype[i] != '{') i++
                append(prototype.substring(start, i))
            }
        }
    }
}

private fun assignmentAt(s: String, start: Int): Int {
    var i = start
    if (s[i] == '-' && i + 1 < s.length && s[i + 1].isDigit()) i++
    val leftStart = i
    while (i < s.length && isWordChar(s[i])) i++
    if (i == leftStart) return -1
    val numericLeft = s[leftStart].isDigit()
    while (i < s.length && s[i] == ' ') i++
    if (i >= s.length || s[i] != '=') return -1
    i++
    if (i < s.length && (s[i] == '=' || s[i] == '>')) return -1
    while (i < s.length && s[i] == ' ') i++
    if (i >= s.length) return -1

    if (numericLeft) {
        if (!isWordChar(s[i])) return -1
        if (start > 0 && s[start - 1] == '(') {
            while (i < s.length && s[i] != ')' && s[i] != '(' && s[i] != ',' && s[i] != '\n') i++
            return i
        }
        while (i < s.length && isWordChar(s[i])) i++
        return i
    }

    val rightStart = i
    if (s[i] == '-' || s[i] == '+') i++
    val digits = i
    while (i < s.length && s[i].isDigit()) i++
    if (i == digits) return -1
    if (i + 1 < s.length && s[i] == '.' && s[i + 1].isDigit()) {
        i++
        while (i < s.length && s[i].isDigit()) i++
    }
    return if (i > rightStart) i else -1
}

private fun AnnotatedString.Builder.appendHelpProse(
    text: String,
    colors: HelpFormatColors,
    codeFont: FontFamily,
) {
    var plainStart = 0
    var i = 0
    while (i < text.length) {
        val c = text[i]
        val startsToken = isWordChar(c) ||
            (c == '-' && i + 1 < text.length && text[i + 1].isDigit())
        if (!startsToken) {
            i++
            continue
        }
        val previous = if (i > 0) text[i - 1] else ' '
        val boundary = !isWordChar(previous) && previous != '=' && previous != '<' &&
            previous != '>' && previous != '!'
        val end = if (boundary) assignmentAt(text, i) else -1
        if (end > i) {
            append(text.substring(plainStart, i))
            withStyle(SpanStyle(color = colors.accent, fontFamily = codeFont, fontWeight = FontWeight.Medium)) {
                append(text.substring(i, end))
            }
            plainStart = end
            i = end
        } else {
            i++
            while (i < text.length && isWordChar(text[i])) i++
        }
    }
    append(text.substring(plainStart, text.length))
}

internal fun formatHelpDescription(
    entry: ParsedHelpEntry,
    colors: HelpFormatColors,
    codeFont: FontFamily = FontFamily.Monospace,
): AnnotatedString = buildAnnotatedString {
    fun paragraphBreak() {
        if (length > 0) append("\n\n")
    }
    if (entry.summary.isNotEmpty()) appendHelpProse(entry.summary, colors, codeFont)
    if (entry.flags.isNotEmpty()) {
        paragraphBreak()
        entry.flagHeading?.let {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(it) }
            append('\n')
        }
        entry.flags.forEachIndexed { index, (key, label) ->
            if (index > 0) append('\n')
            withStyle(SpanStyle(color = colors.secondary)) { append("\u2002• ") }
            withStyle(SpanStyle(color = colors.accent, fontFamily = codeFont, fontWeight = FontWeight.Bold)) {
                append(key)
            }
            append(" = ")
            appendHelpProse(label, colors, codeFont)
        }
    }
    for (note in entry.trailingNotes) {
        paragraphBreak()
        appendHelpProse(note, colors, codeFont)
    }
}
