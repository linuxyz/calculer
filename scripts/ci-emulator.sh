#!/usr/bin/env bash
# Run instrumented tests on a booted emulator and collect Phase 1 screenshots.
set +e

adb shell wm size || true
./gradlew connectedDebugAndroidTest --stacktrace
status=$?

mkdir -p emulator-screenshots
adb shell 'ls -la /data/local/tmp/calculer-screenshots /sdcard/Download/calculer-screenshots 2>/dev/null || true'
adb pull /data/local/tmp/calculer-screenshots/. emulator-screenshots/ || true
adb pull /sdcard/Download/calculer-screenshots/. emulator-screenshots/ || true

ls -la emulator-screenshots || true
exit "$status"
