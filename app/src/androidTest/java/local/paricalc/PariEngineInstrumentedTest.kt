package local.paricalc

import androidx.test.ext.junit.runners.AndroidJUnit4
import local.paricalc.pari.PariEngine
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
    fun recoversFromDivisionByZero() {
        val error = engine.evaluate("1/0")
        assertFalse(error.ok)
        assertTrue(!error.error.isNullOrBlank())
        val recovered = engine.evaluate("3*7")
        assertTrue(recovered.ok)
        assertTrue(recovered.output.contains("21"))
    }
}
