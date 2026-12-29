package ds.reference

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.widgets.ActionRow
import ds.widgets.Button
import ds.widgets.CheckRow
import ds.widgets.FieldRow
import ds.widgets.Fold
import ds.widgets.Folds
import ds.widgets.Group
import ds.widgets.Hint
import ds.widgets.IconButton
import ds.widgets.Knob
import ds.widgets.Label
import ds.widgets.ManyRow
import ds.widgets.MenuAction
import ds.widgets.LinkRow
import ds.widgets.LocalFound
import ds.widgets.RowIcons
import ds.widgets.Rule
import ds.widgets.Said
import ds.widgets.SearchHits
import ds.widgets.Select
import ds.widgets.SelectRow
import ds.widgets.StepRow
import ds.widgets.TabPager
import ds.widgets.Tone
import ds.widgets.rememberFolds
import kotlinx.coroutines.delay

private const val BEAT = 700L
private const val LINES_STEP = 100
private val LINES = 100..5000

/** The narrowest phone, in real dp at every density. */
private val NARROW = 320.dp

@Composable
private fun Mark(icon: ImageVector) = Image(icon, contentDescription = null, Modifier.size(MARK), colorFilter = ColorFilter.tint(Ds.palette.text))

private val MARK = 16.dp

/** The rows of a settings screen: what opens, what unfolds, what a search finds. */
val ROWS: List<Specimen> = listOf(
    // First: its raised row scrolls itself into view.
    Specimen("SearchHits", Section.ROWS, plays = true) { play ->
        val rows = listOf(Samples.label.expected, Samples.check.expected, Samples.action.expected, Samples.row.expected)
        var found by remember { mutableStateOf(rows[0]) }
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            rows.drop(1).plus(rows[0]).forEach {
                delay(BEAT)
                found = it
            }
        }
        SearchHits(rows, { it }, { Samples.place.expected }, Samples.none, "hit", tag = { "hit-${rows.indexOf(it)}" }) { found = it }
        Named("The row it opened, raised")
        CompositionLocalProvider(LocalFound provides found) {
            Rule()
            Knob(rows[0], description = Samples.about.short, canFail = false) { Typed("found-knob", Samples.value.short) }
            CheckRow(rows[1], true, "checkrow") {}
            ActionRow(rows[2], Samples.why.expected, canFail = false) { Button(Samples.button.expected, "actionrow_button") {} }
            LinkRow(rows[3], "linkrow", note = Said.Words(Samples.about.expected)) {}
        }
        Named("Short and long, then nothing")
        SearchHits(listOf(Samples.row.short, Samples.row.long), { it }, { if (it == Samples.row.short) Samples.place.short else Samples.place.long }, Samples.none, "hit", tag = { "hit-long" }) {}
        SearchHits(emptyList<String>(), { it }, { it }, Samples.none, "hit") {}
    },
    Specimen("LinkRow", Section.ROWS) {
        LinkRow(Samples.row.short, "linkrow") {}
        LinkRow(Samples.row.expected, "linkrow", note = Said.Words(Samples.about.expected)) {}
        LinkRow(Samples.row.expected, "linkrow", note = Said.Words(Samples.about.expected), state = Said.Tag("3 missing", Tone.DANGER)) {}
        LinkRow(Samples.row.expected, "linkrow", state = Said.Words(Samples.unit.expected)) {}
        LinkRow(Samples.row.expected, "linkrow", note = Said.Words(Samples.about.long), noteLines = 1, before = { Mark(Icons.share) }, after = { Mark(Icons.log) }) {}
        LinkRow(Samples.row.long, "linkrow", note = Said.Words(Samples.about.long), state = Said.Tag(Samples.tag.long, Tone.DANGER)) {}
        Group("In a group") {
            LinkRow(Samples.row.short, "linkrow", note = Said.Words(Samples.about.short)) {}
            LinkRow(Samples.row.expected, "linkrow", note = Said.Words(Samples.about.expected), state = Said.Tag("On", Tone.OK)) {}
        }
    },
    Specimen("SelectRow", Section.ROWS) {
        var keep by remember { mutableStateOf("30 d") }
        SelectRow("Keep backups", listOf("7 d", "30 d", "All"), keep, { it }, "selectrow") { keep = it }
        var month by remember { mutableStateOf(Samples.months[3]) }
        SelectRow("Month", Samples.months, month, { it }, "selectrow", description = Samples.about.expected) { month = it }
        SelectRow(Samples.row.long, Samples.months, Samples.months[3], { it }, "selectrow", description = Samples.about.long, hint = { Hint(Samples.explained.long, "selectrow_hint") }) {}
        SelectRow("Model", Samples.months, Samples.months[0], { it }, "selectrow", error = Samples.error.long) {}
        Group("In a group") {
            SelectRow(Samples.row.short, listOf("7 d", "30 d"), "7 d", { it }, "selectrow", description = Samples.about.short) {}
            SelectRow(Samples.row.expected, listOf("7 d", "30 d"), "30 d", { it }, "selectrow", hint = { Hint(Samples.explained.short, "selectrow_hint") }) {}
            // Something to do with the list itself, under it.
            SelectRow("Copy", Samples.months.take(2), Samples.months[1], { it }, "selectrow", footer = {
                MenuAction("Refresh list", "selectrow_refresh") {}
            }) {}
        }
    },
    Specimen("MenuAction", Section.ROWS) {
        MenuAction("Refresh list", "menuaction") {}
        MenuAction("Refreshing", "menuaction", busy = true) {}
    },
    Specimen("ManyRow", Section.ROWS) {
        var spoken by remember { mutableStateOf(Samples.months.take(1)) }
        ManyRow("Months", Samples.months, spoken, { it }, "manyrow", description = Samples.about.expected) {
            spoken = if (it in spoken) spoken - it else spoken + it
        }
    },
    Specimen("FieldRow", Section.ROWS) {
        var name by remember { mutableStateOf("phone") }
        FieldRow("Name", name, { name = it }, "fieldrow", hint = { Hint(Samples.explained.short, "fieldrow_hint") })
        FieldRow(Samples.row.expected, "", {}, "fieldrow", placeholder = "None", error = Samples.error.expected)
    },
    Specimen("RowIcons", Section.ROWS) {
        listOf(Samples.about.expected, "").forEach { why ->
            ActionRow(Samples.row.expected, why, canFail = false) {
                RowIcons {
                    IconButton(Icons.share, "Share", "rowicons_share") {}
                    IconButton(Icons.restore, "Restore", "rowicons_restore") {}
                }
            }
        }
    },
    Specimen("StepRow", Section.ROWS) {
        Group("A value and its stepper in one row") {
            var lines by remember { mutableIntStateOf(2000) }
            StepRow("Log lines", lines, LINES, "steprow", step = LINES_STEP) { lines = it }
            var wait by remember { mutableIntStateOf(30) }
            StepRow("Wait for an answer", wait, 0..90, "steprow", step = 5, label = { "$it s" }, description = Samples.about.expected, hint = { Hint(Samples.explained.short, "steprow_hint") }) { wait = it }
            StepRow(Samples.row.long, 1, 0..3, "steprow", error = Samples.error.expected) {}
        }
    },
    Specimen("TabPager", Section.ROWS) {
        var tab by remember { mutableStateOf(Samples.tabs[1][0]) }
        TabPager(Samples.tabs[1], tab, { it }, "tabpager", onPick = { tab = it }) { page ->
            Group(page) { repeat(Samples.tabs[1].indexOf(page) + 1) { LinkRow(Samples.row.expected, "linkrow", note = Said.Words(Samples.about.expected)) {} } }
        }
    },
    Specimen("Fold", Section.ROWS, plays = true) { play ->
        val folds = rememberFolds("camera")
        LaunchedEffect(play) {
            if (play == 0) return@LaunchedEffect
            listOf("shell", "names", null, "camera").forEach {
                delay(BEAT)
                folds.open = it
            }
        }
        Rule()
        Tools(folds)
        val narrow = rememberFolds("camera")
        Named("320 dp wide")
        Column(Modifier.width(NARROW / Ds.density.factor).border(Ds.theme.shape.hairline, Ds.palette.line)) { Tools(narrow) }
    },
)

