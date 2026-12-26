package local.paricalc

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import local.paricalc.docs.GpDocument
import local.paricalc.docs.GpDocumentStore
import local.paricalc.docs.InMemoryGpDocumentStore
import local.paricalc.examples.ExamplePack
import local.paricalc.examples.ExampleScript
import local.paricalc.examples.GpExample
import local.paricalc.help.FunctionDetector
import local.paricalc.i18n.Strings
import local.paricalc.i18n.UiStrings
import local.paricalc.pari.EvalResult
import local.paricalc.pari.PariEngine
import local.paricalc.pari.PariSession
import local.paricalc.settings.AngleUnit
import local.paricalc.settings.AppSettings
import local.paricalc.settings.InMemorySettingsStore
import local.paricalc.settings.SettingsStore
import local.paricalc.settings.ThemeMode

data class HistoryCard(
    val id: Long,
    val input: String,
    val result: EvalResult,
) {
    val ref: String get() = "%${id}"
}

enum class UserMode { BASIC, PRO }

enum class KeypadTab { BASIC, NT, ALGEBRA, MATRIX }

data class SessionUiState(
    val input: TextFieldValue = TextFieldValue(""),
    val running: Boolean = false,
    val version: String = "",
    val history: List<HistoryCard> = emptyList(),
    val status: String = "",
    val userMode: UserMode = UserMode.BASIC,
    val exactMode: Boolean = true,
    val keypadTab: KeypadTab = KeypadTab.NT,
    val alphaKeyboard: Boolean = false,
    val settingsOpen: Boolean = false,
    val helpOpen: Boolean = false,
    val helpQuery: String = "",
    val helpCategory: String = "all",
    val expandedId: Long? = null,
    val settings: AppSettings = AppSettings(),
    val precision: Int = 38,
    val contextFunction: String? = null,
    val examples: ExamplePack? = null,
    val docsOpen: Boolean = false,
    val userDocuments: List<GpDocument> = emptyList(),
    val currentDocName: String = "untitled.gp",
    val currentDocContent: String = "",
    val currentDocBundled: Boolean = false,
    val keyboardCollapsed: Boolean = false,
    val keyboardDockRight: Boolean = true,
    val keyboardForcedVisible: Boolean = false,
) {
    val latest: HistoryCard? get() = history.lastOrNull()
    val nextRef: String get() = "%${(latest?.id ?: 0L) + 1L}"
    val strings: UiStrings get() = Strings.of(settings.language)
}

