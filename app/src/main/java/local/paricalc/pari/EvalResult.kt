package local.paricalc.pari

data class EvalResult(
    val ok: Boolean,
    val interrupted: Boolean,
    val historyIndex: Long,
    val output: String,
    val error: String?,
) {
    fun displayText(): String {
        return when {
            interrupted -> error?.ifBlank { "Interrupted" } ?: "Interrupted"
            !ok -> error?.ifBlank { "Evaluation failed" } ?: "Evaluation failed"
            output.isBlank() -> "(no output)"
            else -> output.trimEnd()
        }
    }
}
