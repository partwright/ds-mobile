package ds.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.widgets.Back
import ds.widgets.Button
import ds.widgets.ButtonKind
import ds.widgets.CheckRow
import ds.widgets.Group
import ds.widgets.IconButton
import ds.widgets.Knob
import ds.widgets.Label
import ds.widgets.Screen
import ds.widgets.Select
import ds.widgets.Tag
import ds.widgets.Tone
import kotlinx.coroutines.delay

/** A phone's height in real dp at every density: what a screen has to fit. */
val PHONE_HEIGHT = 780.dp

/** A keyboard's height, in real dp as the phone's. */
val KEYBOARD_HEIGHT = 290.dp

/** No keyboard open. */
val NO_KEYS = 0.dp

/** A phone drawn in the gallery: [keys] high of it a keyboard, which the [screen] is told of. */
@Composable
internal fun Phone(name: String, keys: Dp = NO_KEYS, screen: @Composable (keyboard: WindowInsets) -> Unit) {
    Label(name, Modifier.padding(start = Ds.space.space2, top = Ds.space.space3, bottom = Ds.space.space1))
    val factor = Ds.density.factor
    Box(Modifier.fillMaxWidth().height(PHONE_HEIGHT / factor).border(Ds.theme.shape.hairline, Ds.palette.line)) {
        screen(WindowInsets(bottom = keys / factor))
        if (keys > NO_KEYS) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(keys / factor).background(Ds.palette.raised), Alignment.Center) {
                BasicText("the keyboard", style = Ds.type.micro)
            }
        }
    }
}

/** Where the example's last backup stands: the tag's word and tone, and the line beside it. */
private enum class Backup(val word: String, val tone: Tone?, val line: String) {
    FAILED("Failed", Tone.DANGER, "No space left"),
    BUSY("Busy", Tone.BUSY, "40 of 112 files"),
    DONE("Done", Tone.OK, "Just now"),
    DELETED("Deleted", null, "Undo brings it back"),
}

// How long the example's backup runs, in ms.
private const val RUN = 2500L

/** A screen built of the library's parts alone; [play] runs a backup. */
@Composable
internal fun BackupScreen(keyboard: WindowInsets, play: Int = 0) {
    var state by remember { mutableStateOf(Backup.FAILED) }
    var before by remember { mutableStateOf(Backup.FAILED) }
    var run by remember { mutableIntStateOf(0) }
    var photos by remember { mutableStateOf(false) }
    var dedupe by remember { mutableStateOf(true) }
    var keep by remember { mutableStateOf("30 d") }
    LaunchedEffect(play, run) {
        if (play + run == 0) return@LaunchedEffect
        state = Backup.BUSY
        delay(RUN)
        state = Backup.DONE
    }
    val gone = state == Backup.DELETED
    Screen(
        "Backup",
        onBack = Back("backup_back") {},
        state = {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Ds.space.space1), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText("Last backup", style = Ds.type.value)
                    BasicText(state.line, style = Ds.type.micro)
                }
                Tag(state.word, tone = state.tone, reserve = Backup.entries.map { it.word })
            }
        },
        secondary = {
            IconButton(Icons.restore, "Restore", "backup_restore", word = "Restore") {}
            IconButton(Icons.share, "Share", "backup_share", word = "Share") {}
            IconButton(
                if (gone) Icons.undo else Icons.delete,
                if (gone) "Undo" else "Delete",
                "backup_delete",
                Modifier.testTag("backup-delete"),
                if (gone) "Undo" else "Delete",
                if (gone) ButtonKind.SECONDARY else ButtonKind.DANGER,
                enabled = state != Backup.BUSY,
                reserve = listOf("Delete", "Undo"),
                whyDisabled = "Wait for the backup",
            ) {
                if (gone) {
                    state = before
                } else {
                    before = state
                    state = Backup.DELETED
                }
            }
        },
        main = {
            Button(
                if (state == Backup.BUSY) "Backing up" else "Back up now",
                "backup_run",
                Modifier.testTag("backup-run"),
                ButtonKind.PRIMARY,
                busy = state == Backup.BUSY,
                reserve = listOf("Back up now", "Backing up"),
            ) { run++ }
        },
        keyboard = keyboard,
    ) {
        Group("What") {
            CheckRow("Include photos", photos, "backup_include_photos", description = "Adds about 2 GB.") { photos = !photos }
            CheckRow("Deduplicate", dedupe, "backup_deduplicate", description = "Stores equal files once." + " " + Samples.explained.expected) { dedupe = !dedupe }
        }
        Knob("Keep backups", canFail = false) { Select(listOf("7 d", "30 d", "All"), keep, { it }, "backup_keep", Modifier.fillMaxWidth(), tag = { "backup-$it" }) { keep = it } }
    }
}

/** More rows than any phone holds; [tag] starts each row's test tag. */
@Composable
internal fun LongList(tag: String) = Group("Everything") {
    repeat(LONG) { i ->
        var on by remember { mutableStateOf(i % 2 == 0) }
        CheckRow("Row ${i + 1} of $LONG", on, "long_list_row", Modifier.testTag("$tag-$i"), "Still going.") { on = !on }
    }
}

private const val LONG = 20
