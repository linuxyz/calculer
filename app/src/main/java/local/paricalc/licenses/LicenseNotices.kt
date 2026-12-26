package local.paricalc.licenses

data class LicenseEntry(
    val id: String,
    val title: String,
    val license: String,
    val body: String,
)

/**
 * Complete inventory of third-party runtime libraries and bundled assets
 * that ship in the Calculer APK. Test-only dependencies are excluded.
 */
object LicenseNotices {
    const val FONT_NAME = "STIX Two Math Regular"
    const val FONT_COPYRIGHT =
        "Copyright 2001-2021 The STIX Fonts Project Authors (https://github.com/stipub/stixfonts), with Reserved Font Name \"TM Math\"."

    fun entries(language: String, oflText: String): List<LicenseEntry> {
        val lang = when {
            language.startsWith("zh") -> "zh"
            language.startsWith("fr") -> "fr"
            else -> "en"
        }
        return bundled(lang, oflText) + kotlinRuntime(lang) + androidxRuntime(lang)
    }

    fun inventoryIds(): List<String> = entries("en", "").map { it.id }

    private fun bundled(lang: String, oflText: String): List<LicenseEntry> = listOf(
        LicenseEntry(
            id = "pari",
            title = "PARI/GP 2.19.1 (libpari + elldata)",
            license = "GPL-2.0-or-later",
            body = pariBody(lang),
        ),
        LicenseEntry(
            id = "stix",
            title = FONT_NAME,
            license = "SIL OFL 1.1",
            body = buildString {
                appendLine(FONT_COPYRIGHT)
                appendLine("Upstream: https://github.com/stipub/stixfonts (release v2.13 b171)")
                appendLine("Bundled as res/font/stix_two_math_regular.ttf")
                appendLine()
                appendLine(
                    when (lang) {
                        "zh" -> "用于键盘数学符号与 %n 结果显示。完整许可见下方 SIL Open Font License 1.1。"
                        "fr" -> "Utilisée pour les symboles du clavier et l'affichage des résultats %n. Texte intégral de la SIL Open Font License 1.1 ci-dessous."
                        else -> "Used for keypad math symbols and %n result display. Full SIL Open Font License 1.1 text follows."
                    },
                )
                appendLine()
                append(oflText.ifBlank { SIL_OFL_FALLBACK })
            },
        ),
    )

    private fun kotlinRuntime(lang: String): List<LicenseEntry> = listOf(
        apacheLib(
            id = "kotlin-stdlib",
            title = "Kotlin standard library",
            copyright = "Copyright JetBrains s.r.o. and Kotlin contributors",
            detail = "org.jetbrains.kotlin:kotlin-stdlib (Kotlin 2.5.0)",
            lang = lang,
        ),
        apacheLib(
            id = "kotlinx-coroutines",
            title = "kotlinx.coroutines-core / kotlinx.coroutines-android",
            copyright = "Copyright 2016-2026 JetBrains s.r.o. and contributors",
            detail = "org.jetbrains.kotlinx:kotlinx-coroutines-android 1.11.0 (and transitive kotlinx-coroutines-core)",
            lang = lang,
        ),
        apacheLib(
            id = "jetbrains-annotations",
            title = "JetBrains Java annotations",
            copyright = "Copyright JetBrains s.r.o.",
            detail = "org.jetbrains:annotations (transitive runtime of Kotlin / AndroidX)",
            lang = lang,
        ),
    )

    private fun androidxRuntime(lang: String): List<LicenseEntry> = listOf(
        apacheLib("androidx-core", "AndroidX Core KTX", ANDROIDX, "androidx.core:core-ktx 1.20.0", lang),
        apacheLib("androidx-activity", "AndroidX Activity / Activity Compose", ANDROIDX, "androidx.activity:activity-compose 1.13.1 (and transitive activity, activity-ktx)", lang),
        apacheLib("androidx-lifecycle-runtime", "AndroidX Lifecycle Runtime Compose", ANDROIDX, "androidx.lifecycle:lifecycle-runtime-compose 2.11.1 (and transitive lifecycle-runtime, lifecycle-runtime-ktx, lifecycle-common)", lang),
        apacheLib("androidx-lifecycle-viewmodel", "AndroidX Lifecycle ViewModel Compose", ANDROIDX, "androidx.lifecycle:lifecycle-viewmodel-compose 2.11.1 (and transitive lifecycle-viewmodel, lifecycle-viewmodel-ktx, lifecycle-viewmodel-savedstate)", lang),
        apacheLib("androidx-savedstate", "AndroidX SavedState", ANDROIDX, "androidx.savedstate:savedstate (transitive runtime of Activity / Lifecycle / Compose)", lang),
        apacheLib("compose-ui", "Jetpack Compose UI", ANDROIDX, "androidx.compose.ui:ui (Compose BOM 2026.12.00)", lang),
        apacheLib("compose-ui-graphics", "Jetpack Compose UI Graphics", ANDROIDX, "androidx.compose.ui:ui-graphics (Compose BOM 2026.12.00)", lang),
        apacheLib("compose-ui-text", "Jetpack Compose UI Text", ANDROIDX, "androidx.compose.ui:ui-text (transitive Compose BOM runtime)", lang),
        apacheLib("compose-ui-unit", "Jetpack Compose UI Unit", ANDROIDX, "androidx.compose.ui:ui-unit (transitive Compose BOM runtime)", lang),
        apacheLib("compose-ui-tooling-preview", "Jetpack Compose UI Tooling Preview", ANDROIDX, "androidx.compose.ui:ui-tooling-preview (Compose BOM 2026.12.00)", lang),
        apacheLib("compose-foundation", "Jetpack Compose Foundation", ANDROIDX, "androidx.compose.foundation:foundation (Compose BOM 2026.12.00)", lang),
        apacheLib("compose-runtime", "Jetpack Compose Runtime", ANDROIDX, "androidx.compose.runtime:runtime (transitive Compose BOM runtime)", lang),
        apacheLib("compose-animation", "Jetpack Compose Animation", ANDROIDX, "androidx.compose.animation:animation (transitive Compose / Material 3 runtime)", lang),
        apacheLib("compose-material3", "Jetpack Compose Material 3", ANDROIDX, "androidx.compose.material3:material3 (Compose BOM 2026.12.00)", lang),
        apacheLib("androidx-annotation", "AndroidX Annotation", ANDROIDX, "androidx.annotation:annotation (transitive runtime of AndroidX / Compose)", lang),
        apacheLib("androidx-collection", "AndroidX Collection", ANDROIDX, "androidx.collection:collection (transitive runtime of Compose)", lang),
        apacheLib("androidx-autofill", "AndroidX Autofill", ANDROIDX, "androidx.autofill:autofill (transitive runtime of Compose UI)", lang),
        apacheLib("androidx-profileinstaller", "AndroidX Profile Installer", ANDROIDX, "androidx.profileinstaller:profileinstaller (transitive runtime of Compose / Activity)", lang),
    )

