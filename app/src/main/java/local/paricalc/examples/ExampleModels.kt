package local.paricalc.examples

data class LocalizedText(
    val zh: String,
    val en: String,
    val fr: String,
) {
    fun forLanguage(language: String): String {
        return when (normalize(language)) {
            "zh" -> zh
            "fr" -> fr
            else -> en
        }
    }

    companion object {
        fun normalize(language: String): String {
            val lower = language.lowercase()
            return when {
                lower.startsWith("zh") -> "zh"
                lower.startsWith("fr") -> "fr"
                else -> "en"
            }
        }
    }
}

data class ExampleValidation(
    val mode: String,
    val tol: Double? = null,
)

data class GpExample(
    val id: String,
    val function: String,
    val signature: String,
    val level: String,
    val tags: List<String>,
    val relatedFunctions: List<String>,
    val title: LocalizedText,
    val description: LocalizedText,
    val code: String,
    val expectedGp: String?,
    val validation: ExampleValidation,
    val isMatrix: Boolean,
    val isPlot: Boolean,
    val verifiedWithGp: Boolean,
    val notes: String? = null,
    val expectedBbox: List<Double>? = null,
    val categoryId: String = "",
)

data class ExampleCategory(
    val id: String,
    val file: String,
    val label: LocalizedText,
    val examples: List<GpExample>,
)

data class ExampleScript(
    val file: String,
    val title: LocalizedText,
    val level: String,
)

data class ExamplePack(
    val version: String,
    val languages: List<String>,
    val categories: List<ExampleCategory>,
    val scripts: List<ExampleScript>,
    val exampleCount: Int,
) {
    val examples: List<GpExample> = categories.flatMap { it.examples }

    fun findByFunction(name: String): List<GpExample> {
        val needle = name.trim()
        if (needle.isEmpty()) return emptyList()
        return examples.filter { example ->
            example.function.equals(needle, ignoreCase = true) ||
                example.relatedFunctions.any { it.equals(needle, ignoreCase = true) } ||
                example.id.equals(needle, ignoreCase = true)
        }
    }

    fun search(query: String, categoryId: String?, language: String): List<GpExample> {
        val q = query.trim().lowercase()
        return examples.filter { example ->
            val categoryOk = categoryId.isNullOrBlank() || categoryId == "all" || example.categoryId == categoryId
            if (!categoryOk) return@filter false
            if (q.isEmpty()) return@filter true
            example.function.lowercase().contains(q) ||
                example.signature.lowercase().contains(q) ||
                example.code.lowercase().contains(q) ||
                example.title.forLanguage(language).lowercase().contains(q) ||
                example.description.forLanguage(language).lowercase().contains(q) ||
                example.tags.any { it.lowercase().contains(q) } ||
                example.relatedFunctions.any { it.lowercase().contains(q) }
        }
    }

    fun knownFunctions(): Set<String> {
        val names = linkedSetOf<String>()
        examples.forEach { example ->
            if (example.function.isNotBlank() && example.function.all { it.isLetterOrDigit() || it == '_' }) {
                names += example.function
            }
            example.relatedFunctions.forEach { names += it }
        }
        names += listOf(
            "sin", "cos", "tan", "asin", "acos", "atan", "sqrt", "sqrtn", "log", "exp",
            "factor", "factorint", "isprime", "nextprime", "gcd", "matdet", "matsolve",
            "intnum", "ploth", "deriv", "polroots", "Mod", "lift", "eulerphi",
        )
        return names
    }
}
