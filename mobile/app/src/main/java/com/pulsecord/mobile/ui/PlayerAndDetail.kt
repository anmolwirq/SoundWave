package com.pulsecord.mobile.ui

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsecord.mobile.data.AlbumDetail
import com.pulsecord.mobile.data.RepeatMode
import com.pulsecord.mobile.data.Track
import com.pulsecord.mobile.viewmodel.UiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

private enum class PlayerMode { ARTWORK, LYRICS, QUEUE }

private data class AudioOutputInfo(
    val label: String,
    val isHeadphones: Boolean,
)

private fun detectAudioOutput(context: Context): AudioOutputInfo {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        ?: return AudioOutputInfo("Phone Speaker", false)
    val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
    val bt = devices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
    }
    if (bt != null) {
        val name = bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
        return AudioOutputInfo(name, true)
    }
    val wired = devices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
    }
    if (wired != null) {
        val name = wired.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Headphones"
        return AudioOutputInfo(name, true)
    }
    return AudioOutputInfo("Phone Speaker", false)
}

/**
 * Apple Music iOS 26/27 Full-Screen Now Playing with continuous shared-element morphing:
 * - Single shared artwork + Title/Artist smoothly fly & scale between:
 *   • ARTWORK (large floating square cover art)
 *   • LYRICS (52dp mini header + dreamy blurred synced lyrics + tap-to-seek + scroll-to-immerse!)
 *   • QUEUE (52dp mini header + 4 glass toggle pills + Continue Playing + scroll-to-immerse!)
 * - Silky spring physics across every state, control, and sheet transition.
 */
