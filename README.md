<img src="docs/icon.png" width="96" alt="Bloom lotus icon">

# Bloom Launcher

An offline-first Android TV and Google TV project by **El Mahdi Tebba**. Licensed under the [MIT License](LICENSE).

## 0.1.1 Alpha · Early release

[Download the signed APK](https://github.com/iameltemahdi/BloomLauncher/releases/download/v0.1.1-alpha/BloomLauncher-0.1.1-alpha.apk) · [Release notes and checksum](https://github.com/iameltemahdi/BloomLauncher/releases/tag/v0.1.1-alpha)

**Keep your current Home app as the default.** This alpha is a preview of Bloom’s setup screen. Open Bloom from the TV apps list. The app library and home layouts are still in development.

Use the D-pad to choose one of four landscapes, switch between 18 languages, save or restore settings, and open Android settings. The interface adapts its colors to the wallpaper. Press Back to close a picker.

Bloom requires Android 7.0 (API 24) or later. This release was tested on an Android 36 landscape emulator. Physical TV testing is still needed. Input switching, media playback and launching an app at boot are planned. PIN locks and family schedules are not enforced in this alpha.

| Moonlight | Sunset with Arabic layout |
| --- | --- |
| ![Bloom setup in English](docs/setup.png) | ![Bloom setup in Arabic](docs/setup-ar.png) |

## Build and run

Open this directory as an independent Gradle project. Use a JDK compatible with Gradle 9.6 (tested with JDK 25), Android SDK Platform 37.0 and Build Tools 36.0.0. Set `ANDROID_HOME` or let Android Studio create `local.properties`. The minimum device version is API 24.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.bloom.launcher/.MainActivity
```

With a test device connected, run `./gradlew connectedDebugAndroidTest` for the Android Palette and contrast checks. The Gradle wrapper downloads dependencies on the first build. Bloom itself requests no internet permission.

## Lotus artwork

The [original SVG pack](artwork/lotus) contains color, black-on-white and white-on-black variants. Bloom uses the full-color icon, transparent header symbol and a monochrome mask for the Wallpaper tile and Android themed icons. The [TV banner](app/src/main/res/drawable-xxxhdpi/tv_banner.png) pairs the color symbol with the Bloom wordmark.

Android resources are included. To regenerate the PNGs after changing the artwork, run `node artwork/render-icons.cjs` with Sharp 0.35.6 available to Node. The Android build has no Node dependency.

## Settings and recovery

- Typed DataStore persists one indented UTF-8 JSON document. Schema 1 includes ordered profiles, dock entries, sections, display and wallpaper settings, family schedules, the boot app preference and language. The first section is the landing section. A shortcut can appear in multiple sections.
- Language follows Android by default. The app picker includes 18 languages and supports RTL. Default profile and section names are nullable so translations do not become stored identifiers.
- **Backups** opens Android’s document picker for JSON export and import. Imports are limited to 2 MiB, validated before replacement and require confirmation. Files can contain names, app identifiers, schedules and media references. Keep them private. The file contains no PIN, media bytes or transferable document grants.
- Bloom keeps the three newest local snapshots in app-private storage. **Restore previous settings** selects the most recent different valid snapshot. DataStore can recover a corrupt primary file from history. The boot receiver reconciles interrupted snapshot writes. Clearing app data removes this history.
- The launcher uses the TV input service discovery query. Hardware interaction and new activities on boot are deferred. No system-only input binding permission is requested.

## Code map

`app/src/main/java/com/bloom/launcher` contains the application dependencies and activity. `domain` owns the schema and validation, `data` serializes and persists it, `backup` handles snapshots and Android documents, `i18n` applies locales, `wallpaper` renders gradients and samples colors, and `ui` owns the setup screen and theme.
