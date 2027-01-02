# Changes

## Formatted Help entries

- PARI/GP reference entries and examples use matching cards with a theme-aware tinted prototype header in Light and Dark mode. Reference descriptions use proportional text, split return values into separate paragraphs, and list flags on individual lines. Entries are formatted only when displayed.
- Tapping a reference prototype inserts the function or constant into the input bar and closes Help.

## Plots, documents, session restore, and keypad accessibility

- Result cards and the fullscreen plot viewer keep every SVG from a multi-plot evaluation. When a card has more than one plot, a compact `< 1 / N >` switcher selects the visible plot; expanding the card opens that selected plot. Single-plot cards stay unchanged. The viewer resets zoom and pan per plot and exports the plot currently on screen.
- The `.gp` Document Manager can delete a saved app-private script after a confirmation dialog. New, Open, and bundled example loads ask before discarding unsaved edits. The line-number column and editor share one vertical scroll so numbers stay aligned with their lines.
- Every fullscreen plot card, including a single-line `ploth(...)`, shows the collapsible input bar with Copy input and Edit input.
- Settings **Persist history & %n** now saves bounded history cards to app-private storage and restores them on the next launch without re-running the scripts. Tapping a restored card inserts the saved result value instead of a stale `%n` reference. Turning the setting off or clearing history removes the saved file.
- Math keypad keys expose screen-reader `contentDescription` labels such as Square root, Multiply, Backspace, and Evaluate.
- CI skips NDK and emulator jobs for documentation-only pushes and pull requests. Tag builds and manual runs still start. Debug and CI builds report version `0.2.1-dev` (`versionCode` 3).

## Input, history prompt, card actions, and startup data directory

- A failed evaluation keeps the current input text and cursor so the expression can be corrected immediately. Successful evaluations still clear the input bar. The error card remains on the history tape.
- The input-bar `%n =` prompt follows PARI/GP's real next history index, including after `init.gp`, failed evaluations, deleted cards, cleared history, and session reset.
- Long-press a history card to Edit, Copy result, Copy input, Delete card, or Clear history. The `%n` header stays `[%n] [input] [expand]` on short cards. The fullscreen viewer also has Delete. These actions change only the displayed tape; PARI's `%n` counter stays intact.
- Startup `init.gp` runs only after PARI data files are installed and `datadir` is set, so commands such as `ellinit("11a1")` can load `elldata`.

## Landscape floating keyboard height

- The landscape floating keyboard uses a compact drag handle instead of Dock / Collapse chips. Hide and restore stay on the input-bar keyboard button.
- Key rows size themselves from the available landscape height so all five rows remain evenly sized, fully visible, and tappable on a short phone screen. Compact keys tighten corner hints and label spacing when a row is shorter than 36 dp.

## Main UI: multi-line cards, whole-card viewer, Basic keypad, keyboard minimize

- Fresh launch opens the `Basic` keypad tab. Multi-line or long `%n` cards keep a compact `%n` / metadata / expand row, then show the script in a full-width horizontally scrollable code block capped at five lines, with a tap-to-expand hint when more lines remain.
- The fullscreen viewer shows the complete input above the result for non-plot cards, with Copy input and Edit input actions. Copy still copies the PARI/GP result, and Insert ref `%n` is unchanged. Multi-line plot cards keep the interactive plot dominant and add a collapsible `Code (N lines)` bar under the title.
- The input bar grows to about five lines and then scrolls internally. A 40 dp keyboard button on the input bar hides or restores the keypad in portrait and landscape, sharing `keyboardCollapsed` with the landscape floating panel. Portrait collapse hides the category tabs and math keypad so the history tape can use the extra height.

## 0.2.0

- Settings keeps compact two-option controls, switches, and the language menu on the same row as their labels. Appearance, precision, and max stack use a full-width segmented row under the label, with compact System / Light / Dark appearance names, so option text stays fully visible in English, 简体中文, and Français on a phone-width screen.
- Eligible PARI/GP results render as typeset LaTeX formulas on `%n` cards and in the fullscreen viewer. Plain integers, reals, and matrices stay as text or the aligned matrix view, and Copy still places PARI/GP plain text on the clipboard.
- Calculator layout keeps `=` on the keypad, `%n`-only result badges, a compact fullscreen plot footer, 48 dp toolbar targets, larger landscape keys, aligned matrix brackets, theme-aware plots, and readable `floor` / `ceil` / Plot labels.
- CI runs the same instrumented UI tests on Pixel 6 and Pixel 11 emulators and uploads both screenshot sets.

## Pixel 11 emulator CI

