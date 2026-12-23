package ds.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
 * high as the highest, so if one wraps all grow: keep one kind of row in a group. A row draws its
 * own hairline only outside one.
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

// Deprecated as exponential when nested, which groups are not. The alternatives fail here: a row
// may hold an app's own subcomposition, which answers no intrinsic height, and a height remembered
// for the next frame would jump.
@Suppress("DEPRECATION")
@Composable
private fun EvenRows(rows: @Composable () -> Unit) {
    val soft = Ds.palette.lineSoft
    val hairline = Ds.theme.shape.hairline
    var height by remember { mutableIntStateOf(0) }
    MultiMeasureLayout(
        Modifier.fillMaxWidth().drawBehind {
            val line = hairline.roundToPx().toFloat()
            val pitch = height + line
            var y = height.toFloat()
            while (height > 0 && y + line < size.height) {
                drawRect(soft, Offset(0f, y), Size(size.width, line))
                y += pitch
            }
        },
        rows,
    ) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val own = measurables.map { it.measure(loose) }
        val most = own.maxOfOrNull { it.height } ?: 0
        val even = own.mapIndexed { i, row -> if (row.height == most) row else measurables[i].measure(loose.copy(minHeight = most)) }
        val line = hairline.roundToPx()
        height = most
        layout(if (constraints.hasBoundedWidth) constraints.maxWidth else even.maxOfOrNull { it.width } ?: 0, (even.size * (most + line) - line).coerceAtLeast(0)) {
            even.forEachIndexed { i, row -> row.placeRelative(0, i * (most + line)) }
        }
    }
}
