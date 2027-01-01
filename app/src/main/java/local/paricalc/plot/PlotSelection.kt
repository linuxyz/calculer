package local.paricalc.plot

object PlotSelection {
    fun clamp(index: Int, count: Int): Int {
        if (count <= 0) return 0
        return index.coerceIn(0, count - 1)
    }

    fun previous(index: Int, count: Int): Int = clamp(index - 1, count)

    fun next(index: Int, count: Int): Int = clamp(index + 1, count)

    fun label(index: Int, count: Int): String {
        val total = count.coerceAtLeast(1)
        return "${clamp(index, count) + 1} / $total"
    }
}
