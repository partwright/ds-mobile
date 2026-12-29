package ds.reference

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ds.theme.Ds
import ds.theme.DsDensity
import ds.theme.DsTheme
import ds.theme.DsWindow
import ds.tokens.AllThemes
import ds.widgets.ActionRow
import ds.widgets.Button
import ds.widgets.Field
import ds.widgets.IconButton
import ds.widgets.Knob
import ds.widgets.Rule
import ds.widgets.ICON_SQUARE
import ds.widgets.Select
import ds.widgets.SelectRow
import ds.widgets.StepRow
import ds.widgets.TopBar
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.fail

/** What the one multiplier must do to targets and text, and must not do to hairlines. */
@OptIn(ExperimentalTestApi::class)
class DensityTest {
    @Test
    fun everythingTappedIsATargetHighAndWide() {
        val problems = DENSITIES.flatMap { density ->
            Section.entries.flatMap { group ->
                val small = mutableListOf<String>()
                // Scrolled, as a long section is higher than the stage.
                stage(density = density, content = { Gallery(LOOKS.first().theme, LOOKS.first().scheme, group, Modifier.verticalScroll(rememberScrollState()), density) }) {
                    val least = LEAST_TARGET * SCALE - 1
                    val tapped = tapped()
                    tapped.filter { it.size.height < least || it.size.width < least }.filterNot { inline(it) || airy(it, tapped) }
                        .forEach { small += "$density $group: ${it.size} px, ${it.config}" }
                }
                small
            }
        }
        if (problems.isNotEmpty()) fail(problems.joinToString("\n"))
    }

    /** A control in a row is lower than a target, and the row's air above and below it is its own. */
    @Test
    fun aRowsControlTakesTheTapInItsAir() = DENSITIES.forEach { density ->
        val events = mutableListOf<String>()
        stage(density = density, track = { event, _ -> events += event }, content = {
            Column {
                SelectRow("Size", listOf("S", "M"), "S", { it }, "cell") {}
                StepRow("Count", 1, 0..3, "step") {}
                ActionRow("Sync", "Once.", canFail = false) { Button("Go", "button", Modifier.testTag("button")) {} }
            }
        }) {
            val taps = listOf("M", "step_up", "button")
            val out = LEAST_TARGET * SCALE / 2 - SCALE
            taps.forEach { tag ->
                val at = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
                listOf(-out, out).forEach { y ->
                    onNodeWithTag(STAGE).performTouchInput { click(Offset(at.x, at.y + y)) }
                    mainClock.advanceTimeBy(SETTLE_MS)
                }
            }
            assertEquals(listOf("cell", "cell", "step", "step", "button", "button"), events, "$density")
        }
    }

    @Test
    fun aHairlineIsTheSamePixelsAtEveryDensity() {
        for (scale in listOf(0.4f, 1f, 1.5f, 2f, 2.625f, 2.8125f, 3f, 3.5f)) {
            for (density in DsDensity.ALL) {
                stage(density = density, scale = scale, content = {
                    Column {
                        Rule(Modifier.testTag("rule"))
                        Box(Modifier.size(BOX).border(Ds.theme.shape.hairline, Ds.palette.text).testTag("box"))
                    }
                }) {
                    val expected = scale.roundToInt().coerceAtLeast(1)
                    assertEquals(expected, onNodeWithTag("rule").fetchSemanticsNode().size.height, "rule at $density, $scale")
                    val pixels = onNodeWithTag("box").captureToImage().toPixelMap()
                    val middle = pixels.width / 2
                    val drawn = (0 until pixels.height / 2).count { pixels[middle, it] == pixels[middle, 0] }
                    assertEquals(expected, drawn, "border at $density, $scale")
                }
            }
        }
    }

    @Test
    fun aThemeInsideAThemeAndAWindowInsideOneKeepOneFactor() {
        val seen = mutableMapOf<String, Float>()
        stage(density = DENSITIES.last(), content = {
            DsTheme({ _, _ -> }, density = DENSITIES.last()) { Seen("nested", seen) }
            // What Android's popup and dialog do to the density.
            CompositionLocalProvider(LocalDensity provides Density(SCALE)) {
                DsWindow { Seen("window", seen) }
                DsTheme({ _, _ -> }, density = DENSITIES.last()) { Seen("nested in a window", seen) }
            }
        }) {}
        assertEquals(setOf(SCALE * DENSITIES.last().factor), seen.values.toSet(), "$seen")
    }

