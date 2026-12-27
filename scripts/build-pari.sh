#!/usr/bin/env bash
# Reproducible PARI/GP 2.19.1 cross-compile for Android (arm64-v8a, x86_64)
# and an optional Linux host build used by native unit tests.
set -euo pipefail

PARI_VERSION="2.19.1"
PARI_SHA256="419553b11ff8c3ecb8e9031b7d91d7cee003a5d721e685fcb499565c96fe2943"
PARI_TARBALL="pari-${PARI_VERSION}.tar.gz"
PARI_DEBIAN_TARBALL="pari_${PARI_VERSION}.orig.tar.gz"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PARI_OUT_DIR="${PARI_OUT_DIR:-$ROOT_DIR/app/src/main/cpp/third_party/pari}"
PARI_CACHE_DIR="${PARI_CACHE_DIR:-$ROOT_DIR/build/pari-android}"
HOST_OUT_DIR="${HOST_OUT_DIR:-$ROOT_DIR/build/pari-host}"
ANDROID_API="${ANDROID_API:-25}"
NDK_VERSION="${NDK_VERSION:-30.0.16248370}"
JOBS="${JOBS:-$(getconf _NPROCESSORS_ONLN 2>/dev/null || echo 2)}"

OFFICIAL_URL="https://pari.math.u-bordeaux.fr/pub/pari/unix/${PARI_TARBALL}"
OFFICIAL_HTTP_URL="http://pari.math.u-bordeaux.fr/pub/pari/unix/${PARI_TARBALL}"
DEBIAN_URL="https://deb.debian.org/debian/pool/main/p/pari/${PARI_DEBIAN_TARBALL}"
DEBIAN_MIRROR_URL="https://mirror.iro.umontreal.ca/debian/debian/pool/main/p/pari/${PARI_DEBIAN_TARBALL}"

log() { printf '[build-pari] %s\n' "$*"; }
die() { printf '[build-pari] ERROR: %s\n' "$*" >&2; exit 1; }

need_cmd() {
  command -v "$1" >/dev/null 2>&1 || die "missing required command: $1"
}

verify_tarball() {
  local file="$1"
  echo "${PARI_SHA256}  ${file}" | sha256sum -c -
}

download_tarball() {
  local dest="$1"
  local url
  mkdir -p "$(dirname "$dest")"
  if [[ -f "$dest" ]] && verify_tarball "$dest" >/dev/null 2>&1; then
    log "using cached tarball $dest"
    return 0
  fi
  for url in "$OFFICIAL_URL" "$DEBIAN_URL" "$DEBIAN_MIRROR_URL" "$OFFICIAL_HTTP_URL"; do
    log "downloading $url"
    local timeout_args=(--connect-timeout 12 --max-time 180)
    if [[ "$url" == *"pari.math.u-bordeaux.fr"* ]]; then
      timeout_args=(--connect-timeout 8 --max-time 40)
    fi
    if curl -fL --retry 2 --retry-delay 1 "${timeout_args[@]}" -o "$dest.partial" "$url"; then
      mv "$dest.partial" "$dest"
      if verify_tarball "$dest"; then
        return 0
      fi
      log "checksum mismatch from $url"
    else
      log "download failed from $url"
    fi
    rm -f "$dest.partial" "$dest"
  done
  die "unable to download a verified PARI ${PARI_VERSION} tarball"
}

find_ndk() {
  if [[ -n "${ANDROID_NDK_HOME:-}" && -d "$ANDROID_NDK_HOME" ]]; then
    printf '%s\n' "$ANDROID_NDK_HOME"
    return
  fi
  if [[ -n "${ANDROID_NDK_ROOT:-}" && -d "$ANDROID_NDK_ROOT" ]]; then
    printf '%s\n' "$ANDROID_NDK_ROOT"
    return
  fi
  local sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [[ -n "$sdk" && -d "$sdk/ndk/$NDK_VERSION" ]]; then
    printf '%s\n' "$sdk/ndk/$NDK_VERSION"
    return
  fi
  die "Android NDK $NDK_VERSION not found. Set ANDROID_NDK_HOME or ANDROID_HOME."
}

ndk_host_tag() {
  local ndk="$1"
  local prebuilt="$ndk/toolchains/llvm/prebuilt"
  local tag
  for tag in linux-x86_64 linux-aarch64 darwin-x86_64 darwin-arm64 windows-x86_64; do
    if [[ -d "$prebuilt/$tag" ]]; then
      printf '%s\n' "$tag"
      return
    fi
  done
  die "unable to find NDK prebuilt toolchain under $prebuilt"
}

