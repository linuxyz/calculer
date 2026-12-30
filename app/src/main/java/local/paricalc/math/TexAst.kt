package local.paricalc.math

enum class TexAtomKind {
    ORDINARY,
    OPERATOR,
    FUNCTION,
    DELIMITER,
}

sealed class TexNode {
    data class Group(val children: List<TexNode>) : TexNode()
    data class Atom(val text: String, val kind: TexAtomKind = TexAtomKind.ORDINARY) : TexNode()
    data class Frac(val numerator: TexNode, val denominator: TexNode) : TexNode()
    data class Scripts(val base: TexNode, val subscript: TexNode? = null, val superscript: TexNode? = null) : TexNode()
    data class Sqrt(val radicand: TexNode, val index: TexNode? = null) : TexNode()
    data class Delimited(val left: String, val body: TexNode, val right: String) : TexNode()
    data class Matrix(val rows: List<List<TexNode>>) : TexNode()
    data class Space(val em: Float) : TexNode()
}
