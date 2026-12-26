package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import ds.theme.Ds
import ds.theme.DsWindow
import ds.theme.Tracked
import ds.theme.dsContext
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The web's Select, the one control for a closed set: up to [CELLS_MAX] options side by side as cells, or
 * a dropdown for more, and for those that do not fit the width it is given. Given a fixed width
 * (`fillMaxWidth`), the control fills it, its cells even; otherwise it is as wide as its words. The choice
 * is bold with a bar along its foot, the ink fill being an action's; not [enabled], it still shows
 * which. [tag] is each option's test tag, as the Tabs'. [event] reports a pick with the option's
 * index, and not the opening of a dropdown.
 */
@Composable
fun <T> Select(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    event: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tag: (T) -> String = { it.toString() },
    onPick: (T) -> Unit,
) {
    val labels = options.map { label(it) }
    val track = dsContext().track
    val pick = { i: Int ->
        track(event, mapOf(Tracked.INDEX to i.toString()))
        onPick(options[i])
    }
    val widths = optionWidths(labels)
    // Which of the two fits is known only as it is measured, and a subcomposition answers no parent's
    // `IntrinsicSize`: the widths do.
    Layout(
        {
            BoxWithConstraints {
                if (widths.cellsFit(constraints)) {
                    Cells(options, labels, selected, even = constraints.hasFixedWidth, enabled, tag, pick)
                } else {
                    val wide = if (constraints.hasFixedWidth) Modifier.fillMaxWidth() else Modifier.width(with(LocalDensity.current) { widths.dropdown.toDp() })
                    Dropdown(options, labels, selected, enabled, wide, tag, pick)
                }
            }
        },
        modifier,
        widths,
    )
}

/**
 * What a Select's options need, in pixels: [cells] each as wide as its word, bold and padded,
 * [between] for the hairlines, and [dropdown] for the longest beside the arrow.
 */
private data class OptionWidths(private val cells: List<Int>, private val between: Int, val dropdown: Int, private val height: Int) : MeasurePolicy {
    private val even = (cells.maxOrNull() ?: 0) * cells.size + between

    private val few = cells.size <= CELLS_MAX

    /** Even cells in the one width a row's control has. */
    fun inRow(knob: Int) = few && even <= knob

    fun cellsFit(given: Constraints) = few && fits(given)

