package local.paricalc.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpEntryFormatterTest {
    private val ploth = "ploth(X=a,b,expr,{flag=0},{n=0}): plot of expression expr, X goes from a to b in high resolution. " +
        "Both flag and n are optional. Binary digits of flag mean: 1=Parametric, 2=Recursive, 4=no_Rescale, " +
        "8=no_X_axis, 16=no_Y_axis, 32=no_Frame, 64=no_Lines (do not join points), " +
        "128=Points_too (plot both lines and points), 256=Splines (use cubic splines), 512=no_X_ticks, " +
        "1024= no_Y_ticks, 2048=Same_ticks (plot all ticks with the same length), " +
        "4096=Complex (the two coordinates of each point are encoded as a complex number). " +
        "n specifies number of reference points on the graph (0=use default value). Returns a vector for the bounding box."

    private val colors = HelpFormatColors(Color.Black, Color.DarkGray, Color.Blue)

    @Test
    fun plothExtractsFlagsAndTrailingNotes() {
        val p = parseHelpEntry(ploth)
        assertEquals("ploth(X=a,b,expr,{flag=0},{n=0})", p.prototype)
        assertEquals(
            "plot of expression expr, X goes from a to b in high resolution. Both flag and n are optional.",
            p.summary,
        )
        assertEquals("Binary digits of flag mean:", p.flagHeading)
        assertEquals(13, p.flags.size)
        assertEquals("1" to "Parametric", p.flags.first())
        assertTrue(p.flags.contains("64" to "no_Lines (do not join points)"))
        assertTrue(p.flags.contains("1024" to "no_Y_ticks"))
        assertEquals(
            "4096" to "Complex (the two coordinates of each point are encoded as a complex number)",
            p.flags.last(),
        )
        assertEquals(
            listOf(
                "n specifies number of reference points on the graph (0=use default value).",
                "Returns a vector for the bounding box.",
            ),
            p.trailingNotes,
        )

        val description = formatHelpDescription(p, colors)
        assertTrue(description.text.contains("• 1 = Parametric\n"))
        assertTrue(description.text.endsWith("\n\nReturns a vector for the bounding box."))
        val key = description.text.indexOf("• 1 = Parametric") + 2
        val keyStyle = description.spanStyles.first { it.start == key }.item
        assertEquals(FontWeight.Bold, keyStyle.fontWeight)
        assertEquals(FontFamily.Monospace, keyStyle.fontFamily)
    }

    @Test
    fun factorAndPrototypeStyles() {
        val p = parseHelpEntry("factor(x,{D}): factorization of x over domain D. If x and D are both integers, return partial factorization, using primes < D.")
        assertEquals("factor(x,{D})", p.prototype)
        assertTrue(p.summary.startsWith("factorization of x over domain D."))
        assertNull(p.flagHeading)
        assertTrue(p.flags.isEmpty())
        assertTrue(p.trailingNotes.isEmpty())

        val formatted = formatHelpPrototype(p.prototype, colors)
        assertEquals(p.prototype, formatted.text)
        assertTrue(formatted.spanStyles.any {
            it.start == 0 && it.end == 6 && it.item.fontWeight == FontWeight.Bold
        })
        val optional = formatted.text.indexOf("{D}")
        assertTrue(formatted.spanStyles.any {
            it.start == optional && it.end == optional + 3 && it.item.color == colors.secondary
        })
        assertEquals("factor(", helpReferenceInsertion("factor", p.prototype))
    }

    @Test
    fun constantsAndOperatorsUsePlainInsertion() {
        val pi = parseHelpEntry("Pi=Pi(): the constant pi, with current precision.")
        assertEquals("Pi=Pi()", pi.prototype)
        assertEquals("the constant pi, with current precision.", pi.summary)
        assertEquals("Pi", helpReferenceInsertion("Pi", pi.prototype))
        assertEquals("Euler", helpReferenceInsertion("Euler", "Euler"))
        val styled = formatHelpPrototype(pi.prototype, colors)
        assertTrue(styled.spanStyles.any {
            it.start == 0 && it.end == pi.prototype.length && it.item.fontWeight == FontWeight.Bold
        })

        val sum = parseHelpEntry("x + y: sum of x and y.")
        assertEquals("x + y", sum.prototype)
        assertEquals("sum of x and y.", sum.summary)
        val op = formatHelpPrototype(sum.prototype, colors)
        assertTrue(op.spanStyles.any {
            it.start == 0 && it.end == sum.prototype.length && it.item.fontWeight == FontWeight.Bold
        })
    }

    @Test
    fun colonsInsideDelimitersDoNotSplitEntry() {
        val p = parseHelpEntry("demo(a:{x}, {b=y:z}, [c:d]): description: with another colon.")
        assertEquals("demo(a:{x}, {b=y:z}, [c:d])", p.prototype)
        assertEquals("description: with another colon.", p.summary)
        assertEquals(HelpSplit("[a:b, {c:d}]", "matrix"), splitHelpEntry("[a:b, {c:d}]: matrix"))
    }

    @Test
    fun noColonFallsBackToBody() {
        val p = parseHelpEntry("  Initialize forprime_t  ")
        assertEquals("", p.prototype)
        assertEquals("Initialize forprime_t", p.summary)
        assertEquals(emptyList<Pair<String, String>>(), p.flags)
        assertEquals("", parseHelpEntry("").summary)
        assertEquals("", parseHelpEntry("nested {a:b}").prototype)
    }

    @Test
    fun inlineAssignmentsAndColonFlagLists() {
        val p = parseHelpEntry("demo(x): a value with flag=0, n=0 and (0=use default value). Returns a result.")
        assertEquals(listOf("Returns a result."), p.trailingNotes)
        val text = formatHelpDescription(p, colors)
        val highlighted = text.spanStyles
            .filter { it.item.fontFamily == FontFamily.Monospace }
            .map { text.text.substring(it.start, it.end) }
        assertEquals(listOf("flag=0", "n=0", "0=use default value"), highlighted)
        assertFalse(highlighted.contains("a"))

        val colonFlags = parseHelpEntry("bnfinit(P): compute data. flag can be any of 0: default, 1: include all data. See manual.")
        assertEquals(listOf("0" to "default", "1" to "include all data"), colonFlags.flags)
        assertEquals(listOf("See manual."), colonFlags.trailingNotes)

        val single = parseHelpEntry("demo(): uses a value (0=use default value).")
        assertTrue(single.flags.isEmpty())
        assertEquals("uses a value (0=use default value).", single.summary)
    }
}
