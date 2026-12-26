package local.paricalc.ui.keyboard

enum class KeyKind { NUM, OP, FN, EQ, CTRL }

data class AltOption(
    val label: String,
    val insert: String,
    val symbolLabel: String = label,
    val functionLabel: String = label,
)

data class KeyDef(
    val id: String,
    val label: String,
    val insert: String,
    val cornerHint: String? = null,
    val alts: List<AltOption> = emptyList(),
    val helpFn: String? = null,
    val kind: KeyKind = KeyKind.FN,
    val symbolLabel: String = label,
    val functionLabel: String = label,
    val symbolCornerHint: String? = cornerHint,
    val functionCornerHint: String? = cornerHint,
) {
    val canLongPress: Boolean
        get() = alts.isNotEmpty() || kind == KeyKind.FN || helpFn != null
}

private fun alt(
    insert: String,
    symbol: String,
    function: String = symbol,
): AltOption = AltOption(label = symbol, insert = insert, symbolLabel = symbol, functionLabel = function)

private fun key(
    id: String,
    insert: String,
    symbol: String,
    function: String = symbol,
    corner: String? = null,
    functionCorner: String? = corner,
    alts: List<AltOption> = emptyList(),
    helpFn: String? = null,
    kind: KeyKind = KeyKind.FN,
): KeyDef = KeyDef(
    id = id,
    label = symbol,
    insert = insert,
    cornerHint = corner,
    alts = alts,
    helpFn = helpFn,
    kind = kind,
    symbolLabel = symbol,
    functionLabel = function,
    symbolCornerHint = corner,
    functionCornerHint = functionCorner,
)

