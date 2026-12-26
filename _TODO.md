# _TODO

The way to [docs/goal.md](docs/goal.md), by project and in order. Each change belongs to its
project's session and commits there; this list only holds the plan. Anketa is a friend's app shared
as a base: it takes a vendored copy, never a link into the lab.

## 1. web half

26.12.14 · impact: high · effort: 4h
- ✅ 🎨 `ds tokens --kotlin --themes DIR --out DIR`: one Kotlin object per theme, from schema.js,
  every scheme. Done in v1.6.0: `Tokens.kt` types, `<Name>Theme.kt`, `AllThemes`; `ds.tokens`.

26.12.14 · impact: high · effort: 4h
- ✅ 🧬 `extends = "<theme>"` in a theme: merge, then validate schema and contrast as one theme.

26.12.14 · impact: med · effort: 1h
- ✅ 🔤 Emitter maps each `[font]` stack to the first bundled face in src/fonts, fails when none is.
  src/fonts holds woff2; Compose resources expect ttf or otf, so the library bundles ttf cuts.

26.12.14 · impact: med · effort: 15m
- ✅ 🏷️ Cut the release the first mobile build pins; local tag only. v1.6.0.

## 2. mobile half

26.12.14 · impact: high · effort: 4h
- ✅ 🧪 Spike: a KMP library on Kotlin 2.5 through includeBuild into an Android-only app; prove
  substitution. Done in 0.1.0: resolved as `project ':ds-mobile:ds' (by composite build)`.

26.12.14 · impact: high · effort: 4h
- ✅ 🏗️ Gradle skeleton per the kotlin-multiplatform skill: `:ds`, `:reference` (desktop, Android),
  `:lint`; catalog in the gate.

26.12.14 · impact: high · effort: 15m
- ✅ 📦 `scripts/vendor-ds-mobile.sh` from vendor-ds.sh: tag from the local checkout first, live link,
  `--copy`.

26.12.14 · impact: high · effort: 4h
- ✅ 🎨 `DsTheme(theme, scheme, density)` provider over the generated `ThemeTokens`, build-time
  emitter run over app themes.

26.12.14 · impact: high · effort: 1d
- ✅ 🧱 Move coderote's Controls.kt, TopBar, SetupBar, Progress into commonMain under the web
  components' names. Copied; coderote deletes its own when it pins (section 4).

26.12.14 · impact: med · effort: 4h
- 🪞 Parity list: each widget's web twin or platform-only reason; gate fails a widget on neither
  side. The list is written ([docs/goal.md](docs/goal.md)); the gate does not read it yet.

26.12.14 · impact: high · effort: 4h
- ✅ 📸 Reference app drawing every widget × theme × scheme; `runComposeUiTest` goldens; gate fails an
  undrawn widget.

26.12.14 · impact: med · effort: 1h
- 🔥 Review page: Hot Reload MCP shots of the desktop reference beside webshot's web reference, one
  width. The page exists on the goldens (`scripts/review-page.py`); Hot Reload needs JBR first.

26.12.14 · impact: high · effort: 4h
- ✅ 📈 Analytics: every interactive widget takes an event name, reports through the app's `track`
  given at the theme root.

26.12.14 · impact: med · effort: 4h
- ✅ 🚫 Detekt rules: no `Color(0x…)`, no stray `.sp`/`.dp`, no `androidx.compose.material` import.

## 3. Style decisions, once the widgets and their review exist

Each answer goes into the web half's `docs/philosophy.md` as a rule of the style, then both halves.

26.12.14 · impact: high · effort: 1h
- ✅ 📐 Label placement at narrow width: above the control and 2 dp off it below the web's 40rem,
  beside it above.

26.12.14 · impact: high · effort: 15m
- ✅ 👆 Minimum target: 36, 44 or 52 dp by density, for anything tapped.

26.12.14 · impact: med · effort: 15m
- ✅ 🌗 Mobile default scheme: the warm pair by the system, black and white offered, so both renderers
  start alike.

26.12.14 · impact: med · effort: 1h
- ✅ 🔠 The rem-to-sp factor is one for both halves; coderote's denser body is the dense density.

