package com.pulsecord.tv.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.pulsecord.tv.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.pulsecord.tv.data.AlbumDetail
import com.pulsecord.tv.data.FastImageCache
import com.pulsecord.tv.data.MusicItem
import com.pulsecord.tv.data.MusicKind
import com.pulsecord.tv.data.MusicRepo
import com.pulsecord.tv.data.MusicShelf
import com.pulsecord.tv.data.RepoType
import com.pulsecord.tv.data.Track
import com.pulsecord.tv.data.YtSearchKind
import com.pulsecord.tv.viewmodel.SearchFilter
import com.pulsecord.tv.viewmodel.UiState
import java.util.UUID

// ------------------------------------------------------------
// SECTION 1: HOME (Apple Music tvOS Liquid Glass)
// ------------------------------------------------------------
private val MixBrandTags = listOf("SoundWave", "Top Pick", "Made for You", "Essential", "Daily Mix", "On Repeat")
private val MixFallbacks = listOf(
    Color(0xFF9C1F3E) to Color(0xFF28102D),
    Color(0xFF1F4B6E) to Color(0xFF0E1B33),
    Color(0xFF5632B8) to Color(0xFF1C1040),
    Color(0xFF2A5B4F) to Color(0xFF0D211D),
    Color(0xFF8A3E24) to Color(0xFF24120B),
)
private val TopPickFallbacks = listOf(Color(0xFF4F695C), Color(0xFFD6193A), Color(0xFF285F6B), Color(0xFF5632B8), Color(0xFF7A3B2E))

@Composable
fun ListenNowScreen(
    state: UiState,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onCardFocused: (String) -> Unit,
    entryFocusRequester: FocusRequester? = null,
    onMoveUpToDock: () -> Unit = {},
) {
    val topPickTracks = remember(state.ytMusicFeatured, state.ytHomeShelves) {
        state.ytMusicFeatured.ifEmpty {
            state.ytHomeShelves.firstOrNull()?.items?.map { it.toTrack() }.orEmpty()
        }.take(10)
    }
    val recentTracks = remember(state.liked, state.ytMusicFeatured, state.ytHomeShelves) {
        state.liked.ifEmpty {
            val fromShelf = state.ytHomeShelves.flatMap { it.items }.map { it.toTrack() }
            (fromShelf.drop(4) + topPickTracks).distinctBy { it.id }.take(14)
        }
    }
    val topPickState = rememberLazyListState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Page Header + Row 1: "Top Picks for You"
        item(key = "home_top_picks") {
            Column {
                Column(modifier = Modifier.padding(horizontal = 40.dp)) {
                    Text(
                        text = "Home",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Top Picks for You",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (topPickTracks.isEmpty() && state.isLoadingHome) {
                    // Fixed-height stagger-free skeleton row (prevents layout shifts on load!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(248.dp)
                            .padding(start = 44.dp, end = 44.dp, top = 10.dp, bottom = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        repeat(4) {
                            Box(
                                modifier = Modifier
                                    .width(196.dp)
                                    .height(208.dp)
                                    .background(Color(0x16FFFFFF), RoundedCornerShape(14.dp)),
                            )
                        }
                    }
                } else {
                    CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
                        LazyRow(
                            state = topPickState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(248.dp)
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                                        onMoveUpToDock()
                                        true
                                    } else false
                                },
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            contentPadding = PaddingValues(start = 44.dp, end = 44.dp, top = 10.dp, bottom = 26.dp),
                        ) {
                            items(
                                count = topPickTracks.size,
                                key = { "tp_${topPickTracks[it].id}" },
                                contentType = { "mix_card" },
                            ) { idx ->
                                val t = topPickTracks[idx]
                                MixPortraitCard(
                                    brandTag = MixBrandTags[idx % MixBrandTags.size],
                                    title = t.title,
                                    subtitle = t.artist.ifBlank { "YouTube Music" },
                                    artworkUrl = t.artworkUrl,
                                    fallbackColors = MixFallbacks[idx % MixFallbacks.size],
                                    onClick = { onPlayTrack(t, topPickTracks) },
                                    onFocused = { onCardFocused(t.artworkUrl) },
                                    itemFocusRequester = if (idx == 0) entryFocusRequester else null,
                                    width = 196.dp,
                                    cardHeight = 208.dp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Row 2: "Recently Played" (6+ square album art tiles peeking off-screen)
        if (recentTracks.isNotEmpty()) {
            item(key = "home_recently_played") {
                TrackShelf(
                    title = "Recently Played",
                    subtitle = "",
                    tracks = recentTracks,
                    onPlay = onPlayTrack,
                    onCardFocused = onCardFocused,
                    cardWidth = 122.dp,
                    spacing = 14.dp,
                    cornerRadius = 12.dp,
                    rowHeight = 186.dp,
                    showBadge = false,
                )
            }
        }

        // Personal Playlists & "For You · Your Artists" shelves
        items(
            items = state.personalShelves,
            key = { "personal_${it.title}" },
            contentType = { "music_shelf" },
        ) { shelf ->
            MusicItemShelf(
                shelf = shelf,
                onOpenItem = onOpenMusicItem,
                onCardFocused = onCardFocused,
                cardWidth = 126.dp,
                spacing = 14.dp,
                cornerRadius = 12.dp,
                rowHeight = 192.dp,
            )
        }

        // Dynamic YouTube Music InnerTube Home Shelves
        items(
            items = state.ytHomeShelves.take(6),
            key = { "yt_shelf_${it.title}" },
            contentType = { "music_shelf" },
        ) { shelf ->
            MusicItemShelf(
                shelf = shelf,
                onOpenItem = onOpenMusicItem,
                onCardFocused = onCardFocused,
                cardWidth = 126.dp,
                spacing = 14.dp,
                cornerRadius = 12.dp,
                rowHeight = 192.dp,
            )
        }
    }
}

// ------------------------------------------------------------
// SECTION 2: EXPLORE ("New" — Wide 16:9 Editorial Hero + Latest Songs)
// ------------------------------------------------------------
private fun heroEyebrowForItem(item: MusicItem): String {
    val tokens = item.subtitle.split("•", "·").map { it.trim().lowercase() }
    return when {
        tokens.any { it == "ep" } -> "NEW EP"
        tokens.any { it == "single" } -> "NEW SINGLE"
        tokens.any { it == "video" } -> "NEW MUSIC VIDEO"
        tokens.any { it == "album" } -> "NEW ALBUM"
        tokens.any { it == "playlist" } -> "FEATURED PLAYLIST"
        item.kind == MusicKind.ALBUM -> "NEW ALBUM"
        item.kind == MusicKind.PLAYLIST -> "FEATURED PLAYLIST"
        item.kind == MusicKind.ARTIST -> "SPOTLIGHT ARTIST"
        else -> "FEATURED"
    }
}

@Composable
fun BrowseScreen(
    state: UiState,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onCardFocused: (String) -> Unit,
    entryFocusRequester: FocusRequester? = null,
    onMoveUpToDock: () -> Unit = {},
) {
    // Strictly deduplicated Explore recommendations: zero repeated shelves/items!
    val (heroItems, exploreShelves) = remember(state.ytExploreShelves, state.ytHomeShelves) {
        val seenIds = HashSet<String>()
        val expFirst = state.ytExploreShelves.firstOrNull()?.items.orEmpty()
        val rawHero = if (expFirst.size >= 4) {
            expFirst
        } else {
            expFirst + state.ytHomeShelves.firstOrNull()?.items.orEmpty()
        }
        val heroes = rawHero.filter { seenIds.add(it.id) }.take(10)

        val uniqueShelves = ArrayList<MusicShelf>()
        val candidateShelves = state.ytExploreShelves.drop(1) + state.ytHomeShelves.filter { s ->
            val t = s.title.lowercase()
            t.contains("album") || t.contains("mix") || t.contains("community") || t.contains("recommend")
        }
        for (shelf in candidateShelves) {
            if (uniqueShelves.size >= 5) break
            val deduped = shelf.items.filter { it.id !in seenIds }
            if (deduped.size >= 3) {
                deduped.forEach { seenIds.add(it.id) }
                uniqueShelves += shelf.copy(items = deduped)
            }
        }
        heroes to uniqueShelves
    }
    val heroState = rememberLazyListState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "explore_hero") {
            Column {
                Text(
                    text = "New",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.padding(horizontal = 40.dp),
                )
                Spacer(Modifier.height(6.dp))

                if (heroItems.isEmpty() && state.isLoadingHome) {
                    // Fixed-height stagger-free skeleton row matching hero proportions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(262.dp)
                            .padding(start = 44.dp, end = 44.dp, top = 16.dp, bottom = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        repeat(4) {
                            Column(modifier = Modifier.width(236.dp)) {
                                Box(Modifier.width(70.dp).height(9.dp).background(Color(0x1AFFFFFF), RoundedCornerShape(4.dp)))
                                Spacer(Modifier.height(5.dp))
                                Box(Modifier.width(154.dp).height(15.dp).background(Color(0x20FFFFFF), RoundedCornerShape(5.dp)))
                                Spacer(Modifier.height(14.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.42f)
                                        .background(Color(0x16FFFFFF), RoundedCornerShape(13.dp)),
                                )
                            }
                        }
                    }
                } else {
                    CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
                        LazyRow(
                            state = heroState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(262.dp)
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                                        onMoveUpToDock()
                                        true
                                    } else false
                                },
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            contentPadding = PaddingValues(start = 44.dp, end = 44.dp, top = 16.dp, bottom = 26.dp),
                        ) {
                            items(
                                count = heroItems.size,
                                key = { "hero_${heroItems[it].id}" },
                                contentType = { "hero_card" },
                            ) { idx ->
                                val item = heroItems[idx]
                                WideHeroCard(
                                    eyebrow = heroEyebrowForItem(item),
                                    title = item.title,
                                    subtitle = item.subtitle.ifBlank { "YouTube Music" },
                                    artworkUrl = item.artworkUrl,
                                    onClick = { onOpenMusicItem(item, heroItems) },
                                    onFocused = { onCardFocused(item.artworkUrl) },
                                    itemFocusRequester = if (idx == 0) entryFocusRequester else null,
                                    width = 236.dp,
                                    aspectRatio = 1.42f,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Deduplicated Discovery & Music Video shelves (zero duplicate rows!)
        items(
            items = exploreShelves,
            key = { "exp_${it.title}" },
            contentType = { if (it.title.contains("video", ignoreCase = true)) "explore_video_shelf" else "explore_shelf" },
        ) { shelf ->
            val isVideoShelf = shelf.title.contains("video", ignoreCase = true)
            MusicItemShelf(
                shelf = shelf,
                onOpenItem = onOpenMusicItem,
                onCardFocused = onCardFocused,
                cardWidth = if (isVideoShelf) 178.dp else 122.dp,
                spacing = if (isVideoShelf) 16.dp else 14.dp,
                cornerRadius = 11.dp,
                rowHeight = if (isVideoShelf) 164.dp else 184.dp,
                aspectRatio = if (isVideoShelf) 16f / 9f else 1f,
            )
        }
    }
}

@Composable
fun RadioScreen(
    state: UiState,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onCardFocused: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val stations = state.radioFeatured
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 104.dp, start = 44.dp, end = 44.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "radio_hdr") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Radio", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Live high-bitrate & FLAC internet radio stations", color = PulseColors.TextSecondary, fontSize = 13.sp)
                }
                TvActionButton("Refresh", onClick = onRefresh)
            }
        }
        if (stations.isNotEmpty()) {
            item(key = "radio_featured") {
                val top = stations.take(6)
                CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().height(312.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 18.dp, start = 8.dp, end = 8.dp),
                    ) {
                        items(top.size, key = { "rf_${top[it].id}" }, contentType = { "radio_card" }) { idx ->
                            val s = top[idx]
                            EditorialPortraitCard(
                                eyebrow = "LIVE STATION",
                                title = s.title,
                                subtitle = listOf(s.artist, s.formatBadge).filter { it.isNotBlank() }.joinToString(" · "),
                                artworkUrl = s.artworkUrl,
                                fallbackColor = TopPickFallbacks[(idx + 1) % TopPickFallbacks.size],
                                onClick = { onPlayTrack(s, stations) },
                                onFocused = { onCardFocused(s.artworkUrl) },
                            )
                        }
                    }
                }
            }
            item(key = "radio_all") {
                TrackShelf(
                    title = "Top Stations",
                    subtitle = "Radio Browser",
                    tracks = stations,
                    onPlay = onPlayTrack,
                    onCardFocused = onCardFocused,
                )
            }
        } else {
            item(key = "radio_empty") {
                Text("Loading live radio stations…", color = PulseColors.TextSecondary)
            }
        }
    }
}

