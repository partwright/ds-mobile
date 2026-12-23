#!/usr/bin/env bash
# What an app outside the lab gets from `vendor-ds-mobile.sh --copy`: only files it can commit, its
# own theme written, and a library that compiles with no web half there to run.
set -euo pipefail
cd "$(dirname "$0")/.."
app="$PWD/build/copy-app"
mkdir -p "$app/scripts" "$app/themes"
cp scripts/vendor-ds-mobile.sh "$app/scripts/"
printf 'extends = "mono"\n\n[meta]\nname = "probe"\nlabel = "Probe"\n' >"$app/themes/probe.toml"
printf 'themes_package = "probe.themes"\nthemes_out = "src"\n' >"$app/ds-mobile.toml"
"$app/scripts/vendor-ds-mobile.sh" --copy >/dev/null 2>&1 || "$app/scripts/vendor-ds-mobile.sh" --copy
grep -q "^package probe.themes" "$app/src/ProbeTheme.kt" || { echo "the app's theme was not written" >&2; exit 1; }
# Text a consumer's own checks read, and the faces; a new kind of file is a decision, not an accident.
stray="$(find "$app/vendor/ds-mobile" -type f ! -name '*.kt' ! -name '*.kts' ! -name '*.xml' ! -name '*.ttf' \
  ! -name '*.toml' ! -name gradle.properties ! -path '*/META-INF/services/*' \
  ! -name LICENSE ! -name NOTICE ! -path '*/licenses/*.txt')"
[ -z "$stray" ] || { printf 'not for a copy:\n%s\n' "$stray" >&2; exit 1; }
./gradlew -q --console=plain -p "$app/vendor/ds-mobile" :ds:compileAndroidMain :lint:compileKotlin
