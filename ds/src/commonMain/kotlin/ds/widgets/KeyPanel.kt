package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.Unscaled

/**
 * The surface in a keyboard's place, for anything drawn into it whole: its own ground, an edge on top,
 * clear of the [insets] at its foot. Its size is [modifier]'s; the place under the app, and trading it
 * with the system's keyboard, are the app's. [Unscaled] by itself.
 */
@Composable
fun KeyPanel(modifier: Modifier = Modifier, insets: WindowInsets = WindowInsets.navigationBars, content: @Composable ColumnScope.() -> Unit) = Unscaled {
    Column(modifier.fillMaxWidth().background(Ds.palette.bg).windowInsetsPadding(insets)) {
        Rule(color = Ds.palette.line)
        content()
    }
}

/**
 * The same surface with a grid on it: [count] cells of one size, [columns] to a row and [high], each
 * filled by what [cell] draws in it, or left empty; [gap] is between them and around the grid. [above] stands over the grid and scrolls with it. Without
 * [scrolls] it is as high as its rows, for a place that scrolls by itself.
 */
@Composable
fun KeyPanel(
    count: Int,
    columns: Int,
    modifier: Modifier = Modifier,
    high: Dp = PANEL_ROW,
    gap: Dp = PANEL_GAP,
    insets: WindowInsets = WindowInsets.navigationBars,
    scrolls: Boolean = true,
    above: @Composable ColumnScope.() -> Unit = {},
    cell: @Composable (index: Int) -> Unit,
) = KeyPanel(modifier, insets) {
    val scroll = if (scrolls) Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()) else Modifier
    Column(scroll.padding(gap), Arrangement.spacedBy(gap)) {
        above()
        (0 until count).chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth().height(high), Arrangement.spacedBy(gap)) {
                row.forEach { Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) { cell(it) } }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

private val PANEL_GAP = 6.dp
private val PANEL_ROW = 52.dp
