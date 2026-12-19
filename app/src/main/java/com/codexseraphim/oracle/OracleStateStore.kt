package com.codexseraphim.oracle

import android.content.Context
import androidx.core.content.edit

/**
 * Local durable persistence for Codex Seraphim (Oracle, Hexagram-Katalysator, Seksstjerne)
 * plus shared theme and language preferences. Backed by SharedPreferences and
 * included in Android Auto Backup rules.
 */
class OracleStateStore internal constructor(
    private val storage: KeyValueStorage,
) {

    constructor(context: Context) : this(
        SharedPrefsStorage(
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        ),
    )

    internal interface KeyValueStorage {
        fun getString(key: String): String?
        fun putString(key: String, value: String)
    }

    private class SharedPrefsStorage(
        private val prefs: android.content.SharedPreferences,
    ) : KeyValueStorage {
        override fun getString(key: String): String? = prefs.getString(key, null)
        override fun putString(key: String, value: String) {
            prefs.edit { putString(key, value) }
        }
    }

    fun loadStateJson(namespace: String = NAMESPACE_ORACLE): String? {
        return storage.getString(keyForNamespace(namespace))
    }

    fun saveStateJson(namespace: String = NAMESPACE_ORACLE, json: String) {
        storage.putString(keyForNamespace(namespace), json)
    }

    fun loadThemeMode(): String {
        storage.getString(KEY_THEME_MODE)?.let { return it }
        // Backwards compatibility with earlier single-screen oracle state
        val legacy = storage.getString(KEY_ORACLE_STATE)
        return if (legacy?.contains("\"themeMode\":\"parchment\"") == true) "parchment" else "nocturne"
    }

    fun saveThemeMode(themeMode: String) {
        storage.putString(KEY_THEME_MODE, themeMode)
    }

    fun loadLanguageMode(): String {
        val explicit = storage.getString(KEY_LANGUAGE_MODE)
        if (!explicit.isNullOrBlank()) return explicit
        // Backwards compatibility with earlier single-screen oracle state
        val legacy = storage.getString(KEY_ORACLE_STATE)
        val match = LEGACY_LANG_REGEX.find(legacy.orEmpty())
        return match?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "auto"
    }

    fun saveLanguageMode(languageMode: String) {
        storage.putString(KEY_LANGUAGE_MODE, languageMode)
    }

    private fun keyForNamespace(namespace: String): String {
        return when (namespace) {
            NAMESPACE_CATALYST -> KEY_CATALYST_STATE
            NAMESPACE_SEKSSTJERNE -> KEY_SEKSSTJERNE_STATE
            else -> KEY_ORACLE_STATE
        }
    }

    companion object {
        const val PREFS_NAME = "codex_seraphim_state"
        const val NAMESPACE_ORACLE = "oracle"
        const val NAMESPACE_CATALYST = "katalysator"
        const val NAMESPACE_SEKSSTJERNE = "seksstjerne"
        internal const val KEY_ORACLE_STATE = "oracle_state_v1"
        internal const val KEY_CATALYST_STATE = "katalysator_state_v1"
        internal const val KEY_SEKSSTJERNE_STATE = "seksstjerne_state_v1"
        internal const val KEY_THEME_MODE = "shared_theme_mode"
        internal const val KEY_LANGUAGE_MODE = "shared_language_mode"
        private val LEGACY_LANG_REGEX = Regex("\"languageMode\"\\s*:\\s*\"([^\"]+)\"")
    }
}
