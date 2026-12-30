package local.paricalc.math

/**
 * Parses the TeX subset emitted by PARI/GP 2.19.1 [GENtoTeXstr], plus a few
 * extra constructs used by that engine (`\left`/`\right`, `\frac`, `\pmatrix`).
 * Returns null when the input is empty, malformed, or uses an unsupported command.
 */
object TexParser {
    fun parse(source: String): TexNode? {
        if (source.isBlank()) return null
        return runCatching { Parser(source).parseAll() }.getOrNull()
    }

    fun canParse(source: String): Boolean = parse(source) != null

    private class Parser(private val source: String) {
        private var i = 0

        fun parseAll(): TexNode {
            val node = parseRow(stop = Stop.END)
            skipSpace()
            if (i != source.length) error("trailing input")
            return node
        }

        private enum class Stop { END, GROUP, RIGHT, MATRIX_CELL, OVER, BRACKET }

        private fun parseRow(stop: Stop): TexNode {
            val children = mutableListOf<TexNode>()
            while (true) {
                skipSpace()
                if (atEnd() || atStop(stop)) break
                if (stop == Stop.GROUP && peek() == '}') break
                if (stop == Stop.RIGHT && lookingAtRight()) break
                if (stop == Stop.MATRIX_CELL && (peek() == '&' || lookingAtCommand("cr"))) break
                if (lookingAtOver()) break
                children += parseScripts()
            }
            return when (children.size) {
                0 -> TexNode.Group(emptyList())
                1 -> children[0]
                else -> TexNode.Group(children)
            }
        }

        private fun parseScripts(): TexNode {
            var base = parseAtom()
            var sub: TexNode? = null
            var sup: TexNode? = null
            while (true) {
                skipSpace()
                when (peek()) {
                    '^' -> {
                        if (sup != null) error("double superscript")
                        i += 1
                        sup = parseScriptArg()
                    }
                    '_' -> {
                        if (sub != null) error("double subscript")
                        i += 1
                        sub = parseScriptArg()
                    }
                    else -> break
                }
            }
            return if (sub == null && sup == null) base else TexNode.Scripts(base, sub, sup)
        }

        private fun parseScriptArg(): TexNode {
            skipSpace()
            if (atEnd()) error("missing script")
            return if (peek() == '{') parseRequiredGroup() else parseAtom()
        }

        private fun parseAtom(): TexNode {
            skipSpace()
            if (atEnd()) error("unexpected end")
            return when (val c = peek()) {
                '{' -> parseGroupOrOver()
                '}' -> error("unexpected }")
                '\\' -> parseCommand()
                '^', '_' -> error("script without base")
                '&' -> error("unexpected &")
                else -> parsePlainAtom(c)
            }
        }

        private fun parsePlainAtom(c: Char): TexNode {
            if (c.isDigit() || c == '.') {
                val start = i
                i += 1
                while (!atEnd() && (peek().isDigit() || peek() == '.')) i += 1
                // PARI reals may include an exponent such as `1.88 E-39`.
                if (!atEnd() && (peek() == 'e' || peek() == 'E')) {
                    val mark = i
                    i += 1
                    if (!atEnd() && (peek() == '+' || peek() == '-')) i += 1
                    val digits = i
                    while (!atEnd() && peek().isDigit()) i += 1
                    if (i == digits) i = mark
                }
                return TexNode.Atom(source.substring(start, i))
            }
            if (c.isLetter()) {
                val start = i
                i += 1
                while (!atEnd() && peek().isLetter()) i += 1
                val word = source.substring(start, i)
                val kind = if (word in FUNCTIONS) TexAtomKind.FUNCTION else TexAtomKind.ORDINARY
                return TexNode.Atom(word, kind)
            }
            i += 1
            return when (c) {
                '+', '-', '=', '<', '>', '/', ',', ';', ':', '!', '\'', '*', '(', ')', '[', ']', '|' ->
                    TexNode.Atom(
                        when (c) {
                            '-' -> "−"
                            '*' -> "·"
                            else -> c.toString()
                        },
                        if (c in "()[]|") TexAtomKind.DELIMITER else TexAtomKind.OPERATOR,
                    )
                '~' -> TexNode.Space(0.5f)
                else -> TexNode.Atom(c.toString())
            }
        }

        private fun parseGroupOrOver(): TexNode {
            expect('{')
            val left = parseRow(Stop.OVER)
            skipSpace()
            if (lookingAtOver()) {
                i += "\\over".length
                val right = parseRow(Stop.GROUP)
                expect('}')
                return TexNode.Frac(left, right)
            }
            expect('}')
            return left
        }

        private fun parseRequiredGroup(): TexNode {
            skipSpace()
            if (peek() != '{') error("expected group")
            return parseGroupOrOver()
        }

