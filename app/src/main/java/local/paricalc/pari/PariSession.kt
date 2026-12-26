package local.paricalc.pari

interface PariSession {
    fun version(): String
    fun evaluate(expr: String): EvalResult
    fun interrupt()
    fun reset()
}
