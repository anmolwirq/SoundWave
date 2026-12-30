package com.soundwave.tv.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.soundwave.tv.data.LyricsClient
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.soundwave.tv.data.FastImageCache
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.soundwave.tv.data.RepeatMode
import com.soundwave.tv.data.SourceType
import com.soundwave.tv.data.Track
import com.soundwave.tv.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlin.math.abs

/** Sleek Apple Music floating capsule mini-player at bottom of browse screens. */
@Composable
fun MiniPlayerBar(
    state: UiState,
    onOpenNowPlaying: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack ?: return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 44.dp, vertical = 14.dp)
            .background(Color(0xE81C1C21), RoundedCornerShape(percent = 50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TvFocusable(
            onClick = onOpenNowPlaying,
            shape = RoundedCornerShape(percent = 50),
            containerColor = Color.Transparent,
            focusedColor = Color(0x1FFFFFFF),
            idleBorderColor = Color.Transparent,
            scaleOnFocus = 1.015f,
            liftOnFocus = 0.dp,
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                NetImage(
                    url = track.artworkUrl,
                    maxPx = 120,
                    targetWidth = 40.dp,
                    targetHeight = 40.dp,
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(8.dp),
                    iconSize = 18.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = PulseColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        MiniEqualizer(isPlaying = state.isPlaying, color = PulseColors.Accent)
        if (state.audioDetail.isNotBlank()) {
            BadgePill(state.audioDetail, PulseColors.Mint, scrim = Color(0x99000000))
        }
        IconTvButton(
            icon = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            onClick = onTogglePlay,
            filled = true,
            fillColor = PulseColors.Accent,
            size = 36.dp,
        )
        IconTvButton(icon = Icons.Rounded.SkipNext, onClick = onNext, size = 34.dp)
    }
}

/**
 * Exact 3-State Apple Music on Apple TV (tvOS) Now Playing Screen:
 * - State 1: Idle with Lyrics On (Clean Split View — ZERO visible buttons, scrubber, or chrome)
 * - State 2: Idle with Lyrics Off (Clean Centered View — ZERO visible buttons, scrubber, or chrome)
 * - State 3: Active Controls & "Up Next" Overlay (wakes on D-pad / OK / Tap, auto-hides after ~5s)
 */
@Composable
fun NowPlayingOverlay(
    state: UiState,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit = {},
    onToggleLike: (Track) -> Unit,
    onSelectTrack: (Track, List<Track>) -> Unit = { _, _ -> },
    onOpenExternalYt: (String) -> Unit = {},
    onViewAlbum: (Track) -> Unit = {},
    onViewArtist: (Track) -> Unit = {},
    onStartRadio: (Track) -> Unit = {},
) {
    val track = state.currentTrack ?: return
    val isLiked = state.liked.any { it.id == track.id }

    var lyricsOn by remember { mutableStateOf(true) }
    var controlsVisible by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var flashPlayPause by remember { mutableStateOf<Boolean?>(null) } // true=playing, false=paused
    var flashTick by remember { mutableIntStateOf(0) }

    val wakeControls: () -> Unit = {
        controlsVisible = true
        interactionTick++
    }

    // Brief subtle center play/pause flash indicator on idle OK/Enter
    LaunchedEffect(flashTick) {
        if (flashTick > 0) {
            delay(850L)
            flashPlayPause = null
        }
    }

    // Intercept BACK inside NowPlayingOverlay so More / Queue / Overlay dismiss cleanly
    BackHandler(enabled = showMoreMenu || showQueue || controlsVisible) {
        when {
            showMoreMenu -> {
                showMoreMenu = false
                interactionTick++
            }
            showQueue -> {
                showQueue = false
                interactionTick++
            }
            else -> controlsVisible = false
        }
    }

    // Auto-hide State 3 back to State 1 / State 2 after 5.5s of D-pad inactivity (paused while More popup is open)
    LaunchedEffect(controlsVisible, showMoreMenu, interactionTick) {
        if (controlsVisible && !showMoreMenu) {
            delay(5_500L)
            showQueue = false
            controlsVisible = false
        }
    }

    val idleFocus = remember { FocusRequester() }
    val playBtnFocus = remember { FocusRequester() }
    val moreBtnFocus = remember { FocusRequester() }
    val firstMenuFocus = remember { FocusRequester() }
    val firstQueueFocus = remember { FocusRequester() }
    val idleTapSource = remember { MutableInteractionSource() }
    var showTrackInfo by remember { mutableStateOf(false) }

    LaunchedEffect(controlsVisible) {
        delay(120)
        if (controlsVisible) {
            runCatching { playBtnFocus.requestFocus() }
        } else {
            showMoreMenu = false
            showTrackInfo = false
            runCatching { idleFocus.requestFocus() }
        }
    }
    var moreWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(showMoreMenu) {
        if (showMoreMenu) {
            moreWasOpen = true
            delay(100)
            runCatching { firstMenuFocus.requestFocus() }
        } else {
            showTrackInfo = false
            if (moreWasOpen && controlsVisible) {
                delay(80)
                runCatching { moreBtnFocus.requestFocus() }
            }
            moreWasOpen = false
        }
    }

    // Real-time GPU blur over the entire Now Playing canvas while the 3-dot popup window is open!
    val menuBlurRadius by animateDpAsState(
        targetValue = if (showMoreMenu) 20.dp else 0.dp,
        animationSpec = tween(220, easing = AppleSprings.ScreenEase),
        label = "npMenuBlur",
    )

    // When controls overlay is open (State 3), center artwork prominently above bottom bar (exact tvOS reference!)
    val showSplitLyrics = lyricsOn && !controlsVisible
    val artSize by animateDpAsState(
        targetValue = when {
            controlsVisible && showQueue -> 158.dp
            controlsVisible -> 276.dp
            lyricsOn -> 240.dp
            else -> 292.dp
        },
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 340f),
        label = "npArtSize",
    )
    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.965f,
        animationSpec = AppleSprings.Artwork,
        label = "npArtBreath",
    )
    val bottomBarOffset by animateDpAsState(
        targetValue = when {
            controlsVisible && showQueue -> 290.dp
            controlsVisible -> 78.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f),
        label = "npArtLift",
    )

    val artistAlbumDash = remember(track.title, track.artist, track.album) {
        com.soundwave.tv.data.formatArtistAlbumLine(
            title = track.title,
            artist = track.artist,
            album = track.album,
        ).replace(" · ", " — ").ifBlank { "YouTube Music" }
    }

    AppleBlurredArtworkBackdrop(
        artworkUrl = track.artworkUrl,
        modifier = Modifier.onPreviewKeyEvent { ev ->
            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (ev.key) {
                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                    if (!controlsVisible) {
                        // Pressing OK / Enter anywhere on idle Now Playing immediately toggles Play / Pause!
                        flashPlayPause = !state.isPlaying
                        flashTick++
                        onTogglePlay()
                        true
                    } else {
                        interactionTick++
                        false
                    }
                }
                Key.DirectionDown, Key.DirectionUp, Key.DirectionLeft, Key.DirectionRight, Key.Menu -> {
                    if (!controlsVisible) {
                        wakeControls()
                        true // consume waking key so nothing fires blindly
                    } else {
                        interactionTick++
                        false
                    }
                }
                Key.MediaPlayPause -> {
                    flashPlayPause = !state.isPlaying
                    flashTick++
                    onTogglePlay()
                    true
                }
                Key.MediaNext -> {
                    onNext()
                    true
                }
                Key.MediaPrevious -> {
                    onPrev()
                    true
                }
                Key.Back -> {
                    when {
                        showMoreMenu -> {
                            showMoreMenu = false
                            interactionTick++
                            true
                        }
                        showQueue -> {
                            showQueue = false
                            interactionTick++
                            true
                        }
                        controlsVisible -> {
                            controlsVisible = false
                            true
                        }
                        else -> false
                    }
                }
                else -> false
            }
        },
    ) {
        // Soft full-screen dark bottom vignette (bright atmospheric color halo above, crisp legibility below!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = if (controlsVisible) 0.14f else 0.18f),
                        0.34f to Color.Transparent,
                        0.58f to Color.Black.copy(alpha = if (controlsVisible) 0.36f else 0.16f),
                        0.82f to Color.Black.copy(alpha = if (controlsVisible) 0.78f else 0.32f),
                        1.0f to Color.Black.copy(alpha = if (controlsVisible) 0.92f else 0.44f),
                    )
                ),
        )

        // ============================================================
        // STATE 1 (Idle + Lyrics On), STATE 2 (Idle + Lyrics Off),
        // & Centered Hero Artwork when State 3 Overlay is Open
        // ============================================================
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = !showMoreMenu }
                .then(if (menuBlurRadius > 0.dp) Modifier.blur(menuBlurRadius) else Modifier),
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(idleFocus)
                .focusable()
                .clickable(
                    interactionSource = idleTapSource,
                    indication = null,
                    enabled = !controlsVisible,
                    onClick = wakeControls,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 56.dp, vertical = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                // Left (~38% width when Idle Lyrics On; smoothly centered otherwise)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .then(if (showSplitLyrics) Modifier.weight(0.38f) else Modifier.width(440.dp))
                        .fillMaxHeight()
                        .padding(bottom = bottomBarOffset.coerceAtLeast(0.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .size(artSize.coerceAtLeast(120.dp))
                            .graphicsLayer {
                                scaleX = artScale
                                scaleY = artScale
                            }
                            .softDropShadow(
                                color = Color.Black,
                                alpha = 0.72f,
                                cornerRadius = 16.dp,
                                blurRadius = 28.dp,
                                offsetY = 14.dp,
                            ),
                    ) {
                        NetImage(
                            url = track.artworkUrl,
                            maxPx = 580,
                            shape = RoundedCornerShape(16.dp),
                            targetWidth = 280.dp,
                            targetHeight = 280.dp,
                            modifier = Modifier.fillMaxSize(),
                            iconSize = 72.dp,
                        )
                    }

                    // Title & Artist below artwork ONLY in clean idle views (moved lower-left in State 3!)
                    AnimatedVisibility(
                        visible = !controlsVisible,
                        enter = fadeIn(tween(220)),
                        exit = fadeOut(tween(140)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = if (lyricsOn) 20.dp else 24.dp),
                        ) {
                            Text(
                                text = track.title,
                                color = Color.White,
                                fontSize = if (lyricsOn) 21.sp else 25.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(0.92f),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = artistAlbumDash,
                                color = Color.White.copy(alpha = 0.76f),
                                fontSize = if (lyricsOn) 14.5.sp else 16.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(0.92f),
                            )
                        }
                    }
                }

                // Right (~62% width, full height): Large left-aligned synced lyrics (State 1 only)
                AnimatedVisibility(
                    visible = showSplitLyrics,
                    enter = fadeIn(tween(260)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight()
                        .padding(start = 42.dp),
                ) {
                    IdleSyncedLyricsView(state = state, track = track)
                }
            }

            // Brief subtle centered Play / Pause indicator when toggled from idle screen
            AnimatedVisibility(
                visible = flashPlayPause != null && !controlsVisible,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(260)),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(Color.Black.copy(alpha = 0.54f), RoundedCornerShape(percent = 50)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (flashPlayPause == true) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }

        // ============================================================
        // STATE 3 — Exact Apple Music tvOS Bottom Controls Overlay
        // Clean Title + Artist — Album (left) | Star · Lyrics · Queue · More (right)
        // Full-width thin scrubber with circular thumb + timestamps below
        // Optional collapsible Up Next row (toggled via Queue icon)
        // ============================================================
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 8 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 8 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 44.dp, vertical = 26.dp),
            ) {
                // Track Title & Artist — Album (lower-left) + 4 clean frosted circles (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 20.dp)) {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = artistAlbumDash,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OverlayCircleButton(
                            icon = if (isLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            active = isLiked,
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = { onToggleLike(track); interactionTick++ },
                        )
                        OverlayCircleButton(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            active = lyricsOn,
                            size = 38.dp,
                            iconSize = 17.dp,
                            onClick = { lyricsOn = !lyricsOn; interactionTick++ },
                        )
                        OverlayCircleButton(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            active = showQueue,
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = {
                                showQueue = !showQueue
                                interactionTick++
                            },
                        )
                        OverlayCircleButton(
                            icon = Icons.Rounded.MoreHoriz,
                            active = showMoreMenu,
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = { showMoreMenu = !showMoreMenu; interactionTick++ },
                            modifier = Modifier.focusRequester(moreBtnFocus),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Interactive full-width seek bar: circular dot IS Play/Pause (OK) + Seek -10s/+10s (Left/Right)
                val progress = if (!track.isLive && state.durationMs > 0L) {
                    (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val remainingMs = (state.durationMs - state.positionMs).coerceAtLeast(0L)
                val timeStyle = TextStyle(
                    fontFeatureSettings = "tnum",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.78f),
                )

                var scrubberFocused by remember { mutableStateOf(false) }
                var seekFlashLabel by remember { mutableStateOf<String?>(null) }
                var seekFlashTick by remember { mutableIntStateOf(0) }
                LaunchedEffect(seekFlashTick) {
                    if (seekFlashTick > 0) {
                        delay(700L)
                        seekFlashLabel = null
                    }
                }
                val thumbSizeDp by animateDpAsState(
                    targetValue = if (scrubberFocused) 28.dp else 12.dp,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
                    label = "scrubThumbSize",
                )
                val trackHeightDp by animateDpAsState(
                    targetValue = if (scrubberFocused) 7.dp else 4.5.dp,
                    animationSpec = tween(160, easing = AppleSprings.ScreenEase),
                    label = "scrubTrackH",
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    BoxWithConstraints(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .focusRequester(playBtnFocus)
                            .onFocusChanged { fs ->
                                scrubberFocused = fs.isFocused
                                if (fs.isFocused) interactionTick++
                            }
                            .onPreviewKeyEvent { ev ->
                                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (ev.key) {
                                    Key.DirectionLeft -> {
                                        if (!track.isLive) {
                                            onSeekBy(-10_000L)
                                            seekFlashLabel = "-10s"
                                            seekFlashTick++
                                        }
                                        interactionTick++
                                        true
                                    }
                                    Key.DirectionRight -> {
                                        if (!track.isLive) {
                                            onSeekBy(10_000L)
                                            seekFlashLabel = "+10s"
                                            seekFlashTick++
                                        }
                                        interactionTick++
                                        true
                                    }
                                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                        onTogglePlay()
                                        interactionTick++
                                        true
                                    }
                                    else -> false
                                }
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    onTogglePlay()
                                    interactionTick++
                                },
                            ),
                    ) {
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        val barW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                        val thumbPx = with(density) { thumbSizeDp.toPx() }
                        val thumbR = thumbPx * 0.5f
                        val headX = (barW * progress).coerceIn(0f, barW)
                        val thumbCenterX = headX.coerceIn(thumbR, (barW - thumbR).coerceAtLeast(thumbR))
                        val thumbOffsetX = (thumbCenterX - thumbR).toInt()

                        // Background + elapsed progress track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .drawBehind {
                                    val th = trackHeightDp.toPx()
                                    val cy = size.height * 0.5f
                                    val r = th * 0.5f
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = if (scrubberFocused) 0.34f else 0.28f),
                                        topLeft = Offset(0f, cy - r),
                                        size = Size(size.width, th),
                                        cornerRadius = CornerRadius(r, r),
                                    )
                                    if (headX > 0f) {
                                        drawRoundRect(
                                            color = Color.White,
                                            topLeft = Offset(0f, cy - r),
                                            size = Size(headX, th),
                                            cornerRadius = CornerRadius(r, r),
                                        )
                                    }
                                },
                        )

                        // Brief "-10s" / "+10s" micro-badge floating right above the focused dot
                        if (seekFlashLabel != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset {
                                        IntOffset(
                                            x = (thumbCenterX - with(density) { 22.dp.toPx() })
                                                .toInt()
                                                .coerceIn(0, (barW - with(density) { 44.dp.toPx() }).toInt().coerceAtLeast(0)),
                                            y = -with(density) { 24.dp.toPx() }.toInt(),
                                        )
                                    }
                                    .background(Color(0xDC14161E), RoundedCornerShape(percent = 50))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = seekFlashLabel.orEmpty(),
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        // Selectable circular dot (grows into Play/Pause dot on D-pad focus!)
                        val safeThumbDp = thumbSizeDp.coerceAtLeast(10.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset { IntOffset(x = thumbOffsetX, y = 0) }
                                .size(safeThumbDp)
                                .softDropShadow(
                                    color = Color.Black,
                                    cornerRadius = safeThumbDp / 2,
                                    blurRadius = 10.dp,
                                    offsetY = 3.dp,
                                    alphaProvider = { if (scrubberFocused) 0.72f else 0.25f },
                                )
                                .background(Color.White, RoundedCornerShape(percent = 50)),
                        ) {
                            if (scrubberFocused) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFF101014),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(if (track.isLive) "LIVE" else formatTime(state.positionMs), style = timeStyle)
                        if (scrubberFocused && !track.isLive) {
                            Text(
                                text = "◀ -10s  ·  OK Play/Pause  ·  +10s ▶",
                                color = Color.White.copy(alpha = 0.56f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Text(
                            if (track.isLive) "RADIO" else if (state.durationMs > 0L) "-${formatTime(remainingMs)}" else "",
                            style = timeStyle,
                        )
                    }
                }

                // Collapsible "Up Next" row (revealed when user presses Queue/List icon!)
                AnimatedVisibility(
                    visible = showQueue,
                    enter = fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = 360f)) { it / 3 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(160)) { it / 4 },
                ) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {

                // "Up Next" Header + Far-Right Shuffle · Repeat · Autoplay (∞)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Up Next",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OverlayCircleButton(
                            icon = Icons.Rounded.Shuffle,
                            active = state.shuffleEnabled,
                            size = 30.dp,
                            iconSize = 16.dp,
                            onClick = { onToggleShuffle(); interactionTick++ },
                        )
                        OverlayCircleButton(
                            icon = if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            active = state.repeatMode != RepeatMode.OFF,
                            size = 30.dp,
                            iconSize = 16.dp,
                            onClick = { onCycleRepeat(); interactionTick++ },
                        )
                        OverlayCircleButton(
                            icon = Icons.Rounded.AllInclusive,
                            active = state.autoplayEnabled,
                            size = 30.dp,
                            iconSize = 16.dp,
                            onClick = { onToggleAutoplay(); interactionTick++ },
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Horizontal "Up Next" row of square album-art cards
                val upcoming = remember(state.queue, state.currentIndex) {
                    if (state.queue.isEmpty()) emptyList()
                    else {
                        val start = (state.currentIndex + 1).coerceAtLeast(0)
                        val rotated = state.queue.drop(start) + state.queue.take(start)
                        rotated.take(16)
                    }
                }
                if (upcoming.isEmpty()) {
                    Text(
                        "No upcoming tracks",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(start = 8.dp, end = 24.dp, top = 12.dp, bottom = 18.dp),
                    ) {
                        itemsIndexed(
                            upcoming,
                            key = { idx, t -> "un_${idx}_${t.id}" },
                            contentType = { _, _ -> "up_next" },
                        ) { idx, item ->
                            UpNextCard(
                                track = item,
                                onFocused = { interactionTick++ },
                                onClick = {
                                    onSelectTrack(item, state.queue)
                                    interactionTick++
                                },
                                modifier = if (idx == 0) Modifier.focusRequester(firstQueueFocus) else Modifier,
                            )
                        }
                    }
                }
                }
                }
            }
        }
        } // end real-time blur wrapper

        // ============================================================
        // Three-Dot ("•••") Floating Action Window
        // Real-time blurred background behind + spring focus popup rows
        // ============================================================
        AnimatedVisibility(
            visible = showMoreMenu,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                // Separate non-focusable scrim sibling so clicks dismiss cleanly without stealing D-pad focus!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .focusProperties { canFocus = false }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showMoreMenu = false; interactionTick++ },
                        ),
                )
                AnimatedVisibility(
                    visible = showMoreMenu,
                    enter = fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.90f,
                        animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f),
                    ),
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.92f, animationSpec = tween(140)),
                ) {
                    NowPlayingMorePopup(
                        track = track,
                        subtitleLine = artistAlbumDash,
                        isLiked = isLiked,
                        lyricsOn = lyricsOn,
                        shuffleOn = state.shuffleEnabled,
                        repeatMode = state.repeatMode,
                        autoplayOn = state.autoplayEnabled,
                        durationMs = state.durationMs,
                        audioDetail = state.audioDetail,
                        showTrackInfo = showTrackInfo,
                        firstFocusRequester = firstMenuFocus,
                        onViewAlbum = {
                            showMoreMenu = false
                            controlsVisible = false
                            onViewAlbum(track)
                        },
                        onViewArtist = {
                            showMoreMenu = false
                            controlsVisible = false
                            onViewArtist(track)
                        },
                        onToggleLibrary = {
                            onToggleLike(track)
                            interactionTick++
                        },
                        onStartRadio = {
                            showMoreMenu = false
                            onStartRadio(track)
                            interactionTick++
                        },
                        onToggleLyrics = {
                            lyricsOn = !lyricsOn
                            interactionTick++
                        },
                        onToggleShuffle = {
                            onToggleShuffle()
                            interactionTick++
                        },
                        onCycleRepeat = {
                            onCycleRepeat()
                            interactionTick++
                        },
                        onToggleAutoplay = {
                            onToggleAutoplay()
                            interactionTick++
                        },
                        onOpenExternalYt = {
                            showMoreMenu = false
                            onOpenExternalYt(track.metaId)
                        },
                        onToggleInfo = {
                            showTrackInfo = !showTrackInfo
                            interactionTick++
                        },
                        onClosePlayer = {
                            showMoreMenu = false
                            showQueue = false
                            controlsVisible = false
                            onClose()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingMorePopup(
    track: Track,
    subtitleLine: String,
    isLiked: Boolean,
    lyricsOn: Boolean,
    shuffleOn: Boolean,
    repeatMode: RepeatMode,
    autoplayOn: Boolean,
    durationMs: Long,
    audioDetail: String,
    showTrackInfo: Boolean,
    firstFocusRequester: FocusRequester,
    onViewAlbum: () -> Unit,
    onViewArtist: () -> Unit,
    onToggleLibrary: () -> Unit,
    onStartRadio: () -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onOpenExternalYt: () -> Unit,
    onToggleInfo: () -> Unit,
    onClosePlayer: () -> Unit,
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .width(360.dp)
            .softDropShadow(
                color = Color.Black,
                alpha = 0.80f,
                cornerRadius = 22.dp,
                blurRadius = 32.dp,
                offsetY = 16.dp,
            )
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xD8151720), RoundedCornerShape(22.dp))
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown &&
                    (ev.key == Key.DirectionLeft || ev.key == Key.DirectionRight)
                ) {
                    true // keep focus locked inside popup
                } else {
                    false
                }
            }
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        // Track Header inside popup
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            NetImage(
                url = track.artworkUrl,
                maxPx = 128,
                targetWidth = 44.dp,
                targetHeight = 44.dp,
                shape = RoundedCornerShape(10.dp),
                iconSize = 20.dp,
                modifier = Modifier.size(44.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitleLine,
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.12f)),
        )
        Spacer(Modifier.height(8.dp))

        // Regular verticalScroll Column keeps ALL rows mounted & focusable (Close Player never drops focus!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(296.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MorePopupActionRow(
                icon = Icons.Rounded.Album,
                label = "View Album",
                trailing = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }.orEmpty(),
                onClick = onViewAlbum,
                modifier = Modifier
                    .focusRequester(firstFocusRequester)
                    .onPreviewKeyEvent { ev ->
                        ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp
                    },
            )
            MorePopupActionRow(
                icon = Icons.Rounded.Person,
                label = "View Artist",
                trailing = track.artist.takeIf { it.isNotBlank() && it != "YouTube Music" }.orEmpty(),
                onClick = onViewArtist,
            )
            MorePopupActionRow(
                icon = if (isLiked) Icons.AutoMirrored.Rounded.PlaylistAddCheck else Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = if (isLiked) "Saved in Library" else "Add to Playlist / Library",
                trailing = if (isLiked) "Saved" else "",
                onClick = onToggleLibrary,
            )
            MorePopupActionRow(
                icon = Icons.Rounded.Radio,
                label = "Start Song Radio",
                trailing = "Similar",
                onClick = onStartRadio,
            )
            MorePopupActionRow(
                icon = Icons.Rounded.ChatBubbleOutline,
                label = "Synced Lyrics",
                trailing = if (lyricsOn) "On" else "Off",
                onClick = onToggleLyrics,
            )
            MorePopupActionRow(
                icon = Icons.Rounded.Shuffle,
                label = "Shuffle",
                trailing = if (shuffleOn) "On" else "Off",
                onClick = onToggleShuffle,
            )
            MorePopupActionRow(
                icon = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                label = "Repeat",
                trailing = when (repeatMode) {
                    RepeatMode.OFF -> "Off"
                    RepeatMode.ALL -> "All"
                    RepeatMode.ONE -> "One"
                },
                onClick = onCycleRepeat,
            )
            MorePopupActionRow(
                icon = Icons.Rounded.AllInclusive,
                label = "Autoplay",
                trailing = if (autoplayOn) "On" else "Off",
                onClick = onToggleAutoplay,
            )
            if (track.metaId.isNotBlank()) {
                MorePopupActionRow(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = "Open in YouTube Music",
                    trailing = "",
                    onClick = onOpenExternalYt,
                )
            }
            MorePopupActionRow(
                icon = Icons.Rounded.Info,
                label = "Track Info",
                trailing = if (showTrackInfo) "Hide" else "",
                onClick = onToggleInfo,
            )
            if (showTrackInfo) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "Duration: ${if (durationMs > 0L) formatTime(durationMs) else "Unknown"}  •  Format: ${audioDetail.ifBlank { track.formatBadge }}",
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 11.sp,
                    )
                    Text(
                        text = "Source: ${track.source.name.replace('_', ' ')}",
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 10.5.sp,
                    )
                }
            }
            MorePopupActionRow(
                icon = Icons.Rounded.Close,
                label = "Close Player",
                trailing = "",
                onClick = onClosePlayer,
                modifier = Modifier.onPreviewKeyEvent { ev ->
                    ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown
                },
            )
        }
    }
}

