# Moving coderote onto ds-mobile: hand-off

Assessed 2026-12-26 from the code of ds-mobile 0.7.1 and coderote `0327adae`, before any of it was
built. Coderote only: anketa stays on its v0.7.1 pin, iconoclast stays without the
library.

**The direction is both ways.** Coderote's look is the better tested one, so the library first takes
what coderote does better, then coderote deletes its copies. Swapping its widgets for today's
library would make its screens looser and its keys worse.

## Progress

One session orchestrates: it holds this page, writes the style's rules, merges and releases;
subagents write the code, one branch each. After a compaction, read this page again first.

- Rules in the philosophy: done (percent, floors, narrow sheets, the press).
- Density: merged, web half tagged 1.15.0 locally. `DsDensity(percent)`, `ALL`, `NORMAL`; `target` and
  `button` are `Dp`. An app multiplies its own layout constants by 1.25 and stores the percent.
  Guard's `GuardStore.kt` stores the old enum's name and `AppearanceScreen.kt` labels it: step 2
  rewrites both; `KeyboardsTab.kt` in `:app` names `DsDensity.DENSE`.
- Press: merged. The bloom's ground is 1.11 to 1.32:1 pressed, so it
  fails 3:1 as feared; `ColourTest` asks a bloom for a change of colour and shape instead.
  `Progress(null)` replaces `Spinner`, but fills the width: three uses beside text
  (`ModelCatalogue`, `CommandsScreen`, `SessionStatus`) need a line or a `weight` in step 4.
  For step 5: coderote passes `ViewConfiguration`'s repeat times into `Keys(repeat = KeyRepeat(..))`;
  keys that type text share one event; Tab on a hardware keyboard reaches keys now and must not take the terminal's focus;
  a name over 8 letters is dropped from a 48 dp key, and a key with a hold of its own then says it
  nowhere, so such keys need shorter names.
- **Step 1 done**: v0.8.0 tagged locally, gate green, nothing pushed. The list row is `LinkRow` (opens
  a screen) and `Fold` (unfolds, one of a `Folds` open); a search's row is `LocalFound`, the results
  `SearchHits`.
- **Step 2 done**, gate green, on coderote's branch `coderote/ds-mobile-08`: Guard on 0.8.0, Limits a
  number field in an open row, one Apply. Not seen on a screen.
- **Step 3 done**, gate green, `coderote/ds-theme` at `298498ee`: density default 90. The terminal, the
  drawers and the question cards sit in `ScreenSized`, the screen's own dp; a library widget there goes
  in `DsWindow`. The app's JetBrains Mono stays for them: the library's cut lacks arrows and box lines.
- **Step 4's screens done** and merged into `coderote/ds-theme`, gate green, none seen on a screen. Model
  server has one Save, the key included; the bug that lost every server's key with one is fixed there.
- **In work, the last change, on that branch** (coderote's main merged in): the swap list at the end of the lab's
  `.cache/coderote/research/step4-brief.md`; the header's `Tag` and `HealthIcon` onto the library;
  `StoredField`, `StoredTextarea` and `SavedField` dropped for the library's guard; the keys drawn with
  `KeyButton` in the four containers; `Controls.kt`, `TopBar.kt`, `Tag.kt`, `IconKey.kt` deleted, their
  still used parts (`Note`, `Section`, `phaseColor`) moved out; `ink.partwright:lint` on for `:app`.
  Then main, once the owner has looked.
- For step 5: keys keep their stored dp inside `ScreenSized`, so the library's keyboard must take the
  screen's dp rather than the density's.
- **v0.9.0 tagged locally**, gate green: `Unscaled { }` and `Scaled { }`, the owner's idea. The library
  says what does not zoom, `Keys` says it of itself. Coderote swaps after step 4, by the list at the
  end of the step 4 brief.
- **v0.10.0 tagged locally**, gate green: `KeyStrip`, `KeyPanel`, `FloatingWindow`, `Swap`, and by
  parameters what coderote's keys and screens lacked. Coderote passes `narrowest = 33.dp` to the strip.
- **Public**: ds-web v1.15.0, ds-mobile v0.8.0 and v0.10.0 on GitHub; v0.9.0 stays local. Coderote's main
  holds steps 1 to 4 on v0.8.0, pushed; the owner builds and looks at it on the phone. The last change
  follows it into main once its gate is green.
- For every brief: Gradle in the foreground, only the test class in hand until one full gate at the
  end, `jstack` on anything past five minutes. The owner reviews the look once, at the end.
- Another session works on coderote's terminal (branch
  `coderote/snippets`), which only step 5 meets.
