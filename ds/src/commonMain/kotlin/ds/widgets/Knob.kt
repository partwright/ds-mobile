package ds.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.dsContext

/**
 * The web's Knob, one setting: below [WIDE] its label above the control, which gets the whole
 * width; at [WIDE] and over the label in the theme's label column beside it. [description] says
 * what it does in a line of about 25 characters, [hint] the rest, a [Hint] with an event of its own. Under the control a
 * line is kept for an [error], the fields' inside included, unless the setting cannot have one:
 * [canFail] false. The knob's own [error] marks the control inside and is said in place of the
 * control's. More than a line pushes: cut it short or put the rest behind the hint. [key] is what a
 * search finds the setting by ([LocalFound]).
 */
@Composable
fun Knob(
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    hint: (@Composable () -> Unit)? = null,
    error: String? = null,
    canFail: Boolean = true,
    key: String = label,
    content: @Composable () -> Unit,
) {
    val line = remember { NoteLine() }.takeIf { canFail || error != null }
    val named: @Composable () -> Unit = {
        Telling(hint, Dp.Hairline) {
            Column(verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) {
                Hinted(AnnotatedString(label.uppercase()), labelStyle(), hint.takeIf { description == null })
                if (description != null) Hinted(AnnotatedString(description), Ds.type.micro, hint)
            }
        }
    }
    val control: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(Ds.space.space1)) {
            CompositionLocalProvider(LocalNoteLine provides line, LocalKnobError provides error, content = content)
        }
        if (line != null) KnobNote(line, error)
    }
    val plan = KnobPlan(Ds.theme.space.labelRow, Ds.space.space2, Ds.space.space1)
    Layout(
        {
            Column { named() }
            Column(verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) { control() }
        },
        modifier.found(key).fillMaxWidth(),
        plan,
    )
}

/**
 * A [Knob]'s label above its control or, from [WIDE] on, beside it in a column [label] wide; [side]
 * round both and between them, [edge] above and below. Not a `BoxWithConstraints`: that keeps the old
 * width when the density alone changes, and crashes under a parent's `IntrinsicSize`.
 */
private data class KnobPlan(private val label: Dp, private val side: Dp, private val edge: Dp) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (named, control) = measurables
        val (x, y) = side.roundToPx() to edge.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0).offset(-2 * x, -2 * y)
        val beside = constraints.hasBoundedWidth && constraints.maxWidth >= WIDE.toPx()
        val column = label.roundToPx()
        val name = named.measure(if (beside) Constraints.fixedWidth(column) else loose)
        // Beside, the label starts lower, in line with the words in the control.
        val down = if (beside) y else name.height + LABEL_GAP.roundToPx()
        val given = if (beside) loose.offset(horizontal = -(column + x)) else loose
        val body = control.measure(if (given.hasBoundedWidth) given.copy(minWidth = given.maxWidth) else given)
        val height = 2 * y + if (beside) maxOf(name.height + down, body.height) else down + body.height
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(name.width, body.width) + 2 * x
        return layout(width, maxOf(height, constraints.minHeight)) {
            val top = (maxOf(height, constraints.minHeight) - height) / 2 + y
            name.placeRelative(x, if (beside) top + down else top)
            body.placeRelative(if (beside) 2 * x + column else x, if (beside) top else top + down)
        }
    }

    // As stacked: beside is only what a wide place allows.
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) =
        measurables.maxOf { it.minIntrinsicWidth(height) } + 2 * side.roundToPx()

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) =
        measurables.maxOf { it.maxIntrinsicWidth(height) } + 2 * side.roundToPx()
}

/**
 * A switch knob, a check box to a screen reader: a labelled row the whole width toggles, the box at
 * its end, and under the name the [description], two lines at most, or the [error] of the last toggle;
 * what they leave out the [hint] unfolds.
 * [event] reports a toggle with the new state. [key] is what a search finds it by ([LocalFound]).
 */
@Composable
fun CheckRow(
    label: String,
    checked: Boolean,
    event: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    error: String? = null,
    hint: (@Composable () -> Unit)? = null,
    key: String = label,
    onToggle: () -> Unit,
) {
    val track = dsContext().track
    val toggle = Modifier.rowToggle(checked, enabled) {
        track(event, mapOf(Tracked.CHECKED to it.toString()))
        onToggle()
    }
    ControlLine(label, description, error, hint, modifier.found(key).then(toggle), enabled) { Check(checked, enabled = enabled) }
}

/**
 * A number in [range] as a row: its [title], the [description] or the [error] under it, a [Stepper] at the
 * end, nothing to open. [label] puts the unit to the number. The rest is a [CheckRow]'s.
 */
@Composable
fun StepRow(
    title: String,
    value: Int,
    range: IntRange,
    event: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    label: @Composable (Int) -> String = { "$it" },
    description: String? = null,
    error: String? = null,
    hint: (@Composable () -> Unit)? = null,
    key: String = title,
    onChange: (Int) -> Unit,
) {
    ControlLine(title, description, error, hint, modifier.found(key)) {
        Stepper(value, range, event, step = step, label = label, onChange = onChange)
    }
}

/**
 * A short text typed in its row: its [title], the [description] or the [error] under it, a [Field] at the
 * end. What is longer than the control is wide, or many lines, is a [Knob]'s or a [Fold]'s. The rest is
 * the [Field]'s and a [CheckRow]'s.
 */
@Composable
fun FieldRow(
    title: String,
    value: String,
    onChange: (String) -> Unit,
    event: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    description: String? = null,
    error: String? = null,
    hint: (@Composable () -> Unit)? = null,
    key: String = title,
    onDone: (() -> Unit)? = null,
    keyboard: Keyboard = Keyboard.PLAIN,
) {
    // Its error stands under the name: the field itself keeps no line for one.
    val line = remember { NoteLine() }
    ControlLine(title, description, error, hint, Modifier.found(key)) {
        CompositionLocalProvider(LocalNoteLine provides line) {
            Field(value, onChange, event, modifier.width(KNOB), placeholder, onDone = onDone, keyboard = keyboard)
        }
    }
}
