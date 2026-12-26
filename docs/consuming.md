# Building an app on this

## Taking it

An app copies [`scripts/vendor-ds-mobile.sh`](../scripts/vendor-ds-mobile.sh) into its own
`scripts/` unchanged and runs it before its build. It puts this half at `vendor/ds-mobile`, the web
half it pins at `vendor/ds-mobile/vendor/design-system`; the app's `settings.gradle.kts` says
`includeBuild("vendor/ds-mobile")` and its module depends on `ink.partwright:ds`, which Gradle
substitutes with `:ds` of the included build. One pin per app, as the rules ask: the web half comes
with the mobile one, never beside it.

- **Pinned**: `tag = "vX.Y.Z"` in the app's `ds-mobile.toml`. The script clones that tag once per
  machine into `~/.cache/ds-mobile/<tag>/`, from the checkout up the tree when it holds the tag,
  else `DS_MOBILE_GIT`, by default this public repository; inside the clone it runs this half's
  `vendor-ds.sh`, passing the web checkout, or the web half's public repository, as `DS_GIT`, since
  the clone sits outside the lab. A local tag works the moment it is cut.
- **Live**: no `tag`; the link goes to the checkout up the tree, for changing the style and an app
  together.
- **`--copy`**: files to commit, for anketa, shared outside the lab and built on Windows too. Making
  the copy needs node; building it takes a JDK and the Android SDK. It holds the sources of `:ds`
  and `:lint` and the faces, about 50 files and 0.9 MB, with the themes written as Kotlin in
  `ds/src/tokens/`, where the build finds them and runs no emitter. A second run replaces it whole:
  nothing is edited there. It reads the SDK's path from the app's `local.properties`.

## What an app sets

- **Toolchain**: this half's catalog, Kotlin 2.5.0, AGP inside 8.8.2 to 9.4.1, Gradle 9.9.4;
  `scripts/versions.py --app <name>` in the app's gate holds it there. The Compose BOM whose
  foundation is the catalog's `androidx-compose`, 2026.12.00 for 1.13.1;
  `scripts/compose.py --app <name>` after vendoring holds every module of the app to it.
- **compileSdk 37.1**: androidx.compose 1.13, which Compose Multiplatform 1.13 resolves to on
  Android, fails the AAR metadata check below it. `compileSdk { version = release(37) {
  minorApiLevel = 1 } }`.
- **Its own themes, in a copy**: `--copy` writes them too, for the app to commit, from `themes/` and
  two lines of `ds-mobile.toml`: `themes_package = "<app>.themes"` and `themes_out`, a directory
  under a source folder. After an edit in `themes/`, run it again.
- **Its own themes, with a link**: an `Exec` task running
  `vendor/ds-mobile/vendor/design-system/bin/ds.js tokens --kotlin` with `--themes
  themes --package <app>.themes --out <generated dir>`, the dir added to the source set. Outside
  `ds.tokens` the emitter writes no `Tokens.kt` and imports the library's types, so
  `DsTheme(::track, MyTheme)` takes the app's theme. The spike app in
  `.cache/ds-mobile/verify/spike-app` of the lab is the worked example.
- **Analytics**: `DsTheme(::track, theme, scheme, density)`, the app's `track(event, properties)`;
  an app without one passes `{ _, _ -> }`, and a `DsTheme` inside another passes its own. Each
  widget takes its `event` after its other required parameters: a constant, never a label or data.
  The property keys are `Tracked`'s constants.
- **Privacy, the hard rule**: no event and no property carries what a person typed, its length, or
  an option's label or value. A pick is its index, a check its new state, a step its direction, an
  edit only that it happened. The library keeps it in the properties; the app keeps it in the names.
- **Density**: `DsTheme`'s `density`, a `DsDensity` the app asks for at first run, starting from
  `DsDensity.NORMAL`, and keeps in its settings as its `percent`. It offers `DsDensity.ALL`, 75 to
  125 by 5, and looks a stored percent up there: the constructor throws on any other. It replaces
  the app's own text-size setting and any `LinearDensity`. Every dp under `DsTheme` grows with it:
  layout constants are written at 100 %. The floors hold the library's targets and the theme's text;
  a target of the app's own takes `Ds.density.target`, not a constant.
- **A narrow screen**: at 125 % a 320 dp phone is 256 dp wide, at 100 % the full 320. `ActionRow`
  and `Select` change shape by themselves; a row of `IconButton`s goes into a `FlowRow`, as
  `Screen`'s `secondary` does.
- **What must not zoom** goes in `Unscaled { }`: a dp there is the screen's at any density and only
  the text follows. For what a finger finds by place, such as a keyboard, or what a person sized or
  placed in dp; an ordinary screen never needs it. The library's keyboards do it themselves: inside
  `Keys` every dp is the screen's, with nothing said at the call. A widget of the app's own that is
  always so wraps its body in `Unscaled`; its caller's modifier, applied inside, is then unscaled
  too. `Scaled { }` inside brings the app's density back for a part that should look as elsewhere, a
  row of settings for one: with dp held and text grown, a row at 125 % does not know it is narrow. A
  drag whose state lives outside measures in `Ds.unscaled`; `Ds.scaled` tells which side a
  composable is on. Text sizes are written at 100 % on both sides.
