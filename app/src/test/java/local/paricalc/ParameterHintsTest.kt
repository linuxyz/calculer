package local.paricalc

import local.paricalc.help.ParameterHints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ParameterHintsTest {
    @Test
    fun idleOrOutsideCallShowsNothing() {
        assertNull(ParameterHints.hintAt("", 0))
        assertNull(ParameterHints.hintAt("2+2", 3))
        assertNull(ParameterHints.hintAt("factor(24)", 10))
        assertEquals("factor", ParameterHints.hintAt("factor(24)", 9)!!.functionName)
        assertEquals("ploth", ParameterHints.hintAt("ploth()", 6)!!.functionName)
    }

    @Test
    fun detectsInnermostFunctionAndActiveArgument() {
        val start = ParameterHints.hintAt("ploth(", 6)
        assertNotNull(start)
        assertEquals("ploth", start!!.functionName)
        assertEquals(0, start.activeIndex)
        assertEquals("X=a", start.params[0])

        val second = ParameterHints.hintAt("ploth(x=-3, 3, ", 15)
        assertEquals("ploth", second!!.functionName)
        assertEquals(2, second.activeIndex)
        assertEquals("expr", second.params[second.activeIndex])
    }

    @Test
    fun nestedParenthesesDoNotAdvanceOuterCommas() {
        val insideSin = "ploth(x=-3,3,sin(x"
        val nested = ParameterHints.hintAt(insideSin, insideSin.length)
        assertEquals("sin", nested!!.functionName)
        assertEquals(0, nested.activeIndex)

        val afterInner = ParameterHints.hintAt("ploth(x=-3,3,sin(x)/x", "ploth(x=-3,3,sin(x)/x".length)
        assertEquals("ploth", afterInner!!.functionName)
        assertEquals(2, afterInner.activeIndex)

        val outerText = "factor(gcd(12, 18"
        val outer = ParameterHints.hintAt(outerText, outerText.length)
        assertEquals("gcd", outer!!.functionName)
        assertEquals(1, outer.activeIndex)
    }

    @Test
    fun coversPlotAndCoreKeypadFunctions() {
        listOf(
            "plot(",
            "plothraw(",
            "plotrecth(",
            "plotdraw(",
            "plotinit(",
            "plotpoints(",
            "plotlines(",
            "plotbox(",
            "intnum(",
            "sum(",
            "prod(",
            "deriv(",
            "solve(",
            "factor(",
            "Mod(",
            "gcd(",
            "eulerphi(",
            "matrix(",
            "vector(",
        ).forEach { call ->
            val hint = ParameterHints.hintAt(call, call.length)
            assertNotNull(call, hint)
            assertEquals(call.dropLast(1), hint!!.functionName)
            assertEquals(0, hint.activeIndex)
        }
    }

    @Test
    fun commaCountingIgnoresNestedLists() {
        val hint = ParameterHints.hintAt("plothraw([1,2,3], [4,5,6]", 24)
        assertEquals("plothraw", hint!!.functionName)
        assertEquals(1, hint.activeIndex)
    }
}
