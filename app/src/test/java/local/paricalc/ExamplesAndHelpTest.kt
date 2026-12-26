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
    private val examplesRoot = sequenceOf(
        File("src/main/assets/examples"),
        File("app/src/main/assets/examples"),
        File("/agent/repos/calculer/app/src/main/assets/examples"),
    ).first { it.isDirectory }

    private val repository = ExampleRepository(
        AssetReader { path ->
            val relative = path.removePrefix("examples/")
            File(examplesRoot, relative).readText()
        },
    )

    private val pack by lazy { repository.load() }

    @Test
    fun loadsLocalizedExamples() {
        assertEquals(56, pack.examples.size)
        assertEquals(8, pack.categories.size)
        assertEquals("1.1.0", pack.version)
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
        assertEquals(9, pack.scripts.size)
        assertEquals(
            listOf(
                "scripts/01_fermat_and_mersenne.gp",
                "scripts/02_matrix_workbench.gp",
                "scripts/03_riemann_and_primes_plot.gp",
                "scripts/04_elliptic_curve_tour.gp",
                "scripts/05_hardy_z_zeros.gp",
                "scripts/06_prime_race_li.gp",
                "scripts/07_fermat_elliptic_orbit.gp",
                "scripts/08_ramanujan_heegner_j.gp",
                "scripts/09_weierstrass_fractal.gp",
            ),
            pack.scripts.map { it.file },
        )
        pack.scripts.forEach { script ->
            assertTrue(repository.readScript(script).isNotBlank())
        }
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
