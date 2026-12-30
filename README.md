# SoundWave

A modern, ad-free Android music streaming suite built with **Jetpack Compose** and **Media3** — featuring dedicated apps for **Mobile** (touch-first, portrait) and **Android TV** (Leanback, D-pad/remote-first, landscape).

## Projects

| Platform | Directory | Application ID | Version | Orientation | Highlights |
| --- | --- | --- | --- | --- | --- |
| **SoundWave Mobile** | [`mobile/`](mobile/) | `com.soundwave.mobile` | `1.0.0` | Portrait | Liquid Glass dock, Home / Explore / Library / Search, floating mini-player, full-screen now playing, synced lyrics, queue & autoplay |
| **SoundWave TV** | [`tv/`](tv/) | `com.soundwave.tv` | `1.0.0` | Landscape (TV) | Android TV Leanback launcher support, D-pad navigation, artist pages, QR code phone config server, full-screen now playing |

## Downloads

Pre-built APKs for both **Mobile** and **Android TV** are available on the [Releases page](https://github.com/anmolwirq/SoundWave/releases/latest):

- `SoundWave-Mobile-v1.0.0.apk` — Android phones & tablets (`com.soundwave.mobile`)
- `SoundWave-TV-v1.0.0.apk` — Android TV & Leanback devices (`com.soundwave.tv`)

## Repository Structure

```text
SoundWave/
├── mobile/          # SoundWave Mobile (Android phones & tablets)
│   ├── README.md
│   ├── app/
│   ├── gradle/
│   └── build.gradle.kts
├── tv/              # SoundWave TV (Android TV & Leanback devices)
│   ├── README.md
│   ├── app/
│   ├── gradle/
│   └── build.gradle.kts
├── .gitignore
└── README.md
```

## Shared Architecture

Both apps share the same core design and technology stack:

- **UI:** Jetpack Compose + Material 3 (`compose-bom` `2026.12.00`, `material3` `1.5.0`)
- **Language & Build:** Kotlin `2.5.0`, Android Gradle Plugin `9.5.3`, Java `17`
- **SDK Targets:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 37`
- **Media Playback:** AndroidX Media3 (`1.9.0` — ExoPlayer, HLS, MediaSession foreground service, OkHttp DataSource) + YouTube IFrame embed fallback
- **Networking & Storage:** OkHttp `4.12.0`, `kotlinx-serialization-json` `1.13.0`, `kotlinx-coroutines-android` `1.10.2`
- **Core Modules** (inside each app's `app/src/main/java/...`):
  - `data/` — Music sources, YouTube Music repository, lyrics client, image cache, device auth, local store, and phone config server
  - `playback/` — `PlaybackService` (Media3 foreground service) and `YouTubeEmbedAudioPlayer`
  - `viewmodel/` — `MainViewModel` managing playback state, queue, and screens
  - `ui/` — Platform-specific Compose UI (touch-optimized for Mobile, D-pad/TV-optimized for TV)

## Getting Started

Each platform is a standalone Gradle project. Open or build either directory independently:

### Build SoundWave Mobile

```bash
cd mobile
gradle :app:assembleRelease --no-daemon
```

### Build SoundWave TV

```bash
cd tv
gradle :app:assembleRelease --no-daemon
```

> Make sure `ANDROID_HOME` (or `local.properties` with `sdk.dir=...`) and **JDK 17+** are configured in your environment. `local.properties` and build outputs are intentionally excluded by `.gitignore`.

## Quick Links

- [SoundWave Mobile Documentation](mobile/README.md)
- [SoundWave TV Documentation](tv/README.md)

## License

This project is licensed under the [MIT License](LICENSE).
