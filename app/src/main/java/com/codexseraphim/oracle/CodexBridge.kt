package com.codexseraphim.oracle

import android.webkit.JavascriptInterface
import org.json.JSONObject
import java.util.Locale

/**
 * JavaScript bridge exposed to each bundled Codex Seraphim tool WebView.
 * Kept from R8 stripping via app/src/main/keepRules/rules.keep.
 */
@Suppress("unused")
class CodexBridge(
    private val namespace: String,
    private val stateStore: OracleStateStore,
    private val onExportLogbook: (filename: String, content: String) -> Unit,
    private val onExportBackupJson: (filename: String, content: String) -> Unit = { _, _ -> },
    private val onImportBackupJson: () -> Unit = {},
    private val onThemeModeChanged: (themeMode: String) -> Unit,
    private val onLanguageModeChanged: (languageMode: String) -> Unit,
    private val onOpenTab: (tabName: String, phaseHint: String) -> Unit,
    private val onTranslateBatch: (requestId: Int, targetLang: String, textsJson: String) -> Unit,
    private val onRequestAudioFocus: () -> Unit,
    private val onAbandonAudioFocus: () -> Unit,
    private val onPerformHaptic: (type: String) -> Unit = {},
    private val onAppReady: () -> Unit,
) {

    @JavascriptInterface
    fun getAppState(): String {
        return stateStore.loadStateJson(namespace).orEmpty()
    }

    @JavascriptInterface
    fun setAppState(stateJson: String) {
        if (stateJson.length <= MAX_STATE_BYTES) {
            stateStore.saveStateJson(namespace, stateJson)
        }
    }

    @JavascriptInterface
    fun getSharedPrefs(): String {
        return JSONObject().apply {
            put("themeMode", stateStore.loadThemeMode())
            put("languageMode", stateStore.loadLanguageMode())
        }.toString()
    }

    @JavascriptInterface
    fun exportLogbook(filename: String, content: String) {
        if (content.length > MAX_EXPORT_BYTES) return
        onExportLogbook(sanitizeFilename(filename, DEFAULT_EXPORT_FILENAME), content)
    }

    @JavascriptInterface
    fun exportBackupJson(filename: String, content: String) {
        if (content.length > MAX_EXPORT_BYTES) return
        val sanitized = sanitizeFilename(filename, DEFAULT_BACKUP_FILENAME)
        val withExt = if (sanitized.endsWith(".json", ignoreCase = true)) {
            sanitized
        } else {
            "$sanitized.json".take(120)
        }
        onExportBackupJson(withExt, content)
    }

    @JavascriptInterface
    fun importBackupJson() {
        onImportBackupJson()
    }

    @JavascriptInterface
    fun setThemeMode(themeMode: String) {
        val normalized = if (themeMode == "parchment") "parchment" else "nocturne"
        stateStore.saveThemeMode(normalized)
        onThemeModeChanged(normalized)
    }

    @JavascriptInterface
    fun setLanguageMode(languageMode: String) {
        val normalized = languageMode.trim().take(16).ifEmpty { "auto" }
        stateStore.saveLanguageMode(normalized)
        onLanguageModeChanged(normalized)
    }

    @JavascriptInterface
    fun openTab(tabName: String, phaseHint: String) {
        val allowedTab = when (tabName.trim()) {
            "katalysator" -> "katalysator"
            "seksstjerne" -> "seksstjerne"
            else -> "oracle"
        }
        val safeHint = phaseHint.trim().take(128)
        onOpenTab(allowedTab, safeHint)
    }

    @JavascriptInterface
    fun getDeviceLanguage(): String {
        val locale = Locale.getDefault()
        val tag = locale.toLanguageTag()
        return CodexTranslator.normalizeLangCode(tag.ifEmpty { locale.language })
    }

    @JavascriptInterface
    fun translateBatch(requestId: Int, targetLang: String, textsJson: String) {
        if (textsJson.length > MAX_TRANSLATE_JSON_BYTES) return
        onTranslateBatch(requestId, targetLang.trim().take(16), textsJson)
    }

    @JavascriptInterface
    fun requestAudioFocus() {
        onRequestAudioFocus()
    }

    @JavascriptInterface
    fun abandonAudioFocus() {
        onAbandonAudioFocus()
    }

    @JavascriptInterface
    fun performHaptic(type: String) {
        val normalized = when (type.trim().lowercase(Locale.ROOT)) {
            "confirm" -> "confirm"
            "heavy" -> "heavy"
            else -> "tick"
        }
        onPerformHaptic(normalized)
    }

    @JavascriptInterface
    fun notifyAppReady() {
        onAppReady()
    }

    private fun sanitizeFilename(raw: String, fallback: String): String {
        return raw
            .trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(120)
            .ifEmpty { fallback }
    }

    companion object {
        const val JS_INTERFACE_NAME = "CodexAndroidBridge"
        private const val DEFAULT_EXPORT_FILENAME = "codex-seraphim-logbog.txt"
        private const val DEFAULT_BACKUP_FILENAME = "codex-seraphim-backup.json"
        private const val MAX_STATE_BYTES = 2 * 1024 * 1024 // 2 MB sanity cap
        private const val MAX_EXPORT_BYTES = 5 * 1024 * 1024 // 5 MB sanity cap
        private const val MAX_TRANSLATE_JSON_BYTES = 512 * 1024 // 512 KB sanity cap
    }
}
