package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import ds.resources.Res
import ds.resources.ds_less
import ds.resources.ds_more
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.dsContext
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource

/**
 * The web's Input: one line inside a hairline box; [secret] hides it as typed; [onDone] is the
 * keyboard's Done. [error] draws the box in the danger colour and says what is wrong on a line kept
 * for it, the Knob's when there is one around: longer than a line, it pushes, so cut it short or put
 * the rest behind a [Hint]. [event] reports an edit once, when the field is left, and nothing of
 * the text.
 *
 * [value] may come from a store that answers late: what is typed stays, cursor and all, while the
 * answers to it arrive. Any other value shows at once, one the app made of the typed text too, and a
 * field that is left shows the value whatever was typed.
 */
@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    event: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    secret: Boolean = false,
    error: String? = null,
    onDone: (() -> Unit)? = null,
) = Field(value, onChange, event, modifier, placeholder, secret, error, onDone, Keyboard.PLAIN)

/** What a [Field] asks the phone's keyboard to be laid out for, and its [secret] kind, which learns no word of it. */
enum class Keyboard(internal val type: KeyboardType, internal val secret: KeyboardType = KeyboardType.Password) {
    PLAIN(KeyboardType.Text),
    EMAIL(KeyboardType.Email),
    URI(KeyboardType.Uri),
    NUMBER(KeyboardType.Number, KeyboardType.NumberPassword),
}

/**
 * The same [Field] on a [keyboard] of its own. An overload and not a default: after [onDone] it
 * would take the lambda behind the parentheses, which is [onDone]'s.
 */
@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    event: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    secret: Boolean = false,
    error: String? = null,
    onDone: (() -> Unit)? = null,
    keyboard: Keyboard,
) {
    val ink = Ds.palette
    val touches = remember { MutableInteractionSource() }
    val typed = rememberTyped(value)
    val edit = rememberEdit(event)
    val failure = failure(error)
    val note = remember { Spot() }
    val shown = if (secret) PasswordVisualTransformation() else VisualTransformation.None
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) {
        BasicTextField(
            typed.text,
            { edit.begin(); typed.type(it); onChange(it) },
            Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) { edit.end(); typed.leave() } }.says(failure).showsNote(touches, failure, note),
            textStyle = Ds.type.value,
            singleLine = true,
            interactionSource = touches,
            cursorBrush = SolidColor(ink.text),
            visualTransformation = shown,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = if (secret) false else null,
                keyboardType = if (secret) keyboard.secret else keyboard.type,
                imeAction = if (onDone != null) ImeAction.Done else ImeAction.Unspecified,
            ),
            keyboardActions = KeyboardActions(onDone = onDone?.let { done -> { done() } }),
        ) { text ->
            val typing by touches.collectIsFocusedAsState()
            Framed(typing, failure != null, Alignment.CenterStart) {
                if (typed.text.isEmpty()) Line(placeholder, ink.muted)
                // The text field scrolls a long value and cannot cut it: left alone, its place is taken by one that can.
                if (!typing && typed.text.isNotEmpty()) Line(shown.filter(AnnotatedString(typed.text)).text.text, ink.text, Modifier.clearAndSetSemantics {})
                Box(Modifier.alpha(if (typing) 1f else 0f), propagateMinConstraints = true) { text() }
            }
        }
        FieldNote(error, note)
    }
}

/** One line of a field, cut to it: a placeholder, or a value the field says aloud itself. */
@Composable
private fun Line(text: String, color: Color, modifier: Modifier = Modifier) =
    BasicText(text, modifier, Ds.type.value.copy(color = color), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)

/**
 * Brings the field into view with the note about its [failure], its own at [note] or its knob's:
 * Compose brings the field alone. Asked again as the error or the keyboard comes.
 */
@Composable
private fun Modifier.showsNote(touches: InteractionSource, failure: String?, note: Spot): Modifier {
    val typing by touches.collectIsFocusedAsState()
    val spot = LocalNoteLine.current?.spot ?: note
    val keys = LocalKeyboard.current ?: WindowInsets.ime
    val density = LocalDensity.current
    val view = remember { BringIntoViewRequester() }
    val field = remember { Spot() }
    LaunchedEffect(typing, failure, spot, keys, density) {
        if (!typing || failure == null) return@LaunchedEffect
        snapshotFlow { keys.getBottom(density) }.collectLatest {
            // The frame that draws the change, and the one after it, when what it covers is known.
            repeat(2) { withFrameNanos {} }
            val box = field.at?.takeIf { it.isAttached } ?: return@collectLatest
            val said = spot.at?.takeIf { it.isAttached } ?: return@collectLatest
            val below = box.localBoundingBoxOf(said, clipBounds = false).bottom
            view.bringIntoView(Rect(0f, 0f, box.size.width.toFloat(), maxOf(below, box.size.height.toFloat())))
        }
    }
    return marks(field).bringIntoViewRequester(view)
}

/**
 * A field's text against the app's value, which may lag behind it: [unanswered] is what was typed since
 * the value last caught up, and a value among it is an answer on its way, not a change.
 */
@Stable
private class Typed(private var value: String) {
    var text by mutableStateOf(value)
        private set
    private var unanswered by mutableStateOf(emptyList<String>())

    fun type(now: String) {
        text = now
        unanswered = unanswered + now
    }

