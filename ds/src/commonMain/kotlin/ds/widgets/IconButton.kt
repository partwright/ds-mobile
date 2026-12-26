package ds.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import ds.theme.Ds
import ds.theme.focusRing

/**
 * A [Button] drawn as [icon] that blooms under the finger as a [KeyButton] does, the app's own: the library has no icon set. [name] is what it does, for
 * a screen reader, a long press and a resting pointer: a whole phrase if need be, longer than [word].
 * [word] stands under the square, in muted ink where the button is off: one or two words of at most
 * [WORD_LETTERS] letters each, a line each, never cut; it is left out where the icon is known, and
 * in a [TopBar]. [reserve] lists the other words it may show, under the same limit. The square is
 * [SIDE], whatever the word; the words of a row have equal room. [ink] is the icon's own colour where the
 * button is on, for a state it stands for; [bare] leaves out the box, on a bar that is not a [TopBar],
 * whose buttons always are. The rest is the Button's.
 */
@Composable
fun IconButton(
    icon: ImageVector,
    name: String,
    event: String,
    modifier: Modifier = Modifier,
    word: String? = null,
    kind: ButtonKind = ButtonKind.SECONDARY,
    enabled: Boolean = true,
    busy: Boolean = false,
    reserve: List<String> = emptyList(),
    whyDisabled: String? = null,
    ink: Color = Color.Unspecified,
    bare: Boolean = LocalInBar.current,
    onClick: () -> Unit,
) {
    val saying = remember(enabled) { Saying() }
    val named = word != null && !LocalInBar.current
    val look = buttonLook(kind, enabled, busy, bare, ink)
    val tap = buttonTap(event, enabled, busy, whyDisabled, saying, onClick)
    val source = remember { MutableInteractionSource() }
    val bloom = rememberPressBloom()
    val corner = Ds.corner
    val pressed = Modifier.keyPress(name, KeyActions(tap?.let { { _ -> it() } }), bloom, saying, source).buttonState(look.off, busy, whyDisabled)
    // The press shows on the square alone, not on the word under it.
    val square = @Composable { place: Modifier ->
        with(bloom) {
            val box = place.placedInTouch().clip(corner).indication(source, focusRing())
            Box(look.box(box) { bloom(it, look.words, corner) }, contentAlignment = Alignment.Center) {
                Image(icon, contentDescription = null, Modifier.face().size(ICON), colorFilter = ColorFilter.tint(look.words))
                if (busy) Busy(look.words)
                Toast(saying)
            }
        }
    }
    if (named) {
        Column(modifier.requiredWidth(CELL).then(pressed), Arrangement.spacedBy(WORD_GAP), Alignment.CenterHorizontally) {
            square(Modifier.testTag(ICON_SQUARE).requiredSize(SIDE))
            Word(word.orEmpty(), reserve, if (enabled || busy) Ds.palette.text else Ds.palette.muted)
        }
    } else {
        // A box of its own, so the square is placed in what takes the touch either way.
        Box(modifier.requiredSize(SIDE).then(pressed)) { square(Modifier.requiredSize(SIDE)) }
    }
}

/** The test tag of a worded icon button's square, under the button's own. */
const val ICON_SQUARE = "ds_square"

@Composable
private fun Word(word: String, reserve: List<String>, ink: Color) {
    val style = Ds.type.micro.copy(color = ink, textAlign = TextAlign.Center)
    val measurer = rememberTextMeasurer()
    val room = with(LocalDensity.current) { CELL.toPx() }
    val widest = remember(word, style, room) { word.split(' ').maxOf { measurer.measure(it, style, softWrap = false).size.width } }
    // A word of broad letters past the lint's count shrinks rather than break.
    val fitted = if (widest <= room) style else style.copy(fontSize = style.fontSize * (room / widest))
    // The second line is kept if any word it may show needs it, so a change moves nothing.
    val lines = if ((reserve + word).any { ' ' in it }) 2 else 1
    BasicText(word, Modifier.fillMaxWidth().clearAndSetSemantics {}, fitted, minLines = lines, maxLines = lines, overflow = TextOverflow.Clip)
}

/** The letters a word under an icon may have: [CELL] holds ten of the widest face's. */
const val WORD_LETTERS = 10

/** Whether this is a [TopBar]'s end: its buttons are bare squares, no word under an icon. */
internal val LocalInBar = staticCompositionLocalOf { false }
