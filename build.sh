#!/bin/sh
# Build the clean-room Android APK for Pizza Tower in Docker (no PC files needed at build time):
#   ./build.sh --lazy                  prebuilt Lazy-JIT APK (on-device Cranelift JIT)
#   ./build.sh --aot <cache.bin>       self-build AOT APK: a harvested ARM64 code cache (exported
#                                      from the launcher) is baked into the assets; the Lazy JIT
#                                      stays the fallback for functions the cache lacks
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
  "$IMAGE" sh tools/build.sh "$@"
