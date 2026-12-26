package local.paricalc

import local.paricalc.pari.EvalResult
import org.junit.Assert.assertEquals
import org.junit.Test

class EvalResultFormatTest {
    @Test
    fun successUsesTrimmedOutput() {
        val result = EvalResult(
            ok = true,
            interrupted = false,
            historyIndex = 1,
            output = "%1 = 4\n",
            error = null,
            raw = "4",
        )
        assertEquals("4", result.displayText())
    }

    @Test
    fun errorUsesMessage() {
        val result = EvalResult(
            ok = false,
            interrupted = false,
            historyIndex = 1,
            output = "",
            error = "  ***   at top-level: 1/0\n  *** _/_: impossible inverse in dvmdii: 0.",
        )
        assertEquals(
            "  ***   at top-level: 1/0\n  *** _/_: impossible inverse in dvmdii: 0.",
            result.displayText(),
        )
    }

    @Test
    fun interruptHasFallbackText() {
        val result = EvalResult(
            ok = false,
            interrupted = true,
            historyIndex = 0,
            output = "",
            error = null,
        )
        assertEquals("Interrupted", result.displayText())
    }
}
