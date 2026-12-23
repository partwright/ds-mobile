package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import ds.resources.Res
import ds.resources.ds_hint
import ds.theme.Ds
import ds.theme.dsContext
import ds.theme.DsWindow
import org.jetbrains.compose.resources.stringResource

/**
 * The web's Hint: a (?) with a target of its own, opening [text] over the rows and pushing none. A
 * tap elsewhere, Back or Escape closes it. [name] is what a screen reader says for the mark,
 * [event] what opening it reports.
 */
@Composable
fun Hint(text: String, event: String, modifier: Modifier = Modifier, name: String = stringResource(Res.string.ds_hint)) {
    var open by remember { mutableStateOf(false) }
    val track = dsContext().track
    val show = {
        track(event, emptyMap())
        open = true
    }
    Box(
        modifier.size(CONTROL).clickable(role = Role.Button, onClick = show).semantics {
            contentDescription = name
            if (open) collapse { open = false; true } else expand { show(); true }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(MARK).border(Ds.theme.shape.hairline, Ds.palette.muted, CircleShape), contentAlignment = Alignment.Center) {
            BasicText("?", Modifier.clearAndSetSemantics {}, style = Ds.type.micro)
        }
        if (open) Card(text) { open = false }
    }
}

@Composable
private fun Card(text: String, onClose: () -> Unit) {
    val margin = with(LocalDensity.current) { Ds.space.space2.roundToPx() }
    Popup(remember(margin) { Beside(above = false, gap = 0, margin) }, onClose, PopupProperties(focusable = true)) {
        DsWindow {
            // The outer padding keeps the widest card off the window's edges.
            Box(Modifier.padding(horizontal = Ds.space.space2)) {
                BasicText(
                    text,
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }.widthIn(max = CARD_MAX).heightIn(max = DROPDOWN_MAX).clip(Ds.corner)
                        .background(Ds.palette.surface, Ds.corner).border(Ds.theme.shape.hairline, Ds.palette.muted, Ds.corner)
                        .verticalScroll(rememberScrollState()).padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
                    style = Ds.type.value,
                )
            }
        }
    }
}
