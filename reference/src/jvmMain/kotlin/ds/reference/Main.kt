package ds.reference

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/** The widths the View menu offers, each a device class the widgets adapt to. */
enum class Width(val label: String, val dp: Dp, val key: Key) {
    PHONE("Phone", PHONE_WIDTH, Key.One),
    TABLET("Tablet", TABLET_WIDTH, Key.Two),
}

/** `./gradlew :reference:run`: a window of a phone's or a tablet's width, picked in the View menu. */
fun main() = application {
    val state = rememberWindowState(size = DpSize(Width.PHONE.dp, HEIGHT))
    var width by remember { mutableStateOf(Width.PHONE) }
    Window(onCloseRequest = ::exitApplication, title = "ds-mobile reference", state = state) {
        MenuBar {
            Menu("View") {
                Width.entries.forEach { w ->
                    RadioButtonItem(
                        "${w.label} · ${w.dp.value.toInt()} dp",
                        selected = width == w,
                        shortcut = KeyShortcut(w.key, meta = true),
                    ) {
                        width = w
                        state.size = DpSize(w.dp, state.size.height)
                    }
                }
            }
        }
        Reference()
    }
}

private val HEIGHT = 860.dp
private val PHONE_WIDTH = 360.dp
private val TABLET_WIDTH = 800.dp
