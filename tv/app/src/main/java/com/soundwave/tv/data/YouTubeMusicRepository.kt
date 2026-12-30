package com.soundwave.tv.data

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
enum class MusicKind(val label: String) {
    SONG("SONG"),
    ALBUM("ALBUM"),
    PLAYLIST("PLAYLIST"),
    ARTIST("ARTIST"),
}

@Serializable
data class YtAuthConfig(
    val cookie: String = "",
    val authHeader: String = "",
    val accountLabel: String = "",
) {
    val isConfigured: Boolean get() = cookie.isNotBlank() || authHeader.isNotBlank()
}

@Serializable
data class SavedYtPlaylist(
    val id: String,
    val title: String = "",
)

@Serializable
data class YtTasteProfile(
    val artists: List<String> = emptyList(),
    val playlists: List<SavedYtPlaylist> = emptyList(),
) {
    val isConfigured: Boolean get() = artists.isNotEmpty() || playlists.isNotEmpty()
}

/** Extracts a playlist ID from any YT / YT Music share link or raw ID. */
fun extractPlaylistId(input: String): String? {
    val raw = input.trim()
    if (raw.isBlank()) return null
    val listParam = Regex("""[?&]list=([a-zA-Z0-9_-]+)""").find(raw)?.groupValues?.get(1)
    if (!listParam.isNullOrBlank()) return listParam
    return if (raw.matches(Regex("""[a-zA-Z0-9_-]{8,}"""))) raw else null
}

@Serializable
data class MusicItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String,
    val kind: MusicKind,
    val videoId: String = "",
    val browseId: String = "",
    val durationMs: Long = 0L,
) {
    fun toTrack(): Track {
        val (parsedArtist, parsedAlbum) = parseArtistAlbumFromSubtitle(subtitle, title)
        return Track(
            id = "ytm_${videoId.ifBlank { id }}",
            title = title,
            artist = parsedArtist,
            album = parsedAlbum,
            artworkUrl = artworkUrl,
            streamUrl = "",
            durationMs = durationMs,
            source = SourceType.YT_MUSIC,
            formatBadge = "YT",
            metaId = videoId,
        )
    }
}

private val SONG_TYPE_PREFIXES = setOf("song", "video", "track", "audio", "podcast", "episode")
private val SINGLE_TAG_REGEX = Regex("\\s*[-–(]\\s*single\\s*[)\\]]?$", RegexOption.IGNORE_CASE)

private fun isSameAsSingleTitle(albumSeg: String, title: String): Boolean {
    val a = albumSeg.trim()
    val t = title.trim()
    if (a.isBlank()) return true
    if (a.equals("single", ignoreCase = true) || a.lowercase() in SONG_TYPE_PREFIXES) return true
    if (t.isBlank()) return false
    if (a.equals(t, ignoreCase = true)) return true
    val strippedA = a.replace(SINGLE_TAG_REGEX, "").trim()
    return strippedA.equals(t, ignoreCase = true)
}

internal fun cleanSubtitleText(raw: String, kind: MusicKind, title: String = ""): String {
    val parts = raw.split("•", "·").map { it.trim() }.filter { it.isNotBlank() }
    if (parts.isEmpty()) return ""
    val filtered = if (kind == MusicKind.SONG) {
        parts.dropWhile { it.lowercase() in SONG_TYPE_PREFIXES }
            .filter { p -> !p.equals(title.trim(), ignoreCase = true) }
    } else {
        parts
    }
    return filtered.ifEmpty { parts }.distinctBy { it.lowercase() }.joinToString(" • ")
}

internal fun parseArtistAlbumFromSubtitle(raw: String, title: String = ""): Pair<String, String> {
    val parts = raw.split("•", "·")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .dropWhile { it.lowercase() in SONG_TYPE_PREFIXES }
        .filter { p ->
            !p.matches(Regex("^\\d+:\\d{2}(:\\d{2})?$")) &&
                !p.endsWith("plays", ignoreCase = true) &&
                !p.endsWith("views", ignoreCase = true)
        }
    val artist = parts.firstOrNull()?.takeIf { it.isNotBlank() } ?: "YouTube Music"
    val album = parts.getOrNull(1)?.takeIf { seg ->
        seg.isNotBlank() &&
            !isSameAsSingleTitle(seg, title) &&
            !seg.equals(artist, ignoreCase = true) &&
            !seg.matches(Regex("^\\d{4}$"))
    }.orEmpty()
    return artist to album
}

internal fun formatArtistAlbumLine(title: String, artist: String, album: String): String {
    val cleanArtist = artist.trim()
        .takeIf { it.isNotBlank() && it.lowercase() !in SONG_TYPE_PREFIXES }
        .orEmpty()
    val cleanAlbum = album.trim()
        .takeIf { seg ->
            seg.isNotBlank() &&
                !isSameAsSingleTitle(seg, title) &&
                !seg.equals(cleanArtist, ignoreCase = true)
        }
        .orEmpty()
    return listOf(cleanArtist, cleanAlbum).filter { it.isNotBlank() }.joinToString(" · ")
}

