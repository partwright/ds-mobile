package ds.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.DsDensity
import ds.widgets.FloatingWindow
import ds.widgets.KeyButton
import ds.widgets.KeyPanel
import ds.widgets.KeyStrip
import ds.widgets.Keys
import ds.widgets.Swap
import ds.widgets.WindowPlace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a keyboard is built on: where its cells fall, what a finger does to them, on a clock the test moves. */
@OptIn(ExperimentalTestApi::class)
class KeyboardTest {
    // One pixel to a dp, so a box reads in dp of the screen.
    private fun screen(density: DsDensity = DsDensity.NORMAL, content: @Composable () -> Unit, test: DesktopComposeUiTest.() -> Unit) =
        stage(density = density, scale = 1f, content = content, test = test)

    private fun DesktopComposeUiTest.box(tag: String): Rect = onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().let { Rect(it.positionInRoot, Offset(it.positionInRoot.x + it.size.width, it.positionInRoot.y + it.size.height)) }

    private fun DesktopComposeUiTest.tap(tag: String) = press(tag, SHORT)
    private fun DesktopComposeUiTest.hold(tag: String) = press(tag, HOLD_MS)
    private fun DesktopComposeUiTest.press(tag: String, ms: Long) {
        onNodeWithTag(tag).performTouchInput { down(center) }
        mainClock.advanceTimeBy(ms)
        // From the stage: what was pressed may be gone, the offered in its place.
        onNodeWithTag(STAGE).performTouchInput { up() }
        // Past the wait for a second tap.
        settle()
    }

    /** On a 360 dp phone, two fixed 52 dp cells beside: 4 are square, 6 share, 12 stop at a target and scroll. */
    @Test
    fun aStripsCellsShareTheRoomDownToTheNarrowest() = listOf(DsDensity.NORMAL, DENSITIES.first()).forEach { density ->
        val widths = listOf(4 to 52f, 6 to 39.5f, 12 to 36f)
        widths.forEach { (count, width) ->
            var plates = setOf<Float>()
            screen(density, content = {
                KeyStrip(count, 52.dp, fixed = 2, fixedCell = { i, cell -> Box(Modifier.testTag("fixed-$i")); plates = plates + cell.plate.value }) { i, cell ->
                    Box(Modifier.testTag("cell-$i"))
                    plates = plates + cell.plate.value
                }
            }) {
                assertEquals(width, box("cell-0").width, 1f, "$count at $density")
                assertEquals(52f, box("cell-0").height)
                assertEquals(width + 2, box("cell-1").left - box("cell-0").left, 1f, "$count at $density")
                assertEquals(listOf(360f, 306f), listOf(box("fixed-1").right, box("fixed-0").right))
                assertEquals(52f, box("fixed-0").width)
                assertEquals(minOf(52 * 0.77f, width), plates.single(), 0.01f, "one plate for all")
            }
        }
    }

    @Test
    fun aStripLowerThanItsNarrowestStaysSquareAndAWiderNarrowestScrollsSooner() = screen(content = {
        Column {
            KeyStrip(16, 32.dp) { i, _ -> Box(Modifier.testTag("low-$i")) }
            KeyStrip(16, 52.dp, narrowest = 48.dp) { i, _ -> Box(Modifier.testTag("wide-$i")) }
            KeyStrip(16, 52.dp, narrowest = 10.dp) { i, _ -> Box(Modifier.testTag("thin-$i")) }
        }
    }) {
        assertEquals(listOf(32f, 48f, 33f), listOf("low-0", "wide-0", "thin-0").map { box(it).width })
    }

    @Test
    fun aStripScrolledUnderAFingerFiresNoKey() {
        var taps = 0
        screen(content = { KeyStrip(12, 52.dp, fixed = 1) { i, cell -> KeyButton("Key", "key", Modifier.testTag("cell-$i"), plate = cell.plate, onTap = { taps++ }) {} } }) {
            val was = box("cell-3").left
            onNodeWithTag("cell-3").performTouchInput {
                down(center)
                repeat(5) { moveBy(Offset(-12f, 0f)) }
            }
            settle()
            onNodeWithTag("cell-3").performTouchInput { up() }
            settle()
            assertTrue(box("cell-3").left < was, "it did not scroll")
            assertEquals(0, taps)
            tap("cell-6")
            assertEquals(1, taps)
        }
    }