PLOT_ENGINE_STAMP="svg-capture-v1"

lib_has_plot_symbols() {
  local lib="$1"
  local nm_bin="nm"
  if command -v llvm-nm >/dev/null 2>&1; then
    nm_bin="llvm-nm"
  fi
  local symbols
  symbols="$("$nm_bin" -g "$lib" 2>/dev/null || true)"
  if [[ -z "$symbols" ]]; then
    symbols="$(nm -g "$lib" 2>/dev/null || true)"
  fi
  grep -F "rect2svg" <<< "$symbols" >/dev/null || return 1
  grep -F "plotexport" <<< "$symbols" >/dev/null || return 1
  grep -F "pari_set_plot_engine" <<< "$symbols" >/dev/null || return 1
}

already_built() {
  local prefix="$1"
  [[ -f "$prefix/lib/libpari.a" && -f "$prefix/include/pari/pari.h" && -f "$prefix/include/pari/paricfg.h" ]] || return 1
  if [[ -f "$prefix/calculer-plot-engine.txt" && "$(cat "$prefix/calculer-plot-engine.txt")" == "$PLOT_ENGINE_STAMP" ]]; then
    return 0
  fi
  if lib_has_plot_symbols "$prefix/lib/libpari.a"; then
    printf '%s\n' "$PLOT_ENGINE_STAMP" > "$prefix/calculer-plot-engine.txt"
    return 0
  fi
  return 1
}

verify_plot_symbols() {
  local prefix="$1"
  local lib="$prefix/lib/libpari.a"
  lib_has_plot_symbols "$lib" || die "libpari is missing SVG plot symbols (rect2svg/plotexport/pari_set_plot_engine)"
  printf '%s\n' "$PLOT_ENGINE_STAMP" > "$prefix/calculer-plot-engine.txt"
  log "verified SVG plot symbols in $lib"
}

install_elldata() {
  local prefix="$1"
  local dest="$prefix/share/pari/elldata"
  mkdir -p "$dest"
  if [[ -f "$dest/ell0" && -f "$dest/ell11" ]]; then
    log "elldata already present at $dest"
    return 0
  fi
  local vendored="$ROOT_DIR/app/src/main/assets/pari/elldata"
  if [[ -f "$vendored/ell0" && -f "$vendored/ell11" ]]; then
    cp "$vendored/ell0" "$vendored/ell11" "$dest/"
    log "installed vendored elldata into $dest"
    return 0
  fi
  local deb="$PARI_CACHE_DIR/pari-elldata_0.20210301-1_all.deb"
  local url="https://deb.debian.org/debian/pool/main/p/pari-elldata/pari-elldata_0.20210301-1_all.deb"
  if [[ ! -f "$deb" ]]; then
    log "downloading $url"
    curl -fL --retry 3 --connect-timeout 12 --max-time 180 -o "$deb.partial" "$url"
    mv "$deb.partial" "$deb"
  fi
  local tmp
  tmp="$(mktemp -d)"
  (
    cd "$tmp"
    ar x "$deb"
    tar -xf data.tar.*
    mkdir -p "$dest"
    gzip -dc usr/share/pari/elldata/ell0.gz > "$dest/ell0"
    gzip -dc usr/share/pari/elldata/ell11.gz > "$dest/ell11"
  )
  rm -rf "$tmp"
  log "installed elldata subset (conductors 0 and 11) into $dest"
}

