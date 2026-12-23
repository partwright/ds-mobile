package ds.reference

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.DsDensity
import ds.theme.DsTheme
import ds.theme.DsWindow
import ds.tokens.AllThemes
import ds.widgets.Field
import ds.widgets.IconButton
import ds.widgets.Knob
import ds.widgets.Rule
import ds.widgets.ICON_SQUARE
import ds.widgets.Select
import ds.widgets.TopBar
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/** What the one multiplier must do to targets and text, and must not do to hairlines. */
@OptIn(ExperimentalTestApi::class)
class DensityTest {
    @Test
    fun everythingTappedIsATargetHighAndWide() {
        val problems = DsDensity.entries.flatMap { density ->
            Section.entries.flatMap { group ->
                val small = mutableListOf<String>()
                stage(density = density, content = { Gallery(LOOKS.first().theme, LOOKS.first().scheme, group, density = density) }) {
                    val least = density.target * SCALE - 1
                    tapped().filter { it.size.height < least || it.size.width < least }.forEach { small += "$density $group: ${it.size} px, ${it.config}" }
                }
                small
            }
        }
        if (problems.isNotEmpty()) fail(problems.joinToString("\n"))
    }

    @Test
    fun aHairlineIsTheSamePixelsAtEveryDensity() {
        for (scale in listOf(1f, 1.5f, 2f, 2.625f, 2.8125f, 3f, 3.5f)) {
            for (density in DsDensity.entries) {
                stage(density = density, scale = scale, content = {
                    Column {
                        Rule(Modifier.testTag("rule"))
                        Box(Modifier.size(BOX).border(Ds.theme.shape.hairline, Ds.palette.text).testTag("box"))
                    }
                }) {
                    val expected = scale.roundToInt()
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
        stage(density = DsDensity.ROOMY, content = {
            DsTheme({ _, _ -> }, density = DsDensity.ROOMY) { Seen("nested", seen) }
            // What Android's popup and dialog do to the density.
            CompositionLocalProvider(LocalDensity provides Density(SCALE)) {
                DsWindow { Seen("window", seen) }
                DsTheme({ _, _ -> }, density = DsDensity.ROOMY) { Seen("nested in a window", seen) }
            }
        }) {}
        assertEquals(setOf(SCALE * DsDensity.ROOMY.factor), seen.values.toSet(), "$seen")
    }

    @Test
    fun theSystemFontScaleIsNotRead() {
        var sp = 0f
        stage(content = {
            CompositionLocalProvider(LocalDensity provides Density(SCALE, fontScale = 2f)) {
                DsTheme({ _, _ -> }, density = DsDensity.DENSE) { sp = with(LocalDensity.current) { Ds.type.micro.fontSize.toPx() } / SCALE }
            }
        }) {}
        assertEquals(LOOKS.first().theme.sizes.micro.value, sp, 0.001f)
    }

    @Test
    fun noTextIsUnderTen() = AllThemes.forEach {
        assertTrue(it.sizes.micro.value >= LEAST_TEXT && it.type.labelSize.value >= LEAST_TEXT, it.meta.name)
    }

    @Test
    fun aSelectIsCellsOnlyWhereTheyFit() {
        // Too long for a phone; short, and more of them than three.
        assertEquals(false, cells(Samples.cells[2], Width.PHONE.dp))
        assertEquals(true, cells(Samples.cells[2], Width.TABLET.dp))
        assertEquals(true, cells(listOf("1", "2", "3", "4", "5"), NARROW))
        val four = Samples.cells[1] + "Paper"
        assertEquals(true, cells(four, NARROW, DsDensity.DENSE))
        assertEquals(false, cells(four, NARROW, DsDensity.ROOMY))
    }

    /** The density changes while the app runs, and the constraints in pixels do not. */
    @Test
    fun aKnobFollowsAChangeOfDensity() {
        var density by mutableStateOf(DsDensity.ROOMY)
        stage(density = DsDensity.DENSE, width = Width.TABLET.dp, content = {
            DsTheme({ _, _ -> }, density = density) { Knob("Name") { Field("x", {}, "field", Modifier.testTag("control")) } }
        }) {
            fun beside() = onNodeWithTag("control").fetchSemanticsNode().boundsInRoot.left > onNodeWithText("NAME").fetchSemanticsNode().boundsInRoot.right
            assertEquals(false, beside(), "roomy, a tablet is too narrow for the label beside")
            density = DsDensity.DENSE
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(true, beside(), "dense, it is not")
            density = DsDensity.ROOMY
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(false, beside(), "and back")
        }
    }

    @Test
    fun anIconButtonsSquareIsOneSizeWithAWordAndWithout() = DsDensity.entries.forEach { density ->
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

    @Composable
    private fun Seen(name: String, into: MutableMap<String, Float>) {
        into[name] = LocalDensity.current.density
    }

    private companion object {
        const val SCALE = 2f
        const val LEAST_TEXT = 10f
        val NARROW = 320.dp
        val BOX = 20.dp
    }
}
