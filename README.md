# Calculer

[简体中文](README.zh-CN.md)

Android calculator powered by [PARI/GP](https://pari.math.u-bordeaux.fr/) 2.19.1.

Calculer is a high-end GP calculator: exact arithmetic, `%n` history cards, 2D matrix display, a Gboard-style math keypad, offline `?` help backed by a verified 56-example pack (v1.1.0, 8 categories, 9 `.gp` scripts), real `ploth` SVG plots, a landscape floating keyboard, a `.gp` document manager, and a UI Theme Editor with JSON import/export. Settings cover English / 简体中文 / Français.

## Features

- Portrait calculator UI with Standard / Pro GP modes, `\p` precision, `EXACT` / `≈`, Stop, `?`, Docs, and Settings
- History tape of `%n` result cards; latest `%n` is highlighted; Pro mode shows PARI type and elapsed time
- 2D matrix rendering and a non-fullscreen zoom overlay (~86% × 80%) with insert/copy
- High-resolution PARI plots (`ploth`, `plotrecth`, `plotdraw`, …) captured as SVG and drawn inline on `%n` cards
- Plot zoom overlay with Zoom +, Zoom −, Fit, two-way pan, and PNG/SVG export through the Android share sheet
- Custom math keyboard (no Shift): 5-column pad, swipeable function pages, `abc` alpha pad
- Gboard-style long-press bubbles: hold, slide, release; edge-clamped; function keys show signature, help, and `?` example jump
- Landscape layout: full-height scrollable display plus a draggable, dockable, semi-transparent floating keyboard that collapses to a pill and auto-hides for a hardware keyboard. The header bar is draggable without a grip icon, and a single Dock toggle shows the opposite side
- `.gp` Document Manager: full-width phone editor with New / Open (system file browser) / Save / Save As / Examples, monospace editor with line numbers, Run in Session, and Insert into Input
- Contextual `? <fn>` pill when the cursor is on a known PARI function
- Offline help browser loaded from `app/src/main/assets/examples/` with Insert & Run
- Settings: appearance (Light / Dark / Follow System), language (`zh-CN` / `en` / `fr`), `\p`, `parisizemax`, angle unit, haptics, auto-pair, Bluetooth auto-hide, `init.gp`, session persistence, and startup session (blank or a chosen `.gp` script)
- UI Theme Editor: pick Light or Dark first, apply built-in presets (`Classic Light`, `Paper Serif Light`, `Solarized Light`, `GitHub Light`, `Catppuccin Latte`, `Gruvbox Light`, `Midnight Dark`, `High Contrast Dark`, `Dracula`, `Nord`, `Solarized Dark`, `Tokyo Night`, `Gruvbox Dark`, `Monokai`) or custom themes, and edit global colors, display/input type, keyboard keys, landscape opacity, and Help / `.gp` fonts with a live preview
- Theme sharing: copy JSON, share a `.calculer-theme.json` file, export/import through the Storage Access Framework, or paste JSON; missing fields fall back to the target mode defaults
- Shared `SessionViewModel` / `PariSession` so `%n` history survives mode switches and configuration changes

## Architecture

- `PariEngine` / `libcalculer_jni.so`: thread-safe PARI/GP 2.19.1 runtime on one background worker, with interruptible evaluation and a headless SVG plot engine (`pari_set_plot_engine` + `rect2svg`)
- `SessionViewModel`: input, evaluation, `%n` tape, plots, help/settings/docs overlays, and theme catalog
- `CalculerTheme` / `CompositionLocal` tokens drive portrait, landscape keyboard, zoom, Help, Docs, and Settings
- `ExampleRepository`: parses `manifest.json` and the category JSON files it lists (`zh` / `en` / `fr`)
- Jetpack Compose UI tuned for a ~411 dp phone width (Pixel 6, 420 dpi)

The examples pack is the single source of truth for help text and emulator accuracy tests (`expected_gp`).

## Prerequisites

- JDK 17 or newer (CI uses JDK 21)
- Android SDK with platform 37, NDK `30.0.16248370`, and CMake `4.4.5`
- `perl`, `make`, and a C compiler for the PARI host/native tests

## Build PARI/GP

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./scripts/build-pari.sh
```

The script downloads `pari-2.19.1.tar.gz`, verifies SHA-256
`419553b11ff8c3ecb8e9031b7d91d7cee003a5d721e685fcb499565c96fe2943`,
and falls back to the Debian source mirror if the official Bordeaux server is unavailable.
Headers, libraries, and PARI data packages (`elldata`, …) are installed under `app/src/main/cpp/third_party/pari/<abi>/`. The APK vendors the `elldata` files needed for `ellinit("11a1")` under `app/src/main/assets/pari/elldata/`. PARI is configured with `--graphic=svg`; the Android engine installs its own plot callback so `ploth` returns SVG without X11 or an external viewer.

## Build and test

```bash
./scripts/run-native-tests.sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Latest successful `main` CI build (debug APK, installable from a phone browser): [ci-latest](https://github.com/linuxyz/calculer/releases/tag/ci-latest).

GitHub Actions runs a build job (native tests, JVM unit tests, lint, APK) and an x86_64 KVM emulator job on a Pixel 6 profile (420 dpi) that executes instrumented UI tests, checks examples against the real JNI engine, and uploads screenshots. After both succeed on `main`, a publish job updates the `ci-latest` prerelease with `calculer-debug.apk` and `SHA256SUMS.txt`.

## License

This project is licensed under GPL-3.0. PARI/GP is licensed under GPL-2.0-or-later.
