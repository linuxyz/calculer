package local.paricalc.ui.keyboard

enum class KeyKind { NUM, OP, FN, EQ, CTRL }

data class AltOption(
    val label: String,
    val insert: String,
)

data class KeyDef(
    val id: String,
    val label: String,
    val insert: String,
    val cornerHint: String? = null,
    val alts: List<AltOption> = emptyList(),
    val helpFn: String? = null,
    val kind: KeyKind = KeyKind.FN,
) {
    val canLongPress: Boolean
        get() = alts.isNotEmpty() || kind == KeyKind.FN || helpFn != null
}

object KeypadLayouts {
    val functionPages: Map<String, List<KeyDef>> = mapOf(
        "basic" to listOf(
            KeyDef("b1", "√", "sqrt(", "∛", listOf(AltOption("∛", "sqrtn("), AltOption("abs", "abs("), AltOption("floor", "floor("), AltOption("ceil", "ceil(")), helpFn = "sqrt"),
            KeyDef("b2", "x²", "^2", "xⁿ", listOf(AltOption("x³", "^3"), AltOption("xⁿ", "^"), AltOption("10ⁿ", "*10^"), AltOption("!", "!"))),
            KeyDef("b3", "π", "Pi", "I", listOf(AltOption("I", "I"), AltOption("Euler", "Euler"), AltOption("oo", "oo")), helpFn = "Pi"),
            KeyDef("b4", "sin", "sin(", "cos", listOf(AltOption("cos", "cos("), AltOption("tan", "tan("), AltOption("asin", "asin("), AltOption("acos", "acos("), AltOption("atan", "atan(")), helpFn = "sin"),
            KeyDef("b5", "ln", "log(", "eˣ", listOf(AltOption("exp", "exp("), AltOption("log10", "log("), AltOption("sinh", "sinh("), AltOption("cosh", "cosh(")), helpFn = "log"),
        ),
        "nt" to listOf(
            KeyDef("n1", "factor", "factor(", "·", listOf(AltOption("factorint", "factorint("), AltOption("factormod", "factormod("), AltOption("divisors", "divisors(")), helpFn = "factor"),
            KeyDef("n2", "isprime", "isprime(", "·", listOf(AltOption("nextprime", "nextprime("), AltOption("precprime", "precprime("), AltOption("primepi", "primepi(")), helpFn = "isprime"),
            KeyDef("n3", "Mod", "Mod(", "·", listOf(AltOption("lift", "lift("), AltOption("chinese", "chinese("), AltOption("znorder", "znorder(")), helpFn = "Mod"),
            KeyDef("n4", "gcd", "gcd(", "·", listOf(AltOption("gcdext", "gcdext("), AltOption("lcm", "lcm("), AltOption("contfrac", "contfrac(")), helpFn = "gcd"),
            KeyDef("n5", "φ(n)", "eulerphi(", "·", listOf(AltOption("moebius", "moebius("), AltOption("sigma", "sigma("), AltOption("znprimroot", "znprimroot(")), helpFn = "eulerphi"),
        ),
        "algebra" to listOf(
            KeyDef("a1", "roots", "polroots(", "·", listOf(AltOption("polrootsreal", "polrootsreal("), AltOption("polcyclo", "polcyclo("), AltOption("subst", "subst(")), helpFn = "polroots"),
            KeyDef("a2", "intnum", "intnum(", "·", listOf(AltOption("deriv", "deriv("), AltOption("solve", "solve("), AltOption("limitnum", "limitnum(")), helpFn = "intnum"),
            KeyDef("a3", "sum", "sum(", "·", listOf(AltOption("prod", "prod("), AltOption("sumnum", "sumnum("), AltOption("suminf", "suminf(")), helpFn = "sum"),
            KeyDef("a4", "ploth", "ploth(x=-10,10,", "·", listOf(AltOption("zeta", "zeta("), AltOption("gamma", "gamma("), AltOption("lfun", "lfun(")), helpFn = "ploth"),
            KeyDef("a5", "O(xⁿ)", "O(x^8)", "·", listOf(AltOption("O(x^16)", "O(x^16)"), AltOption("Ser", "Ser("), AltOption("truncate", "truncate("))),
        ),
        "matrix" to listOf(
            KeyDef("m1", "[ ; ]", "[1,2;3,5]", "·", listOf(AltOption("matid", "matid("), AltOption("matrix", "matrix("), AltOption("vector", "vector(")), helpFn = "matrix"),
            KeyDef("m2", "matdet", "matdet(", "·", listOf(AltOption("matrank", "matrank("), AltOption("charpoly", "charpoly("), AltOption("matsnf", "matsnf(")), helpFn = "matdet"),
            KeyDef("m3", "solve", "matsolve(", "·", listOf(AltOption("matker", "matker("), AltOption("matimage", "matimage("), AltOption("^(-1)", "^(-1)")), helpFn = "matsolve"),
            KeyDef("m4", "for", "for(k=1,10,", "·", listOf(AltOption("if", "if("), AltOption("while", "while("), AltOption("forprime", "forprime(p=2,100,"))),
            KeyDef("m5", "->", "->", "\\", listOf(AltOption("\\p ", "\\p "), AltOption("apply", "apply("), AltOption("select", "select("))),
        ),
    )

