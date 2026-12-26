package ds.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import ds.theme.Ds
import ds.theme.focusRing

/** A row's tap: the bloom from the finger across the whole row, the keyboard's ring, no inversion. */
@Composable
internal fun Modifier.rowClick(role: Role, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return clickable(source, focusRing(), enabled, role = role, onClick = onClick).rowBloom(source)
}

/** A [rowClick] that flips a switch. */
@Composable
internal fun Modifier.rowToggle(checked: Boolean, enabled: Boolean, onValueChange: (Boolean) -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return toggleable(checked, source, focusRing(), enabled, Role.Checkbox, onValueChange).rowBloom(source)
}

/** A [rowClick] that is one of a set. */
@Composable
internal fun Modifier.rowSelect(selected: Boolean, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return selectable(selected, source, focusRing(), role = Role.RadioButton, onClick = onClick).rowBloom(source)
}

// Right after the tap in the chain, so the touch and the square share one origin.
@Composable
private fun Modifier.rowBloom(source: MutableInteractionSource): Modifier {
    val press = rememberPressBloom()
    LaunchedEffect(source, press) {
        source.interactions.collect {
            when (it) {
                is PressInteraction.Press -> press.down(it.pressPosition)
                is PressInteraction.Release, is PressInteraction.Cancel -> press.up()
            }
        }
    }
    return with(press) { bloom(Color.Transparent, Ds.palette.text, RectangleShape) }
}