26.12.14 · impact: low · effort: 1h
- 🖥️ Terminal hues: the emitter writes ANSI hues from hues.toml for every theme, or they stay
  coderote's.

## 4. coderote (first consumer)

26.12.14 · impact: high · effort: 4h
- ✅ ⬆️ Kotlin 2.5, AGP in its tested range, the library's catalog; `versions.py --app coderote` in
  check.sh.

26.12.14 · impact: high · effort: 4h
- 🔌 Pin the mobile half; delete Theme.kt's palette and Controls.kt; theme and scheme choices.

26.12.14 · impact: low · effort: 15m
- 📷 Recapture docs/screenshots/onboarding.png: it still shows the label beside its control.

## 5. iconoclast

26.12.14 · impact: med · effort: 4h
- ⬆️ Pin the mobile half (Kotlin 2.5, the library's catalog and `versions.py --app iconoclast` in
  check.sh are done).

26.12.14 · impact: med · effort: 4h
- 🧵 Strings into resources, a project log interface over android.util.Log, a `track` stub.

26.12.14 · impact: low · effort: 1h
- 🎚️ Its Canvas `Knob` slider and `ShapePicker` into the library if a second app wants them, else
  platform-only.

## 6. anketa

26.12.14 · impact: med · effort: 4h
- ✅ 🔌 AGP into Kotlin 2.5's tested range: 9.4.1, this half's.
- 🔌 Drop anketa's overrides in projects.toml as the other apps move up.

26.12.14 · impact: med · effort: 4h
- 🧩 Vendor the mobile half with `--copy`; a sans theme extending `mono` for Russian; Welcome uses
  the step bar.

## 7. Later

26.12.14 · impact: med · effort: 1w
- 🌐 Step bar and button family as Svelte components, so a web wizard and an app's first run read
  alike.

26.12.15 · impact: med · effort: 1h
- ✅ ✂️ Segmented `Select` at 320 dp: "Cells, long" clips the second cell and loses the third. Share
  the width, or fall to the dropdown.

26.12.15 · impact: low · effort: 1h
- ✅ 🏷️ Dropdown options carry no resource id on Android: the popup is its own window, outside
  `testTagsAsResourceId`. Done in 0.3.1: `DsWindow` asks for them.

26.12.15 · impact: high · effort: 2d
- 🔎 Fix the UI/UX walk's 23 findings. All five high are done: roles and states, the press on dark,
  dropdown clipping, targets, colour-only state. Results, under the lab:
  `.cache/ds-mobile/review/uiux-review.html`, built by `uiux-merged/build.py` from the shots in
  `uiux/` (320x640) and `uiux-s26/` (1080x2340).

26.12.16 · impact: high · effort: 4h
- ✅ 🚶 What two emulator walks of 0.2.0 found: the held primary, stale knobs, notes under the
  keyboard, wrapped tabs. Done in 0.3.1.

26.12.16 · impact: low · effort: 1h
- ✅ ↔️ Four `IconButton`s across cut "Restore" at ROOMY on 320 dp; the specimen claims every
  density.

26.12.16 · impact: low · effort: 15m
- ✅ 📏 A wrapped `Label` sets its lines at 1 em, so capitals nearly touch; loosen only between lines.

26.12.16 · impact: low · effort: 15m
- ✅ 🏷️ A `Tag` without a tint keeps the tinted one's padding and stands off the left edge.

26.12.16 · impact: med · effort: 1h
- ✅ 🔬 Micro text is 10.08 sp at DENSE: raise the web half's token, or bound it here.

26.12.16 · impact: low · effort: 15m
- ✅ 🔘 A held PRIMARY `IconButton` still loses its box, as `Button` did before 0.3.1.

26.12.26 · impact: high · effort: 4h
- ⏱️ Library tests take a minute, still unacceptable: split JumpsTest, GoldensTest and ColourTest's
  bloom, reuse one scene, draw fewer frames.

26.12.26 · impact: low · effort: 15m
- ✅ 🧾 Declare `screenshots/` as an input of `:reference:jvmTest`: a golden changed alone keeps the
  old green result.
