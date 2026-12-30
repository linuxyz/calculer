package local.paricalc

import local.paricalc.math.TexNode
import local.paricalc.math.TexParser
import local.paricalc.pari.EvalResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TexParserTest {
    @Test
    fun parsesPari2191FractionPolynomialSeriesAndRationalTex() {
        val fraction = TexParser.parse("\\frac{10}{21}")
        assertTrue(fraction is TexNode.Frac)

        val bernoulli = TexParser.parse("\\frac{5}{66}")
        assertTrue(bernoulli is TexNode.Frac)

        val polynomial = TexParser.parse(
            """
            x^4
             + 4\*x^3
             + 6\*x^2
             + 4\*x
             + 1
            """.trimIndent(),
        )
        assertNotNull(polynomial)

        val rational = TexParser.parse(
            """
            \frac{x^3
             + 3\*x^2
             + 3\*x
             + 1}{x
             - 1}
            """.trimIndent(),
        )
        assertTrue(rational is TexNode.Frac)

        val series = TexParser.parse(
            """
            x
             - \frac{1}{6}\*x^3
             + \frac{1}{120}\*x^5+ O(x^7)
            """.trimIndent(),
        )
        assertNotNull(series)

        val highPower = TexParser.parse("\\frac{1}{40320}\\*x^8 - \\frac{1}{3628800}\\*x^{10}")
        assertNotNull(highPower)
    }

    @Test
    fun parsesOverSqrtDelimitersPmatrixAndSymbols() {
        assertTrue(TexParser.parse("{a \\over b}") is TexNode.Frac)
        assertTrue(TexParser.parse("\\sqrt{x+1}") is TexNode.Sqrt)
        assertTrue(TexParser.parse("\\sqrt[3]{x}") is TexNode.Sqrt)
        assertTrue(TexParser.parse("\\left(1+O(2^4)\\right)") is TexNode.Delimited)
        assertTrue(TexParser.parse("\\pmatrix{ \\frac{1}{2}&\\frac{1}{3}&x\\cr}") is TexNode.Matrix)
        assertTrue(TexParser.parse("\\pmatrix{ \\frac{1}{2}\\cr\nx\\cr\n}") is TexNode.Matrix)
        assertNotNull(TexParser.parse("\\alpha+\\Gamma\\cdot\\infty\\le\\pi"))
        assertNotNull(TexParser.parse("\\mathrm{sin}\\,x\\;+\\ \\cos~x"))
        assertNotNull(TexParser.parse("+\\infty"))
        assertNotNull(TexParser.parse("x mod x^2 + 1"))
    }

    @Test
    fun rejectsMalformedOrUnsupportedTex() {
        assertNull(TexParser.parse(""))
        assertNull(TexParser.parse("\\frac{1}"))
        assertNull(TexParser.parse("\\unknown{x}"))
        assertNull(TexParser.parse("\\left(x+1"))
        assertNull(TexParser.parse("{1+2"))
        assertFalse(TexParser.canParse("\\notacommand"))
    }

    @Test
    fun plainNumbersAndMatricesDoNotExposeFormulaTex() {
        val integer = EvalResult(
            ok = true,
            interrupted = false,
            historyIndex = 1,
            output = "%1 = 4",
            error = null,
            typeName = "t_INT",
            raw = "4",
            pretty = "4",
        )
        val real = integer.copy(typeName = "t_REAL", raw = "3.14", pretty = "3.14")
        val matrix = integer.copy(
            typeName = "t_MAT",
            raw = "[1, 2; 3, 4]",
            pretty = "[1 2]\n[3 4]",
            matrixRows = 2,
            matrixCols = 2,
            matrixCells = listOf("1", "2", "3", "4"),
        )
        val fraction = integer.copy(
            typeName = "t_FRAC",
            raw = "10/21",
            pretty = "10/21",
            tex = "\\frac{10}{21}",
        )
        assertNull(integer.formulaTex())
        assertNull(real.formulaTex())
        assertNull(matrix.formulaTex())
        assertEquals("\\frac{10}{21}", fraction.formulaTex())
        assertEquals("4", integer.displayText())
        assertEquals("10/21", fraction.displayText())
    }
}
