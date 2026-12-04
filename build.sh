#!/bin/sh
# Build Clean-Room Lazy JIT Android APK for Pizza Tower in Docker (no PC files needed at build time):
#   ./build.sh --lazy
set -e
ROOT=$(cd "$(dirname "$0")" && pwd)
IMAGE=${IMAGE:-pizzatower-build}

if ! docker image inspect "$IMAGE" >/dev/null 2>&1; then
  echo "== building Docker image $IMAGE (first run only)"
  docker build -t "$IMAGE" "$ROOT/docker"
fi

exec docker run --rm \
  -v "$ROOT":/w \
  -w /w \
  -e JOBS="${JOBS:-$(nproc 2>/dev/null || echo 8)}" \
  -e FORCE="${FORCE:-}" \
  -e PIZZATOWER_KEYSTORE="${PIZZATOWER_KEYSTORE:-}" \
  -e PIZZATOWER_KEYSTORE_PASSWORD="${PIZZATOWER_KEYSTORE_PASSWORD:-}" \
  -e PIZZATOWER_KEY_ALIAS="${PIZZATOWER_KEY_ALIAS:-}" \
  -e PIZZATOWER_KEY_PASSWORD="${PIZZATOWER_KEY_PASSWORD:-}" \
  "$IMAGE" sh tools/build.sh --lazy
