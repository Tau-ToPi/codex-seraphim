package com.codexseraphim.oracle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OracleStateStoreTest {

    private class InMemoryStorage : OracleStateStore.KeyValueStorage {
        val values = LinkedHashMap<String, String>()
        override fun getString(key: String): String? = values[key]
        override fun putString(key: String, value: String) {
            values[key] = value
        }
    }

    @Test
    fun namespacesAreIsolatedAndUnknownDefaultsToOracle() {
        val storage = InMemoryStorage()
        val store = OracleStateStore(storage)

        assertNull(store.loadStateJson(OracleStateStore.NAMESPACE_ORACLE))
        assertNull(store.loadStateJson(OracleStateStore.NAMESPACE_CATALYST))
        assertNull(store.loadStateJson(OracleStateStore.NAMESPACE_SEKSSTJERNE))

        store.saveStateJson(OracleStateStore.NAMESPACE_ORACLE, """{"spread":"single"}""")
        store.saveStateJson(OracleStateStore.NAMESPACE_CATALYST, """{"mode":"hexagram"}""")
        store.saveStateJson(OracleStateStore.NAMESPACE_SEKSSTJERNE, """{"starView":"both"}""")

        assertEquals("""{"spread":"single"}""", store.loadStateJson(OracleStateStore.NAMESPACE_ORACLE))
        assertEquals("""{"mode":"hexagram"}""", store.loadStateJson(OracleStateStore.NAMESPACE_CATALYST))
        assertEquals("""{"starView":"both"}""", store.loadStateJson(OracleStateStore.NAMESPACE_SEKSSTJERNE))
        assertEquals("""{"spread":"single"}""", store.loadStateJson("unknown_tab"))
    }

    @Test
    fun themeModeDefaultsToNocturneAndFallsBackToLegacyOracleState() {
        val storage = InMemoryStorage()
        val store = OracleStateStore(storage)

        assertEquals("nocturne", store.loadThemeMode())

        // Legacy single-screen state with parchment theme
        store.saveStateJson(OracleStateStore.NAMESPACE_ORACLE, """{"themeMode":"parchment","spreadMode":"single"}""")
        assertEquals("parchment", store.loadThemeMode())

        // Explicit theme preference overrides legacy JSON
        store.saveThemeMode("nocturne")
        assertEquals("nocturne", store.loadThemeMode())
    }

    @Test
    fun languageModeDefaultsToAutoAndMigratesLegacyOracleState() {
        val storage = InMemoryStorage()
        val store = OracleStateStore(storage)

        assertEquals("auto", store.loadLanguageMode())

        // Legacy JSON containing languageMode
        store.saveStateJson(OracleStateStore.NAMESPACE_ORACLE, """{"languageMode": "de", "themeMode":"nocturne"}""")
        assertEquals("de", store.loadLanguageMode())

        // Explicit preference wins
        store.saveLanguageMode("da")
        assertEquals("da", store.loadLanguageMode())
    }

    @Test
    fun blankExplicitLanguageFallsBackToLegacyOrAuto() {
        val storage = InMemoryStorage()
        storage.putString(OracleStateStore.KEY_LANGUAGE_MODE, "   ")
        val store = OracleStateStore(storage)

        assertEquals("auto", store.loadLanguageMode())
    }
}
