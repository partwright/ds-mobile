package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import ds.theme.Ds
import ds.theme.DsWindow
import ds.theme.Tracked
import ds.theme.dsContext
import kotlin.math.min

/**
 * The web's Select, the one control for a closed set: options side by side as cells, or a dropdown
 * when they do not fit the width it is given, whatever their number. Given a fixed width
 * (`fillMaxWidth`), the cells share it evenly; otherwise each is as wide as its words. The choice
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
                    Dropdown(options, labels, selected, enabled, tag, pick)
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
private data class OptionWidths(private val cells: List<Int>, private val between: Int, private val dropdown: Int, private val height: Int) : MeasurePolicy {
    private val even = (cells.maxOrNull() ?: 0) * cells.size + between

    fun cellsFit(given: Constraints) = !given.hasBoundedWidth || (if (given.hasFixedWidth) even else cells.sum() + between) <= given.maxWidth

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val control = measurables.single().measure(constraints)
        return layout(control.width, control.height) { control.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = height

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = height

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = min(even, dropdown)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = even
}

@Composable
private fun optionWidths(labels: List<String>): OptionWidths {
    val measurer = rememberTextMeasurer()
    val style = Ds.type.value.chosen(true)
    val space = Ds.space
    val hairline = Ds.theme.shape.hairline
    return with(LocalDensity.current) {
        val padding = space.space2.roundToPx() * 2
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
            if (i > 0) Box(Modifier.width(hairline).height(CONTROL).background(edge))
            val on = o == selected
            Box(
                (if (even) Modifier.weight(1f) else Modifier).height(CONTROL).widthIn(min = CONTROL).testTag(tag(o))
                    .selectable(on, enabled, Role.RadioButton) { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                Steady(labels[i], Ds.type.value.copy(color = ink).chosen(on), Modifier.padding(horizontal = Ds.space.space2))
                // Clear of the control's own edge and corners, which would cut it.
                ChosenBar(on, Modifier.padding(horizontal = Ds.theme.shape.radius).padding(bottom = hairline), ink)
            }
        }
    }
}

/** The selected option in a hairline box; a tap opens every option under it, over it where only that fits. */
@Composable
private fun <T> Dropdown(options: List<T>, labels: List<String>, selected: T?, enabled: Boolean, tag: (T) -> String, onPick: (Int) -> Unit) {
    val ink = Ds.palette
    val failure = failure()
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    Row(
        Modifier.fillMaxWidth().height(CONTROL).onSizeChanged { width = it.width }.says(failure).clip(Ds.corner)
            .clickable(enabled, role = Role.DropdownList) { open = true }
            .border(Ds.theme.shape.hairline, controlEdge(failure != null, enabled), Ds.corner).padding(horizontal = Ds.space.space2),
        horizontalArrangement = Arrangement.spacedBy(Ds.space.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // By position, not by null: a null option such as "ask each time" is a choice too.
        val shown = labels.getOrNull(options.indexOf(selected)).orEmpty()
        BasicText(shown, Modifier.weight(1f), style = Ds.type.value.copy(color = if (enabled) ink.text else ink.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        BasicText(ARROW, Modifier.clearAndSetSemantics {}, style = Ds.type.value.copy(color = ink.muted))
    }
    if (open) Menu(options, labels, selected, width, tag, { open = false }, onPick)
}

/**
 * A setting that is one of a few [options], as a row: its [title], the [description] under it, the
 * picked one's label at the end; a tap opens every option under the row. A choice that needs nothing
 * else beside it is this, not a [Fold], which hides one control behind a second tap. [event] reports
 * a pick with its index and not the opening; [key] is what a search finds it by ([LocalFound]).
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
    key: String = title,
    tag: (T) -> String = { it.toString() },
    onPick: (T) -> Unit,
) {
    val labels = options.map { label(it) }
    val track = dsContext().track
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    Box(modifier.found(key).onSizeChanged { width = it.width }) {
        ArrowLine(
            title,
            description?.let { Said.Words(it) },
            Said.Words(labels.getOrNull(options.indexOf(selected)).orEmpty()),
            Modifier.rowClick(Role.DropdownList) { open = true },
            open = open,
        )
        if (open) {
            Menu(options, labels, selected, width, tag, { open = false }) { i ->
                track(event, mapOf(Tracked.INDEX to i.toString()))
                onPick(options[i])
            }
        }
    }
    RowRule()
}

/** Every option in a box [width] pixels wide, under what holds it, over it where only that fits. */
@Composable
private fun <T> Menu(options: List<T>, labels: List<String>, selected: T?, width: Int, tag: (T) -> String, onClose: () -> Unit, onPick: (Int) -> Unit) {
    val ink = Ds.palette
    val density = LocalDensity.current
    // Clear of the box, or the first option reads as its value; the two edges share a hairline.
    val edge = with(density) { Ds.theme.shape.hairline.roundToPx() }
    Popup(remember(edge) { Beside(above = false, gap = -edge, margin = 0) }, onClose, PopupProperties(focusable = true)) {
        DsWindow {
            Box(
                Modifier.width(with(density) { width.toDp() }).heightIn(max = DROPDOWN_MAX).clip(Ds.corner)
                    .background(ink.surface, Ds.corner).border(Ds.theme.shape.hairline, ink.muted, Ds.corner)
                    .verticalScroll(rememberScrollState()),
            ) {
                Choices(options, labels, selected, tag) {
                    onClose()
                    onPick(it)
                }
            }
        }
    }
}

/** One choice per line, a long one wrapping. */
@Composable
private fun <T> Choices(options: List<T>, labels: List<String>, selected: T?, tag: (T) -> String, onPick: (Int) -> Unit) =
    Column(Modifier.selectableGroup()) {
        options.forEachIndexed { i, o ->
            if (i > 0) Rule(color = Ds.palette.line)
            val on = o == selected
            Box(
                Modifier.fillMaxWidth().heightIn(min = CONTROL).testTag(tag(o)).rowSelect(on) { onPick(i) },
                contentAlignment = Alignment.CenterStart,
            ) {
                Steady(
                    labels[i],
                    Ds.type.value.chosen(on),
                    Modifier.padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
                    maxLines = Int.MAX_VALUE,
                    align = Alignment.CenterStart,
                )
                ChosenBar(on, Modifier.padding(horizontal = Ds.theme.shape.radius))
            }
        }
    }

private const val ARROW = "▾"
