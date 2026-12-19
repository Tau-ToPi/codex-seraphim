package com.codexseraphim.oracle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Contract & asset integrity checks executed automatically with :app:testDebugUnitTest.
 * Catches broken SVG paths, missing CSP directives, privacy leaks, and native-JS bridge drift.
 */
class WebAssetsIntegrityTest {

    private fun appMainDir(): File {
        val direct = File("src/main")
        if (direct.isDirectory) return direct
        val fromRoot = File("app/src/main")
        if (fromRoot.isDirectory) return fromRoot
        error("Could not locate app/src/main from working dir: ${File(".").absolutePath}")
    }

    private fun wwwDir(): File = File(appMainDir(), "assets/www")

    @Test
    fun allThreeHtmlPagesExistDeclareStrictCspAndLoadSharedCore() {
        val pages = listOf("index.html", "katalysator.html", "seksstjerne.html")
        val requiredSnippets = listOf(
            "Content-Security-Policy",
            "style-src 'self' 'unsafe-inline';",
            "font-src 'self' data:;",
            "connect-src 'none'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'none'",
            """href="codex-tokens.css"""",
            """src="android-bridge.js"""",
            """src="codex-core.js"""",
            """src="codex-data.js"""",
            """src="auto-translate.js"""",
            """id="select-app-lang"""",
            """id="translate-status-pill"""",
            "window.__codexSyncFromHost",
        )

        for (page in pages) {
            val file = File(wwwDir(), page)
            assertTrue("Missing web entrypoint: $page", file.isFile)
            val content = file.readText(Charsets.UTF_8)
            for (snippet in requiredSnippets) {
                assertTrue("$page is missing required snippet: $snippet", content.contains(snippet))
            }
            assertFalse("$page must not load external Google Fonts", content.contains("fonts.googleapis.com"))
            assertFalse("$page must not allow external Google Font hosts", content.contains("fonts.gstatic.com"))
        }
    }

    @Test
    fun all65BespokeSvgCardPlatesExistAndAreValidSvg() {
        val angelsDir = File(wwwDir(), "img/angels")
        val cardsDir = File(wwwDir(), "img/cards")

        val expectedPaths = buildList {
            for (i in 1..13) add(File(angelsDir, "engle-%02d.svg".format(i)))
            for (prefix in listOf("daemoner", "mecha", "syner", "katastrofer")) {
                for (i in 1..13) add(File(cardsDir, "$prefix-%02d.svg".format(i)))
            }
        }

        assertEquals(65, expectedPaths.size)
        for (svg in expectedPaths) {
            assertTrue("Missing SVG card plate: ${svg.path}", svg.isFile)
            val text = svg.readText(Charsets.UTF_8)
            assertTrue("Invalid SVG header in ${svg.name}", text.contains("<svg"))
            assertTrue("Missing closing </svg> in ${svg.name}", text.contains("</svg>"))
        }
    }

    @Test
    fun everyReferencedLocalImagePathExistsOnDisk() {
        val sourceFiles = listOf(
            "index.html",
            "katalysator.html",
            "seksstjerne.html",
            "codex-data.js",
        ).map { File(wwwDir(), it) }

        val imgRegex = Regex("""img/[A-Za-z0-9_./-]+\.(?:svg|png|jpg|jpeg|webp)""")
        val referenced = linkedSetOf<String>()
        for (file in sourceFiles) {
            val content = file.readText(Charsets.UTF_8)
            imgRegex.findAll(content).forEach { referenced.add(it.value) }
        }

        assertTrue("Expected at least 15 literal image paths (angels + frontispiece/medallion), found ${referenced.size}", referenced.size >= 15)
        for (relPath in referenced) {
            val asset = File(wwwDir(), relPath)
            assertTrue("Broken image reference in web assets: $relPath", asset.isFile)
        }

        // Also verify all 65 dynamically resolved CARDS entries in index.html map to real SVGs
        val indexHtml = File(wwwDir(), "index.html").readText(Charsets.UTF_8)
        val cardIdRegex = Regex("""id:\s*[`'"]((?:engle|daemoner|mecha|syner|katastrofer)-\d{2})[`'"]""")
        val cardIds = cardIdRegex.findAll(indexHtml).map { it.groupValues[1] }.toSet()
        assertEquals("Expected all 65 card IDs in index.html", 65, cardIds.size)
        for (id in cardIds) {
            val rel = if (id.startsWith("engle-")) "img/angels/$id.svg" else "img/cards/$id.svg"
            assertTrue("Missing dynamically resolved SVG for card $id at $rel", File(wwwDir(), rel).isFile)
        }
    }

