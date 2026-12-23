package ds.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import ds.theme.Ds

/**
 * The web's Check: a box filled with ink and a tick when [checked]. The caller's row takes the tap
 * and says the state to a screen reader; the tick is silent. Greyed unless [enabled].
 */
@Composable
fun Check(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val ink = Ds.palette
    val fill by animateColorAsState(if (!checked) Color.Transparent else if (enabled) ink.text else ink.muted, tween(MOTION_MS))
    Box(
        modifier.clearAndSetSemantics {}.size(CHECK).border(Ds.theme.shape.hairline, if (enabled || checked) ink.muted else ink.line, Ds.corner).background(fill, Ds.corner),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) BasicText("✓", style = Ds.type.value.copy(color = ink.bg, fontWeight = Ds.theme.font.weightStrong))
    }
}
