package ds.reference

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.widgets.ActionRow
import ds.widgets.Back
import ds.widgets.Button
import ds.widgets.ButtonKind
import ds.widgets.Check
import ds.widgets.CheckRow
import ds.widgets.Group
import ds.widgets.Hint
import ds.widgets.HintLine
import ds.widgets.InlineLink
import ds.widgets.IconButton
import ds.widgets.KeyButton
import ds.widgets.KeyState
import ds.widgets.KeyTone
import ds.widgets.Keys
import ds.widgets.Knob
import ds.widgets.Label
import ds.widgets.Progress
import ds.widgets.Rule
import ds.widgets.Screen
import ds.widgets.Grip
import ds.widgets.Reorder
import ds.widgets.Select
import ds.widgets.Settled
import ds.widgets.StepBar
import ds.widgets.Stepper
import ds.widgets.Tabs
import ds.widgets.Tag
import ds.widgets.Textarea
import ds.widgets.Tone
import ds.widgets.TopBar
import kotlinx.coroutines.delay

// How long a played state holds before the next, in ms: long enough to see it.
private const val BEAT = 700L
private const val STEPS = 10

private val KEY = 55.dp
private val KEY_TALL = 75.dp
private val KEY_WIDE = 65.dp
private val PLATE = 50.dp

/** A key as an app draws one: its icon at half the cell. */
@Composable
internal fun SampleKey(
    name: String,
    tone: KeyTone = KeyTone.PLAIN,
    state: KeyState = KeyState.REST,
    raised: Boolean = true,
    repeats: Boolean = false,
    modifier: Modifier = Modifier,
    onHold: (() -> Unit)? = null,
) = KeyButton(name, "key", modifier.size(KEY_WIDE), tone, state, raised, repeats, onHold = onHold, onTap = {}) { ink ->
    Symbol(
        when (tone) {
            KeyTone.PLAIN -> Icons.log
            KeyTone.CONFIRM -> Icons.enter
            KeyTone.CANCEL -> Icons.cross
            KeyTone.MOVE -> Icons.left
        },
        ink,
    )
}

@Composable
internal fun Symbol(icon: ImageVector, ink: Color) = Image(icon, contentDescription = null, Modifier.fillMaxSize(0.5f), colorFilter = ColorFilter.tint(ink))

