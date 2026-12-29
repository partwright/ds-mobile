package ds.reference

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import ds.theme.Ds
import ds.widgets.ActionRow
import ds.widgets.CheckRow
import ds.widgets.FieldRow
import ds.widgets.Fold
import ds.widgets.Folds
import ds.widgets.Group
import ds.widgets.Hint
import ds.widgets.Knob
import ds.widgets.LinkRow
import ds.widgets.LocalFound
import ds.widgets.ManyRow
import ds.widgets.Said
import ds.widgets.SelectRow
import ds.widgets.StepRow
import ds.widgets.Tone
import ds.widgets.found
import ds.widgets.rememberFolds
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The rows of a settings screen: how high, what moves as one opens, and where a search lands. */
@OptIn(ExperimentalTestApi::class)
class RowTest {
    private val looks = LOOKS.distinctBy { it.theme.meta.name }

    /** One line of value, one of micro, space1 above and below: coderote's Agent tools line. */
    @Test
    fun aRowIsNoHigherThanItsTwoLinesAndNoLowerThanTheLeast() = looks.forEach { look ->
        DENSITIES.forEach { density ->
            var space = 0f
            stage(look, density, content = {
                space = Ds.space.space1.value * density.factor * SCALE
                Column {
                    BasicText("Name", Modifier.testTag("value"), style = Ds.type.value)
                    BasicText("Note", Modifier.testTag("micro"), style = Ds.type.micro)
                    LinkRow("Name", "row", Modifier.testTag("bare")) {}
                    LinkRow("Name", "row", Modifier.testTag("words"), Said.Words("Note"), Said.Words("2000 lines")) {}
                    LinkRow("Name", "row", Modifier.testTag("tag"), Said.Tag("No key", Tone.WARN), Said.Tag("Failed", Tone.DANGER)) {}
                    Fold("Name", "row", Folds(), Modifier.testTag("fold"), Said.Words("Note"), Said.Tag("On", Tone.OK)) {}
                }
            }) {
                val lines = box("value").height + box("micro").height + 2 * space
                val target = density.target.value * ROW_SHARE * density.factor * SCALE
                // A name alone and a name with a note share one height.
                val most = maxOf(lines, target)
                listOf("bare", "words", "tag", "fold").forEach {
                    val high = box(it).height
                    println("row ${look.label} ${density.percent} %% $it %.1f dp, at most %.1f, the least %.1f".format(high / SCALE, most / SCALE, target / SCALE))
                    assertTrue(high <= most + ROUNDING, "${look.label} ${density.percent} % $it: $high over $most px")
                    assertTrue(high >= target - ROUNDING, "${look.label} ${density.percent} % $it: $high under a row's least, $target px")
                }
            }
        }
    }

    @Test
    fun aNoteIsCutAtTwoLinesAndWholeWithoutALimit() {
        val said = listOf(Said.Words(Samples.explained.long), Said.Tag(Samples.explained.long, Tone.WARN))
        stage(content = {
            Column {
                said.forEachIndexed { i, note ->
                    LinkRow("Name", "row", Modifier.testTag("whole $i"), note, noteLines = Int.MAX_VALUE) {}
                    LinkRow("Name", "row", Modifier.testTag("link $i"), note) {}
                    Fold("Name", "row", Folds(), Modifier.testTag("fold $i"), note) {}
                }
                LinkRow("Name", "row", Modifier.testTag("two"), Said.Words("one\ntwo")) {}
            }
        }) {
            said.indices.forEach { i ->
                val high = box("two").height
                assertTrue(box("whole $i").height > high * 2, "$i: whole")
                listOf("link", "fold").forEach { assertEquals(high, box("$it $i").height, ROUNDING, "$it $i") }
            }
        }
    }