    private fun fits(given: Constraints) = !given.hasBoundedWidth || (if (given.hasFixedWidth) even else cells.sum() + between) <= given.maxWidth

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val control = measurables.single().measure(constraints)
        return layout(control.width, control.height) { control.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = height

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = height

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = if (few) min(even, dropdown) else dropdown

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = if (few) even else dropdown
}

@Composable
private fun optionWidths(labels: List<String>, side: Dp = Ds.space.space2): OptionWidths {
    val measurer = rememberTextMeasurer()
    val style = Ds.type.value.chosen(true)
    val space = Ds.space
    val hairline = Ds.theme.shape.hairline
    return with(LocalDensity.current) {
        val padding = side.roundToPx() * 2
        val words = labels.map { measurer.measure(it, style, maxLines = 1).size.width }
        val arrow = measurer.measure(ARROW, style, maxLines = 1).size.width + space.space1.roundToPx()
        OptionWidths(
            // A pixel over, as a share of the width rounds down.
            cells = words.map { (it + padding + 1).coerceAtLeast(CONTROL.roundToPx()) },
            between = hairline.roundToPx() * (labels.size - 1),
            dropdown = (words.maxOrNull() ?: 0) + arrow + padding + 1,
            height = CONTROL.roundToPx(),
        )
    }
}

/** Hairline-divided cells, sharing the width when [even]. */
@Composable
private fun <T> Cells(options: List<T>, labels: List<String>, selected: T?, even: Boolean, enabled: Boolean, tag: (T) -> String, onPick: (Int) -> Unit) {
    val failure = failure()
    val edge = controlEdge(failure != null, enabled)
    val ink = if (enabled) Ds.palette.text else Ds.palette.muted
    val hairline = Ds.theme.shape.hairline
    Row(Modifier.says(failure).clip(Ds.corner).border(hairline, edge, Ds.corner).selectableGroup()) {
        options.forEachIndexed { i, o ->
            if (i > 0) Box(Modifier.width(hairline).height(HIGH).background(edge))
            val on = o == selected
            Box(
                (if (even) Modifier.weight(1f) else Modifier).height(HIGH).widthIn(min = CONTROL).testTag(tag(o))
                    .selectable(on, enabled, Role.RadioButton) { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                Steady(labels[i], Ds.type.value.copy(color = ink).chosen(on), Modifier.padding(horizontal = if (LocalInRow.current) Ds.space.space1 / 2 else Ds.space.space2))
                // Clear of the control's own edge and corners, which would cut it.
                ChosenBar(on, Modifier.padding(horizontal = Ds.theme.shape.radius).padding(bottom = hairline), ink)
            }
        }
    }
}

/** The selected option in a [Shut] box; a tap opens every option under it, over it where only that fits. */
@Composable
private fun <T> Dropdown(options: List<T>, labels: List<String>, selected: T?, enabled: Boolean, wide: Modifier, tag: (T) -> String, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    // By position, not by null: a null option such as "ask each time" is a choice too.
    val shown = labels.getOrNull(options.indexOf(selected)).orEmpty()
    Shut(shown, enabled, wide.onSizeChanged { width = it.width }.clip(Ds.corner).clickable(enabled, role = Role.DropdownList) { open = true })
    if (open) {
        val at = options.indexOf(selected)
        Menu(options.size, at, least = width, atEnd = false, { open = false }) { i ->
            Choice(labels[i], i == at, Modifier.testTag(tag(options[i]))) {
                open = false
                onPick(i)
            }
        }
    }
}

/** A dropdown at rest: an edge and a ground of its own say that it opens, and what it holds is in ink. */
@Composable
private fun Shut(shown: String, enabled: Boolean, modifier: Modifier) {
    val ink = Ds.palette
    val failure = failure()
    Row(
        modifier.height(HIGH).says(failure).background(if (enabled) ink.raised else Color.Transparent, Ds.corner)
            .border(Ds.theme.shape.hairline, controlEdge(failure != null, enabled), Ds.corner)
            .padding(horizontal = if (LocalInRow.current) Ds.space.space1 else Ds.space.space2),
        horizontalArrangement = Arrangement.spacedBy(Ds.space.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(shown, Modifier.weight(1f), style = Ds.type.value.copy(color = if (enabled) ink.text else ink.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        BasicText(ARROW, Modifier.clearAndSetSemantics {}, style = Ds.type.value.copy(color = if (enabled) ink.text else ink.muted))
    }
}

/**
 * A setting that is one of a few [options], as a row changed where it stands: its [title], the
 * [description] or the [error] under it, two lines at most, and what they leave out in the [hint].
 * Up to [CELLS_MAX] options stand as cells at the row's end where they fit the one width a row's control
 * has; more, or longer, are a dropdown as wide, and a tap anywhere on the row opens it. A [Fold] is for a
 * setting with more to it than a choice. [footer] stands under an open menu's options, a [MenuAction] on
 * the list itself, and makes it a menu whatever the options' number. [event] reports a pick with its
 * index and not the opening; [key] is what a search finds it by ([LocalFound]).
 */
@Composable
fun <T> SelectRow(
    title: String,
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    event: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    error: String? = null,
    hint: (@Composable () -> Unit)? = null,
    key: String = title,
    tag: (T) -> String = { it.toString() },
    footer: (@Composable () -> Unit)? = null,
    onPick: (T) -> Unit,
) {
    val labels = options.map { label(it) }
    val knob = with(LocalDensity.current) { KNOB.roundToPx() }
    if (footer == null && optionWidths(labels, Ds.space.space1 / 2).inRow(knob)) {
        ControlLine(title, description, error, hint, modifier.found(key)) {
            val track = dsContext().track
            Box(Modifier.width(KNOB)) {
                Cells(options, labels, selected, even = true, enabled = true, tag) { i ->
                    track(event, mapOf(Tracked.INDEX to i.toString()))
                    onPick(options[i])
                }
            }
        }
    } else {
        val track = dsContext().track
        val at = options.indexOf(selected)
        MenuRow(title, labels.getOrNull(at).orEmpty(), options.size, at, modifier.found(key), description, error, hint, footer) { i, close ->
            Choice(labels[i], i == at, Modifier.testTag(tag(options[i]))) {
                close()
                track(event, mapOf(Tracked.INDEX to i.toString()))
                onPick(options[i])
            }
        }
    }
}

/**
 * A setting that is any of a few [options], as a [SelectRow]'s dropdown that ticks: it stays open while
 * they are picked, and shut it names the [selected]. [event] reports each tick with its index and state.
 */
@Composable
fun <T> ManyRow(
    title: String,
    options: List<T>,
    selected: Collection<T>,
    label: @Composable (T) -> String,
    event: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    error: String? = null,
    hint: (@Composable () -> Unit)? = null,
    key: String = title,
    tag: (T) -> String = { it.toString() },
    onToggle: (T) -> Unit,
) {
    val labels = options.map { label(it) }
    val track = dsContext().track
    val shown = labels.filterIndexed { i, _ -> options[i] in selected }.joinToString()
    MenuRow(title, shown, options.size, 0, modifier.found(key), description, error, hint, footer = null) { i, _ ->
        val on = options[i] in selected
        val tick = Modifier.rowToggle(on, enabled = true) {
            track(event, mapOf(Tracked.INDEX to i.toString(), Tracked.CHECKED to it.toString()))
            onToggle(options[i])
        }
        Item(Modifier.testTag(tag(options[i])).then(tick)) {
            BasicText(labels[i], Modifier.weight(1f), style = Ds.type.value)
            Check(on)
        }
    }
}

/** A row whose control is a dropdown: [shown] shut, [count] lines of [item] open, each told how to shut it. */
@Composable
private fun MenuRow(
    title: String,
    shown: String,
    count: Int,
    first: Int,
    modifier: Modifier,
    description: String?,
    error: String?,
    hint: (@Composable () -> Unit)?,
    footer: (@Composable () -> Unit)?,
    item: @Composable (Int, () -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val wide = with(LocalDensity.current) { KNOB.roundToPx() }
    ControlLine(title, description, error, hint, modifier.rowClick(Role.DropdownList) { open = true }) {
        Box(Modifier.width(KNOB)) {
            Shut(shown, enabled = true, Modifier.fillMaxWidth())
            if (open) Menu(count, first, wide, atEnd = true, { open = false }, footer) { i -> item(i) { open = false } }
        }
    }
}

/** What acts on a [SelectRow]'s list itself, as its menu's last line; [busy], it sweeps and takes no tap. */
@Composable
fun MenuAction(text: String, event: String, modifier: Modifier = Modifier, busy: Boolean = false, onClick: () -> Unit) {
    val track = dsContext().track
    val tap = modifier.rowClick(Role.Button, enabled = !busy) {
        track(event, emptyMap())
        onClick()
    }
    Box {
        Item(tap) {
            BasicText(text, style = Ds.type.value.copy(color = if (busy) Ds.palette.muted else Ds.palette.text, textDecoration = TextDecoration.Underline))
        }
        if (busy) Busy(Ds.palette.text)
    }
}

/**
 * [count] lines of [item] in a box as wide as the longest and at least [least] pixels, inside the
 * window's margins: under what holds it, over it where only that fits, a row's in line with its end. It
 * opens at [first]. More than [CELLS_MAX] show [ROWS_SHOWN] of them and scroll: the half says there is more.
 */
@Composable
private fun Menu(
    count: Int,
    first: Int,
    least: Int,
    atEnd: Boolean,
    onClose: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    item: @Composable (Int) -> Unit,
) {
    val ink = Ds.palette
    val density = LocalDensity.current
    // Clear of the box, or the first option reads as its value; the two edges share a hairline.
    val edge = with(density) { Ds.theme.shape.hairline.roundToPx() }
    val margin = with(density) { Ds.space.space2.roundToPx() }
    val most = with(density) { (LocalWindowInfo.current.containerSize.width - 2 * margin).coerceAtLeast(0).toDp() }
    val shown = if (count > CELLS_MAX) ROWS_SHOWN / count else 1f
    val pitch = with(density) { CONTROL.toPx() }
    val scroll = rememberScrollState(((first - (ROWS_SHOWN - 1) / 2) * pitch).roundToInt().coerceAtLeast(0))
    Popup(remember(edge, margin, atEnd) { Beside(above = false, gap = -edge, margin, atEnd) }, onClose, PopupProperties(focusable = true)) {
        DsWindow {
            CompositionLocalProvider(LocalInRow provides false) {
                Column(
                    Modifier.widthIn(with(density) { least.toDp() }.coerceAtMost(most), most).width(IntrinsicSize.Max).clip(Ds.corner)
                        .background(ink.surface, Ds.corner).border(Ds.theme.shape.hairline, ink.muted, Ds.corner),
                ) {
                    Column(Modifier.heightIn(max = DROPDOWN_MAX).part(shown).verticalScroll(scroll).selectableGroup()) { repeat(count) { item(it) } }
                    if (footer != null) {
                        Rule(color = ink.line)
                        footer()
                    }
                }
            }
        }
    }
}

/** Only [share] of the height it asks for: by the rows as they are, a wrapped one included. */
private fun Modifier.part(share: Float) = layout { measurable, constraints ->
    val high = (measurable.maxIntrinsicHeight(constraints.maxWidth) * share).roundToInt()
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = min(high, constraints.maxHeight)))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** One line of a menu, its words wrapping. */
@Composable
private fun Item(modifier: Modifier, content: @Composable RowScope.() -> Unit) = Row(
    modifier.fillMaxWidth().heightIn(min = CONTROL).padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
    horizontalArrangement = Arrangement.spacedBy(Ds.space.space2),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
)

/** One option of a menu, the picked one bold on a ground of its own: no line between them, no bar. */
@Composable
private fun Choice(label: String, on: Boolean, modifier: Modifier, onPick: () -> Unit) =
    Item((if (on) Modifier.background(Ds.palette.raised) else Modifier).then(modifier).rowSelect(on, onPick)) {
        Steady(label, Ds.type.value.chosen(on), maxLines = Int.MAX_VALUE, align = Alignment.CenterStart)
    }

/** Options side by side; more are a dropdown. */
internal const val CELLS_MAX = 3
private const val ROWS_SHOWN = 3.5f
private const val ARROW = "▾"
