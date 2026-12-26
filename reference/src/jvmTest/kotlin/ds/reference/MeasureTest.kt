package ds.reference

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import ds.theme.Ds
import ds.theme.DsDensity
import ds.theme.Unscaled
import ds.widgets.Back
import ds.widgets.Button
import ds.widgets.ButtonKind
import ds.widgets.ICON_SQUARE
import ds.widgets.IconButton
import ds.widgets.Label
import ds.widgets.Tag
import ds.widgets.Tone
import ds.widgets.TopBar
import ds.widgets.WORD_LETTERS
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The philosophy's one measure: every icon button a square of one size, a button of text as tall. */
@OptIn(ExperimentalTestApi::class)
class MeasureTest {
    @Test
    fun everyIconButtonIsOneSquareAndAButtonOfTextAsTall() = LOOKS.distinctBy { it.theme.meta.name }.forEach { look ->
        DENSITIES.forEach { density ->
            stage(look, density, width = Width.TABLET.dp, content = {
                Row {
                    IconButton(Icons.log, "Log", "log", Modifier.testTag("none")) {}
                    IconButton(Icons.log, "Log", "log", Modifier.testTag("short"), "Лог") {}
                    IconButton(Icons.share, "Отправить всем, кто ждёт", "long", Modifier.testTag("long"), "Отправлено") {}
                    IconButton(Icons.share, "Новая запись", "two", Modifier.testTag("two"), "Новая запись") {}
                    IconButton(Icons.restore, "Wait", "busy", Modifier.testTag("busy"), "Ждите", busy = true, reserve = listOf("Остановить")) {}
                    IconButton(Icons.delete, "Delete", "off", Modifier.testTag("off"), "Удалить", ButtonKind.DANGER, enabled = false) {}
                    Button("Back up now", "text", Modifier.testTag("text"), ButtonKind.PRIMARY) {}
                }
            }) {
                val side = px(density)
                val squares = onAllNodesWithTag(ICON_SQUARE, useUnmergedTree = true).fetchSemanticsNodes()
                val alone = onNodeWithTag("none").fetchSemanticsNode()
                assertEquals(WORDED, squares.size)
                (squares + alone).forEach {
                    assertEquals(IntSize(side, side), it.size, "${look.label} $density: a square of one size")
                    assertEquals(alone.boundsInRoot.top, it.boundsInRoot.top, "${look.label} $density: level")
                }
                val steps = squares.map { it.boundsInRoot.left }.zipWithNext { a, b -> b - a }
                assertTrue(steps.max() - steps.min() <= 1f, "${look.label} $density: equal steps, whatever the words: $steps")
                val text = onNodeWithTag("text").fetchSemanticsNode().size
                assertEquals(side, text.height, "${look.label} $density: a button of text is as tall")
                assertTrue(text.width >= side, "${look.label} $density: and no narrower")
            }
        }
    }

    @Test
    fun noWordOfTenLettersIsCut() = LOOKS.distinctBy { it.theme.meta.name }.forEach { look ->
        val wide = mutableMapOf<String, Float>()
        stage(look, scale = 8f, content = { Widths(WORDS, Ds.type.micro, wide) }) {}
        WORDS.forEach { assertTrue(it.length <= WORD_LETTERS, it) }
        val over = wide.filterValues { it > CELL_DP }
        assertEquals(emptyMap(), over, "${look.label}: wider than the word's $CELL_DP dp")
    }

    @Test
    fun aBarsButtonsAreBareSquaresOfTheSameSize() = DENSITIES.forEach { density ->
        val look = LOOKS.first()
        stage(look, density, content = {
            TopBar("Backup", onBack = Back("back") {}) {
                IconButton(Icons.share, "Share", "share", Modifier.testTag("icon"), "Share") {}
                IconButton(Icons.log, "Log", "log", Modifier.testTag("off"), enabled = false) {}
                Button("1.5×", "speed", Modifier.testTag("text"), ButtonKind.PRIMARY) {}
            }
        }) {
            val target = px(density)
            listOf("icon", "off").forEach { tag ->
                val size = onNodeWithTag(tag).fetchSemanticsNode().size
                assertEquals(target, size.width, "$density $tag")
                assertEquals(target, size.height, "$density $tag")
            }
            assertEquals(target, onNodeWithTag("text").fetchSemanticsNode().size.height, "$density text")
            listOf("icon", "off", "text").forEach { tag ->
                val pixels = onNodeWithTag(tag).captureToImage().toPixelMap()
                val rim = (0 until pixels.width).flatMap { listOf(pixels[it, 0], pixels[it, pixels.height - 1]) } +
                    (0 until pixels.height).flatMap { listOf(pixels[0, it], pixels[pixels.width - 1, it]) }
                assertEquals(setOf(look.palette.surface), rim.toSet<Color>(), "$density $tag: nothing drawn round it at rest")
            }
        }
    }

