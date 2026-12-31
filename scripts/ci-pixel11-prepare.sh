#!/usr/bin/env bash
# Detect Pixel 11 emulator profile and the newest x86_64 system image on this runner.
set -euo pipefail

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"

prefer_cmdline_tools() {
  local latest="$SDK/cmdline-tools/latest"
  local latest2="$SDK/cmdline-tools/latest-2"
  if [[ -x "$latest/bin/sdkmanager" ]]; then
    yes | "$latest/bin/sdkmanager" --install "cmdline-tools;latest" >/dev/null || true
  fi
  if [[ -d "$latest2" ]]; then
    rm -rf "$latest"
    mv "$latest2" "$latest"
  fi
}

prefer_cmdline_tools

if [[ -d "$SDK/cmdline-tools/latest/bin" ]]; then
  export PATH="$SDK/cmdline-tools/latest/bin:$SDK/platform-tools:$SDK/emulator:$PATH"
fi

AVDMANAGER="$(command -v avdmanager)"
echo "avdmanager: $AVDMANAGER"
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

list_packages() {
  local out=""
  if command -v android >/dev/null 2>&1; then
    out+="$(android sdk list --all 2>/dev/null || true)"$'\n'
    out+="$(android sdk list --all system-images 2>/dev/null || true)"$'\n'
  fi
  if command -v sdkmanager >/dev/null 2>&1; then
    out+="$(sdkmanager --list --sdk_root="$SDK" 2>/dev/null || true)"$'\n'
    out+="$(sdkmanager --list 2>/dev/null || true)"$'\n'
  fi
  printf '%s\n' "$out"
}

AVAILABLE="$(list_packages)"
printf '%s\n' "$AVAILABLE" | grep -E 'system-images/android-3[67]|system-images;android-3[67]' || true

IMAGE=""
API_LEVEL=""
TARGET=""
for api in 37.2 37.1 37.0 37 36.1 36; do
  for target in google_apis google_apis_ps16k default aosp_atd; do
    candidate="system-images;android-${api};${target};x86_64"
    slash_candidate="system-images/android-${api}/${target}/x86_64"
    if grep -Fq "$candidate" <<<"$AVAILABLE" || grep -Fq "$slash_candidate" <<<"$AVAILABLE"; then
      IMAGE="$candidate"
      API_LEVEL="$api"
      TARGET="$target"
      break 2
    fi
  done
done

# Android CLI listing can omit remote packages; probe installs in preference order.
if [[ -z "$IMAGE" ]]; then
  echo "Package listing did not expose a system image; probing installs."
  for api in 37.2 37.1 37.0 37 36.1 36; do
    for target in google_apis google_apis_ps16k default aosp_atd; do
      candidate="system-images;android-${api};${target};x86_64"
      slash_candidate="system-images/android-${api}/${target}/x86_64"
      installed=false
      if command -v android >/dev/null 2>&1; then
        if android sdk install "$slash_candidate" >/tmp/pixel11-sdk-install.log 2>&1; then
          installed=true
        fi
      fi
      if [[ "$installed" != true ]] && command -v sdkmanager >/dev/null 2>&1; then
        set +o pipefail
        yes | sdkmanager --install "$candidate" >/tmp/pixel11-sdk-install.log 2>&1
        sdk_status=${PIPESTATUS[1]}
        set -o pipefail
        if [[ "$sdk_status" -eq 0 ]]; then
          installed=true
        fi
      fi
      if [[ "$installed" == true ]]; then
        IMAGE="$candidate"
        API_LEVEL="$api"
        TARGET="$target"
        break 2
      fi
    done
  done
fi

if [[ -z "$IMAGE" ]]; then
  echo "No usable x86_64 system image found" >&2
  printf '%s\n' "$AVAILABLE" | tail -n 80 >&2 || true
  cat /tmp/pixel11-sdk-install.log >&2 || true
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