@Composable
private fun MorePopupActionRow(
    icon: ImageVector,
    label: String,
    trailing: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.035f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "mpRowScale",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.58f else 0f,
        animationSpec = tween(160, easing = AppleSprings.ScreenEase),
        label = "mpRowShadow",
    )
    val bg by animateColorAsState(
        targetValue = if (focused) Color.White else Color.Transparent,
        animationSpec = tween(150, easing = AppleSprings.ScreenEase),
        label = "mpRowBg",
    )
    val fg = if (focused) Color(0xFF101014) else Color.White
    val sub = if (focused) Color(0xFF4B4F5A) else Color.White.copy(alpha = 0.58f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .zIndex(if (focused) 2f else 0f)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = 12.dp,
                blurRadius = 14.dp,
                offsetY = 6.dp,
                alphaProvider = { shadowAlpha.value },
            )
            .background(bg, RoundedCornerShape(12.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            color = fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing.isNotBlank()) {
            Text(
                text = trailing,
                color = sub,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp).width(92.dp),
                textAlign = TextAlign.End,
            )
        }
    }
}

/**
 * Full-screen heavily-blurred real album artwork backdrop matching Apple Music on Apple TV (tvOS).
 * Loads a cached 64x36 box-blurred bitmap (~9 KB) on Dispatchers.IO and draws as a single GPU quad
 * with smooth crossfade — zero runtime blur shader cost on Android TV!
 */
