package com.soundwave.mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.Request

@Serializable
data class GoogleOAuthConfig(
    val clientId: String = "",
    val clientSecret: String = "",
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAtMs: Long = 0L,
) {
    val hasClient: Boolean get() = clientId.isNotBlank() && clientSecret.isNotBlank()
    val isSignedIn: Boolean get() = accessToken.isNotBlank() || refreshToken.isNotBlank()
}

data class DeviceCodeResponse(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val expiresInSec: Int,
    val intervalSec: Int,
)

sealed interface DevicePollResult {
    data class Success(val accessToken: String, val refreshToken: String, val expiresInSec: Int) : DevicePollResult
    data object Pending : DevicePollResult
    data object SlowDown : DevicePollResult
    data class Error(val message: String) : DevicePollResult
}

/**
 * Official Google OAuth 2.0 for TV and Limited-Input Devices.
 * Works legitimately with just a phone browser at google.com/device — zero embedded WebView,
 * zero "This browser or app may not be secure" block, zero password handling.
 * Requires the user's own Google Cloud OAuth Client ID + Secret (type: TVs and Limited Input devices)
 * with YouTube Data API v3 enabled.
 */
object GoogleDeviceAuth {
    private const val DEVICE_CODE_URL = "https://oauth2.googleapis.com/device/code"
    private const val TOKEN_URL = "https://oauth2.googleapis.com/token"
    private const val YT_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"
    private const val YT_API = "https://www.googleapis.com/youtube/v3"

