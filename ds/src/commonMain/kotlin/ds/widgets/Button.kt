package ds.widgets

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.dsContext

/** What a button is for, said by its colour and never by its size: the roles of the web's `Tag`. */
enum class ButtonKind {
    /** What the screen is for, in an ink fill: one on a screen, or none. */
    PRIMARY,

    /** Any other action, on a raised tone. */
    SECONDARY,

    /** It destroys something: the danger colour, edge and words. */
    DANGER,
}

/**
 * A button of [kind]. Disabled, it says [whyDisabled], what it waits for: in a toast to a tap, and
 * as its state to a screen reader, which cannot press it. [busy] wins over [enabled]: the action is
 * running, so the button keeps its colours, takes no tap and sweeps along its foot. [reserve] lists
 * the other words it may say ("Installing", "Undo"): its box fits the longest, so a change of [text]
 * moves nothing. [event] is what a tap reports, a disabled one that says why included. It is as
 * tall as an [IconButton]'s square, [SIDE], and may be wider; in a [TopBar], bare.
 */
@Composable
fun Button(
    text: String,
    event: String,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.SECONDARY,
    enabled: Boolean = true,
    busy: Boolean = false,
    reserve: List<String> = emptyList(),
    whyDisabled: String? = null,
    onClick: () -> Unit,
) {
    val saying = remember(enabled) { Saying() }
    val look = buttonLook(kind, enabled, busy)
    val tap = buttonTap(event, enabled, busy, whyDisabled, saying, onClick)
    // Outside the press, which turns the fill and its own edge to the sheet: held, the box keeps this one.
    val kept = if (kind == ButtonKind.PRIMARY && !look.off && !look.bare) Modifier.border(Ds.theme.shape.hairline, Ds.palette.text, Ds.corner) else Modifier
    val source = remember { MutableInteractionSource() }
    val inRow = LocalInRow.current && !look.bare
    val tapped = modifier.height(if (inRow) KNOB_HIGH else SIDE).widthIn(min = if (inRow) KNOB else SIDE).then(kept)
        .clickable(source, indication = null, enabled = tap != null, role = Role.Button) { tap?.invoke() }
        .buttonState(look.off, busy, whyDisabled)
        .clip(Ds.corner).indication(source, LocalIndication.current)
    val corner = Ds.corner
    Box(look.box(tapped) { background(it, corner) }, contentAlignment = Alignment.Center) {
        Steady(text, Ds.type.value.copy(color = look.words).chosen(enabled || busy), Modifier.padding(horizontal = Ds.space.space2), reserve)
        if (busy) Busy(look.words)
        Toast(saying)
    }
}

/** How a [Button] and an [IconButton] of one kind and state look. */
internal class ButtonLook(val words: Color, private val fill: Color, private val edge: Color, val off: Boolean, val bare: Boolean) {
    /** The box: [ground] draws the fill it is given, under the edge. */
    @Composable
    fun box(modifier: Modifier, ground: Modifier.(Color) -> Modifier): Modifier =
        modifier.ground(fill).border(Ds.theme.shape.hairline, edge, Ds.corner)
}

@Composable
internal fun buttonLook(kind: ButtonKind, enabled: Boolean, busy: Boolean, bare: Boolean = LocalInBar.current, own: Color = Color.Unspecified): ButtonLook {
    val ink = Ds.palette
    val off = !enabled && !busy
    // A bar's buttons are bare: the word or icon on the bar's ground, the press alone shows the box.
    val words = when {
        off -> ink.muted
        own.isSpecified -> own
        kind == ButtonKind.PRIMARY && !bare -> ink.bg
        kind == ButtonKind.DANGER -> ink.danger
        else -> ink.text
    }
    val fill = when {
        off || bare || kind == ButtonKind.DANGER -> Color.Transparent
        kind == ButtonKind.PRIMARY -> ink.text
        else -> ink.raised
    }
    // Off is the one edge under 3:1: nothing there to press, and the muted words still read.
    val edge = when {
        bare -> Color.Transparent
        off -> ink.line
        kind == ButtonKind.PRIMARY -> ink.text
        kind == ButtonKind.DANGER -> ink.danger
        else -> ink.muted
    }
    return ButtonLook(words, fill, edge, off, bare)
}

/** What a tap does: reports, then acts, or says why the button is off; null where it does nothing. */
@Composable
internal fun buttonTap(event: String, enabled: Boolean, busy: Boolean, whyDisabled: String?, saying: Saying, onClick: () -> Unit): (() -> Unit)? {
    val track = dsContext().track
    if (busy || (!enabled && whyDisabled == null)) return null
    return {
        track(event, mapOf(Tracked.ENABLED to enabled.toString()))
        saying.stop()
        if (enabled) onClick() else whyDisabled?.let { saying.say(it) }
    }
}

/** Off, and why, or busy, said to a screen reader. */
internal fun Modifier.buttonState(off: Boolean, busy: Boolean, whyDisabled: String?) = semantics {
    if (off || busy) disabled()
    // Not a custom action: Android runs none on a disabled node.
    if (off) whyDisabled?.let { stateDescription = it }
    if (busy) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
}

/** The sweep along the button's foot, as wide as the words made it and no wider. */
@Composable
internal fun BoxScope.Busy(color: Color) = Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomCenter) {
    Sweep(Modifier.padding(start = SWEEP_INSET, end = SWEEP_INSET, bottom = SWEEP_INSET), color, Color.Transparent)
}

/**
 * An action's place once it needs doing no more: an ok [Tag] in a box sized like the button,
 * [reserve] and a row's one width included, so the button's words there keep its box.
 */
@Composable
fun Settled(text: String, modifier: Modifier = Modifier, reserve: List<String> = emptyList()) {
    val inRow = LocalInRow.current
    Box(modifier.height(if (inRow) KNOB_HIGH else SIDE).widthIn(min = if (inRow) KNOB else SIDE), contentAlignment = Alignment.Center) {
        Room(reserve + text, Ds.type.value, Modifier.padding(horizontal = Ds.space.space2))
        TagWord(text, Tone.OK, Modifier, emptyList(), maxLines = 1)
    }
}
