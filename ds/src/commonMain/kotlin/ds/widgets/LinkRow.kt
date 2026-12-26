package ds.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import ds.theme.Ds
import ds.theme.dsContext
import ds.widgets.Tag as StateTag

/** What a [LinkRow] or a [Fold] says beside its name. */
@Immutable
sealed interface Said {
    /** Plain words: a caption, or a value with its unit. */
    data class Words(val text: String) : Said

    /** A state as the [Tag][ds.widgets.Tag] draws it; [reserve] lists the other words it may say, so none moves its square. */
    data class Tag(val text: String, val tone: Tone? = null, val reserve: List<String> = emptyList()) : Said
}

/**
 * A row that opens a screen: its name, a [note] under it, cut at [noteLines], a [state] at the end, an arrow.
 * [hint] is a [Hint] with what the note leaves out, the last word of the note, or of the name without one.
 * [before] and [after] are small marks beside the name, as a logo: said with the row where they have a
 * `contentDescription`, and not at all without. [event] is what a tap reports. [key] is what a search finds it by ([LocalFound]). A row that unfolds
 * in place is a [Fold].
 */
@Composable
fun LinkRow(
    title: String,
    event: String,
    modifier: Modifier = Modifier,
    note: Said? = null,
    state: Said? = null,
    key: String = title,
    noteLines: Int = NOTE_LINES,
    hint: (@Composable () -> Unit)? = null,
    before: (@Composable () -> Unit)? = null,
    after: (@Composable () -> Unit)? = null,
    onOpen: () -> Unit,
) {
    val track = dsContext().track
    ArrowLine(
        title,
        note,
        state,
        modifier.found(key).rowClick(Role.Button) {
            track(event, emptyMap())
            onOpen()
        },
        noteLines = noteLines,
        hint = hint,
        before = before,
        after = after,
    )
}

/** The one line of a [LinkRow], a [Fold], a [SelectRow] and a [SearchHits]; [arrow] turns down when [open]. */
@Composable
internal fun ArrowLine(
    title: String,
    note: Said?,
    state: Said?,
    modifier: Modifier,
    open: Boolean = false,
    noteLines: Int = NOTE_LINES,
    hint: (@Composable () -> Unit)? = null,
    before: (@Composable () -> Unit)? = null,
    after: (@Composable () -> Unit)? = null,
    arrow: String = ARROW,
) = Line(hint, modifier) {
    val quiet = Ds.type.value.copy(color = Ds.palette.muted)
    Named(title, Ds.type.value, note, noteLines, hint, before, after)
    if (state != null) {
        Box(Modifier.atMostHalf()) {
            when (state) {
                is Said.Words -> BasicText(state.text, style = quiet.copy(textAlign = TextAlign.End))
                is Said.Tag -> Merged(state)
            }
        }
    }
    // One glyph turned, not two: no bundled face has the other.
    BasicText(arrow, Modifier.clearAndSetSemantics {}.rotate(if (open && arrow == ARROW) DOWN else 0f), style = quiet)
}

/** One row of a list, at least [ROW] high, and under it what its [hint] says once asked. */
@Composable
private fun Line(hint: (@Composable () -> Unit)?, modifier: Modifier, content: @Composable RowScope.() -> Unit) = Telling(hint, Ds.space.space2) {
    Row(
        modifier.fillMaxWidth().heightIn(min = ROW).padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Ds.space.space2),
        content = content,
    )
}

/** A row's [title] between its marks and the [note] under it, the [hint] ending the note, or the name without one. */
@Composable
private fun RowScope.Named(
    title: String,
    style: TextStyle,
    note: Said?,
    noteLines: Int,
    hint: (@Composable () -> Unit)?,
    before: (@Composable () -> Unit)? = null,
    after: (@Composable () -> Unit)? = null,
) = Column(Modifier.weight(1f)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Ds.space.space1)) {
        before?.invoke()
        Hinted(AnnotatedString(title), style, hint.takeIf { note !is Said.Words }, Modifier.weight(1f, fill = false))
        after?.invoke()
    }
    when (note) {
        is Said.Words -> Hinted(AnnotatedString(note.text), Ds.type.micro, hint, maxLines = noteLines)
        is Said.Tag -> AsWords { Merged(note, noteLines) }
        null -> {}
    }
}

/** A setting changed where it stands: its name, what it says and its [control], in one row. An [error] stands in the description's place, whole. */
@Composable
internal fun ControlLine(
    title: String,
    description: String?,
    error: String?,
    hint: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    control: @Composable () -> Unit,
) = Line(hint, modifier) {
    val ink = if (enabled) Ds.palette.text else Ds.palette.muted
    Named(title, Ds.type.value.copy(color = ink), rowNote(description, error), rowNoteLines(error), hint)
    CompositionLocalProvider(LocalKnobError provides error, LocalInRow provides true, content = control)
}

internal fun rowNote(description: String?, error: String?): Said? = error?.let { Said.Tag(it, Tone.DANGER) } ?: description?.let { Said.Words(it) }

internal fun rowNoteLines(error: String?) = if (error == null) NOTE_LINES else Int.MAX_VALUE

/** The tag as words of the row's: alone it is a stop of its own to a screen reader, apart from the name. */
@Composable
private fun Merged(said: Said.Tag, lines: Int = Int.MAX_VALUE) = Box(Modifier.clearAndSetSemantics { text = AnnotatedString(said.text) }) {
    TagWord(said.text, said.tone, Modifier, said.reserve, lines)
}

/** A [tag] in the height its lines would have as plain words, so a note that turns into one moves nothing. */
@Composable
private fun AsWords(tag: @Composable () -> Unit) = Layout({
    tag()
    BasicText("", Modifier.clearAndSetSemantics {}, style = Ds.type.micro)
    Box(Modifier.clearAndSetSemantics {}) { StateTag("") }
}) { (tag, words, empty), constraints ->
    val drawn = tag.measure(constraints)
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val spare = empty.measure(loose).height - words.measure(loose).height
    layout(drawn.width, drawn.height - spare) { drawn.place(0, -spare / 2) }
}

/** The name keeps the other half, however long the state. */
private fun Modifier.atMostHalf() = layout { measurable, constraints ->
    val half = if (constraints.hasBoundedWidth) constraints.copy(maxWidth = constraints.maxWidth / 2) else constraints
    val placeable = measurable.measure(half)
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** A description's lines: what needs more goes behind the row's [Hint]. */
internal const val NOTE_LINES = 2
private const val ARROW = "›"
private const val DOWN = 90f
