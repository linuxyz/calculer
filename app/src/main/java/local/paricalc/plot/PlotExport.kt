package local.paricalc.plot

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import java.io.File
import java.io.FileOutputStream

object PlotExport {
    fun share(context: Context, svg: String, basename: String, asPng: Boolean) {
        val dir = File(context.cacheDir, "plots").apply { mkdirs() }
        val file = if (asPng) {
            val plot = SvgPlotParser.parse(svg) ?: return
            val bitmap = renderSvgPlotBitmap(plot, 1440, 960)
            try {
                File(dir, "$basename.png").also { out ->
                    FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            } finally {
                bitmap.recycle()
            }
        } else {
            File(dir, "$basename.svg").also { it.writeText(svg) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val mime = if (asPng) "image/png" else "image/svg+xml"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, basename).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

fun renderSvgPlotBitmap(plot: SvgPlot, widthPx: Int, heightPx: Int): Bitmap {
    val width = widthPx.coerceIn(1, 2048)
    val height = heightPx.coerceIn(1, 2048)
    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    val scale = minOf(width / plot.width, height / plot.height)
    val dx = (width - plot.width * scale) / 2f
    val dy = (height - plot.height * scale) / 2f
    fun mapX(x: Float) = dx + x * scale
    fun mapY(y: Float) = dy + y * scale
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = (1.6f * scale).coerceAtLeast(1.2f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    plot.elements.forEach { element ->
        when (element) {
            is SvgElement.Polyline -> {
                stroke.color = element.stroke
                val path = android.graphics.Path()
                element.points.forEachIndexed { index, (x, y) ->
                    if (index == 0) path.moveTo(mapX(x), mapY(y)) else path.lineTo(mapX(x), mapY(y))
                }
                canvas.drawPath(path, stroke)
            }
            is SvgElement.Line -> {
                stroke.color = element.stroke
                canvas.drawLine(mapX(element.x1), mapY(element.y1), mapX(element.x2), mapY(element.y2), stroke)
            }
            is SvgElement.Rect -> {
                val rect = RectF(mapX(element.x), mapY(element.y), mapX(element.x + element.width), mapY(element.y + element.height))
                element.fill?.let {
                    fill.color = it
                    canvas.drawRect(rect, fill)
                }
                element.stroke?.let {
                    stroke.color = it
                    canvas.drawRect(rect, stroke)
                }
            }
            is SvgElement.Circle -> {
                element.fill?.let {
                    fill.color = it
                    canvas.drawCircle(mapX(element.cx), mapY(element.cy), element.r * scale, fill)
                }
                element.stroke?.let {
                    stroke.color = it
                    canvas.drawCircle(mapX(element.cx), mapY(element.cy), element.r * scale, stroke)
                }
            }
            is SvgElement.Ellipse -> {
                val rect = RectF(
                    mapX(element.cx - element.rx),
                    mapY(element.cy - element.ry),
                    mapX(element.cx + element.rx),
                    mapY(element.cy + element.ry),
                )
                element.fill?.let {
                    fill.color = it
                    canvas.drawOval(rect, fill)
                }
                element.stroke?.let {
                    stroke.color = it
                    canvas.drawOval(rect, stroke)
                }
            }
            is SvgElement.Text -> {
                fill.color = element.fill
                fill.textSize = (element.fontSize * scale).coerceAtLeast(10f)
                canvas.drawText(element.text, mapX(element.x), mapY(element.y), fill)
            }
        }
    }
    return bitmap
}
