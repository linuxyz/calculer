package local.paricalc.ui.math

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import local.paricalc.math.TexAtomKind
import local.paricalc.math.TexNode
import local.paricalc.math.TexParser
import local.paricalc.pari.MathOutput
import local.paricalc.ui.theme.CalculerMathFontFamily
import kotlin.math.max

@Composable
fun FormulaResult(
    tex: String?,
    fallbackText: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    testTag: String = "result_text",
) {
    val parsed = remember(tex) { tex?.let(TexParser::parse) }
    if (parsed == null) {
        Text(
            text = MathOutput.forDisplay(fallbackText),
            color = color,
            fontFamily = CalculerMathFontFamily,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            modifier = modifier
                .horizontalScroll(rememberScrollState())
                .testTag(testTag),
        )
        return
    }
    LatexFormula(
        node = parsed,
        fallbackText = fallbackText,
        color = color,
        fontSize = fontSize,
        modifier = modifier,
        testTag = testTag,
    )
}

@Composable
fun LatexFormula(
    node: TexNode,
    fallbackText: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    testTag: String = "result_text",
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fontPx = with(density) { fontSize.toPx() }
    val box = remember(node, color, fontPx, measurer, density) {
        MathLayout(measurer, color, density).measure(node, fontPx)
    }
    val widthDp = with(density) { (box.width + 2f).toDp() }
    val heightDp = with(density) { (box.height + 4f).toDp() }
    Box(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .semantics {
                text = AnnotatedString(fallbackText)
                contentDescription = fallbackText
            }
            .testTag(testTag),
    ) {
        Canvas(
            modifier = Modifier
                .width(widthDp)
                .height(heightDp)
                .testTag("result_latex"),
        ) {
            box.draw(this, 0f, 0f)
        }
    }
}

private class MathBox(
    val width: Float,
    val height: Float,
    val baseline: Float,
    val draw: DrawScope.(Float, Float) -> Unit,
)

