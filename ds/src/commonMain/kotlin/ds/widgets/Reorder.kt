package ds.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import ds.resources.Res
import ds.resources.ds_drag
import ds.resources.ds_move_down
import ds.resources.ds_move_up
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.dsContext
import org.jetbrains.compose.resources.stringResource

/** What a [Reorder] row knows about its own drag. */
interface ReorderScope {
    /** True while a finger carries this row. */
    val dragging: Boolean

    /** Makes this view the one the row is dragged by; the rest of the row keeps its own taps. */
    fun Modifier.dragHandle(): Modifier
}

/**
 * [items] as rows a finger reorders: a drag starts only on the view the row marks with
 * [ReorderScope.dragHandle], so a tap anywhere else stays the row's. The rows swap under the finger
 * as it passes a neighbour's middle; [onMove] gets the first and last place once, at the drop.
 * TalkBack moves a row a place at a time from its handle. [event] reports a move with both places.
 * A plain column: it sits in the screen's own scroll, and the list stays short enough to fit it.
 */
@Composable
fun <T> Reorder(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    event: String,
    modifier: Modifier = Modifier,
    row: @Composable ReorderScope.(T) -> Unit,
) {
    val track = dsContext().track
    val moved by rememberUpdatedState(onMove)
    val keys = items.map(key)
    val byKey = items.associateBy(key)
    var order by remember(keys) { mutableStateOf(keys) }
    var carried by remember { mutableStateOf<Any?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<Any, Int>() }
    val move = { from: Int, to: Int ->
        if (from != to) {
            track(event, mapOf(Tracked.FROM to from.toString(), Tracked.TO to to.toString()))
            moved(from, to)
        }
    }
    // Swaps the carried row past each neighbour whose middle it crossed, keeping it under the finger.
    val settle = settle@{
        val at = order.indexOf(carried)
        if (at < 0) return@settle
        val below = order.getOrNull(at + 1)?.let { heights[it] }
        val above = order.getOrNull(at - 1)?.let { heights[it] }
        when {
            below != null && offset > below / 2f -> {
                order = order.swapped(at, at + 1)
                offset -= below
            }
            above != null && offset < -above / 2f -> {
                order = order.swapped(at, at - 1)
                offset += above
            }
        }
    }
    val drop = {
        carried?.let { k -> move(keys.indexOf(k), order.indexOf(k)) }
        carried = null
        offset = 0f
    }
    val up = stringResource(Res.string.ds_move_up)
    val down = stringResource(Res.string.ds_move_down)
    Column(modifier) {
        order.forEach { k ->
            val item = byKey[k] ?: return@forEach
            key(k) {
                val isCarried = carried == k
                val scope = object : ReorderScope {
                    override val dragging = isCarried

                    override fun Modifier.dragHandle(): Modifier = this
                        .semantics {
                            val at = keys.indexOf(k)
                            customActions = listOfNotNull(
                                CustomAccessibilityAction(up) { move(at, at - 1).let { true } }.takeIf { at > 0 },
                                CustomAccessibilityAction(down) { move(at, at + 1).let { true } }.takeIf { at < keys.lastIndex },
                            )
                        }
                        .pointerInput(k) {
                            detectVerticalDragGestures(
                                onDragStart = { _: Offset -> carried = k },
                                onDragEnd = { drop() },
                                onDragCancel = { drop() },
                            ) { change, dy ->
                                change.consume()
                                offset += dy
                                settle()
                            }
                        }
                }
                Box(
                    Modifier.zIndex(if (isCarried) 1f else 0f)
                        .onSizeChanged { heights[k] = it.height }
                        .graphicsLayer { translationY = if (isCarried) offset else 0f }
                        .then(
                            if (isCarried) {
                                Modifier.background(Ds.palette.surface).border(Ds.theme.shape.hairline, Ds.palette.line)
                            } else {
                                Modifier
                            }
                        )
                ) { scope.row(item) }
            }
        }
    }
}

/** The drawn handle: three lines in a touch-sized box, named for TalkBack, dragging its row. */
@Composable
fun ReorderScope.Grip(modifier: Modifier = Modifier, name: String = stringResource(Res.string.ds_drag)) {
    val ink = if (dragging) Ds.palette.text else Ds.palette.muted
    val hairline = Ds.theme.shape.hairline
    Canvas(modifier.size(CONTROL).dragHandle().semantics { contentDescription = name }.padding(GRIP_INSET)) {
        val gap = size.height / (GRIP_LINES + 1)
        repeat(GRIP_LINES) { i ->
            val y = gap * (i + 1)
            drawLine(ink, Offset(0f, y), Offset(size.width, y), hairline.toPx())
        }
    }
}

private fun <K> List<K>.swapped(a: Int, b: Int): List<K> = toMutableList().also {
    val t = it[a]
    it[a] = it[b]
    it[b] = t
}

private const val GRIP_LINES = 3
