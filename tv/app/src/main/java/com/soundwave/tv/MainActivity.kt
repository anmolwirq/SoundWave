package com.soundwave.tv

import android.accounts.AccountManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import com.soundwave.tv.ui.AppleSprings
import com.soundwave.tv.ui.liquidGlassChrome
import com.soundwave.tv.ui.softDropShadow
import com.soundwave.tv.ui.AlbumDetailOverlay
import com.soundwave.tv.ui.AppearancePickerOverlay
import com.soundwave.tv.ui.ArtistDetailOverlay
import com.soundwave.tv.ui.AppleAuraBackdrop
import com.soundwave.tv.ui.BrowseScreen
import com.soundwave.tv.ui.LibraryScreen
import com.soundwave.tv.ui.ListenNowScreen
import com.soundwave.tv.ui.LocalFocusAnimStyle
import com.soundwave.tv.ui.MiniEqualizer
import com.soundwave.tv.ui.NetImage
import android.view.KeyEvent
import com.soundwave.tv.ui.NowPlayingOverlay
import com.soundwave.tv.ui.PulseColors
import com.soundwave.tv.ui.RadioScreen
import com.soundwave.tv.ui.ReposScreen
import com.soundwave.tv.ui.SearchScreen
import com.soundwave.tv.ui.SettingsScreen
import com.soundwave.tv.ui.TvFocusable
import com.soundwave.tv.ui.YtConnectDialog
import com.soundwave.tv.viewmodel.MainViewModel
import com.soundwave.tv.viewmodel.TvTab

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    vm.togglePlayPause()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    if (!vm.state.value.isPlaying) vm.togglePlayPause()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    if (vm.state.value.isPlaying) vm.togglePlayPause()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    vm.skipNext()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                    vm.skipPrev()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private val accountPickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == RESULT_OK) {
                val name = res.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME).orEmpty()
                if (name.isNotBlank()) {
                    vm.setSystemGoogleAccount(name)
                }
            }
        }

    private val ytWebSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == RESULT_OK) {
                val cookie = res.data?.getStringExtra(YtSignInActivity.EXTRA_COOKIE).orEmpty()
                if (cookie.isNotBlank()) {
                    vm.saveYtAuth(cookie, "")
                }
            }
        }

    private fun launchYtWebLogin() {
        runCatching {
            ytWebSignInLauncher.launch(Intent(this, YtSignInActivity::class.java))
        }.onFailure {
            vm.showToast("Could not open WebView on this TV")
        }
    }

    private fun launchSystemGoogleAccountPicker() {
        runCatching {
            val intent = AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                null,
                null,
                null,
                null,
            )
            accountPickerLauncher.launch(intent)
        }.onFailure {
            vm.showToast("No Google account picker available on this TV")
        }
    }

    private fun openYtMusicInBrowser() = openUrlInBrowser("https://music.youtube.com/")

    private fun openUrlInBrowser(url: String) {
        val target = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching {
            val tclIntent = Intent(target).setPackage("com.tcl.browser")
            if (tclIntent.resolveActivity(packageManager) != null) {
                startActivity(tclIntent)
            } else {
                startActivity(target)
            }
        }.onFailure {
            vm.showToast("No browser found on this TV")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val state by vm.state.collectAsState()
            var showYtConnectDialog by remember { mutableStateOf(false) }

            val openSignIn: () -> Unit = {
                vm.ensurePhoneServerRunning()
                if (state.googleOAuth.hasClient && !state.googleOAuth.isSignedIn && !state.ytAuth.isConfigured) {
                    vm.startGoogleDeviceSignIn()
                }
                showYtConnectDialog = true
            }

            // Immediately unmount sign-in dialog on tab change to reset layer stack
            LaunchedEffect(state.tab) {
                if (showYtConnectDialog) {
                    vm.cancelGoogleDeviceSignIn()
                    showYtConnectDialog = false
                }
            }

            // Auto-close the sign-in dialog as soon as Google OAuth sign-in succeeds
            val isSignedIn = state.googleOAuth.isSignedIn || state.ytAuth.isConfigured
            androidx.compose.runtime.LaunchedEffect(state.googleOAuth.isSignedIn, state.ytAuth.isConfigured) {
                if (isSignedIn && showYtConnectDialog) {
                    showYtConnectDialog = false
                }
            }

            BackHandler(enabled = showYtConnectDialog || state.showNowPlaying || state.activeDetail != null || state.activeArtist != null) {
                when {
                    showYtConnectDialog -> {
                        vm.cancelGoogleDeviceSignIn()
                        showYtConnectDialog = false
                    }
                    state.showNowPlaying -> vm.closeNowPlaying()
                    state.activeDetail != null -> vm.closeDetail()
                    else -> vm.closeArtist()
                }
            }

            Box(modifier = Modifier.fillMaxSize().background(PulseColors.Background)) {
                // Base Browse Layer: Pure obsidian #000000 + subtle radial vignette
                val dockFocusRequesters = remember { List(6) { FocusRequester() } }
                val contentEntryFocus = remember(state.tab) { FocusRequester() }
                val focusManager = LocalFocusManager.current
                val density = LocalDensity.current
                val activeDockIdx = dockIndexForTab(state.tab)
                var pendingFocusContent by remember { mutableStateOf(false) }

                LaunchedEffect(state.tab, pendingFocusContent) {
                    if (pendingFocusContent) {
                        withFrameNanos { }
                        val requested = runCatching { contentEntryFocus.requestFocus() }.isSuccess
                        if (!requested) {
                            focusManager.moveFocus(FocusDirection.Down)
                        }
                        pendingFocusContent = false
                    }
                }

                val moveDownToContent: () -> Unit = {
                    val requested = runCatching { contentEntryFocus.requestFocus() }.isSuccess
                    if (!requested) {
                        pendingFocusContent = true
                    }
                }
                val moveDownFromPendingTab: (TvTab?) -> Unit = { pendingTab ->
                    if (pendingTab != null && pendingTab != state.tab) {
                        pendingFocusContent = true
                        vm.selectTab(pendingTab)
                    } else {
                        moveDownToContent()
                    }
                }
                val moveUpToDock: () -> Unit = {
                    val requested = runCatching { dockFocusRequesters[activeDockIdx].requestFocus() }.isSuccess
                    if (!requested) {
                        focusManager.moveFocus(FocusDirection.Up)
                    }
                }

                val slideOffsetPx = with(density) { 26f.toDp().roundToPx() }
                val transitionEase = remember { CubicBezierEasing(0.18f, 1f, 0.30f, 1f) }
                val screenMs = state.focusAnimStyle.screenDurationMs().coerceAtLeast(240)
                var showAppearanceDialog by remember { mutableStateOf(false) }

                LaunchedEffect(state.tab) {
                    showAppearanceDialog = false
                }

                CompositionLocalProvider(LocalFocusAnimStyle provides state.focusAnimStyle) {
                    // Truly isolated backdrop host: D-pad card focus NEVER recomposes dock or screens!
                    IsolatedAuraBackdrop(
                        backdropUrlFlow = vm.backdropArtworkUrl,
                        fallbackUrl = state.currentTrack?.artworkUrl,
                        appearance = state.appAppearance,
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .focusProperties {
                                canFocus = !state.showNowPlaying && state.activeDetail == null && state.activeArtist == null && !showAppearanceDialog
                            },
                    ) {
                        AppleTvTopNavBar(
                            activeTab = state.tab,
                            hasTrack = state.currentTrack != null,
                            isPlaying = state.isPlaying,
                            dockFocusRequesters = dockFocusRequesters,
                            onMoveDownToContent = moveDownFromPendingTab,
                            onSelect = vm::selectTab,
                            onOpenNowPlaying = vm::openNowPlaying,
                        )

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AnimatedContent(
                                targetState = state.tab,
                                transitionSpec = {
                                    val fromIdx = dockIndexForTab(initialState)
                                    val toIdx = dockIndexForTab(targetState)
                                    val dir = if (toIdx >= fromIdx) 1 else -1
                                    val enterMs = screenMs + 60
                                    val exitMs = (screenMs * 0.72f).toInt().coerceAtLeast(150)
                                    val enterSlide = tween<IntOffset>(durationMillis = enterMs, easing = transitionEase)
                                    val exitSlide = tween<IntOffset>(durationMillis = exitMs, easing = transitionEase)
                                    val enterFade = tween<Float>(durationMillis = (enterMs * 0.80f).toInt(), delayMillis = 25, easing = transitionEase)
                                    val exitFade = tween<Float>(durationMillis = (exitMs * 0.85f).toInt(), easing = transitionEase)
                                    val enterScale = tween<Float>(durationMillis = enterMs, easing = transitionEase)
                                    val exitScale = tween<Float>(durationMillis = exitMs, easing = transitionEase)
                                    (fadeIn(enterFade) +
                                        slideInHorizontally(enterSlide) { dir * slideOffsetPx } +
                                        scaleIn(initialScale = 0.975f, animationSpec = enterScale)) togetherWith
                                        (fadeOut(exitFade) +
                                            slideOutHorizontally(exitSlide) { -dir * (slideOffsetPx * 2 / 3) } +
                                            scaleOut(targetScale = 0.985f, animationSpec = exitScale))
                                },
                                label = "tabSwitch",
                            ) { tab ->
                                when (tab) {
                                    TvTab.LISTEN_NOW -> ListenNowScreen(
                                        state = state,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list) },
                                        onOpenMusicItem = vm::openMusicItem,
                                        onCardFocused = vm::onCardFocused,
                                        entryFocusRequester = contentEntryFocus,
                                        onMoveUpToDock = moveUpToDock,
                                    )
                                    TvTab.BROWSE -> BrowseScreen(
                                        state = state,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list) },
                                        onOpenMusicItem = vm::openMusicItem,
                                        onCardFocused = vm::onCardFocused,
                                        entryFocusRequester = contentEntryFocus,
                                        onMoveUpToDock = moveUpToDock,
                                    )
                                    TvTab.RADIO -> RadioScreen(
                                        state = state,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list) },
                                        onCardFocused = vm::onCardFocused,
                                        onRefresh = vm::loadHome,
                                    )
                                    TvTab.LIBRARY -> LibraryScreen(
                                        state = state,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list) },
                                        onOpenMusicItem = vm::openMusicItem,
                                        onCardFocused = vm::onCardFocused,
                                        onOpenSignIn = openSignIn,
                                        onPlayDirectUrl = vm::playDirectUrl,
                                        entryFocusRequester = contentEntryFocus,
                                        onMoveUpToDock = moveUpToDock,
                                    )
                                    TvTab.NOW_PLAYING -> NowPlayingTabPreview(
                                        state = state,
                                        onTogglePlay = vm::togglePlayPause,
                                        onNext = vm::skipNext,
                                        onOpenFullPlayer = vm::openNowPlaying,
                                        onGoHome = {
                                            vm.selectTab(TvTab.LISTEN_NOW)
                                            runCatching { dockFocusRequesters[0].requestFocus() }
                                        },
                                        entryFocusRequester = contentEntryFocus,
                                        onMoveUpToDock = moveUpToDock,
                                    )
                                    TvTab.REPOS -> ReposScreen(
                                        state = state,
                                        onAddRepo = vm::addRepo,
                                        onToggleRepo = vm::toggleRepo,
                                        onRemoveRepo = vm::removeRepo,
                                        onTestRepo = vm::testRepo,
                                        onTogglePhoneServer = vm::togglePhoneServer,
                                    )
                                    TvTab.SEARCH -> SearchScreen(
                                        state = state,
                                        onQueryChange = vm::updateSearchQuery,
                                        onFilterChange = vm::setSearchFilter,
                                        onYtKindChange = vm::setYtSearchKind,
                                        onSearch = vm::runSearch,
                                        onPlayTrack = { t, list -> vm.playFromList(t, list) },
                                        onOpenMusicItem = vm::openMusicItem,
                                        onCardFocused = vm::onCardFocused,
                                        entryFocusRequester = contentEntryFocus,
                                        onMoveUpToDock = moveUpToDock,
                                    )
                                    TvTab.SETTINGS -> SettingsScreen(
                                        state = state,
                                        onSignInGoogle = openSignIn,
                                        onOpenWebLogin = ::launchYtWebLogin,
                                        onSignOutGoogle = vm::signOutYt,
                                        onClearTaste = vm::clearTaste,
                                        onAddRepo = vm::addRepo,
                                        onToggleRepo = vm::toggleRepo,
                                        onRemoveRepo = vm::removeRepo,
                                        onTestRepo = vm::testRepo,
                                        onTogglePhoneServer = vm::togglePhoneServer,
                                        onClearCache = vm::clearImageCache,
                                        onReloadHome = vm::loadHome,
                                        onToggleAutoplay = vm::toggleAutoplay,
                                        onSetFocusAnimStyle = vm::setFocusAnimStyle,
                                        onOpenAppearance = { showAppearanceDialog = true },
                                        entryFocusRequester = contentEntryFocus,
                                        onMoveUpToDock = moveUpToDock,
                                    )
                                }
                            }
                        }
                    }
                }
                }

                // Centered tvOS Appearance Picker Overlay (Artwork / Midnight / Pure Black)
                if (showAppearanceDialog) {
                    CompositionLocalProvider(LocalFocusAnimStyle provides state.focusAnimStyle) {
                        AppearancePickerOverlay(
                            current = state.appAppearance,
                            onSelect = vm::setAppAppearance,
                            onDismiss = {
                                showAppearanceDialog = false
                                pendingFocusContent = true
                            },
                        )
                    }
                }

                // Retain last overlay snapshot cleanly across exit animation (zero pop-out flash!)
                var lastArtist by remember { mutableStateOf(state.activeArtist) }
                if (state.activeArtist != null) lastArtist = state.activeArtist
                val showArtist = state.activeArtist != null && state.activeDetail == null && !state.showNowPlaying
                AnimatedVisibility(
                    visible = showArtist,
                    enter = fadeIn(tween(240, easing = transitionEase)) +
                        scaleIn(initialScale = 0.97f, animationSpec = tween(290, easing = transitionEase)) +
                        slideInVertically(tween(290, easing = transitionEase)) { it / 28 },
                    exit = fadeOut(tween(170, easing = transitionEase)) +
                        scaleOut(targetScale = 0.98f, animationSpec = tween(180, easing = transitionEase)),
                ) {
                    val artist = lastArtist ?: return@AnimatedVisibility
                    CompositionLocalProvider(LocalFocusAnimStyle provides state.focusAnimStyle) {
                        ArtistDetailOverlay(
                            detail = artist,
                            isLoading = state.isLoadingArtist,
                            isFavorite = artist.browseId in state.favoriteArtists,
                            onClose = vm::closeArtist,
                            onToggleFavorite = { vm.toggleFavoriteArtist(artist.browseId) },
                            onPlayTrack = { t, list -> vm.playFromList(t, list, openPlayer = true) },
                            onOpenMusicItem = vm::openMusicItem,
                            appearance = state.appAppearance,
                        )
                    }
                }

                // Album / Playlist Detail Overlay with silky spatial depth transition
                var lastDetail by remember { mutableStateOf(state.activeDetail) }
                if (state.activeDetail != null) lastDetail = state.activeDetail
                val showDetail = state.activeDetail != null && !state.showNowPlaying
                AnimatedVisibility(
                    visible = showDetail,
                    enter = fadeIn(tween(240, easing = transitionEase)) +
                        scaleIn(initialScale = 0.97f, animationSpec = tween(290, easing = transitionEase)) +
                        slideInVertically(tween(290, easing = transitionEase)) { it / 28 },
                    exit = fadeOut(tween(170, easing = transitionEase)) +
                        scaleOut(targetScale = 0.98f, animationSpec = tween(180, easing = transitionEase)),
                ) {
                    val detail = lastDetail ?: return@AnimatedVisibility
                    CompositionLocalProvider(LocalFocusAnimStyle provides state.focusAnimStyle) {
                        AlbumDetailOverlay(
                            detail = detail,
                            isLoading = state.isLoadingDetail,
                            onClose = vm::closeDetail,
                            onPlayTrack = { t, list -> vm.playFromList(t, list, openPlayer = true) },
                            appearance = state.appAppearance,
                        )
                    }
                }

                // Iconic Full-Screen Cover Flow Now Playing (exact Reference Image 2!)
                AnimatedVisibility(
                    visible = state.showNowPlaying && state.currentTrack != null,
                    enter = fadeIn(tween(240)) +
                        slideInVertically(spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)) { it / 8 } +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(260)),
                    exit = fadeOut(tween(180)) +
                        slideOutVertically(tween(220)) { it / 10 } +
                        scaleOut(targetScale = 0.96f, animationSpec = tween(180)),
                ) {
                    CompositionLocalProvider(LocalFocusAnimStyle provides state.focusAnimStyle) {
                        NowPlayingOverlay(
                            state = state,
                            onClose = vm::closeNowPlaying,
                            onTogglePlay = vm::togglePlayPause,
                            onNext = vm::skipNext,
                            onPrev = vm::skipPrev,
                            onSeekBy = vm::seekBy,
                            onToggleShuffle = vm::toggleShuffle,
                            onCycleRepeat = vm::cycleRepeat,
                            onToggleAutoplay = vm::toggleAutoplay,
                            onToggleLike = vm::toggleLike,
                            onSelectTrack = { t, list -> vm.playFromList(t, list, openPlayer = true) },
                            onOpenExternalYt = vm::openExternalYtMusic,
                            onViewAlbum = vm::openAlbumForTrack,
                            onViewArtist = vm::openArtistForTrack,
                            onStartRadio = vm::startSongRadio,
                        )
                    }
                }

                // BitChord-style "Who's listening?" Profile Picker + QR Auth Server + Device Code Flow!
                if (showYtConnectDialog) {
                    YtConnectDialog(
                        state = state,
                        onRetryCode = vm::startGoogleDeviceSignIn,
                        onOpenWebLogin = ::launchYtWebLogin,
                        onOpenDeviceBrowser = {
                            openUrlInBrowser(state.deviceSignInUrl.ifBlank { "https://www.google.com/device" })
                        },
                        onOpenSettings = { vm.selectTab(TvTab.SETTINGS) },
                        onSignOut = vm::signOutYt,
                        onDismiss = {
                            vm.cancelGoogleDeviceSignIn()
                            showYtConnectDialog = false
                        },
                    )
                }

                // Toast pill (moves cleanly to top-center when Now Playing is open)
                AnimatedVisibility(
                    visible = state.toast != null,
                    enter = fadeIn(tween(180)) + slideInVertically { if (state.showNowPlaying) -it else it },
                    exit = fadeOut(tween(160)) + slideOutVertically { if (state.showNowPlaying) -it else it },
                    modifier = Modifier
                        .align(if (state.showNowPlaying) Alignment.TopCenter else Alignment.BottomCenter)
                        .padding(
                            top = if (state.showNowPlaying) 66.dp else 0.dp,
                            bottom = if (state.showNowPlaying) 0.dp else 22.dp,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xE81C1C22), RoundedCornerShape(percent = 50))
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Text(state.toast.orEmpty(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

private fun dockIndexForTab(tab: TvTab): Int = when (tab) {
    TvTab.LISTEN_NOW -> 0
    TvTab.BROWSE -> 1
    TvTab.LIBRARY -> 2
    TvTab.NOW_PLAYING -> 3
    TvTab.SEARCH -> 4
    TvTab.SETTINGS -> 5
    else -> 0
}

private fun dockTabForIndex(idx: Int): TvTab = when (idx) {
    0 -> TvTab.LISTEN_NOW
    1 -> TvTab.BROWSE
    2 -> TvTab.LIBRARY
    3 -> TvTab.NOW_PLAYING
    4 -> TvTab.SEARCH
    5 -> TvTab.SETTINGS
    else -> TvTab.LISTEN_NOW
}

/**
 * Apple Music on tvOS Floating Top Navigation Dock
 * - 55"-proportional height: clamp(56px, 3.8vw, 72px) (72px on 1920x1080 TV)
 * - Focus-driven auto-switching with 100ms debounce (no OK required!)
 * - ONE shared sliding pill measuring exact offsetLeft / offsetWidth in real time
 * - Animates GPU translateX + width over 320ms cubic-bezier(0.22, 1, 0.36, 1)
 * - Search & Settings icon tabs smoothly morph the shared pill into a circle
 */
@Composable
private fun IsolatedAuraBackdrop(
    backdropUrlFlow: kotlinx.coroutines.flow.StateFlow<String?>,
    fallbackUrl: String?,
    appearance: com.soundwave.tv.ui.AppAppearance,
    content: @Composable BoxScope.() -> Unit,
) {
    val focusedUrl by backdropUrlFlow.collectAsState()
    AppleAuraBackdrop(
        artworkUrl = focusedUrl ?: fallbackUrl,
        animateDrift = false,
        intensity = 0.24f,
        appearance = appearance,
        content = content,
    )
}

@Composable
private fun AppleTvTopNavBar(
    activeTab: TvTab,
    hasTrack: Boolean,
    isPlaying: Boolean,
    dockFocusRequesters: List<FocusRequester>,
    onMoveDownToContent: (TvTab?) -> Unit,
    onSelect: (TvTab) -> Unit,
    onOpenNowPlaying: () -> Unit,
) {
    val activeIdx = dockIndexForTab(activeTab)
    var focusedIdx by remember { mutableIntStateOf(-1) }
    val targetIdx = if (focusedIdx >= 0) focusedIdx else activeIdx

    // Guarantee live D-pad focus on the dock from launch
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(260L)
        runCatching { dockFocusRequesters[activeIdx].requestFocus() }.let {}
    }

    // Focus-driven auto-switching with 100ms debounce so fast scrubbing glides past intermediate tabs cleanly
    LaunchedEffect(focusedIdx) {
        if (focusedIdx < 0) return@LaunchedEffect
        val targetTab = dockTabForIndex(focusedIdx)
        if (targetTab == activeTab) return@LaunchedEffect
        kotlinx.coroutines.delay(100L)
        onSelect(targetTab)
    }

    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val screenWidthPx = with(density) { config.screenWidthDp.dp.toPx() }
    val dockHeightPx = (screenWidthPx * 0.030f).coerceIn(48f, 58f)
    val dockPadVPx = 4
    val pillHeightPx = (dockHeightPx.roundToInt() - dockPadVPx * 2).coerceAtLeast(36)
    val dockPadHPx = 5
    val itemGapPx = (dockHeightPx * 0.14f).roundToInt().coerceAtLeast(6)

    val dockHeightDp = with(density) { dockHeightPx.toDp() }
    val dockRowHeightDp = with(density) { (dockHeightPx + 22f).toDp() }
    val dockPadVDp = with(density) { dockPadVPx.toDp() }
    val dockPadHDp = with(density) { dockPadHPx.toDp() }
    val pillHeightDp = with(density) { pillHeightPx.toDp() }
    val itemGapDp = with(density) { itemGapPx.toDp() }
    val textSizeSp = with(density) { (dockHeightPx * 0.34f).toSp() }
    val textPadHDp = with(density) { (dockHeightPx * 0.36f).toDp() }
    val iconSizeDp = with(density) { (dockHeightPx * 0.38f).toDp() }
    val eqHeightDp = with(density) { (dockHeightPx * 0.24f).toDp() }
    val logoSizeDp = with(density) { (dockHeightPx * 0.60f).toDp() }

    // Soft translucent light-frosted capsule matching user's reference (inherits ambient color cleanly!)
    val dockFrostedFill = remember { Color.White.copy(alpha = 0.14f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp, start = 40.dp, end = 40.dp)
            .height(dockRowHeightDp),
    ) {
        // Left: Redesigned SoundWave brand logo (optically aligned with compact dock)
        Image(
            painter = painterResource(id = R.drawable.pulsecord_logo),
            contentDescription = "SoundWave",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(logoSizeDp)
                .align(Alignment.CenterStart)
                .softDropShadow(
                    color = Color.Black,
                    alpha = 0.40f,
                    cornerRadius = 7.dp,
                    blurRadius = 8.dp,
                    offsetY = 2.dp,
                ),
        )

        // Soft Translucent Frosted Capsule Dock (uniform inner padding around slim white focus pill)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .height(dockHeightDp)
                .background(dockFrostedFill, CircleShape)
                .padding(horizontal = dockPadHDp, vertical = dockPadVDp),
        ) {
            // Fixed-height row of popup focus cards (zero clipping, zero vertical jitter)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemGapDp),
                modifier = Modifier
                    .fillMaxHeight()
                    .graphicsLayer { clip = false }
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown) {
                            val pending = if (focusedIdx >= 0) dockTabForIndex(focusedIdx) else null
                            onMoveDownToContent(pending)
                            true
                        } else {
                            false
                        }
                    },
            ) {
                DockTextItem(
                    label = "Home",
                    isActive = activeIdx == 0,
                    isFocused = focusedIdx == 0,
                    itemHeight = pillHeightDp,
                    textSizeSp = textSizeSp,
                    horizontalPad = textPadHDp,
                    eqHeight = eqHeightDp,
                    onFocusChanged = { if (it) focusedIdx = 0 else if (focusedIdx == 0) focusedIdx = -1 },
                    onClick = { onSelect(TvTab.LISTEN_NOW) },
                    modifier = Modifier.focusRequester(dockFocusRequesters[0]),
                )
                DockTextItem(
                    label = "Explore",
                    isActive = activeIdx == 1,
                    isFocused = focusedIdx == 1,
                    itemHeight = pillHeightDp,
                    textSizeSp = textSizeSp,
                    horizontalPad = textPadHDp,
                    eqHeight = eqHeightDp,
                    onFocusChanged = { if (it) focusedIdx = 1 else if (focusedIdx == 1) focusedIdx = -1 },
                    onClick = { onSelect(TvTab.BROWSE) },
                    modifier = Modifier.focusRequester(dockFocusRequesters[1]),
                )
                DockTextItem(
                    label = "Library",
                    isActive = activeIdx == 2,
                    isFocused = focusedIdx == 2,
                    itemHeight = pillHeightDp,
                    textSizeSp = textSizeSp,
                    horizontalPad = textPadHDp,
                    eqHeight = eqHeightDp,
                    onFocusChanged = { if (it) focusedIdx = 2 else if (focusedIdx == 2) focusedIdx = -1 },
                    onClick = { onSelect(TvTab.LIBRARY) },
                    modifier = Modifier.focusRequester(dockFocusRequesters[2]),
                )
                DockTextItem(
                    label = "Now Playing",
                    isActive = activeIdx == 3,
                    isFocused = focusedIdx == 3,
                    itemHeight = pillHeightDp,
                    textSizeSp = textSizeSp,
                    horizontalPad = textPadHDp,
                    eqHeight = eqHeightDp,
                    showEqualizer = isPlaying,
                    onFocusChanged = { if (it) focusedIdx = 3 else if (focusedIdx == 3) focusedIdx = -1 },
                    onClick = {
                        if (hasTrack) onOpenNowPlaying() else onSelect(TvTab.NOW_PLAYING)
                    },
                    modifier = Modifier.focusRequester(dockFocusRequesters[3]),
                )
                DockIconItem(
                    icon = Icons.Outlined.Search,
                    isActive = activeIdx == 4,
                    isFocused = focusedIdx == 4,
                    itemSize = pillHeightDp,
                    iconSize = iconSizeDp,
                    onFocusChanged = { if (it) focusedIdx = 4 else if (focusedIdx == 4) focusedIdx = -1 },
                    onClick = { onSelect(TvTab.SEARCH) },
                    modifier = Modifier.focusRequester(dockFocusRequesters[4]),
                )
                DockIconItem(
                    icon = Icons.Outlined.Settings,
                    iconResId = R.drawable.ic_settings_gear,
                    rotateOnFocusDeg = 30f,
                    isActive = activeIdx == 5,
                    isFocused = focusedIdx == 5,
                    itemSize = pillHeightDp,
                    iconSize = iconSizeDp,
                    onFocusChanged = { if (it) focusedIdx = 5 else if (focusedIdx == 5) focusedIdx = -1 },
                    onClick = { onSelect(TvTab.SETTINGS) },
                    modifier = Modifier.focusRequester(dockFocusRequesters[5]),
                )
            }
        }
    }
}