private class MathLayout(
    private val measurer: TextMeasurer,
    private val color: Color,
    private val density: Density,
) {
    fun measure(node: TexNode, fontPx: Float): MathBox = when (node) {
        is TexNode.Group -> measureRow(node.children, fontPx)
        is TexNode.Atom -> measureAtom(node, fontPx)
        is TexNode.Frac -> measureFrac(node, fontPx)
        is TexNode.Scripts -> measureScripts(node, fontPx)
        is TexNode.Sqrt -> measureSqrt(node, fontPx)
        is TexNode.Delimited -> measureDelimited(node, fontPx)
        is TexNode.Matrix -> measureMatrix(node, fontPx)
        is TexNode.Space -> MathBox(fontPx * node.em, fontPx * 0.4f, fontPx * 0.3f) { _, _ -> }
    }

    private fun measureRow(children: List<TexNode>, fontPx: Float): MathBox {
        if (children.isEmpty()) {
            return MathBox(0f, fontPx, fontPx * 0.8f) { _, _ -> }
        }
        val boxes = children.map { measure(it, fontPx) }
        val baseline = boxes.maxOf { it.baseline }
        val descent = boxes.maxOf { it.height - it.baseline }
        val gap = fontPx * 0.08f
        val width = boxes.sumOf { it.width.toDouble() }.toFloat() + gap * (boxes.size - 1).coerceAtLeast(0)
        val height = baseline + descent
        return MathBox(width, height, baseline) { x, y ->
            var cursor = x
            boxes.forEach { child ->
                child.draw(this, cursor, y + baseline - child.baseline)
                cursor += child.width + gap
            }
        }
    }

    private fun measureAtom(atom: TexNode.Atom, fontPx: Float): MathBox {
        val sizeSp = with(density) { fontPx.toSp() }
        val style = TextStyle(
            color = color,
            fontFamily = CalculerMathFontFamily,
            fontSize = sizeSp,
            fontWeight = if (atom.kind == TexAtomKind.FUNCTION) FontWeight.Medium else FontWeight.SemiBold,
        )
        val layout = measurer.measure(AnnotatedString(atom.text), style)
        val pad = if (atom.kind == TexAtomKind.OPERATOR) fontPx * 0.12f else 0f
        val width = layout.size.width + pad * 2
        val height = layout.size.height.toFloat()
        val baseline = layout.firstBaseline
        return MathBox(width, height, baseline) { x, y ->
            drawText(layout, color = color, topLeft = Offset(x + pad, y))
        }
    }

    private fun measureFrac(frac: TexNode.Frac, fontPx: Float): MathBox {
        val inner = fontPx * 0.92f
        val num = measure(frac.numerator, inner)
        val den = measure(frac.denominator, inner)
        val pad = fontPx * 0.22f
        val bar = max(2f, fontPx * 0.08f)
        val gap = fontPx * 0.16f
        val width = max(num.width, den.width) + pad * 2
        val height = num.height + gap + bar + gap + den.height
        val baseline = num.height + gap + bar / 2f + fontPx * 0.28f
        return MathBox(width, height, baseline) { x, y ->
            num.draw(this, x + (width - num.width) / 2f, y)
            val barY = y + num.height + gap
            drawLine(
                color = color,
                start = Offset(x + pad * 0.3f, barY + bar / 2f),
                end = Offset(x + width - pad * 0.3f, barY + bar / 2f),
                strokeWidth = bar,
                cap = StrokeCap.Round,
            )
            den.draw(this, x + (width - den.width) / 2f, barY + bar + gap)
        }
    }

    private fun measureScripts(scripts: TexNode.Scripts, fontPx: Float): MathBox {
        val base = measure(scripts.base, fontPx)
        val scriptPx = fontPx * 0.7f
        val sup = scripts.superscript?.let { measure(it, scriptPx) }
        val sub = scripts.subscript?.let { measure(it, scriptPx) }
        val scriptWidth = max(sup?.width ?: 0f, sub?.width ?: 0f)
        val raise = fontPx * 0.45f
        val drop = fontPx * 0.22f
        val extraTop = if (sup != null) {
            max(0f, raise + sup.baseline - base.baseline)
        } else {
            0f
        }
        val extraBottom = if (sub != null) {
            max(0f, drop + (sub.height - sub.baseline) - (base.height - base.baseline))
        } else {
            0f
        }
        val width = base.width + scriptWidth + fontPx * 0.04f
        val height = extraTop + base.height + extraBottom
        val baseline = extraTop + base.baseline
        return MathBox(width, height, baseline) { x, y ->
            base.draw(this, x, y + extraTop)
            sup?.draw(this, x + base.width, y + extraTop + base.baseline - raise - sup.baseline)
            sub?.draw(this, x + base.width, y + extraTop + base.baseline + drop - sub.baseline)
        }
    }

    private fun measureSqrt(sqrt: TexNode.Sqrt, fontPx: Float): MathBox {
        val body = measure(sqrt.radicand, fontPx)
        val pad = fontPx * 0.12f
        val radicalWidth = fontPx * 0.7f
        val vinculum = max(1.2f, fontPx * 0.055f)
        val index = sqrt.index?.let { measure(it, fontPx * 0.55f) }
        val indexWidth = index?.width ?: 0f
        val width = indexWidth + radicalWidth + body.width + pad
        val height = body.height + pad + vinculum
        val baseline = pad + vinculum + body.baseline
        return MathBox(width, height, baseline) { x, y ->
            index?.draw(this, x, y + pad)
            val rx = x + indexWidth
            val top = y + vinculum
            val bottom = y + height
            val mid = rx + radicalWidth * 0.35f
            drawLine(color, Offset(rx, y + height * 0.55f), Offset(mid, bottom - 1f), strokeWidth = vinculum, cap = StrokeCap.Round)
            drawLine(color, Offset(mid, bottom - 1f), Offset(rx + radicalWidth, top), strokeWidth = vinculum, cap = StrokeCap.Round)
            drawLine(
                color,
                Offset(rx + radicalWidth, top + vinculum / 2f),
                Offset(rx + radicalWidth + body.width + pad * 0.4f, top + vinculum / 2f),
                strokeWidth = vinculum,
                cap = StrokeCap.Round,
            )
            body.draw(this, rx + radicalWidth, y + pad + vinculum)
        }
    }

    private fun measureDelimited(delimited: TexNode.Delimited, fontPx: Float): MathBox {
        val body = measure(delimited.body, fontPx)
        return wrapDelimiters(delimited.left, delimited.right, body, fontPx)
    }

    private fun wrapDelimiters(leftSymbol: String, rightSymbol: String, body: MathBox, fontPx: Float): MathBox {
        val left = measureDelimiter(leftSymbol, body.height, fontPx)
        val right = measureDelimiter(rightSymbol, body.height, fontPx)
        val gap = fontPx * 0.06f
        val height = max(body.height, max(left.height, right.height))
        val baseline = max(body.baseline + (height - body.height) / 2f, height * 0.72f)
        val width = left.width + gap + body.width + gap + right.width
        return MathBox(width, height, baseline) { x, y ->
            left.draw(this, x, y + (height - left.height) / 2f)
            body.draw(this, x + left.width + gap, y + (height - body.height) / 2f)
            right.draw(this, x + left.width + gap + body.width + gap, y + (height - right.height) / 2f)
        }
    }

    private fun measureDelimiter(symbol: String, targetHeight: Float, fontPx: Float): MathBox {
        if (symbol.isEmpty()) {
            return MathBox(0f, targetHeight, targetHeight * 0.8f) { _, _ -> }
        }
        val scale = (targetHeight / fontPx).coerceIn(1f, 3.4f)
        return measureAtom(TexNode.Atom(symbol, TexAtomKind.DELIMITER), fontPx * scale)
    }

    private fun measureMatrix(matrix: TexNode.Matrix, fontPx: Float): MathBox {
        val cells = matrix.rows.map { row -> row.map { measure(it, fontPx * 0.95f) } }
        val cols = cells.firstOrNull()?.size ?: 0
        val colWidths = FloatArray(cols) { col -> cells.maxOf { row -> row.getOrNull(col)?.width ?: 0f } }
        val rowHeights = cells.map { row -> row.maxOf { it.height } }
        val rowBaselines = cells.map { row -> row.maxOf { it.baseline } }
        val hGap = fontPx * 0.7f
        val vGap = fontPx * 0.28f
        val innerWidth = colWidths.sum() + hGap * (cols - 1).coerceAtLeast(0)
        val innerHeight = rowHeights.sum() + vGap * (rowHeights.size - 1).coerceAtLeast(0)
        val inner = MathBox(innerWidth, innerHeight, innerHeight * 0.72f) { x, y ->
            var rowY = y
            cells.forEachIndexed { r, row ->
                var colX = x
                row.forEachIndexed { c, cell ->
                    val dx = (colWidths[c] - cell.width) / 2f
                    cell.draw(this, colX + dx, rowY + rowBaselines[r] - cell.baseline)
                    colX += colWidths[c] + hGap
                }
                rowY += rowHeights[r] + vGap
            }
        }
        return wrapDelimiters("(", ")", inner, fontPx)
    }
}
