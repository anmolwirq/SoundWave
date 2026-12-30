package com.pulsecord.mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID

/**
 * Clean, open music source adapters (zero WebView / PoToken / QuickJS / scraping bloat).
 * Built-in open sources:
 *  - Audius (public decentralized streaming API)
 *  - Internet Archive (public lossless FLAC & audio catalog)
 *  - Radio Browser (public high-bitrate internet radio stations)
 * Pluggable open-source lossless repositories:
 *  - Subsonic / OpenSubsonic / Navidrome
 *  - Jellyfin
 *  - Generic JSON Addon Manifest (/manifest.json + /search + /stream)
 */
object MusicSources {
    private const val AUDIUS_BASE = "https://api.audius.co/v1"
    private const val AUDIUS_APP = "SoundWave"
    private const val RADIO_BASE = "https://de1.api.radio-browser.info/json"
    private const val YTM_SEARCH_URL = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
    // Songs filter token for YouTube Music WEB_REMIX search
    private const val YTM_SONGS_PARAMS = "EgWKAQIIAWoMEAMQBBAJEAoQBRAREBA="

    // ---------------------------------------------------------
    // 0. YOUTUBE MUSIC CATALOG (Metadata Search — Zero WebView)
    // Playback resolves cleanly via:
    //   1) User-configured Piped / Invidious instance
    //   2) Auto cross-match to user's enabled Lossless Repos (FLAC!)
    //   3) Audius open catalog fallback
    //   4) Optional "Open in YouTube App" intent button
    // ---------------------------------------------------------
    suspend fun ytMusicFeatured(limit: Int = 14): List<Track> =
        ytMusicSearch("top global hits 2025", limit)

