#!/usr/bin/env bash
# An app copies this file into its own scripts/ unchanged; docs/consuming.md says why and how.
set -euo pipefail

# Where a tag is cloned from on a machine whose checkout up the tree lacks it, or has none; both
# halves are public, so the clone needs no credentials.
DS_MOBILE_GIT="${DS_MOBILE_GIT:-https://github.com/partwright/ds-mobile.git}"

usage() {
  cat <<'USAGE'
usage: scripts/vendor-ds-mobile.sh [--copy]

Puts the mobile design system at vendor/ds-mobile, with the web half it pins inside it, for the
app's settings.gradle.kts to includeBuild("vendor/ds-mobile").

  tag = "vX.Y.Z" in ds-mobile.toml   clone ds-mobile at that tag once into
                                     ~/.cache/ds-mobile/<tag>/, vendor its web half there, and
                                     link vendor/ds-mobile to it
  no tag                             link the checkout found up the tree, live
  --copy                             what the app's build needs and nothing else, to commit: the
                                     library and its lint as sources, the themes already written
                                     as Kotlin, so building it takes a JDK and the Android SDK
                                     and no node. The app's own themes/ are written too, as
                                     ds-mobile.toml says:
                                       themes_package = "<app>.themes"
                                       themes_out = "<a source folder of the app>"

Exit 77 without git or node.
USAGE
}

mode="link"
case "${1:-}" in
  "") ;;
  --copy) mode="copy" ;;
  -h | --help) usage; exit 0 ;;
  *) usage >&2; exit 2 ;;
esac

cd "$(dirname "$0")/.."
command -v git >/dev/null || { echo "git not installed" >&2; exit 77; }
command -v node >/dev/null || { echo "node not installed" >&2; exit 77; }

# The first repository up the tree holding projects/design-system/<half>.
checkout() {
  local dir root
  dir="$(dirname "$PWD")"
  while root="$(git -C "$dir" rev-parse --show-toplevel 2>/dev/null)"; do
    if [ -d "$root/projects/design-system/$1" ]; then
      echo "$root/projects/design-system/$1"
      return
    fi
    dir="$(dirname "$root")"
  done
  echo "no repository above $PWD holds projects/design-system/$1" >&2
  exit 1
}

# Command substitution drops errexit in bash 3.2, so these functions exit on failure by hand.

# A tag is immutable, so its vendoring is cached once per machine; made in a scratch folder and
# moved into place, so a failed or concurrent run never leaves a half-made one behind.
pinned() {
  local tag="$1" cache="$HOME/.cache/ds-mobile" url web build source
  if [ ! -d "$cache/$tag/vendor/design-system" ]; then
    # The checkout wins when it holds the tag, so a release needs no push to be used here.
    url="$DS_MOBILE_GIT"
    if source="$(checkout ds-mobile 2>/dev/null)" &&
      git -C "$source" rev-parse --quiet --verify "refs/tags/$tag" >/dev/null; then
      url="file://$source"
    fi
    # The clone sits outside the lab: its web vendoring is told where the web half lives.
    web="$(checkout ds-web 2>/dev/null)" && web="file://$web" || web="${DS_GIT:-https://github.com/partwright/ds-web.git}"
    mkdir -p "$cache"
    build="$(mktemp -d "$cache/.$tag.XXXXXX")"
    # Expanded now: the local is gone by the time the trap runs.
    trap "rm -rf '$build'" EXIT
    # The LFS files are the goldens: skipped, so a machine without git-lfs clones alike.
    GIT_LFS_SKIP_SMUDGE=1 git -c advice.detachedHead=false clone --quiet --branch "$tag" --depth 1 \
      "$url" "$build/ds-mobile" || exit 1
    DS_GIT="$web" "$build/ds-mobile/scripts/vendor-ds.sh" >&2 || exit 1
    rm -rf "${cache:?}/$tag"
    # vendor/design-system links an absolute path, so the move keeps it.
    mv "$build/ds-mobile" "$cache/$tag" || exit 1
  fi
  echo "$cache/$tag"
}

live() {
  local source
  source="$(checkout ds-mobile)" || exit 1
  "$source/scripts/vendor-ds.sh" >&2 || exit 1
  echo "$source"
}

setting() { grep -m1 "^$1 = \"" ds-mobile.toml 2>/dev/null | cut -d'"' -f2 || true; }

tag="$(setting tag)"
themes_package="$(setting themes_package)"
themes_out="$(setting themes_out)"
if [ "$mode" = "copy" ] && [ -d themes ] && { [ -z "$themes_package" ] || [ -z "$themes_out" ]; }; then
  echo "themes/ needs themes_package and themes_out in ds-mobile.toml" >&2
  exit 1
fi
if [ -n "$tag" ]; then source="$(pinned "$tag")"; else source="$(live)"; fi

mkdir -p vendor
rm -rf vendor/ds-mobile
if [ "$mode" = "copy" ]; then
  # Named one by one, since all of it is committed: no docs, tests, reference or ignore files. The
  # licences travel with the faces they cover; a tag before 0.6.1 has none.
  mkdir -p vendor/ds-mobile
  legal=()
  for f in LICENSE NOTICE licenses; do [ ! -e "$source/$f" ] || legal+=("$f"); done
  (cd "$source" && tar -cf - --exclude build --exclude .DS_Store \
    settings.gradle.kts build.gradle.kts gradle.properties gradle/libs.versions.toml \
    ds/build.gradle.kts ds/src lint/build.gradle.kts lint/src/main ${legal[@]+"${legal[@]}"}) |
    (cd vendor/ds-mobile && tar -xf -)
  emit=(node "$source/vendor/design-system/bin/ds.js" tokens --kotlin)
  # Where ds/build.gradle.kts looks before it runs the emitter itself.
  "${emit[@]}" --out vendor/ds-mobile/ds/src/tokens/kotlin >/dev/null
  if [ -d themes ]; then "${emit[@]}" --themes themes --package "$themes_package" --out "$themes_out"; fi
else
  ln -s "$source" vendor/ds-mobile
fi
echo "vendor/ds-mobile: ${tag:-live} from $source"
