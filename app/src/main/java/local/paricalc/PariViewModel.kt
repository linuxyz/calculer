package local.paricalc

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
import local.paricalc.pari.EvalResult
import local.paricalc.pari.PariEngine
import local.paricalc.pari.PariSession

data class HistoryCard(
    val id: Long,
    val input: String,
    val result: EvalResult,
)

data class PariUiState(
    val input: String = "",
    val running: Boolean = false,
    val version: String = "",
    val history: List<HistoryCard> = emptyList(),
    val status: String = "",
)

class PariViewModel(
    private val session: PariSession,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(PariUiState(version = session.version()))
    val state: StateFlow<PariUiState> = _state.asStateFlow()

    fun onInputChange(value: String) {
        _state.update { it.copy(input = value) }
    }

    fun evaluate() {
        val expr = _state.value.input.trim()
        if (expr.isEmpty() || _state.value.running) {
            return
        }
        _state.update { it.copy(running = true, status = "Evaluating…") }
        viewModelScope.launch(ioDispatcher) {
            val result = session.evaluate(expr)
            _state.update { current ->
                current.copy(
                    running = false,
                    input = "",
                    status = if (result.ok) "" else result.displayText(),
                    history = current.history + HistoryCard(
                        id = result.historyIndex.takeIf { it > 0 } ?: (current.history.size + 1L),
                        input = expr,
                        result = result,
                    ),
                )
            }
        }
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
            _state.update {
                PariUiState(version = session.version(), status = "Session reset")
            }
        }
    }

    companion object {
        fun factory(session: PariSession = PariEngine()): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PariViewModel(session) as T
                }
            }
        }
    }
}
