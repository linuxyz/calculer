package local.paricalc

import local.paricalc.docs.FileGpDocumentStore
import local.paricalc.docs.InMemoryGpDocumentStore
import local.paricalc.plot.SvgPlotParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SvgPlotParserTest {
    private val sample = """
        <svg width='960' height='640' version='1.1' xmlns='http://www.w3.org/2000/svg'>
        <polyline points='10.00,20.00 30.00,40.00 50.00,25.00' style='fill:none;stroke:#ff0000;'/>
        <line x1='0.00' y1='0.00' x2='10.00' y2='10.00' style='fill:none;stroke:#000000;'/>
        <text x='12.00000' y='18.00000' font-size='12' style='fill:#000000;'>1.0</text>
        </svg>
    """.trimIndent()

    @Test
    fun parsesPariPolylinePlot() {
        val plot = SvgPlotParser.parse(sample)
        assertNotNull(plot)
        assertEquals(960f, plot!!.width)
        assertTrue(plot.hasCurve)
        assertTrue(plot.elements.size >= 3)
        assertTrue(SvgPlotParser.isValidPlotSvg(sample))
    }

    @Test
    fun rejectsNonSvgText() {
        assertTrue(SvgPlotParser.parse("[-3, 3, -0.2, 1]") == null)
    }

    @Test
    fun documentStoreRoundTrip() {
        val store = InMemoryGpDocumentStore()
        store.save("demo", "ploth(x=-3,3,sin(x)/x)")
        assertEquals("demo.gp", store.listUserDocuments().single().name)
        assertEquals("ploth(x=-3,3,sin(x)/x)", store.read("demo.gp")!!.content)
        assertTrue(store.delete("demo.gp"))
        assertEquals("untitled.gp", FileGpDocumentStore.sanitize(" "))
    }
}
