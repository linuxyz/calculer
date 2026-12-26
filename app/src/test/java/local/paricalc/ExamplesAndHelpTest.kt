package local.paricalc

import local.paricalc.examples.AssetReader
import local.paricalc.examples.ExampleRepository
import local.paricalc.examples.LocalizedText
import local.paricalc.help.FunctionDetector
import local.paricalc.i18n.Strings
import local.paricalc.pari.MatrixFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExamplesAndHelpTest {
    private val pack by lazy {
        val root = sequenceOf(
            File("src/main/assets/examples"),
            File("app/src/main/assets/examples"),
            File("/agent/repos/calculer/app/src/main/assets/examples"),
        ).first { it.isDirectory }
        ExampleRepository(
            AssetReader { path ->
                val relative = path.removePrefix("examples/")
                File(root, relative).readText()
            },
        ).load()
    }

    @Test
    fun loadsFiftyOneLocalizedExamples() {
        assertEquals(51, pack.examples.size)
        assertEquals(7, pack.categories.size)
        val factor = pack.examples.first { it.id == "nt-factor" }
        assertTrue(factor.title.zh.isNotBlank())
        assertTrue(factor.title.en.isNotBlank())
        assertTrue(factor.title.fr.isNotBlank())
        assertEquals("zh", LocalizedText.normalize("zh-CN"))
        assertEquals("Factorisation d'un entier", pack.examples.first { it.id == "nt-factor" }.title.fr)
    }

    @Test
    fun searchAndFunctionLookupWork() {
        val hits = pack.search("factor", "all", "en")
        assertTrue(hits.any { it.function == "factor" })
        assertTrue(pack.findByFunction("matdet").isNotEmpty())
        assertEquals(4, pack.scripts.size)
    }

    @Test
    fun matrixParserReadsRawGpMatrices() {
        val grid = MatrixFormat.parse("[71,1;839,1;1471,1;6857,1]")
        assertNotNull(grid)
        assertEquals(4, grid!!.size)
        assertEquals(listOf("71", "1"), grid[0])
        val col = MatrixFormat.parse("[-2;1]")
        assertEquals(2, col!!.size)
        assertEquals(listOf("-2"), col[0])
    }

    @Test
    fun contextualFunctionDetectionUsesCursor() {
        val known = pack.knownFunctions()
        assertEquals("factor", FunctionDetector.functionAt("factor(2^64+1)", 3, known))
        assertEquals("matdet", FunctionDetector.functionAt("matdet(%2)", 8, known))
        assertEquals("sin", FunctionDetector.functionAt("1+sin(Pi/6)", 4, known))
        assertEquals("sin", FunctionDetector.functionAt("1+sin(Pi/6)", 5, known))
        assertEquals("Pi", FunctionDetector.functionAt("1+sin(Pi/6)", 6, known))
    }

    @Test
    fun i18nStringsCoverThreeLanguages() {
        assertEquals("Calculator", Strings.of("en").modeCalc)
        assertEquals("计算器", Strings.of("zh-CN").modeCalc)
        assertEquals("Calculatrice", Strings.of("fr").modeCalc)
        assertEquals("Settings", Strings.of("en").settingsTitle)
    }
}
