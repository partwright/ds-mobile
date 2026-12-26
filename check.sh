#!/usr/bin/env bash
# The gate, cheapest question first:
#
#   1. Do every build's catalog and Gradle wrapper agree (scripts/versions.py, and its tests), and does
#      every classpath here resolve Compose at the catalog's pins (scripts/compose.py)?
#   2. Is the pinned web half vendored, so the emitter can write the themes?
#   3. Do the detekt rules catch what they should, and does the library pass them itself?
#   4. Do the library and the reference's Android app compile, do the reference's tests pass, and does it draw
#      every public widget in every theme and scheme as screenshots/ holds it (scripts/goldens.sh, on Linux)?
#   5. Does the copy an app commits hold only what it should, and compile without node (scripts/check-copy.sh)?
#
# --fast skips the goldens. Exit 77 without python3, node or a JDK, or, for the goldens, without a
# glibc Linux host or Docker. Without a lab checkout above, step 1 checks this repository's own
# classpaths only; the web half then comes from DS_GIT (scripts/vendor-ds.sh).
set -euo pipefail
cd "$(dirname "$0")"
FAST=false
[[ "${1:-}" == "--fast" ]] && FAST=true
for tool in python3 node java; do
  command -v "$tool" >/dev/null || { echo "$tool missing" >&2; exit 77; }
done
python3 -m unittest discover -s scripts -q
# The apps' catalogs live in the lab; a clone of this repository alone (CI) has none to compare.
python3 scripts/versions.py || [ $? -eq 77 ]
python3 scripts/compose.py
# Quiet when it works; a failure runs it again to show why.
scripts/vendor-ds.sh >/dev/null 2>&1 || scripts/vendor-ds.sh
./gradlew -q --console=plain :lint:test :ds:compileAndroidMain :referenceAndroid:compileDebugKotlin :reference:jvmTest
scripts/check-copy.sh
$FAST && { echo "OK (fast): goldens not compared"; exit 0; }
scripts/goldens.sh
echo "versions agree, lint holds, library, reference and an app's copy build for Android, goldens match"