    private fun apacheLib(
        id: String,
        title: String,
        copyright: String,
        detail: String,
        lang: String,
    ): LicenseEntry = LicenseEntry(
        id = id,
        title = title,
        license = "Apache-2.0",
        body = buildString {
            appendLine(copyright)
            appendLine(detail)
            appendLine()
            append(apacheNotice(lang))
        },
    )

    private fun pariBody(lang: String): String = when (lang) {
        "zh" -> PARI_ZH
        "fr" -> PARI_FR
        else -> PARI_EN
    }

    private fun apacheNotice(lang: String): String = when (lang) {
        "zh" -> APACHE_ZH
        "fr" -> APACHE_FR
        else -> APACHE_EN
    }

    private const val ANDROIDX = "Copyright The Android Open Source Project"

    private const val PARI_EN = """PARI/GP is developed by The PARI Group.
Copyright 2000-2025 The PARI Group.
Upstream: https://pari.math.u-bordeaux.fr/
Bundled artifacts: libpari (statically linked into libcalculer_jni.so) and assets/pari/elldata.

PARI is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 2 of the License, or (at your option) any later version (GPL-2.0-or-later).

Calculer links the PARI library and is distributed as a combined work under the GNU General Public License, version 3 (GPL-3.0).

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>."""

    private const val PARI_ZH = """PARI/GP 由 The PARI Group 开发。
Copyright 2000-2025 The PARI Group.
上游：https://pari.math.u-bordeaux.fr/
捆绑内容：静态链接进 libcalculer_jni.so 的 libpari，以及 assets/pari/elldata。

PARI 是自由软件：您可以按照自由软件基金会发布的 GNU 通用公共许可证第 2 版或（由您选择）任何更新版本（GPL-2.0-or-later）重新分发和/或修改它。

Calculer 链接 PARI 库，并作为组合作品以 GNU 通用公共许可证第 3 版（GPL-3.0）分发。

本程序基于实用目的分发，但不提供任何担保；甚至不包括适销性或特定用途适用性的默示担保。详见 GNU 通用公共许可证。

您应已随本程序收到一份 GNU 通用公共许可证。若未收到，请访问 <https://www.gnu.org/licenses/>。"""

    private const val PARI_FR = """PARI/GP est développé par The PARI Group.
Copyright 2000-2025 The PARI Group.
Projet : https://pari.math.u-bordeaux.fr/
Artefacts fournis : libpari (lié statiquement dans libcalculer_jni.so) et assets/pari/elldata.

PARI est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon les termes de la GNU General Public License publiée par la Free Software Foundation, soit la version 2 de la Licence, soit (à votre choix) toute version ultérieure (GPL-2.0-or-later).

Calculer lie la bibliothèque PARI et est distribué comme œuvre combinée sous la GNU General Public License, version 3 (GPL-3.0).

Ce programme est distribué dans l'espoir qu'il sera utile, mais SANS AUCUNE GARANTIE ; sans même la garantie implicite de QUALITÉ MARCHANDE ou d'ADÉQUATION À UN USAGE PARTICULIER. Voir la GNU General Public License pour plus de détails.

Vous devriez avoir reçu une copie de la GNU General Public License avec ce programme. Sinon, voir <https://www.gnu.org/licenses/>."""

    private const val APACHE_EN = """Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with the License. You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License."""

    private const val APACHE_ZH = """依据 Apache License, Version 2.0（“许可证”）授权；除非遵守该许可证，否则不得使用。您可在以下地址获取许可证副本：

    https://www.apache.org/licenses/LICENSE-2.0

除非适用法律要求或以书面形式同意，否则按许可证分发的软件按“原样”提供，不附带任何明示或默示的担保或条件。详见许可证中关于权限与限制的具体规定。"""

    private const val APACHE_FR = """Sous licence Apache, Version 2.0 (la « Licence ») ; vous ne pouvez utiliser ce fichier que conformément à la Licence. Vous pouvez obtenir une copie de la Licence à l'adresse

    https://www.apache.org/licenses/LICENSE-2.0

Sauf exigence de la loi applicable ou accord écrit, le logiciel distribué sous la Licence est distribué « EN L'ÉTAT », SANS GARANTIE NI CONDITION D'AUCUNE SORTE, explicite ou implicite. Voir la Licence pour le texte régissant les autorisations et limitations."""

    private const val SIL_OFL_FALLBACK = """This Font Software is licensed under the SIL Open Font License, Version 1.1.
The full license is available at https://scripts.sil.org/OFL and in licenses/OFL.txt."""
}
