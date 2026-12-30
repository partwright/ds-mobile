# ds-mobile

## 0.12.0 - 2026-12-30

What removes is a bin: a consumer's red text buttons fail its lint.

- The lint's `RemoveIsABin` fails a `Button` of `ButtonKind.DANGER`: use an `IconButton`. The yes to
  a question keeps its words under `@Suppress("RemoveIsABin")`. Turn it on in the app's detekt
  config.

## 0.11.0 - 2026-12-29

A row blooms under the finger, a choice of a few is a row of its own, and nothing holds an empty
line.

- `LinkRow`, `Fold`, `CheckRow`, `SearchHits` and a dropdown's options grow `PressBloom`'s square
  from the touch, as an icon and a key do; a button of text still inverts.
- `SelectRow`: a setting's name, its description and its options at the row's end: up to three short
  ones as cells, more as a dropdown. `footer` is for what acts on the list, a `MenuAction`; `error`
  stands in the description's place.
- `ManyRow`: the same dropdown with ticks, for any of several. `FieldRow`: a short text typed in its
  row. `StepRow`: a number changed in its own row. `Stepper` takes `label`, for a unit.
- The control at a row's end has one width on every screen, 40 % of the window from 176 to 240 dp,
  and is lower than one that stands alone.
- A dropdown has a ground as well as an edge; its options have no lines between them.
- `RowIcons`: the bare icon buttons at a row's end.
- `Settled` in an `ActionRow` has the width and height of the button it replaces there.
- `TabPager`: `Tabs` with their pages, tapped or swiped.
- `Hint` is a "?" that ends the line it explains, and unfolds its words under the row; alone it
  still opens a card. `HintLine`: a line of a screen's words that ends in one.
- A `Group` draws one hairline, under its label, and rows draw none.
- `ActionRow` takes a `hint`, and `links` that end its reason; `LinkRow` and `Fold` take a `hint`;
  `CheckRow` takes a `hint` and an `error`.
- Rows of a `Group` keep their own heights: one that wraps no longer raises the rest.
- A row's note is cut at two lines by default (`noteLines`); put the rest in `hint`.
- `Select` with four options or more is always a dropdown, its list as wide as the longest option
  and three and a half rows high; not given a fixed width, the box is as wide as its words too.
- A `Knob`'s `hint` ends its description, or its label without one.
- `Screen`'s `state` is nullable, `null` by default: without one the content starts under the bar.
  An app that passed nothing loses the empty band.

## 0.10.2 - 2026-12-26

Nothing for an app to change; 0.10.0 as GitHub builds it, on Linux. 0.10.1 has a tag and no release.

- The goldens are drawn on Linux, by `scripts/goldens.sh`: in Docker on a Mac, directly on a Linux
  host, in six processes. All 82 are recorded again, since Linux smooths text its own way.
- `check.sh --fast` skips them.

## 0.10.1 - 2026-12-26

Nothing for an app to change; 0.10.0 as GitHub builds it.

- The gate runs the lint again whenever the library's sources change: it kept an old green result,
  so 0.10.0 was tagged with a size its own lint refuses, and its release did not build.

## 0.10.0 - 2026-12-26

What a keyboard of an app's own is built on; its keys, their order and its storage stay in the app.

- `KeyStrip`: the row above a keyboard, its cells narrowing together and then scrolling, the fixed
  ones at the right staying square.
- `KeyPanel`: the surface in a keyboard's place, for anything drawn into it, or with a grid of
  cells.
- `FloatingWindow`: a window dragged by its handle and kept inside its box; it is given a
  `WindowPlace` and gives the new one back at the drop. `Tracked.CLOSE` ends its cross's event.
- `Swap`: places a person arranges by tapping two to trade them, holding one to empty it and tapping
  an empty one to fill it. It reports the places, never the thing.
- All four are unscaled by themselves.
- `KeyButton` takes the app's own `ink` and `accent`, `filled` for the one main key, and a `word`
  under the face other than its spoken name, or none.
- `Tag` takes a `style`; its square follows the size, and the text floor holds.
- `Field` and `Textarea` keep what is typed, and the cursor, while a store answers late. A field
  left shows the app's value, so one that refuses a letter by keeping the old value shows it until
  then.
- `IconButton` takes an `ink` of the app's own, and `bare` to stand without its box outside a
  `TopBar` too.
- `LinkRow` and `Fold` take a small mark `before` and `after` the name, a logo for one.
- `LinkRow` and `Fold` cut their note at `noteLines`, unlimited by default.

## 0.9.0 - 2026-12-26