    @Test
    fun theSystemFontScaleIsNotRead() {
        var sp = 0f
        stage(content = {
            CompositionLocalProvider(LocalDensity provides Density(SCALE, fontScale = 2f)) {
                DsTheme({ _, _ -> }) { sp = with(LocalDensity.current) { Ds.type.micro.fontSize.toPx() } / SCALE }
            }
        }) {}
        assertEquals(LOOKS.first().theme.sizes.micro.value, sp, 0.001f)
    }

    @Test
    fun aDensityIsAPercentOnTheStepOfTheRange() {
        assertEquals((75..125 step 5).toList(), DsDensity.ALL.map { it.percent })
        listOf(0, 70, 77, 101, 130).forEach { assertFailsWith<IllegalArgumentException>("$it") { DsDensity(it) } }
    }

    /** The owner's numbers, at the floor and over it, in dp of the screen. */
    @Test
    fun aTargetAndAButtonGrowInProportionDownToTheFloor() {
        fun screen(percent: Int) = DsDensity(percent).let { (it.target.value * it.factor) to (it.button.value * it.factor) }
        mapOf(75 to (36f to 36f), 80 to (36f to 38.4f), 90 to (39.6f to 43.2f), 100 to (44f to 48f), 125 to (55f to 60f)).forEach { (percent, sizes) ->
            assertEquals(sizes.first, screen(percent).first, 0.01f, "target at $percent")
            assertEquals(sizes.second, screen(percent).second, 0.01f, "button at $percent")
        }
    }

    /** Whatever the theme: an app's own may be set smaller than the library's. */
    @Test
    fun noTextIsUnderTheFloor() {
        val small = AllThemes.first().let { it.copy(sizes = it.sizes.copy(micro = SMALL), type = it.type.copy(labelSize = SMALL)) }
        (AllThemes + small).forEach { theme ->
            DsDensity.ALL.forEach { density ->
                stage(content = {
                    DsTheme({ _, _ -> }, theme, density = density) {
                        with(LocalDensity.current) {
                            listOf(Ds.type.value, Ds.type.micro, Ds.type.label, Ds.type.title).forEach {
                                assertTrue(it.fontSize.toPx() / SCALE >= LEAST_TEXT - 0.001f, "${theme.meta.name} at $density: ${it.fontSize}")
                            }
                        }
                    }
                }) {}
            }
        }
    }

    /** On the two narrow phones: the words over the action where the width runs out, beside it where not. */
    @Test
    fun aRowsActionGoesUnderItsTextWhereTheWidthRunsOut() {
        val under = mapOf(
            (NARROW to 125) to true, (NARROW to 110) to true, (NARROW to 100) to false,
            (Width.PHONE.dp to 125) to true, (Width.PHONE.dp to 120) to false, (Width.PHONE.dp to 100) to false,
        )
        under.forEach { (at, expected) ->
            val (width, percent) = at
            stage(density = DsDensity(percent), width = width, content = {
                ActionRow("Install tools", "Once.", error = "Failed") { Button("Install", "button_install", Modifier.testTag("action")) {} }
            }) {
                fun box(text: String) = onNodeWithText(text).fetchSemanticsNode().boundsInRoot
                val action = onNodeWithTag("action").fetchSemanticsNode().boundsInRoot
                assertEquals(expected, action.top >= box("Once.").bottom, "$width at $percent %")
                if (expected) assertTrue(box("Failed").top >= action.bottom, "$width at $percent %: the error over the action")
            }
        }
    }

    /** Four across, as the reference and a Screen lay them: they wrap, and each keeps its word's whole room. */
    @Test
    fun fourIconButtonsKeepTheirRoom() = listOf(NARROW, Width.PHONE.dp).forEach { width ->
        DENSITIES.forEach { density ->
            stage(density = density, width = width, content = {
                Side { FOUR.forEach { IconButton(Icons.log, it, "log", Modifier.testTag(it), it) {} } }
            }) {
                val boxes = FOUR.map { onNodeWithTag(it).fetchSemanticsNode() }
                boxes.forEach {
                    assertEquals(CELL_DP * density.factor * SCALE, it.size.width.toFloat(), 1f, "$width, $density: squeezed")
                    assertTrue(it.boundsInRoot.left >= 0 && it.boundsInRoot.right <= width.value * SCALE, "$width, $density: off the screen, ${it.boundsInRoot}")
                }
            }
        }
    }

