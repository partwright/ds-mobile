package ds.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.toSize
import ds.theme.Ds
import ds.theme.DsDensity
import ds.widgets.ActionRow
import ds.widgets.Button
import ds.widgets.ButtonKind
import ds.widgets.CheckRow
import ds.widgets.Field
import ds.widgets.Fold
import ds.widgets.Folds
import ds.widgets.Group
import ds.widgets.Hint
import ds.widgets.IconButton
import ds.widgets.KeyState
import ds.widgets.Keys
import ds.widgets.Knob
import ds.widgets.LinkRow
import ds.widgets.Progress
import ds.widgets.Said
import ds.widgets.Select
import ds.widgets.Settled
import ds.widgets.SelectRow
import ds.widgets.StepRow
import ds.widgets.Stepper
import ds.widgets.Tabs
import ds.widgets.Tag
import ds.widgets.Textarea
import ds.widgets.Tone
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.fail

/**
 * The style's "nothing jumps": a widget goes through its states between neighbours, and after each
 * one no box on the stage has moved or changed size, its own included. A new widget adds a [Case].
 */
@OptIn(ExperimentalTestApi::class)
class JumpsTest {
    /**
     * [draw] is a widget that shows `step`, or keeps its own state; each of [tap] is the tag tapped
     * for the next state, null for a state the app sets, which raises the step.
     */
    private class Case(val name: String, val tap: List<String?>, val draw: @Composable (step: Int) -> Unit)

