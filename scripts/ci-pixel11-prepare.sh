#!/usr/bin/env bash
# Detect Pixel 11 emulator profile and the newest x86_64 system image on this runner.
set -euo pipefail

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"

CMDLINE_LATEST="$SDK/cmdline-tools/latest/bin"
if [[ -x "$CMDLINE_LATEST/sdkmanager" ]]; then
  yes | "$CMDLINE_LATEST/sdkmanager" --install "cmdline-tools;latest" >/dev/null || true
  if [[ -d "$SDK/cmdline-tools/latest-2" ]]; then
    rm -rf "$SDK/cmdline-tools/latest"
    mv "$SDK/cmdline-tools/latest-2" "$SDK/cmdline-tools/latest"
  fi
fi

if [[ -d "$SDK/cmdline-tools/latest/bin" ]]; then
  export PATH="$SDK/cmdline-tools/latest/bin:$SDK/platform-tools:$SDK/emulator:$PATH"
fi

AVDMANAGER="$(command -v avdmanager)"
SDKMANAGER="$(command -v sdkmanager)"

echo "sdkmanager: $SDKMANAGER"
"$SDKMANAGER" --version || true
echo "avdmanager devices:"
"$AVDMANAGER" list device -c | tee /tmp/avd-devices.txt

PROFILE=""
PROFILE_SOURCE=""
for candidate in pixel_11 pixel_10 pixel_9 pixel_8 pixel_7 pixel_6; do
  if grep -qx "$candidate" /tmp/avd-devices.txt; then
    PROFILE="$candidate"
    if [[ "$candidate" == "pixel_11" ]]; then
      PROFILE_SOURCE="builtin pixel_11"
    else
      PROFILE_SOURCE="fallback $candidate tuned to Pixel 11 1080x2424 / 420 dpi"
    fi
    break
  fi
done

if [[ -z "$PROFILE" ]]; then
  echo "No Pixel device profile found in avdmanager list device" >&2
  exit 1
fi

AVAILABLE="$("$SDKMANAGER" --list 2>/dev/null || true)"
IMAGE=""
API_LEVEL=""
TARGET=""
for api in 37.2 37.1 37.0 37 36.1 36; do
  for target in google_apis google_apis_ps16k default aosp_atd; do
    candidate="system-images;android-${api};${target};x86_64"
    if grep -Fq "$candidate" <<<"$AVAILABLE"; then
      IMAGE="$candidate"
      API_LEVEL="$api"
      TARGET="$target"
      break 2
    fi
  done
done

if [[ -z "$IMAGE" ]]; then
  echo "No usable x86_64 system image found" >&2
  printf '%s\n' "$AVAILABLE" | grep 'system-images;' | head -n 80 >&2 || true
  exit 1
fi

{
  echo "profile=${PROFILE}"
  echo "profile_source=${PROFILE_SOURCE}"
  echo "api_level=${API_LEVEL}"
  echo "target=${TARGET}"
  echo "image=${IMAGE}"
} | tee /tmp/pixel11-emulator.env

if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  {
    echo "profile=${PROFILE}"
    echo "profile_source=${PROFILE_SOURCE}"
    echo "api_level=${API_LEVEL}"
    echo "target=${TARGET}"
    echo "image=${IMAGE}"
  } >> "$GITHUB_OUTPUT"
fi

if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  {
    echo "## Pixel 11 emulator profile"
    echo
    echo "- Device profile: \`${PROFILE}\` (${PROFILE_SOURCE})"
    echo "- System image: \`${IMAGE}\`"
    echo "- API level: \`${API_LEVEL}\`"
    echo "- Target: \`${TARGET}\`"
    echo "- Screen geometry: 1080×2424 @ 420 dpi, gesture navigation"
    echo "- APKs: reused from the \`build\` job (\`adb install\`, no Gradle/NDK rebuild)"
  } >> "$GITHUB_STEP_SUMMARY"
fi
