package ds.widgets

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.withTimeoutOrNull

/**
 * When a held key starts to repeat and how often it then does: Android's defaults, which Compose has
 * no name for. An Android app passes `ViewConfiguration.getKeyRepeatTimeout()` and
 * `getKeyRepeatDelay()`, the person's own setting where the phone has one.
 */
data class KeyRepeat(val afterMillis: Long = REPEAT_AFTER_MS, val everyMillis: Long = REPEAT_EVERY_MS)

/** What the keys of a [Keys] share. */
internal data class KeyGroup(val named: Boolean = false, val repeat: KeyRepeat = KeyRepeat())

internal val LocalKeys = compositionLocalOf { KeyGroup() }

/**
 * What a key does: [tap], told whether a hold brought it; [again], if it repeats, each time after the
 * first; [hold], in place of the toast of its name. With no [tap] and no [hold] it is a picture with
 * a name, and does not answer the touch.
 */
internal class KeyActions(val tap: ((held: Boolean) -> Unit)?, val again: (() -> Unit)? = null, val hold: (() -> Unit)? = null)

/** One press from its start to its end, a finger's and a keyboard's alike: what it shows, says and calls. */
private class Stroke(private val bloom: PressBloom, private val saying: Saying, private val source: MutableInteractionSource) {
    lateinit var name: String
    lateinit var actions: KeyActions
    lateinit var repeat: KeyRepeat
    lateinit var haptics: HapticFeedback
    private var named = false
    private var stage = Stage.UP
    val repeats get() = actions.again != null
    private val acts get() = actions.tap != null || actions.hold != null

    fun finger(at: Offset) {
        // The focus ring is the keyboard's: a finger clears it.
        source.tryEmit(PressInteraction.Press(at))
        down(at)
    }

    private fun down(at: Offset) {
        stage = Stage.DOWN
        if (acts) bloom.down(at)
    }

    fun tap(held: Boolean = false) {
        val tap = actions.tap ?: return
        // Follows the system's keyboard vibration setting.
        haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
        act(tap, held)
    }

    fun act(tap: (Boolean) -> Unit, held: Boolean = false) {
        saying.stop()
        tap(held)
    }

    fun held() {
        stage = Stage.HELD
        if (acts) bloom.held()
        val hold = actions.hold
        when {
            repeats -> tap(held = true)
            hold != null -> hold()
            else -> {
                saying.say(name, hold = true)
                named = true
            }
        }
    }

    fun again() {
        actions.again?.invoke()
    }

    fun up() {
        if (stage == Stage.UP) return
        stage = Stage.UP
        bloom.up()
        if (named) saying.letGo()
        named = false
    }

    /** Enter or Space: a tap on release, the keyboard's own repeats standing for the hold and the rate. */
    fun key(event: KeyEvent): Boolean {
        if (event.key !in PRESSING || !acts) return false
        when (event.type) {
            KeyEventType.KeyDown -> when (stage) {
                Stage.UP -> down(Offset.Unspecified)
                Stage.DOWN -> held()
                Stage.HELD -> again()
            }
            KeyEventType.KeyUp -> {
                // Pressed elsewhere and released here is not a tap.
                if (stage == Stage.UP) return false
                val tapped = stage == Stage.DOWN
                up()
                if (tapped) actions.tap?.let { act(it) }
            }
        }
        return true
    }

    private enum class Stage { UP, DOWN, HELD }
}

/**
 * The gestures of an icon and of a key, shown on [bloom]: a tap acts on release; a hold calls its own
 * action or says [name] in [saying], and is no tap; a key that repeats fires at the hold and then at
 * [Keys]' rate. A resting pointer says the name too. [source] is told of focus, for the ring.
 */
@Composable
internal fun Modifier.keyPress(name: String, actions: KeyActions, bloom: PressBloom, saying: Saying, source: MutableInteractionSource): Modifier {
    val stroke = remember(bloom, saying, source) { Stroke(bloom, saying, source) }
    val repeat = LocalKeys.current.repeat
    val haptics = LocalHapticFeedback.current
    SideEffect {
        stroke.name = name
        stroke.actions = actions
        stroke.repeat = repeat
        stroke.haptics = haptics
    }
    val inputs = LocalInputModeManager.current
    return semantics(mergeDescendants = true) {
        contentDescription = name
        actions.tap?.let { tap ->
            role = Role.Button
            onClick { stroke.act(tap); true }
        }
        actions.hold?.let { onLongClick { it(); true } }
    }
        .saysAtRest(name, saying)
        // As `clickable`: a finger never moves the focus here from what is typed in.
        .focusProperties { canFocus = inputs.inputMode != InputMode.Touch }
        .onFocusChanged { if (!it.isFocused) stroke.up() }
        .onKeyEvent(stroke::key)
        .focusable(actions.tap != null || actions.hold != null, source)
        .pointerInput(stroke) { pressed(stroke) }
}

/**
 * A finger that leaves the cell, or a scroll that takes it, ends the press with nothing done: read on
 * the final pass, after the scroll consumed the move.
 */
private suspend fun PointerInputScope.pressed(stroke: Stroke) = awaitEachGesture {
    val down = awaitFirstDown()
    // What is around the key, a row that is tapped too, leaves the finger to it.
    down.consume()
    stroke.finger(down.position)
    try {
        val repeats = stroke.repeats
        when (withTimeoutOrNull(if (repeats) stroke.repeat.afterMillis else viewConfiguration.longPressTimeoutMillis) { released() }) {
            true -> stroke.tap()
            false -> Unit
            null -> {
                stroke.held()
                // Null only when the wait timed out: the finger is still down, so the key fires again.
                if (repeats) while (withTimeoutOrNull(stroke.repeat.everyMillis) { released() } == null) stroke.again() else released()
            }
        }
    } finally {
        stroke.up()
    }
}

/**
 * True on release, false once a scroll consumed the pointer or it left the key. Read on the final pass,
 * after the scroll around it; foundation's `waitForUpOrCancellation(Final)` reads the next event as
 * its consume check and so swallows a tap's up, never returning.
 */
private suspend fun AwaitPointerEventScope.released(): Boolean {
    while (true) {
        val changes = awaitPointerEvent(PointerEventPass.Final).changes
        if (changes.all { it.changedToUp() }) return true
        // The first event here is the down again, which the key itself consumed.
        val taken = changes.any { it.isConsumed && !it.changedToDownIgnoreConsumed() }
        if (taken || changes.any { it.isOutOfBounds(size, extendedTouchPadding) }) return false
    }
}

private val PRESSING = setOf(Key.Enter, Key.NumPadEnter, Key.Spacebar, Key.DirectionCenter)

// AOSP's ViewConfiguration: DEFAULT_KEY_REPEAT_TIMEOUT_MS, the long press's 400 since Android 12, and
// DEFAULT_KEY_REPEAT_DELAY_MS.
private const val REPEAT_AFTER_MS = 400L
private const val REPEAT_EVERY_MS = 50L
