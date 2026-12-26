package ds.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import ds.theme.DsTheme
import ds.theme.DsWindow
import ds.theme.Track
import ds.theme.Tracked
import ds.widgets.ActionRow
import ds.widgets.Back
import ds.widgets.Button
import ds.widgets.CheckRow
import ds.widgets.Field
import ds.widgets.FloatingWindow
import ds.widgets.Fold
import ds.widgets.Grip
import ds.widgets.Hint
import ds.widgets.IconButton
import ds.widgets.InlineLink
import ds.widgets.KeyButton
import ds.widgets.Knob
import ds.widgets.LinkRow
import ds.widgets.ManyRow
import ds.widgets.MenuAction
import ds.widgets.Reorder
import ds.widgets.Said
import ds.widgets.Screen
import ds.widgets.SearchHits
import ds.widgets.Select
import ds.widgets.SelectRow
import ds.widgets.Stepper
import ds.widgets.TabPager
import ds.widgets.Tabs
import ds.widgets.Textarea
import ds.widgets.TopBar
import ds.widgets.WindowPlace
import ds.widgets.rememberFolds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What each widget reports: one event per action, before the app's callback, and nothing personal. */
@OptIn(ExperimentalTestApi::class)
class TrackTest {
    /** Everything said in order: the events, and [CALLBACK] wherever the app's own code ran. */
    private val log = mutableListOf<Any>()
    private val track: Track = { event, properties -> log += event to properties }
    private fun ran() {
        log += CALLBACK
    }

    private fun staged(content: @Composable () -> Unit, test: DesktopComposeUiTest.() -> Unit) = stage(track = track, content = content, test = test)

    /** [act], then exactly [expected] since the last time. */
    private fun DesktopComposeUiTest.says(vararg expected: Any, act: DesktopComposeUiTest.() -> Unit) {
        log.clear()
        act()
        mainClock.advanceTimeBy(SETTLE_MS)
        assertEquals(expected.toList(), log.toList())
    }

    private fun DesktopComposeUiTest.tap(tag: String) {
        onNodeWithTag(tag).performClick()
    }