    val mainGrid: List<List<KeyDef>> = listOf(
        listOf(
            KeyDef("k00", "( )", "(", "[ ]", listOf(AltOption("[ ]", "["), AltOption("{ }", "{"), AltOption("[ ; ]", "[;]")), kind = KeyKind.CTRL),
            KeyDef("k01", "^", "^", "Mod", listOf(AltOption("Mod(", "Mod("), AltOption("^(-1)", "^(-1)"), AltOption("!", "!")), kind = KeyKind.OP),
            KeyDef("k02", "x", "x", "y", listOf(AltOption("y", "y"), AltOption("z", "z"), AltOption("t", "t"), AltOption("n", "n"), AltOption("k", "k"))),
            KeyDef("k03", "Ans", "__ANS__", "%", listOf(AltOption("%1", "%1"), AltOption("%2", "%2"), AltOption("%", "%"))),
            KeyDef("k04", "⌫", "__BACK__", "AC", listOf(AltOption("AC", "__CLEAR__")), kind = KeyKind.CTRL),
        ),
        listOf(
            KeyDef("k10", "AC", "__CLEAR__", kind = KeyKind.CTRL),
            KeyDef("k11", "7", "7", kind = KeyKind.NUM),
            KeyDef("k12", "8", "8", kind = KeyKind.NUM),
            KeyDef("k13", "9", "9", kind = KeyKind.NUM),
            KeyDef("k14", "÷", "/", "\\", listOf(AltOption("\\ (div)", "\\"), AltOption("% (rem)", "%")), kind = KeyKind.OP),
        ),
        listOf(
            KeyDef("k20", ",", ",", ";", listOf(AltOption(";", ";"), AltOption(":", ":"), AltOption("->", "->"))),
            KeyDef("k21", "4", "4", kind = KeyKind.NUM),
            KeyDef("k22", "5", "5", kind = KeyKind.NUM),
            KeyDef("k23", "6", "6", kind = KeyKind.NUM),
            KeyDef("k24", "×", "*", kind = KeyKind.OP),
        ),
        listOf(
            KeyDef("k30", "Mod", "Mod(", "·", listOf(AltOption("lift(", "lift("), AltOption("==", "=="), AltOption("!=", "!="), AltOption("<=", "<=")), helpFn = "Mod"),
            KeyDef("k31", "1", "1", kind = KeyKind.NUM),
            KeyDef("k32", "2", "2", kind = KeyKind.NUM),
            KeyDef("k33", "3", "3", kind = KeyKind.NUM),
            KeyDef("k34", "−", "-", kind = KeyKind.OP),
        ),
        listOf(
            KeyDef("k40", "abc", "__ABC__", kind = KeyKind.CTRL),
            KeyDef("k41", "0", "0", "10ⁿ", listOf(AltOption("10ⁿ", "*10^")), kind = KeyKind.NUM),
            KeyDef("k42", ".", ".", "π", listOf(AltOption("Pi", "Pi"), AltOption("Euler", "Euler")), kind = KeyKind.NUM),
            KeyDef("k43", "+", "+", kind = KeyKind.OP),
            KeyDef("k44", "=", "__EVAL__", "≈", listOf(AltOption("≈", "__EVAL_FLOAT__"), AltOption("==", "==")), kind = KeyKind.EQ),
        ),
    )

    val alphaRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m", "(", ")"),
        listOf("123", "_", "%", ",", "=", "⌫"),
    )
}
