package ds.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ds.widgets.Back
import ds.widgets.Button
import ds.widgets.CheckRow
import ds.widgets.Field
import ds.widgets.FloatingWindow
import ds.widgets.Fold
import ds.widgets.Folds
import ds.widgets.Group
import ds.widgets.Hint
import ds.widgets.IconButton
import ds.widgets.KeyButton
import ds.widgets.KeyState
import ds.widgets.Keys
import ds.widgets.LinkRow
import ds.widgets.Progress
import ds.widgets.Said
import ds.widgets.SearchHits
import ds.widgets.Select
import ds.widgets.StepBar
import ds.widgets.Stepper
import ds.widgets.Tabs
import ds.widgets.Tag
import ds.widgets.Tone
import ds.widgets.TopBar
import ds.widgets.WindowPlace
import java.io.File
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a screen reader is told: each control's role and state. */
@OptIn(ExperimentalTestApi::class)
class SpokenTest {
    @Test
    fun controlsSayTheirRoleAndState() {
        var ran = 0
        stage(content = {
            Column {
                Button("Go", "button_go", Modifier.testTag("on")) { ran++ }
                Button("Go", "button_go", Modifier.testTag("off"), enabled = false, whyDisabled = "Needs one backup first") { ran++ }
                Button("Go", "button_go", Modifier.testTag("busy"), busy = true) { ran++ }
                CheckRow("Wi-Fi", true, "checkrow_wi_fi", Modifier.testTag("checked")) {}
                CheckRow("Wi-Fi", false, "checkrow_wi_fi", Modifier.testTag("unchecked")) {}
                Select(listOf("S", "M"), "S", { it }, "select") {}
                Select(Samples.months, Samples.months[0], { it }, "select", Modifier.testTag("months")) {}
                Tabs(listOf("General", "About"), "General", { it }, "tabs") {}
            }
        }) {
            onNodeWithTag("on").assert(role(Role.Button)).assertIsEnabled().performClick()
            // Read with the button, since TalkBack can press nothing on a disabled one; a tap shows it too.
            onNodeWithTag("off").assert(role(Role.Button)).assertIsNotEnabled()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Needs one backup first")).performClick()
            onNodeWithTag("busy").assert(role(Role.Button)).assertIsNotEnabled()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate)).performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(1, ran, "only the button that is on ran")
            onNodeWithTag("checked").assert(role(Role.Checkbox)).assertIsOn()
            onNodeWithTag("unchecked").assert(role(Role.Checkbox)).assertIsOff()
            onNodeWithTag("S").assert(role(Role.RadioButton)).assertIsSelected()
            onNodeWithTag("M").assert(role(Role.RadioButton)).assertIsNotSelected()
            onNode(role(Role.DropdownList)).assertExists()
            onNodeWithTag("General").assert(role(Role.Tab)).assertIsSelected()
            onNodeWithTag("About").assert(role(Role.Tab)).assertIsNotSelected()
        }
    }

    @Test
    fun theNewWidgetsSayTheirNameRoleAndState() {
        stage(content = {
            Column {
                IconButton(Icons.share, "Share", "iconbutton_share", Modifier.testTag("icon"), word = "Send") {}
                IconButton(Icons.share, "Share", "iconbutton_share", Modifier.testTag("icon-off"), enabled = false, whyDisabled = "Nothing yet") {}
                Tag("Failed", Modifier.testTag("tag"), Tone.DANGER)
                Progress(0.4f, Modifier.testTag("progress"))
                Progress(null, Modifier.testTag("unknown"))
                Field("x", {}, "field", Modifier.testTag("field"), error = "Too short.")
                CheckRow("Off", true, "checkrow_off", Modifier.testTag("check-off"), enabled = false) {}
                CheckRow("Deduplicate", true, "checkrow_deduplicate", description = "Once.", hint = { Hint("More.", "deduplicate_hint") }) {}
                Select(listOf("S", "M"), "S", { it }, "select", enabled = false) {}
                Select(Samples.months, Samples.months[0], { it }, "select", enabled = false) {}
                Group("What") { CheckRow("Wi-Fi", true, "checkrow_wi_fi") {} }
                TopBar("Backup", onBack = null)
            }
        }) {
            onNodeWithTag("icon").assert(role(Role.Button)).assertIsEnabled().assertContentDescriptionEquals("Share").assert(hasText("Send").not())
            onNodeWithTag("icon-off").assertIsNotEnabled().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Nothing yet"))
            onNodeWithText("Failed").assertHasNoClickAction()
            onNodeWithTag("progress").assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.4f, 0f..1f)))
            onNodeWithTag("unknown").assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate))
            onNode(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Too short.")).assertExists()
            onNodeWithText("Too short.").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
            onNodeWithTag("check-off").assert(role(Role.Checkbox)).assertIsOn().assertIsNotEnabled()
            // The mark is a node of its own, not words of the row's.
            onNodeWithText("Deduplicate").assert(role(Role.Checkbox)).assertIsOn().assertTextEquals("Deduplicate", "Once.")
            onNodeWithTag("S").assertIsSelected().assertIsNotEnabled()
            onNode(role(Role.DropdownList)).assertIsNotEnabled()
            onNodeWithText("WHAT").assert(isHeading())
            onNodeWithText("Backup").assert(isHeading())
            val mark = onNodeWithContentDescription("What it means").assert(role(Role.Button)).assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
            mark.performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            mark.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
        }
    }

    @Test
    fun aRowSaysItsNameNoteAndStateInOneAndWhetherItIsOpen() {
        stage(content = {
            Column {
                LinkRow("Tools", "row", Modifier.testTag("link"), Said.Words("What agents may use"), Said.Tag("3 missing", Tone.DANGER)) {}
                Fold("Log lines", "fold", Folds(), Modifier.testTag("fold"), state = Said.Words("2000 lines")) { BasicText("inside") }
                SearchHits(listOf("Shell"), { it }, { "Tools" }, "Nothing", "hit") {}
                SearchHits(emptyList<String>(), { it }, { it }, "Nothing", "hit") {}
            }
        }) {
            // The arrow is drawn and never read.
            onNodeWithTag("link").assert(role(Role.Button)).assertTextEquals("Tools", "What agents may use", "3 missing")
                .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Expand))
            val fold = onNodeWithTag("fold").assert(role(Role.Button)).assertTextEquals("Log lines", "2000 lines")
            // What Android reads as "collapsed" and "expanded".
            fold.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Collapse))
            fold.performSemanticsAction(SemanticsActions.Expand)
            mainClock.advanceTimeBy(SETTLE_MS)
            onNodeWithText("inside").assertExists()
            fold.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse)).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Expand))
            fold.performSemanticsAction(SemanticsActions.Collapse)
            mainClock.advanceTimeBy(SETTLE_MS)
            onNodeWithText("inside").assertDoesNotExist()
            onNodeWithTag("Shell").assert(role(Role.Button)).assertTextEquals("Shell", "Tools")
            onNodeWithText("Nothing").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        }
    }

    /** A mark that names itself is said with the row, one that does not is not a stop of its own. */
    @Test
    fun aRowsMarkIsPartOfItOrSilent() = stage(content = {
        val named = @Composable { Box(Modifier.size(12.dp).semantics { contentDescription = "Claude" }) }
        val silent = @Composable { Box(Modifier.size(12.dp).testTag("silent")) }
        Column {
            LinkRow("Usage", "row", Modifier.testTag("link"), before = named, after = silent) {}
            Fold("Usage", "row", Folds(), Modifier.testTag("fold"), before = silent, after = named) {}
        }
    }) {
        listOf("link", "fold").forEach { onNodeWithTag(it).assertContentDescriptionEquals("Claude").assertTextEquals("Usage") }
        onNodeWithTag("silent").assertDoesNotExist()
    }

    @Test
    fun aKeySaysItsNameItsStateAndItsOwnHold() = stage(content = {
        Keys(named = true) {
            Column {
                SampleKey("Enter", modifier = Modifier.testTag("plain"))
                SampleKey("Ctrl", state = KeyState.ARMED, modifier = Modifier.testTag("armed"), onHold = {})
                KeyButton("Picture", "key", Modifier.testTag("picture"), onTap = null) {}
            }
        }
    }) {
        onNodeWithTag("plain").assert(role(Role.Button)).assertContentDescriptionEquals("Enter").assert(hasText("Enter").not())
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected).not()).assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick).not())
        onNodeWithTag("armed").assertIsSelected().assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))
        onNodeWithTag("picture").assertContentDescriptionEquals("Picture").assertHasNoClickAction()
    }

    /** Everything a finger does to a place, a screen reader does by its actions. */
    @Test
    fun aSwapSaysWhatIsInAPlaceAndThatItIsPickedUp() = stage(content = { Arranged(movable = { it != 0 }) }) {
        val hold = SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)
        onNodeWithTag("cell-0").assertContentDescriptionEquals("Log").assertHasNoClickAction().assert(hold.not())
        onNodeWithTag("cell-1").assert(role(Role.Button)).assertContentDescriptionEquals("Enter").assert(hold)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected).not()).performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(SETTLE_MS)
        onNodeWithTag("cell-1").assertIsSelected()
        onNodeWithTag("cell-4").assertContentDescriptionEquals("Empty").performSemanticsAction(SemanticsActions.OnLongClick)
        mainClock.advanceTimeBy(SETTLE_MS)
        onNodeWithTag("cell-0").assertContentDescriptionEquals("Back")
    }

    @Test
    fun aSteppersButtonsHaveNames() {
        var n = 3
        stage(content = { Stepper(n, 0..3, "keep") { n = it } }) {
            onNodeWithTag("keep_up").assert(role(Role.Button)).assertIsNotEnabled().assertContentDescriptionEquals("More").assert(hasText("+").not())
            onNodeWithTag("keep_down").assert(role(Role.Button)).assertIsEnabled().assertContentDescriptionEquals("Less").assert(hasText("-").not()).performClick()
            assertEquals(2, n)
        }
    }

    /** Every word the library says itself, in the phone's language: none left in English. */
    @Test
    fun theLibrarysOwnWordsAreTranslated() {
        val files = listOf("values", "values-ru").map { File(System.getProperty("ds.widgets"), "../../../composeResources/$it/strings.xml").readText() }
        val (english, russian) = files.map { file -> Regex("""name="(\w+)">([^<]+)<""").findAll(file).associate { it.groupValues[1] to it.groupValues[2] } }
        assertEquals(english.keys, russian.keys)
        val system = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ru-RU"))
        try {
            stage(content = {
                Column {
                    TopBar("Backup", onBack = Back("back", "arrow") {})
                    Hint("Once.", "hint", Modifier.testTag("hint"))
                    Stepper(1, 0..3, "keep") {}
                    StepBar(1, 3) {}
                    FloatingWindow(WindowPlace(0f, 0f), DpSize(100.dp, 50.dp), {}, "window", Modifier.height(100.dp), onClose = {}) {}
                    Arranged()
                }
            }) {
                onNodeWithTag("arrow").assert(role(Role.Button)).assertContentDescriptionEquals("Назад")
                onNodeWithTag("hint").assertContentDescriptionEquals("Что это значит")
                onNodeWithTag("keep_down").assertContentDescriptionEquals("Уменьшить")
                onNodeWithTag("keep_up").assertContentDescriptionEquals("Увеличить")
                onNodeWithText("1 из 3").assertExists()
                listOf("Переместить", "Закрыть").forEach { onNodeWithContentDescription(it).assertExists() }
                onNodeWithTag("cell-4").assertContentDescriptionEquals("Пусто")
            }
        } finally {
            Locale.setDefault(system)
        }
    }

    private fun role(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
}
