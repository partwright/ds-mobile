package ds.widgets

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import ds.theme.Ds
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A whole screen that is operated. The top sixth is read: the [title], the [state] under it, and no
 * target but Back. Without a [state] the content starts under the bar: an empty band reads as a gap. [content] scrolls below. The actions follow it, [secondary] above [main], and
 * stop at the end of the middle two thirds, where a thumb rests: longer content scrolls above them
 * and never behind. An open keyboard carries them. Needs a bounded height; [insets] and [keyboard]
 * are the window's, less what a parent has consumed.
 */
@Composable
fun Screen(
    title: String,
    onBack: Back?,
    modifier: Modifier = Modifier,
    state: (@Composable () -> Unit)? = null,
    secondary: (@Composable RowScope.() -> Unit)? = null,
    main: (@Composable () -> Unit)? = null,
    insets: WindowInsets = WindowInsets.safeDrawing,
    keyboard: WindowInsets = WindowInsets.ime,
    content: @Composable ColumnScope.() -> Unit,
) {
    var consumed by remember { mutableStateOf(WindowInsets(0, 0, 0, 0)) }
    val safe = insets.exclude(consumed)
    val keys = keyboard.exclude(consumed)
    val scroll = rememberScrollState()
    var height by remember { mutableIntStateOf(0) }
    val whole = Modifier.layout { measurable, constraints ->
        // A parent asking for an intrinsic height gives none.
        if (constraints.hasBoundedHeight) height = constraints.maxHeight
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    Box(modifier.fillMaxSize().then(whole).background(Ds.palette.bg).onConsumedWindowInsetsChanged { consumed = it }) {
        // Still while everything fits; in a short window, such as a phone on its side with the keyboard open, it all scrolls.
        Layout(
            {
                Bar(title, onBack, insets = insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                if (state != null) {
                    Box(Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal)).padding(horizontal = Ds.space.space2, vertical = Ds.space.space1), contentAlignment = Alignment.CenterStart) { state() }
                    Rule(color = Ds.palette.line)
                } else {
                    Box(Modifier)
                    Box(Modifier)
                }
                Column(Modifier.verticalScroll(scroll).windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))) {
                    CompositionLocalProvider(LocalKeyboard provides keyboard) { content() }
                }
                Actions(secondary, main, scroll, insets)
            },
            // The viewport stops at the keyboard, so a focused field or a button scrolls into what is seen.
            Modifier.windowInsetsPadding(insets.union(keyboard).only(WindowInsetsSides.Bottom)).verticalScroll(rememberScrollState()),
        ) { (bar, said, rule, body, actions), constraints ->
            val across = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(bar.maxIntrinsicWidth(height), body.maxIntrinsicWidth(height))
            val wide = constraints.copy(minWidth = across, maxWidth = across, minHeight = 0, maxHeight = Constraints.Infinity)
            val reach = Reach(height, safe.getBottom(this), keys.getBottom(this))
            val barAt = bar.measure(wide)
            val ruleAt = rule.measure(wide)
            val saidAt = said.measure(if (state == null) wide else wide.copy(minHeight = (reach.top - barAt.height - ruleAt.height).coerceAtLeast(0)))
            val top = barAt.height + saidAt.height + ruleAt.height
            val actionsAt = actions.measure(wide)
            // Without actions nothing needs a thumb: the content reads down to the safe edge.
            val line = if (actionsAt.height == 0) reach.safe else reach.line
            val room = max(line - top - actionsAt.height, BODY_MIN.roundToPx())
            val bodyAt = body.measure(wide.copy(maxHeight = room))
            val end = reach.end(top + bodyAt.height + actionsAt.height)
            layout(across, max(reach.safe, end)) {
                barAt.place(0, 0)
                saidAt.place(0, barAt.height)
                ruleAt.place(0, barAt.height + saidAt.height)
                bodyAt.place(0, top)
                actionsAt.place(0, end - actionsAt.height)
            }
        }
    }
}

/** The keyboard a [Screen] was given, for the fields in it; outside one, the window's. */
internal val LocalKeyboard = staticCompositionLocalOf<WindowInsets?> { null }

/** Where a thumb reaches on a screen [height] high, in pixels: [inset] covers its foot, [keyboard] of it the keys. */
private class Reach(private val height: Int, inset: Int, private val keyboard: Int) {
    /** The end of what is read. */
    val top = height / SIXTHS

    /** The last pixel nothing covers. */
    val safe = height - max(inset, keyboard)

    /** The lowest the actions may end: the middle two thirds, or the keyboard's top. */
    val line = min(height - top, safe)

    /** The actions' end when [natural] is the content's: there, then down to the [line] as a keyboard opens. */
    fun end(natural: Int): Int {
        if (natural >= line) return natural
        val open = (keyboard.toFloat() / top).coerceIn(0f, 1f)
        return natural + ((line - natural) * open).roundToInt()
    }
}

/** The actions at the content's end, a hairline over them when the content runs on beneath it. */
@Composable
private fun Actions(secondary: (@Composable RowScope.() -> Unit)?, main: (@Composable () -> Unit)?, scroll: ScrollState, insets: WindowInsets) {
    val line = Ds.palette.line
    val hairline = Ds.theme.shape.hairline
    if (secondary == null && main == null) {
        Box(Modifier)
        return
    }
    Column(
        Modifier.drawBehind { if (scroll.maxValue in 1..<Int.MAX_VALUE) drawRect(line, size = Size(size.width, hairline.toPx())) }
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))
            .padding(start = Ds.space.space2, end = Ds.space.space2, top = Ds.space.space2, bottom = Ds.space.space1),
        verticalArrangement = Arrangement.spacedBy(Ds.space.space1),
    ) {
        if (secondary != null) {
            // Four squares wrap on a narrow phone or at a high density instead of squeezing.
            FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(Ds.space.space1), Arrangement.spacedBy(Ds.space.space1)) { secondary() }
        }
        if (main != null) Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { main() }
    }
}

private const val SIXTHS = 6
