#!/usr/bin/env bash
# Install the exact debug APKs from the build job, run instrumented tests, and collect screenshots.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK_DIR="${APK_DIR:-$ROOT_DIR/ci-apks}"
APP_APK="${APP_APK:-$APK_DIR/app-debug.apk}"
TEST_APK="${TEST_APK:-$APK_DIR/app-debug-androidTest.apk}"
OUTPUT_FILE="${OUTPUT_FILE:-$ROOT_DIR/emulator-test-output.txt}"
SCREENSHOT_DIR="${SCREENSHOT_DIR:-$ROOT_DIR/emulator-screenshots}"

wait_for_service() {
  local service="$1"
  timeout 180 bash -c "until adb shell service check ${service} 2>/dev/null | grep -q found; do sleep 2; done"
}

wait_for_service package
wait_for_service activity

adb shell wm size || true
adb shell wm density || true
adb shell getprop ro.build.version.sdk || true
adb shell getprop ro.build.version.release || true

# Prefer gesture navigation so Back matches modern Pixel phones.
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural >/dev/null 2>&1 || true
adb shell settings put secure navigation_mode 2 >/dev/null 2>&1 || true

test -f "$APP_APK"
test -f "$TEST_APK"

adb install -r -t "$APP_APK"
adb install -r -t "$TEST_APK"

set +e
adb logcat -c || true
adb shell am instrument -w -e debug false local.paricalc.test/androidx.test.runner.AndroidJUnitRunner | tee "$OUTPUT_FILE"
instrument_status=${PIPESTATUS[0]}
set -e
LOGCAT_FILE="${OUTPUT_FILE%.txt}-logcat.txt"
adb logcat -d -v threadtime > "$LOGCAT_FILE" || true

mkdir -p "$SCREENSHOT_DIR"
adb shell 'ls -la /sdcard/Download/calculer-screenshots /sdcard/Android/data/local.paricalc/files/screenshots 2>/dev/null || true'
adb pull /sdcard/Download/calculer-screenshots/. "$SCREENSHOT_DIR/" || true
adb pull /sdcard/Android/data/local.paricalc/files/screenshots/. "$SCREENSHOT_DIR/" || true
ls -la "$SCREENSHOT_DIR" || true

if [[ "$instrument_status" -ne 0 ]] || grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed|shortMsg=' "$OUTPUT_FILE"; then
  echo "instrumented tests failed; recent crash log:" >&2
  grep -E 'FATAL EXCEPTION|Fatal signal|DEBUG|AndroidRuntime|calculer|JNI DETECTED|CheckJNI|libc|tombstone|Abort message' "$LOGCAT_FILE" | tail -n 200 >&2 || true
fi
if [[ "$instrument_status" -ne 0 ]]; then
  echo "instrumentation exited with status $instrument_status" >&2
  exit "$instrument_status"
fi
if grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed|shortMsg=' "$OUTPUT_FILE"; then
  echo "instrumented tests reported a failure" >&2
  exit 1
fi
if ! grep -q 'OK (' "$OUTPUT_FILE"; then
  echo "instrumented tests did not report OK" >&2
  exit 1
fi
