package ds.reference

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ds.theme.DsDensity
import ds.widgets.IconButton
import ds.widgets.KeyButton
import ds.widgets.KeyRepeat
import ds.widgets.Keys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** What a finger does to a key, on a clock the test moves. */
@OptIn(ExperimentalTestApi::class)
class KeyPressTest {
    private var taps = 0
    private var holds = 0

    @Composable
    private fun Tapped(name: String = NAME, modifier: Modifier = Modifier.size(SIDE), repeats: Boolean = false, onHold: (() -> Unit)? = null) =
        KeyButton(name, "key", modifier.testTag("key"), repeats = repeats, onHold = onHold, onTap = { taps++ }) {}

    private fun DesktopComposeUiTest.down(at: Offset? = null) = onNodeWithTag("key").performTouchInput { down(at ?: center) }
    private fun DesktopComposeUiTest.up() = onNodeWithTag("key").performTouchInput { up() }
    private fun DesktopComposeUiTest.pass(ms: Long) = mainClock.advanceTimeBy(ms)

    private fun DesktopComposeUiTest.shows(text: String) = onAllNodes(
        SemanticsMatcher("says $text") { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == text } },
    ).fetchSemanticsNodes().isNotEmpty()

    private fun DesktopComposeUiTest.corner() = onNodeWithTag("key").captureToImage().toPixelMap().let { it[it.width - 3, it.height - 3] }

    @Test
    fun aTapActsOnReleaseAndVibratesOnce() {
        val felt = mutableListOf<HapticFeedbackType>()
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                felt += hapticFeedbackType
            }
        }
        stage(content = { CompositionLocalProvider(LocalHapticFeedback provides haptics) { Tapped() } }) {
            down()
            pass(SHORT)
            assertEquals(0, taps, "before the finger is up")
            up()
            pass(SHORT)
            assertEquals(1, taps)
            assertEquals(listOf(HapticFeedbackType.KeyboardTap), felt)
            assertTrue(!shows(NAME))
        }
    }

    @Test
    fun aHoldSaysTheNameAndIsNoTap() = stage(content = { Tapped() }) {
        down()
        pass(HELD)
        assertTrue(shows(NAME))
        pass(SETTLE_MS * 3)
        assertTrue(shows(NAME), "gone under the finger")
        up()
        pass(SETTLE_MS * 3)
        assertTrue(!shows(NAME), "still there")
        assertEquals(0, taps)
    }

    @Test
    fun aHoldWithItsOwnActionCallsItOnceAndSaysNothing() = stage(content = { Tapped(onHold = { holds++ }) }) {
        down()
        pass(HELD)
        assertEquals(1, holds)
        assertTrue(!shows(NAME))
        pass(SETTLE_MS)
        up()
        pass(SHORT)
        assertEquals(1 to 0, holds to taps)
        // The one way to it without a finger.
        onNodeWithTag("key").performSemanticsAction(SemanticsActions.OnLongClick)
        assertEquals(2, holds)
    }

    @Test
    fun aRepeatingKeyFiresAtAndroidsTimeoutAndRate() = stage(content = { Tapped(repeats = true) }) {
        down()
        pass(350)
        assertEquals(0, taps, "too early")
        pass(75)
        assertEquals(1, taps)
        pass(500)
        assertTrue(taps in 10..11, "$taps in half a second at one each 50 ms")
        up()
        val fired = taps
        pass(SETTLE_MS)
        assertEquals(fired, taps, "after the finger is up")
        assertTrue(!shows(NAME))
        down()
        up()
        pass(SHORT)
        assertEquals(fired + 1, taps, "a tap fires once")
    }

    @Test
    fun aGroupSetsItsOwnRepeat() = stage(content = { Keys(named = false, KeyRepeat(afterMillis = 100, everyMillis = 200)) { Tapped(repeats = true) } }) {
        down()
        pass(150)
        assertEquals(1, taps)
        pass(200)
        assertEquals(2, taps)
        up()
    }

    @Test
    fun aFingerThatLeavesCancelsATapAHoldAndARepeat() {
        listOf(false, true).forEach { repeats ->
            taps = 0
            stage(content = { Tapped(repeats = repeats, onHold = { holds++ }) }) {
                val rest = corner()
                down()
                pass(SHORT)
                assertNotEquals(rest, corner(), "no bloom")
                onNodeWithTag("key").performTouchInput { moveTo(Offset(width * 3f, height / 2f)) }
                pass(SETTLE_MS)
                assertEquals(rest, corner(), "still pressed")
                // Back on the key, the press is over all the same.
                onNodeWithTag("key").performTouchInput { moveTo(center) }
                up()
                pass(SETTLE_MS)
                assertEquals(0 to 0, taps to holds)
            }
        }
        stage(content = { Tapped(repeats = true) }) {
            down()
            pass(HELD)
            val fired = taps
            assertTrue(fired > 1)
            onNodeWithTag("key").performTouchInput { moveTo(Offset(width * 3f, height / 2f)) }
            pass(SETTLE_MS)
            assertEquals(fired, taps)
        }
    }

    @Test
    fun aScrollThatTakesTheFingerCancels() = listOf(false, true).forEach { repeats ->
        taps = 0
        stage(content = {
            Column(Modifier.height(SIDE * 2).verticalScroll(rememberScrollState())) {
                // Tall, so the finger scrolls well inside it.
                Tapped(modifier = Modifier.size(SIDE * 4), repeats = repeats, onHold = { holds++ })
            }
        }) {
            down()
            pass(SHORT)
            onNodeWithTag("key").performTouchInput { repeat(4) { moveBy(Offset(0f, -10f)) } }
            pass(SETTLE_MS)
            up()
            pass(SETTLE_MS)
            assertEquals(0 to 0, taps to holds, "repeats $repeats")
        }
    }

    @Test
    fun aTapInsideAScrollAndATappedRowIsTheKeysAlone() {
        var rows = 0
        stage(content = {
            Column(Modifier.height(SIDE * 2).verticalScroll(rememberScrollState())) {
                Row(Modifier.clickable { rows++ }) { Tapped() }
                Box(Modifier.size(SIDE * 4))
            }
        }) {
            onNodeWithTag("key").performTouchInput { click() }
            pass(SETTLE_MS)
            assertEquals(1 to 0, taps to rows)
        }
    }

    /** Dictate turns into Stop under the finger: the press goes on. */
    @Test
    fun aKeyRenamedUnderTheFingerStillTaps() {
        var name by mutableStateOf("Dictate")
        stage(content = { Tapped(name) }) {
            down()
            name = "Stop"
            pass(SHORT)
            up()
            pass(SHORT)
            assertEquals(1, taps)
        }
    }

    @Test
    fun aPictureWithANameSitsStillAndStillSaysIt() = stage(content = {
        KeyButton(NAME, "key", Modifier.size(SIDE).testTag("key"), onTap = null) {}
    }) {
        val rest = corner()
        down()
        pass(SHORT)
        assertEquals(rest, corner())
        pass(HELD)
        assertTrue(shows(NAME))
        up()
    }

    @Test
    fun aKeyboardFocusesWithARingAndEnterTapsHoldsAndRepeats() {
        stage(content = { Column { Tapped(onHold = { holds++ }); IconButton(Icons.log, "Log", "log", Modifier.testTag("icon")) { taps++ } } }) {
            val key = onNodeWithTag("key")
            fun rim() = key.captureToImage().toPixelMap()[0, 40]
            val rest = rim()
            key.requestFocus()
            pass(SHORT)
            assertNotEquals(rest, rim(), "no ring")
            key.performKeyInput { keyDown(Key.Enter); keyUp(Key.Enter) }
            pass(SHORT)
            assertEquals(1 to 0, taps to holds)
            assertNotEquals(rest, rim(), "Enter took the ring")
            // The keyboard's own repeats come as it is held.
            key.performKeyInput { keyDown(Key.Enter); advanceEventTime(SETTLE_MS); keyUp(Key.Enter) }
            pass(SHORT)
            assertEquals(1 to 1, taps to holds)
            onNodeWithTag("icon").requestFocus()
            onNodeWithTag("icon").performKeyInput { keyDown(Key.Spacebar); keyUp(Key.Spacebar) }
            pass(SHORT)
            assertEquals(2, taps)
        }
    }

    /** Whether [name] is drawn in a key of [side] dp of the screen. */
    private fun drawn(name: String, side: Dp, density: DsDensity, named: Boolean = true): Boolean {
        var ink = false
        stage(density = density, content = { Keys(named) { Tapped(name, Modifier.size(side / density.factor)) } }) {
            val pixels = onNodeWithTag("key").captureToImage().toPixelMap()
            ink = (0 until pixels.height).flatMap { y -> (0 until pixels.width).map { pixels[it, y] } }.toSet().size > 1
        }
        return ink
    }

    @Test
    fun aNameIsDrawnOnlyWithTheSwitchOnAndRoomOfTheScreenForIt() = DENSITIES.forEach { density ->
        val drawn = listOf(drawn(NAME, SIDE, density, named = false), drawn(NAME, SIDE, density), drawn(NAME, LEAST_NAMED, density), drawn(NAME, TOO_SMALL, density))
        assertEquals(listOf(false, true, true, false), drawn, "$density")
    }

    /** In mono a letter is 0.6 of the type: 48 dp hold eight at 10 dp, and nine only under the floor, at 8.9. */
    @Test
    fun aNameThatWouldBeUnderTheFloorIsDroppedAndAHoldSaysIt() {
        DENSITIES.forEach { density ->
            assertTrue(drawn("Fourteen", SIDE, density), "$density: 8 letters")
            assertTrue(!drawn(LONG, SIDE, density), "$density: 9 letters")
        }
        stage(density = DENSITIES.first(), content = { Keys(named = true) { Tapped(LONG) } }) {
            down()
            pass(HELD)
            assertTrue(shows(LONG))
            up()
        }
    }

    /** A long name takes a smaller font, not a wider key. */
    @Test
    fun aLongNameStaysInsideItsKey() = stage(content = {
        Keys(named = true) { Box(Modifier.width(SIDE)) { Tapped("Новая запись", Modifier.height(SIDE)) } }
    }) {
        assertTrue(onNodeWithTag("key").fetchSemanticsNode().size.width <= SIDE.value * 2 * DsDensity.NORMAL.factor + 1)
    }

    private companion object {
        const val NAME = "Share"
        const val LONG = "Dictation"
        val SIDE = 48.dp
        val LEAST_NAMED = 28.dp
        val TOO_SMALL = 27.dp
        const val SHORT = 200L

        // Past the desktop's long press, 500 ms.
        const val HELD = 700L
    }
}
