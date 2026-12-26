package ds.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.dsContext

/**
 * The web's Tabs: one screen's subjects side by side, the open one bold with a bar under it; a
 * hairline under each line of them. Each tab is as wide as its words, and a strip too long for one line
 * wraps, as the web's row does. [event] reports a tap with the tab's index.
 */
@Composable
fun <T> Tabs(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    event: String,
    modifier: Modifier = Modifier,
    tag: (T) -> String = { it.toString() },
    onPick: (T) -> Unit,
) {
    val ink = Ds.palette
    val track = dsContext().track
    val hairline = Ds.theme.shape.hairline
    val height = CONTROL
    FlowRow(
        modifier.fillMaxWidth().selectableGroup().drawBehind {
            // Between the lines; the last one's is the Rule below.
            val line = hairline.roundToPx().toFloat()
            val pitch = height.roundToPx() + line
            var y = pitch - line
            while (y + line < size.height) {
                drawRect(ink.line, Offset(0f, y), Size(size.width, line))
                y += pitch
            }
        },
        verticalArrangement = Arrangement.spacedBy(hairline),
    ) {
        options.forEachIndexed { i, o ->
            val on = o == selected
            Box(
                Modifier.height(height).widthIn(min = height).testTag(tag(o)).selectable(on, role = Role.Tab) {
                    track(event, mapOf(Tracked.INDEX to i.toString()))
                    onPick(o)
                },
                contentAlignment = Alignment.Center,
            ) {
                Steady(
                    label(o).uppercase(),
                    Ds.type.label.copy(color = if (on) ink.text else ink.muted).chosen(on),
                    Modifier.padding(horizontal = Ds.space.space2),
                )
                ChosenBar(on)
            }
        }
    }
    Rule(color = ink.line)
}
