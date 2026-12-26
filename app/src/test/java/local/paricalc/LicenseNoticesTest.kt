package local.paricalc

import local.paricalc.i18n.Strings
import local.paricalc.licenses.LicenseNotices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseNoticesTest {
    @Test
    fun inventoryCoversBundledRuntimeDependencies() {
        val ids = LicenseNotices.inventoryIds()
        listOf(
            "pari",
            "stix",
            "kotlin-stdlib",
            "kotlinx-coroutines",
            "jetbrains-annotations",
            "androidx-core",
            "androidx-activity",
            "androidx-lifecycle-runtime",
            "androidx-lifecycle-viewmodel",
            "androidx-savedstate",
            "compose-ui",
            "compose-ui-graphics",
            "compose-ui-text",
            "compose-ui-unit",
            "compose-ui-tooling-preview",
            "compose-foundation",
            "compose-runtime",
            "compose-animation",
            "compose-material3",
            "androidx-annotation",
            "androidx-collection",
            "androidx-autofill",
            "androidx-profileinstaller",
        ).forEach { id ->
            assertTrue("missing $id", ids.contains(id))
        }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun noticesIncludeRequiredLicenseTypesAndAreLocalized() {
        val en = LicenseNotices.entries("en", "SIL OPEN FONT LICENSE Version 1.1")
        val pari = en.first { it.id == "pari" }
        val stix = en.first { it.id == "stix" }
        val compose = en.first { it.id == "compose-material3" }
        assertEquals("GPL-2.0-or-later", pari.license)
        assertTrue(pari.body.contains("GPL-3.0"))
        assertEquals("SIL OFL 1.1", stix.license)
        assertTrue(stix.body.contains("STIX Fonts Project Authors"))
        assertTrue(stix.body.contains("SIL OPEN FONT LICENSE Version 1.1"))
        assertEquals("Apache-2.0", compose.license)
        assertTrue(LicenseNotices.entries("zh-CN", "").first { it.id == "stix" }.body.contains("键盘"))
        assertTrue(LicenseNotices.entries("fr", "").first { it.id == "pari" }.body.contains("logiciel libre"))
        assertEquals("Open Source Licenses", Strings.of("en").licensesTitle)
        assertEquals("开源许可", Strings.of("zh-CN").licensesTitle)
        assertEquals("Licences open source", Strings.of("fr").licensesTitle)
    }
}