- **`DsWindow { }`** around the content of every `Popup` and `Dialog` of its own, or Android draws
  it in the system's density. Inside `Unscaled` it stays unscaled. An embedded Android `View` reads
  the system's density: size it through Compose.
- **Taps**: `clickable`, `selectable` and `toggleable` invert by themselves; the library's rows
  bloom instead. A fill goes after the tap, `Modifier.clickable {}.background()`: one before it is
  covered by the press. A scrim that closes something passes `indication = null`.
- **Keys**: `KeyButton` in a `Keys(named, repeat)`, sized in dp of the screen. On Android make its
  `KeyRepeat` from `ViewConfiguration.getKeyRepeatTimeout()` and `getKeyRepeatDelay()`: Compose does
  not read that setting. Keys that type text share one `event`: one each would report what is typed.
  A colour the theme has no role for is the key's `accent`, a keyboard that stands back gives its
  keys `ink = Ds.palette.muted`, and a face that is words already passes `word = null`.
- **A keyboard of the app's own** is keys in a container, each drawing any content and unscaled by
  itself: `KeyStrip` over the system's keyboard, `KeyPanel` in its place, `FloatingWindow` over the
  screen. The app keeps which key is where. `StripCell.plate` goes to `KeyButton`'s `plate`, so
  narrowed keys press alike. `FloatingWindow` moves in the box its `modifier` gives: pad that, not
  the window. Trading the panel for the system's keyboard without a jump is the app's.
- **Arranging** is `Swap`, over any list of places: `surface` lays the cells out in the container
  they are arranged for, with `scrolls = false` on a `KeyPanel` and no insets inside a screen that
  scrolls. What it draws is a picture: a `KeyButton` there would take the tap. `offered` is what
  stands nowhere, and is the only way back for a thing taken out, so never leave one out of it.
- **A field over a store** passes the stored value and saves on every change; the lag between them
  is the library's. Text the app changes shows at once; what is wrong is said in `error`, not
  refused.
- **Words that change in place**: a `Button`, `IconButton` or `Tag` that will say something else
  lists it in `reserve`, and so does the `Settled` that replaces a button. An action that can be
  undone happens at once, and its button becomes "Undo" this way.
- **Messages fit a line**: an `error`, a detail or a progress has one line kept for it from the
  start, so a short one moves nothing. A longer one pushes what is below: cut it short, or put the
  rest behind a `Hint`. `canFail = false` on a `Knob` or an `ActionRow` gives the line up where
  nothing can go wrong.
- **A setting's words**: a `Knob`'s `description` in about 25 characters, which is what a 360 dp
  phone holds at 120 %, the rest in a `Hint(text, event)`. A row's note is one line, about 38
  characters beside a control, or its row stands higher than the rest; it is cut at two.
- **A row or a `Fold`**: a switch is a `CheckRow`, a choice a `SelectRow`, a number a `StepRow`, any
  of several a `ManyRow`, a short text a `FieldRow`, each changed where it stands. What acts on a
  row is an `IconButton` in `RowIcons`. A `Fold` is for several controls under one name.
- **`Screen`'s `state`**: leave it `null` when there is nothing to report: the band it holds
  otherwise reads as a gap under the bar.
- **`whyDisabled` is words**, not a callback: a tap shows them, TalkBack reads them with the button.
- **The way back** is `Back("settings_back") { }`, for the arrow and the system's back alike; a
  second word is the arrow's test tag.
- **A field's keyboard** is a `Keyboard`; `secret` picks the password one by itself.
- **`IconButton` takes an `ImageVector`** of the app's own set (`vectorResource`), and its `name`.
- **`Group`** takes rows, each root composable in it one; each keeps its own height.
- **A list of settings** is `LinkRow`s, which open a screen, and `Fold`s, which unfold under
  themselves: one `rememberFolds()` for every fold on the screen. What stands at the end is
  `Said.Words`, a value with its unit, or a `Said.Tag` with its `reserve`.
- **Settings search**: match and rank in the app, draw the hits with `SearchHits`, provide the
  picked row's key as `LocalFound` round its screen. The library's rows then scroll to themselves,
  stand raised and unfold. The key is the row's name; pass `key` where two rows of a screen share
  one.
- **`Screen`** fills a bounded height, usually the whole window, and pads the system bars and the
  keyboard itself: the activity calls `enableEdgeToEdge()`, and nothing around it scrolls. What its
  `state` slot holds is read, never tapped.
- **The lint**: `detektPlugins("ink.partwright:lint")` from the same included build: no
  `Color(0x…)`, no `.dp` or `.sp` literal outside an UPPER_CASE layout constant, no
  `androidx.compose.material` import, no literal `IconButton` word (or `reserve`) of more than two
  words or ten letters; a string resource goes unchecked.

## Releasing

[releasing.md](releasing.md): the tag, pushed by `scripts/publish.sh`, and a prebuilt copy with
`SHA256SUMS`, built by CI on that push.
