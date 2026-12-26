package local.paricalc

import local.paricalc.pari.MathOutput
import org.junit.Assert.assertEquals
import org.junit.Test

class MathOutputTest {
    @Test
    fun displayMapsCommonMathTokensWithoutChangingPlainNumbers() {
        assertEquals("4", MathOutput.forDisplay("4"))
        assertEquals("π", MathOutput.forDisplay("Pi"))
        assertEquals("∞", MathOutput.forDisplay("oo"))
        assertEquals("1×2", MathOutput.forDisplay("1*2"))
        assertEquals("3−1", MathOutput.forDisplay("3-1"))
        assertEquals("a≤b", MathOutput.forDisplay("a<=b"))
    }
}