- `Unscaled { }` keeps the screen's dp inside at any density, its text still following; `Scaled { }`
  inside brings the density back. `Ds.scaled` tells the side, `Ds.unscaled` is the density for a
  gesture kept outside. They nest either way, and `DsWindow` now carries whichever is around it.
- `Keys` is unscaled by itself: a keyboard is one size at every density. An app that divided its key
  sizes by the density's factor stops doing so.
- `DsTheme` run again with nothing changed redraws nothing under it; each run made new text styles,
  and with them redrew the whole app.

## 0.8.0 - 2026-12-26

Density is a percent. An app replaces its `DENSE`, `NORMAL` and `ROOMY`, and multiplies its own
layout constants by 1.25: they are now written at 100 %, not at the dense size.

- `DsDensity(percent)` is a value, not an enum: 75 to 125 in steps of 5, any other throws. `ALL`
  lists them, `NORMAL` is 100, `percent` is what an app stores. Dense was near 80, roomy near 115.
- `DsDensity.target` and `button` are `Dp` to lay out with under `DsTheme`, the floor in them; they
  were numbers in dp of the screen. The button grows in proportion: 36 to 60 dp, 48 at 100 %.
- Floors: a target never under 36 dp of the screen, text never under 9 whatever the theme.
- The web half at v1.15.0: a theme's lengths are a quarter larger, mono's spacing 7, 14, 21, 28 dp.
  At 100 % everything but targets and buttons is 2 % larger than at the old normal.
- `ActionRow` puts its action under its text on a screen narrower than 300 dp at its density, the
  kept line last.
- `LinkRow` and `Fold`: a row of settings with a line under its name and a state at the end, which
  opens a screen or unfolds in place. `rememberFolds()` holds the one open row of a screen; `Said`
  is what a row says, words or a tag. In a `Group` the open part stands outside the even height.
- `LocalFound` names the row a search opened: `Knob`, `CheckRow`, `ActionRow`, `LinkRow` and `Fold`
  scroll to it and raise it by themselves, by their `key`, the name unless given. `Modifier.found`
  is for an app's own row, `SearchHits` the list of results.
- `ActionRow(canFail = false)` keeps no line for an error, as a `Knob` does.
- The reference offers the 11 percents; goldens and tests run at 75, 100 and 125.
- An icon blooms under a finger where it inverted: a square of its ink grows from the touch, deepens
  on a hold and shrinks the icon. `IconButton` and the back arrow; rows and buttons of text still
  invert. A tap on either vibrates as a keyboard's key, by the system's setting.
- `KeyButton`: a key with a tap, a hold (its own action, or its name in a toast), a repeat, a
  `KeyTone` and a `KeyState`; it reports `Tracked.HELD`. `Keys(named, repeat)` around a group draws
  the names in the cells and times the repeat.
- A held primary `IconButton` keeps its box. A `Tag` without a tint or a `reserve` starts at the
  edge. The lines of a wrapped `Label` no longer touch.

## 0.7.1 - 2026-12-23

Nothing for an app to change; the first release GitHub builds.

- Releases are built by GitHub Actions on a pushed tag (`release.yml`, `scripts/release.sh`);
  `scripts/publish.sh` only snapshots the tag and pushes it, and prints the run to watch.

## 0.7.0 - 2026-12-23

The first public release.

- Public, Apache-2.0: `LICENSE`, `NOTICE` naming the bundled faces, icon, wrapper and palette, the
  fonts' OFL texts in `licenses/`; `--copy` carries all three.
- The web half at v1.14.0, its first public release; the goldens are unchanged.
- `vendor-ds-mobile.sh` clones both halves from their public GitHub repositories when the checkout
  up the tree lacks the tag, without the LFS goldens: no credentials, no git-lfs, no `DS_MOBILE_GIT`
  or `DS_GIT` to set. `vendor-ds.sh` is the web half's v1.14.0 copy.
