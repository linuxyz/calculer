package local.paricalc

import androidx.test.ext.junit.runners.AndroidJUnit4
import local.paricalc.pari.PariEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PariEngineInstrumentedTest {
    private lateinit var engine: PariEngine

    @Before
    fun setUp() {
        engine = PariEngine()
        engine.reset()
    }

    @Test
    fun loadsPari2191() {
        val version = engine.version()
        assertTrue("expected PARI 2.19.1, got $version", version.contains("2.19.1") || version.contains("2.19"))
    }

    @Test
    fun evaluatesBasicArithmetic() {
        val result = engine.evaluate("2 + 2")
        assertTrue(result.ok)
        assertTrue(result.output.contains("4"))
        assertTrue(result.tex.isNullOrBlank())
    }

    @Test
    fun latexEligibilityMatchesPariTypes() {
        val integer = engine.evaluate("2+2")
        assertTrue(integer.tex.isNullOrBlank())
        val real = engine.evaluate("Pi")
        assertTrue(real.tex.isNullOrBlank())
        val matrix = engine.evaluate("factor(2^64 + 1)")
        assertTrue(matrix.tex.isNullOrBlank())
        val fraction = engine.evaluate("1/3 + 1/7")
        assertTrue(fraction.tex!!.contains("\\frac{10}{21}"))
        val polynomial = engine.evaluate("(x+1)^4")
        assertTrue(polynomial.tex!!.contains("x^4"))
        val series = engine.evaluate("sin(x) + O(x^7)")
        assertTrue(series.tex!!.contains("O(x^7)"))
        val rational = engine.evaluate("(x+1)^4/(x^2-1)")
        assertTrue(rational.tex!!.contains("\\frac{"))
        assertTrue(local.paricalc.math.TexParser.canParse(fraction.tex!!))
        assertTrue(local.paricalc.math.TexParser.canParse(polynomial.tex!!))
        assertTrue(local.paricalc.math.TexParser.canParse(series.tex!!))
        assertTrue(local.paricalc.math.TexParser.canParse(rational.tex!!))
    }

    @Test
    fun evaluatesNumberTheory() {
        val result = engine.evaluate("factor(2^64 + 1)")
        assertTrue(result.ok)
        assertTrue(result.output.contains("274177"))
        assertTrue(result.output.contains("67280421310721"))
    }

    @Test
    fun recordsHistory() {
        engine.evaluate("2 + 2")
        val result = engine.evaluate("%1 + 1")
        assertTrue(result.ok)
        assertTrue(result.output.contains("5"))
    }

    @Test
    fun plothProducesSvgCurve() {
        val result = engine.evaluate("ploth(x=-3,3,sin(x)/x)")
        assertTrue(result.ok)
        assertTrue(result.hasPlot())
        val svg = result.plotSvgs.first()
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("</svg>"))
        assertTrue(svg.contains("<polyline") || svg.contains("<line"))
        assertTrue(local.paricalc.plot.SvgPlotParser.isValidPlotSvg(svg))
        assertTrue(local.paricalc.plot.SvgPlotParser.parse(svg)!!.hasCurve)
    }

    @Test
    fun twoPlothCallsKeepBothSvgPlots() {
        val result = engine.evaluate("ploth(x=-3,3,sin(x)); ploth(x=-3,3,cos(x))")
        assertTrue(result.ok)
        assertTrue("Expected two SVG plots, got ${result.plotSvgs.size}", result.plotSvgs.size >= 2)
        result.plotSvgs.take(2).forEach { svg ->
            assertTrue(local.paricalc.plot.SvgPlotParser.isValidPlotSvg(svg))
        }
    }

    @Test
    fun recoversFromDivisionByZero() {
        val error = engine.evaluate("1/0")
        assertFalse(error.ok)
        assertTrue(!error.error.isNullOrBlank())
        val recovered = engine.evaluate("3*7")
        assertTrue(recovered.ok)
        assertTrue(recovered.output.contains("21"))
        assertTrue(error.historyIndex == recovered.historyIndex - 1)
        assertEquals(recovered.historyIndex, engine.historyIndex())
    }

    @Test
    fun interruptsLongLoopAndKeepsEvaluating() {
        val stopper = Thread {
            Thread.sleep(200)
            engine.interrupt()
        }
        stopper.start()
        val loop = engine.evaluate("while(1,)")
        stopper.join()
        assertTrue(loop.interrupted || !loop.ok)
        val recovered = engine.evaluate("2+2")
        assertTrue(recovered.ok)
        assertTrue(recovered.output.contains("4"))
    }
}
