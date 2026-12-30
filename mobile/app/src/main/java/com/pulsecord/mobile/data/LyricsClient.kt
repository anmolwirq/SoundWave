package com.pulsecord.mobile.data

import android.content.Context
import android.content.SharedPreferences
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.util.Locale

/**
 * Default zero-login, zero-API-key time-synced lyrics provider powered by LRCLIB.
 * - Normalizes track_name & artist_name (strips "(Official Video)", "(From ...)", "[Lyrics]", etc.).
 * - Tries /api/get first (with duration), falls back to /api/search?q=... on miss/404.
 * - Distinguishes syncedLyrics ([mm:ss.xx] LRC), plainLyrics, instrumental, and not-found.
 * - Caches BOTH hits and misses in memory (LruCache) + disk (SharedPreferences) so replays are instant.
 */
object LyricsClient {
    private const val PREFS_NAME = "pulsecord_lyrics_cache"
    private const val MAX_CACHE_ENTRIES = 80
    private const val MISS_TTL_MS = 24L * 60 * 60 * 1000L // re-check misses after 24h

    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")
    private val parenNoise = Regex("""\s*[\(\[](?:official|music|lyric|lyrics|audio|video|hd|4k|full|from|feat\.?|ft\.?|mv|visualizer|remix\s*audio)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE)
    private val multiSpace = Regex("""\s+""")

    private val memCache = LruCache<String, LyricsResult>(MAX_CACHE_ENTRIES)
    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun clearCache() {
        memCache.evictAll()
        prefs?.edit()?.clear()?.apply()
    }

    suspend fun fetch(track: Track): LyricsResult = withContext(Dispatchers.IO) {
        if (track.isLive || track.title.isBlank()) return@withContext LyricsResult()

        val normTitle = normalizeTitle(track.title)
        val normArtist = normalizeArtist(track.artist)
        val durationSec = (track.durationMs / 1000L).toInt()
        val cacheKey = "${normTitle.lowercase(Locale.US)}|${normArtist.lowercase(Locale.US)}|$durationSec"

        // 1. Fast in-memory hit (includes cached misses & instrumental flags)
        memCache.get(cacheKey)?.let { return@withContext it }

        // 2. Persistent disk hit
        readDisk(cacheKey)?.let {
            memCache.put(cacheKey, it)
            return@withContext it
        }

        // 3. LRCLIB /api/get exact lookup
        val exactUrl = buildString {
            append("https://lrclib.net/api/get?track_name=").append(enc(normTitle))
            if (normArtist.isNotBlank()) append("&artist_name=").append(enc(normArtist))
            if (durationSec > 0) append("&duration=").append(durationSec)
        }
        runCatching {
            val raw = Network.getString(exactUrl)
            val result = parseLrclibObject(Network.json.parseToJsonElement(raw).jsonObject)
            if (result != null) {
                store(cacheKey, result)
                return@withContext result
            }
        }

        // 4. LRCLIB /api/search?q=... fallback when /api/get returns 404 or empty
        val queries = listOfNotNull(
            "$normTitle $normArtist".trim().takeIf { it.isNotBlank() },
            normTitle.takeIf { it.isNotBlank() && it != "$normTitle $normArtist".trim() },
        )
        for (q in queries) {
            runCatching {
                val raw = Network.getString("https://lrclib.net/api/search?q=${enc(q)}")
                val arr = Network.json.parseToJsonElement(raw).jsonArray
                // Prefer synced result first
                for (el in arr.take(5)) {
                    val obj = el.jsonObject
                    val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (synced.isNotBlank()) {
                        val lines = parseLrc(synced)
                        if (lines.isNotEmpty()) {
                            val hit = LyricsResult(lines = lines, isSynced = true)
                            store(cacheKey, hit)
                            return@withContext hit
                        }
                    }
                }
                // Check instrumental or plain lyrics fallback
                val first = arr.firstOrNull()?.jsonObject
                if (first != null) {
                    val result = parseLrclibObject(first)
                    if (result != null) {
                        store(cacheKey, result)
                        return@withContext result
                    }
                }
            }
        }

        // Cache miss so reopening/replaying doesn't re-hit LRCLIB
        val miss = LyricsResult()
        store(cacheKey, miss)
        miss
    }

    private fun parseLrclibObject(obj: kotlinx.serialization.json.JsonObject): LyricsResult? {
        val instrumental = obj["instrumental"]?.jsonPrimitive?.booleanOrNull == true
        if (instrumental) return LyricsResult(isInstrumental = true)

        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (synced.isNotBlank()) {
            val lines = parseLrc(synced)
            if (lines.isNotEmpty()) return LyricsResult(lines = lines, isSynced = true)
        }

        val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (plain.isNotBlank()) {
            val lines = parsePlain(plain)
            if (lines.isNotEmpty()) return LyricsResult(lines = lines, isSynced = false)
        }
        return null
    }

    private fun readDisk(key: String): LyricsResult? {
        val p = prefs ?: return null
        val raw = p.getString(key, null) ?: return null
        return runCatching {
            val sep = raw.indexOf('|')
            if (sep <= 0) return@runCatching null
            val ts = raw.substring(0, sep).toLongOrNull() ?: return@runCatching null
            val json = raw.substring(sep + 1)
            val parsed = Network.json.decodeFromString<LyricsResult>(json)
            if (parsed.lines.isEmpty() && !parsed.isInstrumental && System.currentTimeMillis() - ts > MISS_TTL_MS) {
                null
            } else {
                parsed
            }
        }.getOrNull()
    }

    private fun store(key: String, value: LyricsResult) {
        memCache.put(key, value)
        val p = prefs ?: return
        runCatching {
            val all = p.all
            val editor = p.edit()
            if (all.size >= MAX_CACHE_ENTRIES) {
                all.keys.take(16).forEach { editor.remove(it) }
            }
            val encoded = "${System.currentTimeMillis()}|${Network.json.encodeToString(value)}"
            editor.putString(key, encoded).apply()
        }
    }

    private fun normalizeTitle(raw: String): String =
        raw.replace(parenNoise, "")
            .replace(Regex("""\s*-\s*(?:single|radio edit|acoustic|remaster(?:ed)?).*$""", RegexOption.IGNORE_CASE), "")
            .replace(multiSpace, " ")
            .trim()
            .ifBlank { raw.trim() }

    private fun normalizeArtist(raw: String): String =
        raw.removeSuffix(" - Topic")
            .substringBefore(",")
            .substringBefore("&")
            .substringBefore("feat.")
            .substringBefore("ft.")
            .substringBefore("•")
            .replace(multiSpace, " ")
            .trim()

    fun parseLrc(lrc: String): List<LyricLine> {
        val out = ArrayList<LyricLine>(64)
        for (line in lrc.lineSequence()) {
            val matches = lineRegex.findAll(line).toList()
            if (matches.isEmpty()) continue
            val text = line.substringAfterLast(']').trim()
            if (text.isBlank()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues[3]
                val ms = when (fracRaw.length) {
                    1 -> fracRaw.toLong() * 100
                    2 -> fracRaw.toLong() * 10
                    3 -> fracRaw.toLong()
                    else -> 0L
                }
                out += LyricLine(min * 60_000L + sec * 1_000L + ms, text)
            }
        }
        return out.sortedBy { it.timeMs }
    }

    fun parsePlain(plain: String): List<LyricLine> =
        plain.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapIndexed { idx, s -> LyricLine(idx * 1L, s) }
            .toList()

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
}
