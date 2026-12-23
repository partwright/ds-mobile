# Releasing

A version is cut locally first: bump, date, `git tag`. Apps on this machine build on that tag at
once, since the vendor script clones from the checkout up the tree before GitHub. Publishing it is a
second step, run when a build elsewhere needs the tag or a stranger should see it.

`scripts/publish.sh` only snapshots the tag and pushes it; the release is built by CI.
[`release.yml`](../.github/workflows/release.yml) runs on every pushed `v*` tag on macOS, where the
goldens were recorded: it checks out the tag with its LFS goldens, runs
[`scripts/release.sh`](../scripts/release.sh) (refusing a version, `LICENSE` or CHANGELOG section
the tag lacks, then the gate with the web half cloned from GitHub at its pin, the copy, the tarball,
`SHA256SUMS`) and runs `gh release create` with the CHANGELOG section as the notes.
`publish.sh --dry-run` runs the same script in a worktree at the tag, so a preview and the release
cannot drift. Unlike local-llm and sysroot, built on the Mac on purpose, this build takes about a
minute with no cold-cache cost worth keeping it here. [`check.yml`](../.github/workflows/check.yml)
gates any ref by hand, with the same toolchain
([`actions/toolchain`](../.github/actions/toolchain/action.yml)).

## Two histories

GitHub never sees this checkout's `main`. Rewriting it would fork it on every machine labsync keeps
in step (a diverged main checkout is a refusal there), and its v0.1.0 to v0.6.0 tags pin a web half
whose tags before v1.14.0 are not public. So `main` and those tags stay local and on the private
mirror; the public history is the local branch `public`: one commit per release holding exactly its
tag's tree, the first with no parent. `publish.sh` makes it with `git commit-tree` and pushes it as
GitHub's `main` and as the tag there; the local tag stays on its `main` commit.

`main` has no upstream, so `partlab push` holds this checkout. Never `git push origin main` or an
old tag.

## LFS

`screenshots/*.png`, the goldens, live in Git LFS (`.gitattributes`). The gate reads them; an app's
build never does, so `vendor-ds-mobile.sh` clones with `GIT_LFS_SKIP_SMUDGE=1` and works without
git-lfs. `publish.sh` runs `git lfs push origin` itself, since the checkout has no git-lfs pre-push
hook; labsync carries the objects to the mirror on its own. A machine without git-lfs gets pointers
and a failing golden test, nothing else.

## What a release holds

- **The tag**: apps take this half as source, cloned by tag over HTTPS with no credentials
  ([consuming.md](consuming.md)).
- **`ds-mobile-X.Y.Z-copy.tar.gz`**: what `vendor-ds-mobile.sh --copy` puts at `vendor/ds-mobile`
  for that tag: the library and lint sources, the themes already written as Kotlin, `LICENSE`,
  `NOTICE`, the font licences. It builds inside an app with a JDK and the Android SDK alone: no
  node, no web half, no git.
- **`SHA256SUMS`** for it. GitHub's source archives cover the plain sources.

Not Maven artifacts: an app's own themes come from the web half's emitter at copy or build time, and
an AAR would add signing, a portal account and a second way to pin, for three apps that build from
source.

## Steps

1. A web release this half needs is published first and pinned in `ds.toml`.
2. Bump `version` in `ds/build.gradle.kts` and `lint/build.gradle.kts`, turn `## Unreleased` into
   `## X.Y.Z - <date>`, commit, `git tag vX.Y.Z`.
3. `scripts/publish.sh --dry-run X.Y.Z`: every check as a warning, `scripts/privacy-history.sh` over
   every commit, then `scripts/release.sh` in a worktree at the tag; assets in
   `build/release/vX.Y.Z/assets/`. Run it: a tag the workflow then fails on is public already and
   never moves.
4. `scripts/publish.sh X.Y.Z`: refuses a dirty tree, another branch, a version or CHANGELOG section
   the tag lacks, a tag without `LICENSE`, a privacy hit, an origin other than
   `partwright/ds-mobile`, an upstream on `main`, a GitHub tag on another commit, or an existing
   release. It moves `public`, pushes the LFS objects, then GitHub's `main` and the tag atomically,
   and prints the release run to watch.
5. A release run that failed outside the tree (a flake, an outage): `gh run rerun`. A cause in the
   tree: the next version.
6. Each app moves its `tag` when someone works in it.

A published tag is never moved or deleted: a fix is the next version.