class SessionViewModel(
    private val session: PariSession,
    private val settingsStore: SettingsStore = InMemorySettingsStore(),
    examples: ExamplePack? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val persistHistory: ((List<HistoryCard>) -> Unit)? = null,
    restoredHistory: List<HistoryCard> = emptyList(),
    private val documentStore: GpDocumentStore = InMemoryGpDocumentStore(),
    private val readAsset: (String) -> String = { "" },
) : ViewModel() {
    private val knownFunctions = examples?.knownFunctions().orEmpty()
    private val _state = MutableStateFlow(
        SessionUiState(
            version = session.version(),
            history = restoredHistory,
            settings = settingsStore.load(),
            precision = settingsStore.load().precision,
            examples = examples,
            userDocuments = documentStore.listUserDocuments(),
        ),
    )
    val state: StateFlow<SessionUiState> = _state.asStateFlow()

    init {
        applyEngineSettings(_state.value.settings)
        maybeLoadStartup(_state.value.settings)
    }

    fun onInputChange(value: String) {
        onInputValueChange(TextFieldValue(value, TextRange(value.length)))
    }

    fun onInputValueChange(value: TextFieldValue) {
        _state.update {
            it.copy(
                input = value,
                contextFunction = FunctionDetector.functionAt(value.text, value.selection.start, knownFunctions.ifEmpty { fallbackFunctions() }),
            )
        }
    }

    fun insertToken(token: String) {
        when (token) {
            "__CLEAR__" -> onInputChange("")
            "__BACK__" -> backspace()
            "__ANS__" -> insertAtCursor(_state.value.latest?.ref ?: "%")
            "__ABC__" -> _state.update { it.copy(alphaKeyboard = !it.alphaKeyboard) }
            "__EVAL__" -> evaluate()
            "__EVAL_FLOAT__" -> {
                _state.update { it.copy(exactMode = false) }
                evaluate()
            }
            else -> insertAtCursor(token)
        }
    }

    fun evaluate(expression: String? = null) {
        val expr = (expression ?: _state.value.input.text).trim()
        if (expr.isEmpty() || _state.value.running) {
            return
        }
        val prepared = prepareExpression(expr)
        _state.update { it.copy(running = true, status = it.strings.evaluating) }
        viewModelScope.launch(ioDispatcher) {
            val lines = prepared.split('\n').map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("\\\\") }
            var last: EvalResult? = null
            val cards = mutableListOf<HistoryCard>()
            for (line in lines.ifEmpty { listOf(prepared) }) {
                val result = session.evaluate(line)
                last = result
                cards += HistoryCard(
                    id = result.historyIndex.takeIf { it > 0 } ?: ((_state.value.history.size + cards.size + 1).toLong()),
                    input = line,
                    result = result,
                )
                if (!result.ok) break
            }
            val result = last
            _state.update { current ->
                val history = current.history + cards
                persistHistory?.invoke(history)
                current.copy(
                    running = false,
                    input = TextFieldValue(""),
                    status = if (result?.ok == false) result.displayText() else "",
                    history = history,
                    contextFunction = null,
                )
            }
        }
    }

    fun insertAndRun(example: GpExample) {
        _state.update {
            it.copy(
                helpOpen = false,
                input = TextFieldValue(example.code, TextRange(example.code.length)),
            )
        }
        evaluate(example.code)
    }

    fun stop() {
        if (_state.value.running) {
            session.interrupt()
        }
    }

    fun reset() {
        if (_state.value.running) {
            session.interrupt()
        }
        viewModelScope.launch(ioDispatcher) {
            session.reset()
            applyEngineSettings(_state.value.settings)
            persistHistory?.invoke(emptyList())
            _state.update {
                it.copy(
                    history = emptyList(),
                    input = TextFieldValue(""),
                    status = "Session reset",
                    running = false,
                    expandedId = null,
                )
            }
        }
    }

    fun toggleMode() {
        _state.update { it.copy(userMode = if (it.userMode == UserMode.BASIC) UserMode.PRO else UserMode.BASIC) }
    }

    fun toggleExact() {
        _state.update { it.copy(exactMode = !it.exactMode) }
    }

    fun setKeypadTab(tab: KeypadTab) {
        _state.update { it.copy(keypadTab = tab) }
    }

    fun openHelp(query: String = "") {
        _state.update {
            it.copy(helpOpen = true, helpQuery = query, settingsOpen = false, expandedId = null, docsOpen = false)
        }
    }

    fun closeHelp() {
        _state.update { it.copy(helpOpen = false) }
    }

    fun setHelpQuery(query: String) {
        _state.update { it.copy(helpQuery = query) }
    }

    fun setHelpCategory(category: String) {
        _state.update { it.copy(helpCategory = category) }
    }

    fun openSettings() {
        _state.update { it.copy(settingsOpen = true, helpOpen = false, expandedId = null) }
    }

    fun closeSettings() {
        _state.update { it.copy(settingsOpen = false) }
    }

    fun expand(card: HistoryCard) {
        _state.update { it.copy(expandedId = card.id, helpOpen = false, settingsOpen = false) }
    }

    fun closeExpand() {
        _state.update { it.copy(expandedId = null) }
    }

    fun insertHistoryRef(card: HistoryCard, asValue: Boolean = false) {
        insertAtCursor(if (asValue) card.result.displayText() else card.ref)
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value.settings)
        settingsStore.save(next)
        applyEngineSettings(next)
        _state.update { it.copy(settings = next, precision = next.precision) }
    }

    fun setTheme(theme: ThemeMode) = updateSettings { it.copy(theme = theme) }

    fun toggleDocs() {
        _state.update {
            it.copy(
                docsOpen = !it.docsOpen,
                helpOpen = false,
                settingsOpen = false,
                expandedId = null,
                userDocuments = documentStore.listUserDocuments(),
            )
        }
    }

    fun closeDocs() {
        _state.update { it.copy(docsOpen = false) }
    }

    fun newDocument() {
        _state.update {
            it.copy(currentDocName = "untitled.gp", currentDocContent = "", currentDocBundled = false, docsOpen = true)
        }
    }

    fun openUserDocument(name: String) {
        val doc = documentStore.read(name) ?: return
        _state.update {
            it.copy(currentDocName = doc.name, currentDocContent = doc.content, currentDocBundled = false, docsOpen = true)
        }
    }

    fun openBundledScript(script: ExampleScript) {
        val path = if (script.file.startsWith("examples/")) script.file else "examples/${script.file}"
        val content = runCatching { readAsset(path) }.getOrDefault("")
        _state.update {
            it.copy(
                currentDocName = script.file.substringAfterLast('/'),
                currentDocContent = content,
                currentDocBundled = true,
                docsOpen = true,
            )
        }
    }

    fun updateDocumentContent(content: String) {
        _state.update { it.copy(currentDocContent = content, currentDocBundled = false) }
    }

    fun updateDocumentName(name: String) {
        _state.update { it.copy(currentDocName = name) }
    }

    fun saveDocument(name: String = _state.value.currentDocName) {
        val saved = documentStore.save(name, _state.value.currentDocContent)
        _state.update {
            it.copy(
                currentDocName = saved.name,
                currentDocBundled = false,
                userDocuments = documentStore.listUserDocuments(),
            )
        }
    }

    fun deleteDocument(name: String = _state.value.currentDocName) {
        documentStore.delete(name)
        _state.update {
            it.copy(
                userDocuments = documentStore.listUserDocuments(),
                currentDocName = "untitled.gp",
                currentDocContent = "",
                currentDocBundled = false,
            )
        }
    }

    fun runDocumentInSession() {
        val code = _state.value.currentDocContent
        _state.update { it.copy(docsOpen = false) }
        evaluate(code)
    }

    fun insertDocumentIntoInput() {
        val code = _state.value.currentDocContent
        _state.update {
            it.copy(
                docsOpen = false,
                input = TextFieldValue(code, TextRange(code.length)),
            )
        }
    }

    fun setKeyboardCollapsed(collapsed: Boolean) {
        _state.update { it.copy(keyboardCollapsed = collapsed) }
    }

    fun setKeyboardDockRight(right: Boolean) {
        _state.update { it.copy(keyboardDockRight = right) }
    }

    fun setKeyboardForcedVisible(visible: Boolean) {
        _state.update { it.copy(keyboardForcedVisible = visible, keyboardCollapsed = !visible) }
    }

    private fun backspace() {
        val current = _state.value.input
        val text = current.text
        val cursor = current.selection.start.coerceIn(0, text.length)
        if (cursor == 0) return
        val next = text.removeRange(cursor - 1, cursor)
        onInputValueChange(TextFieldValue(next, TextRange(cursor - 1)))
    }

    private fun insertAtCursor(token: String) {
        val current = _state.value.input
        val text = current.text
        val start = current.selection.min.coerceIn(0, text.length)
        val end = current.selection.max.coerceIn(0, text.length)
        var insert = token
        var cursor = start + token.length
        if (_state.value.settings.autoPair) {
            val pair = when (token) {
                "(" -> ")"
                "[" -> "]"
                "{" -> "}"
                else -> null
            }
            if (pair != null) {
                insert = token + pair
                cursor = start + 1
            } else if (token.endsWith("(") && token.length > 1) {
                insert = token + ")"
                cursor = start + token.length
            }
        }
        val next = text.substring(0, start) + insert + text.substring(end)
        onInputValueChange(TextFieldValue(next, TextRange(cursor)))
    }

    private fun applyEngineSettings(settings: AppSettings) {
        session.setPrecision(settings.precision)
        session.setParisizeMax(settings.parisizeMaxMb * 1024L * 1024L)
    }

    private fun maybeLoadStartup(settings: AppSettings) {
        viewModelScope.launch(ioDispatcher) {
            if (settings.loadInitGp && settings.initGp.isNotBlank()) {
                session.evaluate(settings.initGp)
            }
            if (settings.startupFile.isNotBlank()) {
                val path = if (settings.startupFile.startsWith("examples/")) {
                    settings.startupFile
                } else {
                    "examples/${settings.startupFile}"
                }
                val script = runCatching { readAsset(path) }.getOrDefault("")
                if (script.isNotBlank()) {
                    val lines = script.split('\n').map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("\\\\") }
                    val cards = mutableListOf<HistoryCard>()
                    for (line in lines) {
                        val result = session.evaluate(line)
                        cards += HistoryCard(
                            id = result.historyIndex.takeIf { it > 0 } ?: (cards.size + 1).toLong(),
                            input = line,
                            result = result,
                        )
                        if (!result.ok) break
                    }
                    if (cards.isNotEmpty()) {
                        _state.update { current ->
                            current.copy(history = current.history + cards)
                        }
                    }
                }
            }
        }
    }

    private fun prepareExpression(expr: String): String {
        if (_state.value.userMode != UserMode.BASIC || _state.value.settings.angleUnit != AngleUnit.DEG) {
            return expr
        }
        return wrapDegreeCalls(expr)
    }

    private fun wrapDegreeCalls(expr: String): String {
        var out = expr
        DEGREE_FUNCS.forEach { name ->
            out = wrapCalls(out, name)
        }
        INVERSE_DEGREE.forEach { name ->
            out = wrapInverse(out, name)
        }
        return out
    }

    private fun wrapCalls(expr: String, name: String): String {
        val needle = "$name("
        val builder = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val idx = expr.indexOf(needle, i)
            if (idx < 0) {
                builder.append(expr.substring(i))
                break
            }
            builder.append(expr.substring(i, idx))
            builder.append(name).append("((Pi/180)*(")
            val start = idx + needle.length
            val end = matchingParen(expr, start - 1)
            if (end < 0) {
                builder.append(expr.substring(start))
                break
            }
            builder.append(expr.substring(start, end)).append("))")
            i = end + 1
        }
        return builder.toString()
    }

    private fun wrapInverse(expr: String, name: String): String {
        val needle = "$name("
        val builder = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val idx = expr.indexOf(needle, i)
            if (idx < 0) {
                builder.append(expr.substring(i))
                break
            }
            builder.append(expr.substring(i, idx))
            builder.append("((").append(name).append("(")
            val start = idx + needle.length
            val end = matchingParen(expr, start - 1)
            if (end < 0) {
                builder.append(expr.substring(start))
                break
            }
            builder.append(expr.substring(start, end)).append("))*180/Pi)")
            i = end + 1
        }
        return builder.toString()
    }

    private fun matchingParen(text: String, openIndex: Int): Int {
        var depth = 0
        for (i in openIndex until text.length) {
            when (text[i]) {
                '(' -> depth += 1
                ')' -> {
                    depth -= 1
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }

    private fun fallbackFunctions(): Set<String> = setOf(
        "factor", "isprime", "matdet", "intnum", "ploth", "sin", "sqrt", "gcd", "Mod",
    )

    companion object {
        private val DEGREE_FUNCS = listOf("sin", "cos", "tan")
        private val INVERSE_DEGREE = listOf("asin", "acos", "atan")

        fun factory(
            session: PariSession = PariEngine(),
            settingsStore: SettingsStore = InMemorySettingsStore(),
            examples: ExamplePack? = null,
            persistHistory: ((List<HistoryCard>) -> Unit)? = null,
            restoredHistory: List<HistoryCard> = emptyList(),
            documentStore: GpDocumentStore = InMemoryGpDocumentStore(),
            readAsset: (String) -> String = { "" },
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SessionViewModel(
                        session = session,
                        settingsStore = settingsStore,
                        examples = examples,
                        persistHistory = persistHistory,
                        restoredHistory = restoredHistory,
                        documentStore = documentStore,
                        readAsset = readAsset,
                    ) as T
                }
            }
        }
    }
}

typealias PariViewModel = SessionViewModel
