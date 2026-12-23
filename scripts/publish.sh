#!/usr/bin/env bash
# Publishes the local tag v<version> to GitHub (docs/releasing.md); the release workflow gates,
# builds and uploads it once the tag lands. GitHub gets no local history: its main is the branch
# `public`, one commit per release holding the tag's tree, the first with no parent, and its tag
# names that commit, so the local tag never moves.
#   scripts/publish.sh VERSION            refuse unless every check passes, then snapshot and push
#   scripts/publish.sh --dry-run VERSION  the checks as warnings, then scripts/release.sh in a
#                                         worktree at the tag, as the workflow runs it; nothing pushed
# Dry-run assets land in build/release/v<version>.
set -euo pipefail
cd "$(dirname "$0")/.."
REPO=partwright/ds-mobile
BRANCH=main
PUBLIC=public

dry=""
[ "${1:-}" = "--dry-run" ] && { dry=1; shift; }
version=${1:?usage: scripts/publish.sh [--dry-run] VERSION}
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "publish: $version is not X.Y.Z" >&2; exit 2; }
tag=v$version
for tool in gh git git-lfs; do
  command -v "$tool" >/dev/null || { echo "publish: $tool not installed" >&2; exit 77; }
done

problems=()
[ -z "$(git status --porcelain)" ] || problems+=("uncommitted or untracked files")
[ "$(git branch --show-current)" = "$BRANCH" ] || problems+=("not on $BRANCH")
commit=$(git rev-parse -q --verify "refs/tags/$tag^{commit}") || {
  echo "publish: no local tag $tag: cut the release first (docs/releasing.md)" >&2
  exit 1
}
tree=$(git rev-parse "$commit^{tree}")
git merge-base --is-ancestor "$commit" "$BRANCH" || problems+=("$tag is not on $BRANCH")
git show "$commit:ds/build.gradle.kts" | grep -qx "version = \"$version\"" ||
  problems+=("ds/build.gradle.kts at ${commit:0:7} is not $version")
git show "$commit:LICENSE" >/dev/null 2>&1 || problems+=("$tag has no LICENSE")
notes=$(git show "$commit:CHANGELOG.md" | awk -v v="$version" '
  index($0, "## " v " - ") == 1 { on = 1; next }
  on && /^## / { exit }
  on { print }')
[ -n "$notes" ] || problems+=("CHANGELOG.md has no '## $version - <date>' section")
# The tree goes public, and the scan of every commit covers it.
scripts/privacy-history.sh || problems+=("scripts/privacy-history.sh found something")
origin=$(git remote get-url origin 2>/dev/null || true)
[[ "$origin" == *"github.com"[:/]"$REPO"* ]] || problems+=("origin is '$origin', not $REPO")
# An upstream on main would let `partlab push` publish the local history.
[ -z "$(git config --get "branch.$BRANCH.remote" || true)" ] || problems+=("$BRANCH has an upstream")
listed=$(git ls-remote origin "refs/tags/$tag" "refs/tags/$tag^{}" 2>/dev/null) ||
  { echo "publish: origin unreachable" >&2; exit 77; }
# A peeled line, when present, is the commit an annotated tag names.
remote=$(awk '{print $1}' <<<"$listed" | tail -1)
# The public commit: the branch's tip when a failed run already made it, else a new one on top.
public=$(git rev-parse -q --verify "refs/heads/$PUBLIC" || true)
if [ -n "$public" ] && [ "$(git rev-parse "$public^{tree}")" = "$tree" ]; then
  snap=$public
elif [ -n "$public" ]; then
  snap=$(git commit-tree "$tree" -p "$public" -m "ds-mobile: release $version")
else
  snap=$(git commit-tree "$tree" -m "ds-mobile: first public release, $version")
fi
[ -z "$remote" ] || [ "$remote" = "$snap" ] || problems+=("$tag on GitHub is ${remote:0:7}, not ${snap:0:7}")
gh release view "$tag" --repo "$REPO" >/dev/null 2>&1 && problems+=("release $tag exists on $REPO")
[ -n "$dry" ] || gh auth status >/dev/null 2>&1 || problems+=("gh not logged in")
if [ ${#problems[@]} -gt 0 ]; then
  printf 'publish: %s\n' "${problems[@]}" >&2
  [ -n "$dry" ] || exit 1
  echo "publish: dry run goes on; a real run stops here" >&2
fi

if [ -n "$dry" ]; then
  out=$PWD/build/release/$tag
  rm -rf "$out"
  # The tag's own tree and script, in a worktree that shares this checkout's LFS objects.
  git worktree add --quiet --detach "$out/gate" "$commit"
  trap 'git worktree remove --force "$out/gate" 2>/dev/null || true' EXIT
  [ -x "$out/gate/scripts/release.sh" ] || { echo "publish: $tag predates scripts/release.sh" >&2; exit 1; }
  "$out/gate/scripts/release.sh" "$version" "$out/assets"
  echo "publish: dry run, nothing pushed; GitHub's main would be ${snap:0:7}; notes:"
  cat "$out/assets/notes.md"
  exit 0
fi

git update-ref "refs/heads/$PUBLIC" "$snap" "${public:-}"
# The objects first: this checkout has no git-lfs pre-push hook, and labsync wants none.
git lfs push origin "$snap"
git push --atomic origin "$snap:refs/heads/main" "$snap:refs/tags/$tag"
# The run the tag started; GitHub lists it a few seconds after the push.
run=""
for _ in 1 2 3 4 5 6 7 8 9 10; do
  run=$(gh run list --repo "$REPO" --workflow release.yml --commit "$snap" --limit 1 --json url -q '.[0].url' 2>/dev/null || true)
  [ -z "$run" ] || break
  sleep 3
done
echo "publish: pushed $tag as ${snap:0:7}; the release builds at ${run:-https://github.com/$REPO/actions/workflows/release.yml}"