@Composable
fun FullScreenNowPlaying(
    state: UiState,
    showBackdrop: Boolean = true,
    chromeAlpha: Float = 1f,
    hideHeroArt: Boolean = false,
    onHeroArtBounds: (Rect) -> Unit = {},
    onHeroArtCorner: (Float) -> Unit = {},
    onExternalDragProgress: ((Float) -> Unit)? = null,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onViewAlbum: (Track) -> Unit,
    onViewArtist: (Track) -> Unit,
    onStartRadio: (Track) -> Unit,
    onOpenExternalYt: (String) -> Unit,
) {
    val track = state.currentTrack ?: return
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var mode by remember { mutableStateOf(PlayerMode.ARTWORK) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    // Always restore bottom controls cleanly whenever switching modes
    LaunchedEffect(mode) {
        controlsVisible = true
    }

    val audioOutput = remember(track.id) { detectAudioOutput(context) }
    val isLiked = remember(state.liked, track.id) { state.liked.any { it.id == track.id } }
    val isArtMode = mode == PlayerMode.ARTWORK

    val morphSpring = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.80f, stiffness = 290f)
    val morphFloatSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 290f)

    val artworkPlayScale by animateFloatAsState(
        targetValue = if (isArtMode && !state.isPlaying) 0.87f else 1.0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 250f),
        label = "artPlayScale",
    )

    val duration = state.durationMs.takeIf { it > 0L } ?: track.durationMs
    val currentFraction = if (duration > 0L && !track.isLive) {
        (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val displayFraction = if (isScrubbing) scrubFraction else currentFraction
    val displayPosMs = if (isScrubbing) (scrubFraction * duration).toLong() else state.positionMs

    val currentLyricPreview = remember(state.lyrics, state.positionMs, state.lyricsSynced, state.lyricsInstrumental) {
        when {
            state.lyricsInstrumental -> "Instrumental"
            state.lyrics.isEmpty() -> ""
            state.lyricsSynced -> {
                val idx = state.lyrics.indexOfLast { it.timeMs <= state.positionMs + 250L }
                state.lyrics.getOrNull(idx.coerceAtLeast(0))?.text.orEmpty()
            }
            else -> state.lyrics.firstOrNull { it.text.isNotBlank() }?.text.orEmpty()
        }
    }

    val contextLabel = remember(track.album, track.source) {
        "Playing from ${track.album.ifBlank { track.source.label }}"
    }

    val backdropScrim by animateFloatAsState(
        targetValue = if (isArtMode) 0.28f else 0.44f,
        animationSpec = tween(360),
        label = "npScrim",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (onExternalDragProgress != null) {
                    translationY = dragOffsetY.coerceAtLeast(0f) * 0.24f
                } else {
                    translationY = dragOffsetY.coerceAtLeast(0f)
                    val dismissProgress = (dragOffsetY / 900f).coerceIn(0f, 0.08f)
                    scaleX = 1f - dismissProgress * 0.5f
                    scaleY = 1f - dismissProgress * 0.5f
                }
            }
            .then(if (showBackdrop) Modifier.background(Color(0xFF0A0A0D)) else Modifier),
    ) {
        if (showBackdrop) {
            BlurredArtworkBackdrop(
                artworkUrl = track.artworkUrl,
                appearance = if (state.appAppearance == AppAppearance.MIDNIGHT) AppAppearance.MIDNIGHT else AppAppearance.ARTWORK,
                scrimAlpha = backdropScrim,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.20f),
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.46f),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            // Top Swipe-Down Drag Handle + context subtitle (fades gently out in Lyrics/Queue!)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = chromeAlpha }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY > 155f) onClose()
                                dragOffsetY = 0f
                                onExternalDragProgress?.invoke(0f)
                            },
                            onDragCancel = {
                                dragOffsetY = 0f
                                onExternalDragProgress?.invoke(0f)
                            },
                            onVerticalDrag = { _, dragAmount ->
                                dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                                onExternalDragProgress?.invoke((dragOffsetY / 640f).coerceIn(0f, 1f))
                            },
                        )
                    }
                    .clickable {
                        if (!controlsVisible) {
                            controlsVisible = true
                        } else if (!isArtMode) {
                            mode = PlayerMode.ARTWORK
                        } else {
                            onClose()
                        }
                    }
                    .padding(top = 12.dp, bottom = if (isArtMode) 8.dp else 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.72f)),
                )
                AnimatedVisibility(
                    visible = isArtMode,
                    enter = fadeIn(tween(240)) + expandVertically(tween(260)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(220)),
                ) {
                    Text(
                        text = contextLabel,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }

            // SHARED-ELEMENT MORPHING STAGE (Artwork + Title/Artist + Lyrics / Queue content!)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val stageW = maxWidth
                val stageH = maxHeight
                val heroSize = (stageW - 14.dp).coerceAtMost((stageH - 96.dp).coerceAtLeast(180.dp))
                val heroStartY = ((stageH - heroSize - 88.dp) * 0.42f).coerceAtLeast(6.dp)
                val miniArtSize = 52.dp

                // Animated shared-element artwork geometry
                val artSize by animateDpAsState(if (isArtMode) heroSize else miniArtSize, morphSpring, label = "artSz")
                val artRadius by animateDpAsState(if (isArtMode) 14.dp else 9.dp, morphSpring, label = "artCr")
                val safeArtRadius = artRadius.coerceAtLeast(0.dp)
                LaunchedEffect(safeArtRadius) {
                    onHeroArtCorner(safeArtRadius.value)
                }
                val artX by animateDpAsState(if (isArtMode) (stageW - heroSize) / 2f else 0.dp, morphSpring, label = "artX")
                val artY by animateDpAsState(if (isArtMode) heroStartY else 2.dp, morphSpring, label = "artY")

                // Animated shared-element Title / Artist / Star / More row geometry
                val metaX by animateDpAsState(if (isArtMode) 0.dp else 64.dp, morphSpring, label = "metaX")
                val metaY by animateDpAsState(
                    if (isArtMode) heroStartY + heroSize + 22.dp else 5.dp,
                    morphSpring,
                    label = "metaY",
                )
                val metaWidth by animateDpAsState(if (isArtMode) stageW else stageW - 64.dp, morphSpring, label = "metaW")
                val titleSizeSp by animateFloatAsState(if (isArtMode) 22f else 16f, morphFloatSpring, label = "tSp")
                val artistSizeSp by animateFloatAsState(if (isArtMode) 17.5f else 13.5f, morphFloatSpring, label = "aSp")

                // Content Panel (Lyrics or Continue Playing Queue) glides softly in below the compact mini-header!
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isArtMode,
                    enter = fadeIn(tween(260, delayMillis = 70)) +
                        slideInVertically(spring(dampingRatio = 0.84f, stiffness = 310f)) { it / 14 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 16 },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 64.dp)
                        .graphicsLayer { alpha = chromeAlpha },
                ) {
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240))) togetherWith
                                (fadeOut(tween(150)) + scaleOut(targetScale = 0.97f, animationSpec = tween(160)))
                        },
                        label = "npSubMode",
                    ) { subMode ->
                        when (subMode) {
                            PlayerMode.LYRICS -> SyncedLyricsPanel(
                                state = state,
                                onSeekTo = onSeekTo,
                                onScrollImmerse = { hide -> controlsVisible = !hide },
                            )
                            PlayerMode.QUEUE -> ContinuePlayingQueuePanel(
                                state = state,
                                contextLabel = contextLabel.removePrefix("Playing from "),
                                onSelectIndex = onSelectQueueIndex,
                                onToggleShuffle = onToggleShuffle,
                                onCycleRepeat = onCycleRepeat,
                                onToggleAutoplay = onToggleAutoplay,
                                onStartRadio = { onStartRadio(track) },
                                onScrollImmerse = { hide -> controlsVisible = !hide },
                            )
                            PlayerMode.ARTWORK -> Unit
                        }
                    }
                }

                // SHARED ALBUM ARTWORK (smoothly flies between Hero Cover <-> 52dp Mini-Header!)
                Box(
                    modifier = Modifier
                        .offset(x = artX, y = artY)
                        .size(artSize.coerceAtLeast(1.dp))
                        .onGloballyPositioned { onHeroArtBounds(it.boundsInRoot()) }
                        .graphicsLayer {
                            scaleX = artworkPlayScale
                            scaleY = artworkPlayScale
                            alpha = if (hideHeroArt) 0f else 1f
                        }
                        .shadow(
                            elevation = if (isArtMode && state.isPlaying && !hideHeroArt) 30.dp else if (hideHeroArt) 0.dp else 10.dp,
                            shape = RoundedCornerShape(safeArtRadius),
                            ambientColor = Color.Black.copy(alpha = 0.72f),
                            spotColor = Color.Black.copy(alpha = 0.72f),
                        )
                        .clickable(enabled = !isArtMode) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            mode = PlayerMode.ARTWORK
                        },
                ) {
                    NetImage(
                        url = track.artworkUrl,
                        maxPx = 960,
                        shape = RoundedCornerShape(safeArtRadius),
                        iconSize = if (isArtMode) 68.dp else 22.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // SHARED TITLE / ARTIST / STAR / MORE ROW
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .offset(x = metaX, y = metaY)
                        .width(metaWidth)
                        .graphicsLayer { alpha = chromeAlpha },
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .clickable {
                                if (!isArtMode) mode = PlayerMode.ARTWORK else onViewArtist(track)
                            },
                    ) {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = titleSizeSp.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist.ifBlank { track.source.label },
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = artistSizeSp.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleLike(track)
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (isLiked) "Remove favorite" else "Favorite",
                            tint = Color.White.copy(alpha = if (isLiked) 1f else 0.86f),
                            modifier = Modifier.size(if (isArtMode) 25.dp else 22.dp),
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "More options",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(if (isArtMode) 25.dp else 22.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier.background(Color(0xFF1F1F28)),
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (state.shuffleEnabled) "Shuffle: On" else "Shuffle: Off", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Shuffle, null, tint = if (state.shuffleEnabled) PulseColors.AccentSoft else Color.White) },
                                onClick = { showMoreMenu = false; onToggleShuffle() },
                            )
                            DropdownMenuItem(
                                text = { Text("Repeat: ${state.repeatMode.name}", color = Color.White) },
                                leadingIcon = {
                                    Icon(
                                        if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        null,
                                        tint = if (state.repeatMode != RepeatMode.OFF) PulseColors.AccentSoft else Color.White,
                                    )
                                },
                                onClick = { showMoreMenu = false; onCycleRepeat() },
                            )
                            DropdownMenuItem(
                                text = { Text("View Album", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Album, null, tint = Color.White) },
                                onClick = { showMoreMenu = false; onViewAlbum(track) },
                            )
                            DropdownMenuItem(
                                text = { Text("View Artist", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Person, null, tint = Color.White) },
                                onClick = { showMoreMenu = false; onViewArtist(track) },
                            )
                            if (track.metaId.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Start Song Radio", color = Color.White) },
                                    leadingIcon = { Icon(Icons.Rounded.Radio, null, tint = Color.White) },
                                    onClick = { showMoreMenu = false; onStartRadio(track) },
                                )
                                DropdownMenuItem(
                                    text = { Text("Open in YouTube Music", color = Color.White) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = Color.White) },
                                    onClick = { showMoreMenu = false; onOpenExternalYt(track.metaId) },
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Bottom Controls (smoothly hides during deep Lyrics/Queue scroll!)
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(tween(240)) +
                    slideInVertically(spring(dampingRatio = 0.84f, stiffness = 320f)) { it / 2 } +
                    expandVertically(spring(dampingRatio = 0.84f, stiffness = 320f)),
                exit = fadeOut(tween(180)) +
                    slideOutVertically(tween(220)) { it / 2 } +
                    shrinkVertically(tween(240)),
                modifier = Modifier.graphicsLayer { alpha = chromeAlpha },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Live Lyric Preview Strip right above scrubber (in Artwork & Queue modes!)
                    if (mode != PlayerMode.LYRICS && currentLyricPreview.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    mode = PlayerMode.LYRICS
                                }
                                .padding(top = 6.dp, bottom = 4.dp),
                        ) {
                            Text(
                                text = currentLyricPreview,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open lyrics",
                                tint = Color.White.copy(alpha = 0.56f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else if (mode == PlayerMode.LYRICS && state.lyrics.isNotEmpty()) {
                        Text(
                            text = if (state.lyricsSynced) "Synced lyrics · LRCLIB" else "Lyrics · SoundWave",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                        )
                    }

                    // Minimalist Capsule Scrubber
                    if (track.isLive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PulseColors.Accent))
                            Text("LIVE", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AppleMusicScrubber(
                                fraction = displayFraction,
                                isScrubbing = isScrubbing,
                                onScrubStart = { isScrubbing = true },
                                onScrubChange = { scrubFraction = it },
                                onScrubEnd = { finalFrac ->
                                    if (duration > 0L) onSeekTo((finalFrac * duration).toLong())
                                    isScrubbing = false
                                },
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = formatTime(displayPosMs),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = if (duration > 0L) "-${formatTime((duration - displayPosMs).coerceAtLeast(0L))}" else "-0:00",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Giant Pure-White Minimalist Transport Trio
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(62.dp)
                                .springClickable(scaleDown = 0.85f, haptic = true, onClick = onPrev),
                        ) {
                            Icon(Icons.Rounded.FastRewind, "Previous", tint = Color.White, modifier = Modifier.size(46.dp))
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(70.dp)
                                .springClickable(scaleDown = 0.85f, haptic = true, onClick = onTogglePlay),
                        ) {
                            if (state.isBuffering) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                            } else {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(56.dp),
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(62.dp)
                                .springClickable(scaleDown = 0.85f, haptic = true, onClick = onNext),
                        ) {
                            Icon(Icons.Rounded.FastForward, "Next", tint = Color.White, modifier = Modifier.size(46.dp))
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Bottom 3-Icon Mode Bar with Apple Music Rounded-Square Active Badge!
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        BottomModeIcon(
                            active = mode == PlayerMode.LYRICS,
                            activeIcon = Icons.Rounded.ChatBubble,
                            inactiveIcon = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Lyrics",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mode = if (mode == PlayerMode.LYRICS) PlayerMode.ARTWORK else PlayerMode.LYRICS
                            },
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(width = 40.dp, height = 34.dp),
                        ) {
                            Icon(
                                imageVector = if (audioOutput.isHeadphones) Icons.Rounded.Headphones else Icons.Rounded.Speaker,
                                contentDescription = audioOutput.label,
                                tint = Color.White.copy(alpha = 0.66f),
                                modifier = Modifier.size(23.dp),
                            )
                        }
                        BottomModeIcon(
                            active = mode == PlayerMode.QUEUE,
                            activeIcon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            inactiveIcon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = "Queue",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mode = if (mode == PlayerMode.QUEUE) PlayerMode.ARTWORK else PlayerMode.QUEUE
                            },
                        )
                    }

                    Text(
                        text = audioOutput.label,
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomModeIcon(
    active: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (active) Color.White.copy(alpha = 0.86f) else Color.Transparent,
        animationSpec = tween(220),
        label = "modeBadgeBg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) Color(0xFF1A1A20) else Color.White.copy(alpha = 0.58f),
        animationSpec = tween(220),
        label = "modeBadgeFg",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 40.dp, height = 34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .springClickable(scaleDown = 0.88f, onClick = onClick),
    ) {
        Icon(
            imageVector = if (active) activeIcon else inactiveIcon,
            contentDescription = contentDescription,
            tint = fg,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun AppleMusicScrubber(
    fraction: Float,
    isScrubbing: Boolean,
    onScrubStart: () -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val trackHeight by animateDpAsState(
        targetValue = if (isScrubbing) 11.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "scrubberHeight",
    )
    var dragFrac by remember { mutableFloatStateOf(fraction) }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / widthPx).coerceIn(0f, 1f)
                    onScrubStart()
                    onScrubChange(f)
                    onScrubEnd(f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFrac = (offset.x / widthPx).coerceIn(0f, 1f)
                        onScrubStart()
                        onScrubChange(dragFrac)
                    },
                    onDragEnd = { onScrubEnd(dragFrac) },
                    onDragCancel = { onScrubEnd(dragFrac) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFrac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onScrubChange(dragFrac)
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.24f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (isScrubbing) 1f else 0.90f)),
            )
        }
    }
}

