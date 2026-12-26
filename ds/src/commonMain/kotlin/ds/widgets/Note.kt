package ds.widgets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import ds.theme.Ds

/** What went wrong, in the danger colour behind its square; a screen reader says it as it appears. */
@Composable
internal fun Note(error: String) {
    val style = Ds.type.micro.copy(color = Ds.palette.danger)
    Marked(Tone.DANGER, style, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) { BasicText(error, style = style) }
}

/**
 * A line of the small type's height, there before anything is in it, so one line of message moves
 * nothing; a longer one grows it. Not [kept], it is as high as what is in it.
 */
@Composable
internal fun KeptLine(modifier: Modifier = Modifier, kept: Boolean = true, content: @Composable () -> Unit) = Box(modifier) {
    if (kept) BasicText("", Unseen, style = Ds.type.micro)
    content()
}

/** A knob's kept line, where the fields inside it say their errors: two kept lines would be one gap too many. */
internal class NoteLine {
    val said = mutableStateMapOf<Int, String>()

    /** Where the line is drawn. */
    val spot = Spot()
    private var next = 0

    fun place(): Int = next++
}

internal val LocalNoteLine = compositionLocalOf<NoteLine?> { null }

/** The error of the knob around a control, which is the control's too. */
internal val LocalKnobError = compositionLocalOf<String?> { null }

/** What marks a control: its knob's error, or its [own]. */
@Composable
internal fun failure(own: String? = null): String? = LocalKnobError.current ?: own

internal fun Modifier.says(error: String?) = if (error == null) this else semantics { error(error) }

/** A control's edge: in the danger colour when it [failed], which a greyed one does not show. */
@Composable
internal fun controlEdge(failed: Boolean, enabled: Boolean = true) = when {
    !enabled -> Ds.palette.line
    failed -> Ds.palette.danger
    else -> Ds.palette.muted
}

/** Where something is placed, for a rectangle that reaches it. */
internal class Spot {
    var at: LayoutCoordinates? = null
}

internal fun Modifier.marks(spot: Spot) = onPlaced { spot.at = it }

/** A field's [error]: on the line of the knob around it, or on one of its own, at [spot]. */
@Composable
internal fun FieldNote(error: String?, spot: Spot) {
    val line = LocalNoteLine.current
    if (line == null) {
        KeptLine(Modifier.marks(spot)) { if (error != null) Note(error) }
        return
    }
    val place = remember(line) { line.place() }
    DisposableEffect(line, error) {
        if (error != null) line.said[place] = error
        onDispose { line.said.remove(place) }
    }
}

/** The knob's own [error], or its fields', on the one [line]. */
@Composable
internal fun KnobNote(line: NoteLine, error: String?) = KeptLine(Modifier.marks(line.spot)) {
    Column { (error?.let { listOf(it) } ?: line.said.entries.sortedBy { it.key }.map { it.value }.distinct()).forEach { Note(it) } }
}
