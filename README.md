# Kasiel Player

<p align="center">
  <img src="docs/assets/banner.png" alt="Kasiel Player — your music, your folders, zero duplicates" width="100%">
</p>

<h3 align="center">A tiny, local-first music player for Android.</h3>

<p align="center">
  Reads your whole library, respects the folders you choose,<br>
  and <b>never copies a song</b> just to put it in a playlist.
</p>

<p align="center">
  <a href="https://github.com/andiimdevlp/Kasiel-Player/releases/latest">
    <img src="https://img.shields.io/badge/Download-APK%20%C2%B7%202.6%20MB-FC941C?style=for-the-badge&logo=android&logoColor=white" alt="Download APK">
  </a>
  <a href="https://github.com/andiimdevlp/Kasiel-Player/actions/workflows/android.yml">
    <img src="https://github.com/andiimdevlp/Kasiel-Player/actions/workflows/android.yml/badge.svg" alt="CI">
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8+">
  <img src="https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Compose">
  <img src="https://img.shields.io/badge/Media3-ExoPlayer-1F6FEB" alt="Media3">
  <img src="https://img.shields.io/github/v/release/andiimdevlp/Kasiel-Player?style=flat-square&color=FC941C" alt="Latest release">
  <img src="https://img.shields.io/github/downloads/andiimdevlp/Kasiel-Player/total?style=flat-square&color=FC941C" alt="Downloads">
  <img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="MIT">
</p>

<p align="center">
  <a href="README.pt-BR.md">Português</a> · <b>English</b>
</p>

---

## Why another music player?

Most Android players want an account, a cloud library, or a second copy of every track when you
build a playlist. Kasiel Player takes the opposite route:

- **Local-first.** Your files stay where they are, in the folders you already use.
- **Tiny.** A 2.6 MB APK built with Kotlin, Compose and Media3 — no analytics, ads or accounts.
- **Honest.** Playlists store a reference, not an audio file. The app never creates, moves or
  duplicates music files on your storage.

It is a player for people who already own their music.

## Features

| | |
| --- | --- |
| **Whole-storage library** | Scans every external volume through `MediaStore` — internal storage and SD cards — with title, artist, album, duration and folder. |
| **Folder rules** | Choose exactly which directories are music. System sounds start unchecked, empty selection means nothing, and brand-new folders are picked up automatically. |
| **Playlists without duplicates** | A playlist is a list of logical track keys. Adding one song to ten playlists still means **one audio file** on disk. |
| **Covers, automatically** | Embedded artwork first, then a private cache, then the iTunes Search API and Deezer. Scores title/artist matches and rejects bad results. |
| **Save while it plays** | The **Save** button on the player opens the playlist sheet over the current song. Create a playlist and add the track without interrupting playback. |
| **Delete with consent** | Removes the real audio file through Android's delete-request dialog (`MediaStore.createDeleteRequest`), then cleans up playlist references. |
| **Rename bad filenames** | Fix a wrong download name from the player. The extension is preserved, Android asks for write consent, and the library immediately shows the new name. |
| **In-app updates** | Checks GitHub Releases once a day, shows a version banner and installs the new APK only after verifying its SHA-256, package name and signer certificate. |
| **Midnight dark theme** | Light (`#F2F3F5` / white cards) and a true midnight-gray dark theme (`#171A20`, cards `#1F242C`) — not pure black. Follows the system or your choice. |
| **FFT visualizer, no microphone** | Taps the audio pipeline with a `TeeAudioProcessor` to draw a live 32-band radial spectrum. Fast attack/release, no `RECORD_AUDIO` permission. |
| **Three fixed stage views** | Cover, visualizer, or cover + visualizer. Pick once in the player or in **Style**; the choice stays for every track and after a restart. |
| **Five home-screen widgets** | Cover 2×2, visualizer 2×2, cover 4×2, visualizer 4×2 and cover + queue 4×4, all with playback controls and adaptive colors. |
| **Background playback** | MediaSession service with notification, lock-screen and Bluetooth controls, queue, shuffle and repeat. |
| **Small on purpose** | 2.6 MB release APK. No Hilt, Room, Coil, Navigation, Accompanist or icon pack — SQLite, `LruCache`, hand-drawn vectors and R8. |