    private val cases = listOf(
        Case("Select, cells sharing the width", listOf("Dark", "System", "Light")) {
            var pick by remember { mutableStateOf("Light") }
            Knob("Scheme") { Select(listOf("Light", "Dark", "System"), pick, { it }, "select", Modifier.fillMaxWidth()) { pick = it } }
        },
        Case("Select, cells as wide as their words", listOf("M", "S")) {
            var pick by remember { mutableStateOf("S") }
            Row {
                Select(listOf("S", "M"), pick, { it }, "select") { pick = it }
                Neighbour()
            }
        },
        Case("Select, dropdown", listOf("months", "Smarch")) {
            var pick by remember { mutableStateOf("January") }
            Knob("Month") { Select(Samples.months, pick, { it }, "select", Modifier.testTag("months")) { pick = it } }
        },
        Case("Tabs", listOf("Privacy", "About")) {
            var tab by remember { mutableStateOf("General") }
            Tabs(Samples.tabs[1], tab, { it }, "tabs") { tab = it }
        },
        Case("CheckRow", listOf("check", "check")) {
            var on by remember { mutableStateOf(false) }
            CheckRow(Samples.check.expected, on, "checkrow", Modifier.testTag("check")) { on = !on }
        },
        Case("SelectRow, cells", listOf("M", "S")) {
            var pick by remember { mutableStateOf("S") }
            SelectRow("Size", listOf("S", "M"), pick, { it }, "selectrow") { pick = it }
        },
        Case("StepRow", listOf("steprow_up", "steprow_up")) {
            var n by remember { mutableIntStateOf(8) }
            StepRow("Count", n, 0..10, "steprow", label = { "$it s" }) { n = it }
        },
        Case("Stepper", listOf("stepper_up", "stepper_up")) {
            var n by remember { mutableIntStateOf(8) }
            Row {
                Stepper(n, 0..10, "stepper") { n = it }
                Neighbour()
            }
        },
    ) + ButtonKind.entries.flatMap { kind ->
        listOf(
            Case("Button $kind, busy and back", listOf(null, null)) { step ->
                Row {
                    Button("Install", "button_install", kind = kind, busy = step == 1) {}
                    Neighbour()
                }
            },
            Case("Button $kind, its word changed while busy", listOf(null, null)) { step ->
                Row {
                    Button(if (step == 1) "Installing" else "Install", "button", kind = kind, busy = step == 1, reserve = listOf("Install", "Installing")) {}
                    Neighbour()
                }
            },
            Case("Button $kind, disabled and back", listOf(null, null)) { step ->
                Row {
                    Button("Install", "button_install", kind = kind, enabled = step != 1) {}
                    Neighbour()
                }
            },
        )
    } + Case("ActionRow, from its button to settled", listOf(null, null)) { step ->
        val words = listOf("Install", "Installed")
        ActionRow(Samples.action.expected, Samples.why.long) {
            if (step < 2) Button("Install", "button_install", busy = step == 1, reserve = words) {} else Settled("Installed", reserve = words)
        }
    } + listOf(
        Case("Tag, through its tones", listOf(null, null, null, null)) { step ->
            val words = listOf("Waiting", "Done", "Busy", "Low space", "Failed")
            Row {
                Tag(words[step], Modifier.testTag("tag"), (listOf(null) + Tone.entries)[step], words)
                Neighbour()
            }
        },
        Case("Button, delete and its undo", listOf("undo", "undo")) {
            var gone by remember { mutableStateOf(false) }
            Row {
                Button(
                    if (gone) "Undo" else "Delete",
                    "button",
                    Modifier.testTag("undo"),
                    if (gone) ButtonKind.SECONDARY else ButtonKind.DANGER,
                    reserve = listOf("Delete", "Undo"),
                ) { gone = !gone }
                Neighbour()
            }
        },
        Case("Button, saying why it is off", listOf("off")) {
            Button("Restore", "button_restore", Modifier.testTag("off"), enabled = false, whyDisabled = "Needs one backup first") {}
        },
        Case("IconButton, its word, busy, off", listOf(null, null, null)) { step ->
            Row {
                IconButton(
                    Icons.restore, "Restore", "iconbutton_restore", word = if (step == 1) "Wait" else "Restore",
                    busy = step == 1, enabled = step != 2, reserve = listOf("Restore", "Wait"),
                ) {}
                Neighbour()
            }
        },
        Case("KeyButton, armed, active, named anew", listOf(null, null, null)) { step ->
            Keys(named = true) {
                Row {
                    SampleKey(if (step == 3) "Stop dictating" else "Mic", state = KeyState.entries[step % 3])
                    Neighbour()
                }
            }
        },
        Case("Swap, picked up, traded, moved", listOf("cell-0", "cell-1", "cell-0", "cell-4")) { Arranged() },
        Case("Hint, opened", listOf("hint")) { Hint(Samples.explained.long, "hint", Modifier.testTag("hint")) },
        Case("Progress, finished, failed, unknown", listOf(null, null, null)) { step ->
            if (step == 3) Progress(null) else Progress(listOf(0.4f, 1f, 0.6f)[step], failed = step == 2)
        },
        Case("Field, an error and back", listOf(null, null)) { step -> Field("x", {}, "field", error = Samples.error.short.takeIf { step == 1 }) },
        Case("Field and Textarea, typed in by turns", listOf("field", "area", "field")) {
            Column {
                Field("x", {}, "field", Modifier.testTag("field"))
                Textarea("x", {}, "textarea", Modifier.testTag("area"))
            }
        },
        Case("Textarea, an error and back", listOf(null, null)) { step -> Textarea("x", {}, "textarea", error = Samples.error.short.takeIf { step == 1 }) },
        Case("Knob, its error and back", listOf(null, null)) { step ->
            Knob("Name", description = Samples.about.expected, error = Samples.error.short.takeIf { step == 1 }) { Field("x", {}, "field") }
        },
        Case("Knob, its field's error and back", listOf(null, null)) { step ->
            Knob("Name", hint = { Hint(Samples.explained.short, "hint") }) { Field("x", {}, "field", error = Samples.error.short.takeIf { step == 1 }) }
        },
        Case("ActionRow, progress, an error and back", listOf(null, null, null)) { step ->
            ActionRow(
                Samples.action.expected,
                Samples.why.expected,
                error = Samples.error.short.takeIf { step == 2 },
                details = { if (step == 1) Progress(0.4f) },
            ) { Button("Install", "button_install", busy = step == 1) {} }
        },
        Case("CheckRow with a description, off and back", listOf("Deduplicate", null, null)) { step ->
            var on by remember { mutableStateOf(false) }
            CheckRow("Deduplicate", on, "checkrow_deduplicate", description = Samples.about.expected, enabled = step != 1) { on = !on }
        },
        Case("Select, off and back", listOf(null, null)) { step ->
            Knob("Scheme") { Select(Samples.cells[1], "Dark", { it }, "select", Modifier.fillMaxWidth(), enabled = step != 1) {} }
        },
        Case("Select, dropdown off and back", listOf(null, null)) { step -> Select(Samples.months, "April", { it }, "select", enabled = step != 1) {} },
        Case("Group, a row ticked, a row failed", listOf("Wi-Fi", null, null)) { step ->
            var on by remember { mutableStateOf(false) }
            Group("What") {
                CheckRow("Wi-Fi", on, "checkrow_wi_fi") { on = !on }
                CheckRow(Samples.check.long, true, "checkrow") {}
                ActionRow("Sync", "Once.", error = Samples.error.short.takeIf { step == 1 }) { Button("Go", "button_go") {} }
            }
        },
        Case("LinkRow, its note and its state through their tones", listOf(null, null, null)) { step -> LinkRow("Tools", "row", note = noted(step), state = level(step)) {} },
        Case("Fold, open, its note and its state through their tones", listOf(null, null, null)) { step ->
            Fold("Camera", "fold", FOLDS, note = noted(step), state = level(step)) { BasicText("inside", style = Ds.type.value) }
        },
        Case("Fold in a group, the same", listOf(null, null, null)) { step ->
            Group("Tools") {
                Fold("Camera", "fold", FOLDS, note = noted(step), state = level(step)) { BasicText("inside", style = Ds.type.value) }
                Fold("Shell", "fold", FOLDS, note = noted(3 - step), state = level(3 - step)) {}
            }
        },
        Case("Screen, the example backing up, deleted and undone", listOf("backup-run", "backup-delete", "backup-delete", "backup-7 d", "Include photos")) {
            Box(Modifier.height(PHONE_HEIGHT / Ds.density.factor)) { BackupScreen(WindowInsets(0, 0, 0, 0)) }
        },
    )

