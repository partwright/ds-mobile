package ds.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.DsDensity
import ds.widgets.Back
import ds.widgets.Button
import ds.widgets.ButtonKind
import ds.widgets.CheckRow
import ds.widgets.Group
import ds.widgets.IconButton
import ds.widgets.Knob
import ds.widgets.Screen
import ds.widgets.Select
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Read above, tapped below: where a Screen puts its actions, and that nothing hides behind them. */
@OptIn(ExperimentalTestApi::class)
class ScreenTest {
    @Test
    fun theExamplesTargetsAreInTheMiddleTwoThirds() = DENSITIES.forEach { density ->
        stage(density = density, content = { InPhone { BackupScreen(WindowInsets(0, 0, 0, 0)) } }) {
            val back = onNodeWithContentDescription("Back").fetchSemanticsNode().id
            onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { it.id != back }.forEach {
                assertTrue(it.boundsInRoot.top >= PHONE / 6 && it.boundsInRoot.bottom <= PHONE * 5 / 6, "$density: ${it.config} at ${it.boundsInRoot}")
            }
            val secondary = box("backup-delete")
            val main = box("backup-run")
            assertTrue(secondary.bottom < main.top, "$density: the secondary actions stand above the main one")
            println("actions $density from %.3f to %.3f of the height".format(secondary.top / PHONE, main.bottom / PHONE))
        }
    }

    @Test
    fun longContentScrollsAboveTheActions() = DENSITIES.forEach { density ->
        stage(density = density, content = { InPhone { Long() } }) {
            val main = box("main")
            println("long $density main ends at %.3f of the height".format(main.bottom / PHONE))
            assertTrue(main.bottom <= PHONE * 5 / 6 && main.bottom > PHONE * 3 / 4, "$density: $main")
            reach("row-$LAST")
            mainClock.advanceTimeBy(SETTLE_MS)
            val last = box("row-$LAST")
            assertTrue(last.height > 0 && last.bottom <= box("second").top, "$density: the last row $last under the actions")
            assertEquals(main, box("main"), "$density: scrolling moved the actions")
        }
    }

    @Test
    fun theActionsRestOnTheKeyboard() = DENSITIES.forEach { density ->
        var keys by mutableStateOf(NO_KEYS)
        stage(density = density, content = {
            InPhone {
                Screen("Name", onBack = Back("back") {}, main = { Main() }, keyboard = WindowInsets(bottom = keys / Ds.density.factor)) { Rows(1) }
            }
        }) {
            val rest = box("main").bottom
            val ends = listOf(40, 80, 130, 200, 290).map {
                keys = it.dp
                mainClock.advanceTimeBy(SETTLE_MS)
                box("main").bottom
            }
            assertTrue(rest < ends[0] && ends[0] < ends[1] && ends[1] < ends[2], "$density: the way down is not smooth, $rest $ends")
            val top = PHONE - KEYBOARD_HEIGHT.value * 2
            assertTrue(ends.last() <= top && ends.last() > top - GAP, "$density: ${ends.last()} on a keyboard at $top")
            assertTrue(box("row-0").bottom <= box("main").top)
        }
    }

    /** A phone on its side, its keyboard open: no room for anything, and everything reached. */
    @Test
    fun aShortWindowScrollsWhole() = DENSITIES.forEach { density ->
        val height = SIDEWAYS
        val keys = SIDEWAYS_KEYS
        stage(density = density, width = Width.TABLET.dp, content = {
            InPhone(height) { Long(WindowInsets(bottom = keys / Ds.density.factor)) }
        }) {
            listOf("row-$LAST", "main").forEach {
                reach(it)
                mainClock.advanceTimeBy(SETTLE_MS)
                // The list is at its end; at 125 % it still stands under the keyboard, and a finger carries the whole screen.
                if (box(it).height == 0f) onNodeWithTag(STAGE).performTouchInput { swipe(Offset(centerX, UNDER_BAR), Offset(centerX, 0f)) }
                mainClock.advanceTimeBy(SETTLE_MS)
                val box = box(it)
                assertTrue(box.height > 0 && box.top >= 0 && box.bottom <= (height - keys).value * 2, "$density: $it at $box")
            }
        }
    }

    @Test
    fun theInsetsAreKeptClear() {
        stage(content = { InPhone { Long(insets = WindowInsets(left = 30, top = 80, right = 20, bottom = 400)) } }) {
            assertTrue(onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot.let { it.top >= 80 && it.left >= 30 })
            val main = box("main")
            assertTrue(main.left >= 30 && main.right <= Width.PHONE.dp.value * 2 - 20 && main.bottom <= PHONE - 400, "$main")
            assertTrue(box("row-0").left >= 30)
        }
    }

    @Test
    fun aGroupsRowsShareAHeightAndTakeTheTapAllOverIt() = DENSITIES.forEach { density ->
        stage(density = density, content = {
            Group("What") {
                CheckRow("Wi-Fi", true, "checkrow_wi_fi", Modifier.testTag("short")) {}
                CheckRow(Samples.check.long, true, "checkrow", Modifier.testTag("wrapped"), Samples.about.long) {}
                CheckRow("Deduplicate", true, "checkrow_deduplicate", Modifier.testTag("hinted"), hint = "Once.") {}
            }
        }) {
            assertEquals(1, listOf("short", "wrapped", "hinted").map { box(it).height }.distinct().size, "$density")
            val toggles = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().map { it.size.height }
            assertEquals(1, toggles.distinct().size, "$density: a target shorter than its row, $toggles")
        }
    }

