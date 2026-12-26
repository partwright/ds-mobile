package ds.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import ds.theme.Ds

/**
 * Something the app can do: its name and reason, one [action] at the right, or under them where the
 * width is less than [NARROW]. Last a line is kept for what comes and goes: [details], such as a
 * Progress, or the [error] of the last attempt.
 * More than one line pushes the rows below: cut it short or put the rest behind a [Hint].
 * An action that cannot fail gives the line up, [canFail] false: then an error or [details] push too.
 * [key] is what a search finds the row by ([LocalFound]).
 */
@Composable
fun ActionRow(
    title: String,
    why: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    canFail: Boolean = true,
    key: String = title,
    details: @Composable ColumnScope.() -> Unit = {},
    action: @Composable () -> Unit,
) {
    Layout(
        {
            Column {
                BasicText(title, style = Ds.type.value)
                BasicText(why, style = Ds.type.micro)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Ds.space.space2), verticalAlignment = Alignment.CenterVertically) { action() }
            KeptLine(kept = canFail || error != null) {
                Column(verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) {
                    if (error != null) Note(error)
                    details()
                }
            }
        },
        modifier.found(key).fillMaxWidth(),
        ActionPlan(Ds.space.space2, Ds.space.space1),
    )
    RowRule()
}

/**
 * An [ActionRow]'s words, action and kept line: the action beside both, or between them under [NARROW].
 * [side] stands round them and between, [edge] above and below. By width alone, so the rows of a
 * screen change together.
 */
private data class ActionPlan(private val side: Dp, private val edge: Dp) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (words, action, line) = measurables
        val (x, y) = side.roundToPx() to edge.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0).offset(-2 * x, -2 * y)
        val under = constraints.hasBoundedWidth && constraints.maxWidth < NARROW.toPx()
        val act = action.measure(loose)
        val across = if (under || act.width == 0) 0 else act.width + x
        val given = loose.offset(horizontal = -across)
        val said = words.measure(given)
        val kept = line.measure(if (given.hasBoundedWidth) given.copy(minWidth = given.maxWidth) else given)
        val lineAt = said.height + if (under) act.height + y + (if (kept.height > 0) LABEL_GAP.roundToPx() else 0) else 0
        val body = maxOf(lineAt + kept.height, act.height)
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(said.width, kept.width) + across + 2 * x
        val height = maxOf(body + 2 * y, constraints.minHeight)
        return layout(width, height) {
            val top = (height - body) / 2
            // The words stand in the middle when the action is the taller.
            val first = top + if (under) 0 else (body - lineAt - kept.height) / 2
            said.placeRelative(x, first)
            kept.placeRelative(x, first + lineAt)
            if (under) act.placeRelative(x, first + said.height + y) else act.placeRelative(width - x - act.width, top + (body - act.height) / 2)
        }
    }
}