/** Every public widget of `:ds`, by group. */
val SPECIMENS: List<Specimen> = listOf(
    Specimen("TopBar", Section.CHROME) {
        TopBar(Samples.title.short, onBack = Back("back") {})
        TopBar(Samples.title.expected, onBack = Back("back") {}) { Button(Samples.button.short, "topbar_button") {} }
        TopBar(Samples.title.long, onBack = null) { Button(Samples.button.expected, "topbar_button") {} }
    },
    Specimen("Tabs", Section.CHROME, plays = true) { play ->
        Samples.tabs.forEach { options ->
            var tab by remember { mutableStateOf(options[0]) }
            LaunchedEffect(play) {
                if (play == 0) return@LaunchedEffect
                options.drop(1).plus(options[0]).forEach {
                    delay(BEAT)
                    tab = it
                }
            }
            Tabs(options, tab, { it }, "tabs") { tab = it }
        }
    },
    Specimen("StepBar", Section.CHROME, plays = true) { play ->
        var busy by remember { mutableStateOf(false) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            busy = true
            delay(BEAT * 3)
            busy = false
        }
        StepBar(1, 3) { Button("Next", "stepbar_button_next", kind = ButtonKind.PRIMARY, busy = busy) {} }
        StepBar(2, 3, place = Samples.step.long) { Button(Samples.button.long, "stepbar_button", kind = ButtonKind.PRIMARY) {} }
        StepBar(3, 3) { Button("Finish", "stepbar_button_finish", kind = ButtonKind.PRIMARY, enabled = false) {} }
    },
    Specimen("Knob", Section.INPUTS) {
        Knob(Samples.label.short) { Typed("knob-short", placeholder = Samples.placeholder.short) }
        Knob(Samples.label.expected, description = Samples.hint.expected) { Typed("knob-expected", Samples.value.expected) }
        Knob(Samples.label.long, description = Samples.hint.long, hint = { Hint(Samples.explained.long, "knob_hint") }) { Typed("knob-long", placeholder = Samples.placeholder.long) }
        Knob(Samples.label.expected, error = Samples.error.expected) { Typed("knob-error", "asdfgh") }
    },
    Specimen("Field", Section.INPUTS) {
        Knob("Lengths") {
            Samples.value.all.forEachIndexed { i, it -> Typed("field-value-$i", it) }
        }
        Knob("Placeholders") {
            Samples.placeholder.all.forEachIndexed { i, it -> Typed("field-placeholder-$i", placeholder = it) }
        }
        Knob("Secret") { Typed("field-secret", "hunter2", secret = true) }
        Samples.error.all.forEachIndexed { i, it -> Knob("Error") { Typed("field-error-$i", "x", error = it) } }
    },
    Specimen("Textarea", Section.INPUTS) {
        Samples.area.all.forEachIndexed { i, it ->
            var text by remember { mutableStateOf(it) }
            Knob("Notes") { Textarea(text, { text = it }, "textarea", Modifier.testTag("area-$i")) }
        }
        var empty by remember { mutableStateOf("") }
        Knob("Placeholder") { Textarea(empty, { empty = it }, "textarea", Modifier.testTag("area-placeholder"), placeholder = Samples.placeholder.long) }
        var failed by remember { mutableStateOf(Samples.area.expected) }
        Knob("Notes") { Textarea(failed, { failed = it }, "textarea", Modifier.testTag("area-error"), error = Samples.error.long) }
    },
    Specimen("Hint", Section.INPUTS) {
        Side { Samples.explained.all.forEachIndexed { i, it -> Hint(it, "hint", Modifier.testTag("hint-$i")) } }
    },
    Specimen("HintLine", Section.INPUTS) {
        HintLine(Samples.about.expected, Samples.explained.long, "hintline")
        HintLine(Samples.about.long, Samples.explained.short, "hintline")
    },
    Specimen("Stepper", Section.INPUTS, plays = true) { play ->
        var n by remember { mutableIntStateOf(3) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            repeat(STEPS) {
                delay(BEAT / 2)
                n = (n + 1) % STEPS
            }
        }
        Knob("Count") { Stepper(n, 0..9, "stepper_count", Modifier.testTag("stepper-count")) { n = it } }
        var bytes by remember { mutableIntStateOf(999_999) }
        Knob("Bytes, apparently") { Stepper(bytes, 0..999_999, "stepper_bytes", Modifier.testTag("stepper-bytes")) { bytes = it } }
    },
    Specimen("Reorder", Section.CHOICES, plays = true) { play ->
        var rows by remember { mutableStateOf(Samples.check.all) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            repeat(rows.size) {
                delay(BEAT)
                rows = rows.drop(1) + rows.first()
            }
        }
        Reorder(rows, { it }, { from, to -> rows = rows.toMutableList().apply { add(to, removeAt(from)) } }, "reorder") { text ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Grip(Modifier.testTag("grip-${Samples.check.all.indexOf(text)}"))
                BasicText(text, Modifier.weight(1f), style = Ds.type.value, maxLines = 2)
            }
        }
    },
    Specimen("Select", Section.CHOICES, plays = true) { play ->
        Samples.cells.forEachIndexed { i, options ->
            var pick by remember { mutableStateOf(options[1]) }
            LaunchedEffect(play) {
                if (play == 0) return@LaunchedEffect
                options.plus(options[1]).forEach {
                    delay(BEAT)
                    pick = it
                }
            }
            Knob(listOf("Cells, short", "Cells", "Too long for cells")[i]) {
                Select(options, pick, { it }, "select", Modifier.fillMaxWidth(), tag = { "cell-$i-${options.indexOf(it)}" }) { pick = it }
            }
        }
        var size by remember { mutableStateOf(Samples.cells[0][0]) }
        Knob("Cells, as wide as their words") { Select(Samples.cells[0], size, { it }, "select", tag = { "cell-own-${Samples.cells[0].indexOf(it)}" }) { size = it } }
        var month by remember { mutableStateOf(Samples.months[0]) }
        Knob("Dropdown") { Select(Samples.months, month, { it }, "select", Modifier.testTag("months"), tag = { "month-${Samples.months.indexOf(it)}" }) { month = it } }
        Knob("Off", canFail = false) { Select(Samples.cells[1], Samples.cells[1][1], { it }, "select", Modifier.fillMaxWidth(), enabled = false, tag = { "cell-off-$it" }) {} }
        Knob("Dropdown, off", canFail = false) { Select(Samples.months, Samples.months[0], { it }, "select", enabled = false) {} }
        var long by remember { mutableStateOf(Samples.months.last()) }
        Knob("Dropdown, long") { Select(Samples.months, long, { it }, "select", Modifier.testTag("months-long"), tag = { "month-long-${Samples.months.indexOf(it)}" }) { long = it } }
    },
    Specimen("Check", Section.CHOICES, plays = true) { play ->
        var on by remember { mutableStateOf(false) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            repeat(4) {
                delay(BEAT)
                on = !on
            }
        }
        Side {
            Check(false)
            Check(true)
            Check(on)
            Check(false, enabled = false)
            Check(true, enabled = false)
        }
    },
    Specimen("CheckRow", Section.CHOICES, plays = true) { play ->
        Samples.check.all.forEachIndexed { i, label ->
            var on by remember { mutableStateOf(i == 1) }
            LaunchedEffect(play) {
                if (play == 0) return@LaunchedEffect
                delay(BEAT * i)
                on = !on
            }
            CheckRow(label, on, "checkrow", Modifier.testTag("check-$i")) { on = !on }
        }
        CheckRow("Off", false, "checkrow_off", enabled = false) {}
        CheckRow(Samples.check.expected, true, "checkrow", description = Samples.about.long, hint = { Hint(Samples.explained.long, "checkrow_hint") }) {}
        CheckRow(Samples.check.expected, false, "checkrow", error = Samples.error.long) {}
        CheckRow("Off, and on", true, "checkrow_off_and_on", description = Samples.about.expected, enabled = false) {}
    },
    Specimen("Group", Section.CHOICES, plays = true) { play ->
        Samples.about.all.forEachIndexed { i, about ->
            Group(listOf("Short", "Expected", "One wraps, alone")[i]) {
                Samples.check.all.take(if (i == 2) 3 else 2).forEachIndexed { row, label ->
                    var on by remember { mutableStateOf(row == 1) }
                    LaunchedEffect(play) {
                        if (play == 0) return@LaunchedEffect
                        delay(BEAT * row)
                        on = !on
                    }
                    CheckRow(label, on, "group_checkrow", Modifier.testTag("group-$i-$row"), about) { on = !on }
                }
            }
        }
        Group("Actions") {
            ActionRow(Samples.action.short, Samples.why.short) { Button(Samples.button.expected, "group_button") {} }
            ActionRow(Samples.action.expected, Samples.why.expected, error = Samples.error.short) { Button("Retry", "group_button_retry") {} }
        }
    },
    Specimen("Button", Section.ACTIONS, plays = true) { play ->
        var busy by remember { mutableStateOf(false) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            busy = true
            delay(BEAT * 3)
            busy = false
        }
        ButtonKind.entries.forEach { kind ->
            Side {
                Samples.button.all.forEach { Button(it, "button", kind = kind) {} }
            }
            Side {
                Button("Disabled", "button_disabled", kind = kind, enabled = false) {}
                Button("Busy", "button_busy", kind = kind, busy = true) {}
                Button(if (busy) "Playing" else "Play me", "button", kind = kind, busy = busy, reserve = listOf("Play me", "Playing")) {}
            }
        }
        // What can be undone happens at once: its button turns into the way back.
        var gone by remember { mutableStateOf(false) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            gone = true
            delay(BEAT * 3)
            gone = false
        }
        Side {
            // The kind and its words in one box, as the yes to a question has them; an app's delete is a bin.
            @Suppress("RemoveIsABin")
            Button(
                if (gone) "Undo" else "Delete",
                "button",
                Modifier.testTag("undo"),
                if (gone) ButtonKind.SECONDARY else ButtonKind.DANGER,
                reserve = listOf("Delete", "Undo"),
            ) { gone = !gone }
            Button("Restore", "button_restore", enabled = false, whyDisabled = "Needs one backup first") {}
        }
    },
    Specimen("IconButton", Section.ACTIONS, plays = true) { play ->
        var busy by remember { mutableStateOf(false) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            busy = true
            delay(BEAT * 3)
            busy = false
        }
        ButtonKind.entries.forEach { kind ->
            Side {
                IconButton(Icons.share, "Share", "iconbutton_share", kind = kind) {}
                IconButton(Icons.share, "Share", "iconbutton_share", word = "Share", kind = kind) {}
                IconButton(Icons.restore, "Restore", "iconbutton_restore", word = "Отправлено", kind = kind) {}
                IconButton(Icons.log, "Новая запись в журнал", "iconbutton_new", word = "Новая запись", kind = kind) {}
            }
            Side {
                IconButton(Icons.log, "Log", "iconbutton_log", word = "Off", kind = kind, enabled = false, whyDisabled = "Nothing has happened yet") {}
                IconButton(Icons.log, "Log", "iconbutton_log", word = "Busy", kind = kind, busy = true) {}
                IconButton(Icons.restore, "Restore", "iconbutton_restore", word = if (busy) "Wait" else "Restore", kind = kind, busy = busy, reserve = listOf("Restore", "Wait")) {}
            }
        }
        // Four across a phone, wrapping where they do not fit; a button of text as tall.
        var gone by remember { mutableStateOf(false) }
        Side {
            IconButton(Icons.restore, "Restore the last backup", "iconbutton_restore", word = "Restore") {}
            IconButton(Icons.share, "Share", "iconbutton_share", word = "Share") {}
            IconButton(Icons.log, "Log", "iconbutton_log", word = "Log") {}
            IconButton(
                if (gone) Icons.undo else Icons.delete,
                if (gone) "Undo" else "Delete",
                "iconbutton",
                Modifier,
                if (gone) "Undo" else "Delete",
                if (gone) ButtonKind.SECONDARY else ButtonKind.DANGER,
                reserve = listOf("Delete", "Undo"),
            ) { gone = !gone }
            Button("Back up now", "iconbutton_beside") {}
            IconButton(Icons.log, "Problems", "iconbutton_problems", ink = Ds.palette.warn, bare = true) {}
        }
    },
    Specimen("KeyButton", Section.ACTIONS) {
        Side { KeyTone.entries.forEach { SampleKey(it.name.lowercase(), it) } }
        Side {
            KeyState.entries.forEach { SampleKey(it.name.lowercase(), state = it) }
            SampleKey("Bare", raised = false)
            KeyButton("Main", "key", Modifier.size(KEY_WIDE), filled = true, onTap = {}) { Symbol(Icons.share, it) }
            // The app's own colours, and a word under the face that is not the name.
            KeyButton("Undo the last edit", "key", Modifier.size(KEY_WIDE), ink = Ds.palette.muted, accent = Ds.palette.warn, onTap = {}) { Symbol(Icons.undo, it) }
            SampleKey("Repeats", repeats = true)
            SampleKey("Held", onHold = {})
        }
        // Narrowed cells whose fill keeps to one square.
        Row(Modifier.padding(horizontal = Ds.space.space2)) {
            repeat(3) { KeyButton("Plate", "keybutton_plate", Modifier.size(KEY, KEY_TALL), plate = PLATE, onTap = {}) { Symbol(Icons.log, it) } }
        }
    },
    Specimen("Keys", Section.ACTIONS) {
        listOf(false, true).forEach { named ->
            Keys(named) {
                Side {
                    SampleKey("Enter", KeyTone.CONFIRM)
                    SampleKey("Esc", KeyTone.CANCEL)
                    SampleKey("Left", KeyTone.MOVE)
                    SampleKey("Новая запись", state = KeyState.ACTIVE)
                    KeyButton("Control C", "keys_phrase", Modifier.size(KEY_WIDE), word = "Stop", onTap = {}) { BasicText("^C", style = Ds.type.value.copy(color = it)) }
                }
            }
        }
    },
    Specimen("Settled", Section.ACTIONS) {
        Side { Samples.settled.all.forEach { Settled(it) } }
    },
    Specimen("ActionRow", Section.ACTIONS, plays = true) { play ->
        Samples.action.all.zip(Samples.why.all).forEach { (title, why) ->
            ActionRow(title, why) { Button(Samples.button.expected, "actionrow_button") {} }
        }
        ActionRow(Samples.action.expected, Samples.why.expected, error = Samples.error.long) {
            Button("Retry", "actionrow_button_retry") {}
        }
        // It cannot fail, so it keeps no line for an error.
        ActionRow(Samples.action.expected, Samples.why.expected, canFail = false) { Button("Show", "actionrow_button_show") {} }
        ActionRow("Account", "Signed in.", canFail = false, links = listOf(InlineLink("Its key", "actionrow_link") {}, InlineLink("Own server", "actionrow_link") {})) { Button("Sign out", "actionrow_button_out") {} }
        // Install, wait, then fail once and succeed on the retry: the states an action row goes through.
        var state by remember { mutableIntStateOf(0) }
        var fraction by remember { mutableFloatStateOf(0f) }
        val words = listOf(Samples.button.expected, "Retry", Samples.settled.expected)
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            for (attempt in 1..2) {
                state = 1
                repeat(STEPS) {
                    delay(BEAT / 4)
                    fraction = (it + 1f) / STEPS * if (attempt == 1) 0.6f else 1f
                }
                state = if (attempt == 1) 2 else 3
                delay(BEAT * 2)
            }
        }
        ActionRow(
            Samples.action.expected,
            Samples.why.expected,
            error = Samples.error.expected.takeIf { state == 2 },
            details = { if (state == 1) Progress(fraction, Modifier.padding(vertical = Ds.theme.shape.hairline)) },
        ) {
            when (state) {
                3 -> Settled(Samples.settled.expected, reserve = words)
                else -> Button(if (state == 2) "Retry" else Samples.button.expected, "actionrow_button", busy = state == 1, reserve = words) {}
            }
        }
    },
    Specimen("Tag", Section.FEEDBACK, plays = true) { play ->
        val tones = listOf(null, *Tone.entries.toTypedArray())
        val words = listOf("Waiting", "Done", "Busy", "Low space", "Failed")
        Side { tones.forEachIndexed { i, tone -> Tag(words[i], tone = tone) } }
        Side { Samples.tag.all.forEach { Tag(it, tone = Tone.DANGER) } }
        Side { Tag(Samples.tag.long) }
        Side { listOf(Ds.type.micro, Ds.type.value, Ds.type.title).forEach { Tag("Busy", tone = Tone.BUSY, style = it) } }
        var at by remember { mutableIntStateOf(0) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            repeat(tones.size) {
                delay(BEAT)
                at = (at + 1) % tones.size
            }
        }
        Side {
            Tag(words[at], tone = tones[at], reserve = words)
            BasicText("its neighbour", style = Ds.type.micro)
        }
    },
    Specimen("Progress", Section.FEEDBACK, plays = true) { play ->
        var fraction by remember { mutableFloatStateOf(0.4f) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            fraction = 0f
            repeat(STEPS) {
                delay(BEAT / 2)
                fraction = (it + 1f) / STEPS
            }
        }
        Knob("Determinate") {
            Progress(0f)
            Progress(fraction)
            Progress(1f)
        }
        Knob("Unknown length") { Progress(null) }
        Knob("Failed", error = Samples.error.short) { Progress(0.6f, failed = true) }
    },
    Specimen("Label", Section.TYPE) {
        Samples.label.all.forEach { Label(it, Modifier.fillMaxWidth().padding(horizontal = Ds.space.space2, vertical = Ds.space.space1)) }
    },
    Specimen("Rule", Section.TYPE) {
        Rule()
        Rule(Modifier.padding(top = Ds.space.space2), color = Ds.palette.line)
    },
    Specimen("Screen", Section.SCREEN, plays = true) { play ->
        Phone("The example") { BackupScreen(it, play) }
        Phone("Short, nothing but the main action") { keys ->
            Screen(Samples.title.short, onBack = null, main = { Button(Samples.button.short, "screen_button", kind = ButtonKind.PRIMARY) {} }, keyboard = keys) {
                Knob(Samples.label.short) { Typed("screen-short") }
            }
        }
        Phone("Longer than the phone") { keys ->
            Screen(
                Samples.title.long,
                onBack = Back("back") {},
                state = { BasicText(Samples.hint.long, style = Ds.type.micro) },
                secondary = {
                    Button("Skip", "screen_button_skip") {}
                    Button(Samples.button.long, "screen_button") {}
                },
                main = { Button(Samples.button.long, "screen_button", kind = ButtonKind.PRIMARY) {} },
                keyboard = keys,
            ) { LongList("screen-long") }
        }
        Phone("A keyboard open", KEYBOARD_HEIGHT) { keys ->
            Screen(
                "Name",
                onBack = Back("back") {},
                state = { Tag("Not saved", tone = Tone.WARN) },
                main = { Button("Save", "screen_button_save", kind = ButtonKind.PRIMARY) {} },
                keyboard = keys,
            ) { Knob(Samples.label.expected, description = Samples.hint.expected) { Typed("screen-typed", Samples.value.expected) } }
        }
        Phone("Nothing to do but read") { keys ->
            Screen(Samples.title.expected, onBack = Back("back") {}, state = { Tag("Up to date", tone = Tone.OK) }, keyboard = keys) { LongList("screen-read") }
        }
    },
) + ROWS + KEYBOARDS
