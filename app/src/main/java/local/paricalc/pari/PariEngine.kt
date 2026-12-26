package local.paricalc.pari

class PariEngine : PariSession {
    init {
        nativeInit()
    }

    override fun version(): String = nativeVersion()

    override fun evaluate(expr: String): EvalResult = nativeEvaluate(expr)

    override fun interrupt() = nativeInterrupt()

    override fun reset() = nativeReset()

    override fun setPrecision(digits: Int) = nativeSetPrecision(digits)

    override fun setParisizeMax(bytes: Long) = nativeSetParisizeMax(bytes)

    override fun setDataDir(path: String) = nativeSetDataDir(path)

    override fun precision(): Int = nativePrecision()

    private external fun nativeInit()
    private external fun nativeVersion(): String
    private external fun nativeEvaluate(expr: String): EvalResult
    private external fun nativeInterrupt()
    private external fun nativeReset()
    private external fun nativeSetPrecision(digits: Int)
    private external fun nativeSetParisizeMax(bytes: Long)
    private external fun nativeSetDataDir(path: String)
    private external fun nativePrecision(): Int

    companion object {
        init {
            System.loadLibrary("calculer_jni")
        }
    }
}
