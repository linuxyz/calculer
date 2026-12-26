package local.paricalc

import local.paricalc.plot.PlotTransform
import org.junit.Assert.assertEquals
import org.junit.Test

class PlotTransformTest {
    @Test
    fun clampKeepsPlotInsideViewport() {
        val (x, y) = PlotTransform.clampOffset(400f, -300f, scale = 2f, viewportWidth = 400f, viewportHeight = 200f)
        assertEquals(200f, x, 0.01f)
        assertEquals(-100f, y, 0.01f)
    }

    @Test
    fun fitScaleLocksPanToOrigin() {
        val (x, y) = PlotTransform.clampOffset(40f, -18f, scale = 1f, viewportWidth = 400f, viewportHeight = 200f)
        assertEquals(0f, x, 0.01f)
        assertEquals(0f, y, 0.01f)
    }
}
