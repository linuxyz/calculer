package local.paricalc.examples

import local.paricalc.json.JsonLite

fun interface AssetReader {
    fun read(path: String): String
}

class ExampleRepository(
    private val reader: AssetReader,
    private val root: String = "examples",
) {
    fun load(): ExamplePack {
        val manifest = JsonLite.obj(JsonLite.parse(reader.read("$root/manifest.json")))
        val languages = JsonLite.arr(manifest["languages"]).map { JsonLite.str(it) }
        val scripts = JsonLite.arr(manifest["scripts"]).map { item ->
            val obj = JsonLite.obj(item)
            ExampleScript(
                file = JsonLite.str(obj["file"]),
                title = localized(obj["label"] ?: obj["title"]),
                level = JsonLite.str(obj["level"], "basic"),
            )
        }
        val categories = JsonLite.arr(manifest["categories"]).map { item ->
            val meta = JsonLite.obj(item)
            val file = JsonLite.str(meta["file"])
            val categoryJson = JsonLite.obj(JsonLite.parse(reader.read("$root/$file")))
            val categoryId = JsonLite.str(categoryJson["category"], JsonLite.str(meta["id"]))
            val examples = JsonLite.arr(categoryJson["examples"]).map { raw ->
                parseExample(JsonLite.obj(raw), categoryId)
            }
            ExampleCategory(
                id = categoryId,
                file = file,
                label = localized(categoryJson["label"] ?: meta["label"]),
                examples = examples,
            )
        }
        return ExamplePack(
            version = JsonLite.str(manifest["version"], "1.0.0"),
            languages = languages.ifEmpty { listOf("zh", "en", "fr") },
            categories = categories,
            scripts = scripts,
            exampleCount = JsonLite.num(manifest["example_count"])?.toInt() ?: categories.sumOf { it.examples.size },
        )
    }

    fun readScript(script: ExampleScript): String {
        val path = if (script.file.startsWith("scripts/")) "$root/${script.file}" else "$root/scripts/${script.file}"
        return reader.read(path)
    }

    private fun parseExample(obj: Map<String, Any?>, categoryId: String): GpExample {
        val validation = JsonLite.obj(obj["validation"])
        val bbox = JsonLite.arr(obj["expected_bbox"]).mapNotNull { JsonLite.num(it) }
        return GpExample(
            id = JsonLite.str(obj["id"]),
            function = JsonLite.str(obj["function"]),
            signature = JsonLite.str(obj["signature"]),
            level = JsonLite.str(obj["level"], "basic"),
            tags = JsonLite.arr(obj["tags"]).map { JsonLite.str(it) },
            relatedFunctions = JsonLite.arr(obj["related_functions"]).map { JsonLite.str(it) },
            title = localized(obj["title"]),
            description = localized(obj["description"]),
            code = JsonLite.str(obj["code"]),
            expectedGp = obj["expected_gp"]?.let { JsonLite.str(it) },
            validation = ExampleValidation(
                mode = JsonLite.str(validation["mode"], "exact"),
                tol = JsonLite.num(validation["tol"]),
            ),
            isMatrix = JsonLite.bool(obj["is_matrix"]),
            isPlot = JsonLite.bool(obj["is_plot"]),
            verifiedWithGp = JsonLite.bool(obj["verified_with_gp"]),
            notes = obj["notes"]?.let { JsonLite.str(it) },
            expectedBbox = bbox.ifEmpty { null },
            categoryId = categoryId,
        )
    }

    private fun localized(value: Any?): LocalizedText {
        val obj = JsonLite.obj(value)
        return LocalizedText(
            zh = JsonLite.str(obj["zh"]),
            en = JsonLite.str(obj["en"]),
            fr = JsonLite.str(obj["fr"]),
        )
    }
}
