package local.paricalc

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import local.paricalc.docs.GpDocument
import local.paricalc.docs.GpDocumentStore
import local.paricalc.docs.GpRecentFile
import local.paricalc.docs.GpRecentStore
import local.paricalc.docs.InMemoryGpDocumentStore
import local.paricalc.docs.InMemoryGpRecentStore
import local.paricalc.pari.PariDispatchers
import local.paricalc.examples.ExamplePack
import local.paricalc.examples.ExampleScript
import local.paricalc.examples.GpExample
import local.paricalc.help.FunctionDetector
import local.paricalc.help.ParameterHint
import local.paricalc.help.ParameterHints
import local.paricalc.i18n.AppLocale
import local.paricalc.i18n.Strings
import local.paricalc.i18n.UiStrings
import local.paricalc.pari.EvalResult
import local.paricalc.pari.PariEngine
import local.paricalc.pari.PariSession
import local.paricalc.settings.AngleUnit
import local.paricalc.settings.AppSettings
import local.paricalc.settings.InMemorySettingsStore
import local.paricalc.settings.SettingsStore
import local.paricalc.settings.StoredUserMode
import local.paricalc.settings.ThemeMode
import local.paricalc.theme.InMemoryThemeStore
import local.paricalc.theme.ThemeCatalog
import local.paricalc.theme.ThemeJson
import local.paricalc.theme.ThemePolarity
import local.paricalc.theme.ThemePresets
import local.paricalc.theme.ThemeStore
import local.paricalc.theme.UiTheme

data class HistoryCard(
    val id: Long,
    val input: String,
    val result: EvalResult,
    val fromRestoredSession: Boolean = false,
) {
    val ref: String? get() = result.historyIndex.takeIf { result.ok && it > 0 }?.let { "%$it" }

    fun prefersStackedInputHeader(): Boolean {
        if (input.contains('\n')) return true
        return input.length > COMPACT_INPUT_CHARS
    }

    fun inputLineCount(): Int = input.lineSequence().count().coerceAtLeast(1)

    companion object {
        const val COMPACT_INPUT_CHARS = 36
        const val CARD_INPUT_PREVIEW_LINES = 5
    }
}

enum class UserMode { BASIC, PRO }

enum class DocumentError { OPEN, SAVE }

enum class KeypadTab { BASIC, FX, NT, ALGEBRA, MATRIX, PLOT }

data class SessionUiState(
    val input: TextFieldValue = TextFieldValue(""),
    val running: Boolean = false,
    val version: String = "",
    val history: List<HistoryCard> = emptyList(),
    val status: String = "",
    val userMode: UserMode = UserMode.BASIC,
    val exactMode: Boolean = true,
    val keypadTab: KeypadTab = KeypadTab.BASIC,
    val alphaKeyboard: Boolean = false,
    val settingsOpen: Boolean = false,
    val helpOpen: Boolean = false,
    val helpQuery: String = "",
    val helpCategory: String = "all",
    val expandedId: Long? = null,
    val settings: AppSettings = AppSettings(),
    val precision: Int = 38,
    val contextFunction: String? = null,
    val parameterHint: ParameterHint? = null,
    val examples: ExamplePack? = null,
    val docsOpen: Boolean = false,
    val userDocuments: List<GpDocument> = emptyList(),
    val currentDocName: String = "untitled.gp",
    val currentDocContent: String = "",
    val savedDocContent: String = "",
    val currentDocBundled: Boolean = false,
    val currentDocUri: String? = null,
    val documentBusy: Boolean = false,
    val documentError: DocumentError? = null,
    val recentDocuments: List<GpRecentFile> = emptyList(),
    val docsExamplesOpen: Boolean = false,
    val keyboardCollapsed: Boolean = false,
    val keyboardDockRight: Boolean = true,
    val keyboardForcedVisible: Boolean = false,
    val customThemes: List<UiTheme> = emptyList(),
    val themeEditorOpen: Boolean = false,
    val themeEditorTarget: ThemePolarity = ThemePolarity.LIGHT,
    val themeDraft: UiTheme? = null,
    val themeSelectedId: String = ThemePresets.CLASSIC_LIGHT_ID,
    val themeNewPickMode: Boolean = false,
    val themePasteOpen: Boolean = false,
    val themePasteText: String = "",
    val themeFeedback: String? = null,
    val themeFeedbackOk: Boolean = true,
    val themeSection: String = "global",
    val licensesOpen: Boolean = false,
    val systemLocaleTag: String = AppLocale.EN,
    val nextPariHistoryIndex: Long = 1L,
    val expandedPlotIndex: Int = 0,
) {
    val themeCatalog: List<UiTheme> get() = ThemeCatalog.allThemes(customThemes)
    val latest: HistoryCard? get() = history.lastOrNull()
    val latestRef: String get() = history.lastOrNull { it.ref != null }?.ref ?: "%"
    val nextRef: String get() = "%$nextPariHistoryIndex"
    val documentDirty: Boolean get() = currentDocContent != savedDocContent
    val resolvedLanguage: String get() = AppLocale.resolvePreference(settings.language, systemLocaleTag)
    val languageCode: String get() = AppLocale.languageCode(resolvedLanguage)
    val strings: UiStrings get() = Strings.of(resolvedLanguage)
}

