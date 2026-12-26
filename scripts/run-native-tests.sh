#!/usr/bin/env bash
# Build a Linux host libpari and run Android-independent PARI engine tests.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
HOST_OUT_DIR="${HOST_OUT_DIR:-$ROOT_DIR/build/pari-host}"
TEST_BUILD_DIR="${TEST_BUILD_DIR:-$ROOT_DIR/build/native-tests}"

"$ROOT_DIR/scripts/build-pari.sh" host

cmake -S "$ROOT_DIR/native" -B "$TEST_BUILD_DIR" \
  -DPARI_PREFIX="$HOST_OUT_DIR" \
  -DCMAKE_C_COMPILER="${CC:-gcc}" \
  -DCMAKE_CXX_COMPILER="${CXX:-g++}" \
  -DCMAKE_BUILD_TYPE=Release
cmake --build "$TEST_BUILD_DIR" -j"$(getconf _NPROCESSORS_ONLN 2>/dev/null || echo 2)"
"$TEST_BUILD_DIR/pari_engine_test"
