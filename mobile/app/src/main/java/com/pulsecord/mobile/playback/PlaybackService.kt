package com.pulsecord.mobile.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession as PlatformMediaSession
import android.media.session.PlaybackState
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.pulsecord.mobile.MainActivity
import com.pulsecord.mobile.R
import com.pulsecord.mobile.data.FastImageCache
import com.pulsecord.mobile.data.Network
import com.pulsecord.mobile.data.RepeatMode
import com.pulsecord.mobile.data.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BridgePlaybackState(
    val active: Boolean = false,
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val autoplayEnabled: Boolean = true,
)

/**
 * Lean background playback service tuned for low-RAM Androids.
 * - Owns both ExoPlayer/Media3 (for direct/repo audio streams) and the lazy YouTube IFrame Embed
 *   audio player (so music continues playing in the background when the user presses Home).
 * - Publishes a live platform MediaSession + Notification.MediaStyle foreground notification
 *   with song title, artist, album, duration, playback controls, and decoded album artwork Bitmap
 *   so Android Control Center & Quick Settings show full track info & artwork.
 */
class PlaybackService : MediaSessionService() {
    companion object {
        private const val CHANNEL_ID = "pulsecord_playback"
        private const val NOTIF_ID = 4201

        private const val ACTION_START_YT = "com.pulsecord.mobile.action.START_YT"
        private const val ACTION_TOGGLE = "com.pulsecord.mobile.action.TOGGLE"
        private const val ACTION_PLAY = "com.pulsecord.mobile.action.PLAY"
        private const val ACTION_PAUSE = "com.pulsecord.mobile.action.PAUSE"
        private const val ACTION_NEXT = "com.pulsecord.mobile.action.NEXT"
        private const val ACTION_PREV = "com.pulsecord.mobile.action.PREV"
        private const val ACTION_STOP = "com.pulsecord.mobile.action.STOP"

        private val _bridgeState = MutableStateFlow(BridgePlaybackState())
        val bridgeState: StateFlow<BridgePlaybackState> = _bridgeState.asStateFlow()

        @Volatile
        private var instance: PlaybackService? = null

        @Volatile
        private var pendingStart: Triple<Track, List<Track>, Int>? = null

        fun playYouTubeTrack(context: Context, track: Track, queue: List<Track>, index: Int) {
            val svc = instance
            if (svc != null) {
                svc.startYouTubeTrackInternal(track, queue, index)
                // Ensure service is promoted as started foreground service so pressing Home keeps it alive
                runCatching {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, PlaybackService::class.java).setAction(ACTION_START_YT),
                    )
                }
            } else {
                pendingStart = Triple(track, queue, index)
                runCatching {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, PlaybackService::class.java).setAction(ACTION_START_YT),
                    )
                }
            }
        }

        fun updateQueueSettings(shuffle: Boolean, repeat: RepeatMode, autoplay: Boolean) {
            _bridgeState.update {
                it.copy(shuffleEnabled = shuffle, repeatMode = repeat, autoplayEnabled = autoplay)
            }
        }

        fun togglePlayPause() {
            instance?.toggleYtPlayPause()
        }

        fun play() {
            instance?.ytEmbed?.play()
        }

        fun pause() {
            instance?.ytEmbed?.pause()
        }

        fun seekTo(ms: Long) {
            instance?.seekYtTo(ms)
        }

        fun seekBy(deltaMs: Long) {
            val svc = instance ?: return
            val cur = svc.ytEmbed?.currentPositionMs ?: _bridgeState.value.positionMs
            val dur = (svc.ytEmbed?.durationMs ?: 0L).takeIf { it > 0 } ?: _bridgeState.value.durationMs
            val target = (cur + deltaMs).coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE)
            svc.seekYtTo(target)
        }

        fun skipNext() {
            instance?.skipYtNext()
        }

        fun skipPrev() {
            instance?.skipYtPrev()
        }

        fun stopYouTubeMode() {
            instance?.deactivateYouTubeMode()
        }

        fun currentPositionMs(): Long = instance?.ytEmbed?.currentPositionMs ?: _bridgeState.value.positionMs

        fun currentDurationMs(): Long = (instance?.ytEmbed?.durationMs ?: 0L).takeIf { it > 0 } ?: _bridgeState.value.durationMs
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null

    private var ytSession: PlatformMediaSession? = null
    private var ytEmbed: YouTubeEmbedAudioPlayer? = null
    private var artworkJob: Job? = null
    private var currentArtworkUrl: String = ""
    private var currentArtworkBmp: Bitmap? = null
    private var lastNotifUpdateMs: Long = 0L

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var noisyRegistered = false

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && _bridgeState.value.active) {
                ytEmbed?.pause()
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        instance = this
        ensureNotificationChannel()

        val httpFactory = OkHttpDataSource.Factory(Network.client)
            .setUserAgent("SoundWave/1.0 (Android)")
        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 45_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.repeatMode = Player.REPEAT_MODE_OFF
        exoPlayer = player

        mediaSession = MediaSession.Builder(this, player).build()

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pulsecord:bg_audio").apply {
            setReferenceCounted(false)
        }
        val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        @Suppress("DEPRECATION")
        wifiLock = wm?.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "pulsecord:bg_wifi")?.apply {
            setReferenceCounted(false)
        }

        // Handle any track requested before onCreate finished
        pendingStart?.let { (track, queue, idx) ->
            pendingStart = null
            startYouTubeTrackInternal(track, queue, idx)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_YT -> {
                pendingStart?.let { (track, queue, idx) ->
                    pendingStart = null
                    startYouTubeTrackInternal(track, queue, idx)
                }
                if (_bridgeState.value.active) {
                    promoteForeground(isPlaying = _bridgeState.value.isPlaying)
                }
            }
            ACTION_TOGGLE -> toggleYtPlayPause()
            ACTION_PLAY -> ytEmbed?.play()
            ACTION_PAUSE -> ytEmbed?.pause()
            ACTION_NEXT -> skipYtNext()
            ACTION_PREV -> skipYtPrev()
            ACTION_STOP -> deactivateYouTubeMode()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    private fun ensureNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Music Playback",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Background playback & Android Control Center media controls"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun ensureYtSession(): PlatformMediaSession {
        ytSession?.let { return it }
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return PlatformMediaSession(this, "SoundWaveYT").apply {
            setSessionActivity(openAppIntent)
            setCallback(object : PlatformMediaSession.Callback() {
                override fun onPlay() {
                    ytEmbed?.play()
                }

                override fun onPause() {
                    ytEmbed?.pause()
                }

                override fun onStop() {
                    ytEmbed?.pause()
                }

                override fun onSkipToNext() {
                    skipYtNext()
                }

                override fun onSkipToPrevious() {
                    skipYtPrev()
                }

                override fun onSeekTo(pos: Long) {
                    seekYtTo(pos)
                }
            })
            isActive = true
            ytSession = this
        }
    }

    private fun ensureYtEmbed(): YouTubeEmbedAudioPlayer {
        ytEmbed?.let { return it }
        return YouTubeEmbedAudioPlayer(
            context = applicationContext,
            listener = object : YouTubeEmbedAudioPlayer.Listener {
                override fun onPlayingChanged(isPlaying: Boolean) {
                    _bridgeState.update { it.copy(isPlaying = isPlaying, isBuffering = if (isPlaying) false else it.isBuffering) }
                    if (isPlaying) acquireLocks() else releaseLocks()
                    publishMediaState()
                    promoteForeground(isPlaying = isPlaying)
                }

                override fun onBufferingChanged(isBuffering: Boolean) {
                    _bridgeState.update { it.copy(isBuffering = isBuffering) }
                    publishMediaState()
                }

                override fun onProgress(positionMs: Long, durationMs: Long) {
                    val prevDur = _bridgeState.value.durationMs
                    _bridgeState.update {
                        it.copy(
                            positionMs = positionMs,
                            durationMs = if (durationMs > 0L) durationMs else it.durationMs,
                        )
                    }
                    // Refresh MediaMetadata when exact duration first arrives from YouTube player
                    if (durationMs > 0L && durationMs != prevDur) {
                        publishMediaMetadata(_bridgeState.value.currentTrack, currentArtworkBmp)
                    }
                    // Gentle 2s throttle on MediaSession PlaybackState updates so system UI stays smooth
                    val now = System.currentTimeMillis()
                    if (now - lastNotifUpdateMs > 2_000L) {
                        lastNotifUpdateMs = now
                        publishMediaState()
                    }
                }

                override fun onEnded() {
                    onYtTrackEnded()
                }

                override fun onError(code: Int) {
                    _bridgeState.update { it.copy(isBuffering = false, isPlaying = false) }
                    releaseLocks()
                    publishMediaState()
                    val s = _bridgeState.value
                    if (s.autoplayEnabled && s.queue.size > 1 && (code == 101 || code == 150)) {
                        skipYtNext()
                    }
                }
            },
        ).also { ytEmbed = it }
    }

    private fun startYouTubeTrackInternal(track: Track, queue: List<Track>, index: Int) {
        // Ensure ExoPlayer is completely idle so ytSession owns Control Center & media keys
        exoPlayer?.let { p ->
            p.pause()
            p.stop()
            p.clearMediaItems()
        }
        registerNoisyIfNeeded()

        val safeQueue = queue.ifEmpty { listOf(track) }
        val safeIdx = index.coerceIn(0, safeQueue.lastIndex)

        _bridgeState.update {
            it.copy(
                active = true,
                currentTrack = track,
                queue = safeQueue,
                currentIndex = safeIdx,
                isBuffering = true,
                positionMs = 0L,
                durationMs = track.durationMs,
            )
        }

        val session = ensureYtSession()
        session.isActive = true

        // Publish title/artist IMMEDIATELY (and reuse cached bitmap if present)
        val cachedBmp = if (track.artworkUrl == currentArtworkUrl) {
            currentArtworkBmp
        } else {
            FastImageCache.getCached(track.artworkUrl, 320)?.let { toSafeArtBitmap(it) }
        }
        if (cachedBmp != null) {
            currentArtworkUrl = track.artworkUrl
            currentArtworkBmp = cachedBmp
        } else if (track.artworkUrl != currentArtworkUrl) {
            currentArtworkUrl = track.artworkUrl
            currentArtworkBmp = null
        }

        publishMediaMetadata(track, currentArtworkBmp)
        publishMediaState()
        promoteForeground(isPlaying = true)
        acquireLocks()

        // Fetch full-resolution album art Bitmap asynchronously for Control Center & Notification
        if (track.artworkUrl.isNotBlank() && currentArtworkBmp == null) {
            val targetUrl = track.artworkUrl
            val targetId = track.id
            artworkJob?.cancel()
            artworkJob = scope.launch {
                val loaded = FastImageCache.load(targetUrl, 360) ?: return@launch
                val safeBmp = toSafeArtBitmap(loaded) ?: return@launch
                if (_bridgeState.value.currentTrack?.id == targetId) {
                    currentArtworkUrl = targetUrl
                    currentArtworkBmp = safeBmp
                    publishMediaMetadata(_bridgeState.value.currentTrack, safeBmp)
                    promoteForeground(isPlaying = _bridgeState.value.isPlaying || _bridgeState.value.isBuffering)
                }
            }
        }

        ensureYtEmbed().loadAndPlay(track.metaId)
    }

    private fun toSafeArtBitmap(src: Bitmap): Bitmap? = runCatching {
        if (src.isRecycled) return@runCatching null
        if (src.config == Bitmap.Config.ARGB_8888) src
        else src.copy(Bitmap.Config.ARGB_8888, false)
    }.getOrNull()

    private fun publishMediaMetadata(track: Track?, art: Bitmap?) {
        val session = ytSession ?: return
        if (track == null) return
        val dur = _bridgeState.value.durationMs.takeIf { it > 0L } ?: track.durationMs
        val artist = track.artist.ifBlank { "YouTube Music" }
        val meta = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, track.id)
            .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST, artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album.ifBlank { "YouTube Music" })
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, artist)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, dur)
            .apply {
                if (art != null && !art.isRecycled) {
                    putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
                    putBitmap(MediaMetadata.METADATA_KEY_ART, art)
                    putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, art)
                }
            }
            .build()
        session.setMetadata(meta)
    }

    private fun publishMediaState() {
        val session = ytSession ?: return
        val s = _bridgeState.value
        val stateCode = when {
            !s.active -> PlaybackState.STATE_STOPPED
            s.isPlaying -> PlaybackState.STATE_PLAYING
            s.isBuffering -> PlaybackState.STATE_BUFFERING
            else -> PlaybackState.STATE_PAUSED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP

        val pbState = PlaybackState.Builder()
            .setActions(actions)
            .setState(stateCode, s.positionMs.coerceAtLeast(0L), if (s.isPlaying) 1.0f else 0.0f)
            .build()
        session.setPlaybackState(pbState)
    }

    private fun buildNotification(): Notification {
        val s = _bridgeState.value
        val track = s.currentTrack
        val title = track?.title?.ifBlank { "SoundWave" } ?: "SoundWave"
        val artist = track?.artist?.ifBlank { "YouTube Music" } ?: "YouTube Music"
        val album = track?.album.orEmpty()

        val openAppIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun svcAction(action: String, reqCode: Int): PendingIntent = PendingIntent.getService(
            this,
            reqCode,
            Intent(this, PlaybackService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val prevAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_media_previous),
            "Previous",
            svcAction(ACTION_PREV, 201),
        ).build()

        val isPlayingOrBuffering = s.isPlaying || s.isBuffering
        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(
                this,
                if (isPlayingOrBuffering) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            ),
            if (isPlayingOrBuffering) "Pause" else "Play",
            svcAction(ACTION_TOGGLE, 202),
        ).build()

        val nextAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_media_next),
            "Next",
            svcAction(ACTION_NEXT, 203),
        ).build()

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(ensureYtSession().sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pulsecord)
            .setContentTitle(title)
            .setContentText(artist)
            .apply {
                if (album.isNotBlank()) setSubText(album)
                val art = currentArtworkBmp
                if (art != null && !art.isRecycled) {
                    setLargeIcon(art)
                }
            }
            .setContentIntent(openAppIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(isPlayingOrBuffering)
            .setOnlyAlertOnce(true)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .setStyle(mediaStyle)
            .build()
    }

    private fun promoteForeground(isPlaying: Boolean) {
        if (!_bridgeState.value.active) return
        val notif = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIF_ID, notif)
            }
        }.onFailure {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, notif)
        }
        if (!isPlaying && !_bridgeState.value.isBuffering) {
            // Keep notification visible in Control Center so user can hit Play again anytime
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, notif)
        }
    }

    private fun toggleYtPlayPause() {
        val yt = ytEmbed ?: return
        if (_bridgeState.value.isPlaying || yt.isPlaying) yt.pause() else yt.play()
    }

    private fun seekYtTo(ms: Long) {
        val clamped = ms.coerceAtLeast(0L)
        ytEmbed?.seekTo(clamped)
        _bridgeState.update { it.copy(positionMs = clamped) }
        publishMediaState()
    }

    private fun skipYtNext() {
        val s = _bridgeState.value
        if (s.queue.isEmpty()) return
        val nextIdx = if (s.shuffleEnabled && s.queue.size > 1) {
            s.queue.indices.filter { it != s.currentIndex }.random()
        } else {
            (s.currentIndex + 1) % s.queue.size
        }
        startYouTubeTrackInternal(s.queue[nextIdx], s.queue, nextIdx)
    }

    private fun skipYtPrev() {
        val pos = ytEmbed?.currentPositionMs ?: _bridgeState.value.positionMs
        if (pos > 4_000L) {
            seekYtTo(0L)
            return
        }
        val s = _bridgeState.value
        if (s.queue.isEmpty()) return
        val prevIdx = if (s.currentIndex - 1 < 0) s.queue.lastIndex else s.currentIndex - 1
        startYouTubeTrackInternal(s.queue[prevIdx], s.queue, prevIdx)
    }

    private fun onYtTrackEnded() {
        val s = _bridgeState.value
        when (s.repeatMode) {
            RepeatMode.ONE -> {
                seekYtTo(0L)
                ytEmbed?.play()
            }
            RepeatMode.ALL -> skipYtNext()
            RepeatMode.OFF -> {
                if (s.currentIndex < s.queue.lastIndex) skipYtNext()
                else {
                    _bridgeState.update { it.copy(isPlaying = false, isBuffering = false) }
                    releaseLocks()
                    publishMediaState()
                    promoteForeground(isPlaying = false)
                }
            }
        }
    }

    private fun deactivateYouTubeMode() {
        artworkJob?.cancel()
        ytEmbed?.stop()
        releaseLocks()
        _bridgeState.update { it.copy(active = false, isPlaying = false, isBuffering = false) }
        ytSession?.isActive = false
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun registerNoisyIfNeeded() {
        if (noisyRegistered) return
        runCatching {
            registerReceiver(noisyReceiver, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
            noisyRegistered = true
        }
    }

    private fun acquireLocks() {
        runCatching { wakeLock?.acquire(4 * 60 * 60 * 1000L) }
        runCatching { wifiLock?.acquire() }
    }

    private fun releaseLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val s = _bridgeState.value
        val player = mediaSession?.player
        val exoPlaying = player != null && player.playWhenReady && player.mediaItemCount > 0
        val ytActivePlaying = s.active && (s.isPlaying || s.isBuffering)
        if (!exoPlaying && !ytActivePlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        artworkJob?.cancel()
        scope.cancel()
        releaseLocks()
        if (noisyRegistered) {
            runCatching { unregisterReceiver(noisyReceiver) }
            noisyRegistered = false
        }
        ytEmbed?.destroy()
        ytEmbed = null
        ytSession?.isActive = false
        ytSession?.release()
        ytSession = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        super.onDestroy()
    }
}
