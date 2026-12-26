# A screen

How Compose carries out the philosophy's rules for a screen that is operated. Why they hold: [the
web half's philosophy](../../ds-web/docs/philosophy.md).

- **`Screen` measures in sixths of its own height**, the status and navigation bars included, since
  a thumb reaches over glass and not over safe area. The top zone is a sixth at least; the actions
  follow the content and end at five sixths at most. There the content gets a viewport of its own
  above them, so the last sixth stays empty under a long screen: the price of the rule.
- An opening keyboard slides the actions down from the content's end and then carries them, one
  continuous function of its height. A window too short for both scrolls as a whole.
- **Nothing jumps** is bought with empty lines: `Knob`, `Field`, `Textarea` and `ActionRow` keep one
  for a message. A field inside a knob says its error on the knob's, or there would be two, and a
  knob's own error wins over it; a knob or an action that cannot fail gives its up (`canFail`).
- **A field asks for its note itself**: Compose brings what has the focus into view, and the note
  stands outside it. It asks again when the keyboard's inset changes, as a viewport that shrinks
  over the note alone tells nobody.
- **`Group` measures a row twice**, on the deprecated `MultiMeasureLayout`: an app's row may have no
  intrinsic height to ask for, and a height remembered for the next frame would jump.
- **An open `Fold` stands outside the even height.** Its layout tells the `Group` how high the open
  part is, through its parent data, `FoldPlan`; an alignment line would do it too, but reading one
  while measuring sends the group round without end. The group evens the lines alone, puts each open part under
  its own line, and the next row's hairline under that; the height a short row lacks goes to its
  line. The fold is the group's direct child: a wrapper that drops the minimum height leaves its line
  short.
- **A row with a line under its name is 39, 51.5 or 65 dp** in mono at 75, 100 and 125 %, one without is
  a target. A `Tag` there takes
  the height of plain words, so a note that turns into a warning moves nothing; a note that comes and
  goes does, so give the row one always.
- **One `Folds` a screen**: the row that opens shuts the other, and its controls leave the
  composition. A long one shut above pulls the tapped row up; if that takes it off the screen, it
  scrolls back.
- **A search raises a row by its key** (`LocalFound`), which is the name the row shows until it is
  given another. The rows look for it themselves; `Modifier.found` is for an app's own. The ground is
  `surfaceHover`: on `raised` muted words fall to 4.1:1 in Catppuccin's dark.
- **Every widget answers `IntrinsicSize`**, so none subcomposes in a parent's sight: `Knob` and
  `Screen` measure in plain layouts, and `Select`, which composes only what fits, answers from the
  widths of its options.
- **Why a button is off is its state description**, not an action: Android runs no semantics action
  on a disabled node.
- **The buttons are cut to one measure**, `DsDensity.button`: 48 dp at 100 %, growing with the
  density, never under 36 of the screen. It is every `IconButton`'s square,
  `Button`'s height and least width. The word stands under the square and never sets its size; its
  room, `CELL`, holds ten letters of the widest face (Inter's «Отправлено», 62.1 dense dp), so a
  row's squares keep equal steps. Two words at most, a line each; the lint checks literals. Broad
  letters can pass ten and not fit (Inter's «Шифрование», 67 dp): such a word shrinks, never breaks.
  `name`, the long press's toast, may be a whole phrase.
- **Four named squares wrap on a narrow phone**, so `Screen`'s secondary actions are a `FlowRow`,
  not a `Row` that squeezes.
- **A bar's buttons are bare**: in a `TopBar` a button, icon or text, is the same square with no
  edge or fill at rest, and no word under an icon; the press still fills the whole square. A
  button an app draws in its own bar gets none of this.