## Screenshots

<table>
  <tr>
    <td align="center"><img src="design/screens/08-now-playing-dark.png" width="300" alt="Now playing with cover art (dark)"><br><sub><b>Now playing</b> · cover</sub></td>
    <td align="center"><img src="design/screens/09-visualizer-dark.png" width="300" alt="Live FFT visualizer (dark)"><br><sub><b>Now playing</b> · FFT visualizer</sub></td>
    <td align="center"><img src="design/screens/01-library-light.png" width="300" alt="Music library (light)"><br><sub><b>Library</b> · light</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/07-library-dark.png" width="300" alt="Music library (dark)"><br><sub><b>Library</b> · midnight dark</sub></td>
    <td align="center"><img src="design/screens/02-folders-light.png" width="300" alt="Music folders"><br><sub><b>Music folders</b></sub></td>
    <td align="center"><img src="design/screens/11-add-to-playlist-dark.png" width="300" alt="Add current track to a playlist"><br><sub><b>Save to playlist</b> while playing</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/03-playlists-light.png" width="300" alt="Playlists"><br><sub><b>Playlists</b></sub></td>
    <td align="center"><img src="design/screens/10-queue-dark.png" width="300" alt="Queue"><br><sub><b>Queue</b></sub></td>
    <td align="center"><img src="design/screens/06-settings-dark.png" width="300" alt="Settings"><br><sub><b>Settings</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/16-update-banner.png" width="300" alt="Update banner in the library"><br><sub><b>Update</b> · banner</sub></td>
    <td align="center"><img src="design/screens/17-update-sheet.png" width="300" alt="Update sheet with release notes and verified download"><br><sub><b>Update</b> · verified download</sub></td>
    <td align="center"><img src="design/screens/18-updates-settings.png" width="300" alt="Updates section in Settings"><br><sub><b>Updates</b> · settings</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/19-rename-action.png" width="300" alt="Rename file action in the track menu"><br><sub><b>Rename</b> · track menu</sub></td>
    <td align="center"><img src="design/screens/20-rename-dialog.png" width="300" alt="Rename dialog preserving the extension"><br><sub><b>Rename</b> · file name</sub></td>
    <td align="center"><img src="design/screens/21-rename-result.png" width="300" alt="Library showing the renamed track"><br><sub><b>Rename</b> · updated library</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/22-art-cover.png" width="300" alt="Player showing only the album cover"><br><sub><b>Stage</b> · cover</sub></td>
    <td align="center"><img src="design/screens/23-art-visualizer.png" width="300" alt="Player showing only the live FFT visualizer"><br><sub><b>Stage</b> · visualizer</sub></td>
    <td align="center"><img src="design/screens/24-art-cover-visualizer.png" width="300" alt="Player showing cover in the center and visualizer around it"><br><sub><b>Stage</b> · cover + visualizer</sub></td>
  </tr>
</table>

## Widgets

Five separate models, each with its own size, preview and provider in the widget picker:

| Model | Size | Contents |
| --- | --- | --- |
| **Cover** | 2×2 | album art, title/artist, play/pause |
| **Visualizer** | 2×2 | live-style wave art, title/artist, play/pause |
| **Cover + controls** | 4×2 | cover, title/artist, progress, previous/play/next |
| **Visualizer + controls** | 4×2 | wave art, title/artist, progress, previous/play/next |
| **Cover + queue** | 4×4 | large cover header, title/artist, progress, controls and the next track |

All are native `RemoteViews` — no Glance/Compose dependency and no new permission. They follow
the system light/dark theme; the visualizer models keep the dark wave art from the design.

