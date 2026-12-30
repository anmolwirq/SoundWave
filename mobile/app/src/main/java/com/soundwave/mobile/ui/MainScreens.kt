package com.soundwave.mobile.ui

import androidx.compose.runtime.State
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soundwave.mobile.data.MusicItem
import com.soundwave.mobile.data.MusicKind
import com.soundwave.mobile.data.MusicShelf
import com.soundwave.mobile.data.Track
import com.soundwave.mobile.data.YtSearchKind
import com.soundwave.mobile.viewmodel.UiState
import kotlinx.coroutines.flow.distinctUntilChanged

/** Pure white 6-bar SoundWave mark — animates in draw phase (ZERO recompositions while playing!). */
@Composable
private fun SoundWaveBarsLogo(
    color: Color = Color.White,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val phaseState: State<Float>? = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "swWave")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1650, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "swWavePhase",
        )
    } else null

    Canvas(modifier = modifier) {
        val phase = phaseState?.value ?: 0f
        val w = size.width
        val h = size.height
        // Exact normalized bar coordinates measured from ic_launcher.png (aspect 4:3)
        val bars = listOf(
            floatArrayOf(0.000f, 0.089f, 0.393f, 0.615f),
            floatArrayOf(0.178f, 0.269f, 0.093f, 0.911f),
            floatArrayOf(0.364f, 0.453f, 0.244f, 0.759f),
            floatArrayOf(0.544f, 0.636f, 0.000f, 1.000f),
            floatArrayOf(0.731f, 0.817f, 0.333f, 0.663f),
            floatArrayOf(0.914f, 1.000f, 0.448f, 0.556f),
        )
        for (i in bars.indices) {
            val b = bars[i]
            val left = b[0] * w
            val barW = (b[1] - b[0]) * w
            val baseTop = b[2] * h
            val baseH = (b[3] - b[2]) * h
            val centerY = baseTop + baseH * 0.5f
            val waveScale = if (phaseState != null) {
                val osc = kotlin.math.sin(phase + i * 0.92f) * 0.26f +
                    kotlin.math.sin(phase * 2f + i * 1.4f) * 0.08f
                (1f + osc).coerceIn(0.45f, 1.25f)
            } else 1f
            val barH = (baseH * waveScale).coerceIn(barW * 0.95f, h)
            val top = (centerY - barH * 0.5f).coerceIn(0f, h - barH)
            val r = (barW * 0.36f).coerceAtMost(barH * 0.38f)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(r, r),
            )
        }
    }
}

/** Observes vertical scroll direction and notifies the floating chrome to expand or collapse. */
@Composable
private fun ObserveScrollCollapse(
    listState: LazyListState,
    onCollapseChanged: (Boolean) -> Unit,
) {
    LaunchedEffect(listState) {
        var lastIndex = 0
        var lastOffset = 0
        var collapsed = false
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (idx, off) ->
                if (idx == 0 && off < 40) {
                    if (collapsed) {
                        collapsed = false
                        onCollapseChanged(false)
                    }
                } else {
                    val delta = (idx - lastIndex) * 1000 + (off - lastOffset)
                    if (delta > 36 && !collapsed) {
                        collapsed = true
                        onCollapseChanged(true)
                    } else if (delta < -36 && collapsed) {
                        collapsed = false
                        onCollapseChanged(false)
                    }
                }
                lastIndex = idx
                lastOffset = off
            }
    }
}

