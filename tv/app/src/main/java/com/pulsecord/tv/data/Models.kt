package com.pulsecord.tv.data

import kotlinx.serialization.Serializable

@Serializable
enum class SourceType(val label: String) {
    YT_MUSIC("YT Music"),
    AUDIUS("Audius"),
    ARCHIVE("Archive"),
    RADIO("Radio"),
    SUBSONIC("Subsonic"),
    JELLYFIN("Jellyfin"),
    ADDON("Repo"),
    DIRECT("Direct URL"),
}

@Serializable
enum class RepoType(val label: String, val hint: String) {
    JSON_ADDON("JSON Addon Manifest", "https://repo.example.com/manifest.json"),
    SUBSONIC("Subsonic / Navidrome", "https://music.example.com"),
    JELLYFIN("Jellyfin", "https://jellyfin.example.com"),
    PIPED("Piped (YT Audio)", "https://pipedapi.example.com"),
    INVIDIOUS("Invidious (YT Audio)", "https://invidious.example.com"),
}

@Serializable
data class MusicRepo(
    val id: String,
    val name: String,
    val type: RepoType,
    val baseUrl: String,
    val username: String = "",
    val secret: String = "",
    val userId: String = "",
    val enabled: Boolean = true,
    val lossless: Boolean = true,
)

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val durationMs: Long = 0L,
    val source: SourceType = SourceType.AUDIUS,
    val repoId: String = "",
    val formatBadge: String = "",
    val bitrateKbps: Int = 0,
    val isLive: Boolean = false,
    val metaId: String = "",
)

@Serializable
data class LyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

@Serializable
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
)

@Serializable
data class LyricsResult(
    val lines: List<LyricLine> = emptyList(),
    val isSynced: Boolean = false,
    val isInstrumental: Boolean = false,
)

enum class RepeatMode { OFF, ALL, ONE }

data class RepoTestResult(
    val ok: Boolean,
    val message: String,
)
