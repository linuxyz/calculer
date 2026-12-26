# Changes

## Material 3 polish, math font, Plot keypad, and licenses

- Top bar uses a plain Calculer title plus 48 dp Material icon buttons. Calculator / GP Pro moved into Settings.
- Settings, Help, Theme Editor, and keypad controls use Material 3 switches, segmented buttons, filter chips, and filled/tonal/outlined buttons mapped through the active UI theme.
- Bundled STIX Two Math (SIL OFL 1.1) renders keypad symbols and `%n` results. Settings can switch keypad labels between math symbols and GP function names.
- Keypad adds a Plot page for `ploth`, parametric plots, `plot`, `plothraw`, and rectangle-plot helpers. A contextual parameter hint appears only while the cursor is inside a function call.
- Settings includes an Open Source Licenses button that opens a scrollable Material 3 dialog listing PARI, the math font, Kotlin, and AndroidX / Compose runtime libraries.
- Keypad taps and long-press popups now trigger haptic feedback when the setting is on, including a confirmation tick when the haptic switch is turned on. The app declares the normal `VIBRATE` permission.
- System Back closes licenses, Theme Editor, Settings, Help, Document Manager, and zoom overlays step by step, and exits only from the main calculator screen.
- Result and plot viewing uses a fullscreen Material 3 viewer with a clipped viewport and pan offsets clamped to the current zoom.
- The CI emulator job installs the debug and androidTest APKs produced by the build job instead of rebuilding the app.
- App language follows the device primary system language by default. Settings can keep Follow System or lock 简中, EN, or FR.
- `abc` mode hides the built-in math keypad so only the system keyboard is visible. Tapping a category tab exits `abc`, hides the system IME, and restores the math keypad. Focusing the input field in math mode no longer opens the system keyboard.

## Android 17 phone polish and signed release

- Edge-to-edge layout now pads the calculator, Settings, Theme Editor, Help, zoom, and `.gp` Document Manager with safe drawing insets, and status/navigation bar icons follow the active Light or Dark theme.
- The calculator input field keeps cursor placement, selection, and math-keypad insertion while the system IME stays hidden until `abc` text mode is on.
- The four keypad categories snap to a fully aligned page, with equal-width tabs and matching page height.
- Result zoom overlays use an opaque card and a high-opacity backdrop.
- The launcher uses a Calculer adaptive icon with a monochrome Material You layer and density fallbacks.
- Release builds run R8/ProGuard, and CI can sign `assembleRelease` from environment secrets without committing a keystore.
- The launcher name and in-app brand are `Calculer`. Settings keep a factual GPL-3.0 PARI library attribution.
- The hint line under the calculator input bar is removed in portrait and landscape so the result tape has more vertical space.

## Phone-first audit

- PARI evaluation, initialization, precision/stack changes, and `.gp` scripts stay on a dedicated background engine thread; Stop sets `PARI_SIGINT_pending` and interrupts the worker so a long `for` loop returns `Interrupted` and later `2+2` still works.
- PARI stack pointers are restored on success and error paths; repeated matrix, syntax-error, and `ploth` evaluations no longer grow `avma`. History, plot SVG, and PNG export bitmaps are bounded.
- Theme Editor adds Solarized, GitHub, Catppuccin Latte, Gruvbox, Dracula, Nord, Tokyo Night, and Monokai presets, with wrapping chips on a phone-width screen.
- `.gp` Document Manager is full-width on phones. Open / Save As use the Android system file browser, and Examples lists bundled scripts plus recent files.

## UI Theme Editor

- Settings now includes a UI Theme section with Light / Dark / Follow System, plus a Theme Editor.
- Built-in presets: Classic Light, Paper Serif Light, Midnight Dark, and High Contrast Dark.
- Custom themes can be created, duplicated, edited, deleted, reset, imported, and shared as versioned JSON.
- Per-region tokens cover global colors, display/input fonts, keyboard keys, landscape opacity, and Help / `.gp` editor type.
- Landscape floating keys reserve space so long labels such as `isprime` stay clear of the long-press hint.
- Landscape floating keyboard header drops the `════` icon; the empty header space stays draggable, and Dock left / Dock right is a single opposite-side toggle.

## Phase 2

- CI emulator uses a Pixel 6 profile (420 dpi, ~411×914 dp) instead of a 160 dpi 1080×1920 skin.
- PARI/GP high-resolution plots are captured as SVG through a headless plot engine and rendered inline, with zoom, pan, and PNG/SVG export.
- Landscape mode keeps a full-height result tape and a draggable, dockable floating math keyboard.
- `.gp` Document Manager supports bundled scripts, app-private files, Run in Session, and a startup script setting.