    @Test
    fun openingMovesOnlyWhatIsBelowAndClosesTheOther() = listOf(true, false).forEach { grouped ->
        val folds = Folds()
        stage(content = { if (grouped) Group("Three") { Three(folds) } else Column { Three(folds) } }) {
            val shut = boxes()
            // One row wraps, and the others stay as low as their own words.
            assertTrue(shut.getValue("a").height < shut.getValue("c").height, "$shut")
            tap("b")
            val open = boxes()
            assertEquals(shut["a"], open["a"], "above")
            assertEquals(shut["b"], open["b"], "the row itself")
            assertEquals(shut.getValue("c").height, open.getValue("c").height, "the row below keeps its height")
            val body = box("body-b")
            assertTrue(body.top >= open.getValue("b").bottom && body.bottom <= open.getValue("c").top, "the open part is between them: $body, $open")
            tap("c")
            assertEquals("c", folds.open)
            assertTrue(onAllNodes(hasTestTag("body-b")).fetchSemanticsNodes().isEmpty(), "its controls are gone")
            tap("c")
            assertEquals(null, folds.open)
            assertEquals(shut, boxes(), "shut again, as it was")
        }
    }

    /** One, under the label: rows are divided by their own air. */
    @Test
    fun aGroupDrawsOneHairlineWhereItStarts() = stage(content = { Group("Three") { Three(Folds("a")) } }) {
        val pixels = onNodeWithTag(STAGE).captureToImage().toPixelMap()
        val look = LOOKS.first().palette
        val lines = (0 until pixels.height).filter { pixels[0, it] == look.line || pixels[0, it] == look.lineSoft }
        val top = box("a").top.toInt()
        assertEquals(listOf(top - 2, top - 1), lines)
    }

    /** A row closed above by a tap below may carry the tapped one off the top. */
    @Test
    fun theTappedRowStaysOnScreen() {
        val scroll = ScrollState(0)
        stage(content = {
            Box(Modifier.height(VIEW).testTag("view")) {
                Column(Modifier.verticalScroll(scroll)) {
                    val folds = rememberFolds("a")
                    Fold("a", "fold", folds, Modifier.testTag("a")) { Box(Modifier.height(VIEW * 3)) }
                    listOf("b", "c").forEach { Fold(it, "fold", folds, Modifier.testTag(it)) { Box(Modifier.height(VIEW * 3)) } }
                }
            }
        }) {
            scroll.dispatchRawDelta(Float.MAX_VALUE)
            mainClock.advanceTimeBy(SETTLE_MS)
            tap("c")
            assertTrue(box("c").top >= box("view").top && box("c").bottom <= box("view").bottom, "${box("c")} in ${box("view")}")
        }
    }

