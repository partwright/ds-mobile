#!/usr/bin/env bash
# The release assets of the tree this script sits in (docs/releasing.md): the gate, then the copy
# an app makes of the tag as a tarball, SHA256SUMS and the CHANGELOG's section as notes.md. Run by
# the release workflow on a pushed tag and by `scripts/publish.sh --dry-run` in a worktree at the
# tag, so both build alike. The tree must be the tag's: the copy clones the tag itself.
#   scripts/release.sh VERSION OUT
set -euo pipefail
cd "$(dirname "$0")/.."
version=${1:?usage: scripts/release.sh VERSION OUT}
out=${2:?usage: scripts/release.sh VERSION OUT}
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "release: $version is not X.Y.Z" >&2; exit 2; }
tag=v$version
for tool in git gzip node shasum tar; do
  command -v "$tool" >/dev/null || { echo "release: $tool not installed" >&2; exit 77; }
done

problems=()
[ "$(git rev-parse -q --verify "refs/tags/$tag^{commit}" || true)" = "$(git rev-parse HEAD)" ] ||
  problems+=("HEAD is not the tag $tag")
for f in ds/build.gradle.kts lint/build.gradle.kts; do
  grep -qx "version = \"$version\"" "$f" || problems+=("$f is not $version")
done
[ -f LICENSE ] || problems+=("no LICENSE")
notes=$(awk -v v="$version" '
  index($0, "## " v " - ") == 1 { on = 1; next }
  on && /^## / { exit }
  on { print }' CHANGELOG.md)
[ -n "$notes" ] || problems+=("CHANGELOG.md has no '## $version - <date>' section")
if [ ${#problems[@]} -gt 0 ]; then
  printf 'release: %s\n' "${problems[@]}" >&2
  exit 1
fi

rm -rf "$out" && mkdir -p "$out"
out=$(cd "$out" && pwd -P)
./check.sh
# The copy, made the way an app makes it: the tag cloned from this tree, its web half vendored.
app=$PWD/build/release-app
rm -rf "$app" && mkdir -p "$app/scripts"
cp scripts/vendor-ds-mobile.sh "$app/scripts/"
printf 'tag = "%s"\n' "$tag" >"$app/ds-mobile.toml"
DS_MOBILE_GIT="file://$PWD" "$app/scripts/vendor-ds-mobile.sh" --copy >&2
asset="ds-mobile-$version-copy.tar.gz"
# COPYFILE_DISABLE: no AppleDouble ._ files from a Mac's tar
(cd "$app/vendor" && COPYFILE_DISABLE=1 tar -cf - ds-mobile) | gzip -n >"$out/$asset"
(cd "$out" && shasum -a 256 "$asset" >SHA256SUMS)
printf '%s\n\nThe copy is checked by SHA256SUMS; docs/releasing.md says what it holds.\n' "$notes" >"$out/notes.md"
echo "release: built $tag from $(git rev-parse --short HEAD)"
(cd "$out" && ls -l && cat SHA256SUMS)