object KeypadLayouts {
    val functionPages: Map<String, List<KeyDef>> = mapOf(
        "basic" to listOf(
            key(
                "b1", "sqrt(", "√x", "sqrt", "∛", "sqrtn",
                listOf(alt("sqrtn(", "∛", "sqrtn"), alt("abs(", "abs"), alt("floor(", "floor"), alt("ceil(", "ceil")),
                helpFn = "sqrt",
            ),
            key(
                "b2", "^2", "x²", "^2", "xⁿ", "^",
                listOf(alt("^3", "x³", "^3"), alt("^", "xⁿ", "^"), alt("*10^", "10ⁿ", "*10^"), alt("!", "!", "!")),
            ),
            key(
                "b3", "Pi", "π", "Pi", "I", "I",
                listOf(alt("I", "I"), alt("Euler", "Euler"), alt("oo", "∞", "oo")),
                helpFn = "Pi",
            ),
            key(
                "b4", "sin(", "sin", "sin", "cos", "cos",
                listOf(alt("cos(", "cos"), alt("tan(", "tan"), alt("asin(", "asin"), alt("acos(", "acos"), alt("atan(", "atan")),
                helpFn = "sin",
            ),
            key(
                "b5", "log(", "ln", "log", "eˣ", "exp",
                listOf(alt("exp(", "exp"), alt("log(", "log10", "log"), alt("sinh(", "sinh"), alt("cosh(", "cosh")),
                helpFn = "log",
            ),
        ),
        "nt" to listOf(
            key(
                "n1", "factor(", "factor", "factor", "·",
                alts = listOf(alt("factorint(", "factorint"), alt("factormod(", "factormod"), alt("divisors(", "divisors")),
                helpFn = "factor",
            ),
            key(
                "n2", "isprime(", "isprime", "isprime", "·",
                alts = listOf(alt("nextprime(", "nextprime"), alt("precprime(", "precprime"), alt("primepi(", "primepi")),
                helpFn = "isprime",
            ),
            key(
                "n3", "Mod(", "≡", "Mod", "·",
                alts = listOf(alt("lift(", "lift"), alt("chinese(", "chinese"), alt("znorder(", "znorder")),
                helpFn = "Mod",
            ),
            key(
                "n4", "gcd(", "gcd", "gcd", "·",
                alts = listOf(alt("gcdext(", "gcdext"), alt("lcm(", "lcm"), alt("contfrac(", "contfrac")),
                helpFn = "gcd",
            ),
            key(
                "n5", "eulerphi(", "φ(n)", "eulerphi", "·",
                alts = listOf(alt("moebius(", "moebius"), alt("sigma(", "sigma"), alt("znprimroot(", "znprimroot")),
                helpFn = "eulerphi",
            ),
        ),
        "algebra" to listOf(
            key(
                "a1", "polroots(", "roots", "polroots", "·",
                alts = listOf(alt("polrootsreal(", "polrootsreal"), alt("polcyclo(", "polcyclo"), alt("subst(", "subst")),
                helpFn = "polroots",
            ),
            key(
                "a2", "intnum(", "∫", "intnum", "·",
                alts = listOf(alt("deriv(", "∂", "deriv"), alt("solve(", "solve"), alt("limitnum(", "limitnum")),
                helpFn = "intnum",
            ),
            key(
                "a3", "sum(", "∑", "sum", "·",
                alts = listOf(alt("prod(", "∏", "prod"), alt("sumnum(", "sumnum"), alt("suminf(", "suminf")),
                helpFn = "sum",
            ),
            key(
                "a4", "ploth(x=-10,10,", "ploth", "ploth", "·",
                alts = listOf(alt("zeta(", "zeta"), alt("gamma(", "gamma"), alt("lfun(", "lfun")),
                helpFn = "ploth",
            ),
            key(
                "a5", "O(x^8)", "O(xⁿ)", "O(x^8)", "·",
                alts = listOf(alt("O(x^16)", "O(x^16)"), alt("Ser(", "Ser"), alt("truncate(", "truncate")),
            ),
        ),
        "matrix" to listOf(
            key(
                "m1", "[1,2;3,5]", "[ ; ]", "[ ; ]", "·",
                alts = listOf(alt("matid(", "matid"), alt("matrix(", "matrix"), alt("vector(", "vector")),
                helpFn = "matrix",
            ),
            key(
                "m2", "matdet(", "|A|", "matdet", "·",
                alts = listOf(alt("matrank(", "matrank"), alt("charpoly(", "charpoly"), alt("matsnf(", "matsnf")),
                helpFn = "matdet",
            ),
            key(
                "m3", "matsolve(", "solve", "matsolve", "·",
                alts = listOf(alt("matker(", "matker"), alt("matimage(", "matimage"), alt("^(-1)", "A⁻¹", "^(-1)")),
                helpFn = "matsolve",
            ),
            key(
                "m4", "for(k=1,10,", "for", "for", "·",
                alts = listOf(alt("if(", "if"), alt("while(", "while"), alt("forprime(p=2,100,", "forprime")),
            ),
            key(
                "m5", "->", "→", "->", "\\",
                alts = listOf(alt("\\p ", "\\p"), alt("apply(", "apply"), alt("select(", "select")),
            ),
        ),
        "plot" to listOf(
            key(
                "p1", "ploth(", "ploth", "ploth", "∫?", "hires",
                listOf(
                    alt("ploth(x=-10,10,", "ploth(x)", "ploth"),
                    alt("ploth(x=-2*Pi,2*Pi,[sin(x),cos(x)])", "[f,g]", "multi"),
                    alt("plotrecth(", "plotrecth"),
                ),
                helpFn = "ploth",
            ),
            key(
                "p2", "ploth(t=0,2*Pi,[cos(t),sin(t)],1)", "Param", "Parametric", "·",
                alts = listOf(
                    alt("ploth(t=0,2*Pi,[cos(t),sin(t)],1)", "Parametric", "ploth flag=1"),
                    alt("ploth(t=0,2*Pi,[t*cos(t),t*sin(t)],1)", "spiral", "parametric"),
                ),
                helpFn = "ploth",
            ),
            key(
                "p3", "plot(", "plot", "plot", "ASCII",
                alts = listOf(alt("plot(x=-10,10,", "plot(x)", "plot"), alt("ploth(", "ploth")),
                helpFn = "plot",
            ),
            key(
                "p4", "plothraw(", "raw", "plothraw", "X,Y",
                alts = listOf(alt("plothraw(", "plothraw"), alt("plotpoints(", "plotpoints"), alt("plotlines(", "plotlines")),
                helpFn = "plothraw",
            ),
            key(
                "p5", "plotrecth(", "recth", "plotrecth", "·",
                alts = listOf(
                    alt("plotdraw(", "plotdraw"),
                    alt("plotinit(", "plotinit"),
                    alt("plotbox(", "plotbox"),
                    alt("plotpoints(", "plotpoints"),
                    alt("plotlines(", "plotlines"),
                ),
                helpFn = "plotrecth",
            ),
        ),
    )