    @Test
    fun aSearchedRowIsScrolledToAndRaisedAndAFoldOpens() {
        val rows = listOf<Pair<String, @Composable () -> Unit>>(
            "Knob" to { Knob("Knob") {} },
            "CheckRow" to { CheckRow("CheckRow", true, "row") {} },
            "Described" to { CheckRow("Described", true, "row", description = "Once.") {} },
            "SelectRow" to { SelectRow("SelectRow", listOf("S", "M"), "S", { it }, "row") {} },
            "Menu" to { SelectRow("Menu", Samples.months, "March", { it }, "row") {} },
            "ManyRow" to { ManyRow("ManyRow", Samples.months, listOf("March"), { it }, "row") {} },
            "FieldRow" to { FieldRow("FieldRow", "", {}, "row") },
            "StepRow" to { StepRow("StepRow", 1, 0..3, "row") {} },
            "ActionRow" to { ActionRow("ActionRow", "Once.") {} },
            "LinkRow" to { LinkRow("LinkRow", "row") {} },
            // By a key of its own, and not by the name it shows.
            "fold_key" to { Fold("LinkRow", "row", rememberFolds(), key = "fold_key") { BasicText("inside", Modifier.testTag("inside")) } },
            "own" to { BasicText("An app's own", Modifier.fillMaxWidth().found("own")) },
        )
        looks.forEach { look ->
            rows.forEach { (key, _) ->
                stage(look, content = {
                    CompositionLocalProvider(LocalFound provides key) {
                        Box(Modifier.height(VIEW).testTag("view")) {
                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                Box(Modifier.height(VIEW * 3))
                                rows.forEach { (name, row) -> Box(Modifier.testTag("at-$name")) { row() } }
                                Box(Modifier.height(VIEW * 3))
                            }
                        }
                    }
                }) {
                    val view = box("view")
                    val row = box("at-$key")
                    assertTrue(row.height > 0 && row.top >= view.top - ROUNDING && row.bottom <= view.bottom + ROUNDING, "$key at $row, seen $view")
                    val pixels = onNodeWithTag("view").captureToImage().toPixelMap()
                    val raised = (0 until pixels.height).filter { pixels[0, it] == look.palette.surfaceHover }
                    val hairlines = 2 * SCALE
                    assertTrue(abs(raised.size - row.height) <= hairlines, "$key alone is raised: ${raised.size} of ${row.height} px")
                    assertEquals(key == "fold_key", onAllNodes(hasTestTag("inside")).fetchSemanticsNodes().isNotEmpty())
                }
            }
        }
    }

    @Test
    fun aLongStateLeavesTheNameHalfTheRow() = DENSITIES.forEach { density ->
        stage(density = density, width = NARROW, content = {
            LinkRow("Name", "row", Modifier.testTag("row"), state = Said.Tag(Samples.tag.long, Tone.WARN)) {}
        }) {
            val row = box("row")
            val name = onNodeWithTag("row", useUnmergedTree = true).fetchSemanticsNode().children.first { "Name" in it.config.toString() }.boundsInRoot
            assertTrue(name.width > 0 && name.height < row.height / 2, "${density.percent} %: the name is on one line, $name in $row")
        }
    }

    /** The words long enough that no row stands at its least height. */
    @Test
    fun anActionThatCannotFailKeepsNoLineAndItsDetailsStillShow() {
        var error by mutableStateOf<String?>(null)
        stage(content = {
            Column {
                Box(Modifier.testTag("kept")) { ActionRow("Name", Samples.why.long, canFail = true) {} }
                Box(Modifier.testTag("plain")) { ActionRow("Name", Samples.why.long, canFail = false, error = error) {} }
                ActionRow("Name", "Why", canFail = false, details = { BasicText("details", Modifier.testTag("details")) }) {}
                BasicText("Why", Modifier.testTag("micro"), style = Ds.type.micro)
            }
        }) {
            val line = box("micro").height
            assertEquals(box("kept").height - line, box("plain").height)
            assertTrue(box("details").height > 0)
            error = "Too short."
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(box("kept").height, box("plain").height, "an error brings the line back")
        }
    }

    /** Its "?" ends the description, in the row's own air. */
    @Test
    fun aHintEndsTheLineAndRaisesNothing() = DENSITIES.forEach { density ->
        stage(density = density, content = {
            Column {
                CheckRow("Plain", true, "row", Modifier.testTag("plain"), "Once.") {}
                CheckRow("Hinted", true, "row", Modifier.testTag("hinted"), "Once.", hint = { Hint("More.", "hint", Modifier.testTag("mark")) }) {}
            }
        }) {
            assertEquals(box("plain").height, box("hinted").height, ROUNDING, "${density.percent} %")
            assertTrue(box("mark").center.x < box("hinted").center.x, "${density.percent} %: beside the words")
        }
    }

    @Composable
    private fun Three(folds: Folds) = listOf("a" to "Short", "b" to "Short", "c" to Samples.about.long).forEach { (key, note) ->
        Fold(key, "fold", folds, Modifier.testTag(key), Said.Words(note)) { Box(Modifier.fillMaxWidth().height(OPEN).testTag("body-$key")) }
    }

    private fun DesktopComposeUiTest.boxes() = listOf("a", "b", "c").associateWith { box(it) }

    private fun DesktopComposeUiTest.box(tag: String): Rect = onNodeWithTag(tag).fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }

    private fun DesktopComposeUiTest.tap(tag: String) {
        onNodeWithTag(tag).performClick()
        mainClock.advanceTimeBy(SETTLE_MS)
    }

    private companion object {
        const val SCALE = 2f
        const val ROW_SHARE = 1.2f

        // Each of a row's four parts is rounded to a pixel on its own.
        const val ROUNDING = 2f
        val NARROW = 320.dp
        val OPEN = 100.dp
        val VIEW = 300.dp
    }
}
