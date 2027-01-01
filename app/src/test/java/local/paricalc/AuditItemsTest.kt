package local.paricalc

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import local.paricalc.docs.InMemoryGpDocumentStore
import local.paricalc.examples.ExampleScript
import local.paricalc.examples.LocalizedText
import local.paricalc.i18n.Strings
import local.paricalc.pari.EvalResult
import local.paricalc.plot.PlotSelection
import local.paricalc.session.FileHistoryStore
import local.paricalc.session.HistoryJson
import local.paricalc.settings.AppSettings
import local.paricalc.settings.InMemorySettingsStore
import local.paricalc.settings.KeypadLabelMode
import local.paricalc.ui.keyboard.KeypadLabels
import local.paricalc.ui.keyboard.KeypadLayouts
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class AuditItemsTest {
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
    fun plotSelectionClampsAndLabelsMultiplePlots() {
        assertEquals(0, PlotSelection.clamp(-3, 2))
        assertEquals(1, PlotSelection.clamp(8, 2))
        assertEquals(0, PlotSelection.previous(0, 2))
        assertEquals(1, PlotSelection.next(0, 2))
        assertEquals("1 / 2", PlotSelection.label(0, 2))
        assertEquals("2 / 2", PlotSelection.label(1, 2))
        assertEquals("1 / 1", PlotSelection.label(4, 0))
    }

    @Test
    fun expandKeepsSelectedPlotIndexForMultiPlotCards() {
        val card = HistoryCard(
            id = 7,
            input = "ploth(x=-3,3,sin(x)); ploth(x=-3,3,cos(x))",
            result = EvalResult(
                ok = true,
                interrupted = false,
                historyIndex = 1,
                output = "",
                error = null,
                plotSvgs = listOf("<svg id='a'></svg>", "<svg id='b'></svg>"),
            ),
        )
        val viewModel = SessionViewModel(
            FakePariSession(),
            ioDispatcher = dispatcher,
            restoredHistory = listOf(card),
        )
        viewModel.expand(card, plotIndex = 1)
        assertEquals(7L, viewModel.state.value.expandedId)
        assertEquals(1, viewModel.state.value.expandedPlotIndex)
        viewModel.setExpandedPlotIndex(0)
        assertEquals(0, viewModel.state.value.expandedPlotIndex)
        viewModel.setExpandedPlotIndex(9)
        assertEquals(1, viewModel.state.value.expandedPlotIndex)
        viewModel.closeExpand()
        assertEquals(null, viewModel.state.value.expandedId)
        assertEquals(0, viewModel.state.value.expandedPlotIndex)
    }

    @Test
    fun persistSessionJsonRoundTripRestoresCardsWithoutReexecution() = runTest(dispatcher) {
        val svg = "<svg width='10' height='10'><polyline points='0,0 1,1'/></svg>"
        val original = HistoryCard(
            id = 3,
            input = "ploth(x=-1,1,x)",
            result = EvalResult(
                ok = true,
                interrupted = false,
                historyIndex = 4,
                output = "%4 = [-1, 1]",
                error = null,
                typeName = "t_VEC",
                raw = "[-1, 1]",
                pretty = "[-1, 1]",
                approx = "[-1.0, 1.0]",
                elapsedMs = 12.5,
                plotSvgs = listOf(svg, svg.replace("polyline", "line")),
                tex = "x",
            ),
        )
        val encoded = HistoryJson.encode(listOf(original))
        val decoded = HistoryJson.decode(encoded).single()
        assertEquals(original.id, decoded.id)
        assertEquals(original.input, decoded.input)
        assertEquals(original.result.raw, decoded.result.raw)
        assertEquals(original.result.pretty, decoded.result.pretty)
        assertEquals(original.result.approx, decoded.result.approx)
        assertEquals(original.result.tex, decoded.result.tex)
        assertEquals(original.result.plotSvgs, decoded.result.plotSvgs)
        assertEquals(original.result.typeTag(), decoded.result.typeTag())
        assertEquals(original.result.elapsedMs, decoded.result.elapsedMs, 0.0)
        assertEquals(original.result.ok, decoded.result.ok)
        assertFalse(decoded.fromRestoredSession)
        val restored = HistoryJson.decode(
            HistoryJson.encode(listOf(original.copy(fromRestoredSession = true))),
        ).single()
        assertTrue(restored.fromRestoredSession)

        val file = File.createTempFile("session-history", ".json")
        file.deleteOnExit()
        val store = FileHistoryStore(file)
        store.save(listOf(original))
        val loaded = store.load().single()
        assertEquals(original.result.plotSvgs, loaded.result.plotSvgs)
        store.save(emptyList())
        assertTrue(store.load().isEmpty())
        assertFalse(file.exists())
    }

    @Test
    fun restoredCardsInsertSavedValueInsteadOfStalePercentRef() = runTest(dispatcher) {
        val restored = HistoryCard(
            id = 2,
            input = "2+2",
            result = EvalResult(
                ok = true,
                interrupted = false,
                historyIndex = 8,
                output = "%8 = 4",
                error = null,
                raw = "4",
                pretty = "4",
            ),
            fromRestoredSession = true,
        )
        val session = FakePariSession()
        val viewModel = SessionViewModel(
            session,
            ioDispatcher = dispatcher,
            restoredHistory = listOf(restored),
        )
        advanceUntilIdle()
        val card = viewModel.state.value.history.single()
        assertTrue(card.fromRestoredSession)
        assertEquals("%8", card.ref)
        assertEquals("%1", viewModel.state.value.nextRef)
        assertEquals(0, session.evaluateCalls)

        viewModel.insertHistoryRef(card)
        assertEquals("4", viewModel.state.value.input.text)
        assertFalse(viewModel.state.value.input.text.contains("%8"))

        viewModel.evaluate("3*7")
        advanceUntilIdle()
        assertEquals("%1", viewModel.state.value.history.last().ref)
        assertEquals("%2", viewModel.state.value.nextRef)
        assertFalse(viewModel.state.value.history.last().fromRestoredSession)
    }

    @Test
    fun persistSessionToggleClearsOrWritesHistory() = runTest(dispatcher) {
        val persisted = mutableListOf<List<HistoryCard>>()
        val settings = InMemorySettingsStore(AppSettings(persistSession = true))
        val viewModel = SessionViewModel(
            FakePariSession(),
            settingsStore = settings,
            ioDispatcher = dispatcher,
            persistHistory = { persisted += it },
        )
        viewModel.evaluate("2+2")
        advanceUntilIdle()
        assertEquals(listOf("2+2"), persisted.last().map { it.input })

        viewModel.updateSettings { it.copy(persistSession = false) }
        assertTrue(persisted.last().isEmpty())

        viewModel.evaluate("3*7")
        advanceUntilIdle()
        assertEquals(2, viewModel.state.value.history.size)
        assertTrue(persisted.last().isEmpty())

        viewModel.updateSettings { it.copy(persistSession = true) }
        assertEquals(listOf("2+2", "3*7"), persisted.last().map { it.input })
    }

    @Test
    fun persistSessionOffIgnoresRestoredHistory() {
        val restored = HistoryCard(
            id = 1,
            input = "2+2",
            result = EvalResult(true, false, 1, "4", null, raw = "4"),
        )
        val viewModel = SessionViewModel(
            FakePariSession(),
            settingsStore = InMemorySettingsStore(AppSettings(persistSession = false)),
            ioDispatcher = dispatcher,
            restoredHistory = listOf(restored),
        )
        assertTrue(viewModel.state.value.history.isEmpty())
    }

    @Test
    fun documentDirtyStateTracksEditsAndSave() {
        val store = InMemoryGpDocumentStore()
        val viewModel = SessionViewModel(
            FakePariSession(),
            ioDispatcher = dispatcher,
            documentStore = store,
        )
        viewModel.newDocument()
        assertFalse(viewModel.state.value.documentDirty)
        viewModel.updateDocumentContent("2 + 2")
        assertTrue(viewModel.state.value.documentDirty)
        viewModel.saveDocument("work.gp")
        assertFalse(viewModel.state.value.documentDirty)
        assertEquals("work.gp", viewModel.state.value.currentDocName)
        viewModel.updateDocumentContent("3 + 3")
        assertTrue(viewModel.state.value.documentDirty)
        viewModel.openUserDocument("work.gp")
        assertEquals("2 + 2", viewModel.state.value.currentDocContent)
        assertFalse(viewModel.state.value.documentDirty)
    }

    @Test
    fun deleteDocumentRemovesSavedFileAndResetsCurrentEditor() {
        val store = InMemoryGpDocumentStore()
        val viewModel = SessionViewModel(
            FakePariSession(),
            ioDispatcher = dispatcher,
            documentStore = store,
        )
        viewModel.newDocument()
        viewModel.updateDocumentContent("plot(x=0,1,x)")
        viewModel.saveDocument("keep.gp")
        viewModel.newDocument()
        viewModel.updateDocumentContent("sin(x)")
        viewModel.saveDocument("drop.gp")
        assertEquals(listOf("drop.gp", "keep.gp"), viewModel.state.value.userDocuments.map { it.name })

        viewModel.deleteDocument("drop.gp")
        assertEquals(listOf("keep.gp"), viewModel.state.value.userDocuments.map { it.name })
        assertEquals("untitled.gp", viewModel.state.value.currentDocName)
        assertEquals("", viewModel.state.value.currentDocContent)
        assertFalse(viewModel.state.value.documentDirty)

        viewModel.openUserDocument("keep.gp")
        viewModel.deleteDocument("keep.gp")
        assertTrue(viewModel.state.value.userDocuments.isEmpty())
        assertEquals("untitled.gp", viewModel.state.value.currentDocName)
    }

    @Test
    fun bundledExampleLoadResetsDirtyBaseline() {
        val viewModel = SessionViewModel(
            FakePariSession(),
            ioDispatcher = dispatcher,
            readAsset = { path -> if (path.endsWith("demo.gp")) "1 + 1" else "" },
        )
        viewModel.newDocument()
        viewModel.updateDocumentContent("draft")
        assertTrue(viewModel.state.value.documentDirty)
        viewModel.openBundledScript(
            ExampleScript(
                file = "demo.gp",
                title = LocalizedText(zh = "示例", en = "Demo", fr = "Démo"),
                level = "basic",
            ),
        )
        assertEquals("1 + 1", viewModel.state.value.currentDocContent)
        assertFalse(viewModel.state.value.documentDirty)
        viewModel.updateDocumentContent("1 + 2")
        assertTrue(viewModel.state.value.documentDirty)
    }

    @Test
    fun keypadContentDescriptionsCoverSymbolKeys() {
        val en = Strings.of("en")
        val zh = Strings.of("zh-CN")
        val fr = Strings.of("fr")
        val sqrt = KeypadLayouts.functionPages.getValue("basic").first { it.id == "b1" }
        val square = KeypadLayouts.functionPages.getValue("basic").first { it.id == "b2" }
        val pi = KeypadLayouts.functionPages.getValue("basic").first { it.id == "b3" }
        val abs = KeypadLayouts.rows("basic").flatten().first { it.insert == "abs(" }
        val multiply = KeypadLayouts.rows("basic").flatten().first { it.insert == "*" }
        val divide = KeypadLayouts.rows("basic").flatten().first { it.insert == "/" }
        val backspace = KeypadLayouts.fixedRow.first { it.insert == "__BACK__" }
        val evaluate = KeypadLayouts.rows("basic").flatten().first { it.insert == "__EVAL__" }
        val abc = KeypadLayouts.rows("basic").flatten().first { it.insert == "__ABC__" }
        val power = KeypadLayouts.fixedRow.first { it.insert == "^" }

        assertEquals("Square root", KeypadLabels.contentDescription(sqrt, en, "%1"))
        assertEquals("Square", KeypadLabels.contentDescription(square, en, "%1"))
        assertEquals("Power", KeypadLabels.contentDescription(power, en, "%1"))
        assertEquals("Pi", KeypadLabels.contentDescription(pi, en, "%1"))
        assertEquals("Absolute value", KeypadLabels.contentDescription(abs, en, "%1"))
        assertEquals("Multiply", KeypadLabels.contentDescription(multiply, en, "%1"))
        assertEquals("Divide", KeypadLabels.contentDescription(divide, en, "%1"))
        assertEquals("Backspace", KeypadLabels.contentDescription(backspace, en, "%1"))
        assertEquals("Evaluate", KeypadLabels.contentDescription(evaluate, en, "%1"))
        assertEquals("System keyboard", KeypadLabels.contentDescription(abc, en, "%1"))
        assertEquals("平方根", KeypadLabels.contentDescription(sqrt, zh, "%1"))
        assertEquals("Racine carrée", KeypadLabels.contentDescription(sqrt, fr, "%1"))
        assertEquals("%4", KeypadLabels.contentDescription(KeypadLayouts.fixedRow.first { it.id == "k03" }, en, "%4"))

        val keys = listOf("basic", "fx", "nt", "algebra", "matrix", "plot").flatMap { KeypadLayouts.rows(it).flatten() }
        keys.forEach { key ->
            val description = KeypadLabels.contentDescription(key, en, "%1", KeypadLabelMode.SYMBOLS)
            assertTrue("${key.id} needs a spoken description", description.isNotBlank())
        }
        assertEquals("Backspace", KeypadLabels.alphaContentDescription("⌫", en))
        assertTrue(en.docsDeleteConfirm.isNotBlank())
        assertTrue(zh.docsUnsavedMessage.isNotBlank())
        assertTrue(fr.docsDiscard.isNotBlank())
    }
}