    @Test
    fun noStateMovesAnything() {
        // One look per theme: bold is wider in Catppuccin's face and not in mono's.
        val looks = LOOKS.distinctBy { it.theme.meta.name }
        val problems = looks.flatMap { look -> DENSITIES.flatMap { density -> cases.flatMap { run(it, look, density) } } }
        if (problems.isNotEmpty()) fail(problems.joinToString("\n"))
    }

    private fun run(case: Case, look: Look, density: DsDensity): List<String> {
        val problems = mutableListOf<String>()
        var step by mutableIntStateOf(0)
        stage(look, density, content = {
            Column {
                Neighbour()
                case.draw(step)
                Neighbour()
            }
        }) {
            val before = boxes()
            case.tap.forEachIndexed { i, tag ->
                val was = said()
                if (tag == null) step++ else tap(tag)
                if (tag == "backup-run") mainClock.advanceTimeBy(RUN_MS)
                settle()
                val where = "${case.name}, ${look.label}, $density, state ${i + 1}"
                assertNotEquals(was, said(), "$where: the state did not change")
                val after = boxes()
                before.filter { (id, box) -> id in after && after[id] != box }
                    .forEach { (id, box) -> problems += "$where: ${node(id)} went from $box to ${after[id]}" }
            }
        }
        return problems
    }

    /** By the sign or word it shows when nothing carries the tag. */
    private fun DesktopComposeUiTest.tap(tag: String) {
        val tagged = nodes().any { it.config.getOrElseNullable(SemanticsProperties.TestTag) { null } == tag }
        if (tagged) onNodeWithTag(tag).performClick() else onNodeWithText(tag).performClick()
    }

    // Merged: a button is one box, and a word centred in it may differ from the one before.
    private fun DesktopComposeUiTest.nodes(): List<SemanticsNode> = onAllNodes(SemanticsMatcher("any") { true }).fetchSemanticsNodes()

    // A plain line of text may end sooner than the one before it: what that moves is its neighbour's box.
    private fun DesktopComposeUiTest.boxes(): Map<Int, Rect> = nodes().associate {
        val plain = SemanticsProperties.Text in it.config && !it.config.isMergingSemanticsOfDescendants
        it.id to Rect(it.positionInRoot, if (plain) Size(0f, it.size.height.toFloat()) else it.size.toSize())
    }

    private fun DesktopComposeUiTest.said(): List<String> = nodes().map { it.config.toString() }

    private fun DesktopComposeUiTest.node(id: Int): String = nodes().first { it.id == id }.config.toString()
}

// Past the example's whole run, so its Delete is on again.
private const val RUN_MS = 4000L

private val FOLDS = Folds("Camera")
private val LEVELS = listOf("Off", "Ask", "Allow", "Failed")

private fun noted(step: Int): Said = if (step % 2 == 0) Said.Words("Never called") else Said.Tag("No key", Tone.WARN)

private fun level(step: Int): Said = Said.Tag(LEVELS[step], listOf(null, Tone.BUSY, Tone.OK, Tone.DANGER)[step], LEVELS)

/** A word that would show a push. */
@Composable
private fun Neighbour() = BasicText("neighbour", style = Ds.type.value)
