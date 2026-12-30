package local.paricalc.ui.keyboard

enum class KeyKind { NUM, OP, FN, EQ, CTRL, DELETE }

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

private fun fn(id: String, name: String, symbol: String = name): KeyDef =
    key(id, "$name(", symbol, name, helpFn = name)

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
    const val columns = 5
    const val catalogToken = "__CATALOG__"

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
                listOf(alt("exp(", "exp"), alt("sinh(", "sinh"), alt("cosh(", "cosh")),
                helpFn = "log",
            ),
        ),
        "nt" to listOf(
            key(
                "n1", "factor(", "factor", "factor", "factorint",
                alts = listOf(alt("factorint(", "factorint"), alt("factormod(", "factormod"), alt("divisors(", "divisors")),
                helpFn = "factor",
            ),
            key(
                "n2", "isprime(", "isprime", "isprime", "nextprime",
                alts = listOf(alt("nextprime(", "nextprime"), alt("precprime(", "precprime"), alt("primepi(", "primepi")),
                helpFn = "isprime",
            ),
            key(
                "n3", "Mod(", "≡", "Mod", "lift",
                alts = listOf(alt("lift(", "lift"), alt("chinese(", "chinese"), alt("znorder(", "znorder")),
                helpFn = "Mod",
            ),
            key(
                "n4", "gcd(", "gcd", "gcd", "gcdext",
                alts = listOf(alt("gcdext(", "gcdext"), alt("lcm(", "lcm"), alt("contfrac(", "contfrac")),
                helpFn = "gcd",
            ),
            key(
                "n5", "eulerphi(", "φ(n)", "eulerphi", "moebius",
                alts = listOf(alt("moebius(", "moebius"), alt("sigma(", "sigma"), alt("znprimroot(", "znprimroot")),
                helpFn = "eulerphi",
            ),
            key("n6", "lcm(", "lcm", helpFn = "lcm"),
            key("n7", "nextprime(", "nextprime", helpFn = "nextprime"),
            key("n8", "divisors(", "divisors", helpFn = "divisors"),
            key("n9", "chinese(", "CRT", "chinese", helpFn = "chinese"),
            key("n10", "primepi(", "π(x)", "primepi", helpFn = "primepi"),
            fn("n11", "prime"), fn("n12", "precprime"), fn("n13", "primes"),
            fn("n14", "moebius", "μ"), fn("n15", "sigma", "σ"),
            fn("n16", "factorint"), fn("n17", "gcdext"), fn("n18", "valuation"),
            fn("n19", "znorder", "order"), fn("n20", "znprimroot", "primroot"),
            fn("n21", "lift"), key("n22", ",", ",", kind = KeyKind.CTRL),
            fn("n23", "binomial", "nCr"),
        ),
        "algebra" to listOf(
            key(
                "a1", "polroots(", "roots", "polroots", "real",
                alts = listOf(alt("polrootsreal(", "polrootsreal"), alt("polcyclo(", "polcyclo"), alt("subst(", "subst")),
                helpFn = "polroots",
            ),
            key(
                "a2", "intnum(", "∫", "intnum", "∂", "deriv",
                alts = listOf(alt("deriv(", "∂", "deriv"), alt("solve(", "solve"), alt("limitnum(", "limitnum")),
                helpFn = "intnum",
            ),
            key(
                "a3", "sum(", "∑", "sum", "∏", "prod",
                alts = listOf(alt("prod(", "∏", "prod"), alt("sumnum(", "sumnum"), alt("suminf(", "suminf")),
                helpFn = "sum",
            ),
            key(
                "a4", "zeta(", "ζ", "zeta", "gamma",
                alts = listOf(alt("gamma(", "gamma"), alt("lfun(", "lfun")),
                helpFn = "zeta",
            ),
            key(
                "a5", "O(x^8)", "O(xⁿ)", "O(x^8)", "O(x^16)",
                alts = listOf(alt("O(x^16)", "O(x^16)"), alt("Ser(", "Ser"), alt("truncate(", "truncate")),
            ),
            key("a6", "deriv(", "∂", "deriv", helpFn = "deriv"),
            key("a7", "solve(", "solve", helpFn = "solve"),
            key("a8", "prod(", "∏", "prod", helpFn = "prod"),
            key("a9", "subst(", "subst", helpFn = "subst"),
            key("a10", "polcoeff(", "coeff", "polcoeff", helpFn = "polcoeff"),
            fn("a11", "polrootsreal", "real roots"), fn("a12", "poldegree", "degree"),
            fn("a13", "factor"), fn("a14", "polresultant", "res"), fn("a15", "polcyclo", "Φₙ"),
            fn("a16", "Ser", "series"), fn("a17", "truncate", "trunc"), fn("a18", "limitnum", "lim"),
            fn("a19", "gamma", "Γ"), fn("a20", "lfun", "L"),
            key("a21", "=", "=", "=", kind = KeyKind.OP), key("a22", ",", ",", kind = KeyKind.CTRL),
            fn("a23", "sumnum", "∑∞"),
        ),
        "matrix" to listOf(
            key(
                "m1", "[1,2;3,5]", "[ ; ]", "[ ; ]", "matid",
                alts = listOf(alt("matid(", "matid"), alt("matrix(", "matrix"), alt("vector(", "vector")),
                helpFn = "matrix",
            ),
            key(
                "m2", "matdet(", "|A|", "matdet", "rank", "matrank",
                alts = listOf(alt("matrank(", "matrank"), alt("charpoly(", "charpoly"), alt("matsnf(", "matsnf")),
                helpFn = "matdet",
            ),
            key(
                "m3", "matsolve(", "solve", "matsolve", "ker", "matker",
                alts = listOf(alt("matker(", "matker"), alt("matimage(", "matimage"), alt("^(-1)", "A⁻¹", "^(-1)")),
                helpFn = "matsolve",
            ),
            key("m4", "matrix(", "matrix", helpFn = "matrix"),
            key("m5", "~", "Aᵀ", "~", kind = KeyKind.OP),
            key("m6", "matid(", "Iₙ", "matid", helpFn = "matid"),
            key("m7", "matrank(", "rank", "matrank", helpFn = "matrank"),
            key("m8", "matker(", "ker", "matker", helpFn = "matker"),
            key("m9", "charpoly(", "charpoly", helpFn = "charpoly"),
            key("m10", "matimage(", "image", "matimage", helpFn = "matimage"),
            fn("m11", "vector"), fn("m12", "Col", "col"), fn("m13", "Vec", "row"),
            fn("m14", "matsize", "size"), key("m15", "^(-1)", "A⁻¹", "^(-1)", kind = KeyKind.OP),
            fn("m16", "matconcat", "join"), fn("m17", "vecextract", "slice"), fn("m18", "matsnf", "SNF"),
            fn("m19", "mathnf", "HNF"), fn("m20", "trace", "tr"),
            key("m21", "[", "[ ]", "[ ]", kind = KeyKind.CTRL),
            key("m22", ",", ",", kind = KeyKind.CTRL), key("m23", ";", ";", kind = KeyKind.CTRL),
        ),
        "plot" to listOf(
            key(
                "p1", "ploth(", "plot", "ploth", "hi-res", "hi-res",
                listOf(
                    alt("ploth(x=-10,10,", "plot x", "ploth"),
                    alt("ploth(x=-2*Pi,2*Pi,[sin(x),cos(x)])", "two curves", "multi"),
                    alt("plotrecth(", "window", "plotrecth"),
                ),
                helpFn = "ploth",
            ),
            key(
                "p2", "ploth(t=0,2*Pi,[cos(t),sin(t)],1)", "curve", "parametric", "circle",
                alts = listOf(
                    alt("ploth(t=0,2*Pi,[cos(t),sin(t)],1)", "circle", "parametric"),
                    alt("ploth(t=0,2*Pi,[t*cos(t),t*sin(t)],1)", "spiral", "spiral"),
                ),
                helpFn = "ploth",
            ),
            key(
                "p3", "plot(", "text plot", "plot", "ASCII",
                alts = listOf(alt("plot(x=-10,10,", "plot x", "plot"), alt("ploth(", "hi-res", "ploth")),
                helpFn = "plot",
            ),
            key(
                "p4", "plothraw(", "XY data", "plothraw", "X,Y",
                alts = listOf(alt("plothraw(", "XY data", "plothraw"), alt("plotpoints(", "points", "plotpoints"), alt("plotlines(", "lines", "plotlines")),
                helpFn = "plothraw",
            ),
            key(
                "p5", "plotrecth(", "window", "plotrecth", "draw", "plotdraw",
                alts = listOf(
                    alt("plotdraw(", "draw", "plotdraw"),
                    alt("plotinit(", "new window", "plotinit"),
                    alt("plotbox(", "box", "plotbox"),
                    alt("plotpoints(", "points", "plotpoints"),
                    alt("plotlines(", "lines", "plotlines"),
                ),
                helpFn = "plotrecth",
            ),
            key("p6", "plotinit(", "new window", "plotinit", helpFn = "plotinit"),
            key("p7", "plotmove(", "pen move", "plotmove", helpFn = "plotmove"),
            key("p8", "plotlines(", "lines", "plotlines", helpFn = "plotlines"),
            key("p9", "plotpoints(", "points", "plotpoints", helpFn = "plotpoints"),
            key("p10", "plotdraw(", "draw", "plotdraw", helpFn = "plotdraw"),
            fn("p11", "plotbox", "box"), fn("p12", "plotline", "line"), fn("p13", "plotpoint", "point"),
            fn("p14", "plotstring", "text"), fn("p15", "plotcolor", "color"),
            fn("p16", "plotscale", "scale"), fn("p17", "plotclip", "clip"), fn("p18", "plotcopy", "copy"),
            fn("p19", "plotkill", "reset"), fn("p20", "plotlinetype", "line style"),
            key("p21", "x=", "x=", kind = KeyKind.CTRL), key("p22", ",", ",", kind = KeyKind.CTRL),
            key("p23", "[", "[ ]", "[ ]", kind = KeyKind.CTRL),
        ),
    )

    val fixedRow = listOf(
        key("k00", "(", "( )", "( )", "[ ]", alts = listOf(alt("[", "[ ]"), alt("{", "{ }"), alt("[;]", "[ ; ]")), kind = KeyKind.CTRL),
        key("k01", "^", "^", "^", "Mod", "Mod", listOf(alt("Mod(", "≡", "Mod("), alt("^(-1)", "A⁻¹", "^(-1)"), alt("!", "!")), kind = KeyKind.CTRL),
        key("k02", "x", "x", "x", "y", alts = listOf(alt("y", "y"), alt("z", "z"), alt("t", "t"), alt("n", "n"), alt("k", "k"))),
        key("k03", "__ANS__", "Ans", "Ans", "%", alts = listOf(alt("%1", "%1"), alt("%2", "%2"), alt("%", "%"))),
        key("k04", "__BACK__", "⌫", "⌫", "AC", alts = listOf(alt("__CLEAR__", "AC")), kind = KeyKind.DELETE),
    )

    private val alphaKey = key("k40", "__ABC__", "abc", kind = KeyKind.CTRL)
    private val catalogKey = key("catalog", catalogToken, "\u2026", kind = KeyKind.CTRL)
    private val evalKey = key("k44", "__EVAL__", "=", "=", "≈", alts = listOf(alt("__EVAL_FLOAT__", "≈"), alt("==", "==")), kind = KeyKind.EQ)

    private val basicRows = listOf(
        listOf(
            fn("k10_abs", "abs", "|x|"),
            key("k11", "7", "7", kind = KeyKind.NUM),
            key("k12", "8", "8", kind = KeyKind.NUM),
            key("k13", "9", "9", kind = KeyKind.NUM),
            fn("k14_round", "round", "round"),
        ),
        listOf(
            key("k43", "+", "+", kind = KeyKind.OP),
            key("k21", "4", "4", kind = KeyKind.NUM),
            key("k22", "5", "5", kind = KeyKind.NUM),
            key("k23", "6", "6", kind = KeyKind.NUM),
            key("k24", "*", "×", "*", kind = KeyKind.OP),
        ),
        listOf(
            key("k34", "-", "−", "-", kind = KeyKind.OP),
            key("k31", "1", "1", kind = KeyKind.NUM),
            key("k32", "2", "2", kind = KeyKind.NUM),
            key("k33", "3", "3", kind = KeyKind.NUM),
            key("k14", "/", "÷", "/", "\\", alts = listOf(alt("\\", "\\ (div)"), alt("%", "% (rem)")), kind = KeyKind.OP),
        ),
        listOf(
            alphaKey,
            key("k42", ".", ".", ".", "π", "Pi", listOf(alt("Pi", "π", "Pi"), alt("Euler", "Euler")), kind = KeyKind.NUM),
            key("k41", "0", "0", "0", "10ⁿ", "*10^", listOf(alt("*10^", "10ⁿ", "*10^")), kind = KeyKind.NUM),
            key("k20", ",", ",", ",", ";", alts = listOf(alt(";", ";"), alt(":", ":"), alt("->", "→", "->"), alt("!=", "≠", "!="), alt("<=", "≤", "<=")), kind = KeyKind.CTRL),
            evalKey,
        ),
    )

    fun rows(tab: String): List<List<KeyDef>> {
        if (tab == "basic") return listOf(fixedRow) + basicRows
        val keys = if (tab == "fx") {
            functionPages.getValue("basic") + listOf(
                fn("f6", "cos"), fn("f7", "tan"), fn("f8", "exp", "e\u02e3"),
                fn("f9", "abs", "|x|"), fn("f10", "floor"),
                fn("f11", "ceil"), fn("f12", "round"), fn("f13", "log1p"),
                fn("f14", "gcd"), fn("f15", "lcm"), fn("f16", "binomial", "nCr"),
                key("f17", ",", ",", kind = KeyKind.CTRL),
            )
        } else {
            val page = functionPages.getValue(tab)
            page.take(15) + page.takeLast(2)
        }
        return listOf(fixedRow) + keys.take(15).chunked(columns) +
            listOf(listOf(alphaKey) + keys.drop(15) + listOf(catalogKey, evalKey))
    }

    val alphaRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m", "(", ")"),
        listOf("123", "_", "%", ",", "=", "⌫"),
    )
}
