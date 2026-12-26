package ds.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.dsContext

/** Which [Fold] of a screen is open, by its key: never more than one. */
@Stable
class Folds(open: String? = null) {
    var open: String? by mutableStateOf(open)
}

/** [Folds] that start with [open], the row a search found unless told otherwise, and outlive a rotation. */
@Composable
fun rememberFolds(open: String? = LocalFound.current): Folds =
    rememberSaveable(open, saver = listSaver({ listOf(it.open) }, { Folds(it[0]) })) { Folds(open) }

/**
 * The web's Fold as a row of settings: the line of a [LinkRow], and under it, only while it is open,
 * [content], rows that bring their own side padding and take no hairlines. One of [folds] is open at a
 * time, so every row that shares the screen takes the same one. [key] names the row there and to a
 * search ([LocalFound]): give one where two rows may show the same name. [modifier] is the line's, the
 * part a tap or a test looks for. [note] is cut at [noteLines], [before] and
 * [after] are the marks, as a [LinkRow]'s. [event] reports a tap with the state it asks for.
 */
@Composable
fun Fold(
    title: String,
    event: String,
    folds: Folds,
    modifier: Modifier = Modifier,
    note: Said? = null,
    state: Said? = null,
    key: String = title,
    noteLines: Int = Int.MAX_VALUE,
    before: (@Composable () -> Unit)? = null,
    after: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val open = folds.open == key
    val track = dsContext().track
    val plan = remember { FoldPlan() }
    val line = remember { BringIntoViewRequester() }
    var tapped by remember { mutableIntStateOf(0) }
    LaunchedEffect(tapped) {
        if (tapped == 0) return@LaunchedEffect
        // A long row closing above may have carried this one off the screen.
        withFrameNanos {}
        line.bringIntoView()
    }
    val toggle: () -> Unit = {
        track(event, mapOf(Tracked.OPEN to (!open).toString()))
        folds.open = key.takeUnless { open }
        tapped++
    }
    Layout(
        {
            ArrowLine(
                title,
                note,
                state,
                modifier.bringIntoViewRequester(line).clickable(role = Role.Button, onClick = toggle).semantics {
                    if (open) collapse { toggle(); true } else expand { toggle(); true }
                },
                open,
                noteLines,
                before,
                after,
            )
            if (open) {
                Column(Modifier.fillMaxWidth().padding(bottom = Ds.space.space2), Arrangement.spacedBy(Ds.space.space1)) {
                    CompositionLocalProvider(LocalGrouped provides true) { content() }
                }
            }
        },
        plan.then(Modifier.found(key)),
        plan,
    )
    RowRule()
}

/**
 * The line over the open part, any height asked for beyond the two given to the line. A [Group]
 * finds it as the row's parent data and evens the lines alone. Not an alignment line: reading one
 * while measuring makes the second measure ask the group for another, without end.
 */
internal class FoldPlan : MeasurePolicy, ParentDataModifier {
    /** How high the open part was when last measured; no state, for a parent that has just measured it. */
    var under = 0
        private set

    override fun Density.modifyParentData(parentData: Any?): Any = this@FoldPlan

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val loose = constraints.copy(minHeight = 0)
        val inside = measurables.getOrNull(1)?.measure(loose)
        under = inside?.height ?: 0
        val line = measurables[0].measure(loose.copy(minHeight = (constraints.minHeight - under).coerceAtLeast(0)))
        return layout(line.width, line.height + under) {
            line.placeRelative(0, 0)
            inside?.placeRelative(0, line.height)
        }
    }
}