        private fun parseCommand(): TexNode {
            expect('\\')
            if (atEnd()) error("dangling backslash")
            val c = peek()
            if (!c.isLetter()) {
                i += 1
                return when (c) {
                    '*' -> TexNode.Atom("·", TexAtomKind.OPERATOR)
                    ',' -> TexNode.Space(0.17f)
                    ';' -> TexNode.Space(0.28f)
                    ' ' -> TexNode.Space(0.33f)
                    '{' -> TexNode.Atom("{", TexAtomKind.DELIMITER)
                    '}' -> TexNode.Atom("}", TexAtomKind.DELIMITER)
                    '|' -> TexNode.Atom("‖", TexAtomKind.DELIMITER)
                    '%' -> TexNode.Atom("%")
                    '_' -> TexNode.Atom("_")
                    '&' -> TexNode.Atom("&")
                    '#' -> TexNode.Atom("#")
                    else -> error("unsupported escape \\$c")
                }
            }
            val name = readCommandName()
            return when (name) {
                "frac" -> TexNode.Frac(parseRequiredGroup(), parseRequiredGroup())
                "sqrt" -> parseSqrt()
                "left" -> parseLeftRight()
                "right" -> error("unexpected \\right")
                "mathrm", "text", "textrm", "operatorname" -> parseTextGroup()
                "pmatrix" -> parsePmatrix()
                "over" -> error("unexpected \\over")
                "cr" -> error("unexpected \\cr")
                "quad" -> TexNode.Space(1f)
                "qquad" -> TexNode.Space(2f)
                "pmod" -> parsePmod()
                "bmod" -> TexNode.Atom("mod", TexAtomKind.FUNCTION)
                else -> SYMBOLS[name]?.let { TexNode.Atom(it, kindForSymbol(name)) }
                    ?: if (name in FUNCTIONS) TexNode.Atom(name, TexAtomKind.FUNCTION)
                    else error("unsupported command \\$name")
            }
        }

        private fun parseSqrt(): TexNode {
            skipSpace()
            val index = if (peek() == '[') {
                i += 1
                val body = parseRow(Stop.BRACKET)
                skipSpace()
                expect(']')
                body
            } else {
                null
            }
            return TexNode.Sqrt(parseRequiredGroup(), index)
        }

        private fun parseLeftRight(): TexNode {
            val left = parseDelimiter()
            val body = parseRow(Stop.RIGHT)
            skipSpace()
            if (!lookingAtCommand("right")) error("missing \\right")
            i += "\\right".length
            val right = parseDelimiter()
            return TexNode.Delimited(left, body, right)
        }

        private fun parseDelimiter(): String {
            skipSpace()
            if (atEnd()) error("missing delimiter")
            if (peek() == '\\') {
                i += 1
                if (atEnd()) error("missing delimiter")
                val c = peek()
                if (!c.isLetter()) {
                    i += 1
                    return when (c) {
                        '{' -> "{"
                        '}' -> "}"
                        '|' -> "‖"
                        else -> c.toString()
                    }
                }
                return when (val name = readCommandName()) {
                    "lbrace" -> "{"
                    "rbrace" -> "}"
                    "lvert", "vert" -> "|"
                    "rvert" -> "|"
                    "langle" -> "⟨"
                    "rangle" -> "⟩"
                    else -> error("unsupported delimiter \\$name")
                }
            }
            val c = peek()
            i += 1
            return when (c) {
                '.' -> ""
                else -> c.toString()
            }
        }

        private fun parseTextGroup(): TexNode {
            val inner = parseRequiredGroup()
            return TexNode.Atom(flattenText(inner), TexAtomKind.FUNCTION)
        }

        private fun parsePmod(): TexNode {
            val arg = parseRequiredGroup()
            return TexNode.Group(
                listOf(
                    TexNode.Space(0.33f),
                    TexNode.Delimited(
                        "(",
                        TexNode.Group(listOf(TexNode.Atom("mod", TexAtomKind.FUNCTION), TexNode.Space(0.33f), arg)),
                        ")",
                    ),
                ),
            )
        }

        private fun parsePmatrix(): TexNode {
            skipSpace()
            expect('{')
            val rows = mutableListOf<List<TexNode>>()
            var current = mutableListOf<TexNode>()
            while (true) {
                skipSpace()
                if (atEnd()) error("unterminated \\pmatrix")
                if (peek() == '}') {
                    i += 1
                    if (current.isNotEmpty()) {
                        rows += current
                    }
                    break
                }
                current += parseRow(Stop.MATRIX_CELL)
                skipSpace()
                when {
                    peek() == '&' -> i += 1
                    lookingAtCommand("cr") -> {
                        i += "\\cr".length
                        rows += current
                        current = mutableListOf()
                    }
                    peek() == '}' -> Unit
                    else -> error("expected matrix separator")
                }
            }
            val width = rows.maxOfOrNull { it.size } ?: 0
            if (width == 0) error("empty matrix")
            val padded = rows.map { row ->
                if (row.size == width) row else row + List(width - row.size) { TexNode.Group(emptyList()) }
            }
            return TexNode.Matrix(padded)
        }

        private fun flattenText(node: TexNode): String = when (node) {
            is TexNode.Atom -> node.text
            is TexNode.Group -> node.children.joinToString("") { flattenText(it) }
            is TexNode.Space -> " "
            else -> error("unsupported text content")
        }