- The goldens in Git LFS.
- `scripts/publish.sh [--dry-run] X.Y.Z`: the history's privacy scan, the gate at the tag, the copy
  as a release tarball with `SHA256SUMS`, one commit per release as GitHub's `main`, `gh release
  create` ([docs/releasing.md](docs/releasing.md)).
- `check.sh` runs in a clone of this repository alone, skipping the apps' version gate there. A
  `check` workflow gates a tag on macOS, by hand.

## 0.6.0 - 2026-12-21

- androidx.compose 1.13.1 on Android, the patch release above the 1.13.0 Compose Multiplatform asks
  for; an app moves its BOM to 2026.12.00.
- `scripts/compose.py [--app NAME]`: every classpath of every module resolves Compose at the
  catalog's pins, or the gate fails. Coderote's files drawer compiled against foundation 1.7 and ran
  on 1.13: a `NoSuchMethodError` on start that no catalog showed.
- `scripts/versions.py` refuses an override of a Compose pin.

## 0.5.0 - 2026-12-21

- `Reorder`: rows a finger rearranges. A drag starts only on the view a row marks with
  `Modifier.dragHandle()`, so the rest of the row keeps its taps; rows swap under the finger as it
  passes a neighbour's middle, and `onMove(from, to)` comes once, at the drop. TalkBack moves a row
  a place at a time from its handle. Its event carries `Tracked.FROM` and `Tracked.TO`.
- `Grip`: the drawn handle, three lines in a control's square, for a row with no handle of its own.
- Platform-only, on the parity list in `docs/goal.md`.

## 0.4.1 - 2026-12-17

0.4.0 took the button's size from its longest word and made every button of text nearly twice as
tall. The size is now given: 40, 48 and 56 dp at the dense, normal and roomy density.

- `IconButton`'s square holds the icon alone; its word stands under the square, outside the edge,
  and both are one place to tap. Squares of a row stand at equal steps whatever their words.
- `Button`, `Settled`, Back and every button in a `TopBar` are as tall as that square.
- `DsDensity.button` is the size in dp of the screen; `ICON_SQUARE` is the square's test tag.
- `TopBar` has a ground of its own, `surface`, besides its edge: it stays while the page scrolls.

## 0.4.0 - 2026-12-17

The buttons of a screen are cut to one measure, the web half's philosophy at 197e406. A call
from 0.3.1 compiles unchanged; the layout around every button moves.

- Every `IconButton` is a square of one size, 65 dense dp (79 normal, 94 roomy), with a word or
  without, busy or not, whatever its `word` or `reserve`: no longer as wide as its word. A
  modifier's `weight` or `fillMaxWidth` no longer stretches it; the square stands in the middle of
  its cell.
- `Button` and `Settled` are as tall as that square, and at least as wide: 65 dense dp, up from 36.
- An icon's word is one or two words of at most ten letters, on up to two lines, never cut and never
  ended in an ellipsis; a word of broad letters that does not fit shrinks. `name`, the long press's
  toast, may be a whole phrase.
- In a `TopBar` every button, icon or text, is bare: no edge and no fill at rest, a square of the
  bar's target, an icon's word left out. The press still inverts the whole square.
- `Screen`'s secondary actions wrap to a second line instead of squeezing.
- The lint's `IconWordFits` fails a literal `word` or `reserve` that cannot fit the square.

## 0.3.1 - 2026-12-16

A call from 0.3.0 compiles unchanged. What an app's own tests may notice: the `Stepper`'s buttons
are found by tag or by name, no longer by the texts "-" and "+".

- `Select`, `Knob`, `Screen` and `Group` no longer crash an app whose row or column asks them for an
  intrinsic size, `Modifier.height(IntrinsicSize.Min)`.
- `Field(keyboard = …)` takes a `Keyboard`: plain, email, uri or number. A `secret` field asks for
  the password keyboard, which neither suggests nor learns what is typed; with `NUMBER`, the numeric
  one.
- `Knob(error = …)` marks the control inside, `Select` and `Stepper` included, as the control's own
  `error` does, and a screen reader hears it there. Both given, the knob's is the one said.
- A field in focus comes into view with the note about its error, its own or its knob's, as the
  keyboard opens and as the error appears.
- A held `PRIMARY` button keeps an ink edge; its box used to vanish.
- A `Knob` moves its label when the density changes while the app runs.
- `Tabs` that wrap have a hairline under every line.
- A long `Field` value ends in an ellipsis until it is typed in, and a dropdown's stands clear of
  the arrow. `Textarea` pads as `Field` does.
- In a theme with round corners, the bar under a `Select`'s choice is whole in the end cells too.
- An `IconButton` without a word is as high as one with it, except in a `TopBar`.
- A `Stepper`'s buttons are "Less" and "More" to a screen reader, and carry its event in their tags:
  `keep_down`, `keep_up`.
- The library's own words come in Russian too: the arrow, the (?), the stepper and the step count.
- `Back("settings_back", "back") { }` gives the arrow of a `TopBar` or a `Screen` a test tag.
- `Textarea` takes a `placeholder`, as `Field` does.
- What stands in a `DsWindow`, a dropdown's options included, has its test tags as resource ids on
  Android, so a walk finds them.

## 0.3.0 - 2026-12-16

To move from 0.2.0, an app changes these; none of them compiles until it does:

- `DsTheme` takes the app's `track(event, properties)` first: `DsTheme(::track, MyTheme)`, or
  `DsTheme({ _, _ -> })` in an app without analytics. A `DsTheme` inside another passes its own.
- `Button`, `IconButton`, `CheckRow`, `Select`, `Tabs`, `Stepper`, `Field`, `Textarea` and `Hint`
  take an `event` after their other required parameters: `Button("Save", "save") { }`. It is a
  constant, never a label or data.
- `TopBar` and `Screen` take the way back with its event: `onBack = Back("settings_back") { }`.
- `Knob(hint = "…")` is `Knob(hint = { Hint("…", "name_hint") })`. A `CheckRow`'s stays a text, and
  its (?) reports the row's event ending in `_hint`.
- An app that takes a copy copies `scripts/vendor-ds-mobile.sh` again. Its own themes come from
  `--copy` too, with `themes_package` and `themes_out` in `ds-mobile.toml`.

What is new:

- Every interactive widget reports once per action, before the app's callback. `Tracked` names the
  properties: `enabled` for a button, false when it is off and says why; `checked`; `index` for a
  `Select` or a `Tabs`; `direction` for a `Stepper`; `by`, arrow or system, for the way back.
- No event carries what a person typed, its length, or an option's label or value. `Field` and
  `Textarea` report only that an edited field was left; a test types a marker everywhere and looks
  for it in what was reported.
- `vendor-ds-mobile.sh --copy` writes files an app commits: about 50 and 0.9 MB, where it was 190 MB
  with the web half. Building the copy takes a JDK and the Android SDK and no node.
- The SDK's path in an app's `local.properties` reaches the library in its `vendor/`.
- The style's rule for a first look: the warm pair by the system, black and white offered. The
  library did so already.

## 0.2.0 - 2026-12-16

To move from 0.1.0, an app changes these; the first four do not compile until it does:

- `DsTheme(textPercent = …)` is `DsTheme(density = …)`, a `DsDensity`. Its setting replaces the
  app's own text size and any `LinearDensity`. `NORMAL`, the default, draws everything 1.22 times
  the dense size, so the app's own layout constants are written at the dense one.
- `ButtonKind.PLAIN` and `OUTLINED` become `SECONDARY`, which is also the default, so a button that
  named no kind gains a box. One button on a screen is `PRIMARY`, what destroys is `DANGER`.
- `whyDisabled` takes the words, not a callback that shows them: delete the app's toast.
- `CheckRow` has no `divider`: the rows go in a `Group`, which draws the hairlines.
- `Knob(hint = …)` still compiles and means another thing: the line always on show is `description`,
  and `hint` is the text behind a (?). Rename each.
- `Field` takes `error` before `onDone`, and `ActionRow` before `details`: pass those by name.
- Every `Popup` and `Dialog` of the app's own wraps its content in `DsWindow { }`, or Android draws
  it unscaled.
- The app's own `clickable` inverts when pressed: a fill goes after it, `Modifier.clickable
  {}.background()`, and a scrim passes `indication = null`.
- Fields and knobs keep a line for an error, and controls are taller: look at each screen once for
  what no longer fits. `Knob(canFail = false)` gives its line up.

What is new or looks different:

- Pins the web half's v1.10.0: the states' tints, and Catppuccin's light `danger` and `warn` dark
  enough for theirs to show. An app's own themes are read by that version too.
- A placeholder is the muted ink, 4.5:1, where the faint one was 3:1: it is there to be read.
- `Tag`: a state as a small square and its word, the web's. The square also stands in `Settled`, at
  the end of `Progress` and before every error, so no state is told by colour alone.
- `IconButton`: an icon of the app's own, with a small word under it or none; a long press or a
  resting pointer says its name in a toast.
- `Hint`: a (?) with its own target, its text floating over the rows.
- `Group`: a label and hairline rows of one height. Rows outside one keep their own hairline, and
  `CheckRow` loses `divider`.
- `Screen`: the title and the state in the top sixth, the content, then the actions, which end
  inside the middle two thirds of the height or on the keyboard.
- `Knob` and `CheckRow` take a `description` under the name, and a `hint` that is now the text
  behind a (?), where `Knob`'s was the line under the control. The label stands 2 dp off its
  control.
- `Field`, `Textarea`, `Knob` and `ActionRow` keep a line for an error, a detail or a progress, so
  each is a line higher than it was; `Knob(canFail = false)` is not.
- `whyDisabled` is the reason in words, shown to a tap and read by TalkBack, where it was a callback
  a screen reader could not reach.
- `Select`, `CheckRow` and `Check` take `enabled`.
- Density: `DsTheme(density = DsDensity.DENSE | NORMAL | ROOMY)` replaces `textPercent`. Text,
  targets, padding and icons grow by one factor, 1, 1.22 or 1.44, and hairlines do not. The default
  is `NORMAL`, so everything is larger than it was. `DsWindow` carries it into an app's own popup.
- `ButtonKind` is `PRIMARY`, `SECONDARY` (the default) and `DANGER`; `PLAIN` and `OUTLINED` are
  gone, and every button has a box. Disabled drops the fill; `busy` keeps the colours, sweeps along
  the foot and wins over `enabled`. `reserve` on `Button` and `Settled` keeps the box for other
  words.
- One control height, 36 dp at dense, for every button, cell, tab, field and row; `TopBar` is 40 dp
  there, its title one step smaller.
- The press: anything tapped under `DsTheme` inverts, in every scheme, also in an app's own
  `clickable`; keyboard focus draws a ring.
- `Field` and `Textarea` being typed in have an ink edge two hairlines thick, or a danger one that
  thick with an error.
- `Select`: the choice is bold with a bar, not filled, as the open tab. Cells become a dropdown when
  they do not fit the width, not past three options, and share a fixed width evenly. The open list
  stands under its box, or over it where only that fits, and no longer covers it.
- Control edges are the muted role, 3:1 or better on every sheet, where the line role was 1.6:1.
- Roles, selected, checked, disabled and busy states for screen readers; `Stepper`'s button is off
  at the end of its range; a tap anywhere in a field's box lands in its text.
- `:reference`: a density dropdown beside the look; goldens at all three densities; tests for jumps,
  targets, hairlines, contrast and semantics.
- Corners: `Ds.corner`, the theme's `shape.radius`, on what floats or frames (buttons, fields, the
  select's cells and popup, the check box); hairline rows stay square. Catppuccin rounds, mono not.
- `Knob` puts its label beside the control from 640 dp, the web's 40rem; below it, above. It takes
  `error`, as do `Field`, `Textarea` and `ActionRow`: the danger colour and the message under it.
- `Progress(null)` sweeps for work of unknown length, `Progress(failed = true)` stops in the danger
  colour; a fraction moves rather than jumps.
- `Tabs` size each tab to its words and wrap a strip too long for one line, as the web's row does,
  instead of cutting every label to an equal share. `StepBar` gives its count and its buttons half
  the row each, so a long count wraps and a long button truncates.
- State changes animate for 160 ms: `Check`'s fill, the bar of `Select` and `Tabs`.
- `:reference`: theme and scheme in one dropdown, widgets in six groups as tabs; every sample in a
  short, an expected and a too-long length; a Play button beside each widget that moves; error and
  busy states; a View menu switching the window between phone (360 dp, cmd+1) and tablet (800 dp,
  cmd+2). Goldens per group, every theme and scheme at phone width and mono light at tablet width,
  and the picker at both.
- `:referenceAndroid`: the gallery as an Android app, `./gradlew :referenceAndroid:installDebug`;
  the system bars follow the look's ground. The gate compiles it.
- `:reference`: fields, text areas and both steppers keep what is entered, where they discarded it;
  every tap target carries a test tag, and `scripts/reference.walk` walks the groups by them.
- `Select` takes `tag`, each option's test tag, as `Tabs` does.

## 0.1.0 - 2026-12-14

The first library: an app can take it, nothing has yet.

- `:ds`, Kotlin Multiplatform for Android and desktop: `DsTheme(theme, scheme, textPercent)` over
  the themes the web half's emitter writes at build time (pinned `v1.7.0`), text in dp times the
  app's own percentage; the faces as static TTF cuts made by `scripts/fonts.py`.
- The widgets, moved from coderote under the web components' names: `Rule`, `Label`, `Knob`,
  `CheckRow`, `Check`, `Select` (coderote's `Selector`), `Field`, `Textarea`, `Stepper`, `Tabs`,
  `Button` with `ButtonKind` (its `Plain`, `Outlined`, `Primary`), `Settled`, `ActionRow`,
  `Progress`, `StepBar` (its `SetupBar`), `TopBar`. Sizes read the theme's steps; control heights
  stay coderote's 30 dp until the style settles touch targets.
- `:reference`: every widget in every theme and scheme, `./gradlew :reference:run` on desktop; its
  test compares each with `screenshots/` and fails a public widget it does not draw.
- `:lint`: detekt rules against colour literals, stray `.dp`/`.sp` and Material imports; the library
  passes them.
- `scripts/vendor-ds-mobile.sh` for apps; `scripts/review-page.py` puts the goldens beside the web
  reference at 360 px.
- The version gate reads this half's catalog too: coderote and iconoclast carry Kotlin 2.1 overrides
  until they move.
