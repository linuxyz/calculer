package local.paricalc

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import local.paricalc.pari.EvalResult
import local.paricalc.pari.PariSession
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PariViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun evaluateAppendsHistoryAndClearsInput() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = PariViewModel(session, dispatcher)
        viewModel.onInputChange("2 + 2")
        viewModel.evaluate()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("", state.input)
        assertFalse(state.running)
        assertEquals(1, state.history.size)
        assertEquals("2 + 2", state.history[0].input)
        assertEquals("%1 = 4", state.history[0].result.displayText())
    }

    @Test
    fun evaluateRecordsErrorsWithoutCrashing() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = PariViewModel(session, dispatcher)
        viewModel.onInputChange("1/0")
        viewModel.evaluate()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.history.size)
        assertFalse(state.history[0].result.ok)
        assertTrue(state.status.contains("division by zero") || state.history[0].result.displayText().contains("division by zero"))
    }

    @Test
    fun resetClearsHistory() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = PariViewModel(session, dispatcher)
        viewModel.onInputChange("3*7")
        viewModel.evaluate()
        advanceUntilIdle()
        viewModel.reset()
        advanceUntilIdle()

        assertTrue(session.resetCalled)
        assertTrue(viewModel.state.value.history.isEmpty())
        assertEquals("Session reset", viewModel.state.value.status)
    }

    @Test
    fun emptyInputIsIgnored() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = PariViewModel(session, dispatcher)
        viewModel.onInputChange("   ")
        viewModel.evaluate()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.history.isEmpty())
        assertEquals(0, session.evaluateCalls)
    }
}

private class FakePariSession : PariSession {
    var evaluateCalls = 0
    var resetCalled = false
    private var history = 0L

    override fun version(): String = "PARI/GP 2.19.1"

    override fun evaluate(expr: String): EvalResult {
        evaluateCalls += 1
        return if (expr.contains("/0") || expr == "1/0") {
            EvalResult(
                ok = false,
                interrupted = false,
                historyIndex = history,
                output = "",
                error = "division by zero",
            )
        } else {
            history += 1
            val value = when (expr.replace(" ", "")) {
                "2+2" -> "4"
                "3*7" -> "21"
                else -> expr
            }
            EvalResult(
                ok = true,
                interrupted = false,
                historyIndex = history,
                output = "%$history = $value",
                error = null,
            )
        }
    }

    override fun interrupt() = Unit

    override fun reset() {
        resetCalled = true
        history = 0
    }
}