/**
 * Dreamy Apple Music-style synced lyrics panel with:
 * - Real optical blur on distant inactive lines (Android 12+)
 * - Vertical edge fade mask so lines melt softly behind the mini-header & bottom controls
 * - Scroll-to-immerse hiding bottom controls on scroll down (Photo 2!)
 */
@Composable
private fun SyncedLyricsPanel(
    state: UiState,
    onSeekTo: (Long) -> Unit,
    onScrollImmerse: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val lines = state.lyrics
    val activeIdx = remember(lines, state.positionMs, state.lyricsSynced) {
        if (!state.lyricsSynced || lines.isEmpty()) -1
        else lines.indexOfLast { it.timeMs <= state.positionMs + 250L }
    }

    // Auto-scroll smoothly when playing synced lyrics
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && state.lyricsSynced && !listState.isScrollInProgress) {
            listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
        }
    }

    // Scroll-to-immerse (hides bottom transport bar when user manually scrolls lyrics!)
    LaunchedEffect(listState) {
        var lastIdx = 0
        var lastOff = 0
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (idx, off) ->
                if (listState.isScrollInProgress) {
                    val delta = (idx - lastIdx) * 1000 + (off - lastOff)
                    if (delta > 36) onScrollImmerse(true)
                    else if (delta < -36) onScrollImmerse(false)
                }
                lastIdx = idx
                lastOff = off
            }
    }

    when {
        state.isLoadingLyrics -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
            }
        }
        state.lyricsInstrumental -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Text("Instrumental", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Enjoy the music", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            }
        }
        lines.isEmpty() -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Text("No lyrics available", color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Lyrics weren't found for this track.", color = Color.White.copy(alpha = 0.55f), fontSize = 13.5.sp)
            }
        }
        else -> {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 24.dp, bottom = 52.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.08f to Color.Black,
                                0.90f to Color.Black,
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                itemsIndexed(lines, key = { i, _ -> "ly_$i" }) { idx, line ->
                    val isActive = idx == activeIdx
                    val dist = if (activeIdx >= 0) abs(idx - activeIdx) else 0
                    val targetAlpha = when {
                        !state.lyricsSynced -> 0.88f
                        isActive -> 1.0f
                        dist == 1 -> 0.42f
                        dist == 2 -> 0.30f
                        else -> 0.22f
                    }
                    val animAlpha by animateFloatAsState(
                        targetValue = targetAlpha,
                        animationSpec = tween(320),
                        label = "lyAlpha",
                    )
                    val animScale by animateFloatAsState(
                        targetValue = if (isActive) 1.0f else 0.94f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
                        label = "lyScale",
                    )
                    val blurDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && state.lyricsSynced && !isActive) {
                        (dist * 0.7f).coerceAtMost(2.0f).dp
                    } else 0.dp

                    Text(
                        text = line.text.ifBlank { "♪" },
                        color = Color.White,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 33.sp,
                        letterSpacing = (-0.4).sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = animAlpha
                                scaleX = animScale
                                scaleY = animScale
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                            }
                            .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = state.lyricsSynced) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeekTo(line.timeMs)
                            }
                            .padding(vertical = 2.dp),
                    )
                }
            }
        }
    }
}

