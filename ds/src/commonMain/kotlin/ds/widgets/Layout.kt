package ds.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ds.theme.Ds

// Layout constants, not tokens: the theme has no control size. All are the dense ones, which
// DsTheme's density multiplies.

/** The height of a control in a row, and its least width: `DsDensity.target` once multiplied. */
internal val CONTROL = 36.dp

/** An icon button's square, and the height of a button of text: `DsDensity.button`, the factor taken out. */
internal val SIDE: Dp
    @Composable @ReadOnlyComposable
    get() = (Ds.density.button / Ds.density.factor).dp

/** The room of an icon button's word, so the squares of a row stand at equal steps: ten letters of the widest face. */
internal val CELL = 63.dp
internal val CHECK = 20.dp
internal val ICON = 18.dp

// The drag handle's lines sit this far inside its touch square.
internal val GRIP_INSET = 10.dp

/** The round (?), inside a target of its own. */
internal val MARK = 17.dp
internal val BAR = 40.dp
internal val CHOSEN = 3.dp
internal val TRACK = 2.dp

/** A busy button's sweep stands this far off its foot, clear of the edge. */
internal val SWEEP_INSET = 3.dp

/** A field's edge while typed in, in hairlines. */
internal const val TYPING = 2
internal val STEPPER_VALUE = 52.dp
internal val DROPDOWN_MAX = 320.dp

/** A hint's card: the web's 40 characters and their padding. */
internal val CARD_MAX = 330.dp
internal val TOAST_MAX = 240.dp
internal val TOAST_GAP = 4.dp

/** Between an icon button's square and its word. */
internal val WORD_GAP = 2.dp

/** From a label to its control, far nearer than to the control before; a group's is to a hairline. */
internal val LABEL_GAP = 2.dp
internal val GROUP_GAP = 4.dp

/** The least a screen's content is squeezed to before the whole screen scrolls: two rows. */
internal val BODY_MIN = 72.dp

/** The web's 40rem breakpoint: at this width and above a knob's label sits beside its control. */
internal val WIDE = 640.dp

/** How long a state change takes to show, in ms: quick enough to read as a response, not a show. */
internal const val MOTION_MS = 160

/** One sweep of an indeterminate track, in ms. */
internal const val SWEEP_MS = 1200