/** Smooth Apple TV shelf pivot: keeps focused card comfortably framed without big jumps. */
@OptIn(ExperimentalFoundationApi::class)
internal val TvShelfBringIntoViewSpec = object : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float {
        val leadingMargin = (containerSize * 0.06f).coerceAtMost(containerSize - size)
        val trailingLimit = containerSize * 0.90f
        val trailingEdge = offset + size
        return when {
            offset < leadingMargin -> offset - leadingMargin
            trailingEdge > trailingLimit -> trailingEdge - trailingLimit
            else -> 0f
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MusicItemShelf(
    shelf: MusicShelf,
    onOpenItem: (MusicItem, List<MusicItem>) -> Unit,
    onCardFocused: (String) -> Unit,
    cardWidth: Dp = 132.dp,
    spacing: Dp = 16.dp,
    cornerRadius: Dp = 12.dp,
    rowHeight: Dp = 200.dp,
    horizontalPad: Dp = 40.dp,
    aspectRatio: Float = 1f,
) {
    val listState = rememberLazyListState()
    Column {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = horizontalPad),
        ) {
            Text(shelf.title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
            if (shelf.subtitle.isNotBlank()) {
                Text(shelf.subtitle, color = PulseColors.TextMuted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 1.dp))
            }
        }
        CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight + 8.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                contentPadding = PaddingValues(top = 9.dp, bottom = 22.dp, start = horizontalPad, end = horizontalPad),
            ) {
                items(shelf.items, key = { "${shelf.title}_${it.id}" }, contentType = { "art_card" }) { item ->
                    MusicItemCard(
                        item = item,
                        onClick = { onOpenItem(item, shelf.items) },
                        onFocused = { onCardFocused(item.artworkUrl) },
                        width = cardWidth,
                        cornerRadius = cornerRadius,
                        showBadge = false,
                        aspectRatio = aspectRatio,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackShelf(
    title: String,
    subtitle: String,
    tracks: List<Track>,
    onPlay: (Track, List<Track>) -> Unit,
    onCardFocused: (String) -> Unit,
    cardWidth: Dp = 132.dp,
    spacing: Dp = 16.dp,
    cornerRadius: Dp = 12.dp,
    rowHeight: Dp = 200.dp,
    horizontalPad: Dp = 40.dp,
    showBadge: Boolean = false,
) {
    val listState = rememberLazyListState()
    Column {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = horizontalPad),
        ) {
            Text(title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = PulseColors.TextMuted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 1.dp))
            }
        }
        CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight + 8.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                contentPadding = PaddingValues(top = 9.dp, bottom = 22.dp, start = horizontalPad, end = horizontalPad),
            ) {
                items(tracks, key = { it.id }, contentType = { "track_card" }) { track ->
                    TrackCard(
                        track = track,
                        onClick = { onPlay(track, tracks) },
                        onFocused = { onCardFocused(track.artworkUrl) },
                        width = cardWidth,
                        cornerRadius = cornerRadius,
                        showBadge = showBadge,
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------
// SEARCH SCREEN (Apple Music tvOS Layout: Search Bar + Empty State + Filter Pills + Top Results + 3-Col Songs Grid)
// ------------------------------------------------------------
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    state: UiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onYtKindChange: (YtSearchKind) -> Unit,
    onSearch: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onCardFocused: (String) -> Unit,
    entryFocusRequester: FocusRequester? = null,
    onMoveUpToDock: () -> Unit = {},
) {
    val hasQuery = state.searchQuery.isNotBlank()
    val hasResults = state.ytSearchItems.isNotEmpty() || state.searchResults.isNotEmpty()
    val showEmptyState = !hasQuery && !state.isSearching && !hasResults
    val topResultsState = rememberLazyListState()
    val firstPillFocus = remember { FocusRequester() }
    val searchBtnFocus = remember { FocusRequester() }
    val topResultsFirstFocus = remember { FocusRequester() }
    val firstSongFocus = remember { FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp, start = 40.dp, end = 40.dp),
    ) {
        // 1. Clean rounded Search Bar aligned with the left edge of the content grid
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(Color(0x1EFFFFFF), RoundedCornerShape(14.dp))
                .padding(horizontal = 4.dp),
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = "Artists, Songs, Albums and More",
                        color = Color(0x8FFFFFFF),
                        fontSize = 13.5.sp,
                        maxLines = 1,
                    )
                },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color(0xB8FFFFFF),
                        modifier = Modifier.size(19.dp),
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = PulseColors.TextPrimary,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .then(if (entryFocusRequester != null) Modifier.focusRequester(entryFocusRequester) else Modifier)
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                            onMoveUpToDock()
                            true
                        } else if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown) {
                            if (hasQuery) {
                                val moved = runCatching { firstPillFocus.requestFocus() }.isSuccess
                                if (!moved) focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                            }
                            true
                        } else if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter && state.searchQuery.isNotBlank()) {
                            onSearch()
                            true
                        } else {
                            false
                        }
                    },
            )
            if (hasQuery) {
                TvFocusable(
                    onClick = onSearch,
                    shape = RoundedCornerShape(percent = 50),
                    containerColor = Color(0x28FFFFFF),
                    focusedColor = Color.White,
                    focusedBorderColor = Color.Transparent,
                    idleBorderColor = Color.Transparent,
                    scaleOnFocus = 1.07f,
                    liftOnFocus = 1.dp,
                    modifier = Modifier
                        .height(38.dp)
                        .focusRequester(searchBtnFocus)
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown && hasQuery) {
                                runCatching { firstPillFocus.requestFocus() }
                                true
                            } else if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                                onMoveUpToDock()
                                true
                            } else false
                        },
                ) { focused ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 18.dp),
                    ) {
                        Text(
                            text = "Search",
                            color = if (focused) Color(0xFF101014) else Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
            }
        }

        when {
            // 2. Clean Centered Empty State
            showEmptyState -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 52.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Search SoundWave TV",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Find songs, albums, artists and playlists.",
                            color = Color(0x9EFFFFFF),
                            fontSize = 13.5.sp,
                        )
                    }
                }
            }

            // 3. Active Results State
            else -> {
                Spacer(Modifier.height(14.dp))

                // Filter Pills Row: All, Songs, Albums, Artists, Playlists
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { clip = false }
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown) {
                                val moved = if (state.ytSearchItems.isNotEmpty()) {
                                    runCatching { topResultsFirstFocus.requestFocus() }.isSuccess
                                } else if (state.searchResults.isNotEmpty()) {
                                    runCatching { firstSongFocus.requestFocus() }.isSuccess
                                } else false
                                if (moved) true else false
                            } else false
                        },
                ) {
                    YtSearchKind.entries.forEachIndexed { idx, kind ->
                        SearchFilterPill(
                            label = kind.label,
                            active = kind == state.ytSearchKind,
                            onClick = { onYtKindChange(kind) },
                            modifier = if (idx == 0) Modifier.focusRequester(firstPillFocus) else Modifier,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                if (state.isSearching) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 48.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        // Top Results Horizontal Row (Artists = circular avatars, Albums/EPs/Singles/Tracks = rounded squares)
                        if (state.ytSearchItems.isNotEmpty()) {
                            item(key = "search_top_results") {
                                Column {
                                    Text(
                                        text = if (state.ytSearchKind == YtSearchKind.ALL) "Top Results" else state.ytSearchKind.label,
                                        color = Color.White,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    CompositionLocalProvider(LocalBringIntoViewSpec provides TvShelfBringIntoViewSpec) {
                                        LazyRow(
                                            state = topResultsState,
                                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                                            contentPadding = PaddingValues(top = 9.dp, bottom = 20.dp, start = 6.dp, end = 24.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onPreviewKeyEvent { ev ->
                                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown && state.searchResults.isNotEmpty()) {
                                                        runCatching { firstSongFocus.requestFocus() }
                                                        true
                                                    } else if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                                                        runCatching { firstPillFocus.requestFocus() }
                                                        true
                                                    } else false
                                                },
                                        ) {
                                            items(
                                                count = state.ytSearchItems.size,
                                                key = { "tr_${state.ytSearchItems[it].id}_${state.ytSearchItems[it].kind}" },
                                                contentType = { "top_result" },
                                            ) { idx ->
                                                val item = state.ytSearchItems[idx]
                                                val isArtist = item.kind == MusicKind.ARTIST
                                                val meta = item.subtitle
                                                    .replace("·", "•")
                                                    .replace("  ", " ")
                                                    .trim()
                                                ParallaxArtworkCard(
                                                    title = item.title,
                                                    subtitle = meta.ifBlank {
                                                        when (item.kind) {
                                                            MusicKind.ARTIST -> "Artist"
                                                            MusicKind.ALBUM -> "Album"
                                                            MusicKind.PLAYLIST -> "Playlist"
                                                            MusicKind.SONG -> "Song"
                                                        }
                                                    },
                                                    artworkUrl = item.artworkUrl,
                                                    isCircle = isArtist,
                                                    width = 124.dp,
                                                    cornerRadius = if (isArtist) 62.dp else 12.dp,
                                                    itemFocusRequester = if (idx == 0) topResultsFirstFocus else null,
                                                    onClick = { onOpenMusicItem(item, state.ytSearchItems) },
                                                    onFocused = { onCardFocused(item.artworkUrl) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Songs (3-Column Grid)
                        if (state.searchResults.isNotEmpty()) {
                            item(key = "search_songs_header") {
                                Text(
                                    text = "Songs",
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                                )
                            }
                            val songRows = state.searchResults.chunked(3)
                            items(
                                count = songRows.size,
                                key = { "sr_row_$it" },
                                contentType = { "song_grid_row" },
                            ) { rowIdx ->
                                val rowItems = songRows[rowIdx]
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                ) {
                                    for (colIdx in 0 until 3) {
                                        if (colIdx < rowItems.size) {
                                            val track = rowItems[colIdx]
                                            SearchSongGridTile(
                                                track = track,
                                                onClick = { onPlayTrack(track, state.searchResults) },
                                                onFocused = { onCardFocused(track.artworkUrl) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .then(if (rowIdx == 0 && colIdx == 0) Modifier.focusRequester(firstSongFocus) else Modifier),
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        if (!hasResults && state.searchQuery.isNotBlank()) {
                            item(key = "search_no_results") {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                ) {
                                    Text(
                                        text = "No results found for \"${state.searchQuery.trim()}\"",
                                        color = Color(0x9EFFFFFF),
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFilterPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.07f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "searchPillScale",
    )
    val liftY by animateDpAsState(
        targetValue = if (focused) (-1.5).dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "searchPillLift",
    )
    val shadowAlpha by animateFloatAsState(
        targetValue = if (focused) 0.55f else 0f,
        animationSpec = androidx.compose.animation.core.tween(180, easing = AppleSprings.ScreenEase),
        label = "searchPillShadow",
    )
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            focused -> Color.White
            active -> Color(0x3DFFFFFF)
            else -> Color(0x16FFFFFF)
        },
        animationSpec = androidx.compose.animation.core.tween(160, easing = AppleSprings.ScreenEase),
        label = "searchPillBg",
    )
    val fg = when {
        focused -> Color(0xFF101014)
        active -> Color.White
        else -> Color(0xCCFFFFFF)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .zIndex(if (focused) 2f else 0f)
            .height(34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = liftY.toPx()
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = 17.dp,
                blurRadius = 12.dp,
                offsetY = 5.dp,
                alphaProvider = { shadowAlpha },
            )
            .background(bg, RoundedCornerShape(percent = 50))
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.5.sp,
            fontWeight = if (active || focused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun SearchSongGridTile(
    track: Track,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.04f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "searchSongScale",
    )
    val liftY = animateDpAsState(
        targetValue = if (focused) (-2).dp else 0.dp,
        animationSpec = animStyle.focusDpSpec(),
        label = "searchSongLift",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.60f else 0f,
        animationSpec = androidx.compose.animation.core.tween(180, easing = AppleSprings.ScreenEase),
        label = "searchSongShadow",
    )
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = if (focused) Color(0x2EFFFFFF) else Color.Transparent,
        animationSpec = androidx.compose.animation.core.tween(160, easing = AppleSprings.ScreenEase),
        label = "searchSongBg",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .zIndex(if (focused) 2f else 0f)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
                translationY = liftY.value.toPx()
                clip = false
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = 12.dp,
                blurRadius = 14.dp,
                offsetY = 6.dp,
                alphaProvider = { shadowAlpha.value },
            )
            .background(bg, RoundedCornerShape(12.dp))
            .onFocusChanged { fs ->
                focused = fs.isFocused
                if (fs.isFocused) onFocused()
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
    ) {
        NetImage(
            url = track.artworkUrl,
            maxPx = 128,
            shape = RoundedCornerShape(9.dp),
            iconSize = 20.dp,
            targetWidth = 46.dp,
            targetHeight = 46.dp,
            modifier = Modifier.size(46.dp),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.artist.isNotBlank()) {
                Text(
                    text = track.artist,
                    color = Color(0xA3FFFFFF),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Exact Apple Music tvOS Album / Playlist Detail Layout:
 * - Honors user-selected Appearance backdrop (Artwork / Midnight / Pure Black)
 * - Hero header: left square artwork clamp(240px, 18vw, 340px) + right title/accent metadata/Play & Shuffle circles
 * - Clean full-width vertical tracklist with 1px rgba(255,255,255,0.12) dividers, track numbers & duration
 */
@Composable
fun AlbumDetailOverlay(
    detail: AlbumDetail,
    isLoading: Boolean,
    onClose: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    appearance: AppAppearance = AppAppearance.ARTWORK,
) {
    val density = LocalDensity.current
    val dividerHeightDp = with(density) { 1f.toDp() }
    val artworkDp = 152.dp

    // Split YouTube subtitle cleanly so "10 songs" NEVER appears twice!
    val metaParts = remember(detail.subtitle) {
        detail.subtitle.split("•", "·").map { it.trim() }.filter { it.isNotBlank() }
    }
    val isCountOrDur: (String) -> Boolean = { seg ->
        val l = seg.lowercase()
        l.contains("song") || l.contains("track") || l.contains("minute") ||
            l.contains(" min") || l.contains(" hour") || l.contains(" hr")
    }
    val accentMeta = remember(metaParts) {
        metaParts.filterNot(isCountOrDur).joinToString(" • ").ifBlank { "Album" }
    }
    val summaryMeta = remember(detail.tracks, metaParts) {
        val rawDurPart = metaParts.firstOrNull { seg ->
            val l = seg.lowercase()
            l.contains("minute") || l.contains("min") || l.contains("hour") || l.contains("hr")
        }.orEmpty()
        val count = detail.tracks.size
        if (count == 0) {
            return@remember metaParts.filter(isCountOrDur).joinToString(" • ")
        }
        val totalMs = detail.tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
        val countLabel = if (count == 1) "1 song" else "$count songs"
        if (totalMs > 0L) {
            val totalMin = (totalMs / 60_000L).toInt()
            val hrs = totalMin / 60
            val mins = totalMin % 60
            val durLabel = when {
                hrs > 0 && mins > 0 -> "$hrs hr $mins min"
                hrs > 0 -> "$hrs hr"
                else -> "$mins min"
            }
            "$countLabel, $durLabel"
        } else if (rawDurPart.isNotBlank()) {
            "$countLabel, $rawDurPart"
        } else {
            countLabel
        }
    }

    val backFocus = remember { FocusRequester() }
    val shuffleFocus = remember { FocusRequester() }
    val playFocusRequester = remember { FocusRequester() }
    val firstTrackFocus = remember { FocusRequester() }
    val trackListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val focusTrack0: () -> Unit = {
        runCatching { firstTrackFocus.requestFocus() }
    }
    androidx.compose.runtime.LaunchedEffect(detail.browseId, detail.tracks.size) {
        kotlinx.coroutines.delay(80L)
        if (detail.tracks.isNotEmpty()) {
            runCatching { playFocusRequester.requestFocus() }
        } else {
            runCatching { backFocus.requestFocus() }
        }
    }

    AppleAuraBackdrop(
        artworkUrl = detail.artworkUrl,
        intensity = 0.30f,
        appearance = appearance,
    ) {
        // Subtle scrim only in Artwork mode to guarantee crisp high-contrast white text
        val scrimModifier = if (appearance == AppAppearance.ARTWORK) {
            Modifier.background(Color(0x48000000))
        } else {
            Modifier
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(scrimModifier)
                .onPreviewKeyEvent { ev ->
                    // When loading/empty, keep D-pad focus trapped on Back so it never leaks behind overlay
                    if (detail.tracks.isEmpty() && ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> true
                            else -> false
                        }
                    } else {
                        false
                    }
                },
        ) {
            // PINNED Top Back Bar + Hero Header (never scrolls off-screen or chops the title in half!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp, end = 48.dp, top = 18.dp, bottom = 10.dp),
            ) {
                // Clean aligned Back button (sits flush on the 48.dp left margin matching cover & tracklist!)
                AlbumCircleActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    size = 34.dp,
                    iconSize = 17.dp,
                    filledWhite = false,
                    onClick = onClose,
                    modifier = Modifier
                        .focusRequester(backFocus)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            left = FocusRequester.Cancel
                            right = if (detail.tracks.isNotEmpty()) playFocusRequester else FocusRequester.Cancel
                            down = if (detail.tracks.isNotEmpty()) shuffleFocus else FocusRequester.Cancel
                        }
                        .onPreviewKeyEvent { ev ->
                            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (ev.key) {
                                Key.DirectionUp, Key.DirectionLeft -> true
                                Key.DirectionRight -> {
                                    if (detail.tracks.isNotEmpty()) runCatching { playFocusRequester.requestFocus() }
                                    true
                                }
                                Key.DirectionDown -> {
                                    if (detail.tracks.isNotEmpty()) runCatching { shuffleFocus.requestFocus() }
                                    true
                                }
                                else -> false
                            }
                        },
                )
                Spacer(Modifier.height(14.dp))

                // Hero Header (Left: crisp square artwork · Right: title, accent metadata, summary, Shuffle & Play)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(artworkDp)
                            .softDropShadow(
                                color = Color.Black,
                                alpha = 0.80f,
                                cornerRadius = 14.dp,
                                blurRadius = 22.dp,
                                offsetY = 10.dp,
                            ),
                    ) {
                        NetImage(
                            url = detail.artworkUrl,
                            maxPx = 360,
                            shape = RoundedCornerShape(14.dp),
                            iconSize = 42.dp,
                            targetWidth = artworkDp,
                            targetHeight = artworkDp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = detail.title,
                            color = Color.White,
                            fontSize = 27.sp,
                            lineHeight = 31.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = accentMeta,
                            color = PulseColors.Accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (summaryMeta.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = summaryMeta,
                                color = Color(0xA6FFFFFF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                        if (detail.tracks.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AlbumCircleActionButton(
                                    icon = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    size = 38.dp,
                                    iconSize = 18.dp,
                                    filledWhite = false,
                                    onClick = {
                                        val shuffled = detail.tracks.shuffled()
                                        onPlayTrack(shuffled.first(), shuffled)
                                    },
                                    modifier = Modifier
                                        .focusRequester(shuffleFocus)
                                        .focusProperties {
                                            up = backFocus
                                            left = FocusRequester.Cancel
                                            right = playFocusRequester
                                            down = firstTrackFocus
                                        }
                                        .onPreviewKeyEvent { ev ->
                                            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                            when (ev.key) {
                                                Key.DirectionLeft -> true
                                                Key.DirectionUp -> {
                                                    runCatching { backFocus.requestFocus() }
                                                    true
                                                }
                                                Key.DirectionRight -> {
                                                    runCatching { playFocusRequester.requestFocus() }
                                                    true
                                                }
                                                Key.DirectionDown -> {
                                                    focusTrack0()
                                                    true
                                                }
                                                else -> false
                                            }
                                        },
                                )
                                AlbumCircleActionButton(
                                    icon = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play",
                                    size = 44.dp,
                                    iconSize = 24.dp,
                                    filledWhite = true,
                                    onClick = { onPlayTrack(detail.tracks.first(), detail.tracks) },
                                    modifier = Modifier
                                        .focusRequester(playFocusRequester)
                                        .focusProperties {
                                            up = backFocus
                                            left = shuffleFocus
                                            right = FocusRequester.Cancel
                                            down = firstTrackFocus
                                        }
                                        .onPreviewKeyEvent { ev ->
                                            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                            when (ev.key) {
                                                Key.DirectionRight -> true
                                                Key.DirectionUp -> {
                                                    runCatching { backFocus.requestFocus() }
                                                    true
                                                }
                                                Key.DirectionLeft -> {
                                                    runCatching { shuffleFocus.requestFocus() }
                                                    true
                                                }
                                                Key.DirectionDown -> {
                                                    focusTrack0()
                                                    true
                                                }
                                                else -> false
                                            }
                                        },
                                )
                            }
                        }
                    }
                }
            }

            // Tracklist viewport scrolls smoothly UNDER the pinned header (zero hero clipping!)
            LazyColumn(
                state = trackListState,
                contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 10.dp, bottom = 36.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                when {
                    isLoading && detail.tracks.isEmpty() -> {
                        item(key = "loading") {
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
                    detail.tracks.isEmpty() -> {
                        item(key = "empty") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            ) {
                                Text(
                                    text = "No playable tracks found.",
                                    color = PulseColors.TextSecondary,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                    else -> {
                        itemsIndexed(
                            items = detail.tracks,
                            key = { idx, t -> "${t.id}_$idx" },
                            contentType = { _, _ -> "album_track" },
                        ) { idx, track ->
                            val isFirst = idx == 0
                            val isLast = idx == detail.tracks.lastIndex
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(dividerHeightDp)
                                    .background(Color(0x18FFFFFF)),
                            )
                            AlbumTrackListRow(
                                number = idx + 1,
                                track = track,
                                onClick = { onPlayTrack(track, detail.tracks) },
                                modifier = Modifier
                                    .then(if (isFirst) Modifier.focusRequester(firstTrackFocus) else Modifier)
                                    .focusProperties {
                                        left = FocusRequester.Cancel
                                        right = FocusRequester.Cancel
                                        if (isFirst) up = playFocusRequester
                                        if (isLast) down = FocusRequester.Cancel
                                    }
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (ev.key) {
                                            Key.DirectionLeft, Key.DirectionRight -> true
                                            Key.DirectionUp -> {
                                                if (isFirst) {
                                                    runCatching { playFocusRequester.requestFocus() }
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                            Key.DirectionDown -> isLast
                                            else -> false
                                        }
                                    },
                            )
                        }
                        item(key = "end_divider") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(dividerHeightDp)
                                    .background(Color(0x18FFFFFF)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumCircleActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    filledWhite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.12f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "albumActionScale",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = when {
            focused -> 0.78f
            filledWhite -> 0.28f
            else -> 0.22f
        },
        animationSpec = androidx.compose.animation.core.tween(180, easing = AppleSprings.ScreenEase),
        label = "albumActionShadow",
    )
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            focused -> Color.White
            filledWhite -> Color(0x36FFFFFF)
            else -> Color(0x1EFFFFFF)
        },
        animationSpec = androidx.compose.animation.core.tween(160, easing = AppleSprings.ScreenEase),
        label = "albumActionBg",
    )
    val tint = if (focused) Color(0xFF101014) else Color.White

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
                blurRadius = 14.dp,
                offsetY = 5.dp,
                alphaProvider = { shadowAlpha.value },
            )
            .background(bg, androidx.compose.foundation.shape.CircleShape)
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
private fun AlbumTrackListRow(
    number: Int,
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    // Defer scale & shadow reads to graphicsLayer / alphaProvider -> zero per-frame recompositions!
    val scale = animateFloatAsState(
        targetValue = if (focused) 1.018f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "albumRowScale",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (focused) 0.72f else 0f,
        animationSpec = androidx.compose.animation.core.tween(180, easing = AppleSprings.ScreenEase),
        label = "albumRowShadow",
    )
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = if (focused) Color.White else Color.Transparent,
        animationSpec = androidx.compose.animation.core.tween(150, easing = AppleSprings.ScreenEase),
        label = "albumRowBg",
    )
    val primaryColor = if (focused) Color(0xFF101014) else Color.White
    val secondaryColor = if (focused) Color(0xFF4B4F5A) else Color(0x99FFFFFF)
    val numColor = if (focused) Color(0xFF4B4F5A) else Color(0x88FFFFFF)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (focused) 2f else 0f)
            .padding(vertical = 2.dp)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = 12.dp,
                blurRadius = 18.dp,
                offsetY = 7.dp,
                alphaProvider = { shadowAlpha.value },
            )
            .background(bg, RoundedCornerShape(12.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = number.toString(),
            color = numColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(34.dp),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(1.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = track.title,
                color = primaryColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.artist.isNotBlank()) {
                Text(
                    text = track.artist,
                    color = secondaryColor,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (track.durationMs > 0L && !track.isLive) {
            Text(
                text = formatTime(track.durationMs),
                color = secondaryColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    isCurrent: Boolean = false,
) {
    TvFocusable(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        containerColor = if (isCurrent) PulseColors.Accent.copy(alpha = 0.18f) else Color(0x0DFFFFFF),
        focusedColor = Color(0x22FFFFFF),
        focusedBorderColor = if (isCurrent) PulseColors.Accent else Color.Transparent,
        idleBorderColor = if (isCurrent) PulseColors.Accent.copy(alpha = 0.45f) else Color.Transparent,
        scaleOnFocus = 1.018f,
        liftOnFocus = 1.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            NetImage(
                url = track.artworkUrl,
                maxPx = 128,
                targetWidth = 50.dp,
                targetHeight = 50.dp,
                modifier = Modifier.size(50.dp),
                shape = RoundedCornerShape(10.dp),
                iconSize = 22.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = if (isCurrent) PulseColors.AccentSoft else Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = com.pulsecord.tv.data.formatArtistAlbumLine(track.title, track.artist, track.album),
                    color = PulseColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BadgePill(track.source.label, Color.White, scrim = Color(0x80000000))
            if (track.formatBadge.isNotBlank()) {
                BadgePill(track.formatBadge, if (track.formatBadge.contains("FLAC")) PulseColors.Mint else PulseColors.AccentSoft, scrim = Color(0xAA000000))
            }
            if (track.durationMs > 0 && !track.isLive) {
                Text(formatTime(track.durationMs), color = PulseColors.TextMuted, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(22.dp))
        }
    }
}

// ------------------------------------------------------------
// SECTION 3: LIBRARY (Split-Pane + Sliding Liquid Glass Pill + 4-Col Grid)
// ------------------------------------------------------------
private enum class LibraryCategory(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    RECENTLY_ADDED("Recently Added", Icons.Outlined.Schedule),
    PINS("Pins", Icons.Outlined.PushPin),
    ARTISTS("Artists", Icons.Outlined.PersonOutline),
    ALBUMS("Albums", Icons.Outlined.Album),
    SONGS("Songs", Icons.Outlined.MusicNote),
    PLAYLISTS("Playlists", Icons.AutoMirrored.Outlined.QueueMusic),
    MUSIC_VIDEOS("Music Videos", Icons.Outlined.SmartDisplay),
}

@Composable
fun LibraryScreen(
    state: UiState,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onCardFocused: (String) -> Unit,
    onOpenSignIn: () -> Unit,
    onPlayDirectUrl: (String, String) -> Unit,
    entryFocusRequester: FocusRequester? = null,
    onMoveUpToDock: () -> Unit = {},
) {
    var selectedCat by remember { mutableStateOf(LibraryCategory.RECENTLY_ADDED) }
    var focusedIdx by remember { mutableIntStateOf(-1) }
    val activeIdx = LibraryCategory.entries.indexOf(selectedCat)
    val sidebarFocused = focusedIdx >= 0
    val pillTargetIdx = if (sidebarFocused) focusedIdx else activeIdx
    val animStyle = LocalFocusAnimStyle.current
    val sidebarFocusRequesters = remember { List(LibraryCategory.entries.size) { FocusRequester() } }
    val firstGridFocus = remember(selectedCat) { FocusRequester() }

    // Focus-driven auto-switching with 100ms debounce (matches top dock fluidity!)
    LaunchedEffect(focusedIdx) {
        if (focusedIdx < 0) return@LaunchedEffect
        val targetCat = LibraryCategory.entries[focusedIdx]
        if (targetCat == selectedCat) return@LaunchedEffect
        kotlinx.coroutines.delay(100L)
        selectedCat = targetCat
    }

    val rowBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() } // idx -> (yPx, heightPx)
    val density = LocalDensity.current
    val targetBounds = rowBounds[pillTargetIdx] ?: (0f to 0f)
    val hasBounds = targetBounds.second > 1f

    // Deferred spring reads in graphicsLayer -> ZERO per-frame sidebar recomposition!
    val pillY = animateFloatAsState(
        targetValue = targetBounds.first,
        animationSpec = animStyle.focusFloatSpec(),
        label = "libPillY",
    )
    val pillScale = animateFloatAsState(
        targetValue = if (sidebarFocused) 1.03f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "libPillScale",
    )
    val pillShadowAlpha = animateFloatAsState(
        targetValue = if (sidebarFocused) 0.58f else 0f,
        animationSpec = androidx.compose.animation.core.tween(180, easing = AppleSprings.ScreenEase),
        label = "libPillShadow",
    )
    val pillBg by androidx.compose.animation.animateColorAsState(
        targetValue = if (sidebarFocused) Color.White else Color.White.copy(alpha = 0.14f),
        animationSpec = androidx.compose.animation.core.tween(160, easing = AppleSprings.ScreenEase),
        label = "libPillBg",
    )
    val slideOffsetPx = with(density) { 14f.toDp().roundToPx() }

    val isSignedIn = state.googleOAuth.isSignedIn || state.ytAuth.isConfigured
    val allItems = remember(state.personalShelves, state.ytHomeShelves, state.ytMusicFeatured) {
        (state.personalShelves.flatMap { it.items } + state.ytHomeShelves.flatMap { it.items })
            .distinctBy { it.id }
    }
    val albumItems = remember(allItems) { allItems.filter { it.kind == MusicKind.ALBUM }.ifEmpty { allItems.take(12) } }
    val playlistItems = remember(allItems) { allItems.filter { it.kind == MusicKind.PLAYLIST }.ifEmpty { allItems.take(8) } }
    val artistItems = remember(allItems) { allItems.filter { it.kind == MusicKind.ARTIST }.ifEmpty { allItems.take(8) } }
    val videoItems = remember(state.ytExploreShelves, state.ytMusicFeatured) {
        val expVids = state.ytExploreShelves
            .filter { it.title.contains("video", ignoreCase = true) }
            .flatMap { it.items }
        expVids.ifEmpty {
            state.ytMusicFeatured.map {
                MusicItem(id = it.id, title = it.title, subtitle = it.artist, artworkUrl = it.artworkUrl, kind = MusicKind.SONG, videoId = it.metaId)
            }
        }
    }

    val itemsForCategory: (LibraryCategory) -> List<MusicItem> = { cat ->
        when (cat) {
            LibraryCategory.RECENTLY_ADDED -> allItems.take(20)
            LibraryCategory.PINS -> (state.liked.map {
                MusicItem(id = it.id, title = it.title, subtitle = it.artist, artworkUrl = it.artworkUrl, kind = MusicKind.SONG, videoId = it.metaId)
            } + allItems.take(8)).distinctBy { it.id }
            LibraryCategory.ARTISTS -> artistItems
            LibraryCategory.ALBUMS -> albumItems
            LibraryCategory.SONGS -> (state.liked + state.ytMusicFeatured).distinctBy { it.id }.map {
                MusicItem(id = it.id, title = it.title, subtitle = it.artist, artworkUrl = it.artworkUrl, kind = MusicKind.SONG, videoId = it.metaId)
            }
            LibraryCategory.PLAYLISTS -> playlistItems
            LibraryCategory.MUSIC_VIDEOS -> videoItems
        }
    }

    val subMetaForCategory: (LibraryCategory, Int) -> String = { cat, count ->
        when (cat) {
            LibraryCategory.RECENTLY_ADDED -> "${albumItems.size} Albums • ${playlistItems.size} Playlists"
            LibraryCategory.PINS -> "${state.liked.size} Pinned Tracks"
            LibraryCategory.ARTISTS -> "${artistItems.size} Artists"
            LibraryCategory.ALBUMS -> "${albumItems.size} Albums"
            LibraryCategory.SONGS -> "$count Songs"
            LibraryCategory.PLAYLISTS -> "${playlistItems.size} Playlists"
            LibraryCategory.MUSIC_VIDEOS -> "$count Videos"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 40.dp, end = 30.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Left Fixed Vertical Sidebar (width 192.dp, clean sliding white focus pill — zero glossy reflection!)
        Column(modifier = Modifier.width(192.dp).fillMaxHeight()) {
            Text(
                text = "LIBRARY",
                color = PulseColors.TextMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(start = 12.dp, bottom = 10.dp),
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                // Single shared sliding vertical pill (solid white when focused, soft matte when active-unfocused)
                if (hasBounds) {
                    val pillHdp = with(density) { targetBounds.second.toDp() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(pillHdp)
                            .graphicsLayer {
                                translationY = pillY.value
                                val s = pillScale.value
                                scaleX = s
                                scaleY = s
                            }
                            .softDropShadow(
                                color = Color.Black,
                                cornerRadius = 12.dp,
                                blurRadius = 12.dp,
                                offsetY = 4.dp,
                                alphaProvider = { pillShadowAlpha.value },
                            )
                            .background(pillBg, RoundedCornerShape(12.dp)),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LibraryCategory.entries.forEachIndexed { idx, cat ->
                        val isRowFocused = sidebarFocused && idx == focusedIdx
                        val isRowActive = !sidebarFocused && idx == activeIdx
                        val interaction = remember { MutableInteractionSource() }
                        val iconTint by androidx.compose.animation.animateColorAsState(
                            targetValue = when {
                                isRowFocused -> Color(0xFF0B0B0E)
                                isRowActive -> Color.White
                                else -> Color.White.copy(alpha = 0.56f)
                            },
                            animationSpec = androidx.compose.animation.core.tween(150, easing = AppleSprings.ScreenEase),
                            label = "libIconTint",
                        )
                        val textTint by androidx.compose.animation.animateColorAsState(
                            targetValue = when {
                                isRowFocused -> Color(0xFF0B0B0E)
                                isRowActive -> Color.White
                                else -> Color.White.copy(alpha = 0.68f)
                            },
                            animationSpec = androidx.compose.animation.core.tween(150, easing = AppleSprings.ScreenEase),
                            label = "libTextTint",
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .focusRequester(sidebarFocusRequesters[idx])
                                .then(if (idx == 0 && entryFocusRequester != null) Modifier.focusRequester(entryFocusRequester) else Modifier)
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    when (ev.key) {
                                        Key.DirectionUp -> {
                                            if (idx == 0) {
                                                onMoveUpToDock()
                                                true
                                            } else false
                                        }
                                        Key.DirectionRight -> {
                                            selectedCat = cat
                                            runCatching { firstGridFocus.requestFocus() }
                                            true
                                        }
                                        else -> false
                                    }
                                }
                                .onGloballyPositioned { coords ->
                                    rowBounds[idx] = coords.positionInParent().y to coords.size.height.toFloat()
                                }
                                .onFocusChanged { fs ->
                                    if (fs.isFocused) focusedIdx = idx else if (focusedIdx == idx) focusedIdx = -1
                                }
                                .clickable(interactionSource = interaction, indication = null) { selectedCat = cat }
                                .padding(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = cat.label,
                                color = textTint,
                                fontSize = 13.sp,
                                fontWeight = if (isRowFocused || isRowActive) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (!isSignedIn) {
                Spacer(Modifier.height(18.dp))
                TvActionButton("Sign in to sync", onClick = onOpenSignIn, filled = true, accent = PulseColors.Accent)
            }
        }

        // Right Content Area: Smooth AnimatedContent directional crossfade + unclipped 4-col grid!
        androidx.compose.animation.AnimatedContent(
            targetState = selectedCat,
            transitionSpec = {
                val fromIdx = LibraryCategory.entries.indexOf(initialState)
                val toIdx = LibraryCategory.entries.indexOf(targetState)
                val dir = if (toIdx >= fromIdx) 1 else -1
                val intSpec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(
                    durationMillis = 210,
                    easing = AppleSprings.ScreenEase,
                )
                val floatSpec = androidx.compose.animation.core.tween<Float>(
                    durationMillis = 190,
                    easing = AppleSprings.ScreenEase,
                )
                (androidx.compose.animation.fadeIn(floatSpec) +
                    androidx.compose.animation.slideInVertically(intSpec) { dir * slideOffsetPx }) togetherWith
                    (androidx.compose.animation.fadeOut(floatSpec) +
                        androidx.compose.animation.slideOutVertically(intSpec) { -dir * slideOffsetPx })
            },
            label = "libraryCategoryTransition",
            modifier = Modifier.weight(1f).fillMaxSize(),
        ) { cat ->
            val catItems = itemsForCategory(cat)
            val subMeta = subMetaForCategory(cat, catItems.size)
            val isVideoCat = cat == LibraryCategory.MUSIC_VIDEOS
            val cols = if (isVideoCat) 3 else 4
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Horizontal & top padding prevents col-0 / col-last card scale & black shadow clipping!
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 52.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "lib_hdr_${cat.name}") {
                    Column {
                        Text(
                            text = cat.label,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subMeta,
                            color = PulseColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }

                if (catItems.isEmpty()) {
                    item(key = "lib_empty_${cat.name}") {
                        Text(
                            text = if (!isSignedIn) "Sign in with Google in Settings → Account to sync your personal library."
                            else "No items in ${cat.label} yet.",
                            color = PulseColors.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                } else {
                    val rows = catItems.chunked(cols)
                    items(
                        count = rows.size,
                        key = { "lib_r_${cat.name}_$it" },
                        contentType = { if (isVideoCat) "lib_vid_row" else "lib_grid_row" },
                    ) { rIdx ->
                        val row = rows[rIdx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .onPreviewKeyEvent { ev ->
                                    if (rIdx == 0 && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                                        onMoveUpToDock()
                                        true
                                    } else false
                                },
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            row.forEachIndexed { cIdx, item ->
                                Box(modifier = Modifier.weight(1f)) {
                                    MusicItemCard(
                                        item = item,
                                        onClick = { onOpenMusicItem(item, catItems) },
                                        onFocused = { onCardFocused(item.artworkUrl) },
                                        itemFocusRequester = if (rIdx == 0 && cIdx == 0 && cat == selectedCat) firstGridFocus else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onPreviewKeyEvent { ev ->
                                                if (cIdx == 0 && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                    runCatching { sidebarFocusRequesters[activeIdx].requestFocus() }
                                                    true
                                                } else false
                                            },
                                        width = if (isVideoCat) 198.dp else 150.dp,
                                        cornerRadius = 11.dp,
                                        showBadge = false,
                                        aspectRatio = if (isVideoCat) 16f / 9f else 1f,
                                    )
                                }
                            }
                            repeat(cols - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------
// REPOSITORIES (OPEN-SOURCE LOSSLESS SOURCES) SCREEN
// ------------------------------------------------------------
@Composable
fun ReposScreen(
    state: UiState,
    onAddRepo: (MusicRepo) -> Unit,
    onToggleRepo: (String) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onTestRepo: (MusicRepo) -> Unit,
    onTogglePhoneServer: () -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp, start = 44.dp, end = 44.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "repos_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lossless Repositories", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Connect Subsonic / Navidrome, Jellyfin, or JSON addon manifests for direct FLAC playback.",
                        color = PulseColors.TextSecondary,
                        fontSize = 13.5.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton(
                        label = if (state.phoneServerRunning) "Stop Phone Setup" else "Add from Phone",
                        onClick = onTogglePhoneServer,
                        accent = PulseColors.Blue,
                        filled = state.phoneServerRunning,
                    )
                    TvActionButton("+  Add Repo", onClick = { showAddDialog = true }, filled = true)
                }
            }
        }

        if (state.phoneServerRunning && state.phoneServerUrl.isNotBlank()) {
            item(key = "phone_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PulseColors.Blue.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        .border(1.dp, PulseColors.Blue.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, null, tint = PulseColors.Blue, modifier = Modifier.size(32.dp))
                    Column {
                        Text("Phone Setup Active", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Open ${state.phoneServerUrl} on your phone (same Wi-Fi) to paste repo URLs, tokens, or FLAC streams.",
                            color = PulseColors.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        if (state.repos.isEmpty()) {
            item(key = "repos_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PulseColors.SurfaceGlass, RoundedCornerShape(18.dp))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Storage, null, tint = PulseColors.Mint, modifier = Modifier.size(28.dp))
                    Text("No custom repositories connected", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "• JSON Addon Manifest: GET /manifest.json, GET /search?q=..., optional GET /tracks/{id}/stream\n" +
                            "• Subsonic / OpenSubsonic / Navidrome: direct lossless FLAC streaming\n" +
                            "• Jellyfin: direct lossless audio library streaming\n" +
                            "• Piped / Invidious: direct YouTube Music audio stream resolution",
                        color = PulseColors.TextSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 22.sp,
                    )
                }
            }
        } else {
            items(state.repos, key = { it.id }) { repo ->
                val test = state.repoTestResults[repo.id]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PulseColors.SurfaceGlass, RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(repo.name, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                            BadgePill(repo.type.label, PulseColors.Blue, scrim = Color(0x99000000))
                            BadgePill(if (repo.enabled) "ON" else "OFF", if (repo.enabled) PulseColors.Mint else PulseColors.TextMuted, scrim = Color(0x99000000))
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(repo.baseUrl, color = PulseColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (test != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(test.message, color = if (test.ok) PulseColors.Mint else PulseColors.AccentSoft, fontSize = 12.sp)
                        }
                    }
                    TvActionButton("Test", onClick = { onTestRepo(repo) })
                    TvActionButton(if (repo.enabled) "Disable" else "Enable", onClick = { onToggleRepo(repo.id) })
                    TvActionButton("Remove", onClick = { onRemoveRepo(repo.id) }, accent = PulseColors.Accent)
                }
            }
        }
    }

    if (showAddDialog) {
        AddRepoDialog(
            onDismiss = { showAddDialog = false },
            onAdd = {
                onAddRepo(it)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddRepoDialog(
    onDismiss: () -> Unit,
    onAdd: (MusicRepo) -> Unit,
) {
    var selectedType by remember { mutableStateOf(RepoType.JSON_ADDON) }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .width(640.dp)
                .background(Color(0xFF171921), RoundedCornerShape(22.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Add Lossless Repository", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RepoType.entries.forEach { t ->
                    TvActionButton(
                        label = t.label.substringBefore(' '),
                        onClick = { selectedType = t },
                        filled = selectedType == t,
                        accent = PulseColors.Accent,
                    )
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, colors = fieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text(selectedType.hint) }, singleLine = true, colors = fieldColors(), modifier = Modifier.fillMaxWidth())
            if (selectedType == RepoType.SUBSONIC) {
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true, colors = fieldColors(), modifier = Modifier.fillMaxWidth())
            }
            OutlinedTextField(value = secret, onValueChange = { secret = it }, label = { Text("Password / API Key / Token (optional)") }, singleLine = true, colors = fieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                TvActionButton("Cancel", onClick = onDismiss)
                TvActionButton("Save", onClick = {
                    val clean = url.trim()
                    if (clean.startsWith("http://") || clean.startsWith("https://")) {
                        onAdd(
                            MusicRepo(
                                id = UUID.randomUUID().toString().take(8),
                                name = name.trim().ifBlank { selectedType.label },
                                type = selectedType,
                                baseUrl = clean,
                                username = username.trim(),
                                secret = secret.trim(),
                                enabled = true,
                                lossless = true,
                            )
                        )
                    }
                }, filled = true)
            }
        }
    }
}

// ------------------------------------------------------------
// APPLE TV (tvOS) SPLIT-PANE SETTINGS SCREEN
// - Left half (45%): Large centered monochrome icon updating per focused row
// - Right half (55%): Scrollable translucent dark pills grouped under uppercase headers
//   (GENERAL, PLAYBACK, PRIVACY, ABOUT) with crisp white focus inversion & scale(1.03)
// ------------------------------------------------------------
private data class SettingsPreviewMeta(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
)

@Composable
fun SettingsScreen(
    state: UiState,
    onSignInGoogle: () -> Unit,
    onOpenWebLogin: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onClearTaste: () -> Unit,
    onAddRepo: (MusicRepo) -> Unit,
    onToggleRepo: (String) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onTestRepo: (MusicRepo) -> Unit,
    onTogglePhoneServer: () -> Unit,
    onClearCache: () -> Unit,
    onReloadHome: () -> Unit,
    onToggleAutoplay: () -> Unit = {},
    onSetFocusAnimStyle: (FocusAnimStyle) -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    entryFocusRequester: FocusRequester? = null,
    onMoveUpToDock: () -> Unit = {},
) {
    var showAddRepoDialog by remember { mutableStateOf(false) }
    var reposExpanded by remember { mutableStateOf(false) }
    var animExpanded by remember { mutableStateOf(false) }

    val rt = Runtime.getRuntime()
    val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024f * 1024f)
    val maxMb = rt.maxMemory() / (1024f * 1024f)
    val signedIn = state.googleOAuth.isSignedIn || state.ytAuth.isConfigured

    var preview by remember {
        mutableStateOf(
            SettingsPreviewMeta(
                icon = Icons.Rounded.Tune,
                title = "Settings",
                subtitle = "SoundWave TV · Apple Music tvOS",
            )
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 44.dp, end = 44.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // LEFT HALF (45% width): Large centered monochrome icon updating per focused row
        Column(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = preview,
                transitionSpec = {
                    androidx.compose.animation.ContentTransform(
                        targetContentEnter = androidx.compose.animation.fadeIn(
                            androidx.compose.animation.core.tween(240, easing = AppleSprings.ScreenEase)
                        ) + androidx.compose.animation.scaleIn(
                            initialScale = 0.90f,
                            animationSpec = androidx.compose.animation.core.tween(260, easing = AppleSprings.ScreenEase),
                        ),
                        initialContentExit = androidx.compose.animation.fadeOut(
                            androidx.compose.animation.core.tween(140)
                        ),
                    )
                },
                label = "settingsHeroIcon",
            ) { meta ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .softDropShadow(
                                color = Color.Black,
                                alpha = 0.72f,
                                cornerRadius = 82.dp,
                                blurRadius = 24.dp,
                                offsetY = 10.dp,
                            )
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x20FFFFFF), Color(0x0DFFFFFF)),
                                ),
                                androidx.compose.foundation.shape.CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (meta.icon == Icons.Rounded.Tune) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_settings_gear),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(92.dp),
                            )
                        } else {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(84.dp),
                            )
                        }
                    }
                    Text(
                        text = meta.title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = meta.subtitle,
                        color = PulseColors.TextSecondary,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(260.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // RIGHT HALF (55% width): Scrollable translucent dark rounded pills under uppercase headers
        LazyColumn(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
                .graphicsLayer { clip = false },
            contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp, start = 10.dp, end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            item(key = "hdr_general") {
                TvSettingsSectionHeader("GENERAL")
            }
            item(key = "s_account") {
                TvSettingsPillRow(
                    title = "Google Account",
                    value = if (signedIn) state.ytAuth.accountLabel.ifBlank { "Connected" } else "Guest Mode",
                    modifier = Modifier
                        .then(if (entryFocusRequester != null) Modifier.focusRequester(entryFocusRequester) else Modifier)
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                                onMoveUpToDock()
                                true
                            } else false
                        },
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.AccountCircle,
                            "Google Account",
                            if (signedIn) "YouTube Music session active — library synced." else "Sign in optionally to sync personal playlists & likes.",
                        )
                    },
                    onClick = onSignInGoogle,
                )
            }
            item(key = "s_web") {
                TvSettingsPillRow(
                    title = "YouTube Music Web Login",
                    value = "Launch",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.Language,
                            "Web Login",
                            "Standard Android WebView login — destroyed cleanly on exit.",
                        )
                    },
                    onClick = onOpenWebLogin,
                )
            }
            item(key = "s_phone") {
                TvSettingsPillRow(
                    title = "Phone Setup Server",
                    value = if (state.phoneServerRunning) "On" else "Off",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.PhoneAndroid,
                            "Phone Setup",
                            if (state.phoneServerRunning && state.phoneServerUrl.isNotBlank()) state.phoneServerUrl
                            else "Send playlists, cookies, or OAuth setup from your phone.",
                        )
                    },
                    onClick = onTogglePhoneServer,
                )
            }
            item(key = "s_repos") {
                TvSettingsPillRow(
                    title = "Audio Repositories",
                    value = if (state.repos.isEmpty()) "None" else "${state.repos.size} Active",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.Storage,
                            "Audio Overrides",
                            "Optional Piped, Invidious, Subsonic, Jellyfin, or JSON addon overrides.",
                        )
                    },
                    onClick = { reposExpanded = !reposExpanded },
                )
            }
            if (reposExpanded) {
                item(key = "s_repos_panel") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x16FFFFFF), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvActionButton("+  Add Repo", onClick = { showAddRepoDialog = true }, filled = true)
                            TvActionButton(
                                label = if (state.phoneServerRunning) "Stop Phone" else "Add via Phone",
                                onClick = onTogglePhoneServer,
                                accent = PulseColors.Blue,
                                filled = state.phoneServerRunning,
                            )
                        }
                        if (state.repos.isEmpty()) {
                            Text(
                                "No external repositories configured. YouTube Music plays automatically by default.",
                                color = PulseColors.TextSecondary,
                                fontSize = 11.5.sp,
                            )
                        } else {
                            state.repos.forEach { repo ->
                                val test = state.repoTestResults[repo.id]
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0x14FFFFFF), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(repo.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        BadgePill(if (repo.enabled) "ON" else "OFF", if (repo.enabled) PulseColors.Mint else PulseColors.TextMuted)
                                    }
                                    if (test != null) {
                                        Text(test.message, color = if (test.ok) PulseColors.Mint else PulseColors.AccentSoft, fontSize = 11.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TvActionButton("Test", onClick = { onTestRepo(repo) })
                                        TvActionButton(if (repo.enabled) "Disable" else "Enable", onClick = { onToggleRepo(repo.id) })
                                        TvActionButton("Remove", onClick = { onRemoveRepo(repo.id) }, accent = PulseColors.Accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item(key = "s_reload") {
                TvSettingsPillRow(
                    title = "Reload Home Feed",
                    value = "Refresh",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.Refresh,
                            "Home Feed",
                            "Refresh YouTube Music Home, Explore, and personalized shelves.",
                        )
                    },
                    onClick = onReloadHome,
                )
            }

            item(key = "hdr_playback") {
                Spacer(Modifier.height(10.dp))
                TvSettingsSectionHeader("PLAYBACK")
            }
            item(key = "s_provider") {
                TvSettingsPillRow(
                    title = "Default Source",
                    value = "YouTube Music",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.GraphicEq,
                            "Default Source",
                            "Unauthenticated YouTube Music built in with background playback.",
                        )
                    },
                    onClick = onReloadHome,
                )
            }
            item(key = "s_autoplay") {
                TvSettingsPillRow(
                    title = "Autoplay Queue",
                    value = if (state.autoplayEnabled) "On" else "Off",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.PlayArrow,
                            "Autoplay",
                            "Automatically continue to the next track when a song finishes.",
                        )
                    },
                    onClick = onToggleAutoplay,
                )
            }

            item(key = "hdr_appearance") {
                Spacer(Modifier.height(10.dp))
                TvSettingsSectionHeader("APPEARANCE")
            }
            item(key = "s_appearance") {
                TvSettingsPillRow(
                    title = "Appearance",
                    value = state.appAppearance.label,
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.Palette,
                            state.appAppearance.label,
                            state.appAppearance.description,
                        )
                    },
                    onClick = onOpenAppearance,
                )
            }
            item(key = "s_focus_anim") {
                TvSettingsPillRow(
                    title = "Focus Animation",
                    value = state.focusAnimStyle.label,
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.Tune,
                            state.focusAnimStyle.label,
                            state.focusAnimStyle.description,
                        )
                    },
                    onClick = { animExpanded = !animExpanded },
                )
            }
            if (animExpanded) {
                item(key = "s_focus_anim_picker") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                    ) {
                        FocusAnimStyle.entries.forEach { preset ->
                            val selected = preset == state.focusAnimStyle
                            TvFocusable(
                                onClick = {
                                    onSetFocusAnimStyle(preset)
                                    preview = SettingsPreviewMeta(
                                        Icons.Rounded.Tune,
                                        preset.label,
                                        preset.description,
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                containerColor = if (selected) Color.White.copy(alpha = 0.24f) else Color(0x16FFFFFF),
                                focusedColor = Color.White,
                                focusedBorderColor = Color.Transparent,
                                idleBorderColor = Color.Transparent,
                                scaleOnFocus = 1.05f,
                                liftOnFocus = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                onFocused = {
                                    preview = SettingsPreviewMeta(
                                        Icons.Rounded.Tune,
                                        preset.label,
                                        preset.description,
                                    )
                                },
                            ) { focused ->
                                Text(
                                    text = preset.label.substringBefore(" "),
                                    color = if (focused) Color(0xFF101014) else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "hdr_privacy") {
                Spacer(Modifier.height(10.dp))
                TvSettingsSectionHeader("PRIVACY")
            }
            item(key = "s_cache") {
                TvSettingsPillRow(
                    title = "Clear Image & Lyrics Cache",
                    value = "${"%.1f".format(FastImageCache.cacheSizeMb())} MB",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.CleaningServices,
                            "Clear Cache",
                            "Frees cached RGB_565 album art, API responses, and LRCLIB lyrics.",
                        )
                    },
                    onClick = onClearCache,
                )
            }
            if (state.taste.isConfigured) {
                item(key = "s_taste") {
                    TvSettingsPillRow(
                        title = "Clear Imported Lists",
                        value = "Reset",
                        onFocused = {
                            preview = SettingsPreviewMeta(
                                Icons.Rounded.CleaningServices,
                                "Imported Lists",
                                "Removes imported playlists and favorite artist seeds from TV.",
                            )
                        },
                        onClick = onClearTaste,
                    )
                }
            }
            if (signedIn) {
                item(key = "s_signout") {
                    TvSettingsPillRow(
                        title = "Sign Out",
                        value = "Google",
                        onFocused = {
                            preview = SettingsPreviewMeta(
                                Icons.Rounded.AccountCircle,
                                "Sign Out",
                                "Disconnect your Google account and continue in Guest Mode.",
                            )
                        },
                        onClick = onSignOutGoogle,
                    )
                }
            }

            item(key = "hdr_about") {
                Spacer(Modifier.height(10.dp))
                TvSettingsSectionHeader("ABOUT")
            }
            item(key = "s_mem") {
                TvSettingsPillRow(
                    title = "Memory Usage",
                    value = "${"%.0f".format(usedMb)} / ${"%.0f".format(maxMb)} MB",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.Memory,
                            "Diagnostics",
                            "Hardware Compose · Cached GPU Shadows · Zero idle WebViews.",
                        )
                    },
                    onClick = {},
                )
            }
            item(key = "s_ver") {
                TvSettingsPillRow(
                    title = "Version",
                    value = "SoundWave TV 1.0",
                    onFocused = {
                        preview = SettingsPreviewMeta(
                            Icons.Rounded.Tune,
                            "SoundWave TV",
                            "Built for Android TV / Google TV · Background Audio + LRCLIB Lyrics.",
                        )
                    },
                    onClick = {},
                )
            }
        }
    }

    if (showAddRepoDialog) {
        AddRepoDialog(
            onDismiss = { showAddRepoDialog = false },
            onAdd = {
                onAddRepo(it)
                showAddRepoDialog = false
            },
        )
    }
}

@Composable
private fun TvSettingsSectionHeader(text: String) {
    Text(
        text = text,
        color = PulseColors.TextMuted,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 14.dp, bottom = 2.dp, top = 4.dp),
    )
}

/**
 * Exact tvOS-style full-screen centered Appearance picker modal:
 * - Translucent dark overlay dimming Settings behind it
 * - Centered bold white "Appearance" heading
 * - 3 stacked rounded pills: Artwork / Midnight / Pure Black
 * - Right-aligned checkmark on active theme; solid white pill + dark text on D-pad focus
 */
@Composable
fun AppearancePickerOverlay(
    current: AppAppearance,
    onSelect: (AppAppearance) -> Unit,
    onDismiss: () -> Unit,
) {
    val requesters = remember { List(AppAppearance.entries.size) { FocusRequester() } }
    val activeIdx = AppAppearance.entries.indexOf(current).coerceAtLeast(0)
    val bgInteraction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current

    androidx.activity.compose.BackHandler(onBack = onDismiss)

    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(60L)
        runCatching { requesters[activeIdx].requestFocus() }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE80E1119))
            .clickable(interactionSource = bgInteraction, indication = null, onClick = onDismiss)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.Back) {
                    onDismiss()
                    true
                } else {
                    false
                }
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .width(520.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Text(
                text = "Appearance",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            AppAppearance.entries.forEachIndexed { idx, mode ->
                val isSelected = mode == current
                var focused by remember { mutableStateOf(false) }
                val scale by animateFloatAsState(
                    targetValue = if (focused) 1.03f else 1.0f,
                    animationSpec = animStyle.focusFloatSpec(),
                    label = "appPickScale",
                )
                val pillBg by androidx.compose.animation.animateColorAsState(
                    targetValue = if (focused) Color(0xFFF2F5FA) else Color(0xB82D3442),
                    animationSpec = androidx.compose.animation.core.tween(180, easing = AppleSprings.ScreenEase),
                    label = "appPickBg",
                )
                val titleColor = if (focused) Color(0xFF11131A) else Color.White
                val descColor = if (focused) Color(0xFF454B57) else Color(0xC8FFFFFF)
                val checkTint = if (focused) Color(0xFF11131A) else Color.White

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .focusRequester(requesters[idx])
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .softDropShadow(
                            color = Color.Black,
                            cornerRadius = 14.dp,
                            blurRadius = 20.dp,
                            offsetY = 8.dp,
                            alphaProvider = { if (focused) 0.72f else 0f },
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillBg, RoundedCornerShape(14.dp))
                        .onFocusChanged { focused = it.isFocused }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                onSelect(mode)
                                onDismiss()
                            },
                        )
                        .padding(horizontal = 22.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = mode.label,
                            color = titleColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            text = mode.description,
                            color = descColor,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = checkTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvSettingsPillRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.03f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "sPillScale",
    )
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = if (focused) Color.White else Color(0x1EFFFFFF),
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 180, easing = AppleSprings.ScreenEase),
        label = "sPillBg",
    )
    val fg = if (focused) Color(0xFF101014) else Color.White
    val sub = if (focused) Color(0xFF4B4E57) else PulseColors.TextSecondary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .softDropShadow(
                color = Color.Black,
                cornerRadius = 14.dp,
                blurRadius = 14.dp,
                offsetY = 6.dp,
                alphaProvider = { if (focused) 0.72f else 0f },
            )
            .clip(RoundedCornerShape(14.dp))
            .background(bg, RoundedCornerShape(14.dp))
            .onFocusChanged { fs ->
                focused = fs.isFocused
                if (fs.isFocused) onFocused()
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp),
    ) {
        Text(
            text = title,
            color = fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (value.isNotBlank()) {
                Text(
                    text = value,
                    color = sub,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = sub,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsChip(label: String, dotColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .background(Color(0x18FFFFFF), RoundedCornerShape(percent = 50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Box(modifier = Modifier.size(7.dp).background(dotColor, RoundedCornerShape(percent = 50)))
        Text(label, color = Color.White.copy(alpha = 0.88f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    trailing: String,
    accent: Color,
    onClick: () -> Unit,
) {
    TvFocusable(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        containerColor = Color(0x16FFFFFF),
        focusedColor = Color(0x2EFFFFFF),
        focusedBorderColor = Color.Transparent,
        idleBorderColor = Color.Transparent,
        scaleOnFocus = 1.02f,
        liftOnFocus = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) { focused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(accent.copy(alpha = if (focused) 0.30f else 0.18f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = if (focused) Color.White else accent, modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = PulseColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(trailing, color = if (focused) Color.White else PulseColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Icon(Icons.Rounded.ChevronRight, null, tint = if (focused) Color.White else PulseColors.TextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(Color(0x16FFFFFF), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(label, color = PulseColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(value, color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(caption, color = PulseColors.TextSecondary, fontSize = 10.5.sp, maxLines = 1)
    }
}

/**
 * Official BitChord-style "Who's listening?" Profile Picker + QR Code Phone Auth Server dialog.
 * - Matches Photo 1 aesthetic (red waveform badge, bold title, crisp white focused vinyl card).
 * - Displays a live scannable QR code for http://<tv-ip>:8090 (zero-dep pure-Kotlin QR encoder!).
 * - Also hosts the official google.com/device OAuth code flow when configured.
 */
@Composable
fun YtConnectDialog(
    state: UiState,
    onRetryCode: () -> Unit,
    onOpenWebLogin: () -> Unit,
    onOpenDeviceBrowser: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isSignedIn = state.googleOAuth.isSignedIn || state.ytAuth.isConfigured
    // Show Device Code directly (with Open Browser) when already configured; QR setup otherwise
    var showQr by remember { mutableStateOf(!state.googleOAuth.hasClient && !isSignedIn) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .width(660.dp)
                .background(Color(0xFF14161D), RoundedCornerShape(24.dp))
                .padding(horizontal = 30.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Redesigned PulseCord brand badge
            Image(
                painter = painterResource(id = R.drawable.pulsecord_logo),
                contentDescription = "SoundWave",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .softDropShadow(
                        color = Color.Black,
                        alpha = 0.65f,
                        cornerRadius = 12.dp,
                        blurRadius = 14.dp,
                        offsetY = 5.dp,
                    ),
            )

            if (state.googleOAuth.hasClient && !isSignedIn && !showQr) {
                Text("Sign in with Google", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Open ${state.deviceSignInUrl.ifBlank { "https://www.google.com/device" }} on your phone and enter:",
                    color = PulseColors.TextSecondary,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .background(Color(0xFF0B0C10), RoundedCornerShape(16.dp))
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.deviceUserCode.isNotBlank()) {
                        Text(
                            state.deviceUserCode,
                            color = Color.White,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                            maxLines = 1,
                        )
                    } else {
                        CircularProgressIndicator(color = PulseColors.Mint, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                    }
                }
                Text(
                    state.deviceSignInStatus.ifBlank { "Waiting for approval…" },
                    color = PulseColors.TextSecondary,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvActionButton("New Code", onClick = onRetryCode)
                    TvActionButton("Web Login", onClick = { onDismiss(); onOpenWebLogin() })
                    TvActionButton("Open Browser", onClick = onOpenDeviceBrowser)
                    TvActionButton("QR Setup", onClick = { showQr = true })
                    TvActionButton("Close", onClick = onDismiss, filled = true, accent = PulseColors.Accent)
                }
            } else if (showQr) {
                Text("Sign in with Your Phone", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Follow the steps on your phone. This TV signs in by itself.",
                    color = PulseColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    if (state.phoneServerUrl.isNotBlank()) {
                        TvQrCode(content = state.phoneServerUrl, size = 180.dp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.width(340.dp)) {
                        Text(
                            text = state.phoneServerUrl.ifBlank { "Starting setup server…" },
                            color = PulseColors.Mint,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "1. Scan the QR code (same Wi-Fi)\n" +
                                "2. Tap Open YouTube Music & copy Cookie (SAPISID)\n" +
                                "3. Paste & tap Connect TV — done!\n" +
                                "• No Google Cloud setup required",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.5.sp,
                            lineHeight = 20.sp,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton("Web Login", onClick = { onDismiss(); onOpenWebLogin() })
                    if (state.googleOAuth.hasClient && !isSignedIn) {
                        TvActionButton("Device Code", onClick = { showQr = false })
                    } else if (isSignedIn) {
                        TvActionButton("Back to Profile", onClick = { showQr = false })
                    }
                    TvActionButton("Close", onClick = onDismiss, filled = true, accent = PulseColors.Accent)
                }
            } else {
                // Iconic "Who's listening?" Profile Switcher (exact Photo 1!)
                Text("Who's listening?", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Choose a profile to switch your library, playlists and recommendations.",
                    color = PulseColors.TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    // Active signed-in profile card (white elevated vinyl card matching Photo 1!)
                    TvFocusable(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(18.dp),
                        containerColor = Color.White,
                        focusedColor = Color.White,
                        focusedBorderColor = Color.Transparent,
                        idleBorderColor = Color.Transparent,
                        scaleOnFocus = 1.06f,
                        liftOnFocus = 3.dp,
                        modifier = Modifier.width(176.dp).height(206.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .background(Color(0xFF14161D), RoundedCornerShape(percent = 50)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(Color.White, RoundedCornerShape(percent = 50)),
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = state.ytAuth.accountLabel.ifBlank { if (state.googleOAuth.isSignedIn) "Google Account" else "Guest Profile" },
                                color = Color(0xFF14161D),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isSignedIn) "Connected" else "Local Library",
                                color = Color(0xFF6B7080),
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton("Web Login", onClick = { onDismiss(); onOpenWebLogin() })
                    TvActionButton("QR Phone Setup", onClick = { showQr = true })
                    TvActionButton("Settings", onClick = { onDismiss(); onOpenSettings() })
                    if (isSignedIn) {
                        TvActionButton("Sign Out", onClick = { onSignOut(); onDismiss() }, accent = PulseColors.Accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PulseColors.TextSecondary, fontSize = 13.5.sp)
        Text(value, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = PulseColors.TextPrimary,
    focusedBorderColor = Color.Transparent,
    unfocusedBorderColor = Color.Transparent,
    focusedContainerColor = Color(0x22FFFFFF),
    unfocusedContainerColor = Color(0x14FFFFFF),
)
