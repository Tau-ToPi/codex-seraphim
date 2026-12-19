package com.codexseraphim.oracle

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Adversarial & high-concurrency stress test suite covering:
 * - Concurrent multi-thread translation bursts + atomic cache persistence
 * - Shutdown race safety (zero RejectedExecutionException)
 * - Offline circuit breaker on partial bundled-seed hits
 * - Deduplication & payload-amplification caps (10,000 duplicates, oversized items)
 * - Path traversal & hostile input sanitization across CodexBridge & CodexTranslator
 * - JS quoting safety for Unicode line separators (U+2028 / U+2029)
 * - Cross-tab shared preference precedence invariant
 */
class CodexStressTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun highConcurrencyMultiLanguageBurstMaintainsValidDiskCaches() {
        val cacheDir = tempFolder.newFolder("stress-concurrent")
        val langs = listOf("en", "de", "es", "fr", "ja", "ar")
        val translator = CodexTranslator(
            cacheDir = cacheDir,
            singleTranslator = { text, lang ->
                text.split('\n').joinToString("\n") { "[$lang]$it" }
            },
            executor = Executors.newFixedThreadPool(8),
        )

        val workerPool = Executors.newFixedThreadPool(16)
        val totalTasks = 120
        val latch = CountDownLatch(totalTasks)
        val unexpectedFailure = AtomicReference<Throwable?>(null)

