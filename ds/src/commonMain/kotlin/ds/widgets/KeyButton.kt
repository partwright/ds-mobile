package ds.widgets

import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.Unscaled
import ds.theme.dsContext
import ds.theme.focusRing
import ds.tokens.DensityTokens
import kotlin.math.roundToInt

/** What a key does, told by its symbol's colour: the fill stays the keyboard's, and the name plain ink, to be read. */
enum class KeyTone { PLAIN, CONFIRM, CANCEL, MOVE }

/** What a key is in the middle of, told by its fill. */
enum class KeyState {
    REST,

    /** It waits for the next key, as Ctrl does: an ink fill. */
    ARMED,

    /** It runs until tapped again, as a microphone does: the danger fill, no state to miss. */
    ACTIVE,
}

/**
 * A group of [KeyButton]s: [named] draws each one's name inside its cell, [repeat] times the held ones.
 * It is [Unscaled] wherever it stands: a finger finds a key by its place, which no density moves.
 */
@Composable
fun Keys(named: Boolean, repeat: KeyRepeat = KeyRepeat(), content: @Composable () -> Unit) =
    Unscaled {
        CompositionLocalProvider(LocalKeys provides KeyGroup(named, repeat), content = content)
    }

/**
 * A key, its size from [modifier]. A tap acts on release; a hold calls [onHold], or says [name] in a
 * toast, and is no tap; a key that [repeats] fires at the hold and on until release, and has no other
 * hold. A finger that leaves it, or a scroll, cancels. Without [onTap] it is a picture with a name.
 *
 * [face] draws in the ink it is given and may fill the cell: an icon takes about half,
 * `fillMaxSize(0.5f)`. In a [Keys] with names on, [word] stands under it, smaller where it must be, and is
 * dropped where a side of the cell is under 28 dp of the screen or the text would be under 9: the [name]
 * unless given, null for a face that is words already. [raised] is the fill at rest; [filled], in ink, for
 * the one key that is the main action. [plate] is the centred square the fill and the press keep to, for
 * a cell narrower than its neighbours.
 *
 * [ink] is the face's at rest, `muted` on a keyboard that is to stand back, and [accent] what it is drawn
 * toward: the [tone]'s colour, or the app's own where the theme has none for what the key does.
 *
 * [event] is reported once a press, however long it repeats, and says whether it was held. Keys that
 * type share one event: an event for each would report what is typed.
 */
@Composable
fun KeyButton(
    name: String,
    event: String,
    modifier: Modifier = Modifier,
    tone: KeyTone = KeyTone.PLAIN,
    state: KeyState = KeyState.REST,
    raised: Boolean = true,
    repeats: Boolean = false,
    plate: Dp? = null,
    onHold: (() -> Unit)? = null,
    filled: Boolean = false,
    word: String? = name,
    ink: Color = Ds.palette.text,
    accent: Color = tone.colour(),
    onTap: (() -> Unit)?,
    face: @Composable (ink: Color) -> Unit,
) {
    val track = dsContext().track
    val fill = when (state) {
        KeyState.REST -> if (filled) Ds.palette.text else if (raised) Ds.palette.raised else Color.Transparent
        KeyState.ARMED -> Ds.palette.text
        KeyState.ACTIVE -> Ds.palette.danger
    }
    val onSheet = state == KeyState.REST && !filled
    val plain = if (onSheet) ink else Ds.palette.bg
    val drawn = if (onSheet && accent.isSpecified) lerp(ink, accent, TONE_TINT) else plain
    val report = { held: Boolean -> track(event, mapOf(Tracked.HELD to held.toString())) }
    val actions = KeyActions(
        tap = onTap?.let { { held -> report(held); it() } },
        again = onTap.takeIf { repeats },
        hold = onHold?.let { { report(true); it() } },
    )
    val saying = remember { Saying() }
    val source = remember { MutableInteractionSource() }
    val bloom = rememberPressBloom()
    with(bloom) {
        Box(
            modifier.keyPress(name, actions, bloom, saying, source).semantics { if (state != KeyState.REST) selected = true }
                .indication(source, focusRing()).bloom(fill, drawn, Ds.corner, plate),
            contentAlignment = Alignment.Center,
        ) {
            Face(word.takeIf { LocalKeys.current.named }, plain, Modifier.face()) { face(drawn) }
            Toast(saying)
        }
    }
}

/**
 * [symbol] over [name], in one line drawn smaller until it fits: a name never widens its key. It goes
 * where the cell is too small to read it in, or the text would be under the density's floor.
 */
@Composable
private fun Face(name: String?, ink: Color, modifier: Modifier, symbol: @Composable () -> Unit) {
    val screen = dsContext().screen.density
    val style = Ds.type.micro.copy(color = ink)
    Layout(
        content = {
            Box(contentAlignment = Alignment.Center) { symbol() }
            if (name != null) BasicText(name, Modifier.clearAndSetSemantics {}, style, softWrap = false, maxLines = 1)
        },
        modifier,
    ) { parts, cell ->
        val picture = parts[0].measure(cell.copy(minWidth = 0, minHeight = 0))
        val line = parts.getOrNull(1)?.measure(Constraints())
        val scale = if (line == null) 1f else (cell.maxWidth.toFloat() / line.width.coerceAtLeast(1)).coerceAtMost(1f)
        // Half a pixel: a side of exactly 28 dp may have been rounded down.
        val roomy = minOf(cell.maxWidth, cell.maxHeight) + ROUNDING >= NAMED_SIDE.value * screen
        val read = style.fontSize.toPx() * scale + FLOAT_ERROR >= DensityTokens.leastText.value * screen
        val shown = line?.takeIf { roomy && read }
        val wide = ((shown?.width ?: 0) * scale).roundToInt()
        val high = ((shown?.height ?: 0) * scale).roundToInt()
        val width = maxOf(picture.width, wide)
        layout(width, picture.height + high) {
            picture.place((width - picture.width) / 2, 0)
            shown?.placeWithLayer((width - wide) / 2, picture.height) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun KeyTone.colour(): Color = when (this) {
    KeyTone.PLAIN -> Color.Unspecified
    KeyTone.CONFIRM -> Ds.palette.ok
    KeyTone.CANCEL -> Ds.palette.danger
    KeyTone.MOVE -> Ds.palette.accent
}

// Enough to group keys at a glance, still read as ink. A tinted fill turned a keyboard into a patchwork;
// on the symbol the colour needs to be strong.
private const val TONE_TINT = 0.7f

// Of the screen, whatever the density: under this a name is too small to read.
private val NAMED_SIDE = 28.dp
private const val ROUNDING = 0.5f
private const val FLOAT_ERROR = 0.001f
