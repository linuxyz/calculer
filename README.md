# Calculer

[简体中文](README.zh-CN.md)

Android calculator powered by the GPL-3.0 [PARI](https://pari.math.u-bordeaux.fr/) 2.19.1 library.

Calculer is a high-end GP calculator: exact arithmetic, `%n` history cards, 2D matrix display, a Gboard-style math keypad, offline `?` help backed by a verified 56-example pack (v1.1.0, 8 categories, 9 `.gp` scripts), real `ploth` SVG plots, a landscape floating keyboard, a `.gp` document manager, and a UI Theme Editor with JSON import/export. Settings cover Follow System / English / 简体中文 / Français. The app is an independent GPL-3.0 project and is not an official PARI/GP product.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/portrait-basic.png" alt="Portrait basic calculation and 2D matrices" width="240" /><br /><sub>Portrait · Basic calculation &amp; 2D matrices</sub></td>
    <td align="center"><img src="docs/screenshots/portrait-formulas.png" alt="Portrait native LaTeX formulas" width="240" /><br /><sub>Portrait · Native LaTeX formulas</sub></td>
    <td align="center"><img src="docs/screenshots/portrait-plot.png" alt="Portrait inline ploth SVG plot" width="240" /><br /><sub>Portrait · Inline <code>ploth</code> SVG plot</sub></td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/landscape-plot.png" alt="Landscape plot with floating keyboard" width="740" /><br />
  <sub>Landscape · <code>ploth</code> graph with floating math keyboard</sub>
</p>

## Features

- Portrait calculator UI with a plain `Calculer` title, `\p` precision, `EXACT` / `≈`, Stop, Docs, Help, and Settings. Evaluate with the keypad `=` key or Enter. Calculator / GP Pro lives in Settings. A failed evaluation keeps the typed expression and cursor in the input bar; the `%n =` prompt always matches PARI/GP's next history index
- Edge-to-edge layout that keeps the top bar below the status bar and the keypad flush above the navigation bar
- History tape of `%n` result cards; latest `%n` is highlighted by accent styling; tap `%n` to insert that reference. Short single-line inputs stay on the compact header row. Multi-line or long scripts use a compact `%n` / metadata / expand row and a full-width horizontally scrollable code block capped at five lines. Long-press a card for Edit, Copy result, Copy input, Delete card, and Clear history; the fullscreen viewer also has Delete. These actions change the displayed tape only and leave PARI/GP's `%n` index unchanged. Pro mode shows PARI type and elapsed time. Result glyphs use the bundled STIX Two Math font
- Eligible symbolic results (fractions, polynomials, rational functions, series, and similar) render as native LaTeX formulas from PARI `GENtoTeXstr`. Plain numbers stay selectable text, matrices keep the aligned 2D view, and Copy still copies PARI/GP plain text
- 2D matrix rendering with aligned columns and tall spanning brackets, plus a fullscreen viewer that shows the complete input above the enlarged result (Copy still copies the PARI/GP result; Copy input and Edit input sit on the code block). Plot cards keep the interactive plot and add a collapsible code bar with Copy input and Edit input, including single-line `ploth(...)` commands
- High-resolution PARI plots (`ploth`, `plotrecth`, `plotdraw`, …) captured as SVG and drawn inline on `%n` cards with theme-aware colors. Calculator mode hides the raw bounding-box vector. When one evaluation produces several plots, the card and fullscreen viewer show a compact `< 1 / N >` switcher, and expanding the card opens the plot currently selected
- Fullscreen plot viewer with clipped viewport, clamped pinch-zoom and pan, and a compact Zoom + / Zoom − / Fit / PNG / SVG footer that stays fully on screen. Switching plots resets zoom and pan, and PNG/SVG export the plot currently on screen
- Custom five-row math keyboard that opens on `Basic`: numbers and arithmetic; `ƒx` groups common scientific functions. `NumTh`, `Algebra`, `Matrix`, and `Plot` keep their own shortcuts. On every page except `Basic`, `…` toggles the upper four rows between keys and a scrollable offline list of functions with descriptions from the PARI manual. Tap a function to insert it. Long-press Backspace to clear input; `abc` switches to the system keyboard. Each key exposes a spoken accessibility label. The input bar grows to about five lines, then scrolls, and a keyboard button hides or restores the portrait tabs and keypad (or the landscape floating panel)
- Settings can switch keypad labels between math symbols and GP function names; keys still insert PARI/GP syntax
- When the cursor is inside a function call, a single-line parameter hint highlights the active argument; the input bar stays empty otherwise
- Gboard-style long-press bubbles: hold, slide, release; edge-clamped; function keys show signature, help, and `?` example jump
- Landscape layout: scrollable display and input bar stay clear of a draggable, semi-transparent floating keyboard that collapses to a pill and auto-hides for a hardware keyboard. The input-bar keyboard button hides or restores the floating panel. A compact top drag handle repositions the keyboard, and the five key rows size themselves to the available landscape height so every row stays visible and tappable
- `.gp` Document Manager: full-width phone editor with New / Open (system file browser) / Save / Save As / Delete / Examples, monospace editor with line numbers locked to the shared vertical scroll, Run in Session, and Insert into Input. Unsaved edits prompt before New, Open, or loading a bundled example
- Contextual `? <fn>` action when the cursor is on a known PARI function
- Offline `?` help includes signatures and descriptions from the bundled PARI/GP manual and runnable examples. Submit `?function` in the calculator or search by function name in Help
- Settings: appearance (Light / Dark / Follow System), language (Follow System / `zh-CN` / `en` / `fr`), Calculator / GP Pro, keypad labels, `\p`, `parisizemax`, angle unit, haptics, auto-pair, Bluetooth auto-hide, `init.gp`, session persistence, startup session, and an Open Source Licenses button that opens a scrollable Material 3 dialog. Persist history restores saved `%n` cards on the next launch without re-running scripts; tapping a restored card inserts the saved result value
- UI Theme Editor: pick Light or Dark first, apply built-in presets (`Classic Light`, `Paper Serif Light`, `Solarized Light`, `GitHub Light`, `Catppuccin Latte`, `Gruvbox Light`, `Midnight Dark`, `High Contrast Dark`, `Dracula`, `Nord`, `Solarized Dark`, `Tokyo Night`, `Gruvbox Dark`, `Monokai`) or custom themes, and edit global colors, display/input type, keyboard keys, landscape opacity, and Help / `.gp` fonts with a live preview. Font choices include Sans, Monospace, Serif, and Math
- Theme sharing: copy JSON, share a `.calculer-theme.json` file, export/import through the Storage Access Framework, or paste JSON; missing fields fall back to the target mode defaults
- Shared `SessionViewModel` / `PariSession` so `%n` history survives mode switches and configuration changes

## Architecture

- `PariEngine` / `libcalculer_jni.so`: thread-safe PARI/GP 2.19.1 runtime on one background worker, with interruptible evaluation and a headless SVG plot engine (`pari_set_plot_engine` + `rect2svg`)
- `SessionViewModel`: input, evaluation, `%n` tape, plots, help/settings/docs overlays, and theme catalog
- `CalculerTheme` / `CompositionLocal` tokens drive portrait, landscape keyboard, zoom, Help, Docs, and Settings
- `ExampleRepository`: parses `manifest.json` and the category JSON files it lists (`zh` / `en` / `fr`)
- Jetpack Compose UI tuned for a ~411 dp phone width (Pixel 6, 420 dpi)

The examples pack supplies runnable help examples and expected results for emulator accuracy tests (`expected_gp`).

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
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Release builds enable R8/ProGuard. To produce a signed release APK, set `ANDROID_KEYSTORE_FILE`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` (or the matching Gradle properties) and run `./gradlew assembleRelease`. The signed APK is written to `app/build/outputs/apk/release/app-release.apk`. Keystores stay out of git.

Latest successful `main` CI build: [ci-latest](https://github.com/linuxyz/calculer/releases/tag/ci-latest).

GitHub Actions runs a build job (native tests, JVM unit tests, lint, debug APK, androidTest APK, and `assembleRelease`) and two parallel x86_64 KVM emulator jobs that install those exact debug APKs: Pixel 6 (API 30, 420 dpi) and Pixel 11 (1080×2424, 420 dpi, newest available Google APIs / AOSP image). Both jobs execute instrumented UI interaction tests, check examples against the real JNI engine, and upload screenshots (`emulator-screenshots` and `emulator-screenshots-pixel11`). When `ANDROID_KEYSTORE_BASE64` is configured, CI signs the release APK, verifies it with `apksigner`, and publishes `calculer-release.apk` (or `calculer-<tag>-release.apk`) plus `SHA256SUMS.txt`. If the keystore secret is absent, CI still builds an unsigned release APK for R8 verification and publishes the debug-signed fallback.

## License

This project is licensed under GPL-3.0. The PARI library is licensed under GPL-2.0-or-later. STIX Two Math is licensed under the SIL Open Font License 1.1 (`licenses/OFL.txt`). AndroidX, Jetpack Compose, and Kotlin are Apache-2.0. Settings → Open Source Licenses lists every runtime library and bundled asset.