@Composable
private fun DockTextItem(
    label: String,
    isActive: Boolean,
    isFocused: Boolean,
    itemHeight: androidx.compose.ui.unit.Dp,
    textSizeSp: androidx.compose.ui.unit.TextUnit,
    horizontalPad: androidx.compose.ui.unit.Dp,
    eqHeight: androidx.compose.ui.unit.Dp,
    showEqualizer: Boolean = false,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    // Subtle pop-out: white pill sits slightly bigger than the frosted dock (~1.5dp past top & bottom)
    val expandX = 3.dp
    val expandY = 3.5.dp
    val focusT = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "dockCardFocusT",
    )
    val contentScale = animateFloatAsState(
        targetValue = if (isFocused) 1.025f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "dockCardScale",
    )
    val cardBg by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isActive -> Color.White.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 170, easing = AppleSprings.ScreenEase),
        label = "dockCardBg",
    )
    val textColor by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            isFocused -> Color(0xFF101014)
            isActive -> Color.White
            else -> Color.White.copy(alpha = 0.90f)
        },
        animationSpec = tween(durationMillis = 170, easing = AppleSprings.ScreenEase),
        label = "dockTxtColor",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .zIndex(if (isFocused) 2f else if (isActive) 1f else 0f)
            .height(itemHeight)
            .softDropShadow(
                color = Color.Black,
                cornerRadius = itemHeight / 2 + expandY,
                blurRadius = 9.dp,
                offsetY = 3.dp,
                spread = expandY,
                alphaProvider = { (0.34f * focusT.value).coerceIn(0f, 1f) },
            )
            .drawBehind {
                val t = focusT.value.coerceAtLeast(0f)
                if (cardBg.alpha > 0.005f) {
                    val ex = expandX.toPx() * t
                    val ey = expandY.toPx() * t
                    val w = size.width + ex * 2f
                    val h = size.height + ey * 2f
                    drawRoundRect(
                        color = cardBg,
                        topLeft = Offset(-ex, -ey),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
                    )
                }
            }
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = horizontalPad),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.graphicsLayer {
                val s = contentScale.value
                scaleX = s
                scaleY = s
            },
        ) {
            if (showEqualizer) {
                MiniEqualizer(
                    isPlaying = true,
                    color = if (isFocused) PulseColors.Accent else if (isActive) Color.White else PulseColors.AccentSoft,
                    modifier = Modifier.height(eqHeight),
                )
            }
            // Fixed SemiBold weight prevents horizontal width jitter during tab switches
            Text(
                text = label,
                color = textColor,
                fontSize = textSizeSp,
                lineHeight = textSizeSp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DockIconItem(
    icon: ImageVector,
    isActive: Boolean,
    isFocused: Boolean,
    itemSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconResId: Int? = null,
    rotateOnFocusDeg: Float = 0f,
) {
    val interaction = remember { MutableInteractionSource() }
    val animStyle = LocalFocusAnimStyle.current
    val expand = 3.5.dp
    val focusT = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "dockIconFocusT",
    )
    val contentScale = animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "dockIconScale",
    )
    val iconRotation = animateFloatAsState(
        targetValue = if (isFocused) rotateOnFocusDeg else 0f,
        animationSpec = animStyle.focusFloatSpec(),
        label = "dockIconRot",
    )
    val cardBg by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isActive -> Color.White.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 170, easing = AppleSprings.ScreenEase),
        label = "dockIconBg",
    )
    val iconTint by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            isFocused -> Color(0xFF101014)
            isActive -> Color.White
            else -> Color.White.copy(alpha = 0.90f)
        },
        animationSpec = tween(durationMillis = 170, easing = AppleSprings.ScreenEase),
        label = "dockIconTint",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .zIndex(if (isFocused) 2f else if (isActive) 1f else 0f)
            .size(itemSize)
            .softDropShadow(
                color = Color.Black,
                cornerRadius = itemSize / 2 + expand,
                blurRadius = 9.dp,
                offsetY = 3.dp,
                spread = expand,
                alphaProvider = { (0.34f * focusT.value).coerceIn(0f, 1f) },
            )
            .drawBehind {
                val t = focusT.value.coerceAtLeast(0f)
                if (cardBg.alpha > 0.005f) {
                    val e = expand.toPx() * t
                    val w = size.width + e * 2f
                    val h = size.height + e * 2f
                    drawRoundRect(
                        color = cardBg,
                        topLeft = Offset(-e, -e),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
                    )
                }
            }
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        val iconMod = Modifier
            .size(iconSize)
            .graphicsLayer {
                val s = contentScale.value
                scaleX = s
                scaleY = s
                if (rotateOnFocusDeg != 0f) rotationZ = iconRotation.value
            }
        if (iconResId != null) {
            Icon(
                painter = painterResource(id = iconResId),
                contentDescription = null,
                tint = iconTint,
                modifier = iconMod,
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = iconMod,
            )
        }
    }
}

