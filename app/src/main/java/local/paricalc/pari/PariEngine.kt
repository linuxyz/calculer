package local.paricalc.pari

class PariEngine : PariSession {
    @Volatile
    private var initialized = false

    private fun ensureInit() {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                nativeInit()
                initialized = true
            }
        }
    }

    override fun version(): String {
        ensureInit()
        return nativeVersion()
    }

    override fun evaluate(expr: String): EvalResult {
        ensureInit()
        return nativeEvaluate(expr)
    }

    override fun interrupt() {
        nativeInterrupt()
    }

    override fun reset() {
        ensureInit()
        nativeReset()
    }

    override fun setPrecision(digits: Int) {
        ensureInit()
        nativeSetPrecision(digits)
    }

    override fun setParisizeMax(bytes: Long) {
        ensureInit()
        nativeSetParisizeMax(bytes)
    }

    override fun setDataDir(path: String) {
        ensureInit()
        nativeSetDataDir(path)
    }

    override fun precision(): Int {
        ensureInit()
        return nativePrecision()
    }

    override fun historyIndex(): Long {
        ensureInit()
        return nativeHistoryIndex()
    }

    private external fun nativeInit()
    private external fun nativeVersion(): String
    private external fun nativeEvaluate(expr: String): EvalResult
    private external fun nativeInterrupt()
    private external fun nativeReset()
    private external fun nativeSetPrecision(digits: Int)
    private external fun nativeSetParisizeMax(bytes: Long)
    private external fun nativeSetDataDir(path: String)
    private external fun nativePrecision(): Int
    private external fun nativeHistoryIndex(): Long

    companion object {
        init {
            System.loadLibrary("calculer_jni")
        }
    }
}