    suspend fun requestDeviceCode(clientId: String): Result<DeviceCodeResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("scope", YT_SCOPE)
                .build()
            val req = Request.Builder().url(DEVICE_CODE_URL).post(form).build()
            Network.client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching {
                        Network.json.parseToJsonElement(raw).jsonObject.str("error_description")
                            ?: Network.json.parseToJsonElement(raw).jsonObject.str("error")
                    }.getOrNull() ?: "HTTP ${resp.code}"
                    error(msg)
                }
                val o = Network.json.parseToJsonElement(raw).jsonObject
                DeviceCodeResponse(
                    deviceCode = o.str("device_code") ?: error("Missing device_code"),
                    userCode = o.str("user_code") ?: error("Missing user_code"),
                    verificationUrl = o.str("verification_url") ?: "https://www.google.com/device",
                    expiresInSec = o["expires_in"]?.jsonPrimitive?.intOrNull ?: 1800,
                    intervalSec = (o["interval"]?.jsonPrimitive?.intOrNull ?: 5).coerceAtLeast(3),
                )
            }
        }
    }

    suspend fun pollToken(clientId: String, clientSecret: String, deviceCode: String): DevicePollResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val form = FormBody.Builder()
                    .add("client_id", clientId.trim())
                    .add("client_secret", clientSecret.trim())
                    .add("device_code", deviceCode)
                    .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                    .build()
                val req = Request.Builder().url(TOKEN_URL).post(form).build()
                Network.client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val o = runCatching { Network.json.parseToJsonElement(raw).jsonObject }.getOrNull()
                    if (resp.isSuccessful && o != null) {
                        val access = o.str("access_token").orEmpty()
                        if (access.isNotBlank()) {
                            return@withContext DevicePollResult.Success(
                                accessToken = access,
                                refreshToken = o.str("refresh_token").orEmpty(),
                                expiresInSec = o["expires_in"]?.jsonPrimitive?.intOrNull ?: 3600,
                            )
                        }
                    }
                    when (o?.str("error")) {
                        "authorization_pending" -> DevicePollResult.Pending
                        "slow_down" -> DevicePollResult.SlowDown
                        else -> DevicePollResult.Error(o?.str("error_description") ?: o?.str("error") ?: "HTTP ${resp.code}")
                    }
                }
            }.getOrElse { DevicePollResult.Error(it.message ?: "Network error") }
        }

    suspend fun refreshAccessToken(clientId: String, clientSecret: String, refreshToken: String): Result<Pair<String, Int>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val form = FormBody.Builder()
                    .add("client_id", clientId.trim())
                    .add("client_secret", clientSecret.trim())
                    .add("refresh_token", refreshToken)
                    .add("grant_type", "refresh_token")
                    .build()
                val req = Request.Builder().url(TOKEN_URL).post(form).build()
                Network.client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Token refresh failed (${resp.code})")
                    val o = Network.json.parseToJsonElement(raw).jsonObject
                    val token = o.str("access_token") ?: error("Missing access_token")
                    val exp = o["expires_in"]?.jsonPrimitive?.intOrNull ?: 3600
                    token to exp
                }
            }
        }

    suspend fun fetchLikedTracks(accessToken: String, maxPages: Int = 3): List<MusicItem> = withContext(Dispatchers.IO) {
        runCatching {
            val all = mutableListOf<Pair<String, MusicItem>>()
            var pageToken: String? = null
            for (page in 0 until maxPages) {
                val url = buildString {
                    append("$YT_API/videos?part=snippet&myRating=like&maxResults=50")
                    if (!pageToken.isNullOrBlank()) append("&pageToken=$pageToken")
                }
                val raw = Network.getString(url, mapOf("Authorization" to "Bearer $accessToken"))
                val root = Network.json.parseToJsonElement(raw).jsonObject
                val items = root["items"]?.jsonArray ?: break
                for (el in items) {
                    val o = el as? JsonObject ?: continue
                    val vid = o.str("id") ?: continue
                    val sn = o["snippet"]?.jsonObject ?: continue
                    val title = sn.str("title") ?: continue
                    val catId = sn.str("categoryId").orEmpty()
                    val artist = sn.str("channelTitle").orEmpty().removeSuffix(" - Topic").ifBlank { "YouTube" }
                    val art = bestThumb(sn["thumbnails"]?.jsonObject)
                    all += catId to MusicItem(
                        id = vid,
                        title = title,
                        subtitle = artist,
                        artworkUrl = art,
                        kind = MusicKind.SONG,
                        videoId = vid,
                    )
                }
                pageToken = root.str("nextPageToken")
                if (pageToken.isNullOrBlank()) break
            }
            // Strictly prefer YouTube Music category (10) so non-music likes don't clutter the shelf
            val musicOnly = all.filter { it.first == "10" }.map { it.second }.distinctBy { it.id }
            if (musicOnly.isNotEmpty()) musicOnly else all.map { it.second }.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchMyPlaylists(accessToken: String): List<MusicItem> = withContext(Dispatchers.IO) {
        runCatching {
            val out = mutableListOf<MusicItem>()
            var pageToken: String? = null
            for (page in 0 until 2) {
                val url = buildString {
                    append("$YT_API/playlists?part=snippet,contentDetails&mine=true&maxResults=50")
                    if (!pageToken.isNullOrBlank()) append("&pageToken=$pageToken")
                }
                val raw = Network.getString(url, mapOf("Authorization" to "Bearer $accessToken"))
                val root = Network.json.parseToJsonElement(raw).jsonObject
                val items = root["items"]?.jsonArray ?: break
                for (el in items) {
                    val o = el as? JsonObject ?: continue
                    val pid = o.str("id") ?: continue
                    val sn = o["snippet"]?.jsonObject ?: continue
                    val title = sn.str("title") ?: continue
                    val count = o["contentDetails"]?.jsonObject?.get("itemCount")?.jsonPrimitive?.intOrNull ?: 0
                    out += MusicItem(
                        id = pid,
                        title = title,
                        subtitle = if (count > 0) "$count tracks" else "Playlist",
                        artworkUrl = bestThumb(sn["thumbnails"]?.jsonObject),
                        kind = MusicKind.PLAYLIST,
                        browseId = if (pid.startsWith("PL") || pid.startsWith("FL") || pid.startsWith("LL")) "VL$pid" else pid,
                    )
                }
                pageToken = root.str("nextPageToken")
                if (pageToken.isNullOrBlank()) break
            }
            out.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchPlaylistTracks(
        accessToken: String,
        playlistId: String,
        title: String,
        subtitle: String,
        artworkUrl: String,
    ): AlbumDetail? = withContext(Dispatchers.IO) {
        runCatching {
            val rawPid = playlistId.removePrefix("VL")
            val raw = Network.getString(
                "$YT_API/playlistItems?part=snippet,contentDetails&playlistId=$rawPid&maxResults=50",
                mapOf("Authorization" to "Bearer $accessToken"),
            )
            val items = Network.json.parseToJsonElement(raw).jsonObject["items"]?.jsonArray ?: return@withContext null
            val tracks = items.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val sn = o["snippet"]?.jsonObject ?: return@mapNotNull null
                val vid = sn["resourceId"]?.jsonObject?.str("videoId")
                    ?: o["contentDetails"]?.jsonObject?.str("videoId")
                    ?: return@mapNotNull null
                val tTitle = sn.str("title")?.takeIf { it != "Deleted video" && it != "Private video" } ?: return@mapNotNull null
                val artist = sn.str("videoOwnerChannelTitle").orEmpty().removeSuffix(" - Topic").ifBlank { "YouTube Music" }
                val art = bestThumb(sn["thumbnails"]?.jsonObject).ifBlank { artworkUrl }
                Track(
                    id = "yt_$vid",
                    title = tTitle,
                    artist = artist,
                    album = title,
                    artworkUrl = art,
                    streamUrl = "",
                    source = SourceType.YT_MUSIC,
                    formatBadge = "YT",
                    metaId = vid,
                )
            }
            if (tracks.isEmpty()) null
            else AlbumDetail(
                browseId = playlistId,
                title = title,
                subtitle = subtitle.ifBlank { "${tracks.size} tracks" },
                artworkUrl = artworkUrl.ifBlank { tracks.first().artworkUrl },
                tracks = tracks,
            )
        }.getOrNull()
    }

    suspend fun fetchSubscribedArtists(accessToken: String): List<MusicItem> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = Network.getString(
                "$YT_API/subscriptions?part=snippet&mine=true&maxResults=50&order=relevance",
                mapOf("Authorization" to "Bearer $accessToken"),
            )
            val items = Network.json.parseToJsonElement(raw).jsonObject["items"]?.jsonArray ?: return@withContext emptyList()
            val mapped = items.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val sn = o["snippet"]?.jsonObject ?: return@mapNotNull null
                val rawTitle = sn.str("title") ?: return@mapNotNull null
                val isMusic = rawTitle.endsWith(" - Topic") ||
                    rawTitle.contains("Music", ignoreCase = true) ||
                    rawTitle.contains("Records", ignoreCase = true) ||
                    rawTitle.contains("VEVO", ignoreCase = true) ||
                    rawTitle.contains("Official", ignoreCase = true)
                val cleanName = rawTitle.removeSuffix(" - Topic").trim()
                val chId = sn["resourceId"]?.jsonObject?.str("channelId").orEmpty()
                isMusic to MusicItem(
                    id = chId.ifBlank { cleanName },
                    title = cleanName,
                    subtitle = if (isMusic) "Artist" else "Channel",
                    artworkUrl = bestThumb(sn["thumbnails"]?.jsonObject),
                    kind = MusicKind.ARTIST,
                    browseId = chId,
                )
            }
            val musicFirst = mapped.filter { it.first }.map { it.second }
            if (musicFirst.isNotEmpty()) musicFirst else mapped.map { it.second }.take(20)
        }.getOrDefault(emptyList())
    }

    private fun bestThumb(t: JsonObject?): String {
        if (t == null) return ""
        for (k in listOf("maxres", "standard", "high", "medium", "default")) {
            val u = t[k]?.jsonObject?.str("url")
            if (!u.isNullOrBlank()) return u
        }
        return ""
    }

    private fun JsonObject.str(key: String): String? =
        runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull()
}
