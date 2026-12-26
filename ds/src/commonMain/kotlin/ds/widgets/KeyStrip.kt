package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.Unscaled
import ds.tokens.DensityTokens

/**
 * A cell of a [KeyStrip]: what is in it fills it. [plate] is the square a press keeps to, one for the
 * whole strip however narrow its cells, and goes to `KeyButton`'s own.
 */
@Immutable
class StripCell(val width: Dp, val height: Dp, val plate: Dp)

/**
 * The row above a keyboard: [count] cells at the left, as wide as the strip is [high] until they run
 * out of room, then narrower together, and at their narrowest scrolling sideways. The [fixed] ones at
 * the right stay square and in place, after a rule. [cell] and [fixedCell] draw what is in each, by its
 * place from 0. [narrowest] is where the scroll starts, a target unless given: more for cells that hold words, less where
 * a strip is high enough to forgive it, never under 33 dp, which misses taps. An edge parts the strip from what is above it. [Unscaled] by itself.
 */
@Composable
fun KeyStrip(
    count: Int,
    high: Dp,
    modifier: Modifier = Modifier,
    narrowest: Dp = DensityTokens.leastTarget,
    gap: Dp = STRIP_GAP,
    fixed: Int = 0,
    fixedCell: @Composable (index: Int, cell: StripCell) -> Unit = { _, _ -> },
    cell: @Composable (index: Int, cell: StripCell) -> Unit,
) = Unscaled {
    Column(modifier.fillMaxWidth().background(Ds.palette.bg)) {
        Rule(color = Ds.palette.line)
        val least = minOf(maxOf(narrowest, NARROWEST), high)
        val rule = Ds.theme.shape.hairline
        BoxWithConstraints(Modifier.fillMaxWidth().then(Asked((high + gap) * fixed + least, (high + gap) * (count + fixed), high)).height(high)) {
            // Each cell is followed by a gap but the last; the rule brings one of its own.
            val room = maxWidth - (high + gap) * fixed - gap * count - if (fixed > 0) rule + gap else NO_RULE
            val width = if (count == 0) high else (room / count).coerceIn(least, high)
            val plate = minOf(high * PLATE_SHARE, width)
            Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(gap)) {
                    repeat(count) { Slot(StripCell(width, high, plate)) { at -> cell(it, at) } }
                }
                if (fixed > 0) {
                    Box(Modifier.size(rule, high / 2).background(Ds.palette.line))
                    repeat(fixed) { Slot(StripCell(high, high, plate)) { at -> fixedCell(it, at) } }
                }
            }
        }
    }
}

@Composable
private fun Slot(cell: StripCell, content: @Composable (StripCell) -> Unit) =
    Box(Modifier.size(cell.width, cell.height), propagateMinConstraints = true) { content(cell) }

// Tuned by finger in coderote.
private val NARROWEST = 33.dp
private val NO_RULE = 0.dp
private val STRIP_GAP = 2.dp
private const val PLATE_SHARE = 0.77f