- While the playback service is active, the buttons control the queue without opening the app.
- If the process was restarted and there is no queue, the buttons open the player instead of
  failing silently.
- Cover art comes from the same private cache; tracks without a cover get a deterministic
  mini-wave. The 4×4 model shows “Fim da fila” when there is no next track.
- Design reference: [`design/widget.svg`](design/widget.svg).

| Cover 2×2 | Visualizer 2×2 | Cover 4×2 |
| --- | --- | --- |
| ![Cover 2x2](design/screens/27-widget-small-cover.png) | ![Visualizer 2x2](design/screens/28-widget-small-wave.png) | ![Cover 4x2](design/screens/29-widget-medium-cover.png) |
| **Visualizer 4×2** | **Cover + queue 4×4** | |
| ![Visualizer 4x2](design/screens/30-widget-medium-wave.png) | ![Cover + queue 4x4](design/screens/31-widget-large.png) | |

## Install

**Android 8.0 (API 26) or newer.**

1. Download the latest signed APK from [**Releases**](https://github.com/andiimdevlp/Kasiel-Player/releases/latest)
   or the initial build in [`dist/kasiel-player-1.0.0.apk`](dist/kasiel-player-1.0.0.apk).
2. Allow installation from your browser/file manager when Android asks.
3. Open the app and grant access to music and audio.

Or install over ADB:

```bash
adb install -r Kasiel-Player-<version>.apk
```

Verify the download:

```bash
cd dist && sha256sum -c SHA256SUMS.txt
```

> APKs published from the `Release` branch are signed with the project release key and can update
> each other in place. Builds from forks without signing secrets fall back to the debug keystore.
> This is **not** a Play Store release.

## Automatic updates

On every launch (at most once a day) the app asks GitHub for the latest release:

1. Compares the release version with the installed one.
2. Shows a banner and a system notification when a newer version exists.
3. On **Baixar e instalar**, downloads the APK and checks:
   - the SHA-256 from the release's `SHA256SUMS.txt`;
   - that the APK belongs to `com.kasiel.player`;
   - that it is newer than the installed `versionCode`;
   - that it is signed with the **same certificate** as the installed app.
4. Opens Android's package installer. You can also check manually in **Ajustes → Atualizações**.

Nothing is installed silently: Android always shows its confirmation screen. Downloads are limited
to GitHub HTTPS hosts and discarded if any check fails. Play Protect may ask for an extra
confirmation; choose “Install anyway” only for APKs downloaded from this repository's Releases.

## The no-duplicate promise

This is the core design decision of Kasiel Player:

```
playlist_tracks(playlist_id, track_key, added_at)
                                   └── "external_primary:12345"  (volume:id)
```

- `track_key` is a **logical reference** to a `MediaStore` row.
- There is no path, URI, blob or copy of the audio in the database.
- `PRIMARY KEY (playlist_id, track_key)` makes duplicates impossible, even inside the same playlist.
- The audio file is read through its `content://` URI when it plays.

The schema is verified by an instrumented test that asserts `playlist_tracks` contains exactly
`playlist_id`, `track_key`, `added_at` — no file columns. See
[`PlaylistDbTest.kt`](app/src/androidTest/java/com/kasiel/player/data/db/PlaylistDbTest.kt).

## How it works

```mermaid
flowchart LR
  UI[Compose UI] --> VM[ViewModels]
  VM --> Library[MusicRepository]
  VM --> Cover[CoverRepository]
  VM --> Ctrl[MediaController]
  Library --> Store[(MediaStore)]
  Library --> DB[(SQLite playlists)]
  Cover --> APIs[iTunes · Deezer]
  Ctrl <--> Service[PlaybackService]
  Service --> Player[ExoPlayer]
  Player --> FFT[FFT visualizer]
  Service --> Note[Notification / Bluetooth / Lock screen]
```

- **Library** — `MediaStoreScanner` reads volumes and relative paths; filter and sorting happen in
  memory (`TrackQuery`) so folder toggles are instant.
- **Playlists** — plain `SQLiteOpenHelper`; no Room, no migrations yet.
- **Covers** — memory `LruCache` → private files → embedded art → network; the current
  notification artwork is updated when a cover arrives.
- **Playback** — a `MediaSessionService` owns ExoPlayer; the UI talks to it through `MediaController`.
- **Visualizer** — `TeeAudioProcessor` copies PCM buffers → radix-2 FFT → 32 log bands →
  `VisualizerBus` → Compose Canvas.

Deep dives (in Portuguese): [architecture](docs/ARQUITETURA.md) ·
[permissions & privacy](docs/PERMISSOES.md).

## Build from source

Requirements:

- JDK 17+ (CI and the published APK use JDK 21)
- Android SDK with `platforms;android-37.1` and `build-tools;37.0.0`
- Gradle wrapper included (Gradle 9.4.1)

```bash
git clone https://github.com/andiimdevlp/Kasiel-Player.git
cd Kasiel-Player

./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # 59 JVM tests
./gradlew :app:connectedDebugAndroidTest  # 9 instrumented tests
./gradlew :app:assembleRelease        # minified release APK
```

Output: `app/build/outputs/apk/release/app-release.apk`.

### Release signing

Signing material is never committed. Create a local `keystore.properties` (git-ignored):

```properties
storeFile=app/keystore/my-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Or use `KASIEL_STORE_FILE`, `KASIEL_STORE_PASSWORD`, `KASIEL_KEY_ALIAS`,
`KASIEL_KEY_PASSWORD`. Without either, release builds fall back to the debug keystore and remain
installable, which is handy for forks and CI. See
[`keystore.properties.example`](keystore.properties.example).

### Branching and automatic versions

| Branch | Purpose | What CI does |
| --- | --- | --- |
| `main` | Ongoing development | Unit tests + debug APK artifact. **Never publishes a release.** |
| `Release` | Release line | On every push: builds, tests, signs, creates tag `v1.0.<run_number>`, publishes the GitHub Release and the update feed consumed by the app. |

The version is injected at build time:

```bash
./gradlew :app:assembleRelease -PkasielVersionName=1.0.123 -PkasielVersionCode=123
```

`versionName` becomes `1.0.123`, `versionCode` becomes `123`, and the Release workflow tags the
commit as `v1.0.123`. The app compares that tag with its own `BuildConfig.VERSION_NAME` to decide
whether an update exists. Maintainers: see [`RELEASING.md`](RELEASING.md).

The workflow requires four repository secrets (never committed, never printed):

- `KASIEL_KEYSTORE_BASE64`
- `KASIEL_STORE_PASSWORD`
- `KASIEL_KEY_ALIAS`
- `KASIEL_KEY_PASSWORD`

## Testing

| Suite | Tests | What it covers |
| --- | ---: | --- |
| `TrackQueryTest` | 10 | folder filtering, pt-BR collation, folder grouping |
| `FolderSelectionTest` | 4 | system folders, default selection, new folders |
| `CoverMatcherTest` | 5 | cover scoring, `feat.`/remaster normalization, bad matches |
| `FftRadix2Test` | 3 | spectral peak, silence, flat spectrum |
| `FormatTest` | 6 | durations, sizes, pluralization |
| `TextMatchTest` | 6 | normalization, accents, similarity |
| `WaveFingerprintTest` | 4 | deterministic artwork signature |
| `VersionTest` | 6 | version parsing/comparison for updates |
| `UpdateParserTest` | 7 | release JSON, asset trust, checksum parsing |
| `FileNameTest` | 8 | file-name validation, extension preservation |
| `PlaylistDbTest` *(instrumented)* | 9 | **no duplicates**, schema without file columns, cascade, favorites, overrides, cleanup |

**59 unit tests + 9 instrumented tests.** The instrumented suite passes on an Android 13 emulator
and on a Galaxy S25 FE running Android 17.

## Privacy

- No account, no telemetry, no ads, no analytics SDK.
- The network is used **only** to fetch cover art (title, artist and album text to iTunes/Deezer)
  and to check/download updates from GitHub Releases. Audio never leaves the device.
- No `MANAGE_EXTERNAL_STORAGE` and no `RECORD_AUDIO`.
- `REQUEST_INSTALL_PACKAGES` is used only to open Android's installer for a verified update APK.
- Playlists are a few KB of SQLite in the app's private storage.
- `allowBackup=false`: preferences and playlists are not uploaded to Google backup.

Full permission matrix: [`docs/PERMISSOES.md`](docs/PERMISSOES.md).

## Security

- Release APKs are signed with a dedicated RSA-4096 key stored only as encrypted GitHub Actions
  secrets. No keystore, password or token exists in the repository or in its history.
- Every update is verified before installation: HTTPS GitHub hosts, SHA-256 from
  `SHA256SUMS.txt`, package name, higher `versionCode` and **same signer certificate**.
- CI uses least privilege (`contents: read`), releases use `contents: write`, and checkouts do not
  persist credentials.
- Secrets are masked by GitHub Actions and never echoed by the workflow.
- To report a vulnerability, see [`SECURITY.md`](SECURITY.md).

## Project layout

```
Kasiel-Player/
├── app/
│   ├── src/main/java/com/kasiel/player/
│   │   ├── data/       # MediaStore, folders, SQLite, covers, deletion, renames, updates
│   │   ├── playback/   # service, MediaController, FFT
│   │   ├── ui/         # theme, components, screens, viewmodels
│   │   ├── widget/     # RemoteViews player widget + adaptive cover art
│   │   └── util/       # formatting, matching, visual fingerprint
│   ├── src/test/       # 59 unit tests
│   └── src/androidTest/# 9 instrumented tests
├── design/             # mockup, widget reference + app screenshots
├── dist/               # initial signed APK + SHA256
├── docs/               # banner, architecture, permissions
├── tools/              # brand asset generator
└── .github/workflows/  # CI and Release branch automation
```

## Roadmap

- [ ] Lyrics support (LRC / embedded)
- [ ] Equalizer and audio effects
- [ ] SAF folder picker for libraries outside `MediaStore`
- [ ] Android Auto
- [ ] String resources and community translations
- [ ] Sleep timer
- [ ] Manual cover picker when the catalog returns a compilation

Have an idea that fits the "local-first, tiny" philosophy?
[Open an issue](https://github.com/andiimdevlp/Kasiel-Player/issues).

## Contributing

Contributions are welcome — bug reports, translations, design polish and code. Please read
[`CONTRIBUTING.md`](CONTRIBUTING.md) first. Good starting points:

- Reproduce a bug on your device and attach a `logcat`;
- Improve a cover-matching heuristic;
- Translate the UI strings (currently inline in Compose);
- Test on Android 8–12 and report layout issues.

## License

[MIT](LICENSE) © 2026 anderson (andiimdevlp).

You can use, modify, distribute and build on this project. Attribution is appreciated.

## Credits

- [AndroidX Media3](https://developer.android.com/media/media3) for playback and media sessions.
- [iTunes Search API](https://performance-partners.apple.com/search-api) and
  [Deezer API](https://developers.deezer.com/api) for cover art.
- Icon style inspired by [Lucide](https://lucide.dev) (ISC).
- Original player mockup: [`design/kasiel_player.svg`](design/kasiel_player.svg).
- Built with Kotlin, Jetpack Compose and a stubborn preference for not copying files.

<p align="center"><sub>If Kasiel Player saved you from a duplicate MP3, consider leaving a ⭐.</sub></p>
