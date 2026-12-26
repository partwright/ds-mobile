package ds.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import ds.theme.Ds

// Layout constants, not tokens: the theme has no control size. All are the sizes at 100 %, which
// DsTheme's density multiplies.

/** The height of a control in a row, and its least width. */
internal val CONTROL: Dp
    @Composable @ReadOnlyComposable
    get() = Ds.density.target

/** An icon button's square, and the height of a button of text. */
internal val SIDE: Dp
    @Composable @ReadOnlyComposable
    get() = Ds.density.button

/** The room of an icon button's word, so the squares of a row stand at equal steps: ten letters of the widest face. */
internal val CELL = 77.dp
internal val CHECK = 25.dp
internal val ICON = 22.dp

// The drag handle's lines sit this far inside its touch square.
internal val GRIP_INSET = 12.dp

/** A row's least height: a name and a line under it, or a name and a control, stand in the same. */
internal val ROW: Dp
    @Composable @ReadOnlyComposable
    get() = CONTROL * ROW_SHARE

/** A control in a row, lower than one that stands alone: the row's own air is part of its target. */
internal val KNOB_HIGH: Dp
    @Composable @ReadOnlyComposable
    get() = CONTROL * KNOB_HIGH_SHARE

/**
 * The one width of every control at a row's end, on every screen, so their edges make a column: a share
 * of the window, no less than three short cells take and no more than a tablet needs.
 */
internal val KNOB: Dp
    @Composable @ReadOnlyComposable
    get() = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() * KNOB_SHARE }.coerceIn(KNOB_MIN, KNOB_MAX)

private const val ROW_SHARE = 1.2f
private const val KNOB_HIGH_SHARE = 0.8f
private const val KNOB_SHARE = 0.4f
private val KNOB_MIN = 176.dp
private val KNOB_MAX = 240.dp

/** Whether this is the control at a row's end: [KNOB] wide and [KNOB_HIGH] high, whatever it is. */
internal val LocalInRow = staticCompositionLocalOf { false }

/** A control's height here. */
internal val HIGH: Dp
    @Composable @ReadOnlyComposable
    get() = if (LocalInRow.current) KNOB_HIGH else CONTROL
internal val BAR = 50.dp
internal val CHOSEN = 4.dp
internal val TRACK = 2.5.dp

/** A busy button's sweep stands this far off its foot, clear of the edge. */
internal val SWEEP_INSET = 4.dp

/** A field's edge while typed in, in hairlines. */
internal const val TYPING = 2
internal val STEPPER_VALUE = 65.dp
internal val DROPDOWN_MAX = 400.dp

/** A hint's card: the web's 40 characters and their padding. */
internal val CARD_MAX = 410.dp
internal val TOAST_MAX = 300.dp
internal val TOAST_GAP = 5.dp

/** Between an icon button's square and its word. */
internal val WORD_GAP = 2.5.dp

/** From a label to its control, far nearer than to the control before; a group's is to a hairline. */
internal val LABEL_GAP = 2.5.dp
internal val GROUP_GAP = 5.dp

/** The least a screen's content is squeezed to before the whole screen scrolls: two rows. */
internal val BODY_MIN = 88.dp

// Breakpoints compare the scaled width: a denser screen is a wider one.

/** At this width and above a knob's label sits beside its control: under the web's 40rem, for an 800 dp tablet with a margin. */
internal val WIDE = 780.dp

/** Under this width a row's action goes below its text, which would be left some fifteen letters. */
internal val NARROW = 300.dp

/** How long a state change takes to show, in ms: quick enough to read as a response, not a show. */
internal const val MOTION_MS = 160

/** One sweep of an indeterminate track, in ms. */
internal const val SWEEP_MS = 1200

/** Answers a parent that asks how large this would be: what is inside is composed by its room, and asking it crashes. */
internal data class Asked(private val leastWidth: Dp, private val width: Dp, private val height: Dp) : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) = leastWidth.roundToPx()
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) = width.roundToPx()
    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) = height.roundToPx()
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) = height.roundToPx()
}