    /** Its square stands at the edge like any text, unless the tag may yet turn to one with a tint. */
    @Test
    fun aTagWithoutATintStartsAtTheEdge() = stage(content = {
        Column {
            Tag("Done", Modifier.testTag("bare"), Tone.OK)
            Tag("Failed", Modifier.testTag("tinted"), Tone.DANGER)
            Tag("Done", Modifier.testTag("may turn"), Tone.OK, reserve = listOf("Failed"))
        }
    }) {
        val sheet = LOOKS.first().palette.bg
        fun starts(tag: String): Int {
            val pixels = onNodeWithTag(tag).captureToImage().toPixelMap()
            val ground = pixels[2, pixels.height / 2]
            return (0 until pixels.width).first { pixels[it, pixels.height / 2] != if (tag == "tinted") ground else sheet }
        }
        assertEquals(0, starts("bare"))
        assertTrue(starts("tinted") > 0)
        assertEquals(starts("tinted"), starts("may turn"))
    }

    /** The square goes with the type, and no size an app gives is under the floor. */
    @Test
    fun aTagTakesItsTextsSizeDownToTheFloor() {
        val density = DENSITIES.first()
        stage(density = density, content = {
            Column {
                listOf(1, 9, 12, 24).forEach { Tag("", Modifier.testTag("$it"), style = Ds.type.value.copy(fontSize = (it / density.factor).sp)) }
                Unscaled { Tag("", Modifier.testTag("unscaled"), style = Ds.type.value.copy(fontSize = 1.sp)) }
            }
        }) {
            val sizes = listOf("1", "9", "12", "24", "unscaled").associateWith { onNodeWithTag(it).fetchSemanticsNode().size }
            assertEquals(sizes["9"], sizes["1"])
            assertEquals(sizes.getValue("9").height, sizes.getValue("unscaled").height)
            // The square is 0.78 of the type and the gap after it is the same.
            assertEquals(12 * 0.78f * SCALE, (sizes.getValue("24").width - sizes.getValue("12").width).toFloat(), 1.5f)
            assertTrue(sizes.getValue("24").height > sizes.getValue("12").height)
        }
    }

    /** One line stands as close to what it names as its type lets it; two do not touch. */
    @Test
    fun aLabelIsTightOutsideAndLooserBetweenItsLines() {
        var em = 0f
        stage(content = {
            em = with(LocalDensity.current) { Ds.type.label.fontSize.toPx() }
            Column {
                Label("Name", Modifier.testTag("one"))
                Label("Name\nand more", Modifier.testTag("two"))
            }
        }) {
            val (one, two) = listOf("one", "two").map { onNodeWithTag(it).fetchSemanticsNode().size.height }
            assertTrue(one < em * 1.4f, "one line is $one, its type $em")
            assertEquals(em * 1.3f, (two - one).toFloat(), 1.5f)
        }
    }

    @Composable
    private fun Widths(words: List<String>, style: TextStyle, into: MutableMap<String, Float>) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current.density
        words.forEach { into[it] = measurer.measure(it, style, softWrap = false).size.width / density }
    }

    private companion object {
        const val SCALE = 2f

        // The library's CELL, internal to it.
        const val CELL_DP = 77f
        const val WORDED = 5

        // The owner's numbers, written again and not read from the library.
        fun px(density: DsDensity): Int = (SCALE * when (density) {
            DsDensity(75) -> 36
            DsDensity(100) -> 48
            else -> 60
        }).roundToInt()

        // The owner's words and wide Latin ones; Inter's «Шифрование», 67 dp, is shrunk to fit.
        val WORDS = listOf(
            "Отложить", "Скачать", "Настройки", "Остановить", "Отправлено", "Поделиться",
            "Downloaded", "Bookmarked", "Maximum",
        )
    }
}