data class MusicShelf(
    val title: String,
    val subtitle: String = "",
    val items: List<MusicItem>,
)

data class AlbumDetail(
    val browseId: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String,
    val tracks: List<Track>,
)

data class ArtistDetail(
    val browseId: String,
    val name: String,
    val statsLine: String = "",
    val description: String = "",
    val bannerUrl: String = "",
    val latestRelease: MusicItem? = null,
    val topSongs: List<Track> = emptyList(),
    val albums: List<MusicItem> = emptyList(),
    val singlesAndEps: List<MusicItem> = emptyList(),
    val videos: List<MusicItem> = emptyList(),
    val relatedArtists: List<MusicItem> = emptyList(),
)

enum class YtSearchKind(val label: String, val params: String) {
    ALL("All", ""),
    SONGS("Songs", "EgWKAQIIAWoMEAMQBBAJEAoQBRAREBA="),
    ALBUMS("Albums", "EgWKAQIYAWoMEAMQBBAJEAoQBRAREBA="),
    ARTISTS("Artists", "EgWKAQIgAWoMEAMQBBAJEAoQBRAREBA="),
    PLAYLISTS("Playlists", "EgeKAQQoAEABagoQAxAEEAoQChAF"),
}

/**
 * Clean, lightweight YouTube Music InnerTube repository.
 * - Unauthenticated browsing/search/album/next/lyrics work out of the box.
 * - Optional Cookie / Authorization header hook unlocks personalized Home & Library.
 * - Uses coroutines + Flow + bounded in-memory LruCache so D-pad scrolling stays instant.
 * - Zero WebView / zero BotGuard bypass: playback pairs videoId with Media3/ExoPlayer via
 *   user Piped/Invidious instances, connected lossless repos, Audius, or external YT Music app.
 */
