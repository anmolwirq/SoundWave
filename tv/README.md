# SoundWave TV

Landscape, D-pad/remote-first Android TV app for **SoundWave**, built with Jetpack Compose and Media3.

## App Info

- **App Name:** SoundWave TV
- **Application ID:** `com.soundwave.tv`
- **Version:** `1.0.0` (`versionCode = 1`)
- **SDK:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 37`
- **Orientation:** Landscape (`LAUNCHER` + `LEANBACK_LAUNCHER`)

## Key Features

- **Android TV Support:** Leanback launcher banner (`tv_banner.png`), landscape layout, and non-touchscreen compatibility (`touchscreen` not required)
- **Phone Config Server + QR Code:** Built-in LAN configuration server (`PhoneConfigServer.kt`) with an on-screen QR code generator (`QrCode.kt`) for easy setup from a phone
- **Dedicated TV Screens:** Browse, artist pages (`ArtistScreen.kt`), now playing & playback bar (`NowPlayingAndBar.kt`)
- **Account Sign-In:** Landscape WebView sign-in (`YtSignInActivity`) and device auth helper (`GoogleDeviceAuth.kt`)
- **Background Playback:** Media3 `MediaSessionService` foreground playback with YouTube IFrame embed fallback

## Source Layout

```text
tv/app/src/main/java/com/soundwave/tv/
├── MainActivity.kt              # Landscape Leanback host
├── PulseCordApp.kt              # Application setup
├── YtSignInActivity.kt          # Landscape WebView sign-in flow
├── data/
│   ├── FastImageCache.kt
│   ├── GoogleDeviceAuth.kt
│   ├── LyricsClient.kt
│   ├── Models.kt
│   ├── MusicSources.kt
│   ├── NetworkAndStore.kt
│   ├── PhoneConfigServer.kt     # Local HTTP config helper for phone pairing
│   └── YouTubeMusicRepository.kt
├── playback/
│   ├── PlaybackService.kt
│   └── YouTubeEmbedAudioPlayer.kt
├── ui/
│   ├── ArtistScreen.kt
│   ├── NowPlayingAndBar.kt
│   ├── QrCode.kt                # Lightweight QR code renderer for pairing URLs
│   ├── Screens.kt
│   └── ThemeAndKit.kt
└── viewmodel/
    └── MainViewModel.kt
```

## Build

```bash
cd tv
gradle :app:assembleRelease --no-daemon
```

The release APK is generated at `app/build/outputs/apk/release/app-release.apk`.

> Note: Release builds currently use the debug signing config for convenient local testing. Configure a dedicated release keystore via environment variables or untracked Gradle properties before publishing binaries.

## Back to Root

- [← SoundWave Monorepo README](../README.md)
