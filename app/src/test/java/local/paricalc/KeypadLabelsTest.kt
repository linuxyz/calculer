package local.paricalc

import local.paricalc.settings.KeypadLabelMode
import local.paricalc.ui.keyboard.KeypadLabels
import local.paricalc.ui.keyboard.KeypadLayouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeypadLabelsTest {
    @Test
    fun symbolAndFunctionModesMapPlotAndCoreKeys() {
        val sqrt = KeypadLayouts.functionPages.getValue("basic").first { it.id == "b1" }
        assertEquals("√x", KeypadLabels.keyLabel(sqrt, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("sqrt", KeypadLabels.keyLabel(sqrt, KeypadLabelMode.FUNCTIONS, "%1"))
        assertEquals("sqrt(", sqrt.insert)

        val pi = KeypadLayouts.functionPages.getValue("basic").first { it.id == "b3" }
        assertEquals("π", KeypadLabels.keyLabel(pi, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("Pi", KeypadLabels.keyLabel(pi, KeypadLabelMode.FUNCTIONS, "%1"))
        assertEquals("Pi", pi.insert)

        val phi = KeypadLayouts.functionPages.getValue("nt").first { it.id == "n5" }
        assertEquals("φ(n)", KeypadLabels.keyLabel(phi, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("eulerphi", KeypadLabels.keyLabel(phi, KeypadLabelMode.FUNCTIONS, "%1"))

        val integral = KeypadLayouts.functionPages.getValue("algebra").first { it.id == "a2" }
        assertEquals("∫", KeypadLabels.keyLabel(integral, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("intnum", KeypadLabels.keyLabel(integral, KeypadLabelMode.FUNCTIONS, "%1"))

        val sum = KeypadLayouts.functionPages.getValue("algebra").first { it.id == "a3" }
        assertEquals("∑", KeypadLabels.keyLabel(sum, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("sum", KeypadLabels.keyLabel(sum, KeypadLabelMode.FUNCTIONS, "%1"))

        val det = KeypadLayouts.functionPages.getValue("matrix").first { it.id == "m2" }
        assertEquals("|A|", KeypadLabels.keyLabel(det, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("matdet", KeypadLabels.keyLabel(det, KeypadLabelMode.FUNCTIONS, "%1"))

        val plot = KeypadLayouts.functionPages.getValue("plot")
        assertEquals(5, plot.size)
        assertEquals("ploth(", plot[0].insert)
        assertTrue(plot[1].insert.startsWith("ploth("))
        assertEquals("plot(", plot[2].insert)
        assertEquals("plothraw(", plot[3].insert)
        assertEquals("plotrecth(", plot[4].insert)
        assertTrue(plot[4].alts.any { it.insert == "plotdraw(" })
        assertTrue(plot[4].alts.any { it.insert == "plotinit(" })
        assertTrue(plot[4].alts.any { it.insert == "plotbox(" })
        assertTrue(plot[4].alts.any { it.insert == "plotpoints(" })
        assertTrue(plot[4].alts.any { it.insert == "plotlines(" })
    }

    @Test
    fun ansKeyStillShowsLatestReference() {
        val ans = KeypadLayouts.mainGrid[0].first { it.id == "k03" }
        assertEquals("%7", KeypadLabels.keyLabel(ans, KeypadLabelMode.SYMBOLS, "%7"))
        assertEquals("%7", KeypadLabels.keyLabel(ans, KeypadLabelMode.FUNCTIONS, "%7"))
    }
}
