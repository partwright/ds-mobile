package ds.reference

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import ds.theme.DsDensity
import ds.widgets.Back
import ds.widgets.Button
import ds.widgets.ButtonKind
import ds.widgets.CheckRow
import ds.widgets.Field
import ds.widgets.Hint
import ds.widgets.IconButton
import ds.widgets.Select
import ds.widgets.Tabs
import ds.widgets.Tag
import ds.widgets.Textarea
import ds.widgets.Tone
import ds.widgets.TopBar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Contrast, by WCAG's ratio, measured on what is drawn in every look. */
@OptIn(ExperimentalTestApi::class)
class ColourTest {
    @Test
    fun aControlsEdgeStandsOutFromTheSheet() = LOOKS.forEach { look ->
        val ink = look.palette
        listOf("secondary" to ink.muted, "danger" to ink.danger, "primary" to ink.text).forEach { (name, edge) ->
            val ratio = ratio(edge, ink.bg)
            println("edge ${look.label} $name %.2f".format(ratio))
            assertTrue(ratio >= EDGE, "${look.label}: $name edge $ratio")
        }
    }

    /** The row a search found, which is raised. */
    @Test
    fun wordsReadOnTheRaisedGround() = LOOKS.forEach { look ->
        val ink = look.palette
        listOf("text" to ink.text, "muted" to ink.muted, "ok" to ink.ok, "warn" to ink.warn, "danger" to ink.danger).forEach { (name, colour) ->
            val ratio = ratio(colour, ink.surfaceHover)
            println("raised ${look.label} $name %.2f".format(ratio))
            assertTrue(ratio >= TEXT, "${look.label}: $name on raised at $ratio")
        }
    }

    /** A state's word reads on its tint, and on the sheet where it has none. */
    @Test
    fun aTagReadsInEveryTone() = LOOKS.forEach { look ->
        val tones = listOf(null) + Tone.entries
        stage(look, content = { Column { tones.forEach { Tag("Failed", Modifier.testTag("$it"), it) } } }) {
            tones.forEach {
                val drawn = onNodeWithTag("$it").colours()
                val reads = ratio(drawn.ground, drawn.words)
                println("tag ${look.label} $it %.2f".format(reads))
                assertTrue(reads >= TEXT, "${look.label}: $it reads at $reads")
            }
        }
    }

    /** A placeholder is read, so it is no fainter than any other words. */
    @Test
    fun aPlaceholderReads() = LOOKS.forEach { look ->
        stage(look, content = {
            Column {
                Field("", {}, "field", Modifier.testTag("field"), placeholder = "Name")
                Textarea("", {}, "area", Modifier.testTag("area"), placeholder = "Name")
            }
        }) {
            assertEquals(2, onAllNodes(hasText("Name")).fetchSemanticsNodes().size, "read aloud too")
            listOf("field", "area").forEach {
                val drawn = onNodeWithTag(it).colours()
                val reads = ratio(drawn.ground, drawn.words)
                println("placeholder ${look.label} $it %.2f".format(reads))
                assertTrue(reads >= TEXT, "${look.label}: $it, a placeholder reads at $reads")
            }
        }
    }

    /** The press shows on every widget in every look, and what it says stays readable under it. */
    @Test
    fun aPressInvertsAndStaysReadable() = LOOKS.forEach { look ->
        stage(look, content = {
            Column {
                ButtonKind.entries.forEach { Button("Install", "button_install", Modifier.testTag(it.name), kind = it) {} }
                Button("Install", "button_install", Modifier.testTag("DISABLED"), enabled = false, whyDisabled = "Later") {}
                IconButton(Icons.share, "Share", "iconbutton_share", Modifier.testTag("IconButton"), word = "Share") {}
                Hint("Once.", "hint", Modifier.testTag("Hint"))
                CheckRow("Wi-Fi", true, "checkrow_wi_fi", Modifier.testTag("CheckRow")) {}
                Select(listOf("Light", "Dark"), "Light", { it }, "select", tag = { "cell-$it" }) {}
                Tabs(listOf("General", "About"), "General", { it }, "tabs") {}
                TopBar("Backup", onBack = Back("back") {}, back = "Back")
            }
        }) {
            val tags = ButtonKind.entries.map { it.name } + listOf("DISABLED", "IconButton", "CheckRow", "cell-Light", "cell-Dark", "General", "About")
            (tags.map { it to onNodeWithTag(it) } + ("back" to onNodeWithContentDescription("Back"))).forEach { (tag, node) ->
                val rest = node.colours()
                node.performTouchInput { down(Offset(width / 2f, height / 2f)) }
                mainClock.advanceTimeBy(SETTLE_MS)
                val pressed = node.colours()
                node.performTouchInput { up() }
                mainClock.advanceTimeBy(SETTLE_MS)
                val shows = ratio(rest.ground, pressed.ground)
                val reads = ratio(pressed.ground, pressed.words)
                println("press ${look.label} $tag ground %.2f words %.2f".format(shows, reads))
                assertTrue(shows >= EDGE, "${look.label}: $tag, the press shows at $shows")
                assertTrue(reads >= TEXT, "${look.label}: $tag, pressed words read at $reads")
                assertTrue(node.colours().ground == rest.ground, "${look.label}: $tag stayed inverted")
            }
        }
    }