@Composable
fun HomeScreen(
    state: UiState,
    bottomPadding: Dp,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onOpenMixDetail: (query: String, title: String, subtitle: String) -> Unit,
    onPlayMixNow: (query: String, title: String) -> Unit,
    onOpenShelfDetail: (title: String, subtitle: String, items: List<MusicItem>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSignIn: () -> Unit,
    onCollapseChrome: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    ObserveScrollCollapse(listState, onCollapseChrome)

    val chips = remember {
        listOf("Podcasts", "Romance", "Feel good", "Party", "Workout", "Focus", "Chill", "Energize")
    }
    val moodSquares = remember {
        listOf(
            Triple("Feel Good", Color(0xFFF3B815), 0),
            Triple("Relax", Color(0xFF3DA7F0), 1),
            Triple("Focus", Color(0xFF3D5AF1), 2),
            Triple("Energy", Color(0xFFEB4D4B), 3),
            Triple("Workout", Color(0xFF20BF6B), 3),
        )
    }

    val topPicks = remember(state.ytHomeShelves, state.personalShelves) {
        val personal = state.personalShelves.firstOrNull()?.items.orEmpty()
        val yt = state.ytHomeShelves.flatMap { it.items }.filter { it.artworkUrl.isNotBlank() }
        (personal.take(2) + yt).distinctBy { it.id }.take(6)
    }

    // Build Recents 4-row column tracks (liked + recent YT featured + Audius)
    val recentTracks = remember(state.liked, state.ytMusicFeatured, state.audiusTrending) {
        (state.liked + state.ytMusicFeatured + state.audiusTrending)
            .distinctBy { it.id }
            .take(12)
    }

    val isSignedIn = state.googleOAuth.isSignedIn || state.ytAuth.isConfigured

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(26.dp),
        modifier = Modifier.fillMaxSize().background(PulseColors.Background),
    ) {
        // Brand Logo + REPLAY '26 pill + Top-Right Circular Glass Button + Mood Chips
        item(key = "home_header") {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
                ) {
                    // Pure white 6-bar SoundWave mark — animates live while music is playing!
                    SoundWaveBarsLogo(
                        color = Color.White,
                        isPlaying = state.isPlaying,
                        modifier = Modifier.size(width = 32.dp, height = 24.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF5A1620))
                            .border(0.6.dp, PulseColors.Accent.copy(alpha = 0.55f), CircleShape)
                            .springClickable(haptic = true) {
                                onPlayMixNow("Top hits 2026 replay mix", "Replay '26")
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "REPLAY '26",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                            )
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TopCircleGlassButton(onClick = onOpenSettings)
                }

                // Mood / Filter Pills row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(chips) { chip ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PulseColors.ChipFill)
                                .border(0.6.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .springClickable(haptic = true) {
                                    onOpenMixDetail("$chip music playlist", chip, "Mood · Station")
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = chip,
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        if (state.isLoadingHome && topPicks.isEmpty() && recentTracks.isEmpty()) {
            item(key = "home_loading") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                ) {
                    CircularProgressIndicator(
                        color = PulseColors.Accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }

        // Tall Portrait "Top Picks for You"
        if (topPicks.isNotEmpty()) {
            item(key = "top_picks") {
                val gradients = remember {
                    listOf(
                        listOf(Color(0xFF425A70), Color(0xFF1F2B38)),
                        listOf(Color(0xFFFF4E7A), Color(0xFFFF9A44)),
                        listOf(Color(0xFF5D26C1), Color(0xFFA17FE0)),
                        listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Top Picks for You")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(topPicks, key = { _, it -> "tp_${it.id}" }) { idx, item ->
                            TopPickPortraitCard(
                                eyebrow = when (item.kind) {
                                    MusicKind.ALBUM -> "Featured Album"
                                    MusicKind.PLAYLIST -> "Made for You"
                                    MusicKind.ARTIST -> "Spotlight Artist"
                                    MusicKind.SONG -> "New for You"
                                },
                                title = item.title,
                                subtitle = item.subtitle,
                                artworkUrl = item.artworkUrl,
                                fallbackGradient = gradients[idx % gradients.size],
                                onClick = { onOpenMusicItem(item, topPicks) },
                            )
                        }
                    }
                }
            }
        }

        // Recents — 4-row horizontal song columns matching reference screenshot #11!
        if (recentTracks.isNotEmpty()) {
            item(key = "recents_cols") {
                TrackColumnsShelf(
                    title = "Recents",
                    tracks = recentTracks,
                    currentTrackId = state.currentTrack?.id,
                    isPlaying = state.isPlaying,
                    onPlayTrack = onPlayTrack,
                    onToggleLike = onToggleLike,
                )
            }
        }

        // Personal shelves (when Google OAuth / imported playlists active)
        itemsIndexed(state.personalShelves, key = { idx, s -> "hp_${idx}_${s.title}" }) { _, shelf ->
            SmartMusicShelf(
                shelf = shelf,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                onOpenMusicItem = onOpenMusicItem,
                onOpenShelfDetail = onOpenShelfDetail,
            )
        }

        // Dynamic YT Home Shelves — smartly rendered as 4-row columns, wide video cards, or square media cards
        itemsIndexed(state.ytHomeShelves, key = { idx, s -> "hy_${idx}_${s.title}" }) { _, shelf ->
            SmartMusicShelf(
                shelf = shelf,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                onOpenMusicItem = onOpenMusicItem,
                onOpenShelfDetail = onOpenShelfDetail,
            )
        }

        // "Find Your Mood >" vibrant flat-color square cards (matching reference screenshot #8!)
        item(key = "find_mood") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Find Your Mood",
                    showChevron = true,
                    onAction = { onOpenMixDetail("mood chill hits", "Mood Mixes", "Curated playlists") },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(moodSquares, key = { "ms_${it.first}" }) { (label, color, iconType) ->
                        MoodColorSquareCard(
                            label = label,
                            bgColor = color,
                            iconType = iconType,
                            onClick = { onOpenMixDetail("$label music mix", label, "SoundWave Mood") },
                        )
                    }
                }
            }
        }

        // Audius Trending — 4-row horizontal song columns
        if (state.audiusTrending.isNotEmpty()) {
            item(key = "home_trending") {
                TrackColumnsShelf(
                    title = "Trending",
                    tracks = state.audiusTrending,
                    currentTrackId = state.currentTrack?.id,
                    isPlaying = state.isPlaying,
                    onPlayTrack = onPlayTrack,
                    onToggleLike = onToggleLike,
                )
            }
        }

        // Archive FLAC square shelf
        if (state.archiveFeatured.isNotEmpty()) {
            item(key = "home_archive") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Albums & singles")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.archiveFeatured.take(12), key = { "ha_${it.id}" }) { track ->
                            SquareMediaCard(
                                title = track.title,
                                subtitle = track.artist,
                                artworkUrl = track.artworkUrl,
                                badge = if (track.formatBadge.contains("FLAC", true)) "FLAC" else "",
                                onClick = { onPlayTrack(track, state.archiveFeatured) },
                            )
                        }
                    }
                }
            }
        }

        // Compact Sign-In prompt at bottom if guest
        if (!isSignedIn) {
            item(key = "home_signin_card") {
                GlassContainer(
                    shape = RoundedCornerShape(16.dp),
                    fill = Color(0xFF14141B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .springClickable(onClick = onOpenSignIn),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(Icons.Rounded.AccountCircle, null, tint = PulseColors.AccentSoft, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sync YouTube Music", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("Sign in to unlock your personal mixes & library", color = PulseColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExploreScreen(
    state: UiState,
    bottomPadding: Dp,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayMixNow: (query: String, title: String) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onOpenMixDetail: (query: String, title: String, subtitle: String) -> Unit,
    onOpenShelfDetail: (title: String, subtitle: String, items: List<MusicItem>) -> Unit,
    onOpenSettings: () -> Unit,
    onCollapseChrome: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    ObserveScrollCollapse(listState, onCollapseChrome)

    val badgeMixes = remember {
        listOf(
            Triple("My Supermix", "personalized supermix hits", listOf(Color(0xFF9EA0A6), Color(0xFF4C4D54), Color(0xFF28282D))),
            Triple("Discover Mix", "new discover music mix", listOf(Color(0xFF3E45FF), Color(0xFF17137D), Color(0xFF0A0836))),
            Triple("New Release...", "new music releases 2026", listOf(Color(0xFFB56E66), Color(0xFF6B2D35), Color(0xFF38161C))),
            Triple("Replay Mix", "replay top songs mix", listOf(Color(0xFF9B718A), Color(0xFF833333), Color(0xFF3B151A))),
        )
    }

    val moodMixGroups = remember {
        listOf(
            Triple("Sleep", "Ambient & soft melodies", listOf("Sleep Supermix", "Sleep Mix 1", "Night Piano")),
            Triple("Party", "Dance & high-energy hits", listOf("Party Supermix", "Club Mix", "Weekend Vibes")),
            Triple("Workout", "High BPM motivation", listOf("Workout Supermix", "Gym Anthems", "Run Mix")),
            Triple("Romantic", "Warm love songs", listOf("Romantic Supermix", "Acoustic Love", "Late Night R&B")),
            Triple("Energy", "Boost your day", listOf("Energy Supermix", "Upbeat Hits", "Pump-Up Pop")),
        )
    }

    val yourMixesArt = remember(state.ytExploreShelves, state.ytHomeShelves, state.radioFeatured) {
        val fromExplore = state.ytExploreShelves.flatMap { it.items }.filter { it.artworkUrl.isNotBlank() }
        val fromHomeAlt = state.ytHomeShelves.flatMap { it.items }.filter { it.artworkUrl.isNotBlank() }.drop(2)
        (fromExplore + fromHomeAlt).distinctBy { it.id }.take(6)
    }

    val moodCards = remember {
        listOf(
            "Chill" to Color(0xFF7B9CE0),
            "Commute" to Color(0xFFD9B216),
            "Energize" to Color(0xFFD4C15C),
            "Feel good" to Color(0xFF7AD37E),
            "Focus" to Color(0xFFA0A4AA),
            "Gaming" to Color(0xFF8C8C94),
            "Party" to Color(0xFF9E6DF5),
            "Romance" to Color(0xFFD91E26),
            "Sad" to Color(0xFF8B8B91),
            "Sleep" to Color(0xFF5668F5),
            "Workout" to Color(0xFFFF6B3D),
            "Bollywood" to Color(0xFFE0487A),
            "Punjabi" to Color(0xFFF5A623),
            "Hip-Hop" to Color(0xFF3E6AE1),
        )
    }

    val sampleArt = remember(state.ytExploreShelves, state.ytHomeShelves) {
        (state.ytExploreShelves + state.ytHomeShelves)
            .flatMap { it.items }
            .map { it.artworkUrl }
            .filter { it.isNotBlank() }
            .distinct()
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxSize().background(PulseColors.Background),
    ) {
        item(key = "ex_header") {
            LargeScreenHeader(title = "Explore", onOpenSettings = onOpenSettings)
        }

        // Merged Radio Station Mix badges right at top of Explore!
        item(key = "ex_radio_badges") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Stations & Mixes", subtitle = "Radio")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(badgeMixes, key = { "exrb_${it.first}" }) { (title, query, colors) ->
                        RadioMixBadgeCard(
                            title = title,
                            colors = colors,
                            modifier = Modifier.width(114.dp),
                            onClick = { onPlayMixNow(query, title) },
                        )
                    }
                }
            }
        }

        // Exact 2-column tinted Explore mood grid
        item(key = "ex_grid") {
            Column(
                verticalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                SectionHeader(title = "Moods & Genres")
                moodCards.chunked(2).forEachIndexed { rowIdx, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEachIndexed { colIdx, (label, color) ->
                            val artIdx = rowIdx * 2 + colIdx
                            val artUrl = sampleArt.getOrNull(artIdx).orEmpty()
                            ExploreMoodCard(
                                label = label,
                                accentColor = color,
                                artworkUrl = artUrl,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onOpenMixDetail("$label music playlist", label, "Explore · $label")
                                },
                            )
                        }
                    }
                }
            }
        }

        // Merged Radio "Your Mixes" portrait shelf
        if (yourMixesArt.isNotEmpty() || state.radioFeatured.isNotEmpty()) {
            item(key = "ex_your_mixes") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Your Mixes")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (yourMixesArt.isNotEmpty()) {
                            itemsIndexed(yourMixesArt, key = { i, it -> "exym_${i}_${it.id}" }) { idx, item ->
                                TopPickPortraitCard(
                                    eyebrow = "My Mix ${idx + 1}",
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    artworkUrl = item.artworkUrl,
                                    width = 246.dp,
                                    height = 276.dp,
                                    onClick = { onOpenMusicItem(item, yourMixesArt) },
                                )
                            }
                        } else {
                            items(state.radioFeatured.take(6), key = { "exymr_${it.id}" }) { station ->
                                TopPickPortraitCard(
                                    eyebrow = "Live Radio",
                                    title = station.title,
                                    subtitle = station.artist,
                                    artworkUrl = station.artworkUrl,
                                    width = 246.dp,
                                    height = 276.dp,
                                    onClick = { onPlayTrack(station, state.radioFeatured) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Merged Radio "Live Stations" square shelf
        if (state.radioFeatured.isNotEmpty()) {
            item(key = "ex_live_stations") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Live Stations", subtitle = "On Air")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.radioFeatured.take(14), key = { "exlrs_${it.id}" }) { station ->
                            SquareMediaCard(
                                title = station.title,
                                subtitle = station.artist,
                                artworkUrl = station.artworkUrl,
                                badge = "LIVE",
                                onClick = { onPlayTrack(station, state.radioFeatured) },
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Explore shelves from YT Music
        itemsIndexed(state.ytExploreShelves, key = { idx, s -> "exy_${idx}_${s.title}" }) { _, shelf ->
            SmartMusicShelf(
                shelf = shelf,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                onOpenMusicItem = onOpenMusicItem,
                onOpenShelfDetail = onOpenShelfDetail,
            )
        }

        if (state.archiveFeatured.isNotEmpty()) {
            item(key = "ex_flac") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Lossless Archives", subtitle = "Archive FLAC")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.archiveFeatured.take(12), key = { "exf_${it.id}" }) { track ->
                            SquareMediaCard(
                                title = track.title,
                                subtitle = track.artist,
                                artworkUrl = track.artworkUrl,
                                badge = "FLAC",
                                onClick = { onPlayTrack(track, state.archiveFeatured) },
                            )
                        }
                    }
                }
            }
        }

        if (state.repoFeatured.isNotEmpty()) {
            item(key = "ex_repos") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "From Your Repositories")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.repoFeatured.take(12), key = { "exrp_${it.id}" }) { track ->
                            SquareMediaCard(
                                title = track.title,
                                subtitle = track.artist,
                                artworkUrl = track.artworkUrl,
                                onClick = { onPlayTrack(track, state.repoFeatured) },
                            )
                        }
                    }
                }
            }
        }

        // Merged Radio Mood Mix shelves (Sleep / Party / Workout / Romantic / Energy)
        val mixGradients = listOf(
            listOf(Color(0xFF4A69BD), Color(0xFF1E3799)),
            listOf(Color(0xFF8E44AD), Color(0xFF2C3E50)),
            listOf(Color(0xFFE55039), Color(0xFF6A1B4D)),
            listOf(Color(0xFFD980FA), Color(0xFF9980FA)),
            listOf(Color(0xFF2ECC71), Color(0xFF006266)),
        )
        itemsIndexed(moodMixGroups, key = { _, g -> "exrm_${g.first}" }) { gIdx, (section, sub, names) ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = section)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(names, key = { _, n -> "ex_${section}_$n" }) { idx, name ->
                        val fallbackArt = yourMixesArt.getOrNull((gIdx + idx) % yourMixesArt.size.coerceAtLeast(1))?.artworkUrl.orEmpty()
                        TopPickPortraitCard(
                            eyebrow = sub,
                            title = name,
                            subtitle = "SoundWave Mix",
                            artworkUrl = if (idx == 0) "" else fallbackArt,
                            fallbackGradient = mixGradients[(gIdx + idx) % mixGradients.size],
                            width = 160.dp,
                            height = 176.dp,
                            onClick = { onOpenMixDetail("$name music", name, section) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RadioScreen(
    state: UiState,
    bottomPadding: Dp,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayMixNow: (query: String, title: String) -> Unit,
    onOpenMixDetail: (query: String, title: String, subtitle: String) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onOpenSettings: () -> Unit,
    onCollapseChrome: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    ObserveScrollCollapse(listState, onCollapseChrome)

    val badgeMixes = remember {
        listOf(
            Triple("My Supermix", "personalized supermix hits", listOf(Color(0xFF9EA0A6), Color(0xFF4C4D54), Color(0xFF28282D))),
            Triple("Discover Mix", "new discover music mix", listOf(Color(0xFF3E45FF), Color(0xFF17137D), Color(0xFF0A0836))),
            Triple("New Release...", "new music releases 2026", listOf(Color(0xFFB56E66), Color(0xFF6B2D35), Color(0xFF38161C))),
            Triple("Replay Mix", "replay top songs mix", listOf(Color(0xFF9B718A), Color(0xFF833333), Color(0xFF3B151A))),
        )
    }

    val moodMixGroups = remember {
        listOf(
            Triple("Sleep", "Ambient & soft melodies", listOf("Sleep Supermix", "Sleep Mix 1", "Night Piano")),
            Triple("Party", "Dance & high-energy hits", listOf("Party Supermix", "Club Mix", "Weekend Vibes")),
            Triple("Workout", "High BPM motivation", listOf("Workout Supermix", "Gym Anthems", "Run Mix")),
            Triple("Romantic", "Warm love songs", listOf("Romantic Supermix", "Acoustic Love", "Late Night R&B")),
            Triple("Energy", "Boost your day", listOf("Energy Supermix", "Upbeat Hits", "Pump-Up Pop")),
        )
    }

    val yourMixesArt = remember(state.ytExploreShelves, state.ytHomeShelves, state.radioFeatured) {
        val fromExplore = state.ytExploreShelves.flatMap { it.items }.filter { it.artworkUrl.isNotBlank() }
        val fromHomeAlt = state.ytHomeShelves.flatMap { it.items }.filter { it.artworkUrl.isNotBlank() }.drop(2)
        (fromExplore + fromHomeAlt).distinctBy { it.id }.take(6)
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxSize().background(PulseColors.Background),
    ) {
        item(key = "rad_header") {
            LargeScreenHeader(title = "Radio", onOpenSettings = onOpenSettings)
        }

        // Exact 3-column glossy Station Mix cards from reference screenshot #1!
        item(key = "rad_mix_grid") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                badgeMixes.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { (title, query, colors) ->
                            RadioMixBadgeCard(
                                title = title,
                                colors = colors,
                                modifier = Modifier.weight(1f),
                                onClick = { onPlayMixNow(query, title) },
                            )
                        }
                        repeat(3 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // "Your Mixes" tall portrait shelf
        if (yourMixesArt.isNotEmpty() || state.radioFeatured.isNotEmpty()) {
            item(key = "your_mixes") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Your Mixes")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (yourMixesArt.isNotEmpty()) {
                            itemsIndexed(yourMixesArt, key = { i, it -> "ym_${i}_${it.id}" }) { idx, item ->
                                TopPickPortraitCard(
                                    eyebrow = "My Mix ${idx + 1}",
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    artworkUrl = item.artworkUrl,
                                    width = 246.dp,
                                    height = 276.dp,
                                    onClick = { onOpenMusicItem(item, yourMixesArt) },
                                )
                            }
                        } else {
                            items(state.radioFeatured.take(6), key = { "ymr_${it.id}" }) { station ->
                                TopPickPortraitCard(
                                    eyebrow = "Live Radio",
                                    title = station.title,
                                    subtitle = station.artist,
                                    artworkUrl = station.artworkUrl,
                                    width = 246.dp,
                                    height = 276.dp,
                                    onClick = { onPlayTrack(station, state.radioFeatured) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Radio stations square shelf
        if (state.radioFeatured.isNotEmpty()) {
            item(key = "live_stations") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Live Stations", subtitle = "On Air")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.radioFeatured.take(14), key = { "lrs_${it.id}" }) { station ->
                            SquareMediaCard(
                                title = station.title,
                                subtitle = station.artist,
                                artworkUrl = station.artworkUrl,
                                badge = "LIVE",
                                onClick = { onPlayTrack(station, state.radioFeatured) },
                            )
                        }
                    }
                }
            }
        }

        // Mood Mix shelves (Sleep / Party / Workout / Romantic / Energy)
        val mixGradients = listOf(
            listOf(Color(0xFF4A69BD), Color(0xFF1E3799)),
            listOf(Color(0xFF8E44AD), Color(0xFF2C3E50)),
            listOf(Color(0xFFE55039), Color(0xFF6A1B4D)),
            listOf(Color(0xFFD980FA), Color(0xFF9980FA)),
            listOf(Color(0xFF2ECC71), Color(0xFF006266)),
        )
        itemsIndexed(moodMixGroups, key = { _, g -> "rm_${g.first}" }) { gIdx, (section, sub, names) ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = section)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(names, key = { _, n -> "${section}_$n" }) { idx, name ->
                        val fallbackArt = yourMixesArt.getOrNull((gIdx + idx) % yourMixesArt.size.coerceAtLeast(1))?.artworkUrl.orEmpty()
                        TopPickPortraitCard(
                            eyebrow = sub,
                            title = name,
                            subtitle = "SoundWave Mix",
                            artworkUrl = if (idx == 0) "" else fallbackArt,
                            fallbackGradient = mixGradients[(gIdx + idx) % mixGradients.size],
                            width = 160.dp,
                            height = 176.dp,
                            onClick = { onOpenMixDetail("$name music", name, section) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    state: UiState,
    bottomPadding: Dp,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayShuffled: (List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onOpenShelfDetail: (title: String, subtitle: String, items: List<MusicItem>) -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlayDirectUrl: (String, String) -> Unit,
    onCollapseChrome: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    ObserveScrollCollapse(listState, onCollapseChrome)

    var showUrlDialog by remember { mutableStateOf(false) }
    val isSignedIn = state.googleOAuth.isSignedIn || state.ytAuth.isConfigured

    if (showUrlDialog) {
        DirectUrlDialog(
            onDismiss = { showUrlDialog = false },
            onPlay = { url, title ->
                showUrlDialog = false
                onPlayDirectUrl(url, title)
            },
        )
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize().background(PulseColors.Background),
    ) {
        item(key = "lib_header") {
            LargeScreenHeader(title = "Library", onOpenSettings = onOpenSettings)
        }

        // Quick action tiles
        item(key = "quick_actions") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LibraryTile(
                        icon = Icons.Rounded.Favorite,
                        iconTint = PulseColors.Accent,
                        title = "Liked Songs",
                        subtitle = "${state.liked.size} tracks",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (state.liked.isNotEmpty()) onPlayTrack(state.liked.first(), state.liked)
                        },
                    )
                    LibraryTile(
                        icon = Icons.Rounded.Dns,
                        iconTint = PulseColors.Blue,
                        title = "My Repos",
                        subtitle = "${state.repos.count { it.enabled }} active",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSettings,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LibraryTile(
                        icon = Icons.Rounded.Link,
                        iconTint = PulseColors.Mint,
                        title = "Stream URL",
                        subtitle = "FLAC / HLS / MP3",
                        modifier = Modifier.weight(1f),
                        onClick = { showUrlDialog = true },
                    )
                    LibraryTile(
                        icon = Icons.Rounded.AccountCircle,
                        iconTint = if (isSignedIn) PulseColors.Mint else PulseColors.Amber,
                        title = if (isSignedIn) "Account Synced" else "Sign In",
                        subtitle = if (isSignedIn) state.ytAuth.accountLabel.ifBlank { "Google Connected" } else "YouTube Music",
                        modifier = Modifier.weight(1f),
                        onClick = if (isSignedIn) onOpenSettings else onOpenSignIn,
                    )
                }
            }
        }

        itemsIndexed(state.personalShelves, key = { idx, s -> "lib_p_${idx}_${s.title}" }) { _, shelf ->
            SmartMusicShelf(
                shelf = shelf,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                onOpenMusicItem = onOpenMusicItem,
                onOpenShelfDetail = onOpenShelfDetail,
            )
        }

        item(key = "liked_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            ) {
                Text(
                    text = "Saved Songs",
                    color = PulseColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                )
                if (state.liked.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PulseColors.Accent)
                                .springClickable(haptic = true) { onPlayTrack(state.liked.first(), state.liked) }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Play", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .springClickable(haptic = true) { onPlayShuffled(state.liked) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Icon(Icons.Rounded.Shuffle, "Shuffle", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (state.liked.isEmpty()) {
            item(key = "liked_empty") {
                GlassContainer(
                    fill = Color(0xFF121216),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 20.dp),
                    ) {
                        Icon(Icons.Rounded.Favorite, null, tint = PulseColors.TextMuted, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No saved songs yet", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text("Tap the heart icon on any track to save it here.", color = PulseColors.TextSecondary, fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(state.liked, key = { "saved_${it.id}" }) { track ->
                TrackListRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying && state.currentTrack?.id == track.id,
                    isLiked = true,
                    onToggleLike = { onToggleLike(track) },
                    onClick = { onPlayTrack(track, state.liked) },
                )
            }
        }

        if (state.recentUrls.isNotEmpty()) {
            item(key = "recent_urls_header") {
                SectionHeader(title = "Recent Streams", subtitle = "Direct URLs")
            }
            items(state.recentUrls.take(5), key = { "ru_$it" }) { url ->
                GlassContainer(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .springClickable { onPlayDirectUrl(url, "") },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = PulseColors.Mint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = url,
                            color = PulseColors.TextSecondary,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassContainer(
        shape = RoundedCornerShape(16.dp),
        fill = Color(0xFF141418),
        modifier = modifier.springClickable(scaleDown = 0.96f, haptic = true, onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(23.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(subtitle, color = PulseColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun SearchScreen(
    state: UiState,
    bottomPadding: Dp,
    hideInlineSearchBar: Boolean = false,
    onQueryChange: (String) -> Unit,
    onYtKindChange: (YtSearchKind) -> Unit,
    onSearch: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onOpenSettings: () -> Unit,
    onCollapseChrome: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    ObserveScrollCollapse(listState, onCollapseChrome)

    val focusManager = LocalFocusManager.current
    val likedIds = remember(state.liked) { state.liked.map { it.id }.toSet() }
    val browseCategories = remember {
        listOf(
            "Top Charts" to Color(0xFFD92638),
            "Hip-Hop" to Color(0xFFD97222),
            "Pop" to Color(0xFF3E6AE1),
            "Chill & Lo-Fi" to Color(0xFF1F9D85),
            "Electronic" to Color(0xFF7B3FE4),
            "Rock" to Color(0xFF6B7280),
            "R&B / Soul" to Color(0xFFB8327A),
            "Workout" to Color(0xFFFF6B3D),
        )
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().background(PulseColors.Background),
    ) {
        item(key = "search_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LargeScreenHeader(title = "Search", onOpenSettings = onOpenSettings)

                if (!hideInlineSearchBar) Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(48.dp)
                        .liquidGlassSurface(RoundedCornerShape(14.dp), elevation = 8.dp, alphaBoost = 0.85f)
                        .padding(horizontal = 14.dp),
                ) {
                    Icon(Icons.Rounded.Search, null, tint = PulseColors.TextSecondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                text = "Songs, artists, albums, playlists",
                                color = PulseColors.TextSecondary,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(PulseColors.Accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                focusManager.clearFocus()
                                onSearch()
                            }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, "Clear", tint = PulseColors.TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(YtSearchKind.entries) { kind ->
                        val selected = state.ytSearchKind == kind
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color.White else PulseColors.ChipFill)
                                .border(0.6.dp, Color.White.copy(alpha = if (selected) 0f else 0.12f), CircleShape)
                                .springClickable(haptic = true) { onYtKindChange(kind) }
                                .padding(horizontal = 15.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = kind.label,
                                color = if (selected) Color.Black else Color.White,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        if (state.searchSuggestions.isNotEmpty() && state.searchResults.isEmpty() && state.ytSearchItems.isEmpty() && !state.isSearching) {
            items(state.searchSuggestions.take(6), key = { "sug_$it" }) { sug ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            focusManager.clearFocus()
                            onQueryChange(sug)
                            onSearch()
                        }
                        .padding(horizontal = 20.dp, vertical = 11.dp),
                ) {
                    Icon(Icons.Rounded.Search, null, tint = PulseColors.TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(sug, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (state.isSearching) {
            item(key = "searching") {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)) {
                    CircularProgressIndicator(color = PulseColors.Accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                }
            }
        }

        if (state.searchQuery.isBlank() && !state.isSearching) {
            item(key = "cats_header") {
                SectionHeader(title = "Browse Categories")
            }
            item(key = "cats_grid") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    browseCategories.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (title, color) ->
                                ExploreMoodCard(
                                    label = title,
                                    accentColor = color,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        focusManager.clearFocus()
                                        onQueryChange(title)
                                        onSearch()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!state.isSearching && state.ytSearchItems.isNotEmpty()) {
            item(key = "sr_top_header") {
                SectionHeader(title = if (state.ytSearchKind == YtSearchKind.ALL) "Top Results" else state.ytSearchKind.label)
            }
            if (state.ytSearchKind == YtSearchKind.ALL || state.searchResults.isNotEmpty()) {
                item(key = "sr_top_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.ytSearchItems, key = { "srt_${it.id}_${it.kind}" }) { item ->
                            MusicItemShelfCard(
                                item = item,
                                onClick = { onOpenMusicItem(item, state.ytSearchItems) },
                                size = 148.dp,
                            )
                        }
                    }
                }
            } else {
                items(state.ytSearchItems, key = { "srv_${it.id}_${it.kind}" }) { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMusicItem(item, state.ytSearchItems) }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    ) {
                        NetImage(
                            url = item.artworkUrl,
                            maxPx = 180,
                            targetWidth = 52.dp,
                            targetHeight = 52.dp,
                            shape = if (item.kind == MusicKind.ARTIST) RoundedCornerShape(percent = 50) else RoundedCornerShape(9.dp),
                            modifier = Modifier.size(52.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(item.subtitle.ifBlank { item.kind.label }, color = PulseColors.TextSecondary, fontSize = 12.5.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (!state.isSearching && state.searchResults.isNotEmpty()) {
            item(key = "sr_songs_header") {
                SectionHeader(title = "Songs")
            }
            items(state.searchResults, key = { "srs_${it.id}" }) { track ->
                TrackListRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying && state.currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onToggleLike = { onToggleLike(track) },
                    onClick = { onPlayTrack(track, state.searchResults) },
                )
            }
        }
    }
}

/** 4-row horizontally scrollable song column shelf matching Recents / Listen again / Song mixes / Trending! */
@Composable
private fun TrackColumnsShelf(
    title: String,
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    val columns = remember(tracks) { tracks.chunked(4) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(columns, key = { i, _ -> "${title}_col_$i" }) { _, group ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.width(316.dp),
                ) {
                    group.forEach { track ->
                        CompactSongRow(
                            title = track.title,
                            subtitle = buildString {
                                append(track.artist.ifBlank { track.source.label })
                                if (track.album.isNotBlank() && !track.album.equals(track.title, true)) {
                                    append(" · ")
                                    append(track.album)
                                }
                            },
                            artworkUrl = track.artworkUrl,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            onClick = { onPlayTrack(track, tracks) },
                            onMoreClick = { onToggleLike(track) },
                        )
                    }
                }
            }
        }
    }
}

/** Smartly renders YT Music shelves to match the reference visual rhythm (4-row song columns, wide video cards, or square cards). */
@Composable
private fun SmartMusicShelf(
    shelf: MusicShelf,
    currentTrackId: String?,
    isPlaying: Boolean,
    onOpenMusicItem: (MusicItem, List<MusicItem>) -> Unit,
    onOpenShelfDetail: (title: String, subtitle: String, items: List<MusicItem>) -> Unit,
) {
    if (shelf.items.isEmpty()) return
    val lowerTitle = shelf.title.lowercase()
    val isVideoShelf = lowerTitle.contains("video")
    val mostlySongs = shelf.items.size >= 6 && shelf.items.count { it.kind == MusicKind.SONG } >= (shelf.items.size * 0.7f)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = shelf.title,
            showChevron = mostlySongs,
            onAction = if (mostlySongs) {
                { onOpenShelfDetail(shelf.title, shelf.subtitle, shelf.items) }
            } else null,
        )
        when {
            isVideoShelf -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(shelf.items, key = { i, it -> "${shelf.title}_v_${i}_${it.id}" }) { _, item ->
                        WideVideoCard(
                            title = item.title,
                            subtitle = item.subtitle,
                            artworkUrl = item.artworkUrl,
                            onClick = { onOpenMusicItem(item, shelf.items) },
                        )
                    }
                }
            }
            mostlySongs -> {
                val cols = remember(shelf.items) { shelf.items.chunked(4) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(cols, key = { i, _ -> "${shelf.title}_sc_$i" }) { _, group ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.width(316.dp),
                        ) {
                            group.forEach { item ->
                                val isCur = currentTrackId == "ytm_${item.videoId.ifBlank { item.id }}"
                                CompactSongRow(
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    artworkUrl = item.artworkUrl,
                                    isCurrent = isCur,
                                    isPlaying = isPlaying && isCur,
                                    onClick = { onOpenMusicItem(item, shelf.items) },
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(shelf.items, key = { i, it -> "${shelf.title}_sq_${i}_${it.id}" }) { _, item ->
                        MusicItemShelfCard(
                            item = item,
                            onClick = { onOpenMusicItem(item, shelf.items) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectUrlDialog(
    onDismiss: () -> Unit,
    onPlay: (String, String) -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1A22),
        title = { Text("Play Direct Stream URL", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream URL (https://…)") },
                    singleLine = true,
                    colors = mobileFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    colors = mobileFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPlay(url, title) }) {
                Text("Play", color = PulseColors.Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PulseColors.TextSecondary)
            }
        },
    )
}

@Composable
fun mobileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = PulseColors.Accent,
    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
    focusedLabelColor = PulseColors.AccentSoft,
    unfocusedLabelColor = PulseColors.TextSecondary,
    cursorColor = PulseColors.Accent,
)
