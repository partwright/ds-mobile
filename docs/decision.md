# Decision: a Compose library on generated tokens

2026-12-14. The owner chose variant B of three, on [findings.md](findings.md).

## What the owner asked for

- One visual style across web and mobile: the style is still being developed, and a rule decided on
  one platform holds on the other. The philosophy stays one text.
- An app can depend on a design-system version nobody has pushed.
- An app can override a theme's TOML and carry several themes.
- Consistent settings, onboarding and widgets across coderote, anketa and iconoclast.

## The three variants

**A. Tokens only.** The design system writes Kotlin from the same TOML; each app vendors the file at
a pinned tag; widgets stay per app. About half a day. Ends the palette drift and gives iconoclast
its state colours, but `KnobRow` already means two different things in two apps, and that fork keeps
growing.

**B. A Compose library on generated tokens.** A, plus the widgets, a reference app drawing every one
in every theme and scheme, screenshot goldens and a lint, consumed at a pinned tag. Two to three
days for the first cut. One vocabulary and one gate; the 30 dp, label and weight questions get
settled once, and coderote's `Selector` and step bar become everyone's. Costs one toolchain across
the apps and a release for every widget change.

**C. Settings in a WebView** from the design system's `console` template, which already draws
switch, choice, number and text knobs. Identical to the web with no Compose widgets, but a WebView
and a JS bridge in the settings of coderote, whose first constraint is privacy, is new attack
surface; IME, back and search all get worse. Rejected.

## Why B

A is B's first step, since the library consumes the generated file; doing A alone leaves the larger
half of the drift (widgets, not colours) untouched. The web side already proves the three guarantees
B copies: a closed token schema, a reference that draws everything, a lint that fails a consumer
going its own way. Without them a style "you can only describe is a style you will apply
inconsistently" ([philosophy](../../../design-system/ds-web/docs/philosophy.md)), and three Theme.kt
files are that sentence demonstrated.

## What follows

- **The philosophy has one home**, the design system's `docs/philosophy.md`. A rule mobile forces,
  such as a touch target or narrow-width label placement, is written there as a rule of the style,
  because the web pages are read at phone width too. This project documents only how Compose carries
  a rule out.
- **Only the design system's `schema.js` names a token.** The Kotlin comes from its emitter; this
  project never declares a role.
- **A component name means one thing on both platforms**, or the parity list says why it exists on
  one.
- **An app pins this half only**; this half pins the web half. Two pins in an app would let the
  generated theme and the widgets reading it disagree on the schema.
- Coderote's widgets are the starting code: it is the reviewed one.

## Later decisions, 2026-12-14

- **Kotlin Multiplatform from the first commit**, Android and desktop targets: widgets are built and
  reviewed in a desktop window, faster than an emulator.
- **One group, two halves**: the web design system moved to `projects/design-system/ds-web`, this
  one sits beside it at `projects/design-system/ds-mobile`, each its own repository; the group's
  [CLAUDE.md](../../CLAUDE.md) says how a change crosses both.
- **Every app's dependency versions match**, Gradle's included, gated by `scripts/versions.py` over
  the builds in `projects.toml`, which may hold a per-app override.
- **The open style questions wait** until the widgets and their desktop review exist, so each is
  answered looking at the thing; they are entries in `_TODO.md`.

## Later decisions, 2026-12-16

- **Only a touch inverts, never a resting pointer**, where the philosophy says both: a touch leaves
  a hover behind, so a dropdown opened with its first row inverted.
- **A disabled button's edge stays under 3:1**: there is nothing to press, and its words still read.

The plan, project by project: [`_TODO.md`](../_TODO.md). The end state: [goal.md](goal.md).
