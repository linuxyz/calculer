#!/usr/bin/env bash
# Run instrumented tests on a booted Pixel 6 emulator and collect screenshots.
set +e

adb shell wm size || true
adb shell wm density || true
./gradlew connectedDebugAndroidTest --stacktrace
status=$?

mkdir -p emulator-screenshots
adb shell 'ls -la /sdcard/Download/calculer-screenshots /sdcard/Android/data/local.paricalc/files/screenshots 2>/dev/null || true'
adb pull /sdcard/Download/calculer-screenshots/. emulator-screenshots/ || true
adb pull /sdcard/Android/data/local.paricalc/files/screenshots/. emulator-screenshots/ || true

ls -la emulator-screenshots || true
exit "$status"
