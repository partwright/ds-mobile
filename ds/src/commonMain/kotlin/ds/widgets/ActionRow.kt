package ds.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import ds.theme.Ds
import ds.theme.dsContext

/**
 * Something the app can do: its name and reason, one [action] at the right, or under them where the
 * width is less than [NARROW]. Last a line is kept for what comes and goes: [details], such as a
 * Progress, or the [error] of the last attempt.
 * More than one line pushes the rows below: cut it short or put the rest in the [hint].
 * A [Button] here is as wide as every other row's control; icons go into [RowIcons].
 * An action that cannot fail gives the line up, [canFail] false: then an error or [details] push too.
 * [links] end the reason with ways on, for what is second to the action: one row holds one button.
 * [key] is what a search finds the row by ([LocalFound]).
 */
@Composable
fun ActionRow(
    title: String,
    why: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    canFail: Boolean = true,
    links: List<InlineLink> = emptyList(),
    hint: (@Composable () -> Unit)? = null,
    key: String = title,
    details: @Composable ColumnScope.() -> Unit = {},
    action: @Composable () -> Unit,
) {
    val said = why.isNotEmpty() || links.isNotEmpty()
    Telling(hint, Ds.space.space2) {
        Layout(
            {
                Column {
                    Hinted(AnnotatedString(title), Ds.type.value, hint.takeIf { !said })
                    if (said) Hinted(linked(why, links), Ds.type.micro, hint)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Ds.space.space2), verticalAlignment = Alignment.CenterVertically) {
                    CompositionLocalProvider(LocalInRow provides true, content = action)
                }
                KeptLine(kept = canFail || error != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) {
                        if (error != null) Note(error)
                        details()
                    }
                }
            },
            modifier.found(key).fillMaxWidth(),
            ActionPlan(Ds.space.space2, Ds.space.space1, ROW),
        )
    }
}

/**
 * The icon buttons at a row's end, bare as a [TopBar]'s: a row is no panel to box them against. The last
 * icon's own edge, and not its target's, is in line with the controls of the rows around it.
 */
@Composable
fun RowIcons(icons: @Composable () -> Unit) {
    val over = (SIDE - ICON) / 2
    Row(
        Modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout((placeable.width - over.roundToPx()).coerceAtLeast(0), placeable.height) { placeable.place(0, 0) }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) { CompositionLocalProvider(LocalInBar provides true, content = icons) }
}

/** Words in a line of text that a tap follows. [event] is what the tap reports. */
@Immutable
class InlineLink(val text: String, val event: String, val onOpen: () -> Unit)

/** [text], then the [links] underlined in ink: the line's colour is for reading. */
@Composable
private fun linked(text: String, links: List<InlineLink>): AnnotatedString {
    val track = dsContext().track
    val style = TextLinkStyles(SpanStyle(color = Ds.palette.text, textDecoration = TextDecoration.Underline))
    return buildAnnotatedString {
        append(text)
        links.forEach { link ->
            if (length > 0) append("  ")
            withLink(LinkAnnotation.Clickable(link.event, style) { track(link.event, emptyMap()); link.onOpen() }) { append(link.text) }
        }
    }
}

/**
 * An [ActionRow]'s words, action and kept line: the action beside both, or between them under [NARROW].
 * [side] stands round them and between, [edge] above and below. By width alone, so the rows of a
 * screen change together.
 */
private data class ActionPlan(private val side: Dp, private val edge: Dp, private val least: Dp) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (words, action, line) = measurables
        val (x, y) = side.roundToPx() to edge.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0).offset(-2 * x, -2 * y)
        val under = constraints.hasBoundedWidth && constraints.maxWidth < NARROW.toPx()
        val act = action.measure(loose)
        val across = if (under || act.width == 0) 0 else act.width + x
        val given = loose.offset(horizontal = -across)
        val said = words.measure(given)
        val kept = line.measure(if (given.hasBoundedWidth) given.copy(minWidth = given.maxWidth) else given)
        val lineAt = said.height + if (under) act.height + y + (if (kept.height > 0) LABEL_GAP.roundToPx() else 0) else 0
        val body = maxOf(lineAt + kept.height, act.height)
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(said.width, kept.width) + across + 2 * x
        // The row's own air is part of a button's, so one raises the row by nothing.
        val height = maxOf(lineAt + kept.height + 2 * y, act.height, least.roundToPx(), constraints.minHeight)
        return layout(width, height) {
            val top = (height - body) / 2
            // The words stand in the middle when the action is the taller.
            val first = top + if (under) 0 else (body - lineAt - kept.height) / 2
            said.placeRelative(x, first)
            kept.placeRelative(x, first + lineAt)
            if (under) act.placeRelative(x, first + said.height + y) else act.placeRelative(width - x - act.width, top + (body - act.height) / 2)
        }
    }
}
