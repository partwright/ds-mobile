package ds.widgets

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
    // Outside the press, which turns the fill and its own edge to the sheet: held, the box keeps this one.
    val bar = LocalInBar.current
    val kept = if (kind == ButtonKind.PRIMARY && (enabled || busy) && !bar) Modifier.border(Ds.theme.shape.hairline, Ds.palette.text, Ds.corner) else Modifier
    Pressed(event, modifier.height(SIDE).widthIn(min = SIDE).then(kept), kind, enabled, busy, whyDisabled, saying, onClick = onClick) { ink ->
        Steady(text, Ds.type.value.copy(color = ink).chosen(enabled || busy), Modifier.padding(horizontal = Ds.space.space2), reserve)
    }
}

/**
 * The box of a [Button] and an [IconButton]: role, state and press in one place. [name] is what a
 * screen reader says where the words are not the label; [content] draws in the colour it is given.
 * With a [foot] the box is a square, the foot stands under it, and both are one place to tap.
 */
@Composable
internal fun Pressed(
    event: String,
    modifier: Modifier,
    kind: ButtonKind,
    enabled: Boolean,
    busy: Boolean,
    whyDisabled: String?,
    saying: Saying,
    name: String? = null,
    foot: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    content: @Composable BoxScope.(Color) -> Unit,
) {
    val ink = Ds.palette
    val track = dsContext().track
    val off = !enabled && !busy
    // A bar's buttons are bare: the word or icon on the bar's ground, the press alone shows the box.
    val bare = LocalInBar.current
    val words = when {
        off -> ink.muted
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
    val source = remember { MutableInteractionSource() }
    val tapped = Modifier
        .clickable(source, indication = null, enabled = !busy && (enabled || whyDisabled != null), role = Role.Button) {
            track(event, mapOf(Tracked.ENABLED to enabled.toString()))
            if (enabled) {
                saying.stop()
                onClick()
            } else {
                whyDisabled?.let { saying.say(it) }
            }
        }
        .semantics {
            name?.let { contentDescription = it }
            if (off) {
                disabled()
                // Not a custom action: Android runs none on a disabled node.
                whyDisabled?.let { stateDescription = it }
            }
            if (busy) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
    // The press shows on the box alone, not on the word under it.
    val box = Modifier.clip(Ds.corner).indication(source, LocalIndication.current)
        .background(fill, Ds.corner).border(Ds.theme.shape.hairline, edge, Ds.corner)
    val inside = @Composable { place: Modifier ->
        Box(place.then(box), contentAlignment = Alignment.Center) {
            content(words)
            if (busy) Busy(words)
            Toast(saying)
        }
    }
    if (foot == null) {
        inside(modifier.then(tapped))
    } else {
        Column(modifier.then(tapped), Arrangement.spacedBy(WORD_GAP), Alignment.CenterHorizontally) {
            inside(Modifier.testTag(ICON_SQUARE).requiredSize(SIDE))
            foot()
        }
    }
}

/** The test tag of an icon button's square, under the button's own. */
const val ICON_SQUARE = "ds_square"

/** The sweep along the button's foot, as wide as the words made it and no wider. */
@Composable
private fun BoxScope.Busy(color: Color) = Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomCenter) {
    Sweep(Modifier.padding(start = SWEEP_INSET, end = SWEEP_INSET, bottom = SWEEP_INSET), color, Color.Transparent)
}

/**
 * An action's place once it needs doing no more: an ok [Tag] in a box sized like the button,
 * [reserve] included, so the button's words there keep its box.
 */
@Composable
fun Settled(text: String, modifier: Modifier = Modifier, reserve: List<String> = emptyList()) {
    Box(modifier.height(SIDE).widthIn(min = SIDE), contentAlignment = Alignment.Center) {
        Room(reserve + text, Ds.type.value, Modifier.padding(horizontal = Ds.space.space2))
        TagWord(text, Tone.OK, Modifier, emptyList(), maxLines = 1)
    }
}
