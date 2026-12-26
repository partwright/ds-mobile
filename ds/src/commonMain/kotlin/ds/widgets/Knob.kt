package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.Role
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
        Label(label)
        if (description != null) BasicText(description, style = Ds.type.micro)
    }
    val control: @Composable () -> Unit = {
        Row {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Ds.space.space1)) {
                CompositionLocalProvider(LocalNoteLine provides line, LocalKnobError provides error, LocalGrouped provides false, content = content)
            }
            hint?.invoke()
        }
        if (line != null) KnobNote(line, error)
    }
    val plan = KnobPlan(Ds.theme.space.labelRow, Ds.space.space2, Ds.space.space1)
    Layout(
        {
            Column(verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) { named() }
            Column(verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) { control() }
        },
        modifier.found(key).fillMaxWidth(),
        plan,
    )
    RowRule()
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
 * its end. [description] as the Knob's; [hint] is the text behind a (?) that stands before the name,
 * cut off by a hairline, and never flips the setting. [event] reports a toggle with the new state,
 * and the (?) the same name ending in [Tracked.HINT]. [key] is what a search finds it by ([LocalFound]).
 */
@Composable
fun CheckRow(
    label: String,
    checked: Boolean,
    event: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    hint: String? = null,
    enabled: Boolean = true,
    key: String = label,
    onToggle: () -> Unit,
) {
    val track = dsContext().track
    val toggle = Modifier.toggleable(checked, enabled, Role.Checkbox) {
        track(event, mapOf(Tracked.CHECKED to it.toString()))
        onToggle()
    }
    if (hint == null) {
        Toggle(label, checked, modifier.found(key).fillMaxWidth().heightIn(min = CONTROL).then(toggle), description, enabled)
    } else {
        Row(modifier.found(key).fillMaxWidth().height(IntrinsicSize.Min)) {
            Hint(hint, event + Tracked.HINT, Modifier.fillMaxHeight())
            Box(Modifier.fillMaxHeight().width(Ds.theme.shape.hairline).background(Ds.palette.lineSoft))
            Toggle(label, checked, Modifier.weight(1f).fillMaxHeight().heightIn(min = CONTROL).then(toggle), description, enabled)
        }
    }
    RowRule()
}

@Composable
private fun Toggle(label: String, checked: Boolean, modifier: Modifier, description: String?, enabled: Boolean) = Row(
    modifier.padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(Ds.space.space2),
) {
    Column(Modifier.weight(1f)) {
        BasicText(label, style = Ds.type.value.copy(color = if (enabled) Ds.palette.text else Ds.palette.muted))
        if (description != null) BasicText(description, style = Ds.type.micro)
    }
    Check(checked, enabled = enabled)
}
