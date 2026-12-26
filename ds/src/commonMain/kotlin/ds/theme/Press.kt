package ds.theme

import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The style's press, for a row and a button of text: the sheet and the ink trade places under the
 * finger, and keyboard focus draws a ring. An icon and a key bloom instead ([focusRing]), so theirs
 * does not invert. No hover: a touch can leave one behind, and the row stays
 * inverted. A fill goes after the tap in the modifier chain, `clickable {}.background()`, or the
 * inversion covers it.
 */
internal data class Inversion(val ink: Color, val sheet: Color, val hairline: Dp, val inverts: Boolean = true) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = InversionNode(this, interactionSource)
}

/** The keyboard's ring alone, for what answers a finger with a bloom. */
@Composable
@ReadOnlyComposable
internal fun focusRing(): Indication = Inversion(Ds.palette.text, Ds.palette.bg, Ds.theme.shape.hairline, inverts = false)

private class InversionNode(private val look: Inversion, private val source: InteractionSource) :
    Modifier.Node(),
    DrawModifierNode {
    private val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(swap(look.ink, look.sheet)) }
    private var pressed = false
    private var focused = false
    private var release: Job? = null

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        release?.cancel()
                        pressed = look.inverts
                        // The ring is for the keyboard: a tap takes focus too.
                        focused = false
                    }
                    // A quick tap is pressed and released in one frame: held, it is seen.
                    is PressInteraction.Release -> release = launch {
                        delay(HOLD_MS)
                        pressed = false
                        invalidateDraw()
                    }
                    is PressInteraction.Cancel -> pressed = false
                    is FocusInteraction.Focus -> focused = !pressed
                    is FocusInteraction.Unfocus -> focused = false
                }
                invalidateDraw()
            }
        }
    }

    // A node can be reused after a detach, which ended the collection.
    override fun onDetach() {
        pressed = false
        focused = false
    }

    override fun ContentDrawScope.draw() {
        if (pressed) {
            drawRect(look.ink)
            drawIntoCanvas { canvas ->
                canvas.saveLayer(size.toRect(), paint)
                drawContent()
                canvas.restore()
            }
        } else {
            drawContent()
        }
        if (focused) {
            // Two tones, so it shows on the sheet and on an ink fill.
            ring(look.ink, 0f)
            ring(look.sheet, look.hairline.toPx() * RING)
        }
    }

    private fun ContentDrawScope.ring(color: Color, inset: Float) {
        val width = look.hairline.toPx() * RING
        val edge = inset + width / 2
        drawRect(color, Offset(edge, edge), Size(size.width - edge * 2, size.height - edge * 2), style = Stroke(width))
    }
}

/**
 * Every colour to its place between [ink] and [sheet] by luma, the ends traded. The hue goes with
 * it: a plain negative would turn a red word cyan.
 */
private fun swap(ink: Color, sheet: Color): ColorMatrix {
    val luma = ink.luma()
    val span = sheet.luma() - luma
    fun row(ink: Float, sheet: Float): FloatArray {
        val slope = (ink - sheet) / span
        return floatArrayOf(RED * slope, GREEN * slope, BLUE * slope, 0f, (sheet - luma * slope) * CHANNEL)
    }
    return ColorMatrix(
        row(ink.red, sheet.red) + row(ink.green, sheet.green) + row(ink.blue, sheet.blue) +
            floatArrayOf(0f, 0f, 0f, 1f, 0f),
    )
}

private fun Color.luma() = RED * red + GREEN * green + BLUE * blue

private const val RED = 0.2126f
private const val GREEN = 0.7152f
private const val BLUE = 0.0722f
private const val CHANNEL = 255f
private const val HOLD_MS = 100L
private const val RING = 2
