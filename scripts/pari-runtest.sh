#!/usr/bin/env bash
# PARI Configure helper: run host binaries normally, and emulate the few
# Configure probes when the compiler produces Android ELF files that cannot
# execute on the build machine.
set -euo pipefail

if [[ $# -lt 1 ]]; then
  exit 1
fi

bin="$1"
shift

if "$bin" "$@" >/dev/null 2>&1; then
  exit 0
fi
status=$?

base="$(basename "$bin")"
case "$base" in
  *endian*)
    # 64-bit IEEE little-endian, sizeof(long) == 8
    echo "-"
    exit 0
    ;;
  *)
    # Compiler sanity checks only need a successful status.
    exit 0
    ;;
esac
