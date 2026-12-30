# SoundWave Mobile

Touch-first portrait Android app for **SoundWave**, built with Jetpack Compose and Media3.

## App Info

- **App Name:** SoundWave
- **Application ID:** `com.pulsecord.mobile`
- **Version:** `2.4.0` (`versionCode = 27`)
- **SDK:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 37`
- **Orientation:** Portrait (`MainActivity`, `YtSignInActivity`)

## Key Features

- **Navigation:** Spacious 3-tab dock (`Home`, `Explore`, `Library`) with a detached `Search` action and Liquid Glass styling (`LiquidGlassDock.kt`)
- **Now Playing:** Floating mini-player with live progress ticker and full-screen player with swipe-down dismiss, scrubbing, tap-to-seek synced lyrics, and Up Next queue
- **Adaptive Visuals:** Obsidian & Liquid Glass theme with `Artwork`, `Midnight`, and `Pure Black` backdrops
- **Account & Customization:** Optional YouTube sign-in (`YtSignInActivity`), favorite artists, playlist import, autoplay toggle, custom source manager, and cache controls
- **Background Playback:** Media3 `MediaSessionService` foreground playback with notification controls

## Source Layout

```text
mobile/app/src/main/java/com/pulsecord/mobile/
├── MainActivity.kt              # Edge-to-edge host, floating dock, mini-player, back stack
├── PulseCordApp.kt              # Application setup
├── YtSignInActivity.kt          # Portrait WebView sign-in flow
├── data/
│   ├── FastImageCache.kt
│   ├── GoogleDeviceAuth.kt
│   ├── LyricsClient.kt
│   ├── Models.kt
│   ├── MusicSources.kt
│   ├── NetworkAndStore.kt
│   ├── PhoneConfigServer.kt
│   └── YouTubeMusicRepository.kt
├── playback/
│   ├── PlaybackService.kt
│   └── YouTubeEmbedAudioPlayer.kt
├── ui/
│   ├── LiquidGlassDock.kt       # Optical glass bottom navigation dock
│   ├── MainScreens.kt           # Home, Explore (incl. Radio), Library, Search
│   ├── PlayerAndDetail.kt       # Mini-player, full-screen player, album sheet
│   ├── SettingsScreen.kt        # Account, appearance, playback, sources, cache
│   └── ThemeAndKit.kt           # Colors, adaptive backdrops, shared components
└── viewmodel/
    └── MainViewModel.kt
```

## Build

```bash
cd mobile
gradle :app:assembleRelease --no-daemon
```

The release APK is generated at `app/build/outputs/apk/release/app-release.apk`.

> Note: Release builds currently use the debug signing config for convenient local testing. Configure a dedicated release keystore via environment variables or untracked Gradle properties before publishing binaries.

## Back to Root

- [← SoundWave Monorepo README](../README.md)
