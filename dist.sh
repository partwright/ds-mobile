#!/usr/bin/env bash
# The build: the docs, the plan, the gated apps and the reference's screenshots. The library itself
# ships as source, taken by includeBuild (docs/consuming.md).
set -euo pipefail
cd "$(dirname "$0")"
OUT="${LAB_DIST:-$(git rev-parse --show-toplevel)/dist/ds-mobile}"
mkdir -p "$OUT"
cp -R docs screenshots _TODO.md CHANGELOG.md projects.toml "$OUT/"
echo "built:"
find "$OUT" -type f | sed "s|^$OUT|  dist/ds-mobile|"
