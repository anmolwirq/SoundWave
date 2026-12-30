package com.soundwave.tv.ui

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.soundwave.tv.data.ArtistDetail
import com.soundwave.tv.data.FastImageCache
import com.soundwave.tv.data.MusicItem
import com.soundwave.tv.data.MusicKind
import com.soundwave.tv.data.Track

/**
 * Full Apple Music tvOS Artist Page matching the 4 reference screens:
 *  - Full-bleed top artist banner fading smoothly into ambient aura
 *  - Back circle, bold artist title, audience/subscribers line, Shuffle / Accent-Pink Play / Favorite Star
 *  - Latest Release wide rounded pill card
 *  - Top Songs 4-row horizontal multi-column grid with crisp white focus cards
 *  - Albums row, Singles & EPs row, 16:9 Videos row, Fans might also like circular artists, About footer
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArtistDetailOverlay(
    detail: ArtistDetail,
    isLoading: Boolean,
    isFavorite: Boolean,
    onClose: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    appearance: AppAppearance = AppAppearance.ARTWORK,
) {
    val playFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    var bannerBmp by remember(detail.bannerUrl) {
        mutableStateOf<Bitmap?>(detail.bannerUrl.takeIf { it.isNotBlank() }?.let { FastImageCache.findAnyCached(it) })
    }
    LaunchedEffect(detail.bannerUrl) {
        if (detail.bannerUrl.isNotBlank()) {
            bannerBmp = FastImageCache.load(detail.bannerUrl, 960)
        }
    }
    LaunchedEffect(detail.browseId, detail.topSongs.isNotEmpty()) {
        kotlinx.coroutines.delay(90L)
        if (detail.topSongs.isNotEmpty()) {
            runCatching { playFocus.requestFocus() }
        } else {
            runCatching { backFocus.requestFocus() }
        }
    }

    val topSongColumns = remember(detail.topSongs) {
        detail.topSongs.chunked(4)
    }

    AppleAuraBackdrop(
        artworkUrl = detail.bannerUrl.ifBlank { detail.albums.firstOrNull()?.artworkUrl },
        intensity = 0.28f,
        appearance = appearance,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle dark ambient vignette matching Apple Music tvOS slate depth
            val baseScrim = if (appearance == AppAppearance.PURE_BLACK) Color(0xCC000000) else Color(0x38090B12)
            Box(modifier = Modifier.fillMaxSize().background(baseScrim))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 52.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // 1. FULL-BLEED HERO BANNER + ARTIST TITLE + STATS + ACTION BUTTONS
                item(key = "artist_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(276.dp),
                    ) {
                        val bmp = bannerBmp
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = detail.name,
                                contentScale = ContentScale.Crop,
                                alignment = BiasAlignment(0f, -0.35f),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        // Soft left & bottom gradient so text & buttons pop effortlessly over any photo
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color(0x45000000),
                                        0.42f to Color(0x28080A10),
                                        0.78f to Color(0xB80E111B),
                                        1.0f to Color(0xE60E111B),
                                    ),
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color(0xAA0A0C14),
                                        0.46f to Color(0x330A0C14),
                                        1.0f to Color.Transparent,
                                    ),
                                ),
                        )

                        // Bottom-left Artist Name, Stats, and Shuffle / Play / Favorite circles
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 44.dp, end = 44.dp, bottom = 20.dp),
                        ) {
                            Text(
                                text = detail.name,
                                color = Color.White,
                                fontSize = 40.sp,
                                lineHeight = 44.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (detail.statsLine.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = detail.statsLine,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ArtistCircleButton(
                                    icon = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    size = 38.dp,
                                    iconSize = 18.dp,
                                    idleBg = Color(0x38FFFFFF),
                                    idleTint = Color.White,
                                    onClick = {
                                        if (detail.topSongs.isNotEmpty()) {
                                            val sh = detail.topSongs.shuffled()
                                            onPlayTrack(sh.first(), sh)
                                        }
                                    },
                                )
                                // Prominent Apple Music accent pink/red Play button (turns solid white ONLY when focused!)
                                ArtistCircleButton(
                                    icon = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play",
                                    size = 46.dp,
                                    iconSize = 25.dp,
                                    idleBg = PulseColors.Accent,
                                    idleTint = Color.White,
                                    onClick = {
                                        if (detail.topSongs.isNotEmpty()) {
                                            onPlayTrack(detail.topSongs.first(), detail.topSongs)
                                        } else {
                                            detail.latestRelease?.let { onOpenMusicItem(it, listOf(it)) }
                                        }
                                    },
                                    modifier = Modifier.focusRequester(playFocus),
                                )
                                ArtistCircleButton(
                                    icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                                    size = 38.dp,
                                    iconSize = 19.dp,
                                    idleBg = Color(0x38FFFFFF),
                                    idleTint = if (isFavorite) PulseColors.Accent else Color.White,
                                    onClick = onToggleFavorite,
                                )
                            }
                        }
                    }
                }

                // Loading indicator while fetching full artist page
                if (isLoading && detail.topSongs.isEmpty() && detail.albums.isEmpty() && detail.singlesAndEps.isEmpty()) {
                    item(key = "artist_loading") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        ) {
                            CircularProgressIndicator(
                                color = PulseColors.Accent,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                            )
                        }
                    }
                }

                // 2. LATEST RELEASE CARD (wide rounded pill matching Reference Image 3)
                val latest = detail.latestRelease
                if (latest != null) {
                    item(key = "artist_latest") {
                        Column(modifier = Modifier.padding(horizontal = 44.dp)) {
                            Text(
                                text = "Latest Release",
                                color = Color.White,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(10.dp))
                            LatestReleaseCard(
                                item = latest,
                                onClick = { onOpenMusicItem(latest, listOf(latest)) },
                            )
                        }
                    }
                }

                // 3. TOP SONGS — 4-Row Horizontal Multi-Column Grid (matching Reference Image 4!)
                if (topSongColumns.isNotEmpty()) {
                    item(key = "artist_top_songs") {
                        Column {
                            Text(
                                text = "Top Songs",
                                color = Color.White,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 44.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            val songRowState = rememberLazyListState()
                            CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
                                LazyRow(
                                    state = songRowState,
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    contentPadding = PaddingValues(start = 44.dp, end = 44.dp, top = 4.dp, bottom = 12.dp),
                                ) {
                                    items(
                                        count = topSongColumns.size,
                                        key = { "ts_col_$it" },
                                        contentType = { "artist_song_col" },
                                    ) { colIdx ->
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.width(276.dp),
                                        ) {
                                            topSongColumns[colIdx].forEach { track ->
                                                ArtistTopSongRow(
                                                    track = track,
                                                    onClick = { onPlayTrack(track, detail.topSongs) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. ALBUMS (matching Reference Image 1)
                if (detail.albums.isNotEmpty()) {
                    item(key = "artist_albums") {
                        ArtistMediaShelf(
                            title = "Albums",
                            items = detail.albums,
                            onOpenItem = onOpenMusicItem,
                        )
                    }
                }

                // 5. SINGLES & EPs (matching Reference Image 1)
                if (detail.singlesAndEps.isNotEmpty()) {
                    item(key = "artist_singles") {
                        ArtistMediaShelf(
                            title = "Singles & EPs",
                            items = detail.singlesAndEps,
                            onOpenItem = onOpenMusicItem,
                        )
                    }
                }

                // 6. VIDEOS (16:9 widescreen shelf matching Reference Image 2)
                if (detail.videos.isNotEmpty()) {
                    item(key = "artist_videos") {
                        ArtistMediaShelf(
                            title = "Videos",
                            items = detail.videos,
                            onOpenItem = onOpenMusicItem,
                            cardWidth = 178.dp,
                            aspectRatio = 16f / 9f,
                            rowHeight = 176.dp,
                        )
                    }
                }

                // 7. FANS MIGHT ALSO LIKE (circular avatars matching Reference Image 2)
                if (detail.relatedArtists.isNotEmpty()) {
                    item(key = "artist_related") {
                        Column {
                            Text(
                                text = "Fans might also like",
                                color = Color.White,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 44.dp),
                            )
                            val relState = rememberLazyListState()
                            CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
                                LazyRow(
                                    state = relState,
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    contentPadding = PaddingValues(start = 44.dp, end = 44.dp, top = 10.dp, bottom = 22.dp),
                                ) {
                                    items(
                                        items = detail.relatedArtists,
                                        key = { "rel_${it.id}" },
                                        contentType = { "related_artist" },
                                    ) { rel ->
                                        RelatedArtistCircleCard(
                                            item = rel,
                                            onClick = { onOpenMusicItem(rel.copy(kind = MusicKind.ARTIST), detail.relatedArtists) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. ABOUT {ARTIST} (matching Reference Image 2)
                if (detail.statsLine.isNotBlank() || detail.description.isNotBlank()) {
                    item(key = "artist_about") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 44.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "About ${detail.name}",
                                color = Color.White,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            if (detail.statsLine.isNotBlank()) {
                                Text(
                                    text = detail.statsLine,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (detail.description.isNotBlank()) {
                                Text(
                                    text = detail.description,
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(560.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Pinned floating Back button (always visible, never clipped or scrolled off-screen!)
            ArtistCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                size = 34.dp,
                iconSize = 17.dp,
                idleBg = Color(0x4D000000),
                idleTint = Color.White,
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 44.dp, top = 18.dp)
                    .focusRequester(backFocus),
            )
        }
    }
}

@Composable
private fun ArtistCircleButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    idleBg: Color,
    idleTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.12f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "artBtnScale",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.72f else 0.25f,
        animationSpec = tween(180, easing = AppleSprings.ScreenEase),
        label = "artBtnShadow",
    )
    val bg by animateColorAsState(
        targetValue = if (focused) Color.White else idleBg,
        animationSpec = tween(160, easing = AppleSprings.ScreenEase),
        label = "artBtnBg",
    )
    val tint by animateColorAsState(
        targetValue = if (focused) Color(0xFF0B0B0E) else idleTint,
        animationSpec = tween(160, easing = AppleSprings.ScreenEase),
        label = "artBtnTint",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .zIndex(if (focused) 2f else 0f)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = size / 2,
                blurRadius = 12.dp,
                offsetY = 4.dp,
                alphaProvider = { shadowAlpha.value },
            )
            .background(bg, CircleShape)
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun LatestReleaseCard(
    item: MusicItem,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.035f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "latestScale",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.72f else 0.16f,
        animationSpec = tween(180, easing = AppleSprings.ScreenEase),
        label = "latestShadow",
    )
    val bg by animateColorAsState(
        targetValue = if (focused) Color.White else Color.White.copy(alpha = 0.12f),
        animationSpec = tween(160, easing = AppleSprings.ScreenEase),
        label = "latestBg",
    )
    val titleColor = if (focused) Color(0xFF101014) else Color.White
    val subColor = if (focused) Color(0xFF4B4F5A) else Color.White.copy(alpha = 0.68f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .width(340.dp)
            .zIndex(if (focused) 2f else 0f)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = 15.dp,
                blurRadius = 16.dp,
                offsetY = 6.dp,
                alphaProvider = { shadowAlpha.value },
            )
            .background(bg, RoundedCornerShape(15.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(10.dp),
    ) {
        NetImage(
            url = item.artworkUrl,
            maxPx = 220,
            shape = RoundedCornerShape(10.dp),
            targetWidth = 76.dp,
            targetHeight = 76.dp,
            modifier = Modifier.size(76.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    color = subColor,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArtistTopSongRow(
    track: Track,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.03f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "artSongScale",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.68f else 0f,
        animationSpec = tween(170, easing = AppleSprings.ScreenEase),
        label = "artSongShadow",
    )
    val bg by animateColorAsState(
        targetValue = if (focused) Color.White else Color.Transparent,
        animationSpec = tween(150, easing = AppleSprings.ScreenEase),
        label = "artSongBg",
    )
    val titleColor = if (focused) Color(0xFF101014) else Color.White
    val subColor = if (focused) Color(0xFF4B4F5A) else Color.White.copy(alpha = 0.60f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (focused) 2f else 0f)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = 11.dp,
                blurRadius = 14.dp,
                offsetY = 5.dp,
                alphaProvider = { shadowAlpha.value },
            )
            .background(bg, RoundedCornerShape(11.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp),
    ) {
        NetImage(
            url = track.artworkUrl,
            maxPx = 120,
            shape = RoundedCornerShape(8.dp),
            targetWidth = 40.dp,
            targetHeight = 40.dp,
            modifier = Modifier.size(40.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = track.title,
                color = titleColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                color = subColor,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (track.durationMs > 0L) {
            Text(
                text = formatTime(track.durationMs),
                color = subColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArtistMediaShelf(
    title: String,
    items: List<MusicItem>,
    onOpenItem: (MusicItem, List<MusicItem>) -> Unit,
    cardWidth: Dp = 132.dp,
    aspectRatio: Float = 1f,
    rowHeight: Dp = 208.dp,
) {
    val listState = rememberLazyListState()
    Column {
        Text(
            text = title,
            color = Color.White,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 44.dp),
        )
        CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 44.dp, end = 44.dp, top = 9.dp, bottom = 22.dp),
                modifier = Modifier.fillMaxWidth().height(rowHeight),
            ) {
                items(items, key = { "${title}_${it.id}" }, contentType = { "art_card" }) { item ->
                    MusicItemCard(
                        item = item,
                        onClick = { onOpenItem(item, items) },
                        width = cardWidth,
                        cornerRadius = 12.dp,
                        showBadge = false,
                        aspectRatio = aspectRatio,
                    )
                }
            }
        }
    }
}

@Composable
private fun RelatedArtistCircleCard(
    item: MusicItem,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.07f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "relArtScale",
    )
    val liftY = animateDpAsState(
        targetValue = if (focused) (-3).dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "relArtLift",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.85f else 0.16f,
        animationSpec = tween(200, easing = AppleSprings.ScreenEase),
        label = "relArtShadow",
    )
    val nameAlpha = animateFloatAsState(
        targetValue = if (focused) 1.0f else 0.82f,
        animationSpec = tween(180, easing = AppleSprings.ScreenEase),
        label = "relArtNameA",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(114.dp)
            .zIndex(if (focused) 2f else 0f)
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(108.dp)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    translationY = liftY.value.toPx()
                }
                .softDropShadow(
                    color = Color.Black,
                    cornerRadius = 54.dp,
                    blurRadius = 18.dp,
                    offsetY = 8.dp,
                    alphaProvider = { shadowAlpha.value },
                ),
        ) {
            NetImage(
                url = item.artworkUrl,
                maxPx = 280,
                shape = RoundedCornerShape(percent = 50),
                targetWidth = 108.dp,
                targetHeight = 108.dp,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = nameAlpha.value },
        )
    }
}
