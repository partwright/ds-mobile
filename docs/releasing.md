# Releasing

A version is cut locally first: bump, date, `git tag`. Apps on this machine build on that tag at
once, since the vendor script clones from the checkout up the tree before GitHub. Publishing it is a
second step, run when a build elsewhere needs the tag or a stranger should see it.

`scripts/publish.sh` only snapshots the tag and pushes it; the release is built by CI.
[`release.yml`](../.github/workflows/release.yml) runs on every pushed `v*` tag on Linux, where the
goldens are drawn: it checks out the tag with its LFS goldens, runs
[`scripts/release.sh`](../scripts/release.sh) (refusing a version, `LICENSE` or CHANGELOG section
the tag lacks, then the gate with the web half cloned from GitHub at its pin, the copy, the tarball,
`SHA256SUMS`) and runs `gh release create` with the CHANGELOG section as the notes.
`publish.sh --dry-run` runs the same script in a worktree at the tag, so a preview and the release
cannot drift. [`check.yml`](../.github/workflows/check.yml) runs the same
gate, with the same toolchain ([`actions/toolchain`](../.github/actions/toolchain/action.yml)), on
every push to `main` that touches more than docs, and on any ref by hand. Its runs on `main` save the
Gradle cache: a tag restores `main`'s caches and never another tag's, so without them every release
would build cold. A task whose inputs `main` already ran green comes back from that cache.

## One history

`main` tracks GitHub's `main`, so every commit on it goes public with the next `partlab push`. The
v0.1.0 to v0.7.0 tags pinned a web half whose tags before v1.14.0 are not public; on 2026-12-23
`main` moved onto the squashed public history (0.7.1 as its root) and the old one, with those tags,
went to the archived private repository `partwright/design-system-mobile`.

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
   `partwright/ds-mobile`, a GitHub tag on another commit, or an existing release. It pushes the LFS
   objects, then GitHub's `main` up to the tag's commit and the tag atomically, and prints the
   release run to watch.
5. A release run that failed outside the tree (a flake, an outage): `gh run rerun`. A cause in the
   tree: the next version.
6. Each app moves its `tag` when someone works in it.

A published tag is never moved or deleted: a fix is the next version.