- CI runs instrumented UI interaction tests on a Pixel 11 emulator (1080×2424, 420 dpi) in parallel with the existing Pixel 6 job, reusing the debug APKs from the build job.
- The Pixel 11 job records the chosen device profile and system image in the workflow summary and uploads screenshots as `emulator-screenshots-pixel11`.
- Instrumented tests tap the math keypad, switch Basic / ƒx / Plot, open the plot viewer Zoom + / Fit controls, change Light/Dark theme, and use system Back from Settings.
- Screenshot evaluation waits for the latest `%n` badge to change, and the PARI interrupt test uses a non-terminating loop so both stay deterministic on the Pixel 11 emulator.

## LaTeX formula results

- Render eligible PARI/GP results as typeset formulas on `%n` cards and in the fullscreen viewer, using libpari `GENtoTeXstr` and the bundled STIX Two Math font. Plain integers, reals, and matrices stay as crisp text or the existing aligned matrix view. Copy still places PARI/GP plain text on the clipboard.

## Main calculator UI polish

- Keep `=` on the math keypad and hardware/IME Enter; the input bar no longer repeats an `=` button, and Stop stays visible while a calculation is running.
- Result cards show `%n` only. The latest card is marked with an accent border and highlighted badge, tapping `%n` inserts that reference, and the expand control sits on the same row at the badge height.
- Fullscreen plot actions stay on one compact row so PNG/SVG remain fully visible on a 411 dp phone. Toolbar Docs, Help, and Settings use 48 dp targets, and Settings uses the standard gear icon.
- Landscape floating keys, category tabs, and Dock/Collapse chips are larger, and the floating keyboard stays above the input bar.
- Matrix cards share column widths and draw tall spanning brackets. Inline plot cards hide the PARI bounding-box vector in Calculator mode, and plots follow Light/Dark theme colors.
- `ƒx` labels `floor` and `ceil` separately from `|x|`. Plot keys use readable names, Algebra assigns with `=`, corner hints meet WCAG AA contrast, placeholder `·` hints are gone, and Help category chips wrap.

## App icon

- Use a recognizable calculator silhouette with a display and keypad for adaptive, themed, and legacy launcher icons.

## Calculator and help layout

- Keep the toolbar's document, help, and Settings actions visible on narrow screens, using a menu icon for Settings.
- Show a search field in the two shortcut positions before the keypad's catalog toggle without moving or resizing the surrounding keys.
- Keep the help title and close icon in a compact single row with a slim search field below, clip help backgrounds to their rounded borders, and hide the calculator's cursor and parameter hints while help is open.
- Fullscreen result mode (`ZoomOverlay`) displays the calculation result or interactive plot by itself with a single-line ellipsized header so multi-line scripts (such as `09_weierstrass_fractal.gp`) do not push the result off-screen.

## Reliability and Android input

- Reuse installed PARI data on startup instead of rewriting it until the APK is updated.
- Report script open and save failures without discarding edits or recording failed saves. External script I/O runs off the UI thread, with a size limit on reads.
- Give each result card a unique identity without assigning failed calculations a GP history reference.
- Avoid retaining a destroyed Activity in session callbacks and clean up statement storage on PARI errors and interrupts.
- Cancel key actions when a swipe takes over and keep the floating landscape keyboard within the screen.

## Settings localization

- Settings keep labels on the left and their controls on the right in the same row, with horizontal scrolling for wide option sets. The language menu shows full language names, and Settings titles are localized in Chinese and French.
- Keep the toolbar's document, help, and Settings actions tightly grouped near the right edge (`36 dp × 48 dp` with `6 dp` trailing inset) while keeping the brand and controls left-aligned.

## Math keypad layout

- Keep all category tabs on one non-scrolling row in portrait and landscape. Widths follow the localized labels and do not change when a different category is selected.
- Soft keyboards (symbols, functions, long-press choices, and alpha pad) default to the bundled `STIX Two Math` font and honor keyboard font overrides configured in the UI theme.
- Enlarged keycap alternative hints and added official PARI/GP signatures and descriptions to offline `?` help while retaining runnable examples.
- Moved division to Basic's lower right and added `round` in the former division slot. Basic keeps `Mod` as a long-press option on `^`; long-press hints and choices use larger text.
- Reduced the keypad to five rows and added `ƒx` as a regular category for common scientific functions. Long function-name labels resize to fit.
- Added an inline offline PARI manual catalog that replaces the upper four keypad rows while `…` is selected. Function names and full short descriptions flow together in variable-height rows.
- Gave Backspace a distinct background and used the standard key background for `^`.
- Centered `0` beneath `8` in the numeric column and removed the standalone `AC` key. Clear input is available by long-pressing Backspace.

## Repository guidelines

- Documented language and naming conventions, changelog usage, and the `main` and GitHub Actions workflow in `AGENTS.md`.
- Required an image or SVG preview and maintainer approval before committing or pushing UI changes.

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