    fun hear(now: String) {
        if (now == value) return
        value = now
        val answered = unanswered.indexOf(now)
        unanswered = if (answered < 0) emptyList() else unanswered.drop(answered + 1)
        if (answered < 0) text = now
    }

    fun leave() {
        unanswered = emptyList()
        text = value
    }
}

@Composable
private fun rememberTyped(value: String): Typed = remember { Typed(value) }.apply { hear(value) }

/** A field's edit from the first change to the field being left, reported as it ends. */
private class Edit(private val report: () -> Unit) {
    private var begun = false

    fun begin() {
        begun = true
    }

    fun end() {
        if (!begun) return
        begun = false
        report()
    }
}

@Composable
private fun rememberEdit(event: String): Edit {
    val track = dsContext().track
    val name by rememberUpdatedState(event)
    val edit = remember(track) { Edit { track(name, emptyMap()) } }
    // A tap on a button leaves the focus here on Android, so the screen may close on an edit still open.
    DisposableEffect(edit) { onDispose { edit.end() } }
    return edit
}

/**
 * A field's hairline box, inside the field: a tap anywhere in it lands in the text. While typed in,
 * its edge is the ink and twice as thick, inwards, so nothing moves; an error keeps its colour.
 */
@Composable
private fun Framed(typing: Boolean, failed: Boolean, align: Alignment, text: @Composable () -> Unit) {
    val edge = if (typing && !failed) Ds.palette.text else controlEdge(failed)
    Box(
        Modifier.fillMaxWidth().heightIn(min = HIGH).border(Ds.theme.shape.hairline * (if (typing) TYPING else 1), edge, Ds.corner).padding(if (LocalInRow.current) Ds.space.space1 else Ds.space.space2, if (LocalInRow.current) Dp.Hairline else Ds.space.space1),
        contentAlignment = align,
    ) { text() }
}

/**
 * The web's Textarea: many lines inside a hairline box, in the small type, so a table or template
 * reads whole; [value], [placeholder], [error] and [event] as the Field's.
 */
@Composable
fun Textarea(value: String, onChange: (String) -> Unit, event: String, modifier: Modifier = Modifier, error: String? = null, placeholder: String = "") {
    val touches = remember { MutableInteractionSource() }
    val typed = rememberTyped(value)
    val edit = rememberEdit(event)
    val failure = failure(error)
    val note = remember { Spot() }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) {
        BasicTextField(
            typed.text,
            { edit.begin(); typed.type(it); onChange(it) },
            Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) { edit.end(); typed.leave() } }.says(failure).showsNote(touches, failure, note),
            textStyle = Ds.type.micro.copy(color = Ds.palette.text),
            interactionSource = touches,
            cursorBrush = SolidColor(Ds.palette.text),
        ) { text ->
            val typing by touches.collectIsFocusedAsState()
            Framed(typing, failure != null, Alignment.TopStart) {
                if (typed.text.isEmpty()) BasicText(placeholder, style = Ds.type.micro)
                text()
            }
        }
        FieldNote(error, note)
    }
}

/**
 * A number in [range], one [step] per tap: the web's number Input, as phones lack its arrows. At an
 * end of the range the button that would pass it is off. [event] reports a step with its direction,
 * which ends the buttons' test tags too: `keep_up`, `keep_down`. [label] puts a unit to the number, in room
 * for both ends of the range.
 */
@Composable
fun Stepper(value: Int, range: IntRange, event: String, modifier: Modifier = Modifier, step: Int = 1, label: @Composable (Int) -> String = { "$it" }, onChange: (Int) -> Unit) {
    val hairline = Ds.theme.shape.hairline
    val track = dsContext().track
    val failure = failure()
    val edge = controlEdge(failure != null)
    val inRow = LocalInRow.current
    val move = { direction: String, to: Int ->
        track(event, mapOf(Tracked.DIRECTION to direction))
        onChange(to.coerceIn(range))
    }
    Row(
        (if (inRow) modifier.width(KNOB) else modifier).height(HIGH).says(failure).clip(Ds.corner).border(hairline, edge, Ds.corner),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepCell("-", stringResource(Res.string.ds_less), "${event}_${Tracked.DOWN}", value > range.first) { move(Tracked.DOWN, value - step) }
        Box(Modifier.width(hairline).fillMaxHeight().background(edge))
        // One width for every row's control, so the number has what the signs leave it.
        val room = if (inRow) Modifier.weight(1f) else Modifier.widthIn(min = STEPPER_VALUE).padding(horizontal = Ds.space.space1)
        // One stop for a screen reader, of a size no number changes.
        Box(room.semantics(mergeDescendants = true) {}, contentAlignment = Alignment.Center) {
            Steady(label(value), Ds.type.value, reserve = if (inRow) emptyList() else listOf(label(range.first), label(range.last)))
        }
        Box(Modifier.width(hairline).fillMaxHeight().background(edge))
        StepCell("+", stringResource(Res.string.ds_more), "${event}_${Tracked.UP}", value < range.last) { move(Tracked.UP, value + step) }
    }
}

@Composable
private fun StepCell(sign: String, name: String, tag: String, enabled: Boolean, onClick: () -> Unit) = Box(
    Modifier.size(HIGH).testTag(tag).clickable(enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = name },
    contentAlignment = Alignment.Center,
) { Steady(sign, Ds.type.value.copy(color = if (enabled) Ds.palette.text else Ds.palette.muted).chosen(enabled), Modifier.clearAndSetSemantics {}) }
