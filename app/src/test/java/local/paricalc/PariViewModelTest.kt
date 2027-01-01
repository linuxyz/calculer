package local.paricalc

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import local.paricalc.pari.EvalResult
import local.paricalc.pari.PariSession
import local.paricalc.help.ParameterHints
import local.paricalc.KeypadTab
import local.paricalc.settings.AngleUnit
import local.paricalc.settings.AppSettings
import local.paricalc.settings.InMemorySettingsStore
import local.paricalc.settings.KeypadLabelMode
import local.paricalc.settings.StoredUserMode
import local.paricalc.settings.ThemeMode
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
        val viewModel = SessionViewModel(session, ioDispatcher = dispatcher)
        viewModel.onInputChange("2 + 2")
        viewModel.evaluate()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("", state.input.text)
        assertFalse(state.running)
        assertEquals(1, state.history.size)
        assertEquals("2 + 2", state.history[0].input)
        assertEquals("%1", state.history[0].ref)
        assertEquals("4", state.history[0].result.displayText())
        assertEquals("%2", state.nextRef)
    }

    @Test
    fun evaluateRecordsErrorsWithoutCrashing() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = SessionViewModel(session, ioDispatcher = dispatcher)
        viewModel.onInputChange("1/0")
        viewModel.evaluate()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.history.size)
        assertFalse(state.history[0].result.ok)
        assertEquals("1/0", state.input.text)
        assertTrue(state.status.contains("division by zero") || state.history[0].result.displayText().contains("division by zero"))
        assertEquals("%1", state.nextRef)
    }

    @Test
    fun failedEvaluationPreservesInputTextAndCursor() = runTest(dispatcher) {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        viewModel.onInputValueChange(TextFieldValue("1/0", TextRange(1)))
        viewModel.evaluate()
        advanceUntilIdle()

        val failed = viewModel.state.value
        assertEquals("1/0", failed.input.text)
        assertEquals(1, failed.input.selection.start)
        assertEquals(1, failed.input.selection.end)
        assertEquals("%1", failed.nextRef)
        assertEquals(1, failed.history.size)
        assertFalse(failed.history[0].result.ok)

        viewModel.onInputChange("2 + 2")
        viewModel.evaluate()
        advanceUntilIdle()

        val succeeded = viewModel.state.value
        assertEquals("", succeeded.input.text)
        assertEquals("%2", succeeded.nextRef)
        assertEquals("%1", succeeded.history.last().ref)
    }

    @Test
    fun nextRefFollowsPariHistoryAfterInitGpAndErrors() = runTest(dispatcher) {
        val settings = InMemorySettingsStore(AppSettings(loadInitGp = true, initGp = "2+2"))
        val viewModel = SessionViewModel(FakePariSession(), settingsStore = settings, ioDispatcher = dispatcher)
        advanceUntilIdle()
        assertEquals("%2", viewModel.state.value.nextRef)
        assertTrue(viewModel.state.value.history.isEmpty())

        viewModel.onInputChange("1/0")
        viewModel.evaluate()
        advanceUntilIdle()
        assertEquals("%2", viewModel.state.value.nextRef)
        assertEquals("1/0", viewModel.state.value.input.text)

        viewModel.onInputChange("3*7")
        viewModel.evaluate()
        advanceUntilIdle()
        assertEquals("%2", viewModel.state.value.history.last().ref)
        assertEquals("%3", viewModel.state.value.nextRef)
        assertEquals("", viewModel.state.value.input.text)
    }

    @Test
    fun startupRunsInitGpOnlyAfterDataDirIsReady() = runTest(dispatcher) {
        val session = FakePariSession()
        val settings = InMemorySettingsStore(
            AppSettings(loadInitGp = true, initGp = "ellinit(\"11a1\")"),
        )
        val viewModel = SessionViewModel(
            session,
            settingsStore = settings,
            ioDispatcher = dispatcher,
            deferEngineStart = true,
        )
        advanceUntilIdle()
        assertEquals(0, session.evaluateCalls)
        assertTrue(session.calls.none { it.startsWith("evaluate:") })

        session.setDataDir("/data/pari")
        viewModel.startEngine()
        viewModel.startEngine()
        advanceUntilIdle()

        assertEquals(
            listOf("setDataDir:/data/pari", "evaluate:ellinit(\"11a1\")"),
            session.calls.filter { it.startsWith("setDataDir:") || it.startsWith("evaluate:") },
        )
        assertEquals(1, session.evaluateCalls)
        assertEquals("%2", viewModel.state.value.nextRef)
    }

    @Test
    fun deletingCardAndClearingHistoryKeepPariNextRef() = runTest(dispatcher) {
        val persisted = mutableListOf<List<HistoryCard>>()
        val viewModel = SessionViewModel(
            FakePariSession(),
            ioDispatcher = dispatcher,
            persistHistory = { persisted += it },
        )
        viewModel.evaluate("2+2")
        advanceUntilIdle()
        viewModel.evaluate("3*7")
        advanceUntilIdle()
        viewModel.evaluate("1/0")
        advanceUntilIdle()

        val first = viewModel.state.value.history.first()
        val error = viewModel.state.value.history.last()
        assertEquals("%3", viewModel.state.value.nextRef)

        viewModel.deleteHistoryCard(first)
        val afterDelete = viewModel.state.value
        assertEquals(listOf("3*7", "1/0"), afterDelete.history.map { it.input })
        assertEquals("%2", afterDelete.history.first().ref)
        assertEquals("%3", afterDelete.nextRef)
        assertEquals(listOf("3*7", "1/0"), persisted.last().map { it.input })

        viewModel.expand(error)
        viewModel.deleteHistoryCard(error)
        assertEquals(null, viewModel.state.value.expandedId)
        assertEquals(listOf("3*7"), viewModel.state.value.history.map { it.input })
        assertEquals("%3", viewModel.state.value.nextRef)

        viewModel.clearHistory()
        val cleared = viewModel.state.value
        assertTrue(cleared.history.isEmpty())
        assertEquals("%3", cleared.nextRef)
        assertTrue(persisted.last().isEmpty())

        viewModel.evaluate("2+2")
        advanceUntilIdle()
        assertEquals("%3", viewModel.state.value.history.single().ref)
        assertEquals("%4", viewModel.state.value.nextRef)
    }

    @Test
    fun repeatedErrorsHaveSeparateCardIdsAndNoGpReference() = runTest(dispatcher) {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        for (expression in listOf("2+2", "1/0", "1/0")) {
            viewModel.evaluate(expression)
            advanceUntilIdle()
        }

        val state = viewModel.state.value
        assertEquals(3, state.history.map { it.id }.toSet().size)
        assertEquals(listOf("%1", null, null), state.history.map { it.ref })
        assertEquals("%1", state.latestRef)
        assertEquals("%2", state.nextRef)
    }

    @Test
    fun resetClearsHistory() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = SessionViewModel(session, ioDispatcher = dispatcher)
        viewModel.onInputChange("3*7")
        viewModel.evaluate()
        advanceUntilIdle()
        viewModel.reset()
        advanceUntilIdle()

        assertTrue(session.resetCalled)
        assertTrue(viewModel.state.value.history.isEmpty())
        assertEquals("Session reset", viewModel.state.value.status)
        assertEquals("%1", viewModel.state.value.nextRef)
    }

    @Test
    fun emptyInputIsIgnored() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = SessionViewModel(session, ioDispatcher = dispatcher)
        viewModel.onInputChange("   ")
        viewModel.evaluate()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.history.isEmpty())
        assertEquals(0, session.evaluateCalls)
    }

    @Test
    fun modeSwitchKeepsHistory() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = SessionViewModel(session, ioDispatcher = dispatcher)
        viewModel.onInputChange("2+2")
        viewModel.evaluate()
        advanceUntilIdle()
        viewModel.toggleMode()
        assertEquals(UserMode.PRO, viewModel.state.value.userMode)
        assertEquals(1, viewModel.state.value.history.size)
        assertEquals("%1", viewModel.state.value.history[0].ref)
    }

    @Test
    fun settingsPersistThemeAndPrecision() {
        val store = InMemorySettingsStore()
        val viewModel = SessionViewModel(FakePariSession(), settingsStore = store, ioDispatcher = dispatcher)
        viewModel.setTheme(ThemeMode.LIGHT)
        viewModel.updateSettings { it.copy(precision = 100, language = "en") }
        assertEquals(ThemeMode.LIGHT, store.load().theme)
        assertEquals(100, store.load().precision)
        assertEquals("en", store.load().language)
        assertEquals(AppSettings(theme = ThemeMode.LIGHT, language = "en", precision = 100), store.load())
    }

    @Test
    fun degreeModeDoesNotWrapInverseFunctionNameAsSine() = runTest(dispatcher) {
        val settings = InMemorySettingsStore(AppSettings(angleUnit = AngleUnit.DEG))
        val session = FakePariSession()
        val viewModel = SessionViewModel(session, settingsStore = settings, ioDispatcher = dispatcher)

        viewModel.evaluate("asin(1)")
        advanceUntilIdle()

        assertEquals("((asin(1))*180/Pi)", session.lastExpression)

        viewModel.evaluate("sin(30)")
        advanceUntilIdle()

        assertEquals("sin((Pi/180)*(30))", session.lastExpression)
    }

    @Test
    fun changingPariStackClearsHistoryAfterSessionReset() = runTest(dispatcher) {
        val persisted = mutableListOf<List<HistoryCard>>()
        val session = FakePariSession()
        val viewModel = SessionViewModel(
            session,
            ioDispatcher = dispatcher,
            persistHistory = { persisted += it },
        )
        viewModel.evaluate("2+2")
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.history.size)

        viewModel.updateSettings { it.copy(parisizeMaxMb = 512) }
        advanceUntilIdle()

        assertTrue(session.resetCalled)
        assertTrue(viewModel.state.value.history.isEmpty())
        assertEquals("Session reset", viewModel.state.value.status)
        assertTrue(persisted.last().isEmpty())
    }

    @Test
    fun systemLanguageFollowsDeviceLocaleUntilOverridden() {
        val viewModel = SessionViewModel(
            FakePariSession(),
            ioDispatcher = dispatcher,
            systemLocaleTag = "en-US",
        )
        assertEquals("system", viewModel.state.value.settings.language)
        assertEquals("en", viewModel.state.value.resolvedLanguage)
        assertEquals("Calculator", viewModel.state.value.strings.modeCalc)

        viewModel.setSystemLocale("zh-CN")
        assertEquals("zh-CN", viewModel.state.value.resolvedLanguage)
        assertEquals("计算器", viewModel.state.value.strings.modeCalc)

        viewModel.updateSettings { it.copy(language = "fr") }
        viewModel.setSystemLocale("en-US")
        assertEquals("fr", viewModel.state.value.resolvedLanguage)

        viewModel.updateSettings { it.copy(language = "system") }
        assertEquals("en", viewModel.state.value.resolvedLanguage)
    }

    @Test
    fun categoryTabExitClearsAbcMode() {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        viewModel.insertToken("__ABC__")
        assertTrue(viewModel.state.value.alphaKeyboard)
        viewModel.exitAlphaKeyboard()
        viewModel.setKeypadTab(KeypadTab.PLOT)
        assertFalse(viewModel.state.value.alphaKeyboard)
        assertEquals(KeypadTab.PLOT, viewModel.state.value.keypadTab)
    }

    @Test
    fun freshSessionDefaultsToBasicKeypad() {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        assertEquals(KeypadTab.BASIC, viewModel.state.value.keypadTab)
        assertFalse(viewModel.state.value.keyboardCollapsed)
    }

    @Test
    fun collapsingKeyboardClearsAbcMode() {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        viewModel.insertToken("__ABC__")
        assertTrue(viewModel.state.value.alphaKeyboard)
        viewModel.setKeyboardCollapsed(true)
        assertTrue(viewModel.state.value.keyboardCollapsed)
        assertFalse(viewModel.state.value.alphaKeyboard)
        viewModel.setKeyboardCollapsed(false)
        assertFalse(viewModel.state.value.keyboardCollapsed)
        assertTrue(viewModel.state.value.keyboardForcedVisible)
    }

    @Test
    fun loadHistoryInputRestoresScriptAndClosesViewer() = runTest(dispatcher) {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        val script = "a = 2;\nb = 3;\na + b"
        viewModel.evaluate(script)
        advanceUntilIdle()
        val card = viewModel.state.value.history.single()
        viewModel.expand(card)
        viewModel.loadHistoryInput(card)
        assertEquals(script, viewModel.state.value.input.text)
        assertEquals(null, viewModel.state.value.expandedId)
        assertFalse(viewModel.state.value.keyboardCollapsed)
    }

    @Test
    fun stackedHeaderForMultilineAndLongInput() {
        val shortCard = HistoryCard(1, "2 + 2", EvalResult(true, false, 1, "4", null, pretty = "4", raw = "4"))
        val longCard = HistoryCard(2, "factor(2^64 + 1) + eulerphi(97) + nextprime(100)", EvalResult(true, false, 2, "1", null))
        val multiCard = HistoryCard(3, "a = 1;\nb = 2;\na + b", EvalResult(true, false, 3, "3", null))
        assertFalse(shortCard.prefersStackedInputHeader())
        assertTrue(longCard.prefersStackedInputHeader())
        assertTrue(multiCard.prefersStackedInputHeader())
        assertEquals(3, multiCard.inputLineCount())
    }

    @Test
    fun settingsPersistKeypadLabelsAndUserMode() {
        val store = InMemorySettingsStore()
        val viewModel = SessionViewModel(FakePariSession(), settingsStore = store, ioDispatcher = dispatcher)
        viewModel.updateSettings { it.copy(keypadLabels = KeypadLabelMode.FUNCTIONS) }
        viewModel.setUserMode(UserMode.PRO)
        assertEquals(KeypadLabelMode.FUNCTIONS, store.load().keypadLabels)
        assertEquals(StoredUserMode.PRO, store.load().userMode)
        assertEquals(UserMode.PRO, viewModel.state.value.userMode)
        val restored = SessionViewModel(FakePariSession(), settingsStore = store, ioDispatcher = dispatcher)
        assertEquals(KeypadLabelMode.FUNCTIONS, restored.state.value.settings.keypadLabels)
        assertEquals(UserMode.PRO, restored.state.value.userMode)
    }

    @Test
    fun parameterHintTracksCursorInsidePlotCall() {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        viewModel.onInputChange("ploth(")
        val hint = viewModel.state.value.parameterHint
        assertEquals("ploth", hint!!.functionName)
        assertEquals(0, hint.activeIndex)
        viewModel.onInputChange("ploth(x=-3, 3, ")
        assertEquals(2, viewModel.state.value.parameterHint!!.activeIndex)
        viewModel.onInputChange("ploth(x=-3,3,sin(x))")
        assertEquals(null, viewModel.state.value.parameterHint)
        assertEquals("ploth", ParameterHints.hintAt("ploth(x=-3,3,", 13)!!.functionName)
    }

    @Test
    fun autoPairInsertsClosingParen() {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        viewModel.insertToken("factor(")
        assertEquals("factor()", viewModel.state.value.input.text)
        assertEquals(7, viewModel.state.value.input.selection.start)
    }

    @Test
    fun evaluateIgnoresDoubleSubmitWhileRunning() = runTest(dispatcher) {
        val session = FakePariSession()
        val viewModel = SessionViewModel(session, ioDispatcher = dispatcher)
        viewModel.onInputChange("2 + 2")
        viewModel.evaluate()
        viewModel.evaluate()
        advanceUntilIdle()
        assertEquals(1, session.evaluateCalls)
        assertEquals(1, viewModel.state.value.history.size)
    }

    @Test
    fun externalDocumentFailuresKeepDraftAndDoNotUpdateRecents() = runTest(dispatcher) {
        val viewModel = SessionViewModel(
            FakePariSession(),
            ioDispatcher = dispatcher,
            documentDispatcher = dispatcher,
        )
        viewModel.newDocument()
        viewModel.updateDocumentContent("2 + 2")

        viewModel.openExternalDocument("content://example/unreadable") { error("Read denied") }
        advanceUntilIdle()
        assertEquals(DocumentError.OPEN, viewModel.state.value.documentError)
        assertEquals("2 + 2", viewModel.state.value.currentDocContent)

        viewModel.saveExternalDocument("content://example/unwritable") { _, _ -> error("Write denied") }
        advanceUntilIdle()
        val failed = viewModel.state.value
        assertEquals(DocumentError.SAVE, failed.documentError)
        assertEquals("2 + 2", failed.currentDocContent)
        assertEquals(null, failed.currentDocUri)
        assertTrue(failed.recentDocuments.isEmpty())

        viewModel.saveExternalDocument("content://example/writable") { _, content ->
            assertEquals("2 + 2", content)
            "work.gp"
        }
        advanceUntilIdle()
        val saved = viewModel.state.value
        assertFalse(saved.documentBusy)
        assertEquals(null, saved.documentError)
        assertEquals("content://example/writable", saved.currentDocUri)
        assertEquals("work.gp", saved.recentDocuments.single().name)
    }

    @Test
    fun documentManagerSavesAndInserts() {
        val viewModel = SessionViewModel(FakePariSession(), ioDispatcher = dispatcher)
        viewModel.newDocument()
        viewModel.updateDocumentContent("2 + 2")
        viewModel.saveDocument("work.gp")
        assertEquals("work.gp", viewModel.state.value.currentDocName)
        assertEquals(1, viewModel.state.value.userDocuments.size)
        viewModel.insertDocumentIntoInput()
        assertEquals("2 + 2", viewModel.state.value.input.text)
        assertFalse(viewModel.state.value.docsOpen)
    }
}

internal class FakePariSession : PariSession {
    var evaluateCalls = 0
    var resetCalled = false
    private var history = 0L
    var precisionValue = 38
    var lastExpression = ""
    var installedDataDir: String? = null
    val calls = mutableListOf<String>()
    private var parisizeMaxMb = 256

    override fun version(): String = "PARI/GP 2.19.1"

    override fun evaluate(expr: String): EvalResult {
        evaluateCalls += 1
        lastExpression = expr
        calls += "evaluate:$expr"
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
                typeName = "t_INT",
                raw = value,
                pretty = value,
                approx = value,
            )
        }
    }

    override fun interrupt() = Unit

    override fun reset() {
        resetCalled = true
        history = 0
    }

    override fun setPrecision(digits: Int) {
        precisionValue = digits
    }

    override fun precision(): Int = precisionValue

    override fun setParisizeMax(bytes: Long) {
        val next = (bytes / (1024L * 1024L)).toInt()
        if (next != parisizeMaxMb) {
            parisizeMaxMb = next
            reset()
        }
    }

    override fun setDataDir(path: String) {
        installedDataDir = path
        calls += "setDataDir:$path"
    }

    override fun historyIndex(): Long = history
}