        private fun kindForSymbol(name: String): TexAtomKind = when (name) {
            "cdot", "times", "pm", "mp", "le", "leq", "ge", "geq", "neq", "equiv", "to", "mapsto",
            "rightarrow", "leftarrow", "infty",
            -> TexAtomKind.OPERATOR
            else -> TexAtomKind.ORDINARY
        }

        private fun readCommandName(): String {
            val start = i
            while (!atEnd() && peek().isLetter()) i += 1
            if (i == start) error("empty command")
            return source.substring(start, i)
        }

        private fun lookingAtCommand(name: String): Boolean {
            if (peek() != '\\') return false
            val rest = source.substring(i + 1)
            if (!rest.startsWith(name)) return false
            val after = i + 1 + name.length
            return after >= source.length || !source[after].isLetter()
        }

        private fun lookingAtRight(): Boolean = lookingAtCommand("right")

        private fun lookingAtOver(): Boolean = lookingAtCommand("over")

        private fun atStop(stop: Stop): Boolean = when (stop) {
            Stop.END -> false
            Stop.GROUP -> peek() == '}'
            Stop.RIGHT -> lookingAtRight()
            Stop.MATRIX_CELL -> peek() == '&' || lookingAtCommand("cr") || peek() == '}'
            Stop.OVER -> lookingAtOver() || peek() == '}'
            Stop.BRACKET -> peek() == ']'
        }

        private fun skipSpace() {
            while (!atEnd() && source[i].isWhitespace()) i += 1
        }

        private fun expect(c: Char) {
            skipSpace()
            if (peek() != c) error("expected $c")
            i += 1
        }

        private fun peek(): Char = if (atEnd()) '\u0000' else source[i]

        private fun atEnd(): Boolean = i >= source.length
    }

    private val FUNCTIONS = setOf(
        "sin", "cos", "tan", "cot", "sec", "csc",
        "sinh", "cosh", "tanh",
        "log", "ln", "exp", "lg",
        "arcsin", "arccos", "arctan",
        "det", "dim", "ker", "arg", "deg", "gcd", "hom",
        "min", "max", "sup", "inf", "lim",
        "mod", "O",
    )

    private val SYMBOLS = mapOf(
        "cdot" to "·",
        "times" to "×",
        "pm" to "±",
        "mp" to "∓",
        "infty" to "∞",
        "le" to "≤",
        "leq" to "≤",
        "ge" to "≥",
        "geq" to "≥",
        "neq" to "≠",
        "ne" to "≠",
        "equiv" to "≡",
        "to" to "→",
        "rightarrow" to "→",
        "leftarrow" to "←",
        "mapsto" to "↦",
        "alpha" to "α",
        "beta" to "β",
        "gamma" to "γ",
        "delta" to "δ",
        "epsilon" to "ε",
        "varepsilon" to "ε",
        "zeta" to "ζ",
        "eta" to "η",
        "theta" to "θ",
        "vartheta" to "ϑ",
        "iota" to "ι",
        "kappa" to "κ",
        "lambda" to "λ",
        "mu" to "μ",
        "nu" to "ν",
        "xi" to "ξ",
        "pi" to "π",
        "varpi" to "ϖ",
        "rho" to "ρ",
        "sigma" to "σ",
        "tau" to "τ",
        "upsilon" to "υ",
        "phi" to "φ",
        "varphi" to "ϕ",
        "chi" to "χ",
        "psi" to "ψ",
        "omega" to "ω",
        "Gamma" to "Γ",
        "Delta" to "Δ",
        "Theta" to "Θ",
        "Lambda" to "Λ",
        "Xi" to "Ξ",
        "Pi" to "Π",
        "Sigma" to "Σ",
        "Upsilon" to "Υ",
        "Phi" to "Φ",
        "Psi" to "Ψ",
        "Omega" to "Ω",
        "partial" to "∂",
        "nabla" to "∇",
        "sum" to "∑",
        "prod" to "∏",
        "int" to "∫",
        "oint" to "∮",
        "ell" to "ℓ",
        "hbar" to "ℏ",
        "Re" to "ℜ",
        "Im" to "ℑ",
        "aleph" to "ℵ",
        "emptyset" to "∅",
        "in" to "∈",
        "notin" to "∉",
        "subset" to "⊂",
        "subseteq" to "⊆",
        "cup" to "∪",
        "cap" to "∩",
        "wedge" to "∧",
        "vee" to "∨",
        "neg" to "¬",
        "forall" to "∀",
        "exists" to "∃",
        "approx" to "≈",
        "sim" to "∼",
        "simeq" to "≃",
        "cong" to "≅",
        "propto" to "∝",
        "perp" to "⊥",
        "parallel" to "∥",
        "angle" to "∠",
        "circ" to "∘",
        "bullet" to "∙",
        "oplus" to "⊕",
        "otimes" to "⊗",
        "ldots" to "…",
        "cdots" to "⋯",
        "dots" to "…",
    )
}
