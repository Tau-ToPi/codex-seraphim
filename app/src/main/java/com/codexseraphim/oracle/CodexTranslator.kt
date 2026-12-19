package com.codexseraphim.oracle

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/**
 * Lightweight, 100% managed-code auto-translator for static Danish UI/oracle text.
 * - Zero native .so binaries (guaranteed 16 KB page-size compliant for Google Play).
 * - Loads bundled offline seed dictionaries (assets/translations/da_to_<lang>.json) first.
 * - Persists per-language translation caches to internal app storage so previously
 *   translated screens work instantaneously offline on subsequent launches.
 * - Strictly anonymous requests (no cookies, no redirects, no personal notes).
 */
class CodexTranslator internal constructor(
    private val cacheDir: File,
    private val singleTranslator: ((text: String, targetLang: String) -> String?)? = null,
    private val executor: ExecutorService = Executors.newFixedThreadPool(4),
    private val bundledSeedLoader: ((targetLang: String) -> Map<String, String>)? = null,
) {

    constructor(context: Context) : this(
        cacheDir = File(context.applicationContext.filesDir, "translations"),
        bundledSeedLoader = { lang -> loadBundledAssetDictionary(context.applicationContext, lang) },
    )

    init {
        cacheDir.mkdirs()
    }

    private val memoryCaches = ConcurrentHashMap<String, ConcurrentHashMap<String, String>>()

    fun translateBatchAsync(
        targetLangRaw: String,
        texts: List<String>,
        onComplete: (translations: Map<String, String>, hadNetworkError: Boolean) -> Unit,
    ) {
        val targetLang = normalizeLangCode(targetLangRaw)
        if ((targetLang.isEmpty()) || (targetLang == SOURCE_LANG) || texts.isEmpty()) {
            onComplete(emptyMap(), false)
            return
        }

        if (executor.isShutdown) {
            onComplete(emptyMap(), false)
            return
        }

        try {
            executor.execute {
                val langCache = getOrLoadCache(targetLang)
                val result = LinkedHashMap<String, String>(texts.size)
                val missing = ArrayList<String>()
                val seenMissing = HashSet<String>()

                for (raw in texts) {
                    if (raw.isBlank() || (raw.length > MAX_SINGLE_TEXT_CHARS)) continue
                    val cached = langCache[raw]
                    if (cached != null) {
                        result[raw] = cached
                    } else if (seenMissing.add(raw) && (missing.size < MAX_BATCH_UNIQUE_ITEMS)) {
                        missing.add(raw)
                    }
                }

                var hadNetworkError = false
                var cacheUpdated = false

                if (missing.isNotEmpty()) {
                    val chunks = chunkStrings(missing)
                    for (chunk in chunks) {
                        if (Thread.currentThread().isInterrupted || executor.isShutdown) {
                            break
                        }
                        val translatedChunk = translateChunk(chunk, targetLang)
                        if (translatedChunk != null) {
                            for ((src, dst) in translatedChunk) {
                                result[src] = dst
                                if (langCache.size < MAX_CACHE_ENTRIES) {
                                    langCache[src] = dst
                                    cacheUpdated = true
                                }
                            }
                        } else {
                            // Circuit breaker: stop hammering offline/failing network for remaining chunks
                            hadNetworkError = true
                            break
                        }
                    }
                }

                if (cacheUpdated) {
                    saveCache(targetLang, langCache)
                }

                onComplete(result, hadNetworkError)
            }
        } catch (_: RejectedExecutionException) {
            onComplete(emptyMap(), false)
        }
    }

    internal fun chunkStrings(items: List<String>): List<List<String>> {
        val chunks = ArrayList<List<String>>()
        var current = ArrayList<String>()
        var currentLen = 0

        for (item in items) {
            val cleanLen = item.length + 4
            if (current.isNotEmpty() && ((currentLen + cleanLen > MAX_CHUNK_CHARS) || (current.size >= MAX_CHUNK_ITEMS))) {
                chunks.add(current)
                current = ArrayList()
                currentLen = 0
            }
            current.add(item)
            currentLen += cleanLen
        }
        if (current.isNotEmpty()) {
            chunks.add(current)
        }
        return chunks
    }

    internal fun translateChunk(chunk: List<String>, targetLang: String): Map<String, String>? {
        if (chunk.size == 1) {
            val single = translateSingle(chunk[0], targetLang) ?: return null
            return mapOf(chunk[0] to single)
        }

        // Only batch strings that contain no embedded newlines so line alignment is exact
        val canBatchByLine = chunk.all { !it.contains('\n') && !it.contains('\r') }
        if (canBatchByLine) {
            val joined = chunk.joinToString("\n")
            val translatedJoined = translateSingle(joined, targetLang)
            if (translatedJoined != null) {
                val lines = translatedJoined.split('\n')
                if (lines.size == chunk.size) {
                    val map = LinkedHashMap<String, String>(chunk.size)
                    for (i in chunk.indices) {
                        map[chunk[i]] = lines[i]
                    }
                    return map
                }
            }
        }

        // Fallback: translate items individually to guarantee exact mapping
        val map = LinkedHashMap<String, String>(chunk.size)
        var anySucceeded = false
        for (item in chunk) {
            val translated = translateSingle(item, targetLang)
            if (translated != null) {
                map[item] = translated
                anySucceeded = true
            }
        }
        return if (anySucceeded) map else null
    }

    private fun translateSingle(text: String, targetLang: String): String? {
        singleTranslator?.let { return it(text, targetLang) }
        var connection: HttpURLConnection? = null
        return try {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val encodedTarget = URLEncoder.encode(targetLang, "UTF-8")
            val endpoint =
                "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$SOURCE_LANG&tl=$encodedTarget&dt=t&q=$encodedText"
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android)")
                setRequestProperty("DNT", "1")
            }

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return null
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseTranslateResponse(body)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parseTranslateResponse(jsonBody: String): String? {
        return try {
            val root = JSONArray(jsonBody)
            val segments = root.optJSONArray(0) ?: return null
            val builder = StringBuilder()
            for (i in 0 until segments.length()) {
                val seg = segments.optJSONArray(i) ?: continue
                val piece = seg.optString(0, "")
                builder.append(piece)
            }
            val output = builder.toString()
            output.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrLoadCache(targetLang: String): ConcurrentHashMap<String, String> {
        return memoryCaches.computeIfAbsent(targetLang) {
            val map = ConcurrentHashMap<String, String>()
            // 1. Seed with any bundled offline dictionary shipped in app assets
            bundledSeedLoader?.invoke(targetLang)?.forEach { (k, v) ->
                if (k.isNotEmpty() && v.isNotEmpty()) {
                    map[k] = v
                }
            }
            // 2. Overlay persistent per-device cache
            val file = cacheFileFor(targetLang)
            if (file.exists()) {
                try {
                    val json = JSONObject(file.readText(Charsets.UTF_8))
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = json.optString(k, "")
                        if (v.isNotEmpty()) {
                            map[k] = v
                        }
                    }
                } catch (_: Exception) {
                    // Ignore corrupted cache; will rebuild cleanly
                }
            }
            map
        }
    }

    @Synchronized
    private fun saveCache(targetLang: String, map: Map<String, String>) {
        try {
            val json = JSONObject()
            for ((k, v) in map) {
                json.put(k, v)
            }
            val tmpFile = File(cacheDir, "da_to_$targetLang.tmp")
            val finalFile = cacheFileFor(targetLang)
            tmpFile.writeText(json.toString(), Charsets.UTF_8)
            if (!tmpFile.renameTo(finalFile)) {
                finalFile.writeText(json.toString(), Charsets.UTF_8)
                tmpFile.delete()
            }
        } catch (_: Exception) {
            // Non-fatal disk cache write failure
        }
    }

    private fun cacheFileFor(targetLang: String): File = File(cacheDir, "da_to_$targetLang.json")

    fun shutdown() {
        executor.shutdownNow()
    }

    companion object {
        private const val SOURCE_LANG = "da"
        private const val MAX_CHUNK_CHARS = 900
        private const val MAX_CHUNK_ITEMS = 18
        private const val MAX_BATCH_UNIQUE_ITEMS = 120
        private const val MAX_SINGLE_TEXT_CHARS = 1_800
        private const val MAX_CACHE_ENTRIES = 6_000
        private const val CONNECT_TIMEOUT_MS = 6_000
        private const val READ_TIMEOUT_MS = 8_000

        internal fun loadBundledAssetDictionary(context: Context, targetLang: String): Map<String, String> {
            val assetPath = "translations/da_to_$targetLang.json"
            return try {
                val raw = context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseDictionaryJson(raw)
            } catch (_: Exception) {
                emptyMap()
            }
        }

        internal fun parseDictionaryJson(rawJson: String): Map<String, String> {
            return try {
                val json = JSONObject(rawJson)
                val out = LinkedHashMap<String, String>(json.length())
                val keys = json.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = json.optString(k, "")
                    if (k.isNotEmpty() && v.isNotEmpty()) {
                        out[k] = v
                    }
                }
                out
            } catch (_: Exception) {
                emptyMap()
            }
        }

        fun normalizeLangCode(raw: String): String {
            val cleaned = raw.trim().lowercase(Locale.ROOT)
            if (cleaned.isEmpty()) return ""
            return when {
                cleaned == "zh-tw" || cleaned == "zh-hk" || cleaned == "zh-hant" -> "zh-TW"
                cleaned.startsWith("zh") -> "zh-CN"
                cleaned == "nb" || cleaned == "nn" -> "no"
                cleaned == "iw" -> "he"
                cleaned == "in" -> "id"
                else -> cleaned.substringBefore('-').substringBefore('_')
                    .replace(Regex("[^a-z]"), "")
            }
        }
    }
}
