package com.codexseraphim.oracle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class CodexTranslatorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun normalizeLangCodeHandlesRegionalAndLegacyAliases() {
        assertEquals("", CodexTranslator.normalizeLangCode("   "))
        assertEquals("en", CodexTranslator.normalizeLangCode("en-US"))
        assertEquals("da", CodexTranslator.normalizeLangCode("DA_dk"))
        assertEquals("zh-TW", CodexTranslator.normalizeLangCode("zh-TW"))
        assertEquals("zh-TW", CodexTranslator.normalizeLangCode("zh-HK"))
        assertEquals("zh-TW", CodexTranslator.normalizeLangCode("zh-Hant"))
        assertEquals("zh-CN", CodexTranslator.normalizeLangCode("zh-Hans"))
        assertEquals("zh-CN", CodexTranslator.normalizeLangCode("zh"))
        assertEquals("no", CodexTranslator.normalizeLangCode("nb"))
        assertEquals("no", CodexTranslator.normalizeLangCode("nn"))
        assertEquals("he", CodexTranslator.normalizeLangCode("iw"))
        assertEquals("id", CodexTranslator.normalizeLangCode("in"))
        assertEquals("fr", CodexTranslator.normalizeLangCode("fr123!"))
    }

    @Test
    fun parseTranslateResponseJoinsSegmentsAndRejectsMalformedJson() {
        val translator = CodexTranslator(
            cacheDir = tempFolder.newFolder("parse"),
            singleTranslator = { _, _ -> null },
            executor = Executors.newSingleThreadExecutor(),
        )
        try {
            val valid = """[[["Hello ","Hej ",null,null,10],["World","Verden",null,null,10]],null,"da"]"""
            assertEquals("Hello World", translator.parseTranslateResponse(valid))

            assertNull(translator.parseTranslateResponse("""[[["",""]]]"""))
            assertNull(translator.parseTranslateResponse("""{}"""))
            assertNull(translator.parseTranslateResponse("not-json"))
        } finally {
            translator.shutdown()
        }
    }

    @Test
    fun chunkStringsSplitsByItemCountAndCharacterBudget() {
        val translator = CodexTranslator(
            cacheDir = tempFolder.newFolder("chunk"),
            singleTranslator = { _, _ -> null },
            executor = Executors.newSingleThreadExecutor(),
        )
        try {
            val manyShort = (1..40).map { "Kort $it" }
            val chunksByCount = translator.chunkStrings(manyShort)
            assertEquals(3, chunksByCount.size)
            assertEquals(18, chunksByCount[0].size)
            assertEquals(18, chunksByCount[1].size)
            assertEquals(4, chunksByCount[2].size)

            val longItems = List(5) { "a".repeat(400) }
            val chunksByChars = translator.chunkStrings(longItems)
            assertTrue(chunksByChars.size >= 3)
            assertEquals(5, chunksByChars.sumOf { it.size })
        } finally {
            translator.shutdown()
        }
    }

    @Test
    fun translateBatchAsyncSkipsSourceLangAndEmptyRequests() {
        val networkCalls = AtomicInteger(0)
        val translator = CodexTranslator(
            cacheDir = tempFolder.newFolder("noop"),
            singleTranslator = { _, _ ->
                networkCalls.incrementAndGet()
                "should-not-run"
            },
            executor = Executors.newSingleThreadExecutor(),
        )
        try {
            var called = false
            translator.translateBatchAsync("da", listOf("Orakel")) { map, err ->
                called = true
                assertTrue(map.isEmpty())
                assertFalse(err)
            }
            assertTrue(called)

            var emptyCalled = false
            translator.translateBatchAsync("en", emptyList()) { map, err ->
                emptyCalled = true
                assertTrue(map.isEmpty())
                assertFalse(err)
            }
            assertTrue(emptyCalled)
            assertEquals(0, networkCalls.get())
        } finally {
            translator.shutdown()
        }
    }

    @Test
    fun translateBatchAsyncBatchesLinesPersistsDiskCacheAndReloadsOffline() {
        val cacheDir = tempFolder.newFolder("persist")
        val calls = AtomicInteger(0)

        val first = CodexTranslator(
            cacheDir = cacheDir,
            singleTranslator = { text, lang ->
                calls.incrementAndGet()
                text.split('\n').joinToString("\n") { "[$lang]$it" }
            },
            executor = Executors.newSingleThreadExecutor(),
        )
        try {
            val latch1 = CountDownLatch(1)
            lateinit var res1: Map<String, String>
            var err1 = true
            first.translateBatchAsync("en-US", listOf("Orakel", "Geometri")) { map, hadErr ->
                res1 = map
                err1 = hadErr
                latch1.countDown()
            }
            assertTrue(latch1.await(5, TimeUnit.SECONDS))
            assertFalse(err1)
            assertEquals(mapOf("Orakel" to "[en]Orakel", "Geometri" to "[en]Geometri"), res1)
            // Batched in a single newline-joined request
            assertEquals(1, calls.get())
        } finally {
            first.shutdown()
        }

        // Second instance with network disabled must serve both entries from disk cache
        val second = CodexTranslator(
            cacheDir = cacheDir,
            singleTranslator = { _, _ ->
                throw AssertionError("Network should not be called when disk cache hits")
            },
            executor = Executors.newSingleThreadExecutor(),
        )
        try {
            val latch2 = CountDownLatch(1)
            lateinit var res2: Map<String, String>
            var err2 = true
            second.translateBatchAsync("en", listOf("Orakel", "Geometri")) { map, hadErr ->
                res2 = map
                err2 = hadErr
                latch2.countDown()
            }
            assertTrue(latch2.await(5, TimeUnit.SECONDS))
            assertFalse(err2)
            assertEquals(mapOf("Orakel" to "[en]Orakel", "Geometri" to "[en]Geometri"), res2)
        } finally {
            second.shutdown()
        }
    }

    @Test
    fun translateBatchAsyncFallsBackPerItemForMultilineAndRecoversFromCorruptCache() {
        val cacheDir = tempFolder.newFolder("corrupt")
        File(cacheDir, "da_to_de.json").writeText("{corrupted json!!!")

        val calls = AtomicInteger(0)
        val translator = CodexTranslator(
            cacheDir = cacheDir,
            singleTranslator = { text, _ ->
                calls.incrementAndGet()
                "DE:$text"
            },
            executor = Executors.newSingleThreadExecutor(),
        )
        try {
            val latch = CountDownLatch(1)
            lateinit var res: Map<String, String>
            var err = true
            translator.translateBatchAsync("de", listOf("Linje1\nLinje2", "Enkelt")) { map, hadErr ->
                res = map
                err = hadErr
                latch.countDown()
            }
            assertTrue(latch.await(5, TimeUnit.SECONDS))
            assertFalse(err)
            assertEquals(2, calls.get()) // Embedded newline prevents line batching
            assertEquals("DE:Linje1\nLinje2", res["Linje1\nLinje2"])
            assertEquals("DE:Enkelt", res["Enkelt"])
        } finally {
            translator.shutdown()
        }
    }

    @Test
    fun translateBatchAsyncReportsNetworkErrorWhenRemoteFails() {
        val translator = CodexTranslator(
            cacheDir = tempFolder.newFolder("offline"),
            singleTranslator = { _, _ -> null },
            executor = Executors.newSingleThreadExecutor(),
        )
        try {
            val latch = CountDownLatch(1)
            var err = false
            lateinit var res: Map<String, String>
            translator.translateBatchAsync("es", listOf("Orakel")) { map, hadErr ->
                res = map
                err = hadErr
                latch.countDown()
            }
            assertTrue(latch.await(5, TimeUnit.SECONDS))
            assertTrue(err)
            assertTrue(res.isEmpty())
        } finally {
            translator.shutdown()
        }
    }

    @Test
    fun translateBatchAsyncServesBundledSeedDictionaryOfflineWithoutNetwork() {
        val networkCalls = AtomicInteger(0)
        val translator = CodexTranslator(
            cacheDir = tempFolder.newFolder("seed"),
            singleTranslator = { _, _ ->
                networkCalls.incrementAndGet()
                null
            },
            executor = Executors.newSingleThreadExecutor(),
            bundledSeedLoader = { lang ->
                if (lang == "en") mapOf("Orakel" to "Oracle", "Pergament" to "Parchment") else emptyMap()
            },
        )
        try {
            val latch = CountDownLatch(1)
            var err = true
            lateinit var res: Map<String, String>
            translator.translateBatchAsync("en-GB", listOf("Orakel", "Pergament")) { map, hadErr ->
                res = map
                err = hadErr
                latch.countDown()
            }
            assertTrue(latch.await(5, TimeUnit.SECONDS))
            assertFalse(err)
            assertEquals(0, networkCalls.get())
            assertEquals(mapOf("Orakel" to "Oracle", "Pergament" to "Parchment"), res)
        } finally {
            translator.shutdown()
        }
    }

    @Test
    fun presetBottomTabLabelsCoverForeignLanguages() {
        assertEquals(Triple("Orakel", "Katalysator", "Seksstjerne"), MainActivity.resolvePresetTabLabels("da"))
        assertEquals(Triple("Oracle", "Catalyst", "Hexic 666"), MainActivity.resolvePresetTabLabels("en"))
        assertEquals(Triple("Orakel", "Katalysator", "Hexagramm"), MainActivity.resolvePresetTabLabels("de"))
        assertEquals(Triple("Oráculo", "Catalizador", "Estrella 666"), MainActivity.resolvePresetTabLabels("es"))
        assertEquals(Triple("オラクル", "触媒", "六芒星"), MainActivity.resolvePresetTabLabels("ja"))
        assertEquals(Triple("أوراكل", "محفّز", "نجمة 666"), MainActivity.resolvePresetTabLabels("ar"))
        assertNull(MainActivity.resolvePresetTabLabels("xx"))
    }
}
