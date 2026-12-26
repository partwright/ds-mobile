# ds-mobile

The lab design system's Compose Multiplatform half, for coderote, anketa and iconoclast: themes
generated from the web half's TOML by its emitter, the shared foundation-only widgets, a desktop
reference app, a detekt lint for consumers and the gate holding every app's dependency versions
together. Its own public repository, `partwright/ds-mobile`, ignored by the lab repo, Apache-2.0.
[docs/goal.md](docs/goal.md) is the end state, [_TODO.md](_TODO.md) the way. How a change crosses
both halves: [the group's CLAUDE.md](../CLAUDE.md).

## Commands

- `./check.sh` — the version gate and its tests, the web half vendored at its pin, the lint's tests
  (the library linted too), `:ds` compiled for Android, the goldens, an app's `--copy` compiled
  without the web half; `--fast` skips the goldens; 77 without python3, node, a JDK or Docker.
- `./gradlew :reference:run` — the desktop reference, its View menu switching phone and tablet
  width; `scripts/goldens.sh --record` recaptures `screenshots/`, on Linux: in Docker on a Mac.
- `./gradlew :referenceAndroid:installDebug` — the same gallery on an emulator;
  [`scripts/reference.walk`](scripts/reference.walk) walks its groups by test tag with the lab's
  [android-walk](../../../tools/AGENTS/skills/android-walk/SKILL.md), shots into
  `.cache/ds-mobile/review/walk/`.
- [`scripts/versions.py`](scripts/versions.py) `[--app NAME]` — the version gate over the catalogs
  and Gradle wrappers in [`projects.toml`](projects.toml); an app's gate passes its own name and
  sees only what involves it. [`scripts/compose.py`](scripts/compose.py) `[--app NAME]` — every
  module's classpaths resolve Compose at this catalog's pins, through Gradle.
- [`scripts/vendor-ds.sh`](scripts/vendor-ds.sh) — the web half's script, copied unchanged: `tag` in
  [`ds.toml`](ds.toml) pins it. [`scripts/vendor-ds-mobile.sh`](scripts/vendor-ds-mobile.sh) — what
  an app copies to take this half ([docs/consuming.md](docs/consuming.md)).
- [`scripts/fonts.py`](scripts/fonts.py) — the web half's faces as static TTF cuts, after a face
  changes there.
- [`scripts/review-page.py`](scripts/review-page.py) — the goldens beside the web reference at 360
  px, into the lab's `.cache/ds-mobile/review/`.
- Build rules: the lab's
  [kotlin-multiplatform](../../../tools/AGENTS/skills/kotlin-multiplatform/SKILL.md) skill.

## Layout

- `ds/` — the library: `ds.theme` (`DsTheme`, `Ds`, `Track`, the type styles, the faces),
  `ds.widgets`; `ds.tokens` is generated into `build/` from the pinned web half.
- `reference/` — the gallery, its desktop window and the golden test; `referenceAndroid/` — its
  activity, nothing else.
- `lint/` — the detekt rules.

## Rules

- **The philosophy lives in the web half** ([philosophy.md](../ds-web/docs/philosophy.md)). A rule
  mobile needs goes there as a rule of the style; this half's docs say only how Compose carries it
  out.
- **Never name a token here.** Roles come from the web half's `schema.js` through its Kotlin
  emitter; a missing role is a web-half change.
- **A widget takes its web component's name**, or the parity list says why it is platform-only.
- **Patterns here, one app's things in the app.** The library holds what several apps can reuse, its
  look and behaviour; an app's actions, order, icons and storage stay there. A widget takes what an
  app may want otherwise as a parameter or a slot, so a new wish needs no release here; never one
  that breaks the style's rules.
- **Foundation only**: no Material import, in the library or a consumer.
- **Widgets live in `commonMain`** and are reviewed on desktop; Android-only code is the exception,
  with its reason beside it.
- **An app pins this half only**; this half pins the web half.
- **A version an app keeps apart** is an override in [`projects.toml`](projects.toml) naming the
  exact version and why, never a skipped check.
- **An interactive widget takes a required `event`** and reports by [the privacy
  rule](ds/src/commonMain/kotlin/ds/theme/Track.kt): no typed text, label or value. `TrackTest` gets
  its case in the same change.
- **Change a widget, recapture the goldens in the same change.**
- **Public repository**: no owner name, email, tailnet host or private path, in a file or a commit;
  the lab's privacy scan reads only the lab's own files, so `scripts/privacy-history.sh` runs its
  tiers over this history before every release. A bundled face or icon is named in `NOTICE` with its
  licence.
- **`main` and a release are separate pushes.** `main` goes to GitHub at any time and releases
  nothing: `check.yml` gates it and saves the Gradle cache. A tag is the release:
  `scripts/publish.sh` pushes it, and `release.yml` gates and builds it from that cache
  ([docs/releasing.md](docs/releasing.md)). Push `main` first: `publish.sh` sends an unpushed `main`
  along with the tag, and the gate then runs twice.
- **Every commit on `main` goes public** with the next push: run `scripts/privacy-history.sh` and
  read its result before pushing.
- Commits: `ds-mobile: <imperative>`, explicit paths; push only when the owner asks.

## Docs

- [`docs/findings.md`](docs/findings.md) — the three apps against the design system, 2026-12-14.
- [`docs/decision.md`](docs/decision.md) — the variants, why B, the decisions after it.
- [`docs/read-or-operated.html`](docs/read-or-operated.html) — the style beside Apple's and Google's
  guidelines, with working drawings: why the philosophy has rules for a screen that is operated.
- [`docs/goal.md`](docs/goal.md) — the chain, KMP, themes in an app, units, vocabulary,
  verification.
- [`docs/screen.md`](docs/screen.md) — where `Screen` puts its actions, the kept lines, how a
  `Group` measures.
- [`docs/consuming.md`](docs/consuming.md) — how an app takes this half, what it sets.
- [`docs/coderote-migration.md`](docs/coderote-migration.md) — the hand-off for coderote's move:
  what the library takes from it first, the order, the open decisions.
- [`docs/releasing.md`](docs/releasing.md) — what a release holds and how it is published.