    @Test
    fun aPanelsCellsAreOneSizeAndItScrollsPastItsHeight() = screen(DENSITIES.last(), content = {
        KeyPanel(9, 6, Modifier.height(120.dp).testTag("panel"), insets = WindowInsets(0, 0, 0, 20), above = { Box(Modifier.size(10.dp).testTag("above")) }) {
            if (it != 1) Box(Modifier.testTag("cell-$it"))
        }
    }) {
        // 360 less six gaps of 6 and one more, six across; the edge above, the bars below.
        assertEquals(53f, box("cell-0").width, 1f)
        assertEquals(listOf(52f, 6f, 23f), listOf(box("cell-0").height, box("cell-0").left, box("cell-0").top))
        assertEquals(58f, box("cell-6").top - box("cell-0").top)
        assertEquals(box("cell-2").left, box("cell-8").left, "a short row keeps the columns")
        onNodeWithTag("panel").performTouchInput {
            down(center)
            repeat(5) { moveBy(Offset(0f, -20f)) }
            up()
        }
        settle()
        assertTrue(box("above").top < 0f, "it did not scroll")
        assertEquals(0f, box("panel").top)
    }

    private fun windowed(start: WindowPlace, size: DpSize = DpSize(160.dp, 84.dp), stored: Boolean = true, test: DesktopComposeUiTest.(places: List<WindowPlace>, dragging: List<Boolean>) -> Unit) {
        var place by mutableStateOf(start)
        val moves = mutableListOf<WindowPlace>()
        val drags = mutableListOf<Boolean>()
        // 200 by 100 of it left free by the window and its 16 dp handle.
        screen(content = {
            Box(Modifier.size(360.dp, 200.dp)) {
                FloatingWindow(place, size, { moves += it; if (stored) place = it }, "window", handle = { drags += it; Box(Modifier.size(24.dp, 3.dp).testTag("grip")) }, onClose = {}) {
                    Box(Modifier.fillMaxSize().testTag("inside"))
                }
            }
        }) { test(moves, drags) }
    }

    private fun DesktopComposeUiTest.drag(by: List<Offset>, drop: Boolean = true) {
        onNodeWithContentDescription("Move").performTouchInput {
            down(center)
            // Out of the slop, which is not part of the move.
            moveBy(Offset(viewConfiguration.touchSlop, 0f))
            by.forEach { moveBy(it) }
            if (drop) up()
        }
        settle()
    }

    @Test
    fun aWindowFollowsTheFingerAndTellsItsPlaceOnceAtTheDrop() = windowed(WindowPlace(0.5f, 0.5f)) { moves, drags ->
        assertEquals(Offset(100f, 66f), box("inside").topLeft)
        drag(listOf(Offset(20f, 0f), Offset(30f, -20f)), drop = false)
        assertEquals(Offset(150f, 46f), box("inside").topLeft)
        assertEquals(true, drags.last())
        assertEquals(emptyList(), moves)
        onNodeWithContentDescription("Move").performTouchInput { up() }
        settle()
        assertEquals(listOf(WindowPlace(0.75f, 0.3f)), moves.toList())
        assertEquals(false, drags.last())
        assertEquals(Offset(150f, 46f), box("inside").topLeft, "it settled elsewhere")
        // The next one starts from there.
        drag(listOf(Offset(-50f, 20f)))
        assertEquals(Offset(100f, 66f), box("inside").topLeft)
    }

    @Test
    fun aWindowStaysInsideAndOneTooLargeIsCutAtTheEdge() {
        windowed(WindowPlace(0.5f, 0.5f)) { moves, _ ->
            drag(listOf(Offset(1000f, -1000f)))
            assertEquals(WindowPlace(1f, 0f), moves.single())
            assertEquals(Rect(200f, 16f, 360f, 100f), box("inside"))
        }
        windowed(WindowPlace(0.5f, 0.5f), DpSize(400.dp, 84.dp)) { moves, _ ->
            drag(listOf(Offset(40f, 10f)))
            assertEquals(0.5f, moves.single().x, "along a side with no room it stays")
            assertEquals(0f, box("inside").left)
            assertEquals(400f, box("inside").width, "cut, never shrunk")
        }
    }

    /** The cross takes a finger a target wide and leaves the content's touches alone. */
    @Test
    fun aWindowsCrossIsATargetAndItsContentKeepsItsOwnTouches() {
        var closed = 0
        var inside = 0
        screen(content = {
            Box(Modifier.size(360.dp, 200.dp)) {
                FloatingWindow(WindowPlace(0.5f, 0.5f), DpSize(160.dp, 84.dp), {}, "window", onClose = { closed++ }) {
                    KeyButton("Key", "key", Modifier.fillMaxSize().testTag("key"), onTap = { inside++ }) {}
                }
            }
        }) {
            assertEquals(36, onNodeWithContentDescription("Close").fetchSemanticsNode().size.width)
            onNodeWithTag("key").performTouchInput { click(Offset(width - 2f, 2f)) }
            settle()
            assertEquals(0 to 1, closed to inside)
            onNodeWithContentDescription("Close").performTouchInput { click(center) }
            settle()
            assertEquals(1 to 1, closed to inside)
        }
    }