    /** The field being typed in is told from the others by its edge's colour and its thickness. */
    @Test
    fun theFieldTypedInHasAThickerEdge() = LOOKS.forEach { look ->
        val ink = look.palette
        val edges = mapOf("field" to ink.text, "failed" to ink.danger, "area" to ink.text)
        stage(look, content = {
            Column {
                Field("x", {}, "field", Modifier.testTag("field"))
                Field("x", {}, "field", Modifier.testTag("failed"), error = "No")
                Textarea("x", {}, "textarea", Modifier.testTag("area"))
            }
        }) {
            edges.forEach { (tag, typed) ->
                val rest = onNodeWithTag(tag).edge(ink.bg)
                onNodeWithTag(tag).performTouchInput { click(Offset(width / 2f, height / 4f)) }
                mainClock.advanceTimeBy(SETTLE_MS)
                val edge = onNodeWithTag(tag).edge(ink.bg)
                assertEquals(rest.size * 2, edge.size, "${look.label}: $tag")
                assertEquals(setOf(typed), edge.toSet(), "${look.label}: $tag")
            }
            assertEquals(setOf(ink.muted), onNodeWithTag("field").edge(ink.bg).toSet(), "${look.label}: left, yet marked")
        }
    }

    /** The inversion swaps the fill and the edge, both ink: held, the box would be gone and the words left bare. */
    @Test
    fun aHeldPrimaryKeepsItsBox() = LOOKS.forEach { look ->
        val ink = look.palette
        stage(look, content = { Button("Install", "button_install", Modifier.testTag("primary"), kind = ButtonKind.PRIMARY) {} }) {
            val node = onNodeWithTag("primary")
            node.performTouchInput { down(Offset(width / 2f, height / 2f)) }
            mainClock.advanceTimeBy(SETTLE_MS)
            val ground = node.colours().ground
            assertTrue(ratio(ground, ink.bg) < SAME, "${look.label}: held, the fill is $ground")
            val edge = node.edge(ground)
            assertEquals(HAIRLINE, edge.size, "${look.label}: $edge")
            assertEquals(setOf(ink.text), edge.toSet(), look.label)
        }
    }

    /** A strip that wraps is still a strip: a hairline under each line, not under the last alone. */
    @Test
    fun everyLineOfTabsHasItsRule() = DsDensity.entries.forEach { density ->
        stage(density = density, content = { Column { Tabs(Samples.tabs[2], Samples.tabs[2][0], { it }, "tabs") {} } }) {
            val lines = Samples.tabs[2].map { onNodeWithTag(it).fetchSemanticsNode().boundsInRoot.bottom.toInt() }.distinct()
            assertTrue(lines.size > 1, "the sample fits one line")
            val pixels = onNodeWithTag(STAGE).captureToImage().toPixelMap()
            lines.forEach { under ->
                val rule = (0 until pixels.width).map { pixels[it, under] }.toSet()
                assertEquals(setOf(LOOKS.first().palette.line), rule, "$density: under $under of $lines")
            }
        }
    }

    /** The frame may round, the bar of an end cell may not lose its corner to it. */
    @Test
    fun theChosenBarIsWholeInEveryCell() = LOOKS.forEach { look ->
        val options = Samples.cells[1]
        options.forEach { chosen ->
            stage(look, content = { Select(options, chosen, { it }, "select", Modifier.fillMaxWidth()) {} }) {
                val pixels = onNodeWithTag(chosen).captureToImage().toPixelMap()
                fun ink(up: Int) = (0 until pixels.width).filter { pixels[it, pixels.height - HAIRLINE - up] == look.palette.text }
                assertEquals(ink(BAR_TOP), ink(1), "${look.label}: $chosen")
                assertTrue(ink(1).isNotEmpty(), "${look.label}: no bar under $chosen")
            }
        }
    }

    /** The list opens under the finger that asked for it, which must not mark its first row. */
    @Test
    fun anOpenedDropdownShowsNoPress() {
        stage(content = { Select(Samples.months, Samples.months.last(), { it }, "select", Modifier.testTag("months")) {} }) {
            onNodeWithTag("months").performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(onNodeWithTag("February").colours().ground, onNodeWithTag("January").colours().ground)
        }
    }

    private class Colours(val ground: Color, val words: Color)

    /** A box's commonest colour, and the one on it furthest from that. */
    private fun SemanticsNodeInteraction.colours(): Colours {
        val pixels = captureToImage().toPixelMap()
        // Clear of the edge and the foot's bar.
        val inside = (pixels.height / 4 until pixels.height * 3 / 4).flatMap { y -> (INSET until pixels.width - INSET).map { pixels[it, y] } }
        val ground = inside.groupingBy { it }.eachCount().maxBy { it.value }.key
        return Colours(ground, inside.distinct().maxBy { ratio(it, ground) })
    }

    private fun ratio(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private companion object {
        const val EDGE = 3f
        const val TEXT = 4.5f
        const val INSET = 4

        // A colour the press's matrix has rounded.
        const val SAME = 1.05f

        // In the stage's pixels, two to a dp.
        const val HAIRLINE = 2
        const val BAR_TOP = 6
    }
}
