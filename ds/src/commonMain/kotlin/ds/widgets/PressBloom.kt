package ds.widgets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.Dp
import kotlin.math.max
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The press of an icon and of a key: a square of ink grows from the touch to fill the cell or its
 * plate, deepens and shrinks the face once a hold counts, and fades on release.
 */
@Stable
internal class PressBloom(private val scope: CoroutineScope) {
    private var touch by mutableStateOf(Offset.Unspecified)
    private var box by mutableStateOf(Offset.Zero)
    private val grow = Animatable(0f)
    private val alpha = Animatable(0f)
    private val hold = Animatable(0f)

    /** From [at] in what takes the touch, or from the middle for a keyboard's Enter. */
    fun down(at: Offset) {
        touch = at
        scope.launch {
            grow.snapTo(0f)
            grow.animateTo(1f, tween(GROW_MS, easing = FastOutSlowInEasing))
        }
        scope.launch { alpha.snapTo(PRESS_ALPHA) }
        scope.launch { hold.snapTo(0f) }
    }

    fun held() {
        scope.launch { alpha.animateTo(HOLD_ALPHA, tween(HOLD_MS)) }
        scope.launch { hold.animateTo(1f, tween(HOLD_MS)) }
    }

    fun up() {
        // A quick tap still sees the square reach the edges while it fades.
        scope.launch { grow.animateTo(1f, tween(GROW_MS)) }
        scope.launch { alpha.animateTo(0f, tween(FADE_MS)) }
        scope.launch { hold.animateTo(0f, tween(FADE_MS)) }
    }

    /** On a box inside what takes the touch, which is then not where the touch is measured from. */
    fun Modifier.placedInTouch(): Modifier = onPlaced { box = it.positionInParent() }

    /**
     * Draws [fill] and over it the square in [ink], under the face and inside [shape]: across the
     * cell, or within a centred [plate] square so a narrowed key presses as large as its neighbours.
     */
    fun Modifier.bloom(fill: Color, ink: Color, shape: Shape, plate: Dp? = null): Modifier = drawBehind {
        val w = plate?.toPx()?.coerceAtMost(size.width) ?: size.width
        val h = plate?.toPx()?.coerceAtMost(size.height) ?: size.height
        val left = (size.width - w) / 2
        val top = (size.height - h) / 2
        val a = alpha.value
        if (fill.alpha <= 0f && a <= 0f) return@drawBehind
        val outline = Path().apply { addOutline(shape.createOutline(Size(w, h), layoutDirection, this@drawBehind)) }
        translate(left, top) {
            if (fill.alpha > 0f) drawPath(outline, fill)
            if (a <= 0f) return@translate
            val half = grow.value * max(w, h)
            // A touch beside the plate starts at its edge, or the square would stop short of the far one.
            val x = if (touch.isSpecified) (touch.x - box.x - left).coerceIn(0f, w) else w / 2
            val y = if (touch.isSpecified) (touch.y - box.y - top).coerceIn(0f, h) else h / 2
            clipPath(outline) { drawRect(ink.copy(alpha = a), Offset(x - half, y - half), Size(half * 2, half * 2)) }
        }
    }

    /** The face, shrunk a little while a hold counts. */
    fun Modifier.face(): Modifier = graphicsLayer {
        val scale = 1f - HOLD_SHRINK * hold.value
        scaleX = scale
        scaleY = scale
    }
}

@Composable
internal fun rememberPressBloom(): PressBloom {
    val scope = rememberCoroutineScope()
    return remember(scope) { PressBloom(scope) }
}

// Tuned by finger in coderote: not to be derived from anything.
private const val GROW_MS = 120
private const val HOLD_MS = 120
private const val FADE_MS = 200
private const val PRESS_ALPHA = 0.10f
private const val HOLD_ALPHA = 0.18f
private const val HOLD_SHRINK = 0.14f