/**
 * Redesigned "Continue Playing" Queue panel matching Photos 3 & 4:
 * - 4 equal-width sleek frosted pill toggle buttons (Shuffle / Repeat / Autoplay ∞ / Radio)
 * - "Continue Playing" header + "From <Source>" subtitle
 * - Clean queue rows with 48dp square artwork + `=` drag handle
 * - Scroll-to-immerse hides bottom transport controls when scrolling down (Photo 3!)
 */
@Composable
private fun ContinuePlayingQueuePanel(
    state: UiState,
    contextLabel: String,
    onSelectIndex: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onStartRadio: () -> Unit,
    onScrollImmerse: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(listState) {
        var lastIdx = 0
        var lastOff = 0
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (idx, off) ->
                if (idx == 0 && off < 24) {
                    onScrollImmerse(false)
                } else {
                    val delta = (idx - lastIdx) * 1000 + (off - lastOff)
                    if (delta > 36) onScrollImmerse(true)
                    else if (delta < -36) onScrollImmerse(false)
                }
                lastIdx = idx
                lastOff = off
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
        // 4 Horizontal Frosted Toggle Pills (exact match to Photos 3 & 4!)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        ) {
            QueueModePill(
                icon = Icons.Rounded.Shuffle,
                active = state.shuffleEnabled,
                contentDescription = "Shuffle",
                modifier = Modifier.weight(1f),
                onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleShuffle() },
            )
            QueueModePill(
                icon = if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                active = state.repeatMode != RepeatMode.OFF,
                contentDescription = "Repeat",
                modifier = Modifier.weight(1f),
                onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onCycleRepeat() },
            )
            QueueModePill(
                text = "∞",
                active = state.autoplayEnabled,
                contentDescription = "Autoplay",
                modifier = Modifier.weight(1f),
                onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleAutoplay() },
            )
            QueueModePill(
                icon = Icons.Rounded.Radio,
                active = false,
                contentDescription = "Song Radio",
                modifier = Modifier.weight(1f),
                onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onStartRadio() },
            )
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.04f to Color.Black,
                            0.92f to Color.Black,
                            1f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            item(key = "cp_header") {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(
                        text = "Continue Playing",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "From $contextLabel",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            itemsIndexed(state.queue, key = { i, t -> "q_${i}_${t.id}" }) { idx, track ->
                val isCur = idx == state.currentIndex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCur) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onSelectIndex(idx) }
                        .padding(vertical = 7.dp, horizontal = 4.dp),
                ) {
                    Box(modifier = Modifier.size(48.dp)) {
                        NetImage(
                            url = track.artworkUrl,
                            maxPx = 160,
                            targetWidth = 48.dp,
                            targetHeight = 48.dp,
                            shape = RoundedCornerShape(8.dp),
                            iconSize = 18.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isCur) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.55f)),
                            ) {
                                MiniEqualizer(isPlaying = state.isPlaying, color = Color.White)
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = if (isCur) Color.White else Color.White.copy(alpha = 0.94f),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist.ifBlank { track.source.label },
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.42f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueModePill(
    active: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    text: String? = null,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (active) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(220),
        label = "qPillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) Color(0xFF1A1A20) else Color.White,
        animationSpec = tween(220),
        label = "qPillFg",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(bg)
            .springClickable(scaleDown = 0.92f, onClick = onClick),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription, tint = fg, modifier = Modifier.size(20.dp))
        } else if (text != null) {
            Text(text, color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Full-screen Album / Playlist / Artist Detail overlay.
 */
@Composable
fun AlbumDetailSheet(
    detail: AlbumDetail,
    isLoading: Boolean,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    appearance: AppAppearance,
    onClose: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayShuffled: (List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        BlurredArtworkBackdrop(
            artworkUrl = detail.artworkUrl,
            appearance = appearance,
            scrimAlpha = 0.56f,
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 120.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "back_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            item(key = "hero_info") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    NetImage(
                        url = detail.artworkUrl,
                        maxPx = 640,
                        targetWidth = 220.dp,
                        targetHeight = 220.dp,
                        shape = RoundedCornerShape(18.dp),
                        iconSize = 52.dp,
                        modifier = Modifier
                            .size(220.dp)
                            .shadow(24.dp, RoundedCornerShape(18.dp))
                            .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp)),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = detail.title,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (detail.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = detail.subtitle,
                            color = PulseColors.TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(PulseColors.Accent)
                                .springClickable(enabled = detail.tracks.isNotEmpty(), haptic = true) {
                                    onPlayTrack(detail.tracks.first(), detail.tracks)
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Text("Play", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .springClickable(enabled = detail.tracks.isNotEmpty(), haptic = true) {
                                    onPlayShuffled(detail.tracks)
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Text("Shuffle", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }

            if (isLoading && detail.tracks.isEmpty()) {
                item(key = "detail_loading") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    ) {
                        CircularProgressIndicator(color = PulseColors.Accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    }
                }
            } else {
                itemsIndexed(detail.tracks, key = { i, t -> "dt_${i}_${t.id}" }) { idx, track ->
                    TrackListRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying && track.id == currentTrackId,
                        indexNumber = idx + 1,
                        showArtwork = false,
                        isLiked = track.id in likedIds,
                        onToggleLike = { onToggleLike(track) },
                        onClick = { onPlayTrack(track, detail.tracks) },
                    )
                }
            }
        }
    }
}
