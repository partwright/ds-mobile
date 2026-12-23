package ds.reference

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import ds.theme.DsDensity
import ds.widgets.Button
import ds.widgets.CheckRow
import ds.widgets.Group
import ds.widgets.IconButton
import ds.widgets.Select
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What floats over the rows: a hint's card, a button's name, the reason it is off. */
@OptIn(ExperimentalTestApi::class)
class FloatsTest {
    @Test
    fun aHintOpensOnItsMarkAloneAndClosesThreeWays() {
        var flips = 0
        // What a window turns Escape and Android's Back into; the test scene has no window to do it.
        val back = DirectNavigationEventInput()
        stage(content = {
            val owner = checkNotNull(LocalNavigationEventDispatcherOwner.current)
            DisposableEffect(owner) {
                owner.navigationEventDispatcher.addInput(back)
                onDispose { owner.navigationEventDispatcher.removeInput(back) }
            }
            Group("What") { CheckRow("Deduplicate", true, "checkrow_deduplicate", hint = TEXT) { flips++ } }
        }) {
            val mark = onNodeWithContentDescription("What it means")
            mark.performClick()
            settle()
            assertTrue(shows(TEXT))
            assertEquals(0, flips, "the mark flipped the setting")
            runOnUiThread { back.backCompleted() }
            settle()
            assertTrue(!shows(TEXT), "Escape left it open")
            mark.performClick()
            settle()
            onNodeWithText("Deduplicate").performClick()
            settle()
            assertTrue(!shows(TEXT), "a tap elsewhere left it open")
            assertEquals(0, flips, "the closing tap flipped the setting")
        }
    }

    @Test
    fun aHintsCardKeepsInsideThePhoneAndClearOfItsMark() = DsDensity.entries.forEach { density ->
        stage(density = density, content = { CheckRow("Deduplicate", true, "checkrow_deduplicate", hint = Samples.explained.long) {} }) {
            onNodeWithContentDescription("What it means").performClick()
            settle()
            val card = onNodeWithText(Samples.explained.long).fetchSemanticsNode().boundsInWindow
            val mark = onNodeWithContentDescription("What it means").fetchSemanticsNode().boundsInWindow
            assertTrue(card.left > 0 && card.right < Width.PHONE.dp.value * 2, "$density: $card")
            assertTrue(card.top >= mark.bottom, "$density: $card over $mark")
        }
    }

    @Test
    fun aDropdownsListLeavesItsBoxInSight() {
        assertTrue(listed(above = FLUSH).let { (box, list) -> list.first >= box.second - EDGE_PX }, "over its box")
        assertTrue(listed(above = LOW).let { (box, list) -> list.second <= box.first + EDGE_PX }, "no room under, yet not above")
    }

    /** Top and bottom of a dropdown's box and of its open list, the box standing [above] down the window. */
    private fun listed(above: Dp): List<Pair<Float, Float>> {
        val months = Samples.months
        val seen = mutableListOf<Pair<Float, Float>>()
        stage(density = DsDensity.DENSE, content = {
            Column { Spacer(Modifier.height(above)); Select(months, months.first(), { it }, "select", Modifier.testTag("box")) {} }
        }) {
            onNodeWithTag("box").performClick()
            settle()
            val box = onNodeWithTag("box").fetchSemanticsNode().boundsInWindow
            // The list scrolls: what is cut off has no height here.
            val rows = months.map { onNodeWithTag(it).fetchSemanticsNode().boundsInWindow }.filter { it.height > 0 }
            seen += box.top to box.bottom
            seen += rows.minOf { it.top } to rows.maxOf { it.bottom }
        }
        return seen
    }

    @Test
    fun aLongPressSaysTheNameAndIsNoTap() {
        var taps = 0
        stage(content = { IconButton(Icons.share, "Share", "iconbutton_share", Modifier.testTag("icon")) { taps++ } }) {
            onNodeWithTag("icon").performTouchInput { down(center) }
            mainClock.advanceTimeBy(LONG_MS)
            assertTrue(shows("Share"))
            onNodeWithTag("icon").performTouchInput { up() }
            settle()
            assertEquals(0, taps, "the long press was a tap")
            assertTrue(shows("Share"), "gone before it could be read")
            mainClock.advanceTimeBy(LONG_MS)
            assertTrue(!shows("Share"), "still there")
            // Not performClick: on desktop that is a mouse, which then rests there.
            onNodeWithTag("icon").performTouchInput { click() }
            settle()
            assertEquals(1, taps)
            assertTrue(!shows("Share"), "a tap said the name")
        }
    }

    @Test
    fun aRestingPointerSaysTheNameAndAPassingOneDoesNot() = stage(content = {
        Column { IconButton(Icons.share, "Share", "iconbutton_share", Modifier.testTag("icon"), enabled = false) {} }
    }) {
        onNodeWithTag("icon").performMouseInput { enter(center) }
        mainClock.advanceTimeBy(PASSING_MS)
        assertTrue(!shows("Share"), "a passing pointer asked")
        mainClock.advanceTimeBy(LONG_MS)
        assertTrue(shows("Share"))
        onNodeWithTag("icon").performMouseInput { exit() }
        mainClock.advanceTimeBy(LONG_MS + SETTLE_MS)
        assertTrue(!shows("Share"), "still there")
        onNodeWithTag("icon").performMouseInput {
            enter(center)
            press()
            release()
        }
        mainClock.advanceTimeBy(LONG_MS)
        assertTrue(!shows("Share"), "the name covers what the click did")
    }

    @Test
    fun aDisabledButtonSaysWhyToATap() = stage(content = {
        Button("Restore", "button_restore", Modifier.testTag("off"), enabled = false, whyDisabled = TEXT) {}
    }) {
        onNodeWithTag("off").performClick()
        mainClock.advanceTimeBy(PASSING_MS)
        assertTrue(shows(TEXT))
        mainClock.advanceTimeBy(LONG_MS * 2)
        assertTrue(!shows(TEXT), "still there")
    }

    private fun DesktopComposeUiTest.settle() = mainClock.advanceTimeBy(SETTLE_MS)

    private fun DesktopComposeUiTest.shows(text: String): Boolean = onAllNodes(
        SemanticsMatcher("says $text") { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == text } },
    ).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val TEXT = "Each block is kept once."

        // Near the foot of the stage's window, 6000 dp high.
        val LOW = 5900.dp
        val FLUSH = 0.dp

        // The hairline the box and its list share.
        const val EDGE_PX = 2
        const val PASSING_MS = 200L

        // Past a long press, and past the reading of a short word.
        const val LONG_MS = 1500L
    }
}
