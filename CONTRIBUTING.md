# Contributing to Kasiel Player

Thanks for wanting to help! This is a small, local-first Android music player. The project values
**small binaries, honest behavior and code that is easy to read** over feature count.

## Ways to contribute

- **Report a bug** — with device model, Android version, steps and a `logcat`.
- **Suggest a feature** — explain the use case and how it fits the "local-first, tiny" philosophy.
- **Improve cover matching** — better title/artist scoring is always welcome.
- **Translate the UI** — the strings are currently inline in Compose; moving them to resources is a
  great first task.
- **Test devices** — Android 8–12 are not covered by the author's devices.
- **Design/polish** — icons, spacing and theme details are part of the product.

## Before you start

1. Search [existing issues](https://github.com/andiimdevlp/Kasiel-Player/issues) and pull requests.
2. For larger changes, open an issue first so we can agree on the approach.
3. Keep pull requests focused: one problem per PR.

## Development setup

Requirements:

- JDK 17+ (JDK 21 recommended)
- Android SDK with `platforms;android-37.1` and `build-tools;37.0.0`
- An Android device or emulator with API 26+

```bash
git clone https://github.com/andiimdevlp/Kasiel-Player.git
cd Kasiel-Player
./gradlew :app:assembleDebug
```

Run the checks before opening a PR:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
# optional, requires a connected device/emulator:
./gradlew :app:connectedDebugAndroidTest
```

## Branches and releases

- Open pull requests against **`main`**. CI runs unit tests and builds a debug APK; nothing is
  published from `main`.
- **`Release`** is the release line. Maintainers merge `main` into `Release`; a push there triggers
  the signed release workflow and publishes `1.0.<run_number>`.
- Do not push release tags manually and do not edit `dist/` unless you are cutting an initial
  release.
- See [`RELEASING.md`](RELEASING.md) for the full process and the required signing secrets.

## Project conventions

- **Kotlin + Jetpack Compose**, single module, no dependency injection framework.
- **Do not add heavy dependencies** without discussing first. The APK is intentionally ~2.5 MB;
  Room, Coil, Hilt, Navigation and icon packs are out unless there is a strong reason.
- **Never copy audio files.** Playlists store `track_key` references only. Any change that writes
  media files is a design regression.
- **Renaming changes the file in place** and must preserve the extension and the `track_key`.
  The chosen display name is stored in `track_overrides`; don't rewrite audio tags just to rename.
- **The player view mode is a preference, not per-track state.** Keep `ArtDisplayMode` in
  `AppPrefs` and don't reset it when the queue changes.
- **The widget uses RemoteViews**, not Glance/Compose. Keep its state in `WidgetStore` and make
  controls fall back to opening the app when no queue exists.
- **No `MANAGE_EXTERNAL_STORAGE` and no `RECORD_AUDIO`.**
- Update-related changes must keep the security checks: HTTPS GitHub hosts, SHA-256 verification,
  package/versionCode validation and signer-certificate match. Never add a path that installs an
  APK without them.
- Code comments are in Portuguese; English is welcome in new code. Public docs are bilingual.
- Follow the existing package layout: `data/`, `playback/`, `ui/`, `util/`.
- Keep user-visible strings in Portuguese for now (i18n is on the roadmap), but make them easy to
  extract.
- Format with the project defaults (4-space Kotlin, trailing commas where present).

## Commit style

Use [Conventional Commits](https://www.conventionalcommits.org/):

```
feat(player): add sleep timer
fix(covers): reject compilations with low album similarity
docs: translate architecture notes
test(db): cover playlist cascade delete
```

## Pull request checklist

- [ ] The change has a clear motivation (issue link when possible).
- [ ] `./gradlew :app:testDebugUnitTest` passes.
- [ ] `./gradlew :app:assembleDebug` passes.
- [ ] New logic has unit tests when it is pure Kotlin.
- [ ] No keystore, password, token or copyrighted audio file is included.
- [ ] UI changes include a screenshot (light and dark, if relevant).
- [ ] README/docs updated when behavior or build steps change.

## Reporting bugs

Please include:

- App version (Ajustes → Sobre) and how you installed it (APK / built from source);
- Device model and Android version;
- Steps to reproduce, expected and actual behavior;
- `adb logcat` around the failure, filtered by `com.kasiel.player`;
- A screenshot or screen recording for UI issues.

**Do not attach copyrighted music.** A short silent file or a description is enough.

## Security and privacy

- Never commit signing material (`*.jks`, `*.keystore`, `keystore.properties`) or tokens.
- Do not add analytics, crash reporting or tracking SDKs.
- Network access must remain limited to cover art lookup.

## License

By contributing, you agree that your contribution is licensed under the project's
[MIT License](LICENSE).