@Composable
private fun AppleBlurredArtworkBackdrop(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var backdropBmp by remember(artworkUrl) {
        mutableStateOf<Bitmap?>(artworkUrl?.let { FastImageCache.getCachedBlurredBackdrop(it) })
    }
    LaunchedEffect(artworkUrl) {
        if (backdropBmp == null && !artworkUrl.isNullOrBlank()) {
            backdropBmp = FastImageCache.loadBlurredBackdrop(artworkUrl)
        }
    }
    val currentBmp = backdropBmp?.takeIf { !it.isRecycled }
    val imageBitmap = remember(currentBmp) { currentBmp?.asImageBitmap() }

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF0A0A0E))) {
        Crossfade(
            targetState = imageBitmap,
            animationSpec = tween(durationMillis = 650),
            label = "npBlurredArt",
            modifier = Modifier.fillMaxSize(),
        ) { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF101018)))
            }
        }
        content()
    }
}

@Composable
private fun IdleSyncedLyricsView(state: UiState, track: Track) {
    val activeLyricIdx = if (state.lyricsSynced && state.lyrics.isNotEmpty() && !track.isLive) {
        state.lyrics.indexOfLast { it.timeMs <= state.positionMs + 220L }.coerceAtLeast(0)
    } else -1
    val lyricListState = rememberLazyListState()

    // Smooth monotonic sub-position interpolator strictly inside lyrics view (~15Hz) so word-by-word glow glides fluidly
    var smoothPosMs by remember(track.id) { mutableStateOf(state.positionMs) }
    LaunchedEffect(state.positionMs, state.isPlaying, track.id, state.lyricsSynced) {
        val anchorPos = state.positionMs
        val anchorWall = android.os.SystemClock.elapsedRealtime()
        smoothPosMs = anchorPos
        if (state.isPlaying && state.lyricsSynced && !track.isLive) {
            while (true) {
                kotlinx.coroutines.delay(66L)
                smoothPosMs = anchorPos + (android.os.SystemClock.elapsedRealtime() - anchorWall)
            }
        }
    }

    LaunchedEffect(activeLyricIdx) {
        if (state.lyricsSynced && activeLyricIdx >= 1) {
            lyricListState.animateScrollToItem(
                index = (activeLyricIdx - 1).coerceAtLeast(0),
                scrollOffset = -44,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            track.isLive -> Text(
                "Live Radio Broadcast",
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            state.isLoadingLyrics -> CircularProgressIndicator(
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(28.dp).align(Alignment.Center),
                strokeWidth = 2.5.dp,
            )
            state.lyricsInstrumental -> Text(
                "Instrumental",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            state.lyrics.isEmpty() -> Text(
                "No lyrics available",
                color = Color.White.copy(alpha = 0.50f),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            else -> LazyColumn(
                state = lyricListState,
                contentPadding = PaddingValues(top = 84.dp, bottom = 124.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.14f to Color.Black,
                                0.82f to Color.Black,
                                1.0f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                itemsIndexed(state.lyrics, key = { idx, _ -> idx }) { idx, line ->
                    val isSynced = state.lyricsSynced
                    val dist = if (isSynced) abs(idx - activeLyricIdx) else 0
                    val isActive = isSynced && dist == 0
                    val targetAlpha = when {
                        !isSynced -> 0.84f
                        dist == 0 -> 1f
                        dist == 1 -> 0.48f
                        dist == 2 -> 0.36f
                        else -> 0.26f
                    }
                    // Progressive Apple Music depth-of-field blur (active line razor-sharp 0.dp!)
                    val targetBlurDp = when {
                        !isSynced -> 0.dp
                        dist == 0 -> 0.dp
                        dist == 1 -> 1.6.dp
                        dist == 2 -> 3.2.dp
                        else -> 4.8.dp
                    }
                    val lineAlpha by animateFloatAsState(targetAlpha, tween(300), label = "idleLyrA")
                    val lineBlur by animateDpAsState(
                        targetValue = targetBlurDp,
                        animationSpec = tween(300, easing = AppleSprings.ScreenEase),
                        label = "idleLyrB",
                    )
                    val lineScale by animateFloatAsState(
                        targetValue = if (isActive) 1.04f else 0.96f,
                        animationSpec = AppleSprings.Focus,
                        label = "idleLyrS",
                    )
                    val blurMod = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && lineBlur > 0.25.dp) {
                        Modifier.blur(radius = lineBlur, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    } else {
                        Modifier
                    }

                    if (isActive) {
                        val nextLineMs = state.lyrics.getOrNull(idx + 1)?.timeMs
                            ?: (if (state.durationMs > line.timeMs) state.durationMs else line.timeMs + 4_500L)
                        val timedWords = remember(idx, line.text, line.timeMs, nextLineMs, line.words.size) {
                            if (line.words.isNotEmpty()) line.words
                            else LyricsClient.estimateWords(line.text, line.timeMs, nextLineMs)
                        }
                        val annotated = remember(timedWords, smoothPosMs) {
                            buildAnnotatedString {
                                timedWords.forEachIndexed { wi, w ->
                                    if (wi > 0) append(' ')
                                    val dur = (w.endMs - w.startMs).coerceAtLeast(1L)
                                    val progress = ((smoothPosMs - w.startMs).toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                                    // Smooth ease-out illumination from soft translucent white -> pure glowing white
                                    val eased = 1f - (1f - progress) * (1f - progress)
                                    val wordAlpha = 0.42f + 0.58f * eased
                                    withStyle(
                                        SpanStyle(
                                            color = Color.White.copy(alpha = wordAlpha),
                                        ),
                                    ) {
                                        append(w.text)
                                    }
                                }
                            }
                        }
                        Text(
                            text = if (timedWords.isNotEmpty()) annotated else buildAnnotatedString { append(line.text) },
                            fontSize = 33.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 40.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(blurMod)
                                .graphicsLayer {
                                    scaleX = lineScale
                                    scaleY = lineScale
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                },
                        )
                    } else {
                        val lineColor by animateColorAsState(Color.White.copy(alpha = lineAlpha), tween(280), label = "idleLyrC")
                        Text(
                            text = line.text,
                            color = lineColor,
                            fontSize = if (isSynced) 33.sp else 23.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = if (isSynced) 40.sp else 31.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(blurMod)
                                .graphicsLayer {
                                    scaleX = lineScale
                                    scaleY = lineScale
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpNextCard(
    track: Track,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val animStyle = LocalFocusAnimStyle.current
    // Defer all spring animation reads to graphicsLayer / alphaProvider -> zero per-frame recompositions!
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.09f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "unScale",
    )
    val liftY = animateDpAsState(
        targetValue = if (focused) (-4).dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "unLift",
    )
    val textDropY = animateDpAsState(
        targetValue = if (focused) 5.dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "unTextDrop",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.88f else 0.0f,
        animationSpec = tween(220, easing = AppleSprings.ScreenEase),
        label = "unShadow",
    )
    val titleAlpha = animateFloatAsState(
        targetValue = if (focused) 1.0f else 0.86f,
        animationSpec = tween(180, easing = AppleSprings.ScreenEase),
        label = "unTitleA",
    )
    val subAlpha = animateFloatAsState(
        targetValue = if (focused) 0.82f else 0.58f,
        animationSpec = tween(180, easing = AppleSprings.ScreenEase),
        label = "unSubA",
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .width(104.dp)
            .zIndex(if (focused) 2f else 0f)
            .onFocusChanged { fs ->
                focused = fs.isFocused
                if (fs.isFocused) onFocused()
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    translationY = liftY.value.toPx()
                }
                .softDropShadow(
                    color = Color.Black,
                    cornerRadius = 10.dp,
                    blurRadius = 16.dp,
                    offsetY = 8.dp,
                    spread = 1.dp,
                    alphaProvider = { shadowAlpha.value },
                ),
        ) {
            NetImage(
                url = track.artworkUrl,
                maxPx = 220,
                shape = RoundedCornerShape(10.dp),
                targetWidth = 104.dp,
                targetHeight = 104.dp,
                modifier = Modifier.fillMaxSize(),
                iconSize = 28.dp,
            )
        }
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier.graphicsLayer { translationY = textDropY.value.toPx() },
        ) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = titleAlpha.value },
            )
            Text(
                text = track.artist,
                color = Color.White,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = subAlpha.value },
            )
        }
    }
}

/** Small circular translucent overlay action icon (ONLY the D-pad focused icon turns bright white). */
@Composable
private fun OverlayCircleButton(
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    size: Dp = 34.dp,
    iconSize: Dp = 17.dp,
    modifier: Modifier = Modifier,
) {
    TvFocusable(
        onClick = onClick,
        shape = RoundedCornerShape(percent = 50),
        containerColor = if (active) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
        focusedColor = Color.White,
        focusedBorderColor = Color.Transparent,
        idleBorderColor = Color.Transparent,
        scaleOnFocus = 1.14f,
        liftOnFocus = 0.dp,
        modifier = modifier.requiredSize(size),
    ) { focused ->
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (focused) Color(0xFF14161D) else Color.White.copy(alpha = if (active) 1f else 0.84f),
            modifier = Modifier
                .size(iconSize)
                .align(Alignment.Center),
        )
    }
}

@Composable
private fun OverlayMenuPill(label: String, onClick: () -> Unit) {
    TvFocusable(
        onClick = onClick,
        shape = RoundedCornerShape(percent = 50),
        containerColor = Color.White.copy(alpha = 0.10f),
        focusedColor = Color.White,
        focusedBorderColor = Color.Transparent,
        idleBorderColor = Color.Transparent,
        scaleOnFocus = 1.05f,
        liftOnFocus = 0.dp,
    ) { focused ->
        Text(
            text = label,
            color = if (focused) Color(0xFF14161D) else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun IconTvButton(
    icon: ImageVector,
    onClick: () -> Unit,
    filled: Boolean = false,
    fillColor: Color = PulseColors.Accent,
    iconColorOnFill: Color = Color.White,
    tint: Color = Color.White,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    TvFocusable(
        onClick = onClick,
        shape = RoundedCornerShape(percent = 50),
        containerColor = if (filled) fillColor else Color.White.copy(alpha = 0.14f),
        focusedColor = if (filled) PulseColors.Accent else Color.White,
        focusedBorderColor = Color.Transparent,
        idleBorderColor = Color.Transparent,
        scaleOnFocus = 1.16f,
        liftOnFocus = 2.dp,
        modifier = modifier.requiredSize(size),
    ) { focused ->
        val iconTint = when {
            focused && filled -> Color.White
            focused -> Color(0xFF14161D)
            filled -> iconColorOnFill
            else -> tint
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(size * 0.54f)
                .align(Alignment.Center),
        )
    }
}
