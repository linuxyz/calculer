# Calculer

[简体中文](README.zh-CN.md)

Android calculator powered by [PARI/GP](https://pari.math.u-bordeaux.fr/) 2.19.1.

Calculer is a portrait, high-end GP calculator: exact arithmetic, `%n` history cards, 2D matrix display, a Gboard-style math keypad, offline `?` help backed by a verified 51-example pack, and Settings with English / 简体中文 / Français.

## Features (Phase 1)

- Portrait calculator UI with Standard / Pro GP modes, `\p` precision, `EXACT` / `≈`, Stop, `?`, and Settings
- History tape of `%n` result cards; latest `%n` is highlighted; Pro mode shows PARI type and elapsed time
- 2D matrix rendering and a non-fullscreen zoom overlay (~86% × 80%) with insert/copy
- Custom math keyboard (no Shift): 5-column pad, swipeable function pages, `abc` alpha pad
- Gboard-style long-press bubbles: hold, slide, release; edge-clamped; function keys show signature, help, and `?` example jump
- Contextual `? <fn>` pill when the cursor is on a known PARI function
- Offline help browser loaded from `app/src/main/assets/examples/` with Insert & Run
- Settings: theme (system/light/dark), language (`zh-CN` / `en` / `fr`), `\p`, `parisizemax`, angle unit, haptics, auto-pair, Bluetooth auto-hide, `init.gp`, session persistence, startup file
- Shared `SessionViewModel` / `PariSession` so `%n` history survives mode switches and configuration changes

Phase 2 will add the landscape floating keypad, real `ploth` drawing, and the `.gp` document manager. Placeholders are already in the UI architecture.

## Architecture

- `PariEngine` / `libcalculer_jni.so`: thread-safe PARI/GP 2.19.1 runtime
- `SessionViewModel`: input, evaluation, `%n` tape, help/settings overlays
- `ExampleRepository`: parses `manifest.json` and the seven category JSON files (`zh` / `en` / `fr`)
- Jetpack Compose UI matching the Calculer portrait prototype palette and keypad layout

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
Headers, libraries, and PARI data packages (`elldata`, …) are installed under `app/src/main/cpp/third_party/pari/<abi>/`. The APK vendors the `elldata` files needed for `ellinit("11a1")` under `app/src/main/assets/pari/elldata/`.

## Build and test

```bash
./scripts/run-native-tests.sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs two jobs: a build job (native tests, JVM unit tests, lint, APK) and an x86_64 KVM emulator job that executes instrumented UI tests and checks non-plot examples against the real JNI engine.

## License

This project is licensed under GPL-3.0. PARI/GP is licensed under GPL-2.0-or-later.
