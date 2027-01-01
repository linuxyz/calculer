package local.paricalc.pari

interface PariSession {
    fun version(): String
    fun evaluate(expr: String): EvalResult
    fun interrupt()
    fun reset()
    fun setPrecision(digits: Int) {}
    fun setParisizeMax(bytes: Long) {}
    fun setDataDir(path: String) {}
    fun precision(): Int = 38
    fun historyIndex(): Long = 0
}
