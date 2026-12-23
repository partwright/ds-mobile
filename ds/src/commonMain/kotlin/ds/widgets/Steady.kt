package ds.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import ds.theme.Ds

/**
 * [text] whose box no change of state resizes: it has room for the strong weight, and for each of
 * [reserve], the other words it may turn into. Bold is wider in a proportional face.
 */
@Composable
internal fun Steady(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    reserve: List<String> = emptyList(),
    maxLines: Int = 1,
    align: Alignment = Alignment.Center,
) = Box(modifier, contentAlignment = align) {
    Room(reserve + text, style, maxLines = maxLines)
    BasicText(text, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** The room the longest of [words] takes in the strong weight, and nothing seen. */
@Composable
internal fun Room(words: List<String>, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = 1) {
    val strong = style.copy(fontWeight = Ds.theme.font.weightStrong)
    words.distinct().forEach { BasicText(it, Unseen.then(modifier), style = strong, maxLines = maxLines, overflow = TextOverflow.Ellipsis) }
}

// Measured and never placed, so neither drawn nor read aloud.
internal val Unseen = Modifier.clearAndSetSemantics {}.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {}
}

/** The style for a choice's words: strong when [on], at the theme's weight otherwise. */
@Composable
internal fun TextStyle.chosen(on: Boolean): TextStyle = if (on) copy(fontWeight = Ds.theme.font.weightStrong) else this

/** The bar along the foot of what is chosen, over the box and not in its layout. */
@Composable
internal fun BoxScope.ChosenBar(on: Boolean, modifier: Modifier = Modifier, ink: Color = Ds.palette.text) {
    val color by animateColorAsState(if (on) ink else Color.Transparent, tween(MOTION_MS))
    Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomCenter) {
        Box(modifier.fillMaxWidth().height(CHOSEN).background(color))
    }
}