@Composable
private fun Named(text: String) =
    Label(text, Modifier.padding(start = Ds.space.space2, end = Ds.space.space2, top = Ds.space.space3, bottom = Ds.space.space1))

/** What an agent may use, a level each: one open, one lacking a permission, one with a long name. */
@Composable
private fun ColumnScope.Tools(folds: Folds) {
    val levels = listOf("Off", "Ask", "Allow")
    listOf(
        Triple("camera", "Camera", Said.Words("4 calls today, 31 this month")),
        Triple("shell", "Shell", Said.Tag("Needs a permission", Tone.WARN)),
        Triple("names", Samples.row.long, Said.Words(Samples.about.long)),
    ).forEachIndexed { i, (id, name, note) ->
        key(id) {
            var level by remember { mutableStateOf(levels[2 - i]) }
            Fold(
                name,
                "fold",
                folds,
                Modifier.testTag("fold-$id"),
                note = note,
                state = Said.Tag(level, Tone.OK.takeIf { level == levels[2] }),
                key = id,
            ) {
                Knob("Level", description = Samples.about.expected, canFail = false) {
                    Select(levels, level, { it }, "select", Modifier.fillMaxWidth(), tag = { "level-$id-$it" }) { level = it }
                }
                BasicText(Samples.why.expected, Modifier.padding(horizontal = Ds.space.space2), style = Ds.type.micro)
            }
        }
    }
}
