package ds.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ds.theme.Ds
import ds.theme.DsDensity
import ds.theme.DsTheme
import ds.theme.Track
import ds.tokens.AllThemes
import ds.tokens.Ground
import ds.tokens.ThemeTokens
import ds.widgets.Button
import ds.widgets.Field
import ds.widgets.Knob
import ds.widgets.Label
import ds.widgets.Select
import ds.widgets.Tabs

/** The reference's tabs: widgets a reader looks for together. */
enum class Section(val label: String) {
    CHROME("Chrome"),
    INPUTS("Inputs"),
    CHOICES("Choices"),
    ROWS("Rows"),
    ACTIONS("Actions"),
    FEEDBACK("Feedback"),
    TYPE("Type"),
    SCREEN("Screen"),
}

/**
 * One public widget drawn in its lengths and states; [name] is the function the gate looks for.
 * [plays] puts a Play button beside it: [draw] gets a count that rises with each press, and runs
 * the widget's transitions when it changes.
 */
class Specimen(val name: String, val group: Section, val plays: Boolean = false, val draw: @Composable ColumnScope.(play: Int) -> Unit)

/** Every specimen of [group] in [theme] with scheme [scheme] at [density], on the scheme's ground, as wide as it is given. */
@Composable
fun Gallery(theme: ThemeTokens, scheme: String, group: Section, modifier: Modifier = Modifier, density: DsDensity = DsDensity.NORMAL) {
    DsTheme(PRINTED, theme, scheme, density) {
        BoxWithConstraints(modifier.fillMaxWidth().background(Ds.palette.bg)) {
            // Not `maxWidth`, which a change of density alone leaves behind.
            val width = with(LocalDensity.current) { constraints.maxWidth.toDp() }
            Column(Modifier.fillMaxWidth()) {
                BasicText(
                    "${theme.meta.label} · $scheme · ${group.label} · ${density.label} · ${width.value.toInt()} dp",
                    Modifier.padding(Ds.space.space2),
                    style = Ds.type.title,
                )
                SPECIMENS.filter { it.group == group }.forEach { Shown(it) }
            }
        }
    }
}

@Composable
private fun Shown(specimen: Specimen) {
    var play by remember { mutableIntStateOf(0) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Ds.space.space2).padding(top = Ds.space.space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(specimen.name, Modifier.weight(1f))
        if (specimen.plays) Button("Play", "play", Modifier.testTag("play-${specimen.name}")) { play++ }
    }
    Column(Modifier.fillMaxWidth()) { specimen.draw(this, play) }
}

/** Where the reference's events go: the terminal of `:reference:run`, logcat on Android. */
private val PRINTED: Track = { event, properties -> println("$event $properties") }

/** A run of short things side by side, wrapping when the width runs out. */
@Composable
internal fun Side(content: @Composable () -> Unit) = FlowRow(
    Modifier.fillMaxWidth().padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
    horizontalArrangement = Arrangement.spacedBy(Ds.space.space1),
    verticalArrangement = Arrangement.spacedBy(Ds.space.space1),
) { content() }

/** A theme and one of its schemes: one entry in the reference's dropdown. */
class Look(val theme: ThemeTokens, val scheme: String) {
    val label: String get() = "${theme.meta.label} · $scheme"

    /** Its ground is dark: what the system bars' icons go light over. */
    val dark: Boolean get() = theme.schemes.first { it.name == scheme }.ground == Ground.DARK
}

/** Every theme with every scheme, in the emitter's order. */
val LOOKS: List<Look> = AllThemes.flatMap { theme -> theme.schemes.map { Look(theme, it.name) } }

private val DsDensity.label: String get() = "$percent %"

/** The window's head: the look and, beside it or on a narrow screen under it, the density; the groups as tabs. */
@Composable
fun Picker(look: Look, density: DsDensity, group: Section, onLook: (Look) -> Unit, onDensity: (DsDensity) -> Unit, onGroup: (Section) -> Unit) {
    DsTheme(PRINTED, look.theme, look.scheme, density) {
        Column(Modifier.background(Ds.palette.bg)) {
            val looks = @Composable {
                Knob("Theme", canFail = false) { Select(LOOKS, look, { it.label }, "look", Modifier.testTag("look"), tag = { "look-${it.theme.meta.name}-${it.scheme}" }, onPick = onLook) }
            }
            val densities = @Composable {
                Knob("Density", canFail = false) { Select(DsDensity.ALL, density, { it.label }, "density", Modifier.testTag("density"), tag = { "density-${it.percent}" }, onPick = onDensity) }
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (constraints.maxWidth < with(LocalDensity.current) { TWO_ACROSS.toPx() }) {
                    Column {
                        looks()
                        densities()
                    }
                } else {
                    Row {
                        Column(Modifier.weight(LOOK_SHARE)) { looks() }
                        Column(Modifier.weight(1f)) { densities() }
                    }
                }
            }
            Tabs(Section.entries, group, { it.label }, "group", tag = { it.name }, onPick = onGroup)
        }
    }
}

// A look's name is about this much longer than a density's.
private const val LOOK_SHARE = 1.5f

/** Under this width the density's dropdown would cut its own percent. */
private val TWO_ACROSS = 320.dp

/**
 * The whole app: the picker, the gallery of the picked group under it, on the look's ground and
 * inside the system bars and the keyboard. [onLook] hears each look shown, the first included.
 */
@Composable
fun Reference(onLook: (Look) -> Unit = {}) {
    // Saved, so a rotation, which starts the activity again, keeps them.
    var at by rememberSaveable { mutableIntStateOf(0) }
    val look = LOOKS[at]
    var percent by rememberSaveable { mutableIntStateOf(DsDensity.NORMAL.percent) }
    val density = DsDensity(percent)
    var group by rememberSaveable { mutableStateOf(Section.entries.first()) }
    LaunchedEffect(look) { onLook(look) }
    DsTheme(PRINTED, look.theme, look.scheme, density) {
        Column(Modifier.fillMaxSize().background(Ds.palette.bg).safeDrawingPadding()) {
            Picker(look, density, group, { at = LOOKS.indexOf(it) }, { percent = it.percent }) { group = it }
            // Keyed, so a group's edits do not leak into the next look or group.
            key(look, group) { Gallery(look.theme, look.scheme, group, Modifier.verticalScroll(rememberScrollState()), density) }
        }
    }
}

/** A [Field] that keeps what is typed into it, starting as [initial]; [tag] is its test tag. */
@Composable
internal fun Typed(tag: String, initial: String = "", placeholder: String = "", secret: Boolean = false, error: String? = null) {
    var text by remember { mutableStateOf(initial) }
    Field(text, { text = it }, "field", Modifier.testTag(tag), placeholder, secret, error)
}