    /** What the app does with a change, as coderote's layouts do it, and all it was told. */
    private val told = mutableListOf<String>()
    private var things by mutableStateOf(mapOf(0 to "a", 1 to "b"))
    private var count by mutableStateOf(4)

    @Composable
    private fun Swapped(movable: (Int) -> Boolean = { true }) = Swap(
        places = List(count) { it },
        at = things::get,
        offered = listOf("a", "b", "c") - things.values.toSet(),
        name = { it },
        event = "swap",
        onSwap = { a, b ->
            told += "$a-$b"
            things = things - a - b + listOfNotNull(things[a]?.let { b to it }, things[b]?.let { a to it })
        },
        onTakeOut = { told += "out $it"; things = things - it },
        onPut = { thing, to -> told += "$thing in $to"; things = things + (to to thing) },
        movable = movable,
        surface = { n, offers, cell -> KeyPanel(n, 4, insets = WindowInsets(0, 0, 0, 0), scrolls = false) { cell(it, Modifier.testTag(if (offers) "offer-$it" else "place-$it")) } },
    ) { thing, chosen -> Box(Modifier.testTag("$thing $chosen")) }

    private fun DesktopComposeUiTest.shows(tag: String) = onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun after(vararg told: String, act: () -> Unit) {
        this.told.clear()
        act()
        assertEquals(told.toList(), this.told.toList())
    }

    @Test
    fun aTapPicksUpAndTheNextTradesMovesOrLetsGo() = screen(content = { Swapped() }) {
        after { tap("place-0") }
        assertTrue(shows("a true"), "nothing shows it is picked up")
        after { tap("place-0") }
        assertTrue(shows("a false"), "not let go")
        after("0-1") { tap("place-0"); tap("place-1") }
        assertEquals(mapOf(1 to "a", 0 to "b"), things)
        after("1-3") { tap("place-1"); tap("place-3") }
        assertEquals(mapOf(3 to "a", 0 to "b"), things)
        assertTrue(shows("a false"))
    }

    @Test
    fun aHoldTakesOutAndAnEmptyPlaceTakesItBack() = screen(content = { Swapped() }) {
        after("out 1") { hold("place-1") }
        after { tap("place-1") }
        // The way back, then what stands nowhere.
        assertTrue(shows("offer-2") && !shows("offer-3") && !shows("place-0"))
        after { tap("offer-0") }
        assertTrue(shows("place-0"))
        after("b in 1") { hold("place-1"); tap("offer-1") }
        assertEquals(mapOf(0 to "a", 1 to "b"), things)
        // Taken out while picked up, it is not left in the hand.
        after("out 0") { tap("place-0"); hold("place-0") }
        after { tap("place-1") }
        assertTrue(shows("b true"))
    }

    @Test
    fun aPlaceThatIsGoneIsLetGoAndAFixedOneStays() = screen(content = { Swapped(movable = { it != 0 }) }) {
        after { tap("place-0"); hold("place-0") }
        assertTrue(shows("a false"))
        after { tap("place-1") }
        count = 1
        settle()
        count = 4
        things = mapOf(2 to "c")
        settle()
        after { tap("place-3") }
        count = 2
        settle()
        assertTrue(shows("place-0"), "still asking for a place that is gone")
    }

    @Test
    fun aKeyTakesTheAppsInkAccentAndWord() {
        val seen = mutableMapOf<String, Color>()
        var muted = Color.Unspecified
        var warn = Color.Unspecified
        screen(content = {
            muted = Ds.palette.muted
            warn = Ds.palette.warn
            Column(Modifier.background(Ds.palette.bg)) {
                Keys(named = true) {
                    KeyButton("Quiet", "key", Modifier.size(52.dp), ink = muted, onTap = {}) { seen["quiet"] = it }
                    KeyButton("Undo", "key", Modifier.size(52.dp), ink = muted, accent = warn, onTap = {}) { seen["accent"] = it }
                    KeyButton("Main", "key", Modifier.size(52.dp).testTag("filled"), filled = true, accent = warn, word = null, onTap = {}) { seen["filled"] = it }
                }
            }
        }) {
            assertEquals(muted, seen["quiet"])
            assertEquals(lerp(muted, warn, 0.7f), seen["accent"])
            assertEquals(LOOKS.first().palette.bg, seen["filled"])
            // All one colour: the fill, and no word on it.
            val pixels = onNodeWithTag("filled").captureToImage().toPixelMap()
            assertEquals(setOf(LOOKS.first().palette.text), (0 until 52).flatMap { y -> (0 until 52).map { pixels[it, y] } }.toSet())
        }
    }

    private companion object {
        const val SHORT = 100L
    }
}
