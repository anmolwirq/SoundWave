package com.pulsecord.mobile.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.pulsecord.mobile.PulseCordApp
import com.pulsecord.mobile.data.AlbumDetail
import com.pulsecord.mobile.data.DevicePollResult
import com.pulsecord.mobile.data.FastImageCache
import com.pulsecord.mobile.data.GoogleDeviceAuth
import com.pulsecord.mobile.data.GoogleOAuthConfig
import com.pulsecord.mobile.data.LyricLine
import com.pulsecord.mobile.data.LyricsResult
import com.pulsecord.mobile.data.LyricsClient
import com.pulsecord.mobile.data.MusicItem
import com.pulsecord.mobile.data.MusicKind
import com.pulsecord.mobile.data.MusicRepo
import com.pulsecord.mobile.data.MusicShelf
import com.pulsecord.mobile.data.MusicSources
import com.pulsecord.mobile.data.PhoneConfigServer
import com.pulsecord.mobile.data.RepeatMode
import com.pulsecord.mobile.data.RepoTestResult
import com.pulsecord.mobile.data.SavedYtPlaylist
import com.pulsecord.mobile.data.SourceType
import com.pulsecord.mobile.data.Track
import com.pulsecord.mobile.data.YouTubeMusicRepository
import com.pulsecord.mobile.data.YtAuthConfig
import com.pulsecord.mobile.data.YtSearchKind
import com.pulsecord.mobile.data.YtTasteProfile
import com.pulsecord.mobile.playback.PlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TvTab(val label: String) {
    LISTEN_NOW("Listen Now"),
    BROWSE("Browse"),
    RADIO("Radio"),
    LIBRARY("Library"),
    NOW_PLAYING("Now Playing"),
    REPOS("Repos"),
    SEARCH("Search"),
    SETTINGS("Settings"),
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    YT_MUSIC("YT Music"),
    AUDIUS("Audius"),
    ARCHIVE("Archive FLAC"),
    RADIO("Radio"),
    REPOS("My Repos"),
}