    suspend fun ytMusicSearch(query: String, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            val payload = buildJsonObject {
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20241101.01.00")
                        put("hl", "en")
                        put("gl", "IN")
                    })
                })
                put("query", query)
                put("params", YTM_SONGS_PARAMS)
            }.toString()

            val raw = Network.postJson(
                YTM_SEARCH_URL,
                payload,
                mapOf(
                    "Origin" to "https://music.youtube.com",
                    "Referer" to "https://music.youtube.com/",
                    "X-YouTube-Client-Name" to "67",
                    "X-YouTube-Client-Version" to "1.20241101.01.00",
                    "User-Agent" to "Mozilla/5.0",
                ),
            )
            val root = Network.json.parseToJsonElement(raw)
            val renderers = ArrayList<JsonObject>(limit)
            collectListItems(root, renderers, limit)

            renderers.mapNotNull { item ->
                val videoId = item["playlistItemData"]?.jsonObject?.str("videoId")
                    ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val flex = item["flexColumns"]?.jsonArray ?: return@mapNotNull null
                val title = flex.getOrNull(0)?.let(::extractRunsText)?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val metaText = flex.getOrNull(1)?.let(::extractRunsText).orEmpty()
                val parts = metaText.split("•").map { it.trim() }.filter { it.isNotBlank() }
                val artist = parts.firstOrNull().orEmpty().ifBlank { "YouTube Music" }
                val durationPart = parts.lastOrNull()?.takeIf { it.matches(Regex("""\d{1,2}:\d{2}(:\d{2})?""")) }
                val album = if (parts.size >= 3) parts[1] else if (parts.size == 2 && durationPart == null) parts[1] else ""
                val durMs = durationPart?.let(::parseDurationMs) ?: 0L

                val thumbs = item["thumbnail"]?.jsonObject
                    ?.get("musicThumbnailRenderer")?.jsonObject
                    ?.get("thumbnail")?.jsonObject
                    ?.get("thumbnails")?.jsonArray
                val rawThumb = thumbs?.lastOrNull()?.jsonObject?.str("url").orEmpty()
                val artwork = upgradeYtThumb(rawThumb)

                Track(
                    id = "ytm_$videoId",
                    title = title,
                    artist = artist,
                    album = album,
                    artworkUrl = artwork,
                    streamUrl = "", // resolved cleanly on play (Piped/Invidious or Lossless Repo match!)
                    durationMs = durMs,
                    source = SourceType.YT_MUSIC,
                    formatBadge = "YT",
                    metaId = videoId,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun collectListItems(el: JsonElement, out: MutableList<JsonObject>, limit: Int) {
        if (out.size >= limit) return
        when (el) {
            is JsonObject -> {
                val renderer = el["musicResponsiveListItemRenderer"] as? JsonObject
                if (renderer != null) {
                    out += renderer
                } else {
                    for (v in el.values) {
                        collectListItems(v, out, limit)
                        if (out.size >= limit) return
                    }
                }
            }
            is JsonArray -> {
                for (v in el) {
                    collectListItems(v, out, limit)
                    if (out.size >= limit) return
                }
            }
            else -> Unit
        }
    }

    private fun extractRunsText(col: JsonElement): String {
        val runs = col.jsonObject["musicResponsiveListItemFlexColumnRenderer"]
            ?.jsonObject?.get("text")?.jsonObject?.get("runs")?.jsonArray ?: return ""
        return runs.mapNotNull { it.jsonObject.str("text") }.joinToString("")
    }

    private fun parseDurationMs(text: String): Long {
        val segs = text.split(':').mapNotNull { it.toLongOrNull() }
        return when (segs.size) {
            2 -> (segs[0] * 60 + segs[1]) * 1000L
            3 -> (segs[0] * 3600 + segs[1] * 60 + segs[2]) * 1000L
            else -> 0L
        }
    }

    private fun upgradeYtThumb(url: String): String {
        if (url.isBlank()) return ""
        return url.replace(Regex("""=w\d+-h\d+"""), "=w544-h544")
    }

    // ---------------------------------------------------------
    // 1. AUDIUS (Free open catalog, instant streaming)
    // ---------------------------------------------------------
    suspend fun audiusTrending(limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = Network.getString("$AUDIUS_BASE/tracks/trending?app_name=$AUDIUS_APP&limit=$limit")
            parseAudius(raw)
        }.getOrDefault(emptyList())
    }

    suspend fun audiusSearch(query: String, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            val raw = Network.getString("$AUDIUS_BASE/tracks/search?query=${enc(query)}&app_name=$AUDIUS_APP&limit=$limit")
            parseAudius(raw)
        }.getOrDefault(emptyList())
    }

    private fun parseAudius(raw: String): List<Track> {
        val data = Network.json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray ?: return emptyList()
        return data.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.str("id") ?: return@mapNotNull null
            val title = o.str("title") ?: return@mapNotNull null
            val artist = o["user"]?.jsonObject?.str("name") ?: "Unknown Artist"
            val artObj = o["artwork"] as? JsonObject
            val artwork = artObj?.str("480x480") ?: artObj?.str("150x150").orEmpty()
            val durSec = o["duration"]?.jsonPrimitive?.longOrNull ?: 0L
            Track(
                id = "audius_$id",
                title = title,
                artist = artist,
                album = "Audius",
                artworkUrl = artwork,
                streamUrl = "$AUDIUS_BASE/tracks/$id/stream?app_name=$AUDIUS_APP",
                durationMs = durSec * 1000L,
                source = SourceType.AUDIUS,
                formatBadge = "HQ 320k",
                bitrateKbps = 320,
            )
        }
    }

    // ---------------------------------------------------------
    // 2. INTERNET ARCHIVE (Open Lossless FLAC Audio Catalog)
    // ---------------------------------------------------------
    suspend fun archiveFeatured(limit: Int = 18): List<Track> =
        archiveSearch("mediatype:audio AND format:FLAC AND (live OR studio OR jazz OR ambient OR acoustic)", limit)

    suspend fun archiveSearch(query: String, limit: Int = 18): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val lucene = if (query.contains("mediatype:")) query else "mediatype:audio AND format:FLAC AND ($query)"
        val url = "https://archive.org/advancedsearch.php?q=${enc(lucene)}" +
            "&fl[]=identifier&fl[]=title&fl[]=creator&rows=$limit&output=json"
        runCatching {
            val raw = Network.getString(url)
            val docs = Network.json.parseToJsonElement(raw).jsonObject["response"]
                ?.jsonObject?.get("docs")?.jsonArray ?: return@withContext emptyList()
            docs.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val identifier = o.str("identifier") ?: return@mapNotNull null
                val title = o.str("title") ?: identifier
                val creator = when (val c = o["creator"]) {
                    is JsonArray -> c.firstOrNull()?.jsonPrimitive?.contentOrNull
                    else -> c?.jsonPrimitive?.contentOrNull
                } ?: "Internet Archive"
                Track(
                    id = "archive_$identifier",
                    title = title,
                    artist = creator,
                    album = "Archive.org Lossless",
                    artworkUrl = "https://archive.org/services/img/$identifier",
                    streamUrl = "", // resolved lazily on play to pick the best FLAC file
                    durationMs = 0L,
                    source = SourceType.ARCHIVE,
                    formatBadge = "FLAC",
                    metaId = identifier,
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun resolveArchiveTrack(track: Track): Track = withContext(Dispatchers.IO) {
        val identifier = track.metaId.ifBlank { return@withContext track }
        val raw = Network.getString("https://archive.org/metadata/$identifier/files")
        val files = Network.json.parseToJsonElement(raw).jsonObject["result"]?.jsonArray
            ?: return@withContext track
        val audioFiles = files.mapNotNull { it as? JsonObject }.filter { f ->
            val name = f.str("name")?.lowercase().orEmpty()
            name.endsWith(".flac") || name.endsWith(".mp3") || name.endsWith(".ogg") || name.endsWith(".m4a")
        }
        val best = audioFiles.firstOrNull { it.str("name")?.lowercase()?.endsWith(".flac") == true }
            ?: audioFiles.firstOrNull()
            ?: return@withContext track
        val fileName = best.str("name") ?: return@withContext track
        val badge = fileName.substringAfterLast('.').uppercase()
        val encodedName = fileName.split('/').joinToString("/") { enc(it).replace("+", "%20") }
        val lenSec = best.str("length")?.substringBefore(':')?.toDoubleOrNull() ?: 0.0
        track.copy(
            streamUrl = "https://archive.org/download/$identifier/$encodedName",
            formatBadge = badge,
            durationMs = if (lenSec > 0) (lenSec * 1000).toLong() else track.durationMs,
        )
    }

    // ---------------------------------------------------------
    // 3. RADIO BROWSER (Live FLAC / HQ Internet Radio)
    // ---------------------------------------------------------
    suspend fun radioFeatured(limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = Network.getString("$RADIO_BASE/stations/topvote/$limit?hidebroken=true")
            parseRadio(raw)
        }.getOrDefault(emptyList())
    }

    suspend fun radioSearch(query: String, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            val raw = Network.getString("$RADIO_BASE/stations/byname/${enc(query)}?limit=$limit&hidebroken=true&order=votes&reverse=true")
            parseRadio(raw)
        }.getOrDefault(emptyList())
    }

    private fun parseRadio(raw: String): List<Track> {
        val arr = Network.json.parseToJsonElement(raw).jsonArray
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val url = o.str("url_resolved")?.takeIf { it.isNotBlank() } ?: o.str("url") ?: return@mapNotNull null
            val name = o.str("name")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val id = o.str("stationuuid") ?: url.hashCode().toString()
            val codec = o.str("codec")?.uppercase().orEmpty()
            val br = o["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
            val country = o.str("country").orEmpty()
            val badge = when {
                codec.contains("FLAC") -> "FLAC LIVE"
                br > 0 -> "$codec ${br}k".trim()
                codec.isNotBlank() -> codec
                else -> "LIVE"
            }
            Track(
                id = "radio_$id",
                title = name,
                artist = country.ifBlank { "Live Radio" },
                album = o.str("tags")?.split(',')?.firstOrNull()?.trim().orEmpty(),
                artworkUrl = o.str("favicon").orEmpty(),
                streamUrl = url,
                durationMs = 0L,
                source = SourceType.RADIO,
                formatBadge = badge,
                bitrateKbps = br,
                isLive = true,
            )
        }
    }

    // ---------------------------------------------------------
    // 4. CUSTOM OPEN-SOURCE LOSSLESS REPOSITORIES
    // ---------------------------------------------------------
    suspend fun testRepo(repo: MusicRepo): RepoTestResult = withContext(Dispatchers.IO) {
        runCatching {
            when (repo.type) {
                RepoType.SUBSONIC -> {
                    val url = subsonicUrl(repo, "ping.view")
                    val raw = Network.getString(url)
                    val ok = raw.contains("\"status\":\"ok\"") || raw.contains("status=\"ok\"")
                    if (ok) RepoTestResult(true, "Connected to Subsonic / Navidrome server")
                    else RepoTestResult(false, "Server responded without ok status")
                }
                RepoType.JELLYFIN -> {
                    val base = repo.baseUrl.trimEnd('/')
                    val raw = Network.getString("$base/System/Info/Public")
                    val name = Network.json.parseToJsonElement(raw).jsonObject.str("ServerName") ?: "Jellyfin"
                    RepoTestResult(true, "Connected to $name")
                }
                RepoType.JSON_ADDON -> {
                    val manifestUrl = normalizeManifestUrl(repo.baseUrl)
                    val raw = Network.getString(manifestUrl)
                    val o = Network.json.parseToJsonElement(raw).jsonObject
                    val name = o.str("name") ?: repo.name
                    val ver = o.str("version").orEmpty()
                    RepoTestResult(true, "Manifest OK: $name ${if (ver.isNotBlank()) "v$ver" else ""}".trim())
                }
                RepoType.PIPED -> {
                    val base = repo.baseUrl.trimEnd('/')
                    val raw = Network.getString("$base/trending?region=US")
                    val ok = raw.trimStart().startsWith("[")
                    if (ok) RepoTestResult(true, "Connected to Piped instance")
                    else RepoTestResult(false, "Unexpected response from Piped")
                }
                RepoType.INVIDIOUS -> {
                    val base = repo.baseUrl.trimEnd('/')
                    val raw = Network.getString("$base/api/v1/stats")
                    val ver = Network.json.parseToJsonElement(raw).jsonObject.str("software") ?: "Invidious"
                    RepoTestResult(true, "Connected to $ver instance")
                }
            }
        }.getOrElse { e ->
            RepoTestResult(false, e.message?.take(90) ?: "Connection failed")
        }
    }

    suspend fun searchRepo(repo: MusicRepo, query: String): List<Track> = withContext(Dispatchers.IO) {
        if (!repo.enabled) return@withContext emptyList()
        runCatching {
            when (repo.type) {
                RepoType.SUBSONIC -> subsonicSearch(repo, query)
                RepoType.JELLYFIN -> jellyfinSearch(repo, query)
                RepoType.JSON_ADDON -> addonSearch(repo, query)
                RepoType.PIPED, RepoType.INVIDIOUS -> emptyList() // used to resolve YT Music playback
            }
        }.getOrDefault(emptyList())
    }

    suspend fun browseRepo(repo: MusicRepo): List<Track> = withContext(Dispatchers.IO) {
        if (!repo.enabled) return@withContext emptyList()
        runCatching {
            when (repo.type) {
                RepoType.SUBSONIC -> subsonicRecent(repo)
                RepoType.JELLYFIN -> jellyfinSearch(repo, "")
                RepoType.JSON_ADDON -> addonSearch(repo, "a")
                RepoType.PIPED, RepoType.INVIDIOUS -> emptyList()
            }
        }.getOrDefault(emptyList())
    }

    private fun subsonicUrl(repo: MusicRepo, endpoint: String, extra: String = ""): String {
        val base = repo.baseUrl.trimEnd('/')
        val salt = UUID.randomUUID().toString().replace("-", "").take(12)
        val token = md5("${repo.secret}$salt")
        return "$base/rest/$endpoint?u=${enc(repo.username)}&t=$token&s=$salt&v=1.16.1&c=SoundWave&f=json$extra"
    }

    private fun subsonicSearch(repo: MusicRepo, query: String): List<Track> {
        val url = subsonicUrl(repo, "search3.view", "&query=${enc(query)}&songCount=25&albumCount=0&artistCount=0")
        val raw = Network.getString(url)
        val songs = Network.json.parseToJsonElement(raw).jsonObject["subsonic-response"]
            ?.jsonObject?.get("searchResult3")?.jsonObject?.get("song")?.jsonArray ?: return emptyList()
        return parseSubsonicSongs(repo, songs)
    }

    private fun subsonicRecent(repo: MusicRepo): List<Track> {
        val url = subsonicUrl(repo, "getRandomSongs.view", "&size=20")
        val raw = Network.getString(url)
        val songs = Network.json.parseToJsonElement(raw).jsonObject["subsonic-response"]
            ?.jsonObject?.get("randomSongs")?.jsonObject?.get("song")?.jsonArray ?: return emptyList()
        return parseSubsonicSongs(repo, songs)
    }

    private fun parseSubsonicSongs(repo: MusicRepo, songs: JsonArray): List<Track> {
        return songs.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.str("id") ?: return@mapNotNull null
            val suffix = o.str("suffix")?.uppercase().orEmpty()
            val br = o["bitRate"]?.jsonPrimitive?.intOrNull ?: 0
            val coverId = o.str("coverArt") ?: id
            Track(
                id = "sub_${repo.id}_$id",
                title = o.str("title") ?: "Untitled",
                artist = o.str("artist") ?: repo.name,
                album = o.str("album").orEmpty(),
                artworkUrl = subsonicUrl(repo, "getCoverArt.view", "&id=${enc(coverId)}&size=400"),
                streamUrl = subsonicUrl(repo, "stream.view", "&id=${enc(id)}&format=raw"),
                durationMs = (o["duration"]?.jsonPrimitive?.longOrNull ?: 0L) * 1000L,
                source = SourceType.SUBSONIC,
                repoId = repo.id,
                formatBadge = suffix.ifBlank { if (repo.lossless) "FLAC" else "AUDIO" },
                bitrateKbps = br,
            )
        }
    }

    private fun jellyfinSearch(repo: MusicRepo, query: String): List<Track> {
        val base = repo.baseUrl.trimEnd('/')
        val qParam = if (query.isNotBlank()) "&SearchTerm=${enc(query)}" else "&SortBy=Random"
        val userPart = if (repo.userId.isNotBlank()) "/Users/${enc(repo.userId)}/Items" else "/Items"
        val url = "$base$userPart?IncludeItemTypes=Audio&Recursive=true&Limit=25$qParam&api_key=${enc(repo.secret)}"
        val raw = Network.getString(url)
        val items = Network.json.parseToJsonElement(raw).jsonObject["Items"]?.jsonArray ?: return emptyList()
        return items.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.str("Id") ?: return@mapNotNull null
            val artist = o["Artists"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
                ?: o.str("AlbumArtist") ?: repo.name
            val ticks = o["RunTimeTicks"]?.jsonPrimitive?.longOrNull ?: 0L
            Track(
                id = "jf_${repo.id}_$id",
                title = o.str("Name") ?: "Untitled",
                artist = artist,
                album = o.str("Album").orEmpty(),
                artworkUrl = "$base/Items/$id/Images/Primary?maxWidth=400&api_key=${enc(repo.secret)}",
                streamUrl = "$base/Audio/$id/stream?static=true&api_key=${enc(repo.secret)}",
                durationMs = ticks / 10_000L,
                source = SourceType.JELLYFIN,
                repoId = repo.id,
                formatBadge = if (repo.lossless) "FLAC" else "AUDIO",
            )
        }
    }

    private fun addonSearch(repo: MusicRepo, query: String): List<Track> {
        val base = normalizeAddonBase(repo.baseUrl)
        val headers = if (repo.secret.isNotBlank()) mapOf("Authorization" to "Bearer ${repo.secret}") else emptyMap()
        val encQ = enc(query)
        val endpoints = listOf(
            "$base/search?q=$encQ",
            "$base/tracks?q=$encQ",
            "$base/tracks?query=$encQ",
            "$base/search?query=$encQ",
        )
        var list: JsonArray? = null
        for (searchUrl in endpoints) {
            val raw = runCatching { Network.getString(searchUrl, headers) }.getOrNull() ?: continue
            val root = runCatching { Network.json.parseToJsonElement(raw) }.getOrNull() ?: continue
            val parsed: JsonArray? = when (root) {
                is JsonArray -> root
                is JsonObject -> root["tracks"]?.jsonArray
                    ?: root["results"]?.jsonArray
                    ?: root["items"]?.jsonArray
                    ?: root["data"]?.jsonArray
                else -> null
            }
            if (parsed != null && parsed.isNotEmpty()) {
                list = parsed
                break
            }
        }
        val tracks = list ?: return emptyList()
        return tracks.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.str("id") ?: o.str("trackId") ?: return@mapNotNull null
            val title = o.str("title") ?: o.str("name") ?: return@mapNotNull null
            val artist = o.str("artist")
                ?: o.str("artistName")
                ?: (o["artists"] as? JsonArray)?.mapNotNull {
                    runCatching { it.jsonPrimitive.contentOrNull ?: it.jsonObject.str("name") }.getOrNull()
                }?.joinToString(", ")?.takeIf { it.isNotBlank() }
                ?: repo.name
            val stream = o.str("streamUrl") ?: o.str("url") ?: o.str("audioUrl").orEmpty()
            val art = o.str("artwork") ?: o.str("artworkUrl") ?: o.str("coverUrl") ?: o.str("cover") ?: o.str("image") ?: o.str("albumArt") ?: o.str("thumbnail").orEmpty()
            val fmt = o.str("format") ?: o.str("codec") ?: o.str("quality") ?: if (repo.lossless) "FLAC" else "AUDIO"
            val br = o["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
            val durRaw = o["durationMs"]?.jsonPrimitive?.longOrNull
                ?: ((o["durationSeconds"]?.jsonPrimitive?.longOrNull ?: o["duration"]?.jsonPrimitive?.longOrNull ?: 0L) * 1000L)
            Track(
                id = "addon_${repo.id}_$id",
                title = title,
                artist = artist,
                album = o.str("album") ?: o.str("albumTitle").orEmpty(),
                artworkUrl = resolveRelative(base, art),
                streamUrl = resolveRelative(base, stream),
                durationMs = durRaw,
                source = SourceType.ADDON,
                repoId = repo.id,
                formatBadge = fmt.uppercase().take(12),
                bitrateKbps = br,
                metaId = id,
            )
        }
    }

    private suspend fun resolveAddonTrack(repo: MusicRepo, track: Track): Track = withContext(Dispatchers.IO) {
        if (track.streamUrl.isNotBlank()) return@withContext track
        val base = normalizeAddonBase(repo.baseUrl)
        val headers = if (repo.secret.isNotBlank()) mapOf("Authorization" to "Bearer ${repo.secret}") else emptyMap()
        val id = enc(track.metaId)
        val paths = listOf(
            "$base/tracks/$id/streams",
            "$base/tracks/$id/stream",
            "$base/streams/$id",
            "$base/stream/$id",
            "$base/stream?id=$id",
        )
        for (path in paths) {
            val raw = runCatching { Network.getString(path, headers) }.getOrNull() ?: continue
            val el = runCatching { Network.json.parseToJsonElement(raw) }.getOrNull() ?: continue
            val streamObj: JsonObject = when (el) {
                is JsonObject -> {
                    val arr = el["streams"]?.jsonArray ?: el["data"]?.jsonArray
                    arr?.mapNotNull { it as? JsonObject }?.firstOrNull {
                        !it.str("url").isNullOrBlank() || !it.str("streamUrl").isNullOrBlank() || !it.str("audioUrl").isNullOrBlank()
                    } ?: el
                }
                is JsonArray -> el.mapNotNull { it as? JsonObject }.firstOrNull() ?: continue
                else -> continue
            }
            val resolved = streamObj.str("url") ?: streamObj.str("streamUrl") ?: streamObj.str("audioUrl")
            if (!resolved.isNullOrBlank()) {
                val fmt = streamObj.str("format") ?: streamObj.str("codec") ?: streamObj.str("quality")
                    ?: streamObj.str("mimeType")?.substringAfter('/')?.uppercase() ?: track.formatBadge
                val br = streamObj["bitrate"]?.jsonPrimitive?.intOrNull ?: track.bitrateKbps
                return@withContext track.copy(
                    streamUrl = resolveRelative(base, resolved),
                    formatBadge = fmt.uppercase().take(12),
                    bitrateKbps = br,
                )
            }
        }
        track
    }

    /** Resolves lazy stream URLs right before playback (Archive FLAC, Addon endpoints, YT Music). */
    suspend fun resolvePlayable(track: Track, repos: List<MusicRepo>): Track {
        if (track.streamUrl.isNotBlank()) return track
        return when (track.source) {
            SourceType.YT_MUSIC -> resolveYtMusicTrack(track, repos)
            SourceType.ARCHIVE -> runCatching { resolveArchiveTrack(track) }.getOrDefault(track)
            SourceType.ADDON -> {
                val repo = repos.firstOrNull { it.id == track.repoId } ?: return track
                runCatching { resolveAddonTrack(repo, track) }.getOrDefault(track)
            }
            else -> track
        }
    }

    /**
     * Clean YT Music resolver (zero WebView / zero BotGuard bypass):
     * 1. User-configured Piped or Invidious instance
     * 2. Cross-match title+artist against user's enabled Lossless Repos (FLAC upgrade!)
     * 3. Audius open catalog fallback
     */
    private suspend fun resolveYtMusicTrack(track: Track, repos: List<MusicRepo>): Track = withContext(Dispatchers.IO) {
        val videoId = track.metaId
        val enabled = repos.filter { it.enabled }

        // 1. User-configured Piped instance
        for (repo in enabled.filter { it.type == RepoType.PIPED }) {
            runCatching {
                val base = repo.baseUrl.trimEnd('/')
                val raw = Network.getString("$base/streams/${enc(videoId)}")
                val streams = Network.json.parseToJsonElement(raw).jsonObject["audioStreams"]?.jsonArray
                val best = streams?.mapNotNull { it as? JsonObject }
                    ?.filter { !it.str("url").isNullOrBlank() }
                    ?.maxByOrNull { it["bitrate"]?.jsonPrimitive?.intOrNull ?: 0 }
                val streamUrl = best?.str("url")
                if (!streamUrl.isNullOrBlank()) {
                    val mime = best.str("mimeType").orEmpty()
                    val br = (best["bitrate"]?.jsonPrimitive?.intOrNull ?: 0) / 1000
                    val fmt = if (mime.contains("mp4")) "AAC" else if (mime.contains("webm")) "OPUS" else "AUDIO"
                    return@withContext track.copy(
                        streamUrl = streamUrl,
                        formatBadge = if (br > 0) "$fmt ${br}k" else fmt,
                        bitrateKbps = br,
                    )
                }
            }
        }

        // 2. User-configured Invidious instance
        for (repo in enabled.filter { it.type == RepoType.INVIDIOUS }) {
            runCatching {
                val base = repo.baseUrl.trimEnd('/')
                val raw = Network.getString("$base/api/v1/videos/${enc(videoId)}")
                val formats = Network.json.parseToJsonElement(raw).jsonObject["adaptiveFormats"]?.jsonArray
                val best = formats?.mapNotNull { it as? JsonObject }
                    ?.filter { it.str("type")?.startsWith("audio/") == true && !it.str("url").isNullOrBlank() }
                    ?.maxByOrNull { it.str("bitrate")?.toIntOrNull() ?: 0 }
                val streamUrl = best?.str("url")
                if (!streamUrl.isNullOrBlank()) {
                    val mime = best.str("type").orEmpty()
                    val br = (best.str("bitrate")?.toIntOrNull() ?: 0) / 1000
                    val fmt = if (mime.contains("mp4")) "AAC" else if (mime.contains("webm")) "OPUS" else "AUDIO"
                    return@withContext track.copy(
                        streamUrl = streamUrl,
                        formatBadge = if (br > 0) "$fmt ${br}k" else fmt,
                        bitrateKbps = br,
                    )
                }
            }
        }

        // 3. Cross-match against user's enabled Lossless Repos (JSON Addon / Subsonic / Jellyfin)
        val q = "${track.title} ${track.artist}".trim()
        for (repo in enabled.filter { it.type in setOf(RepoType.JSON_ADDON, RepoType.SUBSONIC, RepoType.JELLYFIN) }) {
            val hits = runCatching { searchRepo(repo, q) }.getOrDefault(emptyList())
            val bestHit = pickBestMatch(track, hits)
            if (bestHit != null) {
                val resolved = if (bestHit.streamUrl.isNotBlank()) bestHit else resolvePlayable(bestHit, repos)
                if (resolved.streamUrl.isNotBlank()) {
                    return@withContext track.copy(
                        streamUrl = resolved.streamUrl,
                        formatBadge = resolved.formatBadge.ifBlank { "FLAC" },
                        bitrateKbps = resolved.bitrateKbps,
                        durationMs = if (track.durationMs > 0) track.durationMs else resolved.durationMs,
                        source = resolved.source,
                        repoId = repo.id,
                        metaId = videoId, // preserve videoId so "Open in YT" still works!
                    )
                }
            }
        }

        // 4. Open Audius catalog fallback match
        val audiusHits = runCatching { audiusSearch(q, 5) }.getOrDefault(emptyList())
        val audiusBest = pickBestMatch(track, audiusHits)
        if (audiusBest != null && audiusBest.streamUrl.isNotBlank()) {
            return@withContext track.copy(
                streamUrl = audiusBest.streamUrl,
                formatBadge = "AUDIUS 320k",
                bitrateKbps = 320,
                metaId = videoId,
            )
        }

        track
    }

    private fun pickBestMatch(target: Track, candidates: List<Track>): Track? {
        if (candidates.isEmpty()) return null
        val tTitle = target.title.lowercase().replace(Regex("""[^\w\s]"""), "").trim()
        val tArtist = target.artist.lowercase().replace(Regex("""[^\w\s]"""), "").trim()
        return candidates.firstOrNull { c ->
            val ct = c.title.lowercase().replace(Regex("""[^\w\s]"""), "").trim()
            val ca = c.artist.lowercase().replace(Regex("""[^\w\s]"""), "").trim()
            (ct.contains(tTitle) || tTitle.contains(ct)) &&
                (tArtist.isBlank() || ca.contains(tArtist.substringBefore(' ')) || tArtist.contains(ca.substringBefore(' ')))
        } ?: candidates.firstOrNull { c ->
            val ct = c.title.lowercase().replace(Regex("""[^\w\s]"""), "").trim()
            ct == tTitle
        }
    }

    private fun normalizeManifestUrl(input: String): String {
        val clean = input.trim().trimEnd('/')
        return if (clean.endsWith(".json", ignoreCase = true)) clean else "$clean/manifest.json"
    }

    private fun normalizeAddonBase(input: String): String {
        val clean = input.trim().trimEnd('/')
        return if (clean.endsWith("/manifest.json", ignoreCase = true)) {
            clean.removeSuffix("/manifest.json")
        } else clean
    }

    private fun resolveRelative(base: String, maybeRelative: String): String {
        if (maybeRelative.isBlank()) return ""
        return if (maybeRelative.startsWith("http://") || maybeRelative.startsWith("https://")) {
            maybeRelative
        } else {
            "$base/${maybeRelative.trimStart('/')}"
        }
    }

    private fun JsonObject.str(key: String): String? {
        val el: JsonElement = this[key] ?: return null
        return runCatching { el.jsonPrimitive.contentOrNull }.getOrNull()
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        val bytes = md.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