class YouTubeMusicRepository(
    private val authProvider: () -> YtAuthConfig = { YtAuthConfig() },
) {
    private val homeCache = LruCache<String, List<MusicShelf>>(4)
    private val exploreCache = LruCache<String, List<MusicShelf>>(4)
    private val searchCache = LruCache<String, List<MusicItem>>(24)
    private val detailCache = LruCache<String, AlbumDetail>(16)
    private val artistCache = LruCache<String, ArtistDetail>(16)
    private val upNextCache = LruCache<String, List<Track>>(16)
    private val lyricsCache = LruCache<String, String>(24)
    private val suggestionsCache = LruCache<String, List<String>>(32)

    data class PlayerInfo(
        val durationMs: Long = 0L,
        val directAudioUrl: String = "",
        val mimeType: String = "",
        val bitrateKbps: Int = 0,
    )

    fun homeFeedFlow(): Flow<List<MusicShelf>> = flow {
        homeCache.get(HOME_KEY)?.let { emit(it) }
        val shelves = fetchHomeFeed()
        if (shelves.isNotEmpty()) {
            homeCache.put(HOME_KEY, shelves)
            emit(shelves)
        }
    }.flowOn(Dispatchers.IO)

    fun exploreFeedFlow(): Flow<List<MusicShelf>> = flow {
        exploreCache.get(EXPLORE_KEY)?.let { emit(it) }
        val shelves = fetchExploreFeed()
        if (shelves.isNotEmpty()) {
            exploreCache.put(EXPLORE_KEY, shelves)
            emit(shelves)
        }
    }.flowOn(Dispatchers.IO)

    fun clearCache() {
        homeCache.evictAll()
        exploreCache.evictAll()
        searchCache.evictAll()
        detailCache.evictAll()
        artistCache.evictAll()
        upNextCache.evictAll()
        lyricsCache.evictAll()
        suggestionsCache.evictAll()
    }

    suspend fun fetchHomeFeed(): List<MusicShelf> = withContext(Dispatchers.IO) {
        val out = ArrayList<MusicShelf>(fetchBrowseShelves("FEmusic_home", maxShelves = 8))
        // When signed in, also include the user's personal "Liked Music" / Library shelf
        if (authProvider().isConfigured) {
            val liked = fetchBrowseDetail("VLLM")
            if (liked != null && liked.tracks.isNotEmpty()) {
                val items = liked.tracks.take(16).map { t ->
                    MusicItem(
                        id = t.metaId.ifBlank { t.id },
                        title = t.title,
                        subtitle = formatArtistAlbumLine(t.title, t.artist, t.album).replace(" · ", " • "),
                        artworkUrl = t.artworkUrl,
                        kind = MusicKind.SONG,
                        videoId = t.metaId,
                        durationMs = t.durationMs,
                    )
                }
                out.add(0, MusicShelf(title = "Your Liked Music", subtitle = "Google Account", items = items))
            }
        }
        // Guest Mode fallback: if FEmusic_home is empty unauthenticated, populate from Explore charts/moods
        if (out.isEmpty()) {
            out += fetchExploreFeed()
        }
        // Always ensure an "Albums & singles" shelf is present on Home
        if (out.none { it.title.contains("album", ignoreCase = true) }) {
            val albums = search("new music album 2025", YtSearchKind.ALBUMS, 14)
            if (albums.isNotEmpty()) {
                out += MusicShelf(title = "Albums & singles", subtitle = "YouTube Music", items = albums)
            }
        }
        out
    }

    suspend fun fetchExploreFeed(): List<MusicShelf> = withContext(Dispatchers.IO) {
        fetchBrowseShelves("FEmusic_explore", maxShelves = 8)
    }

    private fun fetchBrowseShelves(browseId: String, maxShelves: Int = 8): List<MusicShelf> {
        val out = ArrayList<MusicShelf>()
        runCatching {
            val raw = postInnerTube("browse", buildJsonObject { put("browseId", browseId) })
            val root = Network.json.parseToJsonElement(raw)
            val carousels = ArrayList<JsonObject>()
            collectByKey(root, "musicCarouselShelfRenderer", carousels, maxShelves)
            for (c in carousels) {
                val title = c["header"]?.jsonObject
                    ?.get("musicCarouselShelfBasicHeaderRenderer")?.jsonObject
                    ?.get("title")?.let(::runsText)
                    ?.takeIf { it.isNotBlank() } ?: continue
                val contents = c["contents"]?.jsonArray ?: continue
                val items = contents.mapNotNull(::parseTwoRowOrListItem).take(16)
                if (items.isNotEmpty()) {
                    out += MusicShelf(title = title, subtitle = "YouTube Music", items = items)
                }
            }
        }
        return out
    }

    suspend fun search(query: String, kind: YtSearchKind, limit: Int = 18): List<MusicItem> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isBlank()) return@withContext emptyList()
        val key = "${kind.name}|$q"
        searchCache.get(key)?.let { return@withContext it }

        val items = runCatching {
            val raw = postInnerTube(
                "search",
                buildJsonObject {
                    put("query", q)
                    put("params", kind.params)
                },
            )
            val root = Network.json.parseToJsonElement(raw)
            val renderers = ArrayList<JsonObject>(limit)
            collectByKey(root, "musicResponsiveListItemRenderer", renderers, limit)
            renderers.mapNotNull { r -> parseListItem(r, kind) }
        }.getOrDefault(emptyList())

        if (items.isNotEmpty()) searchCache.put(key, items)
        items
    }

    suspend fun fetchBrowseDetail(browseId: String): AlbumDetail? = withContext(Dispatchers.IO) {
        if (browseId.isBlank()) return@withContext null
        detailCache.get(browseId)?.let { return@withContext it }

        val detail = runCatching {
            val raw = postInnerTube("browse", buildJsonObject { put("browseId", browseId) })
            val root = Network.json.parseToJsonElement(raw)

            // Header metadata
            val headers = ArrayList<JsonObject>(2)
            collectByKey(root, "musicResponsiveHeaderRenderer", headers, 1)
            if (headers.isEmpty()) collectByKey(root, "musicDetailHeaderRenderer", headers, 1)
            if (headers.isEmpty()) collectByKey(root, "musicImmersiveHeaderRenderer", headers, 1)
            val header = headers.firstOrNull()

            val title = header?.get("title")?.let(::runsText).orEmpty().ifBlank { "Collection" }
            val subtitle = listOfNotNull(
                header?.get("subtitle")?.let(::runsText)?.takeIf { it.isNotBlank() },
                header?.get("straplineTextOne")?.let(::runsText)?.takeIf { it.isNotBlank() },
                header?.get("secondSubtitle")?.let(::runsText)?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            val art = upgradeThumb(
                header?.get("thumbnail")?.let(::extractThumbnailUrl).orEmpty()
            )

            // Tracks
            val items = ArrayList<JsonObject>(40)
            collectByKey(root, "musicResponsiveListItemRenderer", items, 40)
            val fallbackArtist = header?.get("straplineTextOne")?.let(::runsText)
                ?: subtitle.substringBefore("·").trim().ifBlank { "YouTube Music" }

            val tracks = items.mapNotNull { item ->
                val vid = extractVideoId(item) ?: return@mapNotNull null
                val flex = item["flexColumns"]?.jsonArray ?: return@mapNotNull null
                val tTitle = flex.getOrNull(0)?.let(::flexColText)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val meta = flex.getOrNull(1)?.let(::flexColText).orEmpty()
                val parts = meta.split("•", "·").map { it.trim() }.filter { it.isNotBlank() }
                val cleanParts = parts.dropWhile { it.lowercase() in SONG_TYPE_PREFIXES }
                val artist = cleanParts.firstOrNull()?.takeIf { !it.matches(DUR_REGEX) } ?: fallbackArtist
                val durStr = item["fixedColumns"]?.jsonArray?.firstOrNull()?.let {
                    it.jsonObject["musicResponsiveListItemFixedColumnRenderer"]?.jsonObject?.get("text")?.let(::runsText)
                } ?: parts.lastOrNull()?.takeIf { it.matches(DUR_REGEX) }
                val itemArt = upgradeThumb(item["thumbnail"]?.let(::extractThumbnailUrl).orEmpty()).ifBlank { art }
                val cleanAlbum = title.takeIf { !it.equals(tTitle, ignoreCase = true) }.orEmpty()

                Track(
                    id = "ytm_$vid",
                    title = tTitle,
                    artist = artist,
                    album = cleanAlbum,
                    artworkUrl = itemArt,
                    streamUrl = "",
                    durationMs = durStr?.let(::parseDurationMs) ?: 0L,
                    source = SourceType.YT_MUSIC,
                    formatBadge = "YT",
                    metaId = vid,
                )
            }
            if (tracks.isEmpty()) return@runCatching null
            AlbumDetail(browseId = browseId, title = title, subtitle = subtitle, artworkUrl = art, tracks = tracks)
        }.getOrNull()

        if (detail != null) detailCache.put(browseId, detail)
        detail
    }

    suspend fun fetchArtistDetail(browseId: String, fallbackName: String = "", fallbackArt: String = ""): ArtistDetail? = withContext(Dispatchers.IO) {
        if (browseId.isBlank()) return@withContext null
        artistCache.get(browseId)?.let { return@withContext it }

        val detail = runCatching {
            val raw = postInnerTube("browse", buildJsonObject { put("browseId", browseId) })
            val root = Network.json.parseToJsonElement(raw)

            val headers = ArrayList<JsonObject>(2)
            collectByKey(root, "musicImmersiveHeaderRenderer", headers, 1)
            if (headers.isEmpty()) collectByKey(root, "musicVisualHeaderRenderer", headers, 1)
            val header = headers.firstOrNull()

            val name = header?.get("title")?.let(::runsText).orEmpty().ifBlank { fallbackName.ifBlank { "Artist" } }
            val description = header?.get("description")?.let(::runsText).orEmpty()
            val bannerRaw = header?.get("thumbnail")?.let(::extractThumbnailUrl).orEmpty()
                .ifBlank { header?.get("foregroundThumbnail")?.let(::extractThumbnailUrl).orEmpty() }
            val banner = upgradeBannerThumb(bannerRaw).ifBlank { upgradeThumb(fallbackArt) }

            val monthly = header?.get("monthlyListenerCount")?.let(::runsText).orEmpty()
            val subBtn = header?.get("subscriptionButton")?.jsonObject
                ?.get("subscribeButtonRenderer")?.jsonObject
            val subs = subBtn?.get("longSubscriberCountText")?.let(::runsText).orEmpty()
                .ifBlank { subBtn?.get("shortSubscriberCountText")?.let(::runsText).orEmpty() }
                .ifBlank { subBtn?.get("subscriberCountText")?.let(::runsText).orEmpty() }
            val statsLine = listOf(monthly, subs).filter { it.isNotBlank() }.joinToString(" · ")

            // Parse top songs (musicShelfRenderer)
            val songShelves = ArrayList<JsonObject>(2)
            collectByKey(root, "musicShelfRenderer", songShelves, 2)
            val topSongItems = songShelves.firstOrNull()?.get("contents")?.jsonArray
                ?.mapNotNull { el -> el.jsonObject["musicResponsiveListItemRenderer"]?.jsonObject }
                .orEmpty()
            val topSongsBase = topSongItems.mapNotNull { item ->
                val vid = extractVideoId(item) ?: return@mapNotNull null
                val flex = item["flexColumns"]?.jsonArray ?: return@mapNotNull null
                val tTitle = flex.getOrNull(0)?.let(::flexColText)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val meta = flex.getOrNull(1)?.let(::flexColText).orEmpty()
                val parts = meta.split("•", "·").map { it.trim() }.filter { it.isNotBlank() }
                val cleanParts = parts.dropWhile { it.lowercase() in SONG_TYPE_PREFIXES }
                val artist = cleanParts.firstOrNull()?.takeIf { !it.matches(DUR_REGEX) } ?: name
                val albumName = flex.getOrNull(2)?.let(::flexColText).orEmpty()
                    .takeIf { it.isNotBlank() && !isSameAsSingleTitle(it, tTitle) }.orEmpty()
                val durStr = item["fixedColumns"]?.jsonArray?.firstOrNull()?.let {
                    it.jsonObject["musicResponsiveListItemFixedColumnRenderer"]?.jsonObject?.get("text")?.let(::runsText)
                } ?: parts.lastOrNull()?.takeIf { it.matches(DUR_REGEX) }
                val itemArt = upgradeThumb(item["thumbnail"]?.let(::extractThumbnailUrl).orEmpty()).ifBlank { banner }
                Track(
                    id = "ytm_$vid",
                    title = tTitle,
                    artist = artist,
                    album = albumName,
                    artworkUrl = itemArt,
                    streamUrl = "",
                    durationMs = durStr?.let(::parseDurationMs) ?: 0L,
                    source = SourceType.YT_MUSIC,
                    formatBadge = "YT",
                    metaId = vid,
                )
            }.take(16)

            // YouTube Music inline artist page only lists 5 top songs; fetch the full "Show all" playlist when available
            val topSongsPlaylistId = songShelves.firstOrNull()?.get("bottomEndpoint")?.jsonObject
                ?.get("browseEndpoint")?.jsonObject?.str("browseId").orEmpty()
            val topSongs = if (topSongsBase.size < 10 && topSongsPlaylistId.isNotBlank()) {
                val extra = fetchBrowseDetail(topSongsPlaylistId)?.tracks.orEmpty()
                (topSongsBase + extra).distinctBy { it.metaId.ifBlank { it.id } }.take(16)
            } else if (topSongsBase.size < 10) {
                val extra = search(name, YtSearchKind.SONGS, 16).map { it.toTrack() }
                (topSongsBase + extra).distinctBy { it.metaId.ifBlank { it.id } }.take(12)
            } else {
                topSongsBase
            }

            // Parse Albums, Singles & EPs, Videos, and Fans might also like carousels
            val carousels = ArrayList<JsonObject>(10)
            collectByKey(root, "musicCarouselShelfRenderer", carousels, 10)
            var albums = emptyList<MusicItem>()
            var singles = emptyList<MusicItem>()
            var videos = emptyList<MusicItem>()
            var related = emptyList<MusicItem>()
            for (c in carousels) {
                val cTitle = c["header"]?.jsonObject
                    ?.get("musicCarouselShelfBasicHeaderRenderer")?.jsonObject
                    ?.get("title")?.let(::runsText).orEmpty().lowercase()
                val items = c["contents"]?.jsonArray?.mapNotNull(::parseTwoRowOrListItem).orEmpty()
                if (items.isEmpty()) continue
                when {
                    cTitle.contains("album") && albums.isEmpty() -> albums = items.take(14)
                    (cTitle.contains("single") || cTitle.contains("ep")) && singles.isEmpty() -> singles = items.take(14)
                    cTitle.contains("video") && videos.isEmpty() -> videos = items.take(12)
                    (cTitle.contains("fan") || cTitle.contains("similar") || cTitle.contains("related")) && related.isEmpty() -> {
                        related = items.map { it.copy(kind = MusicKind.ARTIST) }.take(14)
                    }
                }
            }

            // Pick latest release (highest 4-digit year across albums + singles, falling back to first album/single)
            val yearRegex = Regex("""\b(19|20)\d{2}\b""")
            val latest = (albums + singles).maxByOrNull { item ->
                yearRegex.find(item.subtitle)?.value?.toIntOrNull() ?: 0
            } ?: albums.firstOrNull() ?: singles.firstOrNull()

            ArtistDetail(
                browseId = browseId,
                name = name,
                statsLine = statsLine,
                description = description,
                bannerUrl = banner,
                latestRelease = latest,
                topSongs = topSongs,
                albums = albums,
                singlesAndEps = singles,
                videos = videos,
                relatedArtists = related,
            )
        }.getOrNull()

        if (detail != null) artistCache.put(browseId, detail)
        detail
    }

    private fun upgradeBannerThumb(url: String): String {
        if (url.isBlank()) return ""
        return url
            .replace(Regex("""=w\d+-h\d+"""), "=w1280-h720")
            .replace(Regex("""=s\d+"""), "=s1080")
    }

    suspend fun fetchUpNext(videoId: String, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext emptyList()
        upNextCache.get(videoId)?.let { return@withContext it }

        val tracks = runCatching {
            val raw = postInnerTube(
                "next",
                buildJsonObject {
                    put("videoId", videoId)
                    put("playlistId", "RDAMVM$videoId")
                    put("isAudioOnly", true)
                },
            )
            val root = Network.json.parseToJsonElement(raw)
            val panels = ArrayList<JsonObject>(limit)
            collectByKey(root, "playlistPanelVideoRenderer", panels, limit)
            panels.mapNotNull(::parsePanelVideo)
        }.getOrDefault(emptyList())

        if (tracks.isNotEmpty()) upNextCache.put(videoId, tracks)
        tracks
    }

    suspend fun fetchLyrics(videoId: String): String = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext ""
        lyricsCache.get(videoId)?.let { return@withContext it }

        val text = runCatching {
            val nextRaw = postInnerTube(
                "next",
                buildJsonObject {
                    put("videoId", videoId)
                    put("playlistId", "RDAMVM$videoId")
                    put("isAudioOnly", true)
                },
            )
            val browseId = findLyricsBrowseId(Network.json.parseToJsonElement(nextRaw))
                ?: return@runCatching ""
            val lyrRaw = postInnerTube("browse", buildJsonObject { put("browseId", browseId) })
            val shelves = ArrayList<JsonObject>(1)
            collectByKey(Network.json.parseToJsonElement(lyrRaw), "musicDescriptionShelfRenderer", shelves, 1)
            shelves.firstOrNull()?.get("description")?.let(::runsText).orEmpty()
        }.getOrDefault("")

        if (text.isNotBlank()) lyricsCache.put(videoId, text)
        text
    }

    /**
     * Unauthenticated InnerTube `player` endpoint: extracts duration/metadata and any direct unencrypted audio URL.
     * Never bypasses ciphers or BotGuard.
     */
    suspend fun fetchPlayer(videoId: String): PlayerInfo = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext PlayerInfo()
        runCatching {
            val raw = postInnerTube("player", buildJsonObject { put("videoId", videoId) })
            val root = Network.json.parseToJsonElement(raw).jsonObject
            val lengthSec = root["videoDetails"]?.jsonObject?.str("lengthSeconds")?.toLongOrNull() ?: 0L
            val formats = root["streamingData"]?.jsonObject?.get("adaptiveFormats")?.jsonArray
            val best = formats?.mapNotNull { it as? JsonObject }
                ?.filter {
                    val mime = it.str("mimeType").orEmpty()
                    val url = it.str("url").orEmpty()
                    mime.startsWith("audio/") && url.startsWith("https://")
                }
                ?.maxByOrNull { it["bitrate"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0 }
            val br = (best?.get("bitrate")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0) / 1000
            PlayerInfo(
                durationMs = lengthSec * 1000L,
                directAudioUrl = best?.str("url").orEmpty(),
                mimeType = best?.str("mimeType").orEmpty(),
                bitrateKbps = br,
            )
        }.getOrDefault(PlayerInfo())
    }

    /**
     * Unauthenticated InnerTube `music/get_search_suggestions` endpoint for instant autocomplete.
     */
    suspend fun fetchSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        suggestionsCache.get(q.lowercase())?.let { return@withContext it }
        val out = runCatching {
            val raw = postInnerTube("music/get_search_suggestions", buildJsonObject { put("input", q) })
            val root = Network.json.parseToJsonElement(raw)
            val renderers = ArrayList<JsonObject>(10)
            collectByKey(root, "searchSuggestionRenderer", renderers, 10)
            renderers.mapNotNull { r ->
                r["suggestion"]?.let(::runsText)?.trim()?.takeIf { it.isNotBlank() }
            }.distinct().take(6)
        }.getOrDefault(emptyList())
        if (out.isNotEmpty()) suggestionsCache.put(q.lowercase(), out)
        out
    }

    /**
     * Unauthenticated InnerTube `music/get_queue` endpoint to resolve tracks into a playback queue.
     */
    suspend fun fetchQueue(videoIds: List<String> = emptyList(), playlistId: String = ""): List<Track> =
        withContext(Dispatchers.IO) {
            if (videoIds.isEmpty() && playlistId.isBlank()) return@withContext emptyList()
            runCatching {
                val body = buildJsonObject {
                    if (videoIds.isNotEmpty()) {
                        put("videoIds", JsonArray(videoIds.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                    }
                    if (playlistId.isNotBlank()) put("playlistId", playlistId)
                }
                val raw = postInnerTube("music/get_queue", body)
                val items = ArrayList<JsonObject>(25)
                collectByKey(Network.json.parseToJsonElement(raw), "playlistPanelVideoRenderer", items, 25)
                items.mapNotNull(::parsePanelVideo)
            }.getOrDefault(emptyList())
        }

    private fun parsePanelVideo(p: JsonObject): Track? {
        val vid = p.str("videoId") ?: return null
        val title = p["title"]?.let(::runsText)?.takeIf { it.isNotBlank() } ?: return null
        val longByline = p["longBylineText"]?.let(::runsText).orEmpty()
        val shortByline = p["shortBylineText"]?.let(::runsText).orEmpty()
        val byline = longByline.ifBlank { shortByline }
        val (artist, album) = parseArtistAlbumFromSubtitle(byline, title)
        val durStr = p["lengthText"]?.let(::runsText)
        val art = upgradeThumb(p["thumbnail"]?.let(::extractThumbnailUrl).orEmpty())
        return Track(
            id = "ytm_$vid",
            title = title,
            artist = artist,
            album = album,
            artworkUrl = art,
            streamUrl = "",
            durationMs = durStr?.let(::parseDurationMs) ?: 0L,
            source = SourceType.YT_MUSIC,
            formatBadge = "YT",
            metaId = vid,
        )
    }

    private fun postInnerTube(endpoint: String, body: JsonObject): String {
        val merged = buildJsonObject {
            put("context", buildJsonObject {
                put("client", buildJsonObject {
                    put("clientName", CLIENT_NAME)
                    put("clientVersion", CLIENT_VERSION)
                    put("hl", "en")
                    put("gl", "IN")
                })
            })
            for ((k, v) in body) put(k, v)
        }.toString()

        val auth = authProvider()
        val headers = mutableMapOf(
            "Origin" to ORIGIN,
            "Referer" to "$ORIGIN/",
            "X-YouTube-Client-Name" to CLIENT_NAME_ID,
            "X-YouTube-Client-Version" to CLIENT_VERSION,
            "User-Agent" to "Mozilla/5.0",
        )
        if (auth.cookie.isNotBlank()) {
            headers["Cookie"] = auth.cookie
            headers["X-Goog-AuthUser"] = "0"
            // Auto-compute fresh SAPISIDHASH so signed-in FEmusic_home & Liked Music return real personalized picks
            val computed = auth.authHeader.takeIf { it.isNotBlank() } ?: computeSapiSidHash(auth.cookie, ORIGIN)
            if (!computed.isNullOrBlank()) {
                headers["Authorization"] = computed
                headers["X-Origin"] = ORIGIN
            }
        } else if (auth.authHeader.isNotBlank()) {
            headers["Authorization"] = auth.authHeader
        }

        return Network.postJson("$BASE_URL$endpoint?prettyPrint=false", merged, headers)
    }

    private fun computeSapiSidHash(cookie: String, origin: String): String? {
        val sapisid = extractCookieValue(cookie, "SAPISID")
            ?: extractCookieValue(cookie, "__Secure-3PAPISID")
            ?: extractCookieValue(cookie, "__Secure-1PAPISID")
            ?: return null
        val ts = System.currentTimeMillis() / 1000L
        val raw = "$ts $sapisid $origin"
        val hash = MessageDigest.getInstance("SHA-1")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${ts}_$hash"
    }

    private fun extractCookieValue(cookieHeader: String, name: String): String? {
        for (part in cookieHeader.split(';')) {
            val trimmed = part.trim()
            val eq = trimmed.indexOf('=')
            if (eq > 0 && trimmed.substring(0, eq).trim() == name) {
                return trimmed.substring(eq + 1).trim().takeIf { it.isNotBlank() }
            }
        }
        return null
    }

    private fun parseTwoRowOrListItem(el: JsonElement): MusicItem? {
        val obj = el as? JsonObject ?: return null
        val twoRow = obj["musicTwoRowItemRenderer"] as? JsonObject
        if (twoRow != null) {
            val title = twoRow["title"]?.let(::runsText)?.takeIf { it.isNotBlank() } ?: return null
            val subtitle = twoRow["subtitle"]?.let(::runsText).orEmpty()
            val art = upgradeThumb(twoRow["thumbnailRenderer"]?.let(::extractThumbnailUrl).orEmpty())
            val nav = twoRow["navigationEndpoint"]?.jsonObject
            val videoId = nav?.get("watchEndpoint")?.jsonObject?.str("videoId").orEmpty()
            val browseId = nav?.get("browseEndpoint")?.jsonObject?.str("browseId").orEmpty()
            if (videoId.isBlank() && browseId.isBlank()) return null
            val kind = when {
                videoId.isNotBlank() -> MusicKind.SONG
                browseId.startsWith("MPREb") -> MusicKind.ALBUM
                browseId.startsWith("UC") -> MusicKind.ARTIST
                else -> MusicKind.PLAYLIST
            }
            val cleanedSub = cleanSubtitleText(subtitle, kind, title)
            return MusicItem(
                id = videoId.ifBlank { browseId },
                title = title,
                subtitle = cleanedSub.ifBlank { if (kind == MusicKind.SONG) "" else kind.label },
                artworkUrl = art,
                kind = kind,
                videoId = videoId,
                browseId = browseId,
            )
        }
        val list = obj["musicResponsiveListItemRenderer"] as? JsonObject
        return if (list != null) parseListItem(list, YtSearchKind.SONGS) else null
    }

    private fun parseListItem(item: JsonObject, defaultKind: YtSearchKind): MusicItem? {
        val flex = item["flexColumns"]?.jsonArray ?: return null
        val title = flex.getOrNull(0)?.let(::flexColText)?.takeIf { it.isNotBlank() } ?: return null
        val meta = flex.getOrNull(1)?.let(::flexColText).orEmpty()
        val videoId = extractVideoId(item).orEmpty()
        val browseId = item["navigationEndpoint"]?.jsonObject
            ?.get("browseEndpoint")?.jsonObject?.str("browseId").orEmpty()
        if (videoId.isBlank() && browseId.isBlank()) return null

        val kind = when {
            defaultKind == YtSearchKind.ALBUMS || browseId.startsWith("MPREb") -> MusicKind.ALBUM
            defaultKind == YtSearchKind.PLAYLISTS || browseId.startsWith("VL") -> MusicKind.PLAYLIST
            defaultKind == YtSearchKind.ARTISTS || browseId.startsWith("UC") -> MusicKind.ARTIST
            else -> MusicKind.SONG
        }
        val art = upgradeThumb(item["thumbnail"]?.let(::extractThumbnailUrl).orEmpty())
        val durPart = meta.split("•").map { it.trim() }.lastOrNull()?.takeIf { it.matches(DUR_REGEX) }
        val cleanedMeta = cleanSubtitleText(meta, kind, title)
        return MusicItem(
            id = videoId.ifBlank { browseId },
            title = title,
            subtitle = cleanedMeta.ifBlank { if (kind == MusicKind.SONG) "" else kind.label },
            artworkUrl = art,
            kind = kind,
            videoId = videoId,
            browseId = browseId,
            durationMs = durPart?.let(::parseDurationMs) ?: 0L,
        )
    }

    private fun extractVideoId(item: JsonObject): String? {
        return item["playlistItemData"]?.jsonObject?.str("videoId")?.takeIf { it.isNotBlank() }
            ?: item["overlay"]?.jsonObject
                ?.get("musicItemThumbnailOverlayRenderer")?.jsonObject
                ?.get("content")?.jsonObject
                ?.get("musicPlayButtonRenderer")?.jsonObject
                ?.get("playNavigationEndpoint")?.jsonObject
                ?.get("watchEndpoint")?.jsonObject?.str("videoId")
                ?.takeIf { it.isNotBlank() }
    }

    private fun findLyricsBrowseId(el: JsonElement): String? = when (el) {
        is JsonObject -> {
            val bid = el.str("browseId")
            if (bid != null && bid.startsWith("MPLYt")) bid
            else el.values.firstNotNullOfOrNull(::findLyricsBrowseId)
        }
        is JsonArray -> el.firstNotNullOfOrNull(::findLyricsBrowseId)
        else -> null
    }

    private fun extractThumbnailUrl(el: JsonElement): String {
        val list = ArrayList<String>(2)
        collectThumbUrls(el, list)
        return list.lastOrNull().orEmpty()
    }

    private fun collectThumbUrls(el: JsonElement, out: MutableList<String>) {
        when (el) {
            is JsonObject -> {
                val arr = el["thumbnails"] as? JsonArray
                if (arr != null) {
                    val candidates = arr.mapNotNull { it as? JsonObject }
                    val best = candidates.maxByOrNull { t ->
                        val w = runCatching { t["width"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L }.getOrDefault(0L)
                        val h = runCatching { t["height"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L }.getOrDefault(0L)
                        w * h
                    } ?: candidates.lastOrNull()
                    val url = best?.str("url") ?: candidates.lastOrNull()?.str("url")
                    if (!url.isNullOrBlank()) out += url
                    return
                }
                for (v in el.values) collectThumbUrls(v, out)
            }
            is JsonArray -> for (v in el) collectThumbUrls(v, out)
            else -> Unit
        }
    }

    private fun collectByKey(el: JsonElement, key: String, out: MutableList<JsonObject>, limit: Int) {
        if (out.size >= limit) return
        when (el) {
            is JsonObject -> {
                val hit = el[key] as? JsonObject
                if (hit != null) {
                    out += hit
                    if (out.size >= limit) return
                } else {
                    for (v in el.values) {
                        collectByKey(v, key, out, limit)
                        if (out.size >= limit) return
                    }
                }
            }
            is JsonArray -> for (v in el) {
                collectByKey(v, key, out, limit)
                if (out.size >= limit) return
            }
            else -> Unit
        }
    }

    private fun flexColText(col: JsonElement): String =
        col.jsonObject["musicResponsiveListItemFlexColumnRenderer"]
            ?.jsonObject?.get("text")?.let(::runsText).orEmpty()

    private fun runsText(el: JsonElement): String {
        val runs = (el as? JsonObject)?.get("runs") as? JsonArray ?: return ""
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

    private fun upgradeThumb(url: String): String =
        if (url.isBlank()) "" else url.replace(Regex("""=w\d+-h\d+"""), "=w544-h544")

    private fun JsonObject.str(key: String): String? =
        runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull()

    companion object {
        private const val BASE_URL = "https://music.youtube.com/youtubei/v1/"
        private const val ORIGIN = "https://music.youtube.com"
        private const val CLIENT_NAME = "WEB_REMIX"
        private const val CLIENT_NAME_ID = "67"
        private const val CLIENT_VERSION = "1.20241101.01.00"
        private const val HOME_KEY = "home_default"
        private const val EXPLORE_KEY = "explore_default"
        private val DUR_REGEX = Regex("""\d{1,2}:\d{2}(:\d{2})?""")
    }
}
