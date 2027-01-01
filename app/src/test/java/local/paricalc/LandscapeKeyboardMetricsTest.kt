package local.paricalc

import androidx.compose.ui.unit.dp
import local.paricalc.ui.landscape.LandscapeKeyboardChromeHeight
import local.paricalc.ui.landscape.LandscapeMaxKeyHeight
import local.paricalc.ui.landscape.LandscapeMinKeyHeight
import local.paricalc.ui.landscape.landscapeKeyboardMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LandscapeKeyboardMetricsTest {
    @Test
    fun phoneLandscapeBudgetKeepsFiveEvenRowsInsideMaxHeight() {
        val maxHeight = 252.dp
        val metrics = landscapeKeyboardMetrics(maxHeight)
        assertTrue(metrics.keyHeight >= LandscapeMinKeyHeight)
        assertTrue(metrics.keyHeight <= LandscapeMaxKeyHeight)
        assertEquals(metrics.keyHeight * 5 + 20.dp, metrics.pagerHeight)
        assertTrue(LandscapeKeyboardChromeHeight + metrics.pagerHeight <= maxHeight)
        assertTrue(metrics.keyHeight >= 24.dp)
    }

    @Test
    fun shortPixelLandscapeKeepsKeysAtLeastTwentyFourDp() {
        val metrics = landscapeKeyboardMetrics(192.dp)
        assertTrue(metrics.keyHeight >= 24.dp)
        assertTrue(LandscapeKeyboardChromeHeight + metrics.pagerHeight <= 192.dp)
    }

    @Test
    fun tallLandscapeCapsKeysAtMaximumHeight() {
        val metrics = landscapeKeyboardMetrics(480.dp)
        assertEquals(LandscapeMaxKeyHeight, metrics.keyHeight)
        assertEquals(LandscapeMaxKeyHeight * 5 + 20.dp, metrics.pagerHeight)
    }
}
