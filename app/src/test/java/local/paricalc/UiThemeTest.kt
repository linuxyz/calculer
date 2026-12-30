package local.paricalc

import local.paricalc.i18n.Strings
import local.paricalc.settings.ThemeMode
import local.paricalc.theme.ThemeCatalog
import local.paricalc.theme.ThemeColors
import local.paricalc.theme.ThemeFontFamily
import local.paricalc.theme.ThemeJson
import local.paricalc.theme.ThemePolarity
import local.paricalc.theme.ThemePresets
import local.paricalc.theme.UiTheme
import local.paricalc.ui.theme.contrastRatio
import local.paricalc.ui.theme.toTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiThemeTest {
    @Test
    fun jsonRoundTripPreservesPresetTokens() {
        ThemePresets.all.forEach { preset ->
            val encoded = ThemeJson.encode(preset)
            val decoded = ThemeJson.decode(encoded, fallbackMode = preset.mode)
            assertTrue(decoded.ok)
            assertFalse(decoded.usedFallback)
            val theme = decoded.theme!!
            assertEquals(preset.id, theme.id)
            assertEquals(preset.name, theme.name)
            assertEquals(preset.mode, theme.mode)
            assertEquals(preset.global, theme.global)
            assertEquals(preset.display, theme.display)
            assertEquals(preset.keyboard.digitBg, theme.keyboard.digitBg)
            assertEquals(preset.keyboard.landscapeOpacity, theme.keyboard.landscapeOpacity, 0.001f)
            assertEquals(preset.code, theme.code)
            assertTrue(encoded.contains("\"schemaVersion\": 1"))
            assertTrue(encoded.contains("\"mode\": \"${preset.mode.jsonName}\""))
        }
    }

    @Test
    fun invalidJsonIsRejected() {
        val empty = ThemeJson.decode("   ")
        assertFalse(empty.ok)
        val broken = ThemeJson.decode("{not json")
        assertFalse(broken.ok)
        val array = ThemeJson.decode("[1,2,3]")
        assertFalse(array.ok)
    }

    @Test
    fun partialAndInvalidFieldsFallBackToModeDefaults() {
        val json = """
            {
              "name": "Partial Dark",
              "mode": "dark",
              "global": { "accent": "not-a-color", "background": "#101010" },
              "display": { "inputFont": "comic", "inputSizeSp": 99 },
              "keyboard": { "landscapeOpacity": 0.2 }
            }
        """.trimIndent()
        val result = ThemeJson.decode(json, fallbackMode = ThemePolarity.LIGHT)
        assertTrue(result.ok)
        assertTrue(result.usedFallback)
        val theme = result.theme!!
        val dark = ThemePresets.midnightDark
        assertEquals(ThemePolarity.DARK, theme.mode)
        assertEquals("Partial Dark", theme.name)
        assertEquals("#101010", theme.global.background)
        assertEquals(dark.global.accent, theme.global.accent)
        assertEquals(dark.global.surface, theme.global.surface)
        assertEquals(dark.display.inputFont, theme.display.inputFont)
        assertEquals(UiTheme.INPUT_SIZE_MAX, theme.display.inputSizeSp)
        assertEquals(UiTheme.OPACITY_MIN, theme.keyboard.landscapeOpacity)
        assertEquals(dark.code.fontFamily, theme.code.fontFamily)
    }

    @Test
    fun missingModeUsesCallerFallback() {
        val result = ThemeJson.decode("""{"name":"No Mode","global":{"accent":"#112233"}}""", ThemePolarity.DARK)
        assertTrue(result.ok)
        val theme = result.theme!!
        assertEquals(ThemePolarity.DARK, theme.mode)
        assertEquals("#112233", theme.global.accent)
        assertEquals(ThemePresets.midnightDark.global.background, theme.global.background)
    }

    @Test
    fun presetsAreCompleteAndModeTagged() {
        assertEquals(14, ThemePresets.all.size)
        assertEquals(6, ThemePresets.all.count { it.mode == ThemePolarity.LIGHT })
        assertEquals(8, ThemePresets.all.count { it.mode == ThemePolarity.DARK })
        ThemePresets.all.forEach { theme ->
            assertTrue(theme.builtIn)
            assertTrue(ThemeColors.isValid(theme.global.background))
            assertTrue(ThemeColors.isValid(theme.global.surface))
            assertTrue(ThemeColors.isValid(theme.global.border))
            assertTrue(ThemeColors.isValid(theme.global.accent))
            assertTrue(ThemeColors.isValid(theme.display.inputColor))
            assertTrue(ThemeColors.isValid(theme.keyboard.actionBg))
            assertTrue(theme.keyboard.landscapeOpacity in UiTheme.OPACITY_MIN..UiTheme.OPACITY_MAX)
            assertTrue(theme.display.inputSizeSp in UiTheme.INPUT_SIZE_MIN..UiTheme.INPUT_SIZE_MAX)
            assertNotNull(ThemeFontFamily.fromJson(theme.code.fontFamily.jsonName))
        }
        assertEquals("Classic Light", ThemePresets.classicLight.name)
        assertEquals("Midnight Dark", ThemePresets.midnightDark.name)
        assertEquals("Paper Serif Light", ThemePresets.paperSerifLight.name)
        assertEquals("High Contrast Dark", ThemePresets.highContrastDark.name)
        assertEquals("Solarized Light", ThemePresets.solarizedLight.name)
        assertEquals("GitHub Light", ThemePresets.githubLight.name)
        assertEquals("Catppuccin Latte", ThemePresets.catppuccinLatte.name)
        assertEquals("Gruvbox Light", ThemePresets.gruvboxLight.name)
        assertEquals("Dracula", ThemePresets.dracula.name)
        assertEquals("Nord", ThemePresets.nord.name)
        assertEquals("Solarized Dark", ThemePresets.solarizedDark.name)
        assertEquals("Tokyo Night", ThemePresets.tokyoNight.name)
        assertEquals("Gruvbox Dark", ThemePresets.gruvboxDark.name)
        assertEquals("Monokai", ThemePresets.monokai.name)
        assertEquals(ThemeFontFamily.SERIF, ThemePresets.paperSerifLight.display.resultFont)
        assertEquals(ThemeFontFamily.SERIF, ThemePresets.paperSerifLight.keyboard.fontFamily)
        assertEquals(ThemeFontFamily.MATH, ThemePresets.classicLight.keyboard.fontFamily)
        assertEquals(ThemeFontFamily.MATH, ThemePresets.midnightDark.keyboard.fontFamily)
        assertEquals(ThemeFontFamily.MATH, ThemePresets.highContrastDark.keyboard.fontFamily)
        ThemePresets.all.filter { it.id != ThemePresets.PAPER_SERIF_LIGHT_ID }.forEach { preset ->
            assertEquals("Expected MATH default keyboard font for ${preset.id}", ThemeFontFamily.MATH, preset.keyboard.fontFamily)
        }
        assertEquals(ThemeFontFamily.MATH, ThemeFontFamily.fromJson("math"))
        assertEquals("math", ThemeFontFamily.MATH.jsonName)
    }

    @Test
    fun lightDarkAndSystemResolutionPicksMatchingTheme() {
        val custom = ThemePresets.classicLight.copy(
            id = "custom-night-paper",
            name = "Night Paper",
            mode = ThemePolarity.DARK,
            builtIn = false,
        )
        val catalog = listOf(custom)
        val light = ThemeCatalog.resolve(ThemeMode.LIGHT, systemDark = true, ThemePresets.PAPER_SERIF_LIGHT_ID, ThemePresets.MIDNIGHT_DARK_ID, catalog)
        assertEquals(ThemePresets.PAPER_SERIF_LIGHT_ID, light.id)
        val dark = ThemeCatalog.resolve(ThemeMode.DARK, systemDark = false, ThemePresets.CLASSIC_LIGHT_ID, custom.id, catalog)
        assertEquals(custom.id, dark.id)
        val systemDark = ThemeCatalog.resolve(ThemeMode.SYSTEM, systemDark = true, ThemePresets.CLASSIC_LIGHT_ID, ThemePresets.HIGH_CONTRAST_DARK_ID, catalog)
        assertEquals(ThemePresets.HIGH_CONTRAST_DARK_ID, systemDark.id)
        val systemLight = ThemeCatalog.resolve(ThemeMode.SYSTEM, systemDark = false, ThemePresets.CLASSIC_LIGHT_ID, ThemePresets.MIDNIGHT_DARK_ID, catalog)
        assertEquals(ThemePresets.CLASSIC_LIGHT_ID, systemLight.id)
        val mismatched = ThemeCatalog.resolve(ThemeMode.LIGHT, systemDark = false, ThemePresets.MIDNIGHT_DARK_ID, ThemePresets.MIDNIGHT_DARK_ID, catalog)
        assertEquals(ThemePresets.CLASSIC_LIGHT_ID, mismatched.id)
        val missing = ThemeCatalog.resolve(ThemeMode.DARK, systemDark = true, "nope", "missing", catalog)
        assertEquals(ThemePresets.MIDNIGHT_DARK_ID, missing.id)
    }

    @Test
    fun catalogJsonRoundTripKeepsCustomThemes() {
        val custom = ThemeCatalog.newFromBase(ThemePolarity.LIGHT, emptyList())
        val encoded = ThemeJson.encodeCatalog(listOf(custom, ThemePresets.classicLight))
        val decoded = ThemeJson.decodeCatalog(encoded)
        assertEquals(1, decoded.size)
        assertEquals(custom.id, decoded[0].id)
        assertEquals(custom.global.accent, decoded[0].global.accent)
        assertFalse(decoded[0].builtIn)
    }

    @Test
    fun themeStringsAreLocalized() {
        assertEquals("UI Theme", Strings.of("en").secUiTheme)
        assertEquals("界面主题", Strings.of("zh-CN").secUiTheme)
        assertEquals("Thème d'interface", Strings.of("fr").secUiTheme)
        assertEquals("Invalid JSON; theme was not imported", Strings.of("en").themeImportInvalid)
        assertTrue(Strings.of("zh-CN").themeImportInvalid.isNotBlank())
        assertTrue(Strings.of("fr").themeImportPartial.isNotBlank())
    }

    @Test
    fun cornerHintContrastMeetsWcagAaOnPresetFunctionKeys() {
        ThemePresets.all.forEach { preset ->
            val tokens = preset.toTokens()
            val ratio = contrastRatio(tokens.cornerHint, tokens.functionBg)
            assertTrue("${preset.id} corner hint contrast $ratio", ratio >= 4.5f)
        }
    }
}
