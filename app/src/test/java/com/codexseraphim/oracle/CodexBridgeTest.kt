package com.codexseraphim.oracle

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodexBridgeTest {

    private class FakeStorage : OracleStateStore.KeyValueStorage {
        private val map = LinkedHashMap<String, String>()
        override fun getString(key: String): String? = map[key]
        override fun putString(key: String, value: String) {
            map[key] = value
        }
    }

    private data class Harness(
        val store: OracleStateStore,
        val bridge: CodexBridge,
        var exported: Pair<String, String>? = null,
        var lastTheme: String? = null,
        var lastLanguage: String? = null,
        var lastTab: Pair<String, String>? = null,
        var lastTranslate: Triple<Int, String, String>? = null,
        var focusRequests: Int = 0,
        var focusAbandons: Int = 0,
        var appReadyCalls: Int = 0,
    )

    private fun createHarness(namespace: String = OracleStateStore.NAMESPACE_ORACLE): Harness {
        val store = OracleStateStore(FakeStorage())
        lateinit var harness: Harness
        val bridge = CodexBridge(
            namespace = namespace,
            stateStore = store,
            onExportLogbook = { f, c -> harness.exported = f to c },
            onThemeModeChanged = { harness.lastTheme = it },
            onLanguageModeChanged = { harness.lastLanguage = it },
            onOpenTab = { t, h -> harness.lastTab = t to h },
            onTranslateBatch = { id, lang, json -> harness.lastTranslate = Triple(id, lang, json) },
            onRequestAudioFocus = { harness.focusRequests++ },
            onAbandonAudioFocus = { harness.focusAbandons++ },
            onAppReady = { harness.appReadyCalls++ },
        )
        harness = Harness(store = store, bridge = bridge)
        return harness
    }

    @Test
    fun appStateRoundTripsAndRespectsSizeCap() {
        val h = createHarness(OracleStateStore.NAMESPACE_CATALYST)
        assertEquals("", h.bridge.getAppState())

        h.bridge.setAppState("""{"mode":"hexagram"}""")
        assertEquals("""{"mode":"hexagram"}""", h.bridge.getAppState())

        // Oversized payload (> 2 MB) must be ignored without overwriting valid state
        val oversized = "x".repeat(2 * 1024 * 1024 + 1)
        h.bridge.setAppState(oversized)
        assertEquals("""{"mode":"hexagram"}""", h.bridge.getAppState())
    }

    @Test
    fun exportLogbookSanitizesFilenamesAndEnforcesSizeCap() {
        val h = createHarness()

        h.bridge.exportLogbook("  ../../evil name?.txt  ", "Log indhold")
        assertEquals(".._.._evil_name_.txt", h.exported?.first)
        assertEquals("Log indhold", h.exported?.second)

        h.bridge.exportLogbook("   ", "Tomt navn fallback")
        assertEquals("codex-seraphim-logbog.txt", h.exported?.first)

        val longName = "a".repeat(200)
        h.bridge.exportLogbook(longName, "Længdebegrænset")
        assertEquals(120, h.exported?.first?.length)

        // Reset and verify >5 MB export is rejected
        h.exported = null
        val hugeContent = "z".repeat(5 * 1024 * 1024 + 1)
        h.bridge.exportLogbook("stor.txt", hugeContent)
        assertNull(h.exported)
    }

    @Test
    fun themeAndLanguageModesAreNormalizedAndExposedInSharedPrefs() {
        val h = createHarness()

        h.bridge.setThemeMode("parchment")
        assertEquals("parchment", h.lastTheme)

        h.bridge.setThemeMode("malicious_theme")
        assertEquals("nocturne", h.lastTheme)

        h.bridge.setLanguageMode("  da  ")
        assertEquals("da", h.lastLanguage)

        h.bridge.setLanguageMode("   ")
        assertEquals("auto", h.lastLanguage)

        h.bridge.setLanguageMode("12345678901234567890")
        assertEquals(16, h.lastLanguage?.length)

        h.bridge.setThemeMode("parchment")
        h.bridge.setLanguageMode("en")
        val prefs = JSONObject(h.bridge.getSharedPrefs())
        assertEquals("parchment", prefs.getString("themeMode"))
        assertEquals("en", prefs.getString("languageMode"))
    }

    @Test
    fun openTabEnforcesAllowlistAndCapsPhaseHint() {
        val h = createHarness()

        h.bridge.openTab("katalysator", "angel:engle-01")
        assertEquals("katalysator" to "angel:engle-01", h.lastTab)

        h.bridge.openTab("seksstjerne", "  incarnated  ")
        assertEquals("seksstjerne" to "incarnated", h.lastTab)

        h.bridge.openTab("javascript:alert(1)", "x".repeat(200))
        assertEquals("oracle", h.lastTab?.first)
        assertEquals(128, h.lastTab?.second?.length)
    }

    @Test
    fun translateBatchEnforcesPayloadCapAndTrimsTargetLang() {
        val h = createHarness()

        h.bridge.translateBatch(7, "  en-US  ", """["Hej"]""")
        assertEquals(Triple(7, "en-US", """["Hej"]"""), h.lastTranslate)

        h.lastTranslate = null
        h.bridge.translateBatch(8, "en", "a".repeat(512 * 1024 + 1))
        assertNull(h.lastTranslate)
    }

    @Test
    fun audioFocusAndAppReadyForwardToCallbacks() {
        val h = createHarness()

        h.bridge.requestAudioFocus()
        h.bridge.requestAudioFocus()
        h.bridge.abandonAudioFocus()
        h.bridge.notifyAppReady()

        assertEquals(2, h.focusRequests)
        assertEquals(1, h.focusAbandons)
        assertEquals(1, h.appReadyCalls)
        assertTrue(h.bridge.getDeviceLanguage().isNotEmpty())
    }

    @Test
    fun hapticsAndJsonBackupImportEnforceSanitizationAndAllowlist() {
        val store = OracleStateStore(FakeStorage())
        var lastBackup: Pair<String, String>? = null
        var importCalls = 0
        val haptics = ArrayList<String>()

        val bridge = CodexBridge(
            namespace = OracleStateStore.NAMESPACE_ORACLE,
            stateStore = store,
            onExportLogbook = { _, _ -> },
            onExportBackupJson = { f, c -> lastBackup = f to c },
            onImportBackupJson = { importCalls++ },
            onThemeModeChanged = {},
            onLanguageModeChanged = {},
            onOpenTab = { _, _ -> },
            onTranslateBatch = { _, _, _ -> },
            onRequestAudioFocus = {},
            onAbandonAudioFocus = {},
            onPerformHaptic = { haptics.add(it) },
            onAppReady = {},
        )

        bridge.exportBackupJson("  my backup  ", """{"savedReadings":[]}""")
        assertEquals("my_backup.json", lastBackup?.first)
        assertEquals("""{"savedReadings":[]}""", lastBackup?.second)

        lastBackup = null
        bridge.exportBackupJson("huge.json", "x".repeat(5 * 1024 * 1024 + 1))
        assertNull(lastBackup)

        bridge.importBackupJson()
        assertEquals(1, importCalls)

        bridge.performHaptic("CONFIRM")
        bridge.performHaptic("heavy")
        bridge.performHaptic("evil_unknown")
        assertEquals(listOf("confirm", "heavy", "tick"), haptics)
    }
}
