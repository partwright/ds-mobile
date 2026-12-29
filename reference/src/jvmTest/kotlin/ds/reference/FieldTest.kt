package ds.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.DsDensity
import ds.widgets.Back
import ds.widgets.CheckRow
import ds.widgets.Field
import ds.widgets.Group
import ds.widgets.Keyboard
import ds.widgets.Knob
import ds.widgets.Screen
import ds.widgets.Select
import ds.widgets.Stepper
import ds.widgets.Textarea
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.awaitCancellation

/** A field's error, its keyboard, and what it shows of a value too long for it. */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class FieldTest {
    /** A control is marked alike whether it or its Knob was told what is wrong, as the web's are. */
    @Test
    fun aKnobsErrorMarksItsControl() = LOOKS.forEach { look ->
        val controls = listOf("field", "area", "cells", "dropdown", "stepper")
        for (error in listOf(null, "No")) {
            stage(look, content = {
                Column {
                    Knob("A", error = error) { Field("x", {}, "field", Modifier.testTag("field")) }
                    Knob("A", error = error) { Textarea("x", {}, "area", Modifier.testTag("area")) }
                    Knob("A", error = error) { Select(Samples.cells[1], "Light", { it }, "cells", Modifier.testTag("cells").fillMaxWidth()) {} }
                    Knob("A", error = error) { Select(Samples.months, "April", { it }, "dropdown", Modifier.testTag("dropdown")) {} }
                    Knob("A", error = error) { Stepper(1, 0..3, "stepper", Modifier.testTag("stepper")) {} }
                }
            }) {
                val edge = if (error == null) look.palette.muted else look.palette.danger
                controls.forEach {
                    // A dropdown's own ground follows its edge.
                    val drawn = if (it == "dropdown") setOf(edge, look.palette.raised) else setOf(edge)
                    assertEquals(drawn, onNodeWithTag(it).edge(look.palette.bg).toSet(), "${look.label}: $it, $error")
                }
            }
        }
    }

    /** However the control was told, one note under it and one error on it. */
    @Test
    fun anErrorIsSaidOnce() {
        val told = listOf("Short" to null, null to "Short", "Short" to "Short", "Short" to "The field's own")
        for (canFail in listOf(true, false)) for ((knob, own) in told) {
            stage(content = { Knob("Name", error = knob, canFail = canFail) { Field("x", {}, "field", error = own) } }) {
                val case = "knob $knob, field $own, canFail $canFail"
                assertEquals(1, onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Short")).fetchSemanticsNodes().size, case)
                assertEquals(1, onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).fetchSemanticsNodes().size, case)
                assertEquals(1, onAllNodes(hasText("Short")).fetchSemanticsNodes().size, case)
            }
        }
    }

    private val failing = mapOf<String, @Composable () -> Unit>(
        "Field" to { Field("x", {}, "field", Modifier.testTag("typed"), error = NOTE) },
        "Textarea" to { Textarea("x\ny\nz", {}, "area", Modifier.testTag("typed"), error = NOTE) },
        "Field in a Knob" to { Knob("Name") { Field("x", {}, "field", Modifier.testTag("typed"), error = NOTE) } },
        "Knob" to { Knob("Name", error = NOTE) { Field("x", {}, "field", Modifier.testTag("typed")) } },
    )

    /** The keyboard comes up over a field already in focus, whose note must come out from under it too. */
    @Test
    fun aNoteClearsTheKeyboardWithItsField() = DENSITIES.forEach { density ->
        failing.forEach { (name, control) ->
            var keys by mutableStateOf(NO_KEYS)
            stage(density = density, content = {
                Box(Modifier.height(PHONE_HEIGHT / Ds.density.factor)) {
                    Screen("Name", onBack = Back("back") {}, insets = NO_INSETS, keyboard = WindowInsets(bottom = keys / Ds.density.factor)) {
                        // As many as put the field where the keyboard will be.
                        Rows("above", (ROWS_HIGH / (density.target * density.factor)).toInt())
                        control()
                        Rows("below", 9)
                    }
                }
            }) {
                onNodeWithTag("typed").performTouchInput { click(Offset(width / 2f, 20f)) }
                mainClock.advanceTimeBy(SETTLE_MS)
                for (step in 1..KEYS_STEPS) {
                    keys = KEYBOARD_HEIGHT * step / KEYS_STEPS
                    mainClock.advanceTimeByFrame()
                }
                mainClock.advanceTimeBy(SETTLE_MS)
                val top = (PHONE_HEIGHT - KEYBOARD_HEIGHT).value * 2
                val note = onNodeWithText(NOTE).fetchSemanticsNode()
                assertEquals(note.size.height.toFloat(), note.boundsInRoot.height, 1f, "$density $name: the note is cut, ${note.boundsInRoot}, keyboard at $top")
                assertTrue(note.boundsInRoot.bottom <= top, "$density $name: ${note.boundsInRoot}, keyboard at $top")
                val field = onNodeWithTag("typed").fetchSemanticsNode()
                assertEquals(field.size.height.toFloat(), field.boundsInRoot.height, 1f, "$density $name: the field is cut")
            }
        }
    }

    /** An error that comes while the field is typed in, with the keyboard already up. */
    @Test
    fun aNoteThatComesWhileTypingIsBroughtIntoView() {
        var error by mutableStateOf<String?>(null)
        stage(content = {
            Box(Modifier.height(PHONE_HEIGHT / Ds.density.factor)) {
                Screen("Name", onBack = null, insets = NO_INSETS, keyboard = WindowInsets(bottom = KEYBOARD_HEIGHT / Ds.density.factor)) {
                    Rows("above", 9)
                    Field("x", {}, "field", Modifier.testTag("typed"), error = error)
                    Rows("below", 9)
                }
            }
        }) {
            mainClock.autoAdvance = true
            onNodeWithTag("typed").performScrollTo().performClick()
            mainClock.autoAdvance = false
            error = LONG_NOTE
            mainClock.advanceTimeBy(SETTLE_MS)
            val note = onNodeWithText(LONG_NOTE).fetchSemanticsNode()
            assertEquals(note.size.height.toFloat(), note.boundsInRoot.height, 1f, "${note.boundsInRoot}")
        }
    }

    private fun DesktopComposeUiTest.typed() = onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("typed")))

    /** A store that writes what is typed and answers later: the field shows the finger's text, not the lag. */
    @Test
    fun aLateAnswerLeavesWhatIsTypedAndTheCursor() {
        val fields = listOf<@Composable (String, (String) -> Unit) -> Unit>(
            { value, set -> Field(value, set, "field", Modifier.testTag("typed")) },
            { value, set -> Textarea(value, set, "field", Modifier.testTag("typed")) },
        )
        fields.forEach { field ->
            var stored by mutableStateOf("bd")
            val sent = mutableListOf<String>()
            stage(content = { Column { field(stored) { sent += it }; Field("", {}, "other", Modifier.testTag("other")) } }) {
                val typed = typed()
                fun shows(text: String, at: Int? = null) {
                    settle()
                    assertEquals(text, typed.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
                    if (at != null) assertEquals(TextRange(at), typed.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
                }
                typed.performClick()
                settle()
                typed.performTextInputSelection(TextRange(1))
                settle()
                typed.performTextInput("c")
                typed.performTextInput("x")
                shows("bcxd", 3)
                assertEquals(listOf("bcd", "bcxd"), sent)
                stored = sent[0]
                shows("bcxd", 3)
                typed.performTextInput("y")
                stored = sent[1]
                shows("bcxyd", 4)
                stored = sent[2]
                shows("bcxyd", 4)
                // Answered in full, any other value is the app's own: an Add button empties its field.
                stored = ""
                shows("")
                typed.performTextInput("z")
                shows("z")
                // Refused or lost: once left, the field shows what is there.
                onNodeWithTag("other").performClick()
                shows("")
                stored = "from outside"
                shows("from outside")
            }
        }
    }

    /** An app that keeps another text than was typed. */
    @Test
    fun aValueMadeOfTheTypedTextShowsAtOnce() {
        var stored by mutableStateOf("")
        stage(content = { Field(stored, { stored = it.trim().lowercase() }, "field", Modifier.testTag("typed")) }) {
            typed().performTextInput(" AB")
            settle()
            typed().assertTextEquals("ab")
        }
    }

    /** The column's last glyph, in a face whose every letter is as wide: the dots, which stand low. */
    @Test
    fun aLongValueEndsInAnEllipsisUntilItIsTypedIn() = listOf(false, true).forEach { secret ->
        stage(content = { Field("H".repeat(80), {}, "field", Modifier.testTag("long"), secret = secret) }) {
            val node = onNodeWithTag("long")
            assertTrue(!high(node.captureToImage().toPixelMap()), "secret $secret: cut mid-glyph")
            node.performTouchInput { click(Offset(40f, 20f)) }
            mainClock.advanceTimeBy(SETTLE_MS)
            if (!secret) assertTrue(high(node.captureToImage().toPixelMap()), "typed in, the value itself shows")
        }
    }

    /** Whether anything is drawn above the text's middle, where its last glyph stands. */
    private fun high(pixels: PixelMap): Boolean {
        val right = pixels.width - PADDING
        return (right - STRIP until right).any { x -> (BOX / 4 until BOX / 2).any { y -> far(pixels[x, y]) } }
    }

    @Test
    fun aDropdownsWordsStandClearOfItsArrow() = DENSITIES.forEach { density ->
        stage(density = density, content = { Select(Samples.months, Samples.months.last(), { it }, "select", Modifier.testTag("months")) {} }) {
            val pixels = onNodeWithTag("months").captureToImage().toPixelMap()
            val inked = (INSET until pixels.width - INSET).filter { x -> (INSET until pixels.height - INSET).any { y -> far(pixels[x, y]) } }
            // The last gap wide enough to be between two things, not two letters.
            val arrow = inked.zipWithNext().last { (a, b) -> b - a > 2 }
            assertTrue(arrow.second - arrow.first > LOOKS.first().theme.spaces.space1.value * density.factor * 2, "$density: ${arrow.second - arrow.first} px")
        }
    }

    @Test
    fun aTextareaPadsAsAFieldDoes() = stage(content = {
        Column {
            Field("H", {}, "field", Modifier.testTag("field"))
            Textarea("H", {}, "area", Modifier.testTag("area"))
        }
    }) {
        val (field, area) = listOf("field", "area").map { tag ->
            val pixels = onNodeWithTag(tag).captureToImage().toPixelMap()
            (INSET until pixels.width).first { x -> (INSET until BOX - INSET).any { y -> far(pixels[x, y]) } }
        }
        assertTrue(abs(field - area) <= 1, "the words start at $field and $area px")
    }

    @Test
    fun theKeyboardIsTheOneAsked() {
        val asked = listOf(
            Keyboard.PLAIN to KeyboardType.Text,
            Keyboard.EMAIL to KeyboardType.Email,
            Keyboard.URI to KeyboardType.Uri,
            Keyboard.NUMBER to KeyboardType.Number,
        )
        asked.forEach { (keyboard, type) ->
            assertEquals(type, opened { Field("x", {}, "field", Modifier.testTag("field"), keyboard = keyboard) }.keyboardType)
        }
        val secret = opened { Field("x", {}, "field", Modifier.testTag("field"), secret = true) }
        assertEquals(KeyboardType.Password, secret.keyboardType)
        assertEquals(false, secret.autoCorrect)
        assertEquals(KeyboardType.NumberPassword, opened { Field("x", {}, "field", Modifier.testTag("field"), secret = true, keyboard = Keyboard.NUMBER) }.keyboardType)
    }

    /** What the keyboard is told as [field] is tapped. */
    private fun opened(field: @Composable () -> Unit): androidx.compose.ui.text.input.ImeOptions {
        var told: androidx.compose.ui.text.input.ImeOptions? = null
        stage(content = {
            InterceptPlatformTextInput({ request, _ ->
                told = request.imeOptions
                awaitCancellation()
            }) { field() }
        }) {
            onNodeWithTag("field").performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
        }
        return told ?: error("no keyboard asked for")
    }

    @Composable
    private fun Rows(tag: String, count: Int) = Group("Rows") { repeat(count) { CheckRow("Row $it", false, "checkrow", Modifier.testTag("$tag-$it")) {} } }

    private fun far(color: Color): Boolean = LOOKS.first().palette.bg.let { abs(it.red - color.red) + abs(it.green - color.green) + abs(it.blue - color.blue) > 0.6f }

    private companion object {
        const val NOTE = "Too short."
        const val LONG_NOTE = "The server read this, thought about it for eleven seconds, and declined on principle."
        val NO_INSETS = WindowInsets(0, 0, 0, 0)
        const val KEYS_STEPS = 10
        val ROWS_HIGH = 370.dp

        // In the stage's pixels, two to a dp, at 100 %.
        const val INSET = 6
        const val BOX = 88
        const val PADDING = 34
        const val STRIP = 8
    }
}