        try {
            for (taskId in 0 until totalTasks) {
                workerPool.execute {
                    val lang = langs[taskId % langs.size]
                    val batch = (0 until 15).map { idx -> "Tekst ${(taskId + idx) % 40}" }
                    translator.translateBatchAsync(lang, batch) { result, hadErr ->
                        try {
                            assertFalse("Unexpected network error on task $taskId", hadErr)
                            for (item in batch) {
                                assertEquals("[$lang]$item", result[item])
                            }
                        } catch (t: Throwable) {
                            unexpectedFailure.compareAndSet(null, t)
                        } finally {
                            latch.countDown()
                        }
                    }
                }
            }

            assertTrue("Timed out waiting for concurrent translation burst", latch.await(15, TimeUnit.SECONDS))
            unexpectedFailure.get()?.let { throw AssertionError("Concurrent burst failed", it) }

            // Verify every persisted language cache on disk is intact, parseable JSON
            for (lang in langs) {
                val file = File(cacheDir, "da_to_$lang.json")
                assertTrue("Expected persisted cache file for $lang", file.isFile)
                val parsed = JSONObject(file.readText(Charsets.UTF_8))
                assertTrue("Expected cached entries for $lang", parsed.length() >= 20)
            }
        } finally {
            workerPool.shutdownNow()
            translator.shutdown()
        }
    }

    @Test
    fun offlineCircuitBreakerStopsAfterFirstFailingChunkWhilePreservingSeedHits() {
        val networkCalls = AtomicInteger(0)
        val translator = CodexTranslator(
            cacheDir = tempFolder.newFolder("stress-circuit-breaker"),
            singleTranslator = { _, _ ->
                networkCalls.incrementAndGet()
                null // Simulate offline / unreachable network
            },
            executor = Executors.newSingleThreadExecutor(),
            bundledSeedLoader = { lang ->
                if (lang == "en") {
                    mapOf("Orakel" to "Oracle", "Katalysator" to "Catalyst")
                } else {
                    emptyMap()
                }
            },
        )

        try {
            // 2 bundled seed hits + 55 uncached items (would normally be 4 chunks)
            val batch = buildList {
                add("Orakel")
                add("Katalysator")
                for (i in 1..55) add("Ikke-cached streng nummer $i med dansk indhold")
            }

            val latch = CountDownLatch(1)
            lateinit var resultMap: Map<String, String>
            var hadError = false

            translator.translateBatchAsync("en", batch) { map, err ->
                resultMap = map
                hadError = err
                latch.countDown()
            }

            assertTrue(latch.await(5, TimeUnit.SECONDS))
            assertTrue("Must report offline/network error even when seed hits exist", hadError)
            assertEquals("Oracle", resultMap["Orakel"])
            assertEquals("Catalyst", resultMap["Katalysator"])
            // Circuit breaker must abort after the first failing chunk (1 batch call + at most 18 single fallbacks = 19, far below 55+)
            assertTrue(
                "Circuit breaker failed to stop remaining chunks (network calls=${networkCalls.get()})",
                networkCalls.get() <= 20,
            )
        } finally {
            translator.shutdown()
        }
    }

    @Test
    fun shutdownRaceNeverThrowsRejectedExecutionException() {
        val translator = CodexTranslator(
            cacheDir = tempFolder.newFolder("stress-shutdown"),
            singleTranslator = { text, lang -> "[$lang]$text" },
            executor = Executors.newFixedThreadPool(2),
        )
        translator.shutdown()

        var callbackInvoked = false
        translator.translateBatchAsync("en", listOf("Orakel", "Engle")) { map, hadErr ->
            callbackInvoked = true
            assertTrue(map.isEmpty())
            assertFalse(hadErr)
        }
        assertTrue("Post-shutdown call must invoke callback cleanly without throwing", callbackInvoked)
    }

    @Test
    fun deduplicationAndCapsPreventPayloadAmplificationDoS() {
        val translatedDistinct = AtomicInteger(0)
        val translator = CodexTranslator(
            cacheDir = tempFolder.newFolder("stress-dos"),
            singleTranslator = { text, _ ->
                val lines = text.split('\n')
                translatedDistinct.addAndGet(lines.size)
                lines.joinToString("\n") { "EN:$it" }
            },
            executor = Executors.newSingleThreadExecutor(),
        )

        try {
            // 5,000 duplicates of 3 strings + 1 oversized 5,000-char string + 200 unique strings
            val hostileBatch = buildList {
                repeat(1_500) { add("Gentaget streng A") }
                repeat(1_500) { add("Gentaget streng B") }
                repeat(2_000) { add("   ") } // blanks must be ignored
                add("X".repeat(5_000)) // oversized single item must be dropped
                for (i in 1..200) add("Unik streng $i")
            }

            val latch = CountDownLatch(1)
            lateinit var res: Map<String, String>
            translator.translateBatchAsync("en", hostileBatch) { map, _ ->
                res = map
                latch.countDown()
            }

            assertTrue(latch.await(10, TimeUnit.SECONDS))
            // Cap is 120 unique items per batch
            assertTrue("Expected <= 120 translated unique strings, got ${translatedDistinct.get()}", translatedDistinct.get() <= 120)
            assertEquals("EN:Gentaget streng A", res["Gentaget streng A"])
            assertEquals("EN:Gentaget streng B", res["Gentaget streng B"])
            assertFalse("Oversized 5000-char string must be skipped", res.containsKey("X".repeat(5_000)))
        } finally {
            translator.shutdown()
        }
    }

    @Test
    fun hostileInputsCannotEscapeCacheDirectoryOrBreakJsQuoting() {
        val cacheDir = tempFolder.newFolder("stress-security")
        val attacks = listOf(
            "../../etc/passwd",
            "..\\..\\Windows\\System32",
            "en/../../evil",
            "da\u0000en",
            "<script>alert(1)</script>",
            "'; DROP TABLE users; --",
        )

        for (attack in attacks) {
            val normalized = CodexTranslator.normalizeLangCode(attack)
            assertFalse("Path separator survived normalization: $normalized", normalized.contains('/'))
            assertFalse("Backslash survived normalization: $normalized", normalized.contains('\\'))
            assertFalse("Dot survived normalization: $normalized", normalized.contains('.'))
            assertFalse("Null byte survived normalization", normalized.contains('\u0000'))
            val targetFile = File(cacheDir, "da_to_$normalized.json")
            assertEquals(cacheDir.canonicalPath, targetFile.parentFile?.canonicalPath)
        }

        // Verify quoteForJs safely neutralizes Unicode line separators (U+2028 / U+2029) & quotes
        val hostileJs = "Line1\u2028Line2\u2029\"</script><img onerror=alert(1)>"
        val quoted = MainActivity.quoteForJs(hostileJs)
        assertFalse("Raw U+2028 must be escaped", quoted.contains('\u2028'))
        assertFalse("Raw U+2029 must be escaped", quoted.contains('\u2029'))
        assertTrue(quoted.contains("\\u2028"))
        assertTrue(quoted.contains("\\u2029"))
    }

    @Test
    fun concurrentBridgeAndStateStoreOperationsStayIsolatedAndConsistent() {
        val threadSafeMap = ConcurrentHashMap<String, String>()
        val store = OracleStateStore(
            object : OracleStateStore.KeyValueStorage {
                override fun getString(key: String): String? = threadSafeMap[key]
                override fun putString(key: String, value: String) {
                    threadSafeMap[key] = value
                }
            },
        )

        val bridges = listOf(
            OracleStateStore.NAMESPACE_ORACLE,
            OracleStateStore.NAMESPACE_CATALYST,
            OracleStateStore.NAMESPACE_SEKSSTJERNE,
        ).map { ns ->
            CodexBridge(
                namespace = ns,
                stateStore = store,
                onExportLogbook = { _, _ -> },
                onThemeModeChanged = {},
                onLanguageModeChanged = {},
                onOpenTab = { _, _ -> },
                onTranslateBatch = { _, _, _ -> },
                onRequestAudioFocus = {},
                onAbandonAudioFocus = {},
                onAppReady = {},
            )
        }

        val pool = Executors.newFixedThreadPool(9)
        val latch = CountDownLatch(300)
        val failure = AtomicReference<Throwable?>(null)

        try {
            for (i in 0 until 300) {
                val bIdx = i % 3
                pool.execute {
                    try {
                        val b = bridges[bIdx]
                        b.setAppState("""{"tab":$bIdx,"seq":$i}""")
                        b.setThemeMode(if (i % 2 == 0) "parchment" else "nocturne")
                        b.setLanguageMode(if (i % 3 == 0) "en" else "de")
                        val prefs = JSONObject(b.getSharedPrefs())
                        assertTrue(prefs.getString("themeMode") in setOf("nocturne", "parchment"))
                        assertTrue(prefs.getString("languageMode") in setOf("en", "de"))
                    } catch (t: Throwable) {
                        failure.compareAndSet(null, t)
                    } finally {
                        latch.countDown()
                    }
                }
            }
            assertTrue(latch.await(10, TimeUnit.SECONDS))
            failure.get()?.let { throw AssertionError("Concurrent bridge stress failed", it) }

            // Each tab's namespace state must remain completely isolated
            assertTrue(bridges[0].getAppState().contains("\"tab\":0"))
            assertTrue(bridges[1].getAppState().contains("\"tab\":1"))
            assertTrue(bridges[2].getAppState().contains("\"tab\":2"))
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun indexHtmlGivesAuthoritativeSharedPrefsPrecedenceOverLegacyOracleState() {
        val direct = File("src/main/assets/www/index.html")
        val indexFile = if (direct.isFile) direct else File("app/src/main/assets/www/index.html")
        val html = indexFile.readText(Charsets.UTF_8)
        assertTrue(
            "index.html initApp must reconcile CodexCore.getSharedPrefs() after restoreState()",
            html.contains("window.CodexCore.getSharedPrefs()"),
        )
        val restorePos = html.indexOf("if (saved) restoreState(saved);")
        val sharedPos = html.indexOf("window.CodexCore.getSharedPrefs()")
        assertTrue("restoreState() must appear before getSharedPrefs() reconciliation", restorePos in 1 until sharedPos)
    }
}
