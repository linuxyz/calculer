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
        assertEquals("plot", KeypadLabels.keyLabel(plot[0], KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("curve", KeypadLabels.keyLabel(plot[1], KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("parametric", KeypadLabels.keyLabel(plot[1], KeypadLabelMode.FUNCTIONS, "%1"))
        assertEquals("XY data", KeypadLabels.keyLabel(plot[3], KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("window", KeypadLabels.keyLabel(plot[4], KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("new window", KeypadLabels.keyLabel(plot[5], KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("pen move", KeypadLabels.keyLabel(plot[6], KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("hi-res", KeypadLabels.cornerHint(plot[0], KeypadLabelMode.SYMBOLS))
    }

    @Test
    fun floorCeilAbsAndAlgebraAssignStayReadable() {
        val fx = KeypadLayouts.rows("fx").flatten()
        val abs = fx.single { it.id == "f9" }
        val floor = fx.single { it.id == "f10" }
        val ceil = fx.single { it.id == "f11" }
        assertEquals("|x|", KeypadLabels.keyLabel(abs, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("floor", KeypadLabels.keyLabel(floor, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("ceil", KeypadLabels.keyLabel(ceil, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("floor", KeypadLabels.keyLabel(floor, KeypadLabelMode.FUNCTIONS, "%1"))
        assertEquals("ceil", KeypadLabels.keyLabel(ceil, KeypadLabelMode.FUNCTIONS, "%1"))

        val assign = KeypadLayouts.functionPages.getValue("algebra").single { it.id == "a21" }
        assertEquals("=", assign.insert)
        assertEquals("=", KeypadLabels.keyLabel(assign, KeypadLabelMode.SYMBOLS, "%1"))
        assertEquals("=", KeypadLabels.keyLabel(assign, KeypadLabelMode.FUNCTIONS, "%1"))
    }

    @Test
    fun cornerHintsNeverUsePlaceholderDots() {
        val keys = listOf("basic", "fx", "nt", "algebra", "matrix", "plot").flatMap { KeypadLayouts.rows(it).flatten() }
        keys.forEach { key ->
            listOf(KeypadLabelMode.SYMBOLS, KeypadLabelMode.FUNCTIONS).forEach { mode ->
                val hint = KeypadLabels.cornerHint(key, mode)
                assertTrue("${key.id} $mode still uses a placeholder dot", hint != "·")
            }
        }
        val factor = KeypadLayouts.functionPages.getValue("nt").first { it.id == "n1" }
        assertEquals("factorint", KeypadLabels.cornerHint(factor, KeypadLabelMode.SYMBOLS))
    }

    @Test
    fun categoryPagesKeepFiveRowsAndOfferACatalogOutsideBasic() {
        val basic = KeypadLayouts.rows("basic")
        for (category in listOf("basic", "fx", "nt", "algebra", "matrix", "plot")) {
            val rows = KeypadLayouts.rows(category)
            assertEquals(category, List(5) { 5 }, rows.map { it.size })
            assertEquals(category, listOf("(", "^", "x", "__ANS__", "__BACK__"), rows.first().map { it.insert })
            assertEquals(category, basic.last().first(), rows.last().first())
            assertEquals(category, basic.last().last(), rows.last().last())
            val keys = rows.flatten()
            assertEquals(category, keys.size, keys.map { it.id }.distinct().size)
            if (category != "basic") {
                assertTrue(keys.none { it.insert in listOf("+", "-", "*", "/") || it.insert.toIntOrNull() != null })
                assertEquals(KeypadLayouts.catalogToken, rows.last()[3].insert)
            } else {
                assertTrue(keys.none { it.insert == KeypadLayouts.catalogToken })
            }
        }
    }

    @Test
    fun ansKeyStillShowsLatestReference() {
        val ans = KeypadLayouts.fixedRow.first { it.id == "k03" }
        assertEquals("%7", KeypadLabels.keyLabel(ans, KeypadLabelMode.SYMBOLS, "%7"))
        assertEquals("%7", KeypadLabels.keyLabel(ans, KeypadLabelMode.FUNCTIONS, "%7"))
    }

    @Test
    fun numberPadAlignsZeroAndKeepsClearOnBackspace() {
        val grid = KeypadLayouts.rows("basic")
        assertEquals(listOf("8", "5", "2", "0"), grid.drop(1).map { it[2].insert })
        assertEquals(listOf("+", "4", "5", "6", "*"), grid[2].map { it.insert })
        assertEquals("-", grid[3].first().insert)
        assertEquals("round(", grid[1].last().insert)
        assertEquals("/", grid[3].last().insert)
        assertEquals(",", grid.last()[3].insert)

        val keys = grid.flatten()
        assertTrue(keys.none { it.insert == "Mod(" })
        val power = keys.single { it.insert == "^" }
        assertEquals(local.paricalc.ui.keyboard.KeyKind.CTRL, power.kind)
        val mod = power.alts.single { it.insert == "Mod(" }
        assertEquals("≡", KeypadLabels.altLabel(mod, KeypadLabelMode.SYMBOLS))
        assertEquals("Mod(", KeypadLabels.altLabel(mod, KeypadLabelMode.FUNCTIONS))
        assertTrue(keys.none { it.insert == "__CLEAR__" })
        val backspace = keys.single { it.insert == "__BACK__" }
        assertEquals(local.paricalc.ui.keyboard.KeyKind.DELETE, backspace.kind)
        assertTrue(backspace.canLongPress)
        assertEquals("__CLEAR__", backspace.alts.single().insert)
    }
}
