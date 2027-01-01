package local.paricalc.session

import local.paricalc.HistoryCard
import local.paricalc.json.JsonLite
import local.paricalc.pari.EvalResult
import java.io.File

interface HistoryStore {
    fun load(): List<HistoryCard>
    fun save(history: List<HistoryCard>)
}

class FileHistoryStore(
    private val file: File,
) : HistoryStore {
    override fun load(): List<HistoryCard> {
        if (!file.isFile) return emptyList()
        return runCatching { HistoryJson.decode(file.readText()) }.getOrDefault(emptyList())
    }

    override fun save(history: List<HistoryCard>) {
        file.parentFile?.mkdirs()
        if (history.isEmpty()) {
            if (file.exists()) file.delete()
            return
        }
        file.writeText(HistoryJson.encode(history))
    }
}

class InMemoryHistoryStore(
    initial: List<HistoryCard> = emptyList(),
) : HistoryStore {
    private var current = initial
    override fun load(): List<HistoryCard> = current
    override fun save(history: List<HistoryCard>) {
        current = history
    }
}

object HistoryJson {
    fun encode(history: List<HistoryCard>): String {
        return JsonLite.stringify(
            mapOf(
                "version" to 1,
                "cards" to history.map { card -> encodeCard(card) },
            ),
        )
    }

    fun decode(text: String): List<HistoryCard> {
        if (text.isBlank()) return emptyList()
        val root = JsonLite.obj(JsonLite.parse(text))
        return JsonLite.arr(root["cards"]).mapNotNull { decodeCard(it) }
    }

    private fun encodeCard(card: HistoryCard): Map<String, Any?> {
        val result = card.result
        return mapOf(
            "id" to card.id,
            "input" to card.input,
            "fromRestoredSession" to card.fromRestoredSession,
            "result" to mapOf(
                "ok" to result.ok,
                "interrupted" to result.interrupted,
                "historyIndex" to result.historyIndex,
                "output" to result.output,
                "error" to result.error,
                "typeName" to result.typeName,
                "raw" to result.raw,
                "pretty" to result.pretty,
                "approx" to result.approx,
                "elapsedMs" to result.elapsedMs,
                "matrixRows" to result.matrixRows,
                "matrixCols" to result.matrixCols,
                "matrixCells" to result.matrixCells,
                "plotSvgs" to result.plotSvgs,
                "tex" to result.tex,
            ),
        )
    }

    private fun decodeCard(value: Any?): HistoryCard? {
        val obj = JsonLite.obj(value)
        val id = JsonLite.long(obj["id"], fallback = -1L)
        if (id < 0L) return null
        val resultObj = JsonLite.obj(obj["result"])
        val result = EvalResult(
            ok = JsonLite.bool(resultObj["ok"]),
            interrupted = JsonLite.bool(resultObj["interrupted"]),
            historyIndex = JsonLite.long(resultObj["historyIndex"]),
            output = JsonLite.str(resultObj["output"]),
            error = resultObj["error"] as? String,
            typeName = JsonLite.str(resultObj["typeName"]),
            raw = JsonLite.str(resultObj["raw"]),
            pretty = JsonLite.str(resultObj["pretty"]),
            approx = JsonLite.str(resultObj["approx"]),
            elapsedMs = JsonLite.num(resultObj["elapsedMs"]) ?: 0.0,
            matrixRows = JsonLite.num(resultObj["matrixRows"])?.toInt() ?: 0,
            matrixCols = JsonLite.num(resultObj["matrixCols"])?.toInt() ?: 0,
            matrixCells = JsonLite.arr(resultObj["matrixCells"]).map { JsonLite.str(it) },
            plotSvgs = JsonLite.arr(resultObj["plotSvgs"]).map { JsonLite.str(it) },
            tex = resultObj["tex"] as? String,
        )
        return HistoryCard(
            id = id,
            input = JsonLite.str(obj["input"]),
            result = result,
            fromRestoredSession = JsonLite.bool(obj["fromRestoredSession"], fallback = true),
        )
    }
}
