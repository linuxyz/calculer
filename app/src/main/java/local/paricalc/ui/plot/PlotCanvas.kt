package local.paricalc.ui.plot

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import local.paricalc.plot.SvgElement
import local.paricalc.plot.SvgPlot
import local.paricalc.plot.SvgPlotParser

@Composable
fun PlotThumbnail(
    svg: String,
    modifier: Modifier = Modifier,
    tag: String = "plot_inline",
) {
    val plot = remember(svg) { SvgPlotParser.parse(svg) }
    Box(
        modifier = modifier
            .background(Color.White)
            .testTag(tag),
    ) {
        if (plot != null) {
            Canvas(Modifier.fillMaxSize()) {
                drawSvgPlot(plot)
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
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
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
                drawSvgPlot(plot)
            }
        }
    }
}

fun DrawScope.drawSvgPlot(plot: SvgPlot, background: Color = Color.White) {
    drawRect(background)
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
                    Color(element.stroke),
                    style = Stroke(width = (1.6f * scale).coerceAtLeast(1.2f), cap = StrokeCap.Round),
                )
            }
            is SvgElement.Line -> drawLine(
                Color(element.stroke),
                Offset(mapX(element.x1), mapY(element.y1)),
                Offset(mapX(element.x2), mapY(element.y2)),
                strokeWidth = (1.4f * scale).coerceAtLeast(1f),
            )
            is SvgElement.Rect -> {
                val topLeft = Offset(mapX(element.x), mapY(element.y))
                val rectSize = Size(element.width * scale, element.height * scale)
                element.fill?.let { drawRect(Color(it), topLeft, rectSize) }
                element.stroke?.let { drawRect(Color(it), topLeft, rectSize, style = Stroke(width = 1.2f)) }
            }
            is SvgElement.Circle -> {
                val center = Offset(mapX(element.cx), mapY(element.cy))
                element.fill?.let { drawCircle(Color(it), element.r * scale, center) }
                element.stroke?.let { drawCircle(Color(it), element.r * scale, center, style = Stroke(width = 1.2f)) }
            }
            is SvgElement.Ellipse -> {
                val topLeft = Offset(mapX(element.cx - element.rx), mapY(element.cy - element.ry))
                val oval = Size(element.rx * 2f * scale, element.ry * 2f * scale)
                element.fill?.let { drawOval(Color(it), topLeft, oval) }
                element.stroke?.let { drawOval(Color(it), topLeft, oval, style = Stroke(width = 1.2f)) }
            }
            is SvgElement.Text -> {
                drawContext.canvas.nativeCanvas.drawText(
                    element.text,
                    mapX(element.x),
                    mapY(element.y),
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color(element.fill).toArgb()
                        textSize = (element.fontSize * scale).coerceAtLeast(10f)
                    },
                )
            }
        }
    }
}
