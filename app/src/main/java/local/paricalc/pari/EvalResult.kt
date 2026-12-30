package local.paricalc.pari

data class EvalResult(
    val ok: Boolean,
    val interrupted: Boolean,
    val historyIndex: Long,
    val output: String,
    val error: String?,
    val typeName: String = "",
    val raw: String = "",
    val pretty: String = "",
    val approx: String = "",
    val elapsedMs: Double = 0.0,
    val matrixRows: Int = 0,
    val matrixCols: Int = 0,
    val matrixCells: List<String> = emptyList(),
    val plotSvgs: List<String> = emptyList(),
    val tex: String? = null,
) {
    @Suppress("unused")
    constructor(
        ok: Boolean,
        interrupted: Boolean,
        historyIndex: Long,
        output: String,
        error: String?,
        typeName: String,
        raw: String,
        pretty: String,
        approx: String,
        elapsedMs: Double,
        matrixRows: Int,
        matrixCols: Int,
        matrixCells: Array<String>,
        plotSvgs: Array<String>,
        tex: String?,
    ) : this(
        ok,
        interrupted,
        historyIndex,
        output,
        error,
        typeName,
        raw,
        pretty,
        approx,
        elapsedMs,
        matrixRows,
        matrixCols,
        matrixCells.toList(),
        plotSvgs.toList(),
        tex,
    )

    fun displayText(): String {
        return when {
            interrupted -> error?.ifBlank { "Interrupted" } ?: "Interrupted"
            !ok -> error?.ifBlank { "Evaluation failed" } ?: "Evaluation failed"
            raw.isNotBlank() -> raw.trimEnd()
            output.isBlank() -> "(no output)"
            else -> output.trimEnd()
        }
    }

    fun matrixGrid(): List<List<String>>? {
        if (matrixRows <= 0 || matrixCols <= 0) {
            return MatrixFormat.parse(raw.ifBlank { pretty })
        }
        if (matrixCells.size != matrixRows * matrixCols) {
            return MatrixFormat.parse(raw.ifBlank { pretty })
        }
        return (0 until matrixRows).map { row ->
            (0 until matrixCols).map { col -> matrixCells[row * matrixCols + col] }
        }
    }

    fun typeTag(): String {
        val grid = matrixGrid()
        return if (grid != null) {
            val rows = grid.size
            val cols = grid.firstOrNull()?.size ?: 0
            val base = typeName.ifBlank { "t_MAT" }
            "$base (${rows}×${cols})"
        } else {
            typeName.ifBlank { "t_GEN" }
        }
    }

    fun hasPlot(): Boolean = plotSvgs.any { it.contains("<svg") }

    fun formulaTex(): String? = tex?.trim()?.takeIf { it.isNotEmpty() }
}