    /** The tag is on the field with its error line, the text inside it. */
    private fun DesktopComposeUiTest.type(tag: String, text: String) {
        onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(tag))).performTextInput(text)
    }

    @Test
    fun aButtonReportsAPressAndATapWhileOff() = staged({
        Column {
            Button("Go", "go", Modifier.testTag("on")) { ran() }
            Button("Go", "go", Modifier.testTag("off"), enabled = false, whyDisabled = "Later") { ran() }
            Button("Go", "go", Modifier.testTag("mute"), enabled = false) { ran() }
            Button("Go", "go", Modifier.testTag("busy"), busy = true) { ran() }
            IconButton(Icons.share, "Share", "share", Modifier.testTag("icon")) { ran() }
            IconButton(Icons.share, "Share", "share", Modifier.testTag("icon-off"), enabled = false, whyDisabled = "Later") { ran() }
        }
    }) {
        says("go" to mapOf(Tracked.ENABLED to "true"), CALLBACK) { tap("on") }
        says("go" to mapOf(Tracked.ENABLED to "false")) { tap("off") }
        says { tap("mute") }
        says { tap("busy") }
        says("share" to mapOf(Tracked.ENABLED to "true"), CALLBACK) { tap("icon") }
        says("share" to mapOf(Tracked.ENABLED to "false")) { tap("icon-off") }
    }

    /** Once a press: a held key that repeats is one action, and the name in a toast is none. */
    @Test
    fun aKeyReportsAPressAndWhetherItWasHeld() = staged({
        Column {
            KeyButton("Enter", "enter", Modifier.size(KEY_DP.dp).testTag("tap"), onTap = { ran() }) {}
            KeyButton("Slash", "slash", Modifier.size(KEY_DP.dp).testTag("menu"), onHold = { ran() }, onTap = { ran() }) {}
            KeyButton("Left", "left", Modifier.size(KEY_DP.dp).testTag("repeat"), repeats = true, onTap = { ran() }) {}
            KeyButton("Picture", "picture", Modifier.size(KEY_DP.dp).testTag("picture"), onTap = null) {}
        }
    }) {
        fun hold(tag: String) {
            onNodeWithTag(tag).performTouchInput { down(center) }
            mainClock.advanceTimeBy(HOLD_MS)
            onNodeWithTag(tag).performTouchInput { up() }
        }
        val tapped = mapOf(Tracked.HELD to "false")
        val held = mapOf(Tracked.HELD to "true")
        says("enter" to tapped, CALLBACK) { tap("tap") }
        says { hold("tap") }
        // The name it said floats over the next key until it is read.
        mainClock.advanceTimeBy(HOLD_MS * 2)
        says("slash" to tapped, CALLBACK) { tap("menu") }
        says("slash" to held, CALLBACK) { hold("menu") }
        says("left" to tapped, CALLBACK) { tap("repeat") }
        says { tap("picture") }
        log.clear()
        hold("repeat")
        assertEquals<Any>("left" to held, log.first())
        assertTrue(log.size > 2 && log.drop(1).all { it == CALLBACK }, "$log")
    }

    @Test
    fun aCheckRowReportsItsNewState() = staged({
        var on by remember { mutableStateOf(false) }
        Column {
            CheckRow("Wi-Fi", on, "wifi", Modifier.testTag("row"), "Never on mobile data.") { ran(); on = !on }
            CheckRow("Off", false, "off", Modifier.testTag("off"), enabled = false) { ran() }
        }
    }) {
        says("wifi" to mapOf(Tracked.CHECKED to "true"), CALLBACK) { onNodeWithText("Wi-Fi").performClick() }
        says("wifi" to mapOf(Tracked.CHECKED to "false"), CALLBACK) { onNodeWithText("Wi-Fi").performClick() }
        says { tap("off") }
    }

    @Test
    fun aHintReportsItsOpeningAndNotItsClosing() = staged({
        Knob("Name", hint = { Hint("Yours.", "name_hint") }) {}
    }) {
        val mark = onNodeWithContentDescription(HINT)
        says("name_hint" to emptyMap<String, String>()) { mark.performSemanticsAction(SemanticsActions.Expand) }
        says { mark.performSemanticsAction(SemanticsActions.Collapse) }
        says("name_hint" to emptyMap<String, String>()) { mark.performClick() }
    }

    @Test
    fun aChoiceReportsItsIndex() = staged({
        Column {
            Select(listOf("S", "M"), "S", { it }, "size") { ran() }
            Select(Samples.months, Samples.months[0], { it }, "month", Modifier.testTag("months")) { ran() }
            Tabs(listOf("General", "About"), "General", { it }, "page") { ran() }
            SelectRow("Size", listOf("XS", "XL"), "XS", { it }, "row") { ran() }
            SelectRow("Colour", listOf("Red", "Green", "Blue", "Black"), "Red", { it }, "menu", Modifier.testTag("menu"), footer = {
                MenuAction("Refresh", "menu_refresh") { ran() }
            }) { ran() }
            ManyRow("Days", listOf("Mon", "Tue"), listOf("Mon"), { it }, "many", Modifier.testTag("many")) { ran() }
        }
    }) {
        says("size" to mapOf(Tracked.INDEX to "1"), CALLBACK) { tap("M") }
        says { tap("months") }
        // From a popup's window of its own.
        says("month" to mapOf(Tracked.INDEX to "2"), CALLBACK) { tap("March") }
        says("page" to mapOf(Tracked.INDEX to "1"), CALLBACK) { tap("About") }
        says("row" to mapOf(Tracked.INDEX to "1"), CALLBACK) { tap("XL") }
        says { tap("menu") }
        says("menu" to mapOf(Tracked.INDEX to "1"), CALLBACK) { tap("Green") }
        says { tap("menu") }
        says("menu_refresh" to emptyMap<String, String>(), CALLBACK) { tap("Refresh") }
        says("menu" to mapOf(Tracked.INDEX to "1"), CALLBACK) { tap("Green") }
        says { tap("many") }
        says("many" to mapOf(Tracked.INDEX to "1", Tracked.CHECKED to "true"), CALLBACK) { tap("Tue") }
    }

    @Test
    fun aPagerReportsATapAndASwipeOnce() = staged({
        var page by remember { mutableStateOf("One") }
        TabPager(listOf("One", "Two", "Three"), page, { it }, "pager", onPick = { ran(); page = it }) {
            Box(Modifier.fillMaxWidth().height(200.dp).testTag("page-$it"))
        }
    }) {
        says("pager" to mapOf(Tracked.INDEX to "1"), CALLBACK) { tap("Two") }
        says("pager" to mapOf(Tracked.INDEX to "2"), CALLBACK) { onNodeWithTag("page-Two").performTouchInput { swipeLeft() } }
    }

    @Test
    fun aLinkInAReasonReportsItsTap() = staged({
        ActionRow("Account", "", links = listOf(InlineLink("Its key", "key") { ran() })) {}
    }) {
        says("key" to emptyMap<String, String>(), CALLBACK) { onNodeWithText("Its key").performFirstLinkClick() }
    }

    @Test
    fun aRowReportsItsOpeningAndAHitItsPlace() = staged({
        val folds = rememberFolds()
        Column {
            LinkRow("Tools", "tools", Modifier.testTag("link")) { ran() }
            Fold("Shell", "shell", folds, Modifier.testTag("shell")) {}
            Fold("Camera", "camera", folds, Modifier.testTag("camera")) {}
            SearchHits(listOf("a", "b"), { it }, { it }, "Nothing", "hit") { ran() }
        }
    }) {
        says("tools" to emptyMap<String, String>(), CALLBACK) { tap("link") }
        says("shell" to mapOf(Tracked.OPEN to "true")) { tap("shell") }
        // Closed by the other's opening, which nobody asked of it.
        says("camera" to mapOf(Tracked.OPEN to "true")) { tap("camera") }
        says("camera" to mapOf(Tracked.OPEN to "false")) { tap("camera") }
        says("hit" to mapOf(Tracked.INDEX to "1"), CALLBACK) { tap("b") }
    }

    @Test
    fun aStepperReportsItsDirection() = staged({
        var n by remember { mutableStateOf(1) }
        Stepper(n, 0..2, "count") { ran(); n = it }
    }) {
        says("count" to mapOf(Tracked.DIRECTION to Tracked.UP), CALLBACK) { onNodeWithTag("count_up").performClick() }
        says { onNodeWithTag("count_up").performClick() }
        says("count" to mapOf(Tracked.DIRECTION to Tracked.DOWN), CALLBACK) { onNodeWithTag("count_down").performClick() }
    }

    @Test
    fun aReorderReportsBothPlacesOnceAtTheDrop() = staged({
        var rows by remember { mutableStateOf(listOf("a", "b", "c")) }
        Reorder(rows, { it }, { from, to -> ran(); rows = rows.toMutableList().apply { add(to, removeAt(from)) } }, "rows") { row ->
            Grip(Modifier.testTag("grip-$row").height(ROW_DP.dp))
        }
    }) {
        says("rows" to mapOf(Tracked.FROM to "0", Tracked.TO to "1"), CALLBACK) {
            onNodeWithTag("grip-a").performTouchInput {
                down(center)
                // Past the touch slop and the next row's middle, short of the row after it.
                repeat(3) { moveBy(Offset(0f, height * 0.5f)) }
                up()
            }
        }
        says("rows" to mapOf(Tracked.FROM to "2", Tracked.TO to "1"), CALLBACK) {
            onNodeWithTag("grip-c").performCustomAccessibilityActionWithLabel("Move up")
        }
        says { onNodeWithTag("grip-b").performTouchInput { click() } }
    }

    @Test
    fun aWindowReportsItsMoveAndItsCloseAndNoPlace() = staged({
        FloatingWindow(WindowPlace(0f, 0f), DpSize(100.dp, 50.dp), { ran() }, "window", Modifier.height(ROW_DP.dp * 5), onClose = { ran() }) {}
    }) {
        says("window" to emptyMap<String, String>(), CALLBACK) {
            onNodeWithContentDescription("Move").performTouchInput {
                down(center)
                repeat(3) { moveBy(Offset(width.toFloat(), 0f)) }
                up()
            }
        }
        says("window" + Tracked.CLOSE to mapOf(Tracked.HELD to "false"), CALLBACK) { onNodeWithContentDescription("Close").performClick() }
    }

    /** The places alone: what stood in them may be a phrase someone wrote. */
    @Test
    fun aSwapReportsItsPlacesAndNeverTheThing() = staged({ Arranged() }) {
        fun hold(tag: String) = onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnLongClick)
        says { tap("cell-0") }
        says("swap" to mapOf(Tracked.FROM to "0", Tracked.TO to "4")) { tap("cell-4") }
        says("swap" to mapOf(Tracked.FROM to "1")) { hold("cell-1") }
        says { tap("cell-1") }
        says("swap" to mapOf(Tracked.TO to "1")) { onNodeWithContentDescription("Share").performClick() }
    }

    @Test
    fun aFieldReportsOneEditWhenItIsLeft() {
        var open by mutableStateOf(true)
        staged({
            if (open) {
                Column {
                    var name by remember { mutableStateOf("") }
                    var notes by remember { mutableStateOf("") }
                    Field(name, { name = it }, "name", Modifier.testTag("name"))
                    Textarea(notes, { notes = it }, "notes", Modifier.testTag("notes"))
                }
            }
        }) {
            says { tap("name") }
            says { tap("notes") }
            says {
                type("name", "a")
                type("name", "b")
            }
            says("name" to emptyMap<String, String>()) { tap("notes") }
            says { tap("name") }
            says { type("notes", "c") }
            says("notes" to emptyMap<String, String>()) { tap("name") }
            // The screen closing on a field still typed in, as a Save button does on Android.
            says { type("name", "d") }
            says("name" to emptyMap<String, String>()) { open = false }
        }
    }

    @Test
    fun goingBackReportsWhatAsked() {
        // What a window turns Android's Back into; the test scene has no window to do it.
        val system = DirectNavigationEventInput()
        val screens = listOf<@Composable () -> Unit>(
            { TopBar("Backup", Back("leave") { ran() }) },
            { Screen("Backup", Back("leave") { ran() }, Modifier.height(PHONE_HEIGHT), keyboard = WindowInsets(0, 0, 0, 0)) {} },
        )
        screens.forEach { screen ->
            staged({
                val owner = checkNotNull(LocalNavigationEventDispatcherOwner.current)
                DisposableEffect(owner) {
                    owner.navigationEventDispatcher.addInput(system)
                    onDispose { owner.navigationEventDispatcher.removeInput(system) }
                }
                screen()
            }) {
                says("leave" to mapOf(Tracked.BY to Tracked.ARROW), CALLBACK) { onNodeWithContentDescription("Back").performClick() }
                says("leave" to mapOf(Tracked.BY to Tracked.SYSTEM), CALLBACK) { runOnUiThread { system.backCompleted() } }
            }
        }
    }

    @Test
    fun aWindowKeepsTheTrackerAndAThemeInsideHasItsOwn() {
        val inner = mutableListOf<String>()
        staged({
            Column {
                Popup { DsWindow { Button("Go", "popup", Modifier.testTag("popup")) {} } }
                Dialog({}, DialogProperties()) { DsWindow { Button("Go", "dialog", Modifier.testTag("dialog")) {} } }
                DsTheme({ event, _ -> inner += event }) { Button("Go", "nested", Modifier.testTag("nested")) {} }
            }
        }) {
            says("popup" to mapOf(Tracked.ENABLED to "true")) { onNodeWithTag("popup").performSemanticsAction(SemanticsActions.OnClick) }
            says("dialog" to mapOf(Tracked.ENABLED to "true")) { tap("dialog") }
            says { onNodeWithTag("nested").performSemanticsAction(SemanticsActions.OnClick) }
            assertEquals(listOf("nested"), inner)
        }
    }

    /** The hard rule of [Track]: no typed text, no label, no value, in any widget. */
    @Test
    fun nothingPersonalIsReported() {
        val options = listOf("$MARKER 0", "$MARKER 1")
        val many = List(MANY) { "$MARKER, long enough for a dropdown, $it" }
        staged({
            Column {
                var name by remember { mutableStateOf("") }
                var secret by remember { mutableStateOf("") }
                var notes by remember { mutableStateOf("") }
                Field(name, { name = it }, "name", Modifier.testTag("name"), placeholder = MARKER, error = MARKER)
                Field(secret, { secret = it }, "secret", Modifier.testTag("secret"), secret = true)
                Textarea(notes, { notes = it }, "notes", Modifier.testTag("notes"), error = MARKER)
                Select(options, options[0], { it }, "cells", tag = { "cell-${options.indexOf(it)}" }) {}
                Select(many, many[0], { it }, "dropdown", Modifier.testTag("dropdown"), tag = { "option-${many.indexOf(it)}" }) {}
                Tabs(options, options[0], { it }, "tabs", tag = { "tab-${options.indexOf(it)}" }) {}
                CheckRow(MARKER, false, "check", Modifier.testTag("check"), MARKER) {}
                Button(MARKER, "button", Modifier.testTag("button")) {}
                Button(MARKER, "button", Modifier.testTag("off"), enabled = false, whyDisabled = MARKER) {}
                IconButton(Icons.share, MARKER, "icon", Modifier.testTag("icon"), MARKER) {}
                KeyButton(MARKER, "key", Modifier.size(KEY_DP.dp).testTag("key"), onTap = {}) {}
                Hint(MARKER, "hint", Modifier.testTag("hint"), MARKER)
                LinkRow(MARKER, "link", Modifier.testTag("link"), Said.Words(MARKER), Said.Tag(MARKER)) {}
                Fold(MARKER, "fold", rememberFolds(), Modifier.testTag("fold"), Said.Words(MARKER), Said.Words(MARKER)) {}
                SearchHits(options, { it }, { it }, MARKER, "hits", tag = { "hits-${options.indexOf(it)}" }) {}
                TopBar(MARKER, Back("back") {}, Modifier.testTag("bar"), "leave")
            }
        }) {
            listOf("name", "secret", "notes").forEach { type(it, MARKER) }
            listOf("cell-1", "dropdown", "option-1", "tab-1", "check", "button", "off", "icon", "key", "link", "fold", "hits-1").forEach {
                tap(it)
                mainClock.advanceTimeBy(SETTLE_MS)
            }
            onNodeWithContentDescription("leave").performClick()
            onNodeWithContentDescription(HINT).performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            // Not a tap: the first card is open, and a tap would only close it.
            onNodeWithTag("hint").performSemanticsAction(SemanticsActions.OnClick)
            mainClock.advanceTimeBy(SETTLE_MS)
        }
        val said = log.map { (it as Pair<*, *>).first }.toSet()
        assertEquals(setOf<Any?>("name", "secret", "notes", "cells", "dropdown", "tabs", "check", "button", "icon", "key", "link", "fold", "hits", "back", "hint"), said)
        assertTrue(log.none { MARKER in it.toString() }, "$log")
    }

    private companion object {
        const val CALLBACK = "callback"
        const val HINT = "What it means"
        const val MARKER = "Margaret"
        const val MANY = 6
        const val KEY_DP = 48

        // Past the hold and a few repeats.
        const val HOLD_MS = 800L
    }
}

// A row tall enough that one drag step stays inside its own half.
private const val ROW_DP = 40