data class PariHelpEntry(val name: String, val text: String)

class SessionViewModel(
    private val session: PariSession,
    private val settingsStore: SettingsStore = InMemorySettingsStore(),
    examples: ExamplePack? = null,
    private val ioDispatcher: CoroutineDispatcher = PariDispatchers.engine,
    private val persistHistory: ((List<HistoryCard>) -> Unit)? = null,
    restoredHistory: List<HistoryCard> = emptyList(),
    private val documentStore: GpDocumentStore = InMemoryGpDocumentStore(),
    private val readAsset: (String) -> String = { "" },
    private val themeStore: ThemeStore = InMemoryThemeStore(),
    private val recentStore: GpRecentStore = InMemoryGpRecentStore(),
    private val readUri: (String) -> String = { "" },
    systemLocaleTag: String = AppLocale.EN,
    private val documentDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val deferEngineStart: Boolean = false,
) : ViewModel() {
    val pariHelp: List<PariHelpEntry> by lazy {
        runCatching { readAsset("pari/keypad-catalog.tsv") }.getOrDefault("")
            .lineSequence().filter { it.startsWith("help\t") }.mapNotNull { line ->
                val fields = line.split('\t', limit = 4)
                if (fields.size == 4) PariHelpEntry(fields[1], fields[3]) else null
            }.toList()
    }
    private val knownFunctions by lazy {
        examples?.knownFunctions().orEmpty() + pariHelp.map { it.name }
    }
    private val loadedSettings = settingsStore.load()
    private val initialHistory = if (loadedSettings.persistSession) {
        boundHistory(restoredHistory.map { it.copy(fromRestoredSession = true) })
    } else {
        emptyList()
    }
    private var nextHistoryId = (initialHistory.maxOfOrNull { it.id } ?: 0L) + 1L
    private val _state = MutableStateFlow(
        SessionUiState(
            version = "",
            history = initialHistory,
            settings = loadedSettings,
            precision = loadedSettings.precision,
            userMode = if (loadedSettings.userMode == StoredUserMode.PRO) UserMode.PRO else UserMode.BASIC,
            examples = examples,
            userDocuments = documentStore.listUserDocuments(),
            recentDocuments = recentStore.list(),
            customThemes = themeStore.loadCustom(),
            themeSelectedId = loadedSettings.lightThemeId,
            systemLocaleTag = systemLocaleTag,
        ),
    )
    val state: StateFlow<SessionUiState> = _state.asStateFlow()
    private val engineStart = CompletableDeferred<Unit>()

    init {
        if (!deferEngineStart) {
            engineStart.complete(Unit)
        }
        viewModelScope.launch {
            engineStart.await()
            withContext(ioDispatcher) {
                val version = runCatching { session.version() }.getOrDefault("")
                applyEngineSettings(_state.value.settings)
                _state.update {
                    it.copy(
                        version = version,
                        precision = session.precision(),
                        nextPariHistoryIndex = nextHistoryIndex(),
                    )
                }
                maybeLoadStartup(_state.value.settings)
            }
        }
    }

    fun startEngine() {
        engineStart.complete(Unit)
    }

    fun onInputChange(value: String) {
        onInputValueChange(TextFieldValue(value, TextRange(value.length)))
    }

    fun onInputValueChange(value: TextFieldValue) {
        _state.update {
            it.copy(
                input = value,
                contextFunction = FunctionDetector.functionAt(value.text, value.selection.start, knownFunctions.ifEmpty { fallbackFunctions() }),
                parameterHint = ParameterHints.hintAt(value.text, value.selection.start),
            )
        }
    }

    fun insertToken(token: String) {
        when (token) {
            "__CLEAR__" -> onInputChange("")
            "__BACK__" -> backspace()
            "__ANS__" -> insertAtCursor(_state.value.latestRef)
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
        if (expr == "?") {
            openHelp()
            return
        }
        Regex("^\\?\\s*([A-Za-z][A-Za-z0-9_]*)$").matchEntire(expr)?.let {
            openHelp(it.groupValues[1])
            return
        }
        val prepared = prepareExpression(expr)
        _state.update { it.copy(running = true, status = it.strings.evaluating) }
        viewModelScope.launch {
            engineStart.await()
            val result = withContext(ioDispatcher) { session.evaluate(prepared) }
            val card = HistoryCard(
                id = nextHistoryId++,
                input = expr,
                result = result,
            )
            _state.update { current ->
                val history = boundHistory(current.history + card)
                persistHistoryIfEnabled(history)
                current.copy(
                    running = false,
                    input = if (result.ok) TextFieldValue("") else current.input,
                    status = if (!result.ok) result.displayText() else "",
                    history = history,
                    contextFunction = if (result.ok) null else current.contextFunction,
                    parameterHint = if (result.ok) null else current.parameterHint,
                    nextPariHistoryIndex = nextHistoryIndex(result),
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
        viewModelScope.launch {
            engineStart.await()
            withContext(ioDispatcher) {
                session.reset()
                applyEngineSettings(_state.value.settings)
                persistHistoryNow(emptyList())
                _state.update {
                    it.copy(
                        history = emptyList(),
                        input = TextFieldValue(""),
                        status = "Session reset",
                        running = false,
                        expandedId = null,
                        expandedPlotIndex = 0,
                        parameterHint = null,
                        nextPariHistoryIndex = 1L,
                    )
                }
            }
        }
    }

    fun toggleMode() {
        setUserMode(if (_state.value.userMode == UserMode.BASIC) UserMode.PRO else UserMode.BASIC)
    }

    fun setUserMode(mode: UserMode) {
        updateSettings {
            it.copy(userMode = if (mode == UserMode.PRO) StoredUserMode.PRO else StoredUserMode.BASIC)
        }
        _state.update { it.copy(userMode = mode) }
    }

    fun setExactMode(exact: Boolean) {
        _state.update { it.copy(exactMode = exact) }
    }

    fun setKeypadTab(tab: KeypadTab) {
        _state.update { it.copy(keypadTab = tab) }
    }

    fun setAlphaKeyboard(enabled: Boolean) {
        _state.update { it.copy(alphaKeyboard = enabled) }
    }

    fun exitAlphaKeyboard() {
        setAlphaKeyboard(false)
    }

    fun openHelp(query: String = "") {
        _state.update {
            it.copy(helpOpen = true, helpQuery = query, helpCategory = "all", settingsOpen = false, expandedId = null, docsOpen = false)
        }
    }

    fun insertHelpReference(token: String) {
        val current = _state.value.input.text.trim()
        val name = if (current.startsWith("?")) current.substring(1).trim() else ""
        val helpLookup = current == "?" || (
            name.isNotEmpty() &&
            (name[0] in 'A'..'Z' || name[0] in 'a'..'z') &&
            name.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '_' }
        )
        // Replace a submitted help lookup instead of appending code to it.
        if (helpLookup) {
            _state.update { it.copy(input = TextFieldValue("")) }
        }
        insertAtCursor(token)
        closeHelp()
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
        _state.update { it.copy(settingsOpen = true, helpOpen = false, expandedId = null, themeEditorOpen = false, licensesOpen = false) }
    }

    fun closeSettings() {
        _state.update { it.copy(settingsOpen = false, themeEditorOpen = false, themePasteOpen = false, themeNewPickMode = false, licensesOpen = false) }
    }

    fun openLicenses() {
        _state.update { it.copy(licensesOpen = true) }
    }

    fun closeLicenses() {
        _state.update { it.copy(licensesOpen = false) }
    }

    fun openThemeEditor() {
        val settings = _state.value.settings
        val target = if (settings.theme == ThemeMode.DARK) ThemePolarity.DARK else ThemePolarity.LIGHT
        val selected = if (target == ThemePolarity.DARK) settings.darkThemeId else settings.lightThemeId
        _state.update {
            it.copy(
                themeEditorOpen = true,
                settingsOpen = true,
                themeEditorTarget = target,
                themeSelectedId = selected,
                themeDraft = null,
                themeNewPickMode = false,
                themePasteOpen = false,
                themeFeedback = null,
                themeSection = "display",
            )
        }
    }

    fun closeThemeEditor() {
        _state.update { it.copy(themeEditorOpen = false, themeDraft = null, themePasteOpen = false, themeNewPickMode = false) }
    }

    fun setThemeEditorTarget(mode: ThemePolarity) {
        val settings = _state.value.settings
        val selected = if (mode == ThemePolarity.DARK) settings.darkThemeId else settings.lightThemeId
        _state.update {
            it.copy(
                themeEditorTarget = mode,
                themeSelectedId = selected,
                themeDraft = it.themeDraft?.takeIf { draft -> draft.mode == mode },
                themeNewPickMode = false,
            )
        }
    }

    fun selectTheme(id: String) {
        _state.update { it.copy(themeSelectedId = id, themeDraft = null) }
    }

    fun setThemeSection(section: String) {
        _state.update { it.copy(themeSection = section) }
    }

    fun applyTheme(id: String = _state.value.themeSelectedId) {
        val theme = ThemeCatalog.find(id, _state.value.customThemes) ?: return
        updateSettings { settings ->
            if (theme.mode == ThemePolarity.LIGHT) {
                settings.copy(
                    lightThemeId = theme.id,
                    theme = if (settings.theme == ThemeMode.SYSTEM) settings.theme else ThemeMode.LIGHT,
                )
            } else {
                settings.copy(
                    darkThemeId = theme.id,
                    theme = if (settings.theme == ThemeMode.SYSTEM) settings.theme else ThemeMode.DARK,
                )
            }
        }
        _state.update {
            it.copy(
                themeSelectedId = theme.id,
                themeEditorTarget = theme.mode,
                themeFeedback = it.strings.themeApplied,
                themeFeedbackOk = true,
            )
        }
    }

    fun beginNewTheme() {
        _state.update { it.copy(themeNewPickMode = true, themeDraft = null, themeFeedback = it.strings.themePickModeFirst, themeFeedbackOk = true) }
    }

    fun createTheme(mode: ThemePolarity) {
        val draft = ThemeCatalog.newFromBase(mode, _state.value.customThemes)
        _state.update {
            it.copy(
                themeNewPickMode = false,
                themeEditorTarget = mode,
                themeDraft = draft,
                themeSelectedId = draft.id,
                themeFeedback = null,
                themeSection = "global",
            )
        }
    }

    fun duplicateTheme(id: String = _state.value.themeSelectedId) {
        val source = currentEditableTheme(id) ?: return
        val copy = ThemeCatalog.duplicateOf(source, _state.value.customThemes)
        persistCustom(_state.value.customThemes + copy)
        _state.update {
            it.copy(
                themeSelectedId = copy.id,
                themeEditorTarget = copy.mode,
                themeDraft = copy,
                themeFeedback = it.strings.themeSaved,
                themeFeedbackOk = true,
            )
        }
    }

    fun editTheme(id: String = _state.value.themeSelectedId) {
        val source = ThemeCatalog.find(id, _state.value.customThemes) ?: return
        if (source.builtIn) {
            duplicateTheme(id)
            return
        }
        _state.update {
            it.copy(
                themeDraft = source.sanitized(),
                themeSelectedId = source.id,
                themeEditorTarget = source.mode,
                themeSection = "global",
            )
        }
    }

    fun deleteTheme(id: String = _state.value.themeSelectedId) {
        val theme = ThemeCatalog.find(id, _state.value.customThemes) ?: return
        if (theme.builtIn) {
            _state.update { it.copy(themeFeedback = it.strings.themeBuiltinLocked, themeFeedbackOk = false) }
            return
        }
        persistCustom(_state.value.customThemes.filter { it.id != id })
        updateSettings { settings ->
            settings.copy(
                lightThemeId = if (settings.lightThemeId == id) ThemePresets.CLASSIC_LIGHT_ID else settings.lightThemeId,
                darkThemeId = if (settings.darkThemeId == id) ThemePresets.MIDNIGHT_DARK_ID else settings.darkThemeId,
            )
        }
        val fallback = ThemePresets.defaultId(_state.value.themeEditorTarget)
        _state.update {
            it.copy(
                themeSelectedId = fallback,
                themeDraft = null,
                themeFeedback = it.strings.themeDeleted,
                themeFeedbackOk = true,
            )
        }
    }

    fun resetThemesToDefault() {
        persistCustom(emptyList())
        updateSettings {
            it.copy(
                theme = ThemeMode.SYSTEM,
                lightThemeId = ThemePresets.CLASSIC_LIGHT_ID,
                darkThemeId = ThemePresets.MIDNIGHT_DARK_ID,
            )
        }
        _state.update {
            it.copy(
                themeSelectedId = ThemePresets.CLASSIC_LIGHT_ID,
                themeEditorTarget = ThemePolarity.LIGHT,
                themeDraft = null,
                themeFeedback = it.strings.themeResetDone,
                themeFeedbackOk = true,
            )
        }
    }

    fun updateThemeDraft(transform: (UiTheme) -> UiTheme) {
        val current = _state.value.themeDraft ?: currentEditableTheme(_state.value.themeSelectedId) ?: return
        val next = transform(current).sanitized().copy(builtIn = false)
        _state.update { it.copy(themeDraft = next, themeSelectedId = next.id) }
    }

    fun saveThemeDraft() {
        val draft = _state.value.themeDraft ?: return
        val custom = _state.value.customThemes.filter { it.id != draft.id } + draft.copy(builtIn = false)
        persistCustom(custom)
        _state.update {
            it.copy(
                themeSelectedId = draft.id,
                themeFeedback = it.strings.themeSaved,
                themeFeedbackOk = true,
            )
        }
    }

    fun exportThemeJson(id: String = _state.value.themeSelectedId): String {
        val theme = _state.value.themeDraft?.takeIf { it.id == id }
            ?: ThemeCatalog.find(id, _state.value.customThemes)
            ?: ThemePresets.classicLight
        return ThemeJson.encode(theme)
    }

    fun importThemeJson(text: String): Boolean {
        val result = ThemeJson.decode(text, fallbackMode = _state.value.themeEditorTarget)
        val imported = result.theme
        if (!result.ok || imported == null) {
            _state.update { it.copy(themeFeedback = it.strings.themeImportInvalid, themeFeedbackOk = false, themePasteOpen = false) }
            return false
        }
        val customId = if (ThemePresets.isBuiltIn(imported.id) || imported.id.isBlank()) {
            ThemeCatalog.uniqueCustomId(imported.name, _state.value.customThemes)
        } else {
            imported.id
        }
        val stored = imported.copy(id = customId, builtIn = false)
        persistCustom(_state.value.customThemes.filter { it.id != stored.id } + stored)
        _state.update {
            it.copy(
                themeSelectedId = stored.id,
                themeEditorTarget = stored.mode,
                themeDraft = stored,
                themePasteOpen = false,
                themePasteText = "",
                themeFeedback = if (result.usedFallback) it.strings.themeImportPartial else it.strings.themeImportOk,
                themeFeedbackOk = true,
            )
        }
        return true
    }

    fun openThemePaste() {
        _state.update { it.copy(themePasteOpen = true, themePasteText = "") }
    }

    fun closeThemePaste() {
        _state.update { it.copy(themePasteOpen = false) }
    }

    fun setThemePasteText(text: String) {
        _state.update { it.copy(themePasteText = text) }
    }

    fun confirmThemePaste() {
        importThemeJson(_state.value.themePasteText)
    }

    fun currentPreviewTheme(): UiTheme {
        val state = _state.value
        return state.themeDraft
            ?: ThemeCatalog.find(state.themeSelectedId, state.customThemes)
            ?: ThemePresets.defaultFor(state.themeEditorTarget)
    }

    private fun currentEditableTheme(id: String): UiTheme? {
        val draft = _state.value.themeDraft
        if (draft != null && draft.id == id) return draft
        return ThemeCatalog.find(id, _state.value.customThemes)
    }

    private fun persistCustom(themes: List<UiTheme>) {
        val cleaned = themes.filter { !it.builtIn && !ThemePresets.isBuiltIn(it.id) }.map { it.sanitized().copy(builtIn = false) }
        themeStore.saveCustom(cleaned)
        _state.update { it.copy(customThemes = cleaned) }
    }

    fun expand(card: HistoryCard, plotIndex: Int = 0) {
        val count = card.result.plotSvgs.size
        val index = if (count <= 0) 0 else plotIndex.coerceIn(0, count - 1)
        _state.update {
            it.copy(
                expandedId = card.id,
                expandedPlotIndex = index,
                helpOpen = false,
                settingsOpen = false,
            )
        }
    }

    fun closeExpand() {
        _state.update { it.copy(expandedId = null, expandedPlotIndex = 0) }
    }

    fun setExpandedPlotIndex(index: Int) {
        val card = _state.value.history.find { it.id == _state.value.expandedId } ?: return
        val count = card.result.plotSvgs.size
        if (count <= 0) return
        _state.update { it.copy(expandedPlotIndex = index.coerceIn(0, count - 1)) }
    }

    fun insertHistoryRef(card: HistoryCard, asValue: Boolean = false) {
        val useValue = asValue || card.fromRestoredSession
        val value = if (useValue) {
            card.result.raw.ifBlank { card.result.displayText() }
        } else {
            card.ref ?: return
        }
        if (value.isBlank()) return
        insertAtCursor(value)
    }

    fun loadHistoryInput(card: HistoryCard) {
        onInputChange(card.input)
        _state.update {
            it.copy(
                expandedId = null,
                expandedPlotIndex = 0,
                keyboardCollapsed = false,
                keyboardForcedVisible = true,
            )
        }
    }

    fun deleteHistoryCard(card: HistoryCard) {
        _state.update { current ->
            val history = current.history.filterNot { it.id == card.id }
            persistHistoryIfEnabled(history)
            current.copy(
                history = history,
                expandedId = current.expandedId.takeIf { it != card.id },
                expandedPlotIndex = if (current.expandedId == card.id) 0 else current.expandedPlotIndex,
            )
        }
    }

    fun clearHistory() {
        persistHistoryNow(emptyList())
        _state.update {
            it.copy(
                history = emptyList(),
                expandedId = null,
                expandedPlotIndex = 0,
            )
        }
    }

    fun setSystemLocale(tag: String) {
        val next = tag.ifBlank { AppLocale.EN }
        if (_state.value.systemLocaleTag == next) return
        _state.update { it.copy(systemLocaleTag = next) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val previous = _state.value.settings
        val next = transform(previous)
        val stackSizeChanged = next.parisizeMaxMb != previous.parisizeMaxMb
        val persistChanged = next.persistSession != previous.persistSession
        settingsStore.save(next)
        _state.update {
            it.copy(
                settings = next,
                precision = next.precision,
                userMode = if (next.userMode == StoredUserMode.PRO) UserMode.PRO else UserMode.BASIC,
            )
        }
        if (persistChanged) {
            if (next.persistSession) {
                persistHistory?.invoke(_state.value.history)
            } else {
                persistHistory?.invoke(emptyList())
            }
        }
        viewModelScope.launch {
            engineStart.await()
            withContext(ioDispatcher) {
                applyEngineSettings(next)
                if (stackSizeChanged) {
                    persistHistoryNow(emptyList())
                    _state.update {
                        it.copy(
                            history = emptyList(),
                            expandedId = null,
                            expandedPlotIndex = 0,
                            status = "Session reset",
                            precision = session.precision(),
                            nextPariHistoryIndex = 1L,
                        )
                    }
                } else {
                    _state.update { it.copy(precision = session.precision()) }
                }
            }
        }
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
                recentDocuments = recentStore.list(),
            )
        }
    }

    fun closeDocs() {
        _state.update { it.copy(docsOpen = false, docsExamplesOpen = false) }
    }

    fun openDocsExamples() {
        _state.update {
            it.copy(
                docsExamplesOpen = true,
                userDocuments = documentStore.listUserDocuments(),
                recentDocuments = recentStore.list(),
            )
        }
    }

    fun closeDocsExamples() {
        _state.update { it.copy(docsExamplesOpen = false) }
    }

    fun newDocument() {
        _state.update {
            it.copy(
                currentDocName = "untitled.gp",
                currentDocContent = "",
                savedDocContent = "",
                currentDocBundled = false,
                currentDocUri = null,
                documentError = null,
                docsOpen = true,
                docsExamplesOpen = false,
            )
        }
    }

    fun openUserDocument(name: String) {
        val doc = documentStore.read(name) ?: return
        _state.update {
            it.copy(
                currentDocName = doc.name,
                currentDocContent = doc.content,
                savedDocContent = doc.content,
                currentDocBundled = false,
                currentDocUri = null,
                docsOpen = true,
                docsExamplesOpen = false,
            )
        }
    }

    private fun setExternalDocument(name: String, uri: String, content: String) {
        recentStore.remember(GpRecentFile(name, uri))
        _state.update {
            it.copy(
                currentDocName = name,
                currentDocContent = content,
                savedDocContent = content,
                currentDocBundled = false,
                currentDocUri = uri,
                docsExamplesOpen = false,
                recentDocuments = recentStore.list(),
            )
        }
    }

    fun openExternalDocument(uri: String, read: () -> Pair<String, String>) =
        runDocumentIo(DocumentError.OPEN, read) { (name, content) ->
            if (_state.value.docsOpen) setExternalDocument(name, uri, content)
        }

    fun openRecentDocument(file: GpRecentFile) =
        openExternalDocument(file.uri) { file.name to readUri(file.uri) }

    fun saveExternalDocument(uri: String, write: (String, String) -> String) {
        val snapshot = _state.value
        runDocumentIo(DocumentError.SAVE, { write(snapshot.currentDocName, snapshot.currentDocContent) }) { name ->
            markDocumentSaved(name, uri)
        }
    }

    private fun <Result> runDocumentIo(error: DocumentError, work: () -> Result, onSuccess: (Result) -> Unit) {
        if (_state.value.documentBusy) return
        _state.update { it.copy(documentBusy = true, documentError = null, docsExamplesOpen = false) }
        viewModelScope.launch {
            try {
                onSuccess(withContext(documentDispatcher) { work() })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { it.copy(documentError = error) }
            } finally {
                _state.update { it.copy(documentBusy = false) }
            }
        }
    }

    fun openBundledScript(script: ExampleScript) {
        val path = if (script.file.startsWith("examples/")) script.file else "examples/${script.file}"
        val content = runCatching { readAsset(path) }.getOrDefault("")
        _state.update {
            it.copy(
                currentDocName = script.file.substringAfterLast('/'),
                currentDocContent = content,
                savedDocContent = content,
                currentDocBundled = true,
                currentDocUri = null,
                docsOpen = true,
                docsExamplesOpen = false,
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
                currentDocContent = saved.content,
                savedDocContent = saved.content,
                currentDocBundled = false,
                currentDocUri = null,
                userDocuments = documentStore.listUserDocuments(),
            )
        }
    }

    private fun markDocumentSaved(name: String, uri: String) {
        recentStore.remember(GpRecentFile(name, uri))
        _state.update {
            it.copy(
                currentDocName = name,
                savedDocContent = it.currentDocContent,
                currentDocBundled = false,
                currentDocUri = uri,
                recentDocuments = recentStore.list(),
            )
        }
    }

    fun deleteDocument(name: String = _state.value.currentDocName) {
        documentStore.delete(name)
        val current = _state.value
        val deletingCurrent = current.currentDocUri == null &&
            !current.currentDocBundled &&
            current.currentDocName == name
        _state.update {
            it.copy(
                userDocuments = documentStore.listUserDocuments(),
                currentDocName = if (deletingCurrent) "untitled.gp" else it.currentDocName,
                currentDocContent = if (deletingCurrent) "" else it.currentDocContent,
                savedDocContent = if (deletingCurrent) "" else it.savedDocContent,
                currentDocBundled = if (deletingCurrent) false else it.currentDocBundled,
                currentDocUri = if (deletingCurrent) null else it.currentDocUri,
            )
        }
    }

    fun useCurrentDocumentAsStartup() {
        val uri = _state.value.currentDocUri
        val bundled = _state.value.examples?.scripts?.firstOrNull {
            it.file.substringAfterLast('/') == _state.value.currentDocName
        }
        val startup = when {
            !uri.isNullOrBlank() -> uri
            bundled != null -> bundled.file
            else -> _state.value.currentDocName
        }
        updateSettings { it.copy(startupFile = startup) }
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
        _state.update {
            it.copy(
                keyboardCollapsed = collapsed,
                alphaKeyboard = if (collapsed) false else it.alphaKeyboard,
                keyboardForcedVisible = if (collapsed) it.keyboardForcedVisible else true,
            )
        }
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
        if (settings.loadInitGp && settings.initGp.isNotBlank()) {
            val initResult = session.evaluate(settings.initGp)
            _state.update { it.copy(nextPariHistoryIndex = nextHistoryIndex(initResult)) }
        }
        if (settings.startupFile.isBlank()) {
            return
        }
        val script = readStartupScript(settings.startupFile)
        if (script.isBlank()) {
            return
        }
        val result = session.evaluate(script)
        val card = HistoryCard(
            id = nextHistoryId++,
            input = settings.startupFile.substringAfterLast('/'),
            result = result,
        )
        _state.update { current ->
            val history = boundHistory(current.history + card)
            persistHistoryIfEnabled(history)
            current.copy(
                history = history,
                nextPariHistoryIndex = nextHistoryIndex(result),
            )
        }
    }

    private fun persistHistoryIfEnabled(history: List<HistoryCard>) {
        if (_state.value.settings.persistSession) {
            persistHistoryNow(history)
        }
    }

    private fun persistHistoryNow(history: List<HistoryCard>) {
        persistHistory?.invoke(history)
    }

    private fun nextHistoryIndex(result: EvalResult? = null): Long {
        val last = result?.historyIndex ?: session.historyIndex()
        return (last + 1L).coerceAtLeast(1L)
    }

    private fun readStartupScript(startupFile: String): String {
        if (startupFile.startsWith("content:") || startupFile.startsWith("file:")) {
            return runCatching { readUri(startupFile) }.getOrDefault("")
        }
        val path = if (startupFile.startsWith("examples/")) {
            startupFile
        } else {
            "examples/${startupFile}"
        }
        val asset = runCatching { readAsset(path) }.getOrDefault("")
        if (asset.isNotBlank()) {
            return asset
        }
        return documentStore.read(startupFile)?.content.orEmpty()
    }

    private fun boundHistory(history: List<HistoryCard>): List<HistoryCard> {
        return if (history.size <= MAX_HISTORY) history else history.takeLast(MAX_HISTORY)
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
            val idx = findFunctionCall(expr, needle, i)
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
            val idx = findFunctionCall(expr, needle, i)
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

    private fun findFunctionCall(expr: String, needle: String, start: Int): Int {
        var index = expr.indexOf(needle, start)
        while (index > 0 && (expr[index - 1].isLetterOrDigit() || expr[index - 1] == '_')) {
            index = expr.indexOf(needle, index + needle.length)
        }
        return index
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
        "factor", "isprime", "matdet", "intnum", "ploth", "plot", "plothraw", "plotrecth",
        "plotdraw", "plotinit", "plotpoints", "plotlines", "plotbox", "sin", "sqrt", "gcd", "Mod",
        "sum", "prod", "deriv", "eulerphi", "matrix", "vector",
    )

    companion object {
        private val DEGREE_FUNCS = listOf("sin", "cos", "tan")
        private val INVERSE_DEGREE = listOf("asin", "acos", "atan")
        private const val MAX_HISTORY = 64

        fun factory(
            session: PariSession = PariEngine(),
            settingsStore: SettingsStore = InMemorySettingsStore(),
            examples: ExamplePack? = null,
            persistHistory: ((List<HistoryCard>) -> Unit)? = null,
            restoredHistory: List<HistoryCard> = emptyList(),
            documentStore: GpDocumentStore = InMemoryGpDocumentStore(),
            readAsset: (String) -> String = { "" },
            themeStore: ThemeStore = InMemoryThemeStore(),
            recentStore: GpRecentStore = InMemoryGpRecentStore(),
            readUri: (String) -> String = { "" },
            systemLocaleTag: String = AppLocale.EN,
            deferEngineStart: Boolean = false,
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
                        themeStore = themeStore,
                        recentStore = recentStore,
                        readUri = readUri,
                        systemLocaleTag = systemLocaleTag,
                        deferEngineStart = deferEngineStart,
                    ) as T
                }
            }
        }
    }
}

typealias PariViewModel = SessionViewModel
