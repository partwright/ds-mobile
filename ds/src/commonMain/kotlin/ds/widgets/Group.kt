package ds.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.MultiMeasureLayout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import ds.theme.Ds

/**
 * Rows that belong together: the [label] above, hairlines between, a gap round them. Each of [rows] is as
 * high as the highest, so if one wraps all grow: keep one kind of row in a group. What a [Fold]
 * holds open stands under its row, outside that height. A row draws its own hairline only outside a
 * group.
 */
@Composable
fun Group(label: String?, modifier: Modifier = Modifier, rows: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().padding(top = Ds.space.space2, bottom = Ds.space.space1)) {
        if (label != null) Label(label, Modifier.semantics { heading() }.padding(start = Ds.space.space2, end = Ds.space.space2, bottom = GROUP_GAP))
        Rule(color = Ds.palette.line)
        CompositionLocalProvider(LocalGrouped provides true) { EvenRows(rows) }
        Rule(color = Ds.palette.line)
    }
}

/** Whether a [Group] draws the hairlines here. */
internal val LocalGrouped = staticCompositionLocalOf { false }

/** The hairline under a row that stands outside a [Group]. */
@Composable
internal fun RowRule() {
    if (!LocalGrouped.current) Rule()
}

// Deprecated as exponential when nested, which groups are only inside a Fold, once. The alternatives fail here: a row
// may hold an app's own subcomposition, which answers no intrinsic height, and a height remembered
// for the next frame would jump.
@Suppress("DEPRECATION")
@Composable
private fun EvenRows(rows: @Composable () -> Unit) {
    val soft = Ds.palette.lineSoft
    val hairline = Ds.theme.shape.hairline
    var feet by remember { mutableStateOf(emptyList<Int>()) }
    MultiMeasureLayout(
        Modifier.fillMaxWidth().drawBehind {
            val line = hairline.roundToPx().toFloat()
            feet.dropLast(1).forEach { drawRect(soft, Offset(0f, it.toFloat()), Size(size.width, line)) }
        },
        rows,
    ) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val own = measurables.map { it.measure(loose) }
        // A fold's open part is no part of the height the rows share, and the height it lacks goes to its line.
        val heights = own.mapIndexed { i, row -> row.height - ((measurables[i].parentData as? FoldPlan)?.under ?: 0) }
        val most = heights.maxOrNull() ?: 0
        val even = own.mapIndexed { i, row -> if (heights[i] == most) row else measurables[i].measure(loose.copy(minHeight = (most + row.height - heights[i]).coerceAtMost(loose.maxHeight))) }
        val line = hairline.roundToPx()
        val tops = even.runningFold(0) { y, row -> y + row.height + line }
        val bottoms = tops.drop(1).map { it - line }
        layout(if (constraints.hasBoundedWidth) constraints.maxWidth else even.maxOfOrNull { it.width } ?: 0, bottoms.lastOrNull() ?: 0) {
            // Here and not above: an intrinsic measure would write its own heights, and the two would redo each other without end.
            feet = bottoms
            even.forEachIndexed { i, row -> row.placeRelative(0, tops[i]) }
        }
    }
}
