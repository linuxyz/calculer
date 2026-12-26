package local.paricalc.plot

import kotlin.math.max

object PlotTransform {
    fun clampOffset(
        offsetX: Float,
        offsetY: Float,
        scale: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Pair<Float, Float> {
        val maxOffsetX = max(0f, (viewportWidth * (scale - 1f)) / 2f)
        val maxOffsetY = max(0f, (viewportHeight * (scale - 1f)) / 2f)
        return offsetX.coerceIn(-maxOffsetX, maxOffsetX) to offsetY.coerceIn(-maxOffsetY, maxOffsetY)
    }
}