build_one() {
  local abi="$1"
  local host="$2"
  local kernel="$3"
  local clang_triple="$4"
  local prefix="$PARI_OUT_DIR/$abi"
  local src_root="$PARI_CACHE_DIR/src"
  local build_dir="$PARI_CACHE_DIR/build-$abi"
  local ndk toolchain cc cxx

  if already_built "$prefix"; then
    log "$abi already present at $prefix"
    install_elldata "$prefix"
    return 0
  fi

  ndk="$(find_ndk)"
  toolchain="$ndk/toolchains/llvm/prebuilt/$(ndk_host_tag "$ndk")"
  cc="$toolchain/bin/${clang_triple}${ANDROID_API}-clang"
  cxx="$toolchain/bin/${clang_triple}${ANDROID_API}-clang++"
  [[ -x "$cc" ]] || die "missing compiler $cc"

  log "building PARI ${PARI_VERSION} for $abi ($host / kernel $kernel)"
  rm -rf "$build_dir" "$prefix"
  mkdir -p "$build_dir" "$prefix"
  cp -a "$src_root/pari-${PARI_VERSION}/." "$build_dir/"

  (
    cd "$build_dir"
    export CC="$cc"
    export CXX="$cxx"
    export AR="$toolchain/bin/llvm-ar"
    export RANLIB="$toolchain/bin/llvm-ranlib"
    export LD="$cc"
    export CFLAGS="-fPIC -O2 -ffunction-sections -fdata-sections"
    export LDFLAGS="-fPIC"
    export DLLDFLAGS="-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384"
    export RUNTEST="$ROOT_DIR/scripts/pari-runtest.sh"
    ./Configure \
      --host="$host" \
      --kernel="$kernel" \
      --graphic=svg \
      --without-readline \
      --without-gmp \
      --prefix="$prefix"
    # PARI's Makefile resolves the object directory from the build machine,
    # so pin it to the directory produced by the cross Configure step.
    objdir="$(find . -maxdepth 1 -type d -name 'O*' | head -n 1)"
    [[ -n "$objdir" ]] || die "PARI Configure did not create an object directory for $abi"
    printf '#!/bin/sh\necho %s\n' "${objdir#./}" > config/objdir
    chmod +x config/objdir
    make -j"$JOBS" gp
    make -C "${objdir#./}" -j"$JOBS" lib-sta
    make install-nodata
    make install-lib-sta
    make install-data
  )

  install_elldata "$prefix"
  verify_plot_symbols "$prefix"
  already_built "$prefix" || die "PARI install for $abi did not produce libpari.a and headers"
  if [[ -f "$prefix/lib/libpari.so" ]]; then
    log "$abi shared library: $prefix/lib/libpari.so"
  fi
  log "$abi static library: $prefix/lib/libpari.a"
}

build_host() {
  local prefix="$HOST_OUT_DIR"
  local src_root="$PARI_CACHE_DIR/src"
  local build_dir="$PARI_CACHE_DIR/build-host"

  if already_built "$prefix"; then
    log "host PARI already present at $prefix"
    install_elldata "$prefix"
    return 0
  fi

  log "building PARI ${PARI_VERSION} for the Linux host"
  rm -rf "$build_dir" "$prefix"
  mkdir -p "$build_dir" "$prefix"
  cp -a "$src_root/pari-${PARI_VERSION}/." "$build_dir/"
  (
    cd "$build_dir"
    export CFLAGS="-fPIC -O2"
    ./Configure \
      --graphic=svg \
      --without-readline \
      --without-gmp \
      --prefix="$prefix"
    make -j"$JOBS" gp
    objdir="$(find . -maxdepth 1 -type d -name 'O*' | head -n 1)"
    make -C "${objdir#./}" -j"$JOBS" lib-sta
    make install-nodata
    make install-lib-sta
    make install-data
  )
  install_elldata "$prefix"
  verify_plot_symbols "$prefix"
  already_built "$prefix" || die "host PARI install failed"
}

main() {
  local mode="${1:-android}"
  need_cmd curl
  need_cmd sha256sum
  need_cmd tar
  need_cmd make
  need_cmd perl
  need_cmd cc

  mkdir -p "$PARI_CACHE_DIR/src" "$PARI_OUT_DIR"
  local tarball="$PARI_CACHE_DIR/$PARI_TARBALL"
  download_tarball "$tarball"

  if [[ ! -d "$PARI_CACHE_DIR/src/pari-${PARI_VERSION}" ]]; then
    tar -xzf "$tarball" -C "$PARI_CACHE_DIR/src"
  fi

  if [[ "$mode" == android || "$mode" == all ]]; then
    perl "$ROOT_DIR/scripts/pari-keypad-catalog.pl" "$PARI_CACHE_DIR/src/pari-${PARI_VERSION}" > "$PARI_OUT_DIR/keypad-catalog.tsv.tmp"
    mv "$PARI_OUT_DIR/keypad-catalog.tsv.tmp" "$PARI_OUT_DIR/keypad-catalog.tsv"
  fi

  case "$mode" in
    android)
      build_one "arm64-v8a" "aarch64-linux" "aarch64" "aarch64-linux-android"
      build_one "x86_64" "x86_64-linux" "x86_64" "x86_64-linux-android"
      ;;
    host)
      build_host
      ;;
    all)
      build_one "arm64-v8a" "aarch64-linux" "aarch64" "aarch64-linux-android"
      build_one "x86_64" "x86_64-linux" "x86_64" "x86_64-linux-android"
      build_host
      ;;
    *)
      die "usage: $0 [android|host|all]"
      ;;
  esac
}

main "$@"