/**
 * Inline Now Playing tab view so D-pad auto-switching onto "Now Playing" glides smoothly
 * WITHOUT hiding the pinned top dock or trapping focus.
 * Pressing OK on the dock tab or "Full Player" opens the immersive 3-state NowPlayingOverlay.
 */
@Composable
private fun NowPlayingTabPreview(
    state: com.soundwave.tv.viewmodel.UiState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    onGoHome: () -> Unit,
    entryFocusRequester: FocusRequester,
    onMoveUpToDock: () -> Unit,
) {
    val track = state.currentTrack
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 20.dp)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                    onMoveUpToDock()
                    true
                } else {
                    false
                }
            },
    ) {
        if (track == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(44.dp),
                    )
                }
                Text(
                    text = "Nothing Playing",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Pick any track from Home, Explore, or Library to play.",
                    color = PulseColors.TextSecondary,
                    fontSize = 14.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                TvFocusable(
                    onClick = onGoHome,
                    shape = RoundedCornerShape(percent = 50),
                    containerColor = Color.White.copy(alpha = 0.14f),
                    focusedColor = Color.White,
                    focusedBorderColor = Color.Transparent,
                    idleBorderColor = Color.Transparent,
                    scaleOnFocus = 1.04f,
                    liftOnFocus = 0.dp,
                    modifier = Modifier
                        .focusRequester(entryFocusRequester)
                        .height(40.dp),
                ) { focused ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                    ) {
                        Text(
                            text = "Browse Home",
                            color = if (focused) Color.Black else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        } else {
            val progress = if (state.durationMs > 0L) {
                (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(42.dp),
                modifier = Modifier.fillMaxWidth(0.84f),
            ) {
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .softDropShadow(
                            color = Color.Black,
                            alpha = 0.80f,
                            cornerRadius = 18.dp,
                            blurRadius = 26.dp,
                            offsetY = 12.dp,
                        ),
                ) {
                    NetImage(
                        url = track.artworkUrl,
                        maxPx = 560,
                        shape = RoundedCornerShape(18.dp),
                        iconSize = 56.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (state.isPlaying) "NOW PLAYING" else "PAUSED",
                        color = PulseColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = com.soundwave.tv.data.formatArtistAlbumLine(
                            title = track.title,
                            artist = track.artist,
                            album = track.album,
                        ).ifBlank { "YouTube Music" },
                        color = PulseColors.TextSecondary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TvFocusable(
                            onClick = onTogglePlay,
                            shape = RoundedCornerShape(percent = 50),
                            containerColor = Color.White.copy(alpha = 0.16f),
                            focusedColor = Color.White,
                            focusedBorderColor = Color.Transparent,
                            idleBorderColor = Color.Transparent,
                            scaleOnFocus = 1.05f,
                            liftOnFocus = 0.dp,
                            modifier = Modifier
                                .focusRequester(entryFocusRequester)
                                .height(42.dp),
                        ) { focused ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 20.dp),
                            ) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (focused) Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (state.isPlaying) "Pause" else "Play",
                                    color = if (focused) Color.Black else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        TvFocusable(
                            onClick = onOpenFullPlayer,
                            shape = RoundedCornerShape(percent = 50),
                            containerColor = Color.White.copy(alpha = 0.14f),
                            focusedColor = Color.White,
                            focusedBorderColor = Color.Transparent,
                            idleBorderColor = Color.Transparent,
                            scaleOnFocus = 1.05f,
                            liftOnFocus = 0.dp,
                            modifier = Modifier.height(42.dp),
                        ) { focused ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = null,
                                    tint = if (focused) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Full Player",
                                    color = if (focused) Color.Black else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        TvFocusable(
                            onClick = onNext,
                            shape = CircleShape,
                            containerColor = Color.White.copy(alpha = 0.14f),
                            focusedColor = Color.White,
                            focusedBorderColor = Color.Transparent,
                            idleBorderColor = Color.Transparent,
                            scaleOnFocus = 1.06f,
                            liftOnFocus = 0.dp,
                            modifier = Modifier.size(42.dp),
                        ) { focused ->
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = if (focused) Color.Black else Color.White,
                                modifier = Modifier.size(20.dp).align(Alignment.Center),
                            )
                        }
                    }
                }
            }
        }
    }
}
