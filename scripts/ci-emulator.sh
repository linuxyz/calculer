#!/usr/bin/env bash
# Run instrumented tests on a booted emulator and collect Phase 1 screenshots.
set +e

adb shell wm size || true
./gradlew connectedDebugAndroidTest --stacktrace
status=$?

mkdir -p emulator-screenshots
adb shell 'ls -la /sdcard/Download/calculer-screenshots /sdcard/Android/data/local.paricalc/files/screenshots 2>/dev/null || true'
adb pull /sdcard/Download/calculer-screenshots/. emulator-screenshots/ || true
adb pull /sdcard/Android/data/local.paricalc/files/screenshots/. emulator-screenshots/ || true
adb pull /storage/emulated/0/Android/data/local.paricalc/files/screenshots/. emulator-screenshots/ || true

for name in 01_portrait_calculator.png 02_pro_mode.png 03_zoom_overlay.png 04_help_examples.png 05_settings.png; do
  if [ ! -s "emulator-screenshots/$name" ]; then
    adb exec-out run-as local.paricalc cat "files/screenshots/$name" > "emulator-screenshots/$name" || true
  fi
done

ls -la emulator-screenshots || true
exit "$status"
