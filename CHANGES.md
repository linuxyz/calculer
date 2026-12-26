# Changes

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