    @Test
    fun aSelectIsCellsOnlyWhereTheyFit() {
        // Too long for a phone; short, and more of them than three: a menu at any width.
        assertEquals(false, cells(Samples.cells[2], Width.PHONE.dp))
        assertEquals(true, cells(Samples.cells[2], Width.TABLET.dp))
        assertEquals(false, cells(listOf("1", "2", "3", "4"), Width.TABLET.dp))
        assertEquals(true, cells(listOf("1", "2", "3"), NARROW, DENSITIES.last()))
    }

    /** The density changes while the app runs, and the constraints in pixels do not. */
    @Test
    fun aKnobFollowsAChangeOfDensity() {
        var density by mutableStateOf(DENSITIES.last())
        stage(density = DENSITIES.first(), width = Width.TABLET.dp, content = {
            DsTheme({ _, _ -> }, density = density) { Knob("Name") { Field("x", {}, "field", Modifier.testTag("control")) } }
        }) {
            fun beside() = onNodeWithTag("control").fetchSemanticsNode().boundsInRoot.left > onNodeWithText("NAME").fetchSemanticsNode().boundsInRoot.right
            assertEquals(false, beside(), "at 125 %, a tablet is too narrow for the label beside")
            density = DENSITIES.first()
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(true, beside(), "at 75 %, it is not")
            density = DENSITIES.last()
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(false, beside(), "and back")
        }
    }

    @Test
    fun anIconButtonsSquareIsOneSizeWithAWordAndWithout() = DENSITIES.forEach { density ->
        stage(density = density, content = {
            Row {
                IconButton(Icons.share, "Share", "share", Modifier.testTag("word"), "Share") {}
                IconButton(Icons.share, "Share", "share", Modifier.testTag("alone")) {}
            }
            TopBar("Backup", onBack = null) { IconButton(Icons.share, "Share", "share", Modifier.testTag("bar")) {} }
        }) {
            val square = onNodeWithTag(ICON_SQUARE, useUnmergedTree = true).fetchSemanticsNode().size
            val (alone, bar) = listOf("alone", "bar").map { onNodeWithTag(it).fetchSemanticsNode().size }
            assertEquals(square, alone, "$density")
            assertEquals(square, bar, "$density: the same in a bar")
        }
    }

    private fun cells(options: List<String>, width: Dp, density: DsDensity = DsDensity.NORMAL): Boolean {
        var cells = false
        stage(density = density, width = width, content = { Select(options, options[0], { it }, "select") {} }) {
            cells = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).fetchSemanticsNodes().size == options.size
            if (!cells) {
                onNode(hasClickAction()).performClick()
                mainClock.advanceTimeBy(SETTLE_MS)
                assertEquals(options.size, onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).fetchSemanticsNodes().size)
            }
        }
        return cells
    }

    private fun DesktopComposeUiTest.tapped(): List<SemanticsNode> = onAllNodes(
        SemanticsMatcher("takes a tap") { it.config.getOrNull(SemanticsActions.OnClick) != null },
    ).fetchSemanticsNodes()

    /** A link in a sentence is as high as its line. The key is the library's own, internal to it. */
    private fun inline(node: SemanticsNode) = node.config.any { it.key.name == "LinkTestMarker" }

    /** A row's control, [KNOB_HIGH_SHARE] of a target, with nothing else to tap in the rest of it. */
    private fun airy(node: SemanticsNode, tapped: List<SemanticsNode>): Boolean {
        val least = LEAST_TARGET * SCALE
        if (node.size.height < least * KNOB_HIGH_SHARE - 1 || node.size.width < least * KNOB_HIGH_SHARE - 1) return false
        val box = node.boundsInRoot
        val target = Rect(box.center, maxOf(least, box.height) / 2 - 1).let { Rect(minOf(it.left, box.left + 1), it.top, maxOf(it.right, box.right - 1), it.bottom) }
        return tapped.none { it.id != node.id && it.boundsInRoot.overlaps(target) }
    }

    @Composable
    private fun Seen(name: String, into: MutableMap<String, Float>) {
        into[name] = LocalDensity.current.density
    }

    private companion object {
        const val SCALE = 2f
        const val LEAST_TEXT = 9f
        const val LEAST_TARGET = 36f

        // The library's, private to it.
        const val KNOB_HIGH_SHARE = 0.8f

        // The library's CELL, internal to it.
        const val CELL_DP = 77f
        val FOUR = listOf("Restore", "Share", "Bookmarked", "Delete")
        val NARROW = 320.dp
        val SMALL = 5.sp
        val BOX = 20.dp
    }
}