data class UiState(
    val tab: TvTab = TvTab.LISTEN_NOW,
    val showNowPlaying: Boolean = false,
    val isLoadingHome: Boolean = true,
    val ytHomeShelves: List<MusicShelf> = emptyList(),
    val ytExploreShelves: List<MusicShelf> = emptyList(),
    val ytMusicFeatured: List<Track> = emptyList(),
    val audiusTrending: List<Track> = emptyList(),
    val archiveFeatured: List<Track> = emptyList(),
    val radioFeatured: List<Track> = emptyList(),
    val repoFeatured: List<Track> = emptyList(),

    val activeDetail: AlbumDetail? = null,
    val isLoadingDetail: Boolean = false,

    val searchQuery: String = "",
    val searchFilter: SearchFilter = SearchFilter.YT_MUSIC,
    val ytSearchKind: YtSearchKind = YtSearchKind.ALL,
    val searchSuggestions: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val searchResults: List<Track> = emptyList(),
    val ytSearchItems: List<MusicItem> = emptyList(),

    val ytAuth: YtAuthConfig = YtAuthConfig(),
    val googleOAuth: GoogleOAuthConfig = GoogleOAuthConfig(),
    val deviceSignInUrl: String = "",
    val deviceUserCode: String = "",
    val deviceSignInStatus: String = "",
    val deviceSignInActive: Boolean = false,
    val taste: YtTasteProfile = YtTasteProfile(),
    val personalShelves: List<MusicShelf> = emptyList(),

    val repos: List<MusicRepo> = emptyList(),
    val repoTestResults: Map<String, RepoTestResult> = emptyMap(),
    val phoneServerRunning: Boolean = false,
    val phoneServerUrl: String = "",

    val liked: List<Track> = emptyList(),
    val recentUrls: List<String> = emptyList(),
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val autoplayEnabled: Boolean = true,
    val focusAnimStyle: com.pulsecord.mobile.ui.FocusAnimStyle = com.pulsecord.mobile.ui.FocusAnimStyle.SPRING,
    val appAppearance: com.pulsecord.mobile.ui.AppAppearance = com.pulsecord.mobile.ui.AppAppearance.ARTWORK,
    val audioDetail: String = "",

    val lyrics: List<LyricLine> = emptyList(),
    val lyricsSynced: Boolean = false,
    val lyricsInstrumental: Boolean = false,
    val isLoadingLyrics: Boolean = false,
    val toast: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = (app as PulseCordApp).store
    private val _state = MutableStateFlow(
        UiState(
            repos = store.loadRepos(),
            liked = store.loadLiked(),
            recentUrls = store.loadRecentUrls(),
            ytAuth = store.loadYtAuth(),
            googleOAuth = store.loadGoogleOAuth(),
            taste = store.loadTaste(),
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    // Dedicated ambient backdrop flow so D-pad horizontal scrolling never recomposes UI shelves!
    private val _backdropArtworkUrl = MutableStateFlow<String?>(null)
    val backdropArtworkUrl: StateFlow<String?> = _backdropArtworkUrl.asStateFlow()
    private var backdropDebounceJob: Job? = null

    val ytRepo = YouTubeMusicRepository { _state.value.ytAuth }

    private var controller: MediaController? = null
    private var usingYtEmbed = false
    private var positionJob: Job? = null
    private var lyricsJob: Job? = null
    private var searchJob: Job? = null
    private var suggestJob: Job? = null
    private var playJob: Job? = null
    private var toastJob: Job? = null
    private var deviceAuthJob: Job? = null

    private val phoneServer = PhoneConfigServer(
        port = 8090,
        onAddRepo = { repo ->
            viewModelScope.launch { addRepo(repo) }
        },
        onPlayUrl = { url, title ->
            viewModelScope.launch { playDirectUrl(url, title) }
        },
        onSaveYtAuth = { cookie, auth ->
            viewModelScope.launch { saveYtAuth(cookie, auth) }
        },
        onSaveArtists = { csv ->
            viewModelScope.launch { saveFavoriteArtists(csv) }
        },
        onAddPlaylistLink = { id, title ->
            viewModelScope.launch { addYtPlaylist(id, title) }
        },
        onSaveOAuthClient = { cid, sec ->
            viewModelScope.launch { saveGoogleOAuthClient(cid, sec) }
        },
    )

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (usingYtEmbed) return
            _state.update { it.copy(isPlaying = isPlaying) }
            syncPositionTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (usingYtEmbed) return
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = controller?.duration?.takeIf { it > 0 } ?: 0L
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = if (dur > 0) dur else it.currentTrack?.durationMs ?: 0L,
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                onTrackEnded()
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            val detail = extractAudioDetail(tracks)
            if (detail.isNotBlank()) {
                _state.update { it.copy(audioDetail = detail) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            showToast("Playback error: ${error.errorCodeName}")
            _state.update { it.copy(isBuffering = false, isPlaying = false) }
        }
    }

    init {
        LyricsClient.init(app)
        _state.update {
            it.copy(
                focusAnimStyle = com.pulsecord.mobile.ui.FocusAnimStyle.fromKey(store.loadFocusAnimStyle()),
                appAppearance = com.pulsecord.mobile.ui.AppAppearance.fromKey(store.loadAppAppearance()),
            )
        }
        connectMediaController()
        observePlaybackBridge()
        loadHome()
    }

    private fun connectMediaController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener(
            {
                runCatching {
                    val ctrl = future.get()
                    controller = ctrl
                    ctrl.addListener(playerListener)
                }
            },
            ContextCompat.getMainExecutor(ctx),
        )
    }

    fun selectTab(tab: TvTab) {
        val cur = _state.value
        if (cur.tab == tab && !cur.showNowPlaying && cur.activeDetail == null && !cur.isLoadingDetail) {
            return
        }
        _state.update {
            it.copy(
                tab = tab,
                showNowPlaying = false,
                activeDetail = null,
                isLoadingDetail = false,
            )
        }
    }

    fun onCardFocused(artworkUrl: String) {
        if (artworkUrl.isBlank()) return
        if (_state.value.appAppearance != com.pulsecord.mobile.ui.AppAppearance.ARTWORK) return
        if (artworkUrl == _backdropArtworkUrl.value) {
            backdropDebounceJob?.cancel()
            return
        }
        backdropDebounceJob?.cancel()
        backdropDebounceJob = viewModelScope.launch {
            delay(180L)
            if (_state.value.appAppearance == com.pulsecord.mobile.ui.AppAppearance.ARTWORK) {
                _backdropArtworkUrl.value = artworkUrl
            }
        }
    }

    fun openNowPlaying() {
        if (_state.value.currentTrack != null) {
            _state.update { it.copy(showNowPlaying = true) }
            syncPositionTicker()
        }
    }

    fun closeNowPlaying() {
        _state.update { it.copy(showNowPlaying = false) }
        syncPositionTicker()
    }

    fun loadHome() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingHome = true) }
            // Emit cached YT Music InnerTube Home & Explore shelves immediately via Flow
            launch {
                ytRepo.homeFeedFlow().collect { shelves ->
                    _state.update { it.copy(ytHomeShelves = shelves) }
                }
            }
            launch {
                ytRepo.exploreFeedFlow().collect { shelves ->
                    _state.update { it.copy(ytExploreShelves = shelves) }
                }
            }
            launch { loadPersonalShelves() }
            val ytDef = async { MusicSources.ytMusicFeatured(14) }
            val aDef = async { MusicSources.audiusTrending(16) }
            val arDef = async { MusicSources.archiveFeatured(14) }
            val rDef = async { MusicSources.radioFeatured(16) }
            val repos = _state.value.repos.filter { it.enabled }
            val repoDef = async {
                repos.take(3).flatMap { MusicSources.browseRepo(it).take(10) }
            }
            _state.update {
                it.copy(
                    isLoadingHome = false,
                    ytMusicFeatured = ytDef.await(),
                    audiusTrending = aDef.await(),
                    archiveFeatured = arDef.await(),
                    radioFeatured = rDef.await(),
                    repoFeatured = repoDef.await(),
                )
            }
        }
    }

    fun openMixDetail(query: String, title: String, subtitle: String, artworkUrl: String = "") {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoadingDetail = true,
                    activeDetail = AlbumDetail(
                        browseId = "mix_${query.hashCode()}",
                        title = title,
                        subtitle = subtitle,
                        artworkUrl = artworkUrl,
                        tracks = emptyList(),
                    ),
                )
            }
            val songs = ytRepo.search(query, YtSearchKind.SONGS, 24).map { it.toTrack() }
            if (songs.isNotEmpty()) {
                _state.update {
                    it.copy(
                        isLoadingDetail = false,
                        activeDetail = AlbumDetail(
                            browseId = "mix_${query.hashCode()}",
                            title = title,
                            subtitle = subtitle.ifBlank { "${songs.size} tracks" },
                            artworkUrl = artworkUrl.ifBlank { songs.first().artworkUrl },
                            tracks = songs,
                        ),
                    )
                }
            } else {
                _state.update { it.copy(isLoadingDetail = false, activeDetail = null) }
                showToast("Could not load $title")
            }
        }
    }

    fun playMixNow(query: String, title: String) {
        viewModelScope.launch {
            showToast("Starting $title…")
            val songs = ytRepo.search(query, YtSearchKind.SONGS, 20).map { it.toTrack() }
            if (songs.isNotEmpty()) {
                playFromList(songs.first(), songs, openPlayer = true)
            } else {
                showToast("Could not start $title")
            }
        }
    }

    fun openDetailForShelf(title: String, subtitle: String, items: List<MusicItem>) {
        val tracks = items.filter { it.videoId.isNotBlank() }.map { it.toTrack() }
        if (tracks.isEmpty()) return
        _state.update {
            it.copy(
                isLoadingDetail = false,
                activeDetail = AlbumDetail(
                    browseId = "shelf_${title.hashCode()}",
                    title = title,
                    subtitle = subtitle.ifBlank { "${tracks.size} tracks" },
                    artworkUrl = tracks.first().artworkUrl,
                    tracks = tracks,
                ),
            )
        }
    }

    fun openMusicItem(item: MusicItem, shelfItems: List<MusicItem> = emptyList()) {
        if (item.kind == MusicKind.SONG && item.videoId.isNotBlank()) {
            val queue = shelfItems.filter { it.kind == MusicKind.SONG && it.videoId.isNotBlank() }
                .map { it.toTrack() }
                .ifEmpty { listOf(item.toTrack()) }
            playFromList(item.toTrack(), queue, openPlayer = true)
            // Populate real YT Music "Up Next" radio queue in background
            viewModelScope.launch {
                val upNext = ytRepo.fetchUpNext(item.videoId, 18)
                if (upNext.isNotEmpty() && _state.value.currentTrack?.metaId == item.videoId) {
                    val cur = _state.value.currentTrack!!
                    val merged = listOf(cur) + upNext.filterNot { it.metaId == item.videoId }
                    _state.update { it.copy(queue = merged, currentIndex = 0) }
                }
            }
        } else if (item.kind == MusicKind.ARTIST) {
            viewModelScope.launch {
                _state.update { it.copy(isLoadingDetail = true, activeDetail = AlbumDetail(item.id, item.title, item.subtitle, item.artworkUrl, emptyList())) }
                val songs = ytRepo.search(item.title, YtSearchKind.SONGS, 24).map { it.toTrack() }
                val detail = if (songs.isNotEmpty()) {
                    AlbumDetail(item.id, item.title, "${songs.size} top songs", item.artworkUrl.ifBlank { songs.first().artworkUrl }, songs)
                } else null
                _state.update { it.copy(isLoadingDetail = false, activeDetail = detail ?: it.activeDetail) }
                if (detail == null) showToast("Could not load songs for ${item.title}")
            }
        } else if (item.browseId.isNotBlank()) {
            viewModelScope.launch {
                _state.update { it.copy(isLoadingDetail = true, activeDetail = AlbumDetail(item.browseId, item.title, item.subtitle, item.artworkUrl, emptyList())) }
                var detail: AlbumDetail? = null
                // Use signed-in Google OAuth token first so private/personal playlists load reliably!
                if (item.kind == MusicKind.PLAYLIST) {
                    val token = getValidGoogleAccessToken()
                    if (!token.isNullOrBlank()) {
                        detail = GoogleDeviceAuth.fetchPlaylistTracks(
                            accessToken = token,
                            playlistId = item.browseId,
                            title = item.title,
                            subtitle = item.subtitle,
                            artworkUrl = item.artworkUrl,
                        )
                    }
                }
                if (detail == null) {
                    detail = ytRepo.fetchBrowseDetail(item.browseId)
                }
                _state.update {
                    it.copy(
                        isLoadingDetail = false,
                        activeDetail = detail ?: it.activeDetail,
                    )
                }
                if (detail == null) showToast("Could not load tracklist for ${item.title}")
            }
        }
    }

    fun closeDetail() {
        _state.update { it.copy(activeDetail = null, isLoadingDetail = false) }
    }

    fun setYtSearchKind(kind: YtSearchKind) {
        _state.update { it.copy(ytSearchKind = kind) }
        if (_state.value.searchQuery.isNotBlank()) runSearch()
    }

    fun saveYtAuth(cookie: String, authHeader: String, accountLabel: String = "") {
        val cfg = YtAuthConfig(
            cookie = cookie.trim(),
            authHeader = authHeader.trim(),
            accountLabel = accountLabel.ifBlank { if (cookie.isNotBlank() || authHeader.isNotBlank()) "Google Account" else "" },
        )
        store.saveYtAuth(cfg)
        ytRepo.clearCache()
        _state.update { it.copy(ytAuth = cfg) }
        showToast(
            if (cfg.isConfigured) "Signed in — loading your YouTube Music suggestions"
            else "Signed out of YouTube Music"
        )
        loadHome()
    }

    fun signOutYt() {
        saveYtAuth("", "", "")
        cancelGoogleDeviceSignIn()
        val keepClient = _state.value.googleOAuth.copy(accessToken = "", refreshToken = "", expiresAtMs = 0L)
        store.saveGoogleOAuth(keepClient)
        _state.update { it.copy(googleOAuth = keepClient) }
        viewModelScope.launch { loadPersonalShelves() }
    }

    fun saveGoogleOAuthClient(clientId: String, clientSecret: String) {
        val updated = _state.value.googleOAuth.copy(clientId = clientId.trim(), clientSecret = clientSecret.trim())
        store.saveGoogleOAuth(updated)
        _state.update { it.copy(googleOAuth = updated) }
        startGoogleDeviceSignIn()
    }

    fun startGoogleDeviceSignIn() {
        val cfg = _state.value.googleOAuth
        if (!cfg.hasClient) {
            _state.update {
                it.copy(
                    deviceSignInActive = false,
                    deviceUserCode = "",
                    deviceSignInStatus = "Paste your Google OAuth TV Client ID & Secret from your phone to get a sign-in code.",
                )
            }
            return
        }
        deviceAuthJob?.cancel()
        _state.update {
            it.copy(
                deviceSignInActive = true,
                deviceUserCode = "",
                deviceSignInUrl = "https://www.google.com/device",
                deviceSignInStatus = "Requesting sign-in code from Google…",
            )
        }
        deviceAuthJob = viewModelScope.launch {
            val codeRes = GoogleDeviceAuth.requestDeviceCode(cfg.clientId)
            val code = codeRes.getOrElse { e ->
                _state.update {
                    it.copy(
                        deviceSignInActive = false,
                        deviceSignInStatus = "Error: ${e.message?.take(90) ?: "Could not request code"}",
                    )
                }
                return@launch
            }
            _state.update {
                it.copy(
                    deviceUserCode = code.userCode,
                    deviceSignInUrl = code.verificationUrl,
                    deviceSignInStatus = "Waiting for approval on your phone…",
                )
            }
            var waitSec = code.intervalSec
            val deadline = System.currentTimeMillis() + code.expiresInSec * 1000L
            while (isActive && System.currentTimeMillis() < deadline) {
                delay(waitSec * 1000L)
                when (val poll = GoogleDeviceAuth.pollToken(cfg.clientId, cfg.clientSecret, code.deviceCode)) {
                    DevicePollResult.Pending -> Unit
                    DevicePollResult.SlowDown -> waitSec += 3
                    is DevicePollResult.Success -> {
                        val saved = cfg.copy(
                            accessToken = poll.accessToken,
                            refreshToken = poll.refreshToken.ifBlank { cfg.refreshToken },
                            expiresAtMs = System.currentTimeMillis() + poll.expiresInSec * 1000L,
                        )
                        store.saveGoogleOAuth(saved)
                        _state.update {
                            it.copy(
                                googleOAuth = saved,
                                deviceSignInActive = false,
                                deviceUserCode = "",
                                deviceSignInStatus = "Signed in!",
                            )
                        }
                        showToast("Signed in to Google! Loading your library…")
                        loadPersonalShelves()
                        return@launch
                    }
                    is DevicePollResult.Error -> {
                        _state.update {
                            it.copy(deviceSignInActive = false, deviceSignInStatus = "Sign-in failed: ${poll.message}")
                        }
                        return@launch
                    }
                }
            }
            _state.update { it.copy(deviceSignInActive = false, deviceSignInStatus = "Code expired. Press Try Again.") }
        }
    }

    fun cancelGoogleDeviceSignIn() {
        deviceAuthJob?.cancel()
        deviceAuthJob = null
        _state.update { it.copy(deviceSignInActive = false, deviceUserCode = "") }
    }

    fun setSystemGoogleAccount(accountName: String) {
        if (accountName.isBlank()) return
        val cfg = _state.value.ytAuth.copy(accountLabel = accountName)
        store.saveYtAuth(cfg)
        _state.update { it.copy(ytAuth = cfg) }
        showToast("Selected Google account: $accountName")
    }

    private suspend fun getValidGoogleAccessToken(): String? {
        val cfg = _state.value.googleOAuth
        if (!cfg.isSignedIn) return null
        if (cfg.accessToken.isNotBlank() && System.currentTimeMillis() < cfg.expiresAtMs - 60_000L) {
            return cfg.accessToken
        }
        if (cfg.hasClient && cfg.refreshToken.isNotBlank()) {
            val res = GoogleDeviceAuth.refreshAccessToken(cfg.clientId, cfg.clientSecret, cfg.refreshToken).getOrNull()
            if (res != null) {
                val (newTok, expSec) = res
                val updated = cfg.copy(accessToken = newTok, expiresAtMs = System.currentTimeMillis() + expSec * 1000L)
                store.saveGoogleOAuth(updated)
                _state.update { it.copy(googleOAuth = updated) }
                return newTok
            }
        }
        return cfg.accessToken.takeIf { it.isNotBlank() }
    }

    fun saveFavoriteArtists(csv: String) {
        val parsed = csv.split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(12)
        val updated = _state.value.taste.copy(artists = parsed)
        store.saveTaste(updated)
        _state.update { it.copy(taste = updated) }
        showToast("Updated favorite artists (${parsed.size})")
        viewModelScope.launch { loadPersonalShelves() }
    }

    fun addYtPlaylist(playlistId: String, customTitle: String = "") {
        val existing = _state.value.taste.playlists.filterNot { it.id == playlistId }
        val updated = _state.value.taste.copy(
            playlists = listOf(SavedYtPlaylist(playlistId, customTitle)) + existing,
        )
        store.saveTaste(updated)
        _state.update { it.copy(taste = updated) }
        showToast("Added playlist — loading tracks…")
        viewModelScope.launch { loadPersonalShelves() }
    }

    fun removeYtPlaylist(playlistId: String) {
        val updated = _state.value.taste.copy(
            playlists = _state.value.taste.playlists.filterNot { it.id == playlistId },
        )
        store.saveTaste(updated)
        _state.update { it.copy(taste = updated) }
        viewModelScope.launch { loadPersonalShelves() }
    }

    fun clearTaste() {
        val empty = YtTasteProfile()
        store.saveTaste(empty)
        _state.update { it.copy(taste = empty, personalShelves = emptyList()) }
        showToast("Cleared personal suggestions")
    }

    private suspend fun loadPersonalShelves() {
        val taste = _state.value.taste
        val shelves = mutableListOf<MusicShelf>()

        // 0. Real signed-in Google OAuth TV account (Liked Music + Playlists + Subscribed Artists via YouTube Data API v3!)
        val token = getValidGoogleAccessToken()
        if (!token.isNullOrBlank()) {
            val liked = GoogleDeviceAuth.fetchLikedTracks(token)
            if (liked.isNotEmpty()) {
                shelves += MusicShelf(title = "Your Liked Music", subtitle = "${liked.size} songs", items = liked)
            }
            val playlists = GoogleDeviceAuth.fetchMyPlaylists(token)
            if (playlists.isNotEmpty()) {
                shelves += MusicShelf(title = "Your Playlists", subtitle = "${playlists.size} playlists", items = playlists)
            }
            val artists = GoogleDeviceAuth.fetchSubscribedArtists(token)
            if (artists.isNotEmpty()) {
                shelves += MusicShelf(title = "Your Artists", subtitle = "Subscribed", items = artists)
                // Build a live "Made For You" mix from the user's real subscribed artists
                val recs = mutableListOf<MusicItem>()
                for (a in artists.take(4)) {
                    recs += ytRepo.search(a.title, YtSearchKind.SONGS, 5)
                }
                if (recs.isNotEmpty()) {
                    shelves += MusicShelf(
                        title = "Made For You · From Your Artists",
                        subtitle = artists.take(3).joinToString(", ") { it.title },
                        items = recs.distinctBy { it.id }.take(20),
                    )
                }
            }
        }

        if (!taste.isConfigured && shelves.isEmpty()) {
            _state.update { it.copy(personalShelves = emptyList()) }
            return
        }

        // 1. Imported YT Music Playlists (from phone Share → Copy Link)
        for (pl in taste.playlists.take(4)) {
            val browseId = if (pl.id.startsWith("VL") || pl.id.startsWith("PL") || pl.id.startsWith("OLAK")) {
                if (pl.id.startsWith("PL")) "VL${pl.id}" else pl.id
            } else {
                "VL${pl.id}"
            }
            val detail = ytRepo.fetchBrowseDetail(browseId)
            if (detail != null && detail.tracks.isNotEmpty()) {
                val items = detail.tracks.take(18).map { t ->
                    MusicItem(
                        id = t.metaId.ifBlank { t.id },
                        title = t.title,
                        subtitle = com.pulsecord.mobile.data.formatArtistAlbumLine(t.title, t.artist, t.album).replace(" · ", " • "),
                        artworkUrl = t.artworkUrl,
                        kind = MusicKind.SONG,
                        videoId = t.metaId,
                        durationMs = t.durationMs,
                    )
                }
                shelves += MusicShelf(
                    title = pl.title.ifBlank { detail.title },
                    subtitle = "Your Playlist",
                    items = items,
                )
            }
        }

        // 2. Favorite Artists / Moods personalized "For You" mix
        if (taste.artists.isNotEmpty()) {
            val picks = mutableListOf<MusicItem>()
            for (artist in taste.artists.take(4)) {
                picks += ytRepo.search(artist, YtSearchKind.SONGS, 6)
            }
            if (picks.isNotEmpty()) {
                shelves += MusicShelf(
                    title = "For You · Your Artists",
                    subtitle = taste.artists.take(3).joinToString(", "),
                    items = picks.distinctBy { it.id }.take(18),
                )
            }
        }

        _state.update { it.copy(personalShelves = shelves) }
    }

    fun updateSearchQuery(query: String) {
        _state.update {
            if (query.isBlank()) {
                it.copy(
                    searchQuery = query,
                    searchSuggestions = emptyList(),
                    searchResults = emptyList(),
                    ytSearchItems = emptyList(),
                    isSearching = false,
                )
            } else {
                it.copy(searchQuery = query)
            }
        }
        suggestJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _state.update { it.copy(searchSuggestions = emptyList()) }
            return
        }
        suggestJob = viewModelScope.launch {
            delay(220)
            val list = ytRepo.fetchSearchSuggestions(trimmed)
            if (_state.value.searchQuery.trim() == trimmed) {
                _state.update { it.copy(searchSuggestions = list) }
            }
        }
    }

    fun setSearchFilter(filter: SearchFilter) {
        _state.update { it.copy(searchFilter = filter) }
        if (_state.value.searchQuery.isNotBlank()) runSearch()
    }

    fun runSearch() {
        val q = _state.value.searchQuery.trim()
        if (q.isBlank()) return
        val ytKind = _state.value.ytSearchKind

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _state.update { it.copy(isSearching = true) }

            when (ytKind) {
                YtSearchKind.ALL -> {
                    val songsDef = async { ytRepo.search(q, YtSearchKind.SONGS, 18).map { it.toTrack() } }
                    val albumsDef = async { ytRepo.search(q, YtSearchKind.ALBUMS, 8) }
                    val artistsDef = async { ytRepo.search(q, YtSearchKind.ARTISTS, 6) }
                    val songs = songsDef.await()
                    val albums = albumsDef.await()
                    val artists = artistsDef.await()
                    // Interleave Artists (circular avatars) & Albums/EPs/Singles (rounded squares) for Top Results
                    val topMixed = buildList {
                        val maxLen = maxOf(artists.size, albums.size)
                        for (i in 0 until maxLen) {
                            if (i < artists.size) add(artists[i])
                            if (i < albums.size) add(albums[i])
                        }
                    }
                    _state.update {
                        it.copy(
                            isSearching = false,
                            ytSearchItems = topMixed,
                            searchResults = songs,
                        )
                    }
                }
                YtSearchKind.SONGS -> {
                    val ytItems = ytRepo.search(q, YtSearchKind.SONGS, 24).map { it.toTrack() }
                    _state.update { it.copy(isSearching = false, searchResults = ytItems, ytSearchItems = emptyList()) }
                }
                else -> {
                    val items = ytRepo.search(q, ytKind, 20)
                    _state.update { it.copy(isSearching = false, ytSearchItems = items, searchResults = emptyList()) }
                }
            }
        }
    }

    fun playShuffled(list: List<Track>, openPlayer: Boolean = true) {
        if (list.isEmpty()) return
        val shuffled = list.shuffled()
        _state.update { it.copy(shuffleEnabled = true) }
        playFromList(shuffled.first(), shuffled, openPlayer = openPlayer)
    }

    fun jumpToQueueIndex(index: Int) {
        val s = _state.value
        if (index !in s.queue.indices) return
        _state.update { it.copy(currentIndex = index) }
        startTrack(s.queue[index])
    }

    fun playFromList(track: Track, list: List<Track>, openPlayer: Boolean = true) {
        val queue = if (list.isEmpty()) listOf(track) else list
        val idx = queue.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
        _state.update {
            it.copy(
                queue = queue,
                currentIndex = idx,
                showNowPlaying = openPlayer || it.showNowPlaying,
            )
        }
        startTrack(queue[idx])
    }

    fun playDirectUrl(url: String, title: String = "Direct Stream") {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            showToast("Enter a valid http:// or https:// stream URL")
            return
        }
        val ext = clean.substringBefore('?').substringAfterLast('.', "").uppercase()
        val badge = ext.takeIf { it in setOf("FLAC", "WAV", "MP3", "AAC", "M4A", "OGG", "OPUS", "M3U8") } ?: "STREAM"
        val track = Track(
            id = "direct_${clean.hashCode()}",
            title = title.ifBlank { clean.substringAfterLast('/').substringBefore('?').ifBlank { "Direct Stream" } },
            artist = "Direct Stream",
            streamUrl = clean,
            source = SourceType.DIRECT,
            formatBadge = badge,
            isLive = badge == "M3U8",
        )
        val recents = (listOf(clean) + _state.value.recentUrls.filterNot { it == clean }).take(20)
        store.saveRecentUrls(recents)
        _state.update { it.copy(recentUrls = recents) }
        playFromList(track, listOf(track), openPlayer = true)
    }

    private fun observePlaybackBridge() {
        viewModelScope.launch {
            PlaybackService.bridgeState.collect { bs ->
                if (!bs.active) return@collect
                usingYtEmbed = true
                val prevId = _state.value.currentTrack?.id
                val trackChanged = bs.currentTrack != null && bs.currentTrack.id != prevId
                _state.update {
                    val mergedTrack = when {
                        bs.currentTrack == null -> it.currentTrack
                        bs.currentTrack.id == it.currentTrack?.id && bs.currentTrack.album.isBlank() && it.currentTrack.album.isNotBlank() ->
                            bs.currentTrack.copy(album = it.currentTrack.album)
                        else -> bs.currentTrack
                    }
                    it.copy(
                        currentTrack = mergedTrack,
                        queue = if (bs.queue.isNotEmpty()) bs.queue else it.queue,
                        currentIndex = if (bs.currentIndex >= 0) bs.currentIndex else it.currentIndex,
                        isPlaying = bs.isPlaying,
                        isBuffering = bs.isBuffering,
                        positionMs = bs.positionMs,
                        durationMs = if (bs.durationMs > 0L) bs.durationMs else it.durationMs,
                        audioDetail = "YT",
                    )
                }
                if (trackChanged && bs.currentTrack != null) {
                    fetchLyricsFor(bs.currentTrack)
                }
            }
        }
    }

    private fun startTrack(rawTrack: Track) {
        playJob?.cancel()
        lyricsJob?.cancel()
        _state.update {
            it.copy(
                currentTrack = rawTrack,
                isBuffering = true,
                positionMs = 0L,
                durationMs = rawTrack.durationMs,
                audioDetail = rawTrack.formatBadge,
                lyrics = emptyList(),
                lyricsSynced = false,
                lyricsInstrumental = false,
            )
        }
        // Fetch LRCLIB lyrics immediately in parallel — works in Guest Mode even without an audio override!
        fetchLyricsFor(rawTrack)

        // Enrich missing album name from YouTube Music `next` longBylineText (e.g., when played from Home shelf)
        if (rawTrack.album.isBlank() && rawTrack.source == SourceType.YT_MUSIC && rawTrack.metaId.isNotBlank()) {
            viewModelScope.launch {
                val upNext = ytRepo.fetchUpNext(rawTrack.metaId, 2)
                val match = upNext.firstOrNull { it.metaId == rawTrack.metaId }
                val enrichedAlbum = match?.album.orEmpty()
                if (enrichedAlbum.isNotBlank()) {
                    _state.update { st ->
                        if (st.currentTrack?.id == rawTrack.id && st.currentTrack.album.isBlank()) {
                            st.copy(currentTrack = st.currentTrack.copy(album = enrichedAlbum))
                        } else st
                    }
                }
            }
        }

        playJob = viewModelScope.launch {
            // Try optional external repositories first (higher-priority override), else fallback cleanly
            val hasEnabledRepos = _state.value.repos.any { it.enabled }
            var resolved = if (hasEnabledRepos) {
                MusicSources.resolvePlayable(rawTrack, _state.value.repos)
            } else {
                rawTrack
            }
            // Start official YouTube IFrame Embed Player immediately when no external repo override is active
            if (resolved.streamUrl.isBlank() && rawTrack.source == SourceType.YT_MUSIC && rawTrack.metaId.isNotBlank()) {
                if (hasEnabledRepos) {
                    val pInfo = ytRepo.fetchPlayer(rawTrack.metaId)
                    if (pInfo.durationMs > 0L && resolved.durationMs <= 0L) {
                        resolved = resolved.copy(durationMs = pInfo.durationMs)
                        _state.update {
                            if (it.currentTrack?.id == rawTrack.id) it.copy(durationMs = pInfo.durationMs) else it
                        }
                    }
                    if (pInfo.directAudioUrl.isNotBlank()) {
                        val fmt = if (pInfo.mimeType.contains("mp4")) "AAC" else if (pInfo.mimeType.contains("webm")) "OPUS" else "YT"
                        resolved = resolved.copy(
                            streamUrl = pInfo.directAudioUrl,
                            formatBadge = if (pInfo.bitrateKbps > 0) "$fmt ${pInfo.bitrateKbps}k" else fmt,
                            bitrateKbps = pInfo.bitrateKbps,
                        )
                    }
                }
            }
            if (resolved.streamUrl.isBlank()) {
                // Automatic background-capable fallback via PlaybackService + YouTube IFrame Embed Player
                if (rawTrack.source == SourceType.YT_MUSIC && rawTrack.metaId.isNotBlank()) {
                    controller?.pause()
                    usingYtEmbed = true
                    _state.update {
                        it.copy(
                            currentTrack = resolved,
                            isBuffering = true,
                            audioDetail = "YT",
                        )
                    }
                    val s = _state.value
                    PlaybackService.updateQueueSettings(s.shuffleEnabled, s.repeatMode, s.autoplayEnabled)
                    PlaybackService.playYouTubeTrack(
                        getApplication(),
                        resolved,
                        s.queue.ifEmpty { listOf(resolved) },
                        s.currentIndex.coerceAtLeast(0),
                    )
                } else {
                    _state.update { it.copy(isBuffering = false, currentTrack = resolved) }
                }
                return@launch
            }
            // Optional repo / direct stream succeeded -> stop YouTube embed service mode and use ExoPlayer!
            usingYtEmbed = false
            PlaybackService.stopYouTubeMode()
            _state.update { it.copy(currentTrack = resolved) }

            val ctrl = controller
            if (ctrl == null) {
                showToast("Playback engine starting, try again")
                _state.update { it.copy(isBuffering = false) }
                return@launch
            }

            val meta = MediaMetadata.Builder()
                .setTitle(resolved.title)
                .setArtist(resolved.artist)
                .setAlbumTitle(resolved.album)
                .apply {
                    if (resolved.artworkUrl.isNotBlank()) {
                        setArtworkUri(Uri.parse(resolved.artworkUrl))
                    }
                }
                .build()

            val item = MediaItem.Builder()
                .setMediaId(resolved.id)
                .setUri(resolved.streamUrl)
                .setMediaMetadata(meta)
                .build()

            ctrl.setMediaItem(item)
            ctrl.prepare()
            ctrl.play()
        }
    }

    private fun fetchLyricsFor(track: Track) {
        if (track.isLive) return
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingLyrics = true) }
            val result = LyricsClient.fetch(track)
            val finalResult = when {
                result.lines.isNotEmpty() || result.isInstrumental -> result
                track.source == SourceType.YT_MUSIC && track.metaId.isNotBlank() -> {
                    val ytText = ytRepo.fetchLyrics(track.metaId)
                    if (ytText.isNotBlank()) {
                        LyricsResult(lines = LyricsClient.parsePlain(ytText), isSynced = false)
                    } else LyricsResult()
                }
                else -> LyricsResult()
            }
            if (_state.value.currentTrack?.id == track.id) {
                _state.update {
                    it.copy(
                        lyrics = finalResult.lines,
                        lyricsSynced = finalResult.isSynced,
                        lyricsInstrumental = finalResult.isInstrumental,
                        isLoadingLyrics = false,
                    )
                }
            }
        }
    }

    fun togglePlayPause() {
        val cur = _state.value.currentTrack ?: return
        if (usingYtEmbed) {
            PlaybackService.togglePlayPause()
            return
        }
        if (cur.streamUrl.isBlank()) {
            startTrack(cur)
            return
        }
        val ctrl = controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceAtLeast(0L)
        if (usingYtEmbed) {
            PlaybackService.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
            return
        }
        val ctrl = controller ?: return
        ctrl.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        if (usingYtEmbed) {
            PlaybackService.seekBy(deltaMs)
            return
        }
        val ctrl = controller ?: return
        val dur = ctrl.duration.takeIf { it > 0 } ?: _state.value.durationMs
        val target = (ctrl.currentPosition + deltaMs).coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE)
        seekTo(target)
    }

    fun skipNext() {
        if (usingYtEmbed) {
            PlaybackService.skipNext()
            return
        }
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIdx = if (s.shuffleEnabled && s.queue.size > 1) {
            s.queue.indices.filter { it != s.currentIndex }.random()
        } else {
            (s.currentIndex + 1) % s.queue.size
        }
        _state.update { it.copy(currentIndex = nextIdx) }
        startTrack(s.queue[nextIdx])
    }

    fun skipPrev() {
        if (usingYtEmbed) {
            PlaybackService.skipPrev()
            return
        }
        val pos = controller?.currentPosition ?: 0L
        if (pos > 4_000L) {
            seekTo(0L)
            return
        }
        val s = _state.value
        if (s.queue.isEmpty()) return
        val prevIdx = if (s.currentIndex - 1 < 0) s.queue.lastIndex else s.currentIndex - 1
        _state.update { it.copy(currentIndex = prevIdx) }
        startTrack(s.queue[prevIdx])
    }

    private fun onTrackEnded() {
        val s = _state.value
        when (s.repeatMode) {
            RepeatMode.ONE -> {
                seekTo(0L)
                if (usingYtEmbed) PlaybackService.play() else controller?.play()
            }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                if (s.currentIndex < s.queue.lastIndex) skipNext()
            }
        }
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        val s = _state.value
        PlaybackService.updateQueueSettings(s.shuffleEnabled, next, s.autoplayEnabled)
        showToast("Repeat: ${next.name}")
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        _state.update { it.copy(shuffleEnabled = next) }
        val s = _state.value
        PlaybackService.updateQueueSettings(next, s.repeatMode, s.autoplayEnabled)
        showToast(if (next) "Shuffle On" else "Shuffle Off")
    }

    fun toggleAutoplay() {
        val next = !_state.value.autoplayEnabled
        _state.update { it.copy(autoplayEnabled = next) }
        val s = _state.value
        PlaybackService.updateQueueSettings(s.shuffleEnabled, s.repeatMode, next)
        showToast(if (next) "Autoplay On" else "Autoplay Off")
    }

    fun setFocusAnimStyle(style: com.pulsecord.mobile.ui.FocusAnimStyle) {
        _state.update { it.copy(focusAnimStyle = style) }
        store.saveFocusAnimStyle(style.name)
        showToast("Animation: ${style.label}")
    }

    fun setAppAppearance(mode: com.pulsecord.mobile.ui.AppAppearance) {
        _state.update { it.copy(appAppearance = mode) }
        store.saveAppAppearance(mode.name)
        showToast("Appearance: ${mode.label}")
    }

    fun toggleLike(track: Track) {
        val cur = _state.value.liked
        val updated = if (cur.any { it.id == track.id }) {
            cur.filterNot { it.id == track.id }.also { showToast("Removed from Library") }
        } else {
            (listOf(track) + cur).also { showToast("Saved to Library") }
        }
        store.saveLiked(updated)
        _state.update { it.copy(liked = updated) }
    }

    fun addRepo(repo: MusicRepo) {
        val updated = _state.value.repos.filterNot { it.id == repo.id } + repo
        store.saveRepos(updated)
        _state.update { it.copy(repos = updated) }
        showToast("Added repository: ${repo.name}")
        testRepo(repo)
    }

    fun toggleRepo(repoId: String) {
        val updated = _state.value.repos.map {
            if (it.id == repoId) it.copy(enabled = !it.enabled) else it
        }
        store.saveRepos(updated)
        _state.update { it.copy(repos = updated) }
    }

    fun removeRepo(repoId: String) {
        val updated = _state.value.repos.filterNot { it.id == repoId }
        store.saveRepos(updated)
        _state.update {
            it.copy(
                repos = updated,
                repoTestResults = it.repoTestResults - repoId,
            )
        }
        showToast("Repository removed")
    }

    fun testRepo(repo: MusicRepo) {
        viewModelScope.launch {
            val res = MusicSources.testRepo(repo)
            _state.update { it.copy(repoTestResults = it.repoTestResults + (repo.id to res)) }
            showToast(res.message)
        }
    }

    fun ensurePhoneServerRunning() {
        if (phoneServer.isRunning) {
            _state.update { it.copy(phoneServerRunning = true, phoneServerUrl = phoneServer.url) }
            return
        }
        val ok = phoneServer.start()
        if (ok) {
            _state.update { it.copy(phoneServerRunning = true, phoneServerUrl = phoneServer.url) }
        } else {
            _state.update { it.copy(phoneServerRunning = false, phoneServerUrl = "") }
            showToast("Could not start setup server (ports 8090–8099 busy)")
        }
    }

    fun togglePhoneServer() {
        if (phoneServer.isRunning) {
            phoneServer.stop()
            _state.update { it.copy(phoneServerRunning = false, phoneServerUrl = "") }
            showToast("Phone setup server stopped")
        } else {
            ensurePhoneServerRunning()
            if (_state.value.phoneServerRunning) {
                showToast("Open ${_state.value.phoneServerUrl} on your phone")
            }
        }
    }

    fun openExternalYtMusic(videoId: String) {
        if (videoId.isBlank()) return
        val ctx = getApplication<Application>()
        val base = Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/watch?v=$videoId"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pm = ctx.packageManager
        val preferred = listOf("com.google.android.apps.youtube.music", "com.google.android.youtube")
            .map { pkg -> Intent(base).setPackage(pkg) }
            .firstOrNull { it.resolveActivity(pm) != null }
            ?: base
        runCatching { ctx.startActivity(preferred) }
            .onFailure { showToast("No YouTube Music app found on device") }
    }

    fun openAlbumForTrack(track: Track) {
        _state.update { it.copy(showNowPlaying = false) }
        val query = listOf(track.album.ifBlank { track.title }, track.artist)
            .filter { it.isNotBlank() && it != "YouTube Music" }
            .joinToString(" ")
        if (query.isBlank()) {
            showToast("No album info available")
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoadingDetail = true,
                    activeDetail = AlbumDetail(
                        browseId = "alb_${track.id}",
                        title = track.album.ifBlank { track.title },
                        subtitle = track.artist,
                        artworkUrl = track.artworkUrl,
                        tracks = emptyList(),
                    ),
                )
            }
            val albums = ytRepo.search(query, YtSearchKind.ALBUMS, 5)
            val best = albums.firstOrNull()
            val detail = if (best != null && best.browseId.isNotBlank()) {
                ytRepo.fetchBrowseDetail(best.browseId)
            } else null
            if (detail != null && detail.tracks.isNotEmpty()) {
                _state.update { it.copy(isLoadingDetail = false, activeDetail = detail) }
            } else {
                val songs = ytRepo.search(query, YtSearchKind.SONGS, 16).map { it.toTrack() }
                if (songs.isNotEmpty()) {
                    _state.update {
                        it.copy(
                            isLoadingDetail = false,
                            activeDetail = AlbumDetail(
                                browseId = "alb_${track.id}",
                                title = track.album.ifBlank { track.title },
                                subtitle = track.artist,
                                artworkUrl = track.artworkUrl,
                                tracks = songs,
                            ),
                        )
                    }
                } else {
                    _state.update { it.copy(isLoadingDetail = false, activeDetail = null) }
                    showToast("Album not found on YouTube Music")
                }
            }
        }
    }

    fun openArtistForTrack(track: Track) {
        val artist = track.artist.trim().ifBlank { return }
        if (artist.equals("YouTube Music", ignoreCase = true)) {
            showToast("Artist info unavailable")
            return
        }
        _state.update { it.copy(showNowPlaying = false) }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoadingDetail = true,
                    activeDetail = AlbumDetail(
                        browseId = "art_${artist.hashCode()}",
                        title = artist,
                        subtitle = "Artist",
                        artworkUrl = track.artworkUrl,
                        tracks = emptyList(),
                    ),
                )
            }
            val songs = ytRepo.search(artist, YtSearchKind.SONGS, 24).map { it.toTrack() }
            if (songs.isNotEmpty()) {
                _state.update {
                    it.copy(
                        isLoadingDetail = false,
                        activeDetail = AlbumDetail(
                            browseId = "art_${artist.hashCode()}",
                            title = artist,
                            subtitle = "${songs.size} top songs",
                            artworkUrl = track.artworkUrl.ifBlank { songs.first().artworkUrl },
                            tracks = songs,
                        ),
                    )
                }
            } else {
                _state.update { it.copy(isLoadingDetail = false, activeDetail = null) }
                showToast("Could not load songs for $artist")
            }
        }
    }

    fun startSongRadio(track: Track) {
        if (track.metaId.isBlank()) {
            showToast("Radio unavailable for this track")
            return
        }
        viewModelScope.launch {
            showToast("Loading radio for ${track.title}…")
            val upNext = ytRepo.fetchUpNext(track.metaId, 20)
            if (upNext.isNotEmpty()) {
                val merged = listOf(track) + upNext.filterNot { it.metaId == track.metaId }
                _state.update { it.copy(queue = merged, currentIndex = 0) }
                showToast("Queue updated with ${upNext.size} similar tracks")
            } else {
                showToast("Could not load radio tracks")
            }
        }
    }

    fun clearImageCache() {
        FastImageCache.clear()
        ytRepo.clearCache()
        LyricsClient.clearCache()
        showToast("Image, API & lyrics caches cleared")
    }

    private fun syncPositionTicker() {
        val shouldTick = _state.value.isPlaying && !usingYtEmbed
        if (shouldTick && positionJob?.isActive != true) {
            positionJob = viewModelScope.launch {
                while (isActive && _state.value.isPlaying) {
                    val ctrl = controller
                    if (ctrl != null) {
                        val pos = ctrl.currentPosition.coerceAtLeast(0L)
                        val dur = ctrl.duration.takeIf { it > 0 } ?: _state.value.durationMs
                        _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    }
                    delay(450L)
                }
            }
        } else if (!shouldTick) {
            positionJob?.cancel()
            positionJob = null
        }
    }

    private fun extractAudioDetail(tracks: Tracks): String {
        for (group in tracks.groups) {
            if (!group.isSelected) continue
            for (i in 0 until group.length) {
                if (!group.isTrackSelected(i)) continue
                val f = group.getTrackFormat(i)
                val mime = f.sampleMimeType.orEmpty()
                if (!mime.startsWith("audio/")) continue
                val codec = when {
                    mime.contains("flac") -> "FLAC"
                    mime.contains("alac") -> "ALAC"
                    mime.contains("opus") -> "OPUS"
                    mime.contains("vorbis") -> "OGG"
                    mime.contains("mpeg") -> "MP3"
                    mime.contains("mp4a") -> "AAC"
                    mime.contains("raw") -> "PCM"
                    else -> mime.removePrefix("audio/").uppercase()
                }
                val parts = mutableListOf(codec)
                if (f.sampleRate > 0) parts += "${"%.1f".format(f.sampleRate / 1000f)} kHz"
                if (f.bitrate > 0) parts += "${f.bitrate / 1000} kbps"
                return parts.joinToString(" · ")
            }
        }
        return ""
    }

    fun showToast(msg: String) {
        toastJob?.cancel()
        _state.update { it.copy(toast = msg) }
        toastJob = viewModelScope.launch {
            delay(3200L)
            _state.update { if (it.toast == msg) it.copy(toast = null) else it }
        }
    }

    override fun onCleared() {
        positionJob?.cancel()
        phoneServer.stop()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
