package local.paricalc.plot

data class SvgPlot(
    val width: Float,
    val height: Float,
    val elements: List<SvgElement>,
) {
    val hasCurve: Boolean
        get() = elements.any { it is SvgElement.Polyline || it is SvgElement.Line }
}

sealed class SvgElement {
    data class Polyline(val points: List<Pair<Float, Float>>, val stroke: Int) : SvgElement()
    data class Line(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val stroke: Int) : SvgElement()
    data class Rect(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val fill: Int?,
        val stroke: Int?,
    ) : SvgElement()
    data class Circle(val cx: Float, val cy: Float, val r: Float, val fill: Int?, val stroke: Int?) : SvgElement()
    data class Ellipse(
        val cx: Float,
        val cy: Float,
        val rx: Float,
        val ry: Float,
        val fill: Int?,
        val stroke: Int?,
    ) : SvgElement()
    data class Text(val x: Float, val y: Float, val text: String, val fill: Int, val fontSize: Float) : SvgElement()
}

object SvgPlotParser {
    fun parse(svg: String): SvgPlot? {
        if (!svg.contains("<svg") || !svg.contains("</svg>")) {
            return null
        }
        val width = attr(svg, "width")?.toFloatOrNull() ?: 960f
        val height = attr(svg, "height")?.toFloatOrNull() ?: 640f
        val elements = mutableListOf<SvgElement>()
        TAG.findAll(svg).forEach { match ->
            val name = match.groupValues[1].lowercase()
            val raw = match.groupValues[2]
            val style = parseStyle(attr(raw, "style").orEmpty())
            when (name) {
                "polyline" -> {
                    val points = parsePoints(attr(raw, "points").orEmpty())
                    if (points.size >= 2) {
                        elements += SvgElement.Polyline(points, style.stroke ?: BLACK)
                    }
                }
                "line" -> elements += SvgElement.Line(
                    attr(raw, "x1")?.toFloatOrNull() ?: 0f,
                    attr(raw, "y1")?.toFloatOrNull() ?: 0f,
                    attr(raw, "x2")?.toFloatOrNull() ?: 0f,
                    attr(raw, "y2")?.toFloatOrNull() ?: 0f,
                    style.stroke ?: BLACK,
                )
                "rect" -> elements += SvgElement.Rect(
                    attr(raw, "x")?.toFloatOrNull() ?: 0f,
                    attr(raw, "y")?.toFloatOrNull() ?: 0f,
                    attr(raw, "width")?.toFloatOrNull() ?: 0f,
                    attr(raw, "height")?.toFloatOrNull() ?: 0f,
                    style.fill,
                    style.stroke,
                )
                "circle" -> elements += SvgElement.Circle(
                    attr(raw, "cx")?.toFloatOrNull() ?: 0f,
                    attr(raw, "cy")?.toFloatOrNull() ?: 0f,
                    attr(raw, "r")?.toFloatOrNull() ?: 0.5f,
                    style.fill,
                    style.stroke,
                )
                "ellipse" -> elements += SvgElement.Ellipse(
                    attr(raw, "cx")?.toFloatOrNull() ?: 0f,
                    attr(raw, "cy")?.toFloatOrNull() ?: 0f,
                    attr(raw, "rx")?.toFloatOrNull() ?: 1f,
                    attr(raw, "ry")?.toFloatOrNull() ?: 1f,
                    style.fill,
                    style.stroke,
                )
                "text" -> {
                    val text = TEXT_CONTENT.find(match.value)?.groupValues?.get(1).orEmpty()
                    elements += SvgElement.Text(
                        attr(raw, "x")?.toFloatOrNull() ?: 0f,
                        attr(raw, "y")?.toFloatOrNull() ?: 0f,
                        decode(text),
                        style.fill ?: BLACK,
                        attr(raw, "font-size")?.toFloatOrNull() ?: 12f,
                    )
                }
            }
        }
        if (elements.isEmpty()) {
            return null
        }
        return SvgPlot(width.coerceAtLeast(1f), height.coerceAtLeast(1f), elements)
    }

    fun isValidPlotSvg(svg: String): Boolean {
        val plot = parse(svg) ?: return false
        return plot.elements.isNotEmpty()
    }

    private data class Style(val fill: Int?, val stroke: Int?)

    private fun parseStyle(style: String): Style {
        var fill: Int? = BLACK
        var stroke: Int? = BLACK
        style.split(';').forEach { part ->
            val idx = part.indexOf(':')
            if (idx <= 0) return@forEach
            val key = part.substring(0, idx).trim()
            val value = part.substring(idx + 1).trim()
            when (key) {
                "fill" -> fill = if (value == "none") null else parseColor(value)
                "stroke" -> stroke = if (value == "none") null else parseColor(value)
            }
        }
        return Style(fill, stroke)
    }

    fun parseColor(value: String): Int {
        val hex = value.removePrefix("#")
        return try {
            when (hex.length) {
                6 -> (0xFF000000.toInt()) or hex.toInt(16)
                3 -> {
                    val expanded = "${hex[0]}${hex[0]}${hex[1]}${hex[1]}${hex[2]}${hex[2]}"
                    (0xFF000000.toInt()) or expanded.toInt(16)
                }
                else -> BLACK
            }
        } catch (_: Exception) {
            BLACK
        }
    }

    private fun parsePoints(raw: String): List<Pair<Float, Float>> {
        return raw.trim().split(Regex("\\s+")).mapNotNull { token ->
            val parts = token.split(',')
            if (parts.size != 2) return@mapNotNull null
            val x = parts[0].toFloatOrNull() ?: return@mapNotNull null
            val y = parts[1].toFloatOrNull() ?: return@mapNotNull null
            x to y
        }
    }

    private fun attr(source: String, name: String): String? {
        val match = Regex("""\b${Regex.escape(name)}\s*=\s*['"]([^'"]*)['"]""").find(source)
        return match?.groupValues?.get(1)
    }

    private fun decode(text: String): String {
        return text.replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
    }

    private const val BLACK: Int = 0xFF000000.toInt()
    private val TAG = Regex(
        """<(polyline|line|rect|circle|ellipse|text)\b([^>]*)/?>""",
        RegexOption.IGNORE_CASE,
    )
    private val TEXT_CONTENT = Regex("""<text\b[^>]*>([^<]*)</text>""", RegexOption.IGNORE_CASE)
}