    val mainGrid: List<List<KeyDef>> = listOf(
        listOf(
            key("k00", "(", "( )", "( )", "[ ]", alts = listOf(alt("[", "[ ]"), alt("{", "{ }"), alt("[;]", "[ ; ]")), kind = KeyKind.CTRL),
            key("k01", "^", "^", "^", "Mod", "Mod", listOf(alt("Mod(", "≡", "Mod("), alt("^(-1)", "A⁻¹", "^(-1)"), alt("!", "!")), kind = KeyKind.OP),
            key("k02", "x", "x", "x", "y", alts = listOf(alt("y", "y"), alt("z", "z"), alt("t", "t"), alt("n", "n"), alt("k", "k"))),
            key("k03", "__ANS__", "Ans", "Ans", "%", alts = listOf(alt("%1", "%1"), alt("%2", "%2"), alt("%", "%"))),
            key("k04", "__BACK__", "⌫", "⌫", "AC", alts = listOf(alt("__CLEAR__", "AC")), kind = KeyKind.CTRL),
        ),
        listOf(
            key("k10", "__CLEAR__", "AC", "AC", kind = KeyKind.CTRL),
            key("k11", "7", "7", kind = KeyKind.NUM),
            key("k12", "8", "8", kind = KeyKind.NUM),
            key("k13", "9", "9", kind = KeyKind.NUM),
            key("k14", "/", "÷", "/", "\\", alts = listOf(alt("\\", "\\ (div)"), alt("%", "% (rem)")), kind = KeyKind.OP),
        ),
        listOf(
            key("k20", ",", ",", ",", ";", alts = listOf(alt(";", ";"), alt(":", ":"), alt("->", "→", "->"))),
            key("k21", "4", "4", kind = KeyKind.NUM),
            key("k22", "5", "5", kind = KeyKind.NUM),
            key("k23", "6", "6", kind = KeyKind.NUM),
            key("k24", "*", "×", "*", kind = KeyKind.OP),
        ),
        listOf(
            key(
                "k30", "Mod(", "≡", "Mod", "·",
                alts = listOf(alt("lift(", "lift("), alt("==", "=="), alt("!=", "≠", "!="), alt("<=", "≤", "<=")),
                helpFn = "Mod",
            ),
            key("k31", "1", "1", kind = KeyKind.NUM),
            key("k32", "2", "2", kind = KeyKind.NUM),
            key("k33", "3", "3", kind = KeyKind.NUM),
            key("k34", "-", "−", "-", kind = KeyKind.OP),
        ),
        listOf(
            key("k40", "__ABC__", "abc", "abc", kind = KeyKind.CTRL),
            key("k41", "0", "0", "0", "10ⁿ", "*10^", listOf(alt("*10^", "10ⁿ", "*10^")), kind = KeyKind.NUM),
            key("k42", ".", ".", ".", "π", "Pi", listOf(alt("Pi", "π", "Pi"), alt("Euler", "Euler")), kind = KeyKind.NUM),
            key("k43", "+", "+", kind = KeyKind.OP),
            key("k44", "__EVAL__", "=", "=", "≈", alts = listOf(alt("__EVAL_FLOAT__", "≈"), alt("==", "==")), kind = KeyKind.EQ),
        ),
    )

    val alphaRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m", "(", ")"),
        listOf("123", "_", "%", ",", "=", "⌫"),
    )
}
