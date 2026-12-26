package ds.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ds.resources.Res
import ds.resources.ds_close
import ds.resources.ds_move
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.Unscaled
import ds.theme.dsContext
import ds.tokens.DensityTokens
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Where a [FloatingWindow] stands: how much of the room it leaves free is at its left and above it,
 * each from 0 to 1, so on a screen of any size it is inside.
 */
data class WindowPlace(val x: Float, val y: Float) {
    /** Moved [by] pixels with [free] of them to move in; along a side with none it stays. */
    internal fun moved(by: Offset, free: IntOffset) = WindowPlace(shifted(x, by.x, free.x), shifted(y, by.y, free.y))

    internal fun placed(free: IntOffset) = IntOffset((x * free.x.coerceAtLeast(0)).roundToInt(), (y * free.y.coerceAtLeast(0)).roundToInt())

    private fun shifted(share: Float, by: Float, free: Int) = if (free <= 0) share else (share + by / free).coerceIn(0f, 1f)
}

/**
 * A window over what is around it, dragged by the handle on its top and kept inside the box [modifier]
 * gives, the whole of its parent if nothing else. [size] is what [content] is given, the handle on top
 * of it; larger than the box it is cut, never shrunk. [onMoved] gets the new [place] once, when the
 * finger lets go; the app stores it and passes it back. With [onClose] a cross stands beside the handle.
 * [handle] draws what the finger takes, told whether it is being dragged, in a bar [handleHigh]; it may
 * be as wide as the window, with a title in it.
 *
 * [event] is reported for a move, never with the place, and with [Tracked.CLOSE] after it for a close.
 * [Unscaled] by itself.
 */
@Composable
fun FloatingWindow(
    place: WindowPlace,
    size: DpSize,
    onMoved: (WindowPlace) -> Unit,
    event: String,
    modifier: Modifier = Modifier,
    opacity: Float = 1f,
    handleHigh: Dp = HANDLE_HIGH,
    handle: @Composable (dragging: Boolean) -> Unit = { Grip() },
    onClose: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) = Unscaled {
    val high = size.height + handleHigh
    BoxWithConstraints(modifier.fillMaxSize().then(Asked(size.width, size.width, high))) {
        val free = with(LocalDensity.current) { IntOffset(constraints.maxWidth - size.width.roundToPx(), constraints.maxHeight - high.roundToPx()) }
        var shown by remember(place) { mutableStateOf(place) }
        val room by rememberUpdatedState(free)
        val track = dsContext().track
        var dragging by remember { mutableStateOf(false) }
        val drop by rememberUpdatedState {
            dragging = false
            track(event, emptyMap())
            onMoved(shown)
        }
        Column(
            Modifier.offset { shown.placed(free) }.wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(size.width, high).alpha(opacity).background(Ds.palette.bg).clearOfSystemGestures(),
        ) {
            Box(Modifier.fillMaxWidth().height(handleHigh)) {
                val move = stringResource(Res.string.ds_move)
                Box(
                    Modifier.align(Alignment.Center).widthIn(min = HANDLE_WIDE).height(handleHigh).semantics { contentDescription = move }
                        // Keyed on the place: `shown` is a new state after each one stored.
                        .pointerInput(place) {
                            detectDragGestures({ dragging = true }, { drop() }, { drop() }) { change, by ->
                                change.consume()
                                shown = shown.moved(by, room)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    handle(dragging)
                }
                if (onClose != null) {
                    Box(Modifier.align(Alignment.CenterEnd).size(handleHigh), Alignment.Center) {
                        // A target's size around a face as high as the bar; the content, drawn after, keeps its own touches.
                        val target = maxOf(handleHigh, DensityTokens.leastTarget)
                        KeyButton(stringResource(Res.string.ds_close), event + Tracked.CLOSE, Modifier.requiredSize(target), plate = handleHigh, onTap = onClose) {
                            Image(painterResource(Res.drawable.ds_close), contentDescription = null, Modifier.size(handleHigh), colorFilter = ColorFilter.tint(it))
                        }
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun Grip() = Box(Modifier.size(GRIP_WIDE, GRIP_HIGH).background(Ds.palette.muted))

/** At a screen's edge the window's outer keys sit in Android's back gesture, and a drag there left the app. */
internal expect fun Modifier.clearOfSystemGestures(): Modifier

private val HANDLE_HIGH = 16.dp
private val HANDLE_WIDE = 48.dp
private val GRIP_WIDE = 24.dp
private val GRIP_HIGH = 3.dp
