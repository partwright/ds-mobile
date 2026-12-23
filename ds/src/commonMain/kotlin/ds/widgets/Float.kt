package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import ds.theme.Ds
import ds.theme.DsWindow
import kotlinx.coroutines.delay

/**
 * Clear of the anchor by [gap], on the asked side when it fits there, else on the roomier one, and
 * [margin] inside the window's edges.
 */
internal class Beside(private val above: Boolean, private val gap: Int, private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val over = anchorBounds.top - gap - popupContentSize.height
        val under = anchorBounds.bottom + gap
        val overFits = over >= 0
        val underFits = under + popupContentSize.height <= windowSize.height
        val up = when {
            overFits != underFits -> overFits
            overFits -> above
            else -> anchorBounds.top > windowSize.height - anchorBounds.bottom
        }
        val x = anchorBounds.center.x - popupContentSize.width / 2
        return IntOffset(
            x.coerceIn(margin, (windowSize.width - margin - popupContentSize.width).coerceAtLeast(margin)),
            (if (up) over else under).coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
        )
    }
}

/** What a [Toast] says, and whether a finger or a pointer is [held] there, keeping it. */
@Stable
internal class Saying {
    var text by mutableStateOf<String?>(null)
        private set
    var held by mutableStateOf(false)
        private set

    fun say(words: String, hold: Boolean = false) {
        text = words
        held = hold
    }

    fun letGo() {
        held = false
    }

    fun stop() {
        text = null
        held = false
    }
}

/** A word or two floating over the parent, in ink, gone once read: it moves nothing and takes no tap. */
@Composable
internal fun Toast(saying: Saying) {
    val text = saying.text ?: return
    LaunchedEffect(text, saying.held) {
        if (saying.held) return@LaunchedEffect
        delay(READ_MS + text.length * LETTER_MS)
        saying.stop()
    }
    val (gap, margin) = with(LocalDensity.current) { TOAST_GAP.roundToPx() to Ds.space.space1.roundToPx() }
    Popup(remember(gap, margin) { Beside(above = true, gap, margin) }, properties = PopupProperties(focusable = false)) {
        DsWindow {
            BasicText(
                text,
                Modifier.widthIn(max = TOAST_MAX).background(Ds.palette.text, Ds.corner).padding(horizontal = Ds.space.space2, vertical = TOAST_GAP),
                style = Ds.type.value.copy(color = Ds.palette.bg),
            )
        }
    }
}

/**
 * A long press, or a pointer resting here, says [name]; whatever state the button is in. A press
 * long enough to ask is not a tap.
 */
@Composable
internal fun Modifier.tellsName(name: String, saying: Saying): Modifier {
    // Not `hoverable`: a click ends the rest, or the name would cover what the click did.
    var hovered by remember { mutableStateOf(false) }
    LaunchedEffect(hovered, name) {
        if (hovered) {
            delay(REST_MS)
            saying.say(name, hold = true)
        } else if (saying.text == name) {
            saying.letGo()
        }
    }
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.type == PointerType.Touch }) continue
                if (event.type == PointerEventType.Enter) hovered = true
                if (event.type == PointerEventType.Exit || event.type == PointerEventType.Press) hovered = false
            }
        }
    }.pointerInput(name, saying) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var ended = false
            withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                waitForUpOrCancellation(PointerEventPass.Initial)
                ended = true
            }
            if (ended) return@awaitEachGesture
            saying.say(name, hold = true)
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { if (it.changedToUp()) it.consume() }
            } while (event.changes.any { it.pressed })
            saying.letGo()
        }
    }
}

/** How long a toast stays after the finger: a second and a little per letter. */
private const val READ_MS = 1000L
private const val LETTER_MS = 60L

/** A pointer resting this long asks; one passing does not. */
private const val REST_MS = 500L
