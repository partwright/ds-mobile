# Findings, 2026-12-14

The state of the three Compose apps against the [design
system](../../../design-system/ds-web/docs/philosophy.md) before this project existed: the evidence
behind [decision.md](decision.md). Coderote and the design system were read directly; anketa and
iconoclast through a read-only survey of their code.

## What already agrees

All three apps are Compose **foundation only**: no Material, no Material3 (anketa records why in its
decision D18). Every widget is hand-drawn from `BasicText`, `Box`, `border(1.dp)` and 1 dp
hairlines, with no radius. The philosophy carried over: a hairline, never a card; one filled block a
screen; inversion for the selected state; words, not icons, on buttons. The extraction is a move of
code that already looks alike, not a redesign.

## What diverges

Everything that was copied by hand.

|                | coderote                               | anketa                           | iconoclast                           | design system                                |
|----------------|----------------------------------------|----------------------------------|--------------------------------------|----------------------------------------------|
| palette        | `mono` white/black, 11 roles + 3 ANSI  | `mono` white/black, 11 roles     | `mono` black only, 8 roles, no state | warm light/dark pair, white/black extra, 17  |
| source         | hex pasted from `scripts/ansi-hues.py` | hex pasted, a comment cites it   | hex pasted; `hues.toml` synced       | `themes/*.toml`, named by `schema.js` only   |
| face           | JetBrains Mono                         | system sans                      | JetBrains Mono                       | Berkeley Mono stack; JetBrains Mono inlined  |
| type scale     | 9/12/13/16 sp, Bold                    | body/title/strong/label/note     | as coderote                          | base x 1.26^n, weights 400/500/600           |
| spacing        | 12/8/6 dp literals                     | `GUTTER` 12, `CONTROL` 48 dp     | inline dp, rows 44, controls 30      | `step` x 1..8                                |
| control height | 30 dp                                  | 48 dp                            | 30 dp                                | none for touch                               |
| setting row    | label above control (`KnobRow`)        | title, control, note (`Setting`) | fixed label column (`KnobRow`)       | `Knob`: label left, control at the row's end |
| back           | Material-metric arrow icon             | the word "Back"                  | its own `TopBar`                     | refuses icons standing in for words          |
| text size      | own `LinearDensity`, % setting         | own `LinearDensity`, setting     | system                               | rem                                          |
| UI text        | `:strings`, gated                      | `strings.xml`, Russian           | literals in Kotlin                   | n/a                                          |
| logs, events   | (not surveyed)                         | `Log`, `Events` interfaces       | `android.util.Log` direct, no events | n/a                                          |
| toolchain      | Kotlin 2.1, AGP 8.7.3, minSdk 28       | Kotlin 2.5, AGP 9.5.3, minSdk 33 | Kotlin 2.1, AGP 8.7.3, minSdk 34     | node 22                                      |

All three on Compose BOM 2024.12.01. No shared module, no `includeBuild`, no generator: the design
system emits CSS only (`src/tokens/build.js`, `writeThemes`), and `ds layouts` JSON.

## Where coderote departs, settings and onboarding

1. **Label placement**: three apps, three answers, one name (`KnobRow`) for two of them. Coderote
   stacks because a label column at 320 dp takes a third of the width and wraps the control; the
   design system has no narrow-width rule at all, and its own pages are read on phones too.
2. **30 dp targets**: `Segmented`, `Plain`, `Outlined`, `Stepper`, under Android's 48 dp minimum.
   Anketa already uses 48. An ergonomics regression, not a style.
3. **Weight and scale**: Bold where the system says 500 and 600; sp values off the 1.26 ladder.
   Close to the look, not derived from it.
4. **Scheme**: coderote and anketa run `mono`'s extra white/black schemes, not its default warm
   pair. A choice nobody wrote down; OLED black is a fair reason.
5. **What the web lacks**, coderote's contribution to the shared vocabulary: `Selector` (cells up to
   three options, a dropdown past them), `ActionRow` (name, reason, one action), `Settled` (an
   action done, a word in `ok`), `SetupBar` ("1 of 3" and a Next that says what it waits for), the
   settings search that opens a row and raises it, `Progress` as a hairline track. The web has no
   button, no step flow and no top bar; `console`'s `Knob` is the nearest thing to a settings
   screen.
6. Coderote's `docs/screenshots/onboarding.png` (2026-11-07) still shows the label beside its
   control; the code stacks it.