    @Test
    fun aGroupEvensRowsHoldingASelect() = DENSITIES.forEach { density ->
        stage(density = density, content = {
            Group("What") {
                Knob("Scheme", Modifier.testTag("cells"), canFail = false) { Select(Samples.cells[1], "Dark", { it }, "select", Modifier.fillMaxWidth()) {} }
                Knob("Month", Modifier.testTag("dropdown"), Samples.about.long, canFail = false) { Select(Samples.months, "April", { it }, "select", Modifier.fillMaxWidth()) {} }
            }
        }) { assertEquals(box("cells").height, box("dropdown").height, "$density") }
    }

    /** A rotation starts the activity again, with nothing but what was saved. */
    @Test
    fun theGalleryKeepsItsChoicesOverARestart() {
        var registry = SaveableStateRegistry(null) { true }
        var up by mutableStateOf(true)
        var seen: Look? = null
        stage(content = { if (up) CompositionLocalProvider(LocalSaveableStateRegistry provides registry) { Reference { seen = it } } }) {
            fun tap(tag: String) {
                onNodeWithTag(tag).performClick()
                mainClock.advanceTimeBy(SETTLE_MS)
            }
            val look = LOOKS.last()
            listOf("look", "look-${look.theme.meta.name}-${look.scheme}", "density", "density-75", "INPUTS").forEach { tap(it) }
            val saved = registry.performSave()
            up = false
            mainClock.advanceTimeBy(SETTLE_MS)
            seen = null
            registry = SaveableStateRegistry(saved) { true }
            up = true
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(look, seen)
            onNodeWithText("${look.label} · Inputs · 75 %", substring = true).assertExists()
        }
    }

    /** A parent may ask any widget how high or wide it would be; a subcomposition crashes the app for it. */
    @Test
    fun everyWidgetAnswersItsParentsIntrinsicSize() {
        val parents = mapOf<String, @Composable (@Composable () -> Unit) -> Unit>(
            "height" to { Row(Modifier.height(IntrinsicSize.Min)) { Box(Modifier.weight(1f)) { it() } } },
            "width" to { Column(Modifier.width(IntrinsicSize.Min)) { it() } },
            "group" to { Group("What") { Column { it() } } },
            "group in height" to { Row(Modifier.height(IntrinsicSize.Min)) { Group("What", Modifier.weight(1f)) { Column { it() } } } },
            "group in width" to { Column(Modifier.width(IntrinsicSize.Min)) { Group("What") { Column { it() } } } },
        )
        val problems = SPECIMENS.flatMap { specimen ->
            parents.mapNotNull { (name, parent) ->
                runCatching { stage(content = { parent { Column { specimen.draw(this, 0) } } }) {} }.exceptionOrNull()?.let { "${specimen.name} in $name: ${it.message?.take(120)}" }
            }
        }
        assertEquals(emptyList(), problems)
    }

    /** What it answers is what it then takes: a row no higher than the control, nothing cut. */
    @Test
    fun aSelectsIntrinsicSizeIsItsSize() = DENSITIES.forEach { density ->
        stage(density = density, content = {
            Column {
                Row(Modifier.height(IntrinsicSize.Min).testTag("row")) { Select(Samples.cells[0], "S", { it }, "select", Modifier.testTag("select")) {} }
                Column(Modifier.width(IntrinsicSize.Max)) { Select(Samples.cells[0], "S", { it }, "select", Modifier.fillMaxWidth(), tag = { "cell-$it" }) {} }
            }
        }) {
            assertEquals(box("select").height, box("row").height, "$density")
            Samples.cells[0].forEach { onNodeWithTag("cell-$it").assertExists() }
        }
    }

    @Composable
    private fun InPhone(height: Dp = PHONE_HEIGHT, screen: @Composable () -> Unit) = Box(Modifier.height(height / Ds.density.factor)) { screen() }

    @Composable
    private fun Long(keyboard: WindowInsets = WindowInsets(0, 0, 0, 0), insets: WindowInsets = WindowInsets(0, 0, 0, 0)) = Screen(
        "Long",
        onBack = Back("back") {},
        state = { BasicText("State", style = Ds.type.value) },
        secondary = { IconButton(Icons.log, "Log", "iconbutton_log", Modifier.testTag("second"), "Log") {} },
        main = { Main() },
        insets = insets,
        keyboard = keyboard,
    ) { Rows(LAST + 1) }

    @Composable
    private fun Main() = Button("Go", "button_go", Modifier.testTag("main"), ButtonKind.PRIMARY) {}

    @Composable
    private fun Rows(count: Int) = Group("Rows") { repeat(count) { CheckRow("Row $it", false, "checkrow", Modifier.testTag("row-$it")) {} } }

    /** Scrolls [tag] into view: the scroll's animation runs only on an automatic clock. */
    private fun DesktopComposeUiTest.reach(tag: String) {
        mainClock.autoAdvance = true
        onNodeWithTag(tag).performScrollTo()
        mainClock.autoAdvance = false
    }

    private fun DesktopComposeUiTest.box(tag: String): Rect = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private companion object {
        val SIDEWAYS = 360.dp
        val SIDEWAYS_KEYS = 200.dp
        val PHONE = PHONE_HEIGHT.value * 2
        const val LAST = 29

        // In the list above the keyboard, on a phone on its side at 125 %.
        const val UNDER_BAR = 280f

        // The most that may stand between the actions and the keyboard, in pixels.
        const val GAP = 20
    }
}
