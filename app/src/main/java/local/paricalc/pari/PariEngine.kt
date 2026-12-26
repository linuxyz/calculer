package local.paricalc.pari

class PariEngine : PariSession {
    init {
        nativeInit()
    }

    override fun version(): String = nativeVersion()

    override fun evaluate(expr: String): EvalResult = nativeEvaluate(expr)

    override fun interrupt() = nativeInterrupt()

    override fun reset() = nativeReset()

    private external fun nativeInit()
    private external fun nativeVersion(): String
    private external fun nativeEvaluate(expr: String): EvalResult
    private external fun nativeInterrupt()
    private external fun nativeReset()

    companion object {
        init {
            System.loadLibrary("calculer_jni")
        }
    }
}
