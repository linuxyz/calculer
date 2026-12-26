#!/usr/bin/env bash
# Install the exact debug APKs from the build job, run instrumented tests, and collect screenshots.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK_DIR="${APK_DIR:-$ROOT_DIR/ci-apks}"
APP_APK="${APP_APK:-$APK_DIR/app-debug.apk}"
TEST_APK="${TEST_APK:-$APK_DIR/app-debug-androidTest.apk}"
OUTPUT_FILE="${OUTPUT_FILE:-$ROOT_DIR/emulator-test-output.txt}"

adb shell wm size || true
adb shell wm density || true

test -f "$APP_APK"
test -f "$TEST_APK"

adb install -r -t "$APP_APK"
adb install -r -t "$TEST_APK"

set +e
adb shell am instrument -w -e debug false local.paricalc.test/androidx.test.runner.AndroidJUnitRunner | tee "$OUTPUT_FILE"
instrument_status=${PIPESTATUS[0]}
set -e

mkdir -p "$ROOT_DIR/emulator-screenshots"
adb shell 'ls -la /sdcard/Download/calculer-screenshots /sdcard/Android/data/local.paricalc/files/screenshots 2>/dev/null || true'
adb pull /sdcard/Download/calculer-screenshots/. "$ROOT_DIR/emulator-screenshots/" || true
adb pull /sdcard/Android/data/local.paricalc/files/screenshots/. "$ROOT_DIR/emulator-screenshots/" || true
ls -la "$ROOT_DIR/emulator-screenshots" || true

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
