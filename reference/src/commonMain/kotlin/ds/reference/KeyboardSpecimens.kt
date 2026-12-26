package ds.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.widgets.FloatingWindow
import ds.widgets.KeyButton
import ds.widgets.KeyPanel
import ds.widgets.KeyStrip
import ds.widgets.Keys
import ds.widgets.StripCell
import ds.widgets.Swap
import ds.widgets.WindowPlace

private val NO_BARS = WindowInsets(0, 0, 0, 0)
private val THINGS = listOf("Log" to Icons.log, "Enter" to Icons.enter, "Left" to Icons.left, "Share" to Icons.share, "Undo" to Icons.undo)
private const val PLACES = 6
private const val COLUMNS = 5
private val HIGH = 52.dp
private val ROOM = 200.dp
private val WINDOW = DpSize(144.dp, 48.dp)

@Composable
private fun InStrip(icon: ImageVector, cell: StripCell) =
    KeyButton("Key", "strip", raised = false, plate = cell.plate, ink = Ds.palette.muted, onTap = {}) { Symbol(icon, it) }

/** Things a person arranges, over the [surface] they stand on. */
@Composable
internal fun Arranged(
    movable: (Int) -> Boolean = { true },
    surface: @Composable (count: Int, offers: Boolean, cell: @Composable (Int, Modifier) -> Unit) -> Unit = { count, _, cell ->
        KeyPanel(count, COLUMNS, insets = NO_BARS, scrolls = false) { cell(it, Modifier.testTag("cell-$it")) }
    },
) {
    var there by remember { mutableStateOf(mapOf(0 to "Log", 1 to "Enter", 2 to "Left")) }
    Swap(
        places = List(PLACES) { it },
        at = there::get,
        offered = THINGS.map { it.first } - there.values.toSet(),
        name = { it },
        event = "swap",
        onSwap = { from, to -> there = there - from - to + listOfNotNull(there[from]?.let { to to it }, there[to]?.let { from to it }) },
        onTakeOut = { there = there - it },
        onPut = { thing, to -> there = there + (to to thing) },
        movable = movable,
        surface = surface,
    ) { thing, chosen ->
        Box(Modifier.background(if (chosen) Ds.palette.text else Ds.palette.raised), Alignment.Center) {
            Symbol(THINGS.first { it.first == thing }.second, if (chosen) Ds.palette.bg else Ds.palette.text)
        }
    }
}

/** What a keyboard of an app's own is drawn on, and the arranging of one. */
val KEYBOARDS: List<Specimen> = listOf(
    Specimen("KeyStrip", Section.ACTIONS) {
        Column(verticalArrangement = Arrangement.spacedBy(Ds.space.space2)) {
            // Square, narrowed, and past the narrowest, where it scrolls.
            listOf(3, 6, 12).forEach { count ->
                KeyStrip(count, HIGH, fixed = 2, fixedCell = { i, cell -> InStrip(if (i == 0) Icons.log else Icons.share, cell) }) { i, cell ->
                    InStrip(THINGS[i % THINGS.size].second, cell)
                }
            }
        }
    },
    Specimen("KeyPanel", Section.ACTIONS) {
        Keys(named = true) {
            KeyPanel(
                count = 8,
                columns = COLUMNS,
                insets = NO_BARS,
                scrolls = false,
                above = { BasicText("Anything over the keys", style = Ds.type.micro) },
            ) { i -> THINGS.getOrNull(i)?.let { (name, icon) -> KeyButton(name, "panel", onTap = {}) { Symbol(icon, it) } } }
        }
        KeyPanel(Modifier.padding(top = Ds.space.space2), NO_BARS) { BasicText("Or something else whole", Modifier.padding(Ds.space.space2), style = Ds.type.value) }
    },
    Specimen("FloatingWindow", Section.ACTIONS) {
        var place by remember { mutableStateOf(WindowPlace(1f, 0.3f)) }
        Box(Modifier.fillMaxWidth().height(ROOM).background(Ds.palette.surface)) {
            FloatingWindow(place, WINDOW, { place = it }, "window", onClose = {}) {
                Row { THINGS.take(3).forEach { (name, icon) -> KeyButton(name, "window_key", Modifier.size(WINDOW.height).padding(1.dp), onTap = {}) { Symbol(icon, it) } } }
            }
            FloatingWindow(WindowPlace(0f, 1f), WINDOW, {}, "window", opacity = 0.7f, handleHigh = 24.dp, handle = { BasicText("Drag me", style = Ds.type.micro) }) {}
        }
    },
    Specimen("Swap", Section.ACTIONS) { Arranged() },
)
