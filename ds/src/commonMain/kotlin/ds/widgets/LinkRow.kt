package ds.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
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
 * A row that opens a screen: its name, a [note] in one line under it, a [state] at the end, an arrow.
 * [event] is what a tap reports. [key] is what a search finds it by ([LocalFound]). A row that unfolds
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
    onOpen: () -> Unit,
) {
    val track = dsContext().track
    ArrowLine(
        title,
        note,
        state,
        modifier.found(key).clickable(role = Role.Button) {
            track(event, emptyMap())
            onOpen()
        },
    )
    RowRule()
}

/** The one line of a [LinkRow], a [Fold] and a [SearchHits]; the arrow turns down when [open]. */
@Composable
internal fun ArrowLine(title: String, note: Said?, state: Said?, modifier: Modifier, open: Boolean = false) = Row(
    modifier.fillMaxWidth().heightIn(min = CONTROL).padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(Ds.space.space2),
) {
    val quiet = Ds.type.value.copy(color = Ds.palette.muted)
    Column(Modifier.weight(1f)) {
        BasicText(title, style = Ds.type.value)
        when (note) {
            is Said.Words -> BasicText(note.text, style = Ds.type.micro)
            is Said.Tag -> AsWords { Merged(note) }
            null -> {}
        }
    }
    if (state != null) {
        Box(Modifier.atMostHalf()) {
            when (state) {
                is Said.Words -> BasicText(state.text, style = quiet.copy(textAlign = TextAlign.End))
                is Said.Tag -> Merged(state)
            }
        }
    }
    // One glyph turned, not two: no bundled face has the other.
    BasicText(ARROW, Modifier.clearAndSetSemantics {}.rotate(if (open) DOWN else 0f), style = quiet)
}

/** The tag as words of the row's: alone it is a stop of its own to a screen reader, apart from the name. */
@Composable
private fun Merged(said: Said.Tag) = Box(Modifier.clearAndSetSemantics { text = AnnotatedString(said.text) }) {
    StateTag(said.text, tone = said.tone, reserve = said.reserve)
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

private const val ARROW = "›"
private const val DOWN = 90f