    @Test
    fun privacyAndLegacyBrandInvariantsHold() {
        val index = File(wwwDir(), "index.html").readText(Charsets.UTF_8)
        assertTrue(
            "Saved journal notes must carry data-no-translate=\"true\"",
            index.contains("""data-no-translate="true">${'$'}{escapeHtml(r.note)}"""),
        )
        assertTrue(
            "Saved journal timestamps must carry data-no-translate=\"true\"",
            index.contains("""data-no-translate="true">${'$'}{escapeHtml(r.timestamp)}"""),
        )

        val katalysator = File(wwwDir(), "katalysator.html").readText(Charsets.UTF_8)
        assertTrue(
            "#save-notice must carry data-no-translate=\"true\" so user constellation names never reach translation",
            Regex("""<p[^>]*id="save-notice"[^>]*data-no-translate="true"""").containsMatchIn(katalysator),
        )
        assertTrue(
            "Saved constellation titles must carry data-no-translate=\"true\"",
            katalysator.contains("""class="saved-title" data-no-translate="true">${'$'}{escapeHtml(item.name)}"""),
        )

        val autoTranslate = File(wwwDir(), "auto-translate.js").readText(Charsets.UTF_8)
        assertTrue("auto-translate.js must exclude TEXTAREA text nodes", autoTranslate.contains("TEXTAREA: true"))
        assertTrue("auto-translate.js must exclude INPUT text nodes", autoTranslate.contains("INPUT: true"))
        assertTrue("auto-translate.js must exclude contentEditable elements", autoTranslate.contains("isContentEditable"))
        assertTrue("auto-translate.js must honor data-no-translate=\"true\"", autoTranslate.contains("""getAttribute("data-no-translate") === "true""""))

        val mainActivity = File(appMainDir(), "java/com/codexseraphim/oracle/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue("MainActivity must disable WebView cookies", mainActivity.contains("setAcceptCookie(false)"))
        assertTrue("MainActivity must disable third-party cookies", mainActivity.contains("setAcceptThirdPartyCookies(this, false)"))
        assertTrue("MainActivity must enforce WebView privacy firewall", mainActivity.contains("Blocked by Codex Privacy Firewall"))

        val textAssets = wwwDir().listFiles { f -> f.isFile && (f.extension == "html" || f.extension == "js" || f.extension == "css") }.orEmpty()
        val externalUrlRegex = Regex("""https?://(?!www\.w3\.org/)""")
        for (file in textAssets) {
            val content = file.readText(Charsets.UTF_8)
            assertFalse(
                "Legacy 'Gemini Notebook' string found in ${file.name}",
                content.contains("Gemini Notebook", ignoreCase = true),
            )
            assertFalse(
                "Unexpected external URL found in ${file.name}",
                externalUrlRegex.containsMatchIn(content),
            )
        }
    }

    @Test
    fun bundledOfflineDictionariesAndAppShortcutsAreValid() {
        val bundledLangs = mapOf(
            "en" to "Oracle",
            "de" to "Orakel",
            "es" to "Oráculo",
            "fr" to "Oracle",
            "sv" to "Orakel",
        )
        for ((lang, expectedOracle) in bundledLangs) {
            val dictFile = File(appMainDir(), "assets/translations/da_to_$lang.json")
            assertTrue("Missing bundled offline dictionary: ${dictFile.path}", dictFile.isFile)
            val parsed = CodexTranslator.parseDictionaryJson(dictFile.readText(Charsets.UTF_8))
            assertTrue("Expected at least 50 bundled $lang translations, found ${parsed.size}", parsed.size >= 50)
            assertEquals("Unexpected Oracle translation for $lang", expectedOracle, parsed["Orakel"])
        }

        val shortcutsXml = File(appMainDir(), "res/xml/shortcuts.xml")
        assertTrue("Missing shortcuts.xml", shortcutsXml.isFile)
        val shortcutsText = shortcutsXml.readText(Charsets.UTF_8)
        assertTrue(shortcutsText.contains("draw_oracle_card"))
        assertTrue(shortcutsText.contains("open_catalyst"))
        assertTrue(shortcutsText.contains("open_seksstjerne"))

        val indexHtml = File(wwwDir(), "index.html").readText(Charsets.UTF_8)
        assertTrue("index.html missing JSON backup export", indexHtml.contains("function exportBackupJson()"))
        assertTrue("index.html missing JSON backup import hook", indexHtml.contains("window.__onCodexBackupImported"))
        assertTrue("index.html missing 1-click spread hint builder", indexHtml.contains("function buildSpreadPhaseHint()"))
    }

    @Test
    fun everyJavascriptInterfaceMethodInCodexBridgeIsWiredInAndroidBridgeJs() {
        val bridgeKt = File(appMainDir(), "java/com/codexseraphim/oracle/CodexBridge.kt").readText(Charsets.UTF_8)
        val bridgeJs = File(wwwDir(), "android-bridge.js").readText(Charsets.UTF_8)

        val methodRegex = Regex("""@JavascriptInterface\s+fun\s+([A-Za-z0-9_]+)\s*\(""")
        val kotlinMethods = methodRegex.findAll(bridgeKt).map { it.groupValues[1] }.toList()

        assertTrue("Expected at least 10 @JavascriptInterface methods, found ${kotlinMethods.size}", kotlinMethods.size >= 10)
        for (method in kotlinMethods) {
            assertTrue(
                "CodexBridge.$method is not referenced in android-bridge.js",
                bridgeJs.contains("bridge.$method"),
            )
        }
    }

    @Test
    fun harmonic111To666ScaleIsConsistentAndHasNoLegacyFrequencies() {
        val dataJs = File(wwwDir(), "codex-data.js").readText(Charsets.UTF_8)
        val expectedNotes = listOf(
            """id: "A"""" to "hz: 111.00",
            """id: "B"""" to "hz: 222.00",
            """id: "C"""" to "hz: 333.00",
            """id: "D"""" to "hz: 444.00",
            """id: "E"""" to "hz: 555.00",
            """id: "F"""" to "hz: 666.00",
        )
        for ((noteToken, hzToken) in expectedNotes) {
            assertTrue("codex-data.js missing $noteToken", dataJs.contains(noteToken))
            assertTrue("codex-data.js missing $hzToken", dataJs.contains(hzToken))
        }

        val legacyFreqs = listOf("747.56", "941.87", "997.88", "1120.08", "1257.25")
        val textAssets = wwwDir().listFiles { f -> f.isFile && (f.extension == "html" || f.extension == "js") }.orEmpty()
        for (file in textAssets) {
            val content = file.readText(Charsets.UTF_8)
            for (legacy in legacyFreqs) {
                assertFalse("Legacy frequency $legacy still present in ${file.name}", content.contains(legacy))
            }
        }
    }

    @Test
    fun seventhEyeTangentIsWiredAcrossCoreAndInstruments() {
        val coreJs = File(wwwDir(), "codex-core.js").readText(Charsets.UTF_8)
        assertTrue("codex-core.js missing computeEyeSynthesis", coreJs.contains("function computeEyeSynthesis"))
        assertTrue("codex-core.js missing computeEyeSynthesis export", coreJs.contains("computeEyeSynthesis: computeEyeSynthesis"))

        val seksstjerne = File(wwwDir(), "seksstjerne.html").readText(Charsets.UTF_8)
        assertTrue("seksstjerne.html missing #eye-key", seksstjerne.contains("""id="eye-key""""))
        assertTrue("seksstjerne.html missing #eye-synthesis-panel", seksstjerne.contains("""id="eye-synthesis-panel""""))
        assertTrue("seksstjerne.html missing playEyeKey()", seksstjerne.contains("function playEyeKey()"))
        assertTrue("seksstjerne.html missing stopEyeVoice()", seksstjerne.contains("function stopEyeVoice("))
        assertTrue("seksstjerne.html missing renderEyeKey()", seksstjerne.contains("function renderEyeKey()"))

        val katalysator = File(wwwDir(), "katalysator.html").readText(Charsets.UTF_8)
        assertTrue("katalysator.html missing playEyeKeyResonance()", katalysator.contains("function playEyeKeyResonance()"))
        assertTrue("katalysator.html missing stopCatalystEyeVoice()", katalysator.contains("function stopCatalystEyeVoice("))
        assertTrue("katalysator.html missing #core-eye-freq", katalysator.contains("""id="core-eye-freq""""))

        val glossary = File(wwwDir(), "glossary-data.js").readText(Charsets.UTF_8)
        assertTrue("glossary-data.js missing 7. Tangent i Øjet entry", glossary.contains("7. Tangent i Øjet"))
    }

    @Test
    fun multiPointOverlapStarsAndContributionEngineAreWired() {
        val coreJs = File(wwwDir(), "codex-core.js").readText(Charsets.UTF_8)
        for (token in listOf(
            "var STAR_POLYGONS",
            "function buildStarOverlapGeometry",
            "function getStarOverlapNeighbors",
            "function computeElementContribution"
        )) {
            assertTrue("codex-core.js missing $token", coreJs.contains(token))
        }

        val seksstjerne = File(wwwDir(), "seksstjerne.html").readText(Charsets.UTF_8)
        for (pts in listOf(5, 6, 7, 8)) {
            assertTrue("seksstjerne.html missing star selector for $pts points", seksstjerne.contains("""id="btn-star-$pts""""))
        }
        for (dropped in listOf(12, 13)) {
            assertFalse("seksstjerne.html should not contain star selector for $dropped points", seksstjerne.contains("""id="btn-star-$dropped""""))
        }
        assertTrue("seksstjerne.html missing #star-overlap-layers", seksstjerne.contains("""id="star-overlap-layers""""))
        assertTrue("seksstjerne.html missing #contribution-panel", seksstjerne.contains("""id="contribution-panel""""))
        assertTrue("seksstjerne.html missing renderContributionPanel()", seksstjerne.contains("function renderContributionPanel()"))

        val katalysator = File(wwwDir(), "katalysator.html").readText(Charsets.UTF_8)
        assertTrue("katalysator.html missing #catalyst-contribution-panel", katalysator.contains("""id="catalyst-contribution-panel""""))
        assertTrue("katalysator.html missing renderCatalystContribution()", katalysator.contains("function renderCatalystContribution()"))
    }
}
