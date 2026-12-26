package ds.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.readable
import kotlin.math.round

/** The web's closed set of tones; a state without one is neutral. */
enum class Tone { OK, BUSY, WARN, DANGER }

/**
 * The web's Tag, a state: a small square filled by [tone] and its word, never pressed and never
 * framed. Only a warning and a failure stand on their tint, in the strong weight; the square of any
 * other starts at the edge. [style] is its text's, whose size the square follows, never under the floor;
 * its colour is the tone's. [reserve] lists the other words it may say, so a change of state moves
 * neither the square nor what is beside it: such a tag keeps the tint's room in every tone.
 */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, tone: Tone? = null, reserve: List<String> = emptyList(), style: TextStyle = Ds.type.label) =
    TagWord(text, tone, modifier, reserve, Int.MAX_VALUE, style)

/** The [Tag] itself, cut at [maxLines] where its place is a fixed height. */
@Composable
internal fun TagWord(text: String, tone: Tone?, modifier: Modifier, reserve: List<String>, maxLines: Int, style: TextStyle = Ds.type.label) {
    val tint = when (tone) {
        Tone.WARN -> Ds.scheme.tints.warn
        Tone.DANGER -> Ds.scheme.tints.danger
        else -> Color.Transparent
    }
    val side = if (tint == Color.Transparent && reserve.isEmpty()) NONE else Ds.space.space1
    val drawn = style.readable().copy(letterSpacing = TextUnit.Unspecified, color = tone.ink())
    Marked(tone, drawn, modifier.semantics(mergeDescendants = true) {}.background(tint, Ds.corner).padding(horizontal = side, vertical = Ds.theme.shape.hairline)) {
        Steady(text, drawn.chosen(tone == Tone.WARN || tone == Tone.DANGER), reserve = reserve, maxLines = maxLines, align = Alignment.CenterStart)
    }
}

/** The state square and [words] beside it; words that wrap hang clear of the square. */
@Composable
internal fun Marked(tone: Tone?, style: TextStyle, modifier: Modifier = Modifier, words: @Composable RowScope.() -> Unit) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Ds.space.space1)) {
        StateSquare(tone, style)
        words()
    }

/** The state without its colour: the more it needs someone, the more ink. As high as one line of [style]. */
@Composable
internal fun StateSquare(tone: Tone?, style: TextStyle) = Box(contentAlignment = Alignment.Center) {
    BasicText("", Unseen, style = style)
    val side = with(LocalDensity.current) { (style.fontSize * SQUARE).toDp() }
    Canvas(Modifier.size(side)) { square(tone, style.color) }
}

private fun DrawScope.square(tone: Tone?, color: Color) {
    val thin = round(size.width * THIN).coerceAtLeast(1f)
    val inside = size.width - 2 * thin
    when (tone) {
        Tone.DANGER -> drawRect(color)
        Tone.WARN -> frame(color, round(size.width * THICK).coerceAtLeast(thin + 1f))
        Tone.BUSY -> {
            frame(color, thin)
            val half = round(inside / 2)
            drawRect(color, Offset(thin, size.height - thin - half), Size(inside, half))
        }
        Tone.OK -> {
            frame(color, thin)
            drawRect(color, Offset(2 * thin, 2 * thin), Size(inside - 2 * thin, inside - 2 * thin))
        }
        null -> frame(color, thin)
    }
}

private fun DrawScope.frame(color: Color, width: Float) =
    drawRect(color, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), style = Stroke(width))

/** The colour of a state's square and word. */
@Composable
internal fun Tone?.ink(): Color = when (this) {
    Tone.OK -> Ds.palette.ok
    Tone.BUSY -> Ds.palette.text
    Tone.WARN -> Ds.palette.warn
    Tone.DANGER -> Ds.palette.danger
    null -> Ds.palette.muted
}

private val NONE = 0.dp

// The web Tag's proportions: the square as a share of the type, its frames as shares of the square.
private const val SQUARE = 0.78f
private const val THIN = 0.13f / SQUARE
private const val THICK = 0.24f / SQUARE
