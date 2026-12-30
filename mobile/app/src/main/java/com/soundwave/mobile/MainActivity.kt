package com.soundwave.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import com.soundwave.mobile.ui.AlbumDetailSheet
import com.soundwave.mobile.ui.AppAppearance
import com.soundwave.mobile.ui.AppleAuraBackdrop
import com.soundwave.mobile.ui.BlurredArtworkBackdrop
import com.soundwave.mobile.ui.ExploreScreen
import com.soundwave.mobile.ui.FullScreenNowPlaying
import com.soundwave.mobile.ui.HomeScreen
import com.soundwave.mobile.ui.LibraryScreen
import com.soundwave.mobile.ui.LocalFocusAnimStyle
import com.soundwave.mobile.ui.MobileSettingsScreen
import com.soundwave.mobile.ui.NetImage
import com.soundwave.mobile.ui.PrimaryGlassTabs
import com.soundwave.mobile.ui.PulseColors
import com.soundwave.mobile.ui.SearchScreen
import com.soundwave.mobile.ui.SoundWaveLiquidDock
import com.soundwave.mobile.viewmodel.MainViewModel
import com.soundwave.mobile.viewmodel.TvTab

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val ytWebSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == RESULT_OK) {
                val cookie = res.data?.getStringExtra(YtSignInActivity.EXTRA_COOKIE).orEmpty()
                if (cookie.isNotBlank()) {
                    vm.saveYtAuth(cookie, "")
                }
            }
        }

    private val voiceSearchLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == RESULT_OK) {
                val spoken = res.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    vm.updateSearchQuery(spoken)
                    vm.selectTab(TvTab.SEARCH)
                    vm.runSearch()
                }
            }
        }

    private fun launchYtWebLogin() {
        runCatching {
            ytWebSignInLauncher.launch(Intent(this, YtSignInActivity::class.java))
        }.onFailure {
            vm.showToast("Could not open sign-in WebView")
        }
    }

    private fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search songs, artists, or lyrics")
        }
        runCatching { voiceSearchLauncher.launch(intent) }
            .onFailure { vm.showToast("Voice search unavailable on this device") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val state by vm.state.collectAsState()
            val likedIds = remember(state.liked) { state.liked.map { it.id }.toSet() }
            var showSettings by remember { mutableStateOf(false) }
            var chromeCollapsed by remember { mutableStateOf(false) }
            var isSearchExpanded by remember { mutableStateOf(false) }
            var lastPrimaryTab by remember { mutableStateOf(TvTab.LISTEN_NOW) }

            val validTabs = remember { PrimaryGlassTabs.map { it.tab } + TvTab.SEARCH }
            val activeTab = if (state.tab in validTabs) state.tab else TvTab.LISTEN_NOW

            // Shared hardware GraphicsLayer recording live pixels + compact cropped dock band (~3.6x faster GPU blur!)
            val backdropLayer = rememberGraphicsLayer()
            val dockBandLayer = rememberGraphicsLayer()
            val dockBandOriginY = remember { mutableFloatStateOf(0f) }

            // Live shared-element bounds & single continuous spring driving Mini-Player <-> Now Playing morph!
            var miniPlayerRect by remember { mutableStateOf<Rect?>(null) }
            var miniArtRect by remember { mutableStateOf<Rect?>(null) }
            var heroArtRect by remember { mutableStateOf<Rect?>(null) }
            var heroArtCornerDp by remember { mutableFloatStateOf(14f) }
            var npDragFraction by remember { mutableFloatStateOf(0f) }

            val expandProgress = remember { Animatable(0f) }
            val hasTrackForPlayer = state.currentTrack != null
            LaunchedEffect(state.showNowPlaying, hasTrackForPlayer) {
                if (state.showNowPlaying && hasTrackForPlayer) {
                    npDragFraction = 0f
                    expandProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 310f),
                    )
                } else {
                    npDragFraction = 0f
                    expandProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 350f),
                    )
                }
            }
            val morphT = (expandProgress.value * (1f - npDragFraction * 0.16f)).coerceIn(0f, 1f)
            val isNowPlayingMounted = state.currentTrack != null && (state.showNowPlaying || morphT > 0.004f)
            val isFlyingArt = isNowPlayingMounted && morphT in 0.004f..0.992f

            LaunchedEffect(activeTab) {
                chromeCollapsed = false
                if (activeTab != TvTab.SEARCH) {
                    lastPrimaryTab = activeTab
                    isSearchExpanded = false
                }
            }

            val hasMiniPlayer = state.currentTrack != null
            val listBottomPad = if (hasMiniPlayer) 186.dp else 120.dp

            BackHandler(
                enabled = isSearchExpanded ||
                    state.showNowPlaying ||
                    state.activeDetail != null ||
                    showSettings ||
                    activeTab != TvTab.LISTEN_NOW,
            ) {
                when {
                    state.showNowPlaying -> vm.closeNowPlaying()
                    isSearchExpanded -> {
                        isSearchExpanded = false
                        if (state.searchQuery.isBlank()) vm.selectTab(lastPrimaryTab)
                    }
                    state.activeDetail != null -> vm.closeDetail()
                    showSettings -> showSettings = false
                    activeTab != TvTab.LISTEN_NOW -> vm.selectTab(TvTab.LISTEN_NOW)
                }
            }

            CompositionLocalProvider(LocalFocusAnimStyle provides state.focusAnimStyle) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PulseColors.Background),
                ) {
                    // Synchronized iOS-style stacked-sheet scale-back driven by the SAME morphT spring!
                    val bgSheetScale = 1f - morphT * 0.07f
                    val bgSheetCorner = (morphT * 28f).dp.coerceAtLeast(0.dp)
                    val bgSheetAlpha = 1f - morphT * 0.28f

                    // Record all live scrolling content into backdropLayer for real optical Liquid Glass blur
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = bgSheetScale
                                scaleY = bgSheetScale
                                alpha = bgSheetAlpha
                            }
                            .clip(RoundedCornerShape(bgSheetCorner))
                            .drawWithContent {
                                // Skip recording hidden backdrop while full-screen Now Playing covers 100% of screen
                                if (morphT < 0.99f) {
                                    backdropLayer.record {
                                        this@drawWithContent.drawContent()
                                    }
                                    // Record compact bottom dock band so GPU blur runs on ~240dp instead of full screen!
                                    val fullW = size.width.roundToInt().coerceAtLeast(1)
                                    val fullH = size.height.roundToInt().coerceAtLeast(1)
                                    val bandH = if (isSearchExpanded) fullH else {
                                        250.dp.roundToPx().coerceIn(1, fullH)
                                    }
                                    val originY = (fullH - bandH).toFloat()
                                    if (kotlin.math.abs(originY - dockBandOriginY.floatValue) > 0.5f) {
                                        dockBandOriginY.floatValue = originY
                                    }
                                    dockBandLayer.record(size = IntSize(fullW, bandH)) {
                                        translate(top = -originY) {
                                            drawLayer(backdropLayer)
                                        }
                                    }
                                }
                                drawLayer(backdropLayer)
                            },
                    ) {
                        AppleAuraBackdrop(
                            artworkUrl = state.currentTrack?.artworkUrl,
                            appearance = state.appAppearance,
                            intensity = 0.24f,
                        ) {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = {
                                    val order = listOf(TvTab.LISTEN_NOW, TvTab.BROWSE, TvTab.LIBRARY, TvTab.SEARCH)
                                    val fromIdx = order.indexOf(initialState).coerceAtLeast(0)
                                    val toIdx = order.indexOf(targetState).coerceAtLeast(0)
                                    val dir = if (toIdx >= fromIdx) 1 else -1
                                    (fadeIn(tween(200)) +
                                        slideInHorizontally(spring(dampingRatio = 0.84f, stiffness = 360f)) { (it * 0.055f * dir).roundToInt() } +
                                        scaleIn(
                                            initialScale = 0.985f,
                                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
                                        )) togetherWith (fadeOut(tween(130)) +
                                        slideOutHorizontally(tween(150)) { (-it * 0.045f * dir).roundToInt() } +
                                        scaleOut(
                                            targetScale = 0.988f,
                                            animationSpec = tween(140),
                                        ))
                                },
                                label = "mobileTabs",
                            ) { tab ->
                                when (tab) {
                                    TvTab.LISTEN_NOW -> HomeScreen(
                                        state = state,
                                        bottomPadding = listBottomPad,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list, openPlayer = true) },
                                        onOpenMusicItem = vm::openMusicItem,
                                        onOpenMixDetail = { q, title, sub -> vm.openMixDetail(q, title, sub) },
                                        onPlayMixNow = vm::playMixNow,
                                        onOpenShelfDetail = vm::openDetailForShelf,
                                        onToggleLike = vm::toggleLike,
                                        onRefresh = vm::loadHome,
                                        onOpenSettings = { showSettings = true },
                                        onOpenSignIn = ::launchYtWebLogin,
                                        onCollapseChrome = { chromeCollapsed = it },
                                    )
                                    TvTab.BROWSE, TvTab.RADIO -> ExploreScreen(
                                        state = state,
                                        bottomPadding = listBottomPad,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list, openPlayer = true) },
                                        onPlayMixNow = vm::playMixNow,
                                        onOpenMusicItem = vm::openMusicItem,
                                        onOpenMixDetail = { q, title, sub -> vm.openMixDetail(q, title, sub) },
                                        onOpenShelfDetail = vm::openDetailForShelf,
                                        onOpenSettings = { showSettings = true },
                                        onCollapseChrome = { chromeCollapsed = it },
                                    )
                                    TvTab.LIBRARY -> LibraryScreen(
                                        state = state,
                                        bottomPadding = listBottomPad,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list, openPlayer = true) },
                                        onPlayShuffled = { list -> vm.playShuffled(list, openPlayer = true) },
                                        onToggleLike = vm::toggleLike,
                                        onOpenMusicItem = vm::openMusicItem,
                                        onOpenShelfDetail = vm::openDetailForShelf,
                                        onOpenSignIn = ::launchYtWebLogin,
                                        onOpenSettings = { showSettings = true },
                                        onPlayDirectUrl = vm::playDirectUrl,
                                        onCollapseChrome = { chromeCollapsed = it },
                                    )
                                    TvTab.SEARCH -> SearchScreen(
                                        state = state,
                                        bottomPadding = listBottomPad,
                                        hideInlineSearchBar = isSearchExpanded,
                                        onQueryChange = vm::updateSearchQuery,
                                        onYtKindChange = vm::setYtSearchKind,
                                        onSearch = vm::runSearch,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list, openPlayer = true) },
                                        onToggleLike = vm::toggleLike,
                                        onOpenMusicItem = vm::openMusicItem,
                                        onOpenSettings = { showSettings = true },
                                        onCollapseChrome = { chromeCollapsed = it },
                                    )
                                    else -> Unit
                                }
                            }
                        }

                        // Album / Playlist / Artist Detail Overlay (recorded inside backdropLayer so dock refracts it too!)
                        val detail = state.activeDetail
                        AnimatedVisibility(
                            visible = detail != null && !state.showNowPlaying,
                            enter = fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 10 },
                            exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 12 },
                        ) {
                            if (detail != null) {
                                AlbumDetailSheet(
                                    detail = detail,
                                    isLoading = state.isLoadingDetail,
                                    currentTrackId = state.currentTrack?.id,
                                    isPlaying = state.isPlaying,
                                    likedIds = likedIds,
                                    appearance = state.appAppearance,
                                    onClose = vm::closeDetail,
                                    onPlayTrack = { t, list -> vm.playFromList(t, list, openPlayer = true) },
                                    onPlayShuffled = { list -> vm.playShuffled(list, openPlayer = true) },
                                    onToggleLike = vm::toggleLike,
                                )
                            }
                        }
                    }

                    // Crisp status-bar gradient scrim on main tabs
                    AnimatedVisibility(
                        visible = !state.showNowPlaying && !showSettings && state.activeDetail == null,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier.align(Alignment.TopCenter),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.90f),
                                        0.55f to Color.Black.copy(alpha = 0.42f),
                                        1f to Color.Transparent,
                                    )
                                ),
                        )
                    }

                    // Settings Full-Screen Overlay
                    AnimatedVisibility(
                        visible = showSettings && !state.showNowPlaying,
                        enter = fadeIn(tween(180)) + slideInHorizontally(tween(240)) { it / 4 },
                        exit = fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { it / 4 },
                    ) {
                        MobileSettingsScreen(
                            state = state,
                            onClose = { showSettings = false },
                            onOpenWebLogin = ::launchYtWebLogin,
                            onSignOut = vm::signOutYt,
                            onSaveFavoriteArtists = vm::saveFavoriteArtists,
                            onAddPlaylistLink = vm::addYtPlaylist,
                            onClearTaste = vm::clearTaste,
                            onSetAppearance = vm::setAppAppearance,
                            onToggleAutoplay = vm::toggleAutoplay,
                            onAddRepo = vm::addRepo,
                            onToggleRepo = vm::toggleRepo,
                            onRemoveRepo = vm::removeRepo,
                            onTestRepo = vm::testRepo,
                            onClearCache = vm::clearImageCache,
                            onReloadHome = vm::loadHome,
                        )
                    }

                    // Floating iOS 27 Liquid Glass Two-Part Dock + Stacked Mini-Player
                    // Stays mounted during the connected morph so we ALWAYS have live Mini-Player & art bounds!
                    val dockFade = if (showSettings) 0f else (1f - morphT * 2.8f).coerceIn(0f, 1f)
                    if (!showSettings) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = dockFade
                                    translationY = morphT * 28f
                                }
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.68f to Color.Black.copy(alpha = 0.10f),
                                        1f to Color.Black.copy(alpha = 0.24f),
                                    )
                                )
                                .imePadding()
                                .navigationBarsPadding()
                                .padding(top = 12.dp, bottom = 16.dp),
                        ) {
                            SoundWaveLiquidDock(
                                backdropLayer = dockBandLayer,
                                backdropOriginY = dockBandOriginY.floatValue,
                                isPreBlurred = false,
                                activeTab = activeTab,
                                currentTrack = state.currentTrack,
                                isPlaying = state.isPlaying,
                                isBuffering = state.isBuffering,
                                positionMs = state.positionMs,
                                durationMs = state.durationMs.takeIf { it > 0L } ?: state.currentTrack?.durationMs ?: 0L,
                                isCollapsed = chromeCollapsed,
                                isSearchExpanded = isSearchExpanded,
                                searchQuery = state.searchQuery,
                                hideMiniArt = isFlyingArt,
                                onMiniPlayerBounds = { miniPlayerRect = it },
                                onMiniArtBounds = { miniArtRect = it },
                                onSelectTab = { tab ->
                                    if (state.activeDetail != null) vm.closeDetail()
                                    isSearchExpanded = false
                                    vm.selectTab(tab)
                                },
                                onExpandDock = { chromeCollapsed = false },
                                onOpenNowPlaying = vm::openNowPlaying,
                                onTogglePlay = vm::togglePlayPause,
                                onSkipNext = vm::skipNext,
                                onOpenSearch = {
                                    if (state.activeDetail != null) vm.closeDetail()
                                    chromeCollapsed = false
                                    isSearchExpanded = true
                                    vm.selectTab(TvTab.SEARCH)
                                },
                                onCloseSearch = {
                                    isSearchExpanded = false
                                    if (state.searchQuery.isBlank()) {
                                        vm.selectTab(lastPrimaryTab)
                                    }
                                },
                                onSearchQueryChange = vm::updateSearchQuery,
                                onSearchSubmit = {
                                    vm.selectTab(TvTab.SEARCH)
                                    vm.runSearch()
                                },
                                onVoiceHint = ::launchVoiceSearch,
                            )
                        }
                    }

                    // Connected Container-Transform Full-Screen Now Playing Sheet
                    // Morphs cleanly out of the Mini-Player pill & flies album art directly into the hero cover!
                    if (isNowPlayingMounted && state.currentTrack != null) {
                        val density = LocalDensity.current
                        val track = state.currentTrack!!
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val screenW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                            val screenH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                            val startRect = miniPlayerRect ?: with(density) {
                                Rect(
                                    left = 16.dp.toPx(),
                                    top = screenH - 190.dp.toPx(),
                                    right = screenW - 16.dp.toPx(),
                                    bottom = screenH - 136.dp.toPx(),
                                )
                            }
                            val startArtRect = miniArtRect ?: with(density) {
                                Rect(
                                    left = startRect.left + 8.dp.toPx(),
                                    top = startRect.top + 8.dp.toPx(),
                                    right = startRect.left + 46.dp.toPx(),
                                    bottom = startRect.top + 46.dp.toPx(),
                                )
                            }
                            val endArtRect = heroArtRect ?: with(density) {
                                val size = (screenW - 62.dp.toPx()).coerceAtLeast(180.dp.toPx())
                                val left = (screenW - size) * 0.5f
                                val top = screenH * 0.145f
                                Rect(left, top, left + size, top + size)
                            }

                            val cLeft = startRect.left + (0f - startRect.left) * morphT
                            val cTop = startRect.top + (0f - startRect.top) * morphT
                            val cW = (startRect.width + (screenW - startRect.width) * morphT).coerceAtLeast(1f)
                            val cH = (startRect.height + (screenH - startRect.height) * morphT).coerceAtLeast(1f)
                            val cCorner = ((1f - morphT) * (if (chromeCollapsed) 25f else 20f)).dp.coerceAtLeast(0.dp)
                            val controlsAlpha = ((morphT - 0.22f) / 0.55f).coerceIn(0f, 1f)
                            val backdropAlpha = (morphT / 0.28f).coerceIn(0f, 1f)

                            // 1. Expanding rounded-corner Blurred Artwork container
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(cLeft.roundToInt(), cTop.roundToInt()) }
                                    .width(with(density) { cW.toDp() })
                                    .height(with(density) { cH.toDp() })
                                    .graphicsLayer { alpha = backdropAlpha }
                                    .clip(RoundedCornerShape(cCorner))
                                    .background(Color(0xFF0A0A0D)),
                            ) {
                                BlurredArtworkBackdrop(
                                    artworkUrl = track.artworkUrl,
                                    appearance = if (state.appAppearance == AppAppearance.MIDNIGHT) AppAppearance.MIDNIGHT else AppAppearance.ARTWORK,
                                    scrimAlpha = 0.28f,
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

                            // 2. Full-Screen Now Playing chrome & interactive panels
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationY = (1f - morphT) * with(density) { 42.dp.toPx() }
                                    },
                            ) {
                                FullScreenNowPlaying(
                                    state = state,
                                    showBackdrop = false,
                                    chromeAlpha = controlsAlpha,
                                    hideHeroArt = isFlyingArt,
                                    onHeroArtBounds = { heroArtRect = it },
                                    onHeroArtCorner = { heroArtCornerDp = it },
                                    onExternalDragProgress = { npDragFraction = it },
                                    onClose = vm::closeNowPlaying,
                                    onTogglePlay = vm::togglePlayPause,
                                    onNext = vm::skipNext,
                                    onPrev = vm::skipPrev,
                                    onSeekTo = vm::seekTo,
                                    onToggleShuffle = vm::toggleShuffle,
                                    onCycleRepeat = vm::cycleRepeat,
                                    onToggleAutoplay = vm::toggleAutoplay,
                                    onToggleLike = vm::toggleLike,
                                    onSelectQueueIndex = vm::jumpToQueueIndex,
                                    onViewAlbum = vm::openAlbumForTrack,
                                    onViewArtist = vm::openArtistForTrack,
                                    onStartRadio = vm::startSongRadio,
                                    onOpenExternalYt = vm::openExternalYtMusic,
                                )
                            }

                            // 3. Flying Shared-Element Album Artwork seamlessly linking Mini-Player <-> Hero Cover!
                            if (isFlyingArt) {
                                val aLeft = startArtRect.left + (endArtRect.left - startArtRect.left) * morphT
                                val aTop = startArtRect.top + (endArtRect.top - startArtRect.top) * morphT
                                val aW = (startArtRect.width + (endArtRect.width - startArtRect.width) * morphT).coerceAtLeast(1f)
                                val aH = (startArtRect.height + (endArtRect.height - startArtRect.height) * morphT).coerceAtLeast(1f)
                                val aCorner = (8f + (heroArtCornerDp - 8f) * morphT).dp.coerceAtLeast(0.dp)

                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(aLeft.roundToInt(), aTop.roundToInt()) }
                                        .width(with(density) { aW.toDp() })
                                        .height(with(density) { aH.toDp() })
                                        .shadow(
                                            elevation = (6f + 22f * morphT).dp,
                                            shape = RoundedCornerShape(aCorner),
                                            ambientColor = Color.Black.copy(alpha = 0.65f),
                                            spotColor = Color.Black.copy(alpha = 0.65f),
                                        ),
                                ) {
                                    NetImage(
                                        url = track.artworkUrl,
                                        maxPx = 960,
                                        shape = RoundedCornerShape(aCorner),
                                        iconSize = (18f + 46f * morphT).dp,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }

                    // Toast pill
                    AnimatedVisibility(
                        visible = state.toast != null,
                        enter = fadeIn(tween(180)) + slideInVertically { -it },
                        exit = fadeOut(tween(150)) + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 56.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .shadow(12.dp, CircleShape)
                                .background(Color(0xEE1E1E28), CircleShape)
                                .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = state.toast.orEmpty(),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}