- **No emulator checks and no walker for now** (the owner): slow and dear for what they show at this
  stage. Every subagent's brief says so; desktop goldens and tests carry the proof.

## Where it stands

- `:guard` is on `DsTheme` and the library's widgets, every screen; its Limits screen still needs a
  redesign (below).
- `:app` takes only `Reorder` and `Grip`, in `LinesRow` of `ui/KeyboardsTab.kt`. The rest is its
  own: `ui/Controls.kt` (385 lines), `Theme.kt`, `TopBar.kt`, `Tag.kt`, `IconKey.kt`; about 210
  widget calls and 380 uses of `Ink` and `Type`.
- `:keyboard` and `:filetree` take their look as a parameter (`PanelStyle`, `FilesStyle`), so they
  follow the app's theme without edits of their own.
- `Reorder` needs no extraction. One fault at its call site, read from code and not yet seen on
  screen: `DsTheme` sets the font scale to 1, so the phrases inside it draw at 12 dp and not at
  the 13.8 dp that the app's 115 % text setting gives everywhere else.

## Density: the reference and the anti-example

The reference is Guard's current Agent tools (`AgentToolsScreen` in `GuardScreens.kt`): one line a
group, its state in words at the end, the control only in the open row. The anti-example is the same
screen on 2026-12-19, then called Capabilities: a stock `Knob` with a `Select` for each group. The
owner calls it bad.

Row heights in dp, computed from the tokens with a line height of 1.32, not measured:

| row                                | dense | normal | roomy | coderote today, text 115 % |
|------------------------------------|-------|--------|-------|----------------------------|
| Agent tools line (`ToolLine`)      | 41    | 50     | 60    | 54, `SectionRow`           |
| `ActionRow`, its kept line counted | 55    | 67     | 79    | 50                         |
| `Knob`, its kept line counted      | 78    | 96     | 113   | 66, `KnobRow`              |
| `Knob(canFail = false)`            | 63    | 77     | 91    | 66, `KnobRow`              |

The good row is not in the library: `ToolLine`, `McpLine` and `WayRow` in Guard and `SectionRow` in
coderote are four hand-written copies of it. The looseness comes from the line kept for an error on
rows that cannot fail, and from a control always open.

## Two more screens the owner calls bad

The owner named the screens; the reasons are read from code, to confirm with them. Both get a new
layout, not a swap of widgets.

