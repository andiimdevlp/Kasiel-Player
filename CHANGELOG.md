# Changelog

All notable changes to Kasiel Player are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Three fixed player stage views: cover, visualizer, and cover + visualizer. The choice is saved
  in preferences and stays across tracks and app restarts.
- Five compact home-screen widgets: 2×1 cover, 2×1 visualizer, 4×1 cover, 4×1 visualizer and
  4×2 cover + queue, all with adaptive light/dark colors and RemoteViews.
- Animated visualizer widgets: four FFT-based frames in a `ViewFlipper`, so the bars move without
  constant app updates.
- Faster visualizer response: 16 ms publish interval, faster attack/release and no synthetic layer
  over the real FFT signal.
- Rename the real audio file from the track menu, preserving the extension and asking Android for
  write consent. The library shows the chosen name immediately; playlists and favorites are kept.
- In-app update checker for GitHub Releases: daily check, library banner, Settings section and a
  once-per-version notification.
- Verified update download: HTTPS GitHub hosts only, SHA-256 from `SHA256SUMS.txt`, package name,
  higher `versionCode` and signer-certificate match before opening the Android installer.
- Automatic versioning from the `Release` branch: `1.0.<run_number>` and `versionCode`, signed APK,
  tag and GitHub Release created by CI.
- Unit tests for version comparison, release JSON parsing, download URL trust and checksum parsing.
- `SECURITY.md`, `RELEASING.md` and Dependabot configuration.

### Changed

- Release signing material now lives only in encrypted GitHub Actions secrets; the build falls back
  to debug signing when no keystore is configured.
- `main` no longer publishes releases; only the `Release` branch does.

### Planned

- Lyrics, equalizer, SAF folder picker, widget, translations.

## [1.0.0] - 2026-11-29

First public release.

### Added

- Full-device audio library through `MediaStore` (internal storage and SD cards).
- Configurable music folders, with system sound folders excluded by default and automatic inclusion
  of new folders.
- Light theme and a midnight-gray dark theme (`#171A20`), with System/Light/Dark preference.
- Full-screen player with album art or a live FFT visualizer, seek bar, previous/next, repeat and
  favorite.
- Queue with jump, remove, shuffle and clear.
- Persistent mini player above the bottom navigation.
- Playlists with cover mosaics, rename, delete and total duration.
- “Favorites” as a special playlist driven by the heart button.
- Add the current track to a playlist **without leaving playback**.
- Playlists store only logical track references (`volume:id`); no audio file is ever copied.
- Cover art from embedded tags, a private disk cache, iTunes Search API and Deezer.
- Delete real audio files through Android's delete-request consent dialog (Android 11+) with a
  legacy ContentResolver path for Android 8–10.
- Background playback with MediaSession notification, lock screen and Bluetooth controls.
- Real-time 32-band FFT visualizer using `TeeAudioProcessor` — no microphone permission.
- 38 unit tests and 8 instrumented tests, including a schema test that proves playlists contain no
  file columns.
- 2.53 MB minified release APK (R8 + resource shrinking).

### Security

- Signing material is loaded from a git-ignored `keystore.properties` or environment variables;
  no passwords or keystores are committed.
- No `MANAGE_EXTERNAL_STORAGE`, no `RECORD_AUDIO`, no analytics and no account.
