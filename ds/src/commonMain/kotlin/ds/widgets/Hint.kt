package ds.widgets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import ds.resources.Res
import ds.resources.ds_hint
import ds.theme.Ds
import ds.theme.DsWindow
import ds.theme.dsContext
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource

/**
 * The web's Hint: a "?" in the line of text it belongs to, a link and not a button, with a target of its
 * own. In a row, a [Knob] or a [HintLine] a tap unfolds [text] under the words and another folds it; by
 * itself it opens a card over what is there, which a tap elsewhere, Back or Escape closes. It glints once
 * as it comes. [name] is what a screen reader says for the mark, [event] what opening it reports.
 */
@Composable
fun Hint(text: String, event: String, modifier: Modifier = Modifier, name: String = stringResource(Res.string.ds_hint)) {
    val told = LocalTold.current
    var alone by remember { mutableStateOf(false) }
    val open = told?.open ?: alone
    val track = dsContext().track
    val set = { to: Boolean ->
        if (to) track(event, emptyMap())
        if (told != null) told.open = to else alone = to
    }
    if (told != null) {
        DisposableEffect(told, text) {
            told.text = text
            onDispose { told.text = null }
        }
    }
    Box(
        modifier.size(CONTROL).clickable(role = Role.Button) { set(!open) }.semantics {
            contentDescription = name
            if (open) collapse { set(false); true } else expand { set(true); true }
        },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(MARK, Modifier.clearAndSetSemantics {}, style = Ds.type.micro.copy(textDecoration = TextDecoration.Underline), color = glint(open))
        if (told == null && open) Card(text) { set(false) }
    }
}

/** Ink while its words are out; otherwise the line's own colour, after one pass through the ink. */
@Composable
private fun glint(open: Boolean): ColorProducer {
    val pass = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pass.animateTo(1f, tween(SWEEP_MS)) }
    val (quiet, ink) = Ds.palette.muted to Ds.palette.text
    // Read as it is drawn, so a screen of them composes nothing again. Strongest half way.
    return ColorProducer { lerp(quiet, ink, if (open) 1f else 1f - abs(2 * pass.value - 1f)) }
}

/** What the [Hint] of a row says, and whether it is out. */
@Stable
internal class Told {
    var open by mutableStateOf(false)
    var text by mutableStateOf<String?>(null)
}

internal val LocalTold = compositionLocalOf<Told?> { null }

/** [content] and, once its [hint] is tapped, the words under it, [side] in from the edges. */
@Composable
internal fun Telling(hint: (@Composable () -> Unit)?, side: Dp, content: @Composable () -> Unit) {
    if (hint == null) {
        content()
        return
    }
    val told = remember { Told() }
    Column {
        CompositionLocalProvider(LocalTold provides told, content = content)
        val text = told.text
        if (told.open && text != null) {
            BasicText(
                text,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(start = side, end = side, bottom = Ds.space.space1),
                style = Ds.type.micro.copy(color = Ds.palette.text),
            )
        }
    }
}

/** [text] and the [hint] as the last word of its last line; without one, cut at [maxLines]. */
@Composable
internal fun Hinted(text: AnnotatedString, style: TextStyle, hint: (@Composable () -> Unit)?, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    if (hint == null) {
        BasicText(text, modifier, style, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
        return
    }
    val marked = buildAnnotatedString {
        append(text)
        append(GLUE)
        appendInlineContent(MARK, MARK)
    }
    val place = Placeholder(MARK_WIDE, MARK_HIGH, PlaceholderVerticalAlign.TextCenter)
    // Its target is far larger than the letter, and moves no line.
    val mark = InlineTextContent(place) { Box(Modifier.requiredSize(CONTROL), Alignment.Center) { hint() } }
    // Read aloud, and found by a test, without the mark.
    BasicText(marked, modifier.semantics { this.text = text }, style, inlineContent = mapOf(MARK to mark))
}

/** One line of a screen's own words, the rest of them, [more], under it once its "?" is tapped, which reports [event]. */
@Composable
fun HintLine(text: String, more: String, event: String, modifier: Modifier = Modifier) {
    val hint = @Composable { Hint(more, event) }
    Box(modifier.fillMaxWidth()) {
        Telling(hint, Ds.space.space2) {
            Hinted(AnnotatedString(text), Ds.type.micro, hint, Modifier.padding(horizontal = Ds.space.space2, vertical = Ds.space.space1))
        }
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

private const val MARK = "?"
private const val GLUE = "\u00A0"

// In the letters around it, so it follows the line's own size.
private val MARK_WIDE = 0.8.em
private val MARK_HIGH = 1.em
