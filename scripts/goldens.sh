#!/usr/bin/env bash
# The goldens, screenshots/, drawn on Linux: here on such a host with glibc, elsewhere in a
# container, since each system smooths text its own way. 77 with neither.
#   scripts/goldens.sh            compare the gallery with screenshots/
#   scripts/goldens.sh --record   rewrite them after a visual change
set -euo pipefail
cd "$(dirname "$0")/.."

mode=compare
case "${1:-}" in
  "") ;;
  --record) mode=record ;;
  *) echo "usage: scripts/goldens.sh [--record]" >&2; exit 2 ;;
esac
task=(:reference:goldens "-Pgoldens=$mode" -q --console=plain)

if [[ "$(uname -s)" == Linux && ! -f /etc/alpine-release ]]; then
  ./gradlew "${task[@]}"
  exit
fi
command -v docker >/dev/null && docker info >/dev/null 2>&1 || {
  echo "goldens: not a glibc Linux host, and no Docker" >&2
  exit 77
}

# The JDK and what Compose's drawing library links to; Gradle's cache outlives the run in a volume.
image=ds-mobile-goldens
docker build --quiet --platform linux/arm64 --tag "$image" - >/dev/null <<'DOCKERFILE'
FROM eclipse-temurin:21-jdk-noble
RUN apt-get update -qq && apt-get install -y -qq libegl1 libgl1 libfontconfig1 libx11-6 nodejs >/dev/null
DOCKERFILE

# A copy, links followed: the host's build/ and .gradle/ hold its own paths, and vendor/ links outside.
tree=build/goldens-linux
mkdir -p "$tree"
rsync -aL --delete --exclude /build --exclude /.git --exclude '/*/build' --exclude .gradle --exclude .kotlin \
  --exclude /screenshots --exclude local.properties ./ "$tree/"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
docker run --rm --platform linux/arm64 -w /w \
  -v "$PWD/$tree:/w" -v "$PWD/screenshots:/w/screenshots" -v ds-mobile-gradle:/gradle -v "$sdk:/sdk:ro" \
  -e GRADLE_USER_HOME=/gradle -e ANDROID_HOME=/sdk "$image" ./gradlew "${task[@]}"
