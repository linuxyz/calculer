package local.paricalc.ui.plot

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import local.paricalc.plot.SvgElement
import local.paricalc.plot.SvgPlot
import local.paricalc.plot.SvgPlotParser
import local.paricalc.ui.theme.LocalCalculerPalette
import local.paricalc.ui.theme.LocalCalculerTheme

data class PlotThemeColors(
    val background: Color,
    val frame: Color,
    val axis: Color,
    val curve: Color,
    val label: Color,
    val dark: Boolean,
)

@Composable
fun rememberPlotThemeColors(): PlotThemeColors {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val dark = palette.bg.luminance() < 0.45f
    return remember(palette, tokens, dark) {
        PlotThemeColors(
            background = palette.surface,
            frame = palette.borderStrong,
            axis = palette.textSecondary,
            curve = if (dark) Color(0xFF7DD3FC) else tokens.resultColor,
            label = palette.textPrimary,
            dark = dark,
        )
    }
}

@Composable
fun PlotThumbnail(
    svg: String,
    modifier: Modifier = Modifier,
    tag: String = "plot_inline",
) {
    val plot = remember(svg) { SvgPlotParser.parse(svg) }
    val colors = rememberPlotThemeColors()
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.background, shape)
            .border(1.dp, colors.frame, shape)
            .testTag(tag),
    ) {
        if (plot != null) {
            Canvas(Modifier.fillMaxSize()) {
                drawSvgPlot(plot, colors)
            }
        }
    }
}

@Composable
fun InteractivePlotCanvas(
    svg: String,
    scale: Float,
    offset: Offset,
    onTransform: (Float, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val plot = remember(svg) { SvgPlotParser.parse(svg) }
    val colors = rememberPlotThemeColors()
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(svg) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransform(zoom, pan)
                }
            }
            .testTag("plot_canvas"),
    ) {
        if (plot != null) {
            withTransform({
                translate(offset.x, offset.y)
                scale(scale, scale, pivot = Offset(size.width / 2f, size.height / 2f))
            }) {
                drawSvgPlot(plot, colors)
            }
        }
    }
}

fun DrawScope.drawSvgPlot(plot: SvgPlot, colors: PlotThemeColors) {
    drawRect(colors.background)
    val scale = minOf(size.width / plot.width, size.height / plot.height)
    val dx = (size.width - plot.width * scale) / 2f
    val dy = (size.height - plot.height * scale) / 2f
    fun mapX(x: Float) = dx + x * scale
    fun mapY(y: Float) = dy + y * scale
    plot.elements.forEach { element ->
        when (element) {
            is SvgElement.Polyline -> {
                val path = Path()
                element.points.forEachIndexed { index, (x, y) ->
                    if (index == 0) path.moveTo(mapX(x), mapY(y)) else path.lineTo(mapX(x), mapY(y))
                }
                drawPath(
                    path,
                    themePlotColor(Color(element.stroke), colors, curve = true),
                    style = Stroke(width = (1.6f * scale).coerceAtLeast(1.2f), cap = StrokeCap.Round),
                )
            }
            is SvgElement.Line -> drawLine(
                themePlotColor(Color(element.stroke), colors, curve = false),
                Offset(mapX(element.x1), mapY(element.y1)),
                Offset(mapX(element.x2), mapY(element.y2)),
                strokeWidth = (1.4f * scale).coerceAtLeast(1f),
            )
            is SvgElement.Rect -> {
                val topLeft = Offset(mapX(element.x), mapY(element.y))
                val rectSize = Size(element.width * scale, element.height * scale)
                element.fill?.let { drawRect(themePlotColor(Color(it), colors, fill = true), topLeft, rectSize) }
                element.stroke?.let { drawRect(themePlotColor(Color(it), colors), topLeft, rectSize, style = Stroke(width = 1.2f)) }
            }
            is SvgElement.Circle -> {
                val center = Offset(mapX(element.cx), mapY(element.cy))
                element.fill?.let { drawCircle(themePlotColor(Color(it), colors, fill = true), element.r * scale, center) }
                element.stroke?.let { drawCircle(themePlotColor(Color(it), colors), element.r * scale, center, style = Stroke(width = 1.2f)) }
            }
            is SvgElement.Ellipse -> {
                val topLeft = Offset(mapX(element.cx - element.rx), mapY(element.cy - element.ry))
                val oval = Size(element.rx * 2f * scale, element.ry * 2f * scale)
                element.fill?.let { drawOval(themePlotColor(Color(it), colors, fill = true), topLeft, oval) }
                element.stroke?.let { drawOval(themePlotColor(Color(it), colors), topLeft, oval, style = Stroke(width = 1.2f)) }
            }
            is SvgElement.Text -> {
                drawContext.canvas.nativeCanvas.drawText(
                    element.text,
                    mapX(element.x),
                    mapY(element.y),
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = themePlotColor(Color(element.fill), colors).toArgb()
                        textSize = (element.fontSize * scale).coerceAtLeast(10f)
                    },
                )
            }
        }
    }
}

internal fun themePlotColor(
    color: Color,
    colors: PlotThemeColors,
    curve: Boolean = false,
    fill: Boolean = false,
): Color {
    val luminance = color.luminance()
    val max = maxOf(color.red, color.green, color.blue)
    val min = minOf(color.red, color.green, color.blue)
    val saturation = if (max <= 0.001f) 0f else (max - min) / max
    if (fill && luminance > 0.92f && saturation < 0.08f) return colors.background
    if (saturation < 0.12f) {
        return when {
            luminance > 0.85f -> colors.background
            curve -> colors.curve
            else -> colors.axis
        }
    }
    if (colors.dark && luminance < 0.28f) {
        return Color(
            red = (color.red + 0.35f).coerceAtMost(1f),
            green = (color.green + 0.35f).coerceAtMost(1f),
            blue = (color.blue + 0.35f).coerceAtMost(1f),
            alpha = color.alpha,
        )
    }
    return color
}