- **Limits** (`guard/**/LimitsScreen.kt`; the owner placed it in coderote, the only such screen is
  Guard's). It is stock library: a `Knob` with an open `Stepper` for each of 11 limits, under 8
  group headings, 5 of them over a single row. Units hide in long labels, and each step up asks the
  fingerprint, so 2000 to 5000 log lines by 100 is 30 asks. Instead: the list row with the value and
  its unit at the end, the stepper in the open row, one Apply and one fingerprint for the new value;
  single-row groups merged.
- **Model server** (`ui/ModelServerScreen.kt`, opened from `ui/LocalModelTab.kt`). Five fields, each
  with its note always shown. Test checks the server but sits under the model; Remove sits inside
  the prompt's row; the key alone has a Save, the rest saves as typed. Instead: name, URL and key
  together, then Test with its result, then the model picked from the server's list; the prompt
  behind a row of its own; notes behind the (?); Remove apart at the end. `LocalModelTab`'s phone
  half has the same always-open settings and takes the list row.

## What the library takes

1. **The list row**, from those four copies: name, a line under it, a state, an arrow; it opens a
   screen, or unfolds in place with one row open at a time.
2. **Settings around it**: the raise and scroll to a searched row (`searchFocus`,
   `LocalSettingFocus`) and the results list. The entries and the ranking by section stay in
   coderote. `ActionRow` gets `canFail`, as `Knob` has.
3. **The press**: `PressBloom` and `KeyButton`. A square grows from the touch, deepens on a hold,
   and the face shrinks; hold and key repeat come with it. The library only inverts.
4. **The icon's name as a switch**: `named` for a whole keyboard, the name inside the cell and
   dropped below 28 dp. `IconButton` has a `word` per call, always under the square.
5. **The keyboards' containers, and nothing in them** (the owner, correcting an earlier "whole, keys
   included"): the strip above the keyboard, the action keyboard as a surface others draw into, the
   floating window dragged about the screen, and the widget that swaps what stands in their places,
   for the settings. Each draws the consumer's content and reports positions.
   Coderote draws its keys in them with the library's `KeyButton`, giving it what is its own by
   parameters, the blue of the MOVE keys included.
6. **`Spinner`**: nothing, `Progress` without a fraction replaces it.

**Stays in coderote**: the keys, their actions, order and drawables, the layouts and how they are
stored, what each key sends to the terminal, the contents of the commands and phrases menus,
dictation behind its key, the agent's questions and permission panel, the terminal, the session drawer, the file tree.
`KeyboardSlot`, which trades places with the system keyboard, also stays: it is Android insets and
timing, and moves when a second app needs it.

`commonMain` has no `View`, `Toast` or `ViewConfiguration`, which `KeyButton` and `DropdownState`
use: haptics and timeouts go through Compose's own, the toast through the library's `Saying`.

## Decisions

1. **Press: the recommendation taken**, the owner may still turn it. The bloom for icon buttons and keys, inversion for rows and text buttons.
   [philosophy.md](../../ds-web/docs/philosophy.md) says so now.
2. **Density becomes a percent: decided.** One number from 75 to 125 % of normal, replacing the
   three steps, coderote's `uiTextPercent` and Guard's choice. Recommended step: 5, 11 values. One
   factor multiplies text, spacing and targets, as Electron's zoom does; no table per percent, whose
   77 numbers would each need tuning. The range is narrow on purpose: past it layouts come apart.
   Range and step are constants in one place, to widen later.

   The factor alone fails at the ends of the range, so three rules go with it, all decided:

   - **One clean grid, written at 100 %**: spacing 7, 14, 21, 28, target 44, button 48. Today's
     normal is dense times 1.22, which gives 6.8, 13.7, 20.5. The grid is dense times 1.25, so the
     web half's emitter writes 1 rem as 20 dp instead of 16 and the web pages keep their spacing.
   - **Floors, declared beside the grid**: a target never under 36 dp, which holds it below 82 %;
     text never under 9 dp; a line never under one physical pixel and always whole pixels, which
     `Dp.unscaled` in `DsDensity.kt` does already and a test should pin.
   - **Narrow layouts change shape, not spacing**: by the scaled width, a row's action goes under
     its text and cells fall to a dropdown. At 125 % a 320 dp phone has 256 dp of layout.
     `ActionRow` changes below 300 dp of it.

   In dp, computed, the line height taken as 1.32:

   | percent               | value, note, label | spacing               | target | button | Agent tools line |
   |-----------------------|--------------------|-----------------------|--------|--------|------------------|
   | 75                    | 11.9, 9.4, 9.9     | 5.25, 10.5, 15.75, 21 | 36     | 36     | 39               |
   | 80, dense before      | 12.7, 10.1, 10.6   | 5.6, 11.2, 16.8, 22.4 | 36     | 38     | 41               |
   | 90, coderote's        | 14.3, 11.3, 11.9   | 6.3, 12.6, 18.9, 25.2 | 40     | 43     | 46               |
   | 100, normal           | 15.9, 12.6, 13.2   | 7, 14, 21, 28         | 44     | 48     | 52               |
   | 115, near roomy       | 18.3, 14.5, 15.2   | 8.05, 16.1, 24.15, 32.2 | 51   | 55     | 59               |
   | 125                   | 19.9, 15.8, 16.5   | 8.75, 17.5, 26.25, 35 | 55     | 60     | 65               |

   - `DsDensity` stops being an enum: the percent gives the factor. The button grows in proportion,
     where today it has a scale of its own (40, 48, 56).
   - Goldens and `JumpsTest` run at 75, 100 and 125.
   - Whether the web half takes the percent too is open.
   - Default for coderote: 90, the nearest to its text now. Guard keeps 100 until the owner picks.
   - If 75 % still looks loose, spacing may get its own values at 75, 100 and 125 with the rest
     between them. Not to start with.
3. **Button height: the recommendation taken.** Coderote's 30 dp becomes 36 to 60, 43 at its default
   90 %; the list row wins the height back by hiding controls until a row is open.

## Order

Each step ends with its gate green and can ship alone.

1. **Library**: the row, `canFail`, the press, the name switch, density in percent with its grid,
   floors and narrow layouts. Web half first where a rule changes. Tag 0.8.0.
2. **Guard** moves to 0.8.0 and drops its three row copies; Limits is rebuilt on the row. This
   proves it on the reference and on a bad screen.
3. **Coderote's theme**: `DsTheme` at the root, `Ink` and `Type` reading from it. `Theme.kt` keeps
   only blue, magenta and cyan. Remove the inner `DsTheme` in `LinesRow`.
4. **Coderote's widgets**, a screen at a time, settings first, Model server redrawn on the way. Each
   call needs an `event` name in `AppEvents`; keep every `UiTag`, which the UI tests find rows by.
   Then delete `Controls.kt`, `TopBar.kt`, `Tag.kt` and `IconKey.kt`, and turn `ink.partwright:lint`
   on for `:app`.
5. **The keyboards' containers** into the library, tag 0.10.0, then coderote draws its keys in them. Last, because the owner types on them all day and nothing else waits for it.

Shots before and after, only once the owner asks: `SettingsShotsTest` through coderote's
`scripts/ui-test.sh`, on an emulator.

## Cost

For an agent, an estimate: 250 to 450 thousand output tokens, 30 to 55 minutes of writing. Gates,
emulator runs and the owner's review come on top; two past coderote builds logged 1.5 and 8.5
minutes. Steps 1 to 4 are about two thirds of the work, step 5 the rest. Plan three sessions: 1 and
2, then 3 and 4, then 5.

Risks: the screens change height everywhere at once in step 3; the press and repeat timing of the
keys is tuned by hand and only a finger can judge it; coderote had a live session on another machine
at the time of writing, so claim it and pull first.

## Open entries in `_TODO.md` that belong here

- With step 1: a held primary `IconButton` loses its box; four `IconButton`s cut a word at roomy on
  320 dp; an untinted `Tag` keeps its padding (the row ends in one); a wrapped `Label` sets its
  lines too tight; the entry on raising micro text at dense falls to the percent.
- With step 3: the emitter writes the terminal hues, which would empty `Theme.kt`; pin the mobile
  half and delete the palette.
- With step 4: recapture coderote's `onboarding.png`.
- Not blocking: the parity gate, Hot Reload, the rest of the walk's 23 findings.
- In coderote's own `_TODO.md`: "settings widgets (rows, search, screen) move into ds-mobile" is
  steps 1 and 4; "redraw the pad key icons as one set" goes after step 5.
