package ds.reference

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import ds.theme.Ds
import ds.theme.DsDensity
import ds.widgets.Back
import ds.widgets.Button
import ds.widgets.ButtonKind
import ds.widgets.CheckRow
import ds.widgets.Field
import ds.widgets.Hint
import ds.widgets.IconButton
import ds.widgets.KeyState
import ds.widgets.KeyTone
import ds.widgets.LinkRow
import ds.widgets.Select
import ds.widgets.SelectRow
import ds.widgets.Tabs
import ds.widgets.Tag
import ds.widgets.Textarea
import ds.widgets.Tone
import ds.widgets.TopBar
import kotlin.math.pow
import kotlin.math.sqrt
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

    /** The inversion shows on every button of text, cell and tab in every look, and what it says stays readable under it. */
    @Test
    fun aPressInvertsAndStaysReadable() = LOOKS.forEach { look ->
        stage(look, content = {
            Column {
                ButtonKind.entries.forEach { Button("Install", "button_install", Modifier.testTag(it.name), kind = it) {} }
                Button("Install", "button_install", Modifier.testTag("DISABLED"), enabled = false, whyDisabled = "Later") {}
                Hint("Once.", "hint", Modifier.testTag("Hint"))
                Select(listOf("Light", "Dark"), "Light", { it }, "select", tag = { "cell-$it" }) {}
                Tabs(listOf("General", "About"), "General", { it }, "tabs") {}
            }
        }) {
            val tags = ButtonKind.entries.map { it.name } + listOf("DISABLED", "cell-Light", "cell-Dark", "General", "About")
            tags.forEach { tag ->
                val node = onNodeWithTag(tag)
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

    /** A row blooms as an icon does, with no hold of its own, and goes back to its ground. */
    @Test
    fun aRowBloomsAndStaysReadable() = LOOKS.forEach { look ->
        stage(look, content = {
            Column {
                CheckRow("Wi-Fi", true, "checkrow_wi_fi", Modifier.testTag("CheckRow")) {}
                LinkRow("Tools", "linkrow", Modifier.testTag("LinkRow")) {}
                SelectRow("Month", Samples.months, "April", { it }, "selectrow", Modifier.testTag("SelectRow")) {}
            }
        }) {
            listOf("CheckRow", "LinkRow", "SelectRow").forEach { tag ->
                val node = onNodeWithTag(tag)
                val rest = node.colours()
                node.performTouchInput { down(center) }
                mainClock.advanceTimeBy(GROWN_MS)
                val pressed = node.colours()
                // Off the row before it lifts: a tap would open the list.
                node.performTouchInput { moveTo(Offset(centerX, height * 4f)); up() }
                mainClock.advanceTimeBy(SETTLE_MS)
                val press = apart(rest.ground, pressed.ground)
                assertTrue(press >= SEEN * 2, "${look.label}: $tag, the press moves the ground $press")
                assertTrue(ratio(pressed.ground, pressed.words) >= TEXT, "${look.label}: $tag, pressed words read at ${ratio(pressed.ground, pressed.words)}")
                assertEquals(rest.ground, node.colours().ground, "${look.label}: $tag stayed pressed")
            }
        }
    }

    /**
     * The bloom is too light for the 3:1 an inversion has, and no state rests on it alone. What it owes:
     * a change of the whole ground past what an eye can miss, a hold told from a press by a further
     * change and a smaller face, and the face readable through both, a key's name as text is.
     */
    @Test
    fun aBloomShowsAHoldShowsMoreAndTheFaceStaysReadable() = LOOKS.forEach { look ->
        stage(look, content = {
            Column {
                // Room for the first name above its widget, not over the next.
                Spacer(Modifier.height(Ds.density.target * 2))
                ButtonKind.entries.forEach { IconButton(Icons.log, "Log", "log", Modifier.testTag(it.name), kind = it) {} }
                IconButton(Icons.log, "Log", "log", Modifier.testTag("DISABLED"), enabled = false, whyDisabled = "Later") {}
                TopBar("Backup", onBack = Back("back", "back") {}) { IconButton(Icons.log, "Log", "log", Modifier.testTag("bar")) {} }
                KeyTone.entries.forEach { SampleKey("Log", it, modifier = Modifier.testTag("key $it")) }
                KeyState.entries.forEach { SampleKey("Log", state = it, modifier = Modifier.testTag("key $it")) }
                SampleKey("Log", raised = false, modifier = Modifier.testTag("key bare"))
            }
        }) {
            val tags = ButtonKind.entries.map { it.name } + listOf("DISABLED", "back", "bar") +
                (KeyTone.entries + KeyState.entries).map { "key $it" } + "key bare"
            tags.forEach { tag ->
                val node = onNodeWithTag(tag)
                val rest = node.bloomed()
                node.performTouchInput { down(center) }
                mainClock.advanceTimeBy(GROWN_MS)
                val pressed = node.bloomed()
                mainClock.advanceTimeBy(HOLD_MS)
                val held = node.bloomed()
                node.performTouchInput { up() }
                // The name it said still floats, but over the widget above: tags go down the column.
                mainClock.advanceTimeBy(SETTLE_MS)
                val press = apart(rest.ground, pressed.ground)
                val hold = apart(pressed.ground, held.ground)
                println(
                    "bloom ${look.label} | $tag | press %.2f:1, dE %.1f | hold %.2f:1, dE %.1f more | face %.2f, %.2f, %.2f | width %d to %d".format(
                        ratio(rest.ground, pressed.ground), press, ratio(rest.ground, held.ground), hold,
                        ratio(rest.ground, rest.words), ratio(pressed.ground, pressed.words), ratio(held.ground, held.words), rest.width, held.width,
                    ),
                )
                assertTrue(press >= SEEN * 2, "${look.label}: $tag, the press moves the ground $press")
                assertTrue(hold >= SEEN, "${look.label}: $tag, the hold moves it $hold more")
                assertTrue(pressed.share >= rest.share - WHOLE, "${look.label}: $tag, the bloom fills ${pressed.share} of ${rest.share}")
                assertTrue(held.width < rest.width * SHRUNK, "${look.label}: $tag, held, the face is ${held.width} of ${rest.width}")
                // A key's name takes the plain ink, so it owes what text does, until a hold, which the name in a
                // toast or a menu answers; a symbol owes what an edge does.
                val named = tag in KeyState.entries.map { "key $it" }
                listOf(rest to named, pressed to named, held to false).forEach { (now, text) ->
                    val reads = ratio(now.ground, now.words)
                    assertTrue(reads >= if (text) TEXT else EDGE, "${look.label}: $tag, the face reads at $reads")
                }
                assertEquals(rest.ground, node.bloomed().ground, "${look.label}: $tag stayed pressed")
            }
        }
    }

    /** The app's ink on a button that is on, and a bare one's ground is the sheet's until pressed. */
    @Test
    fun anIconTakesTheAppsInkAndMayStandBare() {
        val ink = LOOKS.first().palette
        stage(content = {
            Column {
                IconButton(Icons.log, "Log", "log", Modifier.testTag("own"), ink = Ds.palette.warn, bare = true) {}
                IconButton(Icons.log, "Log", "log", Modifier.testTag("off"), enabled = false, ink = Ds.palette.warn) {}
                IconButton(Icons.log, "Log", "log", Modifier.testTag("boxed"), ink = Ds.palette.warn) {}
            }
        }) {
            fun looks(tag: String) = onNodeWithTag(tag).colours().let { it.ground to it.words }
            assertEquals(ink.bg to ink.warn, looks("own"))
            assertEquals(ink.raised to ink.warn, looks("boxed"))
            assertEquals(ink.bg to ink.muted, looks("off"))
            assertEquals(ink.bg, onNodeWithTag("own").captureToImage().toPixelMap()[0, HAIRLINE], "an edge")
            onNodeWithTag("own").performTouchInput { down(center) }
            mainClock.advanceTimeBy(SETTLE_MS)
            assertTrue(looks("own").first != ink.bg, "no press")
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
    fun aHeldPrimaryIconKeepsItsBox() = LOOKS.forEach { look ->
        stage(look, content = { IconButton(Icons.log, "Log", "log", Modifier.testTag("primary"), kind = ButtonKind.PRIMARY) {} }) {
            val node = onNodeWithTag("primary")
            node.performTouchInput { down(center) }
            mainClock.advanceTimeBy(SETTLE_MS)
            val fill = node.bloomed().ground
            assertTrue(ratio(fill, look.palette.bg) >= EDGE, "${look.label}: held, the fill is $fill")
            assertEquals(look.palette.text, node.edge(fill).first(), look.label)
        }
    }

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
    fun everyLineOfTabsHasItsRule() = DENSITIES.forEach { density ->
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
        stage(content = { Select(Samples.months, "February", { it }, "select", Modifier.testTag("months")) {} }) {
            onNodeWithTag("months").performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(onNodeWithTag("March").colours().ground, onNodeWithTag("January").colours().ground)
        }
    }

    private class Colours(val ground: Color, val words: Color)

    /** The square's [ground], the [share] of it that is that colour, and the face on it with its [width]. */
    private class Bloomed(val ground: Color, val share: Float, val words: Color, val width: Int)

    private fun SemanticsNodeInteraction.bloomed(): Bloomed {
        val pixels = captureToImage().toPixelMap()
        val inside = (ROUND until pixels.height - ROUND).flatMap { y -> (ROUND until pixels.width - ROUND).map { it to pixels[it, y] } }
        val (ground, count) = inside.groupingBy { it.second }.eachCount().maxBy { it.value }
        val words = inside.map { it.second }.distinct().maxBy { ratio(it, ground) }
        val face = inside.filter { ratio(it.second, ground) > ratio(words, ground) / 2 }.map { it.first }
        return Bloomed(ground, count.toFloat() / inside.size, words, face.max() - face.min() + 1)
    }

    /** How far apart two grounds look: CIE's delta E of 1976, in which an eye's least step is known. */
    private fun apart(a: Color, b: Color): Float {
        val (p, q) = listOf(a, b).map { it.convert(ColorSpaces.CieLab) }
        return sqrt((p.red - q.red).pow(2) + (p.green - q.green).pow(2) + (p.blue - q.blue).pow(2))
    }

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

        // Past a rounded corner and the edge.
        const val ROUND = 8

        // A just noticeable difference in delta E (Mahy et al., 1994).
        const val SEEN = 2.3f

        // The bloom grown, no hold yet.
        const val GROWN_MS = 200L

        // Antialiasing moves this much of the square, and a hold takes at least this of the face.
        const val WHOLE = 0.03f
        const val SHRUNK = 0.92f

        // A colour the press's matrix has rounded.
        const val SAME = 1.05f

        // In the stage's pixels, two to a dp.
        const val HAIRLINE = 2
        const val BAR_TOP = 6
    }
}
