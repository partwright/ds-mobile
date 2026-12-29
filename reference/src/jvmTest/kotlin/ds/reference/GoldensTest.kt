package ds.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import ds.theme.Ds
import ds.theme.DsDensity
import ds.theme.DsTheme
import ds.tokens.AllThemes
import ds.tokens.ThemeTokens
import ds.widgets.ButtonKind
import ds.widgets.IconButton
import ds.widgets.KeyTone
import ds.widgets.Keys
import ds.widgets.Label
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.fail

/**
 * Every group of the gallery in every theme and scheme at a phone's width and 100 %,
 * against screenshots/; in the first look alone, at a tablet's width and at the other densities,
 * which move layout, not colour. Drawn on Linux alone, since each system smooths text its own
 * way: scripts/goldens.sh, whose `--record` rewrites the shots after a visual change.
 *
 * Gradle gives a process a class, so the shots are dealt out over [SHARDS].
 */
@OptIn(ExperimentalTestApi::class)
abstract class Goldens {
    private val shots = File(System.getProperty("ds.screenshots"))
    private val record = System.getProperty("ds.goldens") == "record"

    @Test
    fun itsShareOfTheShotsMatches() {
        val shard = SHARDS.indexOf(this::class)
        check(shard >= 0) { "${this::class} is not in SHARDS" }
        val problems = (gallery() + pickers() + presses()).filterIndexed { i, _ -> i % SHARDS.size == shard }.mapNotNull(::check)
        if (problems.isNotEmpty()) fail(problems.joinToString("\n"))
    }

    private fun gallery(): List<Shot> {
        val first = AllThemes.first()
        val scheme = first.schemes.first().name
        val phone = AllThemes.flatMap { theme -> theme.schemes.flatMap { s -> Section.entries.map { group(theme, s.name, it, Width.PHONE) } } }
        val tablet = Section.entries.map { group(first, scheme, it, Width.TABLET) }
        val densities = (DENSITIES - DsDensity.NORMAL).flatMap { density -> Section.entries.map { group(first, scheme, it, Width.PHONE, density) } }
        return phone + tablet + densities
    }

    private fun group(theme: ThemeTokens, scheme: String, group: Section, width: Width, density: DsDensity = DsDensity.NORMAL) =
        Shot("${theme.meta.name}-$scheme-${group.name.lowercase()}-${width.name.lowercase()}${density.suffix}", width) {
            Gallery(theme, scheme, group, density = density)
        }

    private fun pickers(): List<Shot> {
        val sizes = Width.entries.map { it to DsDensity.NORMAL } + (DENSITIES - DsDensity.NORMAL).map { Width.PHONE to it }
        return sizes.map { (width, density) ->
            Shot("picker-${width.name.lowercase()}${density.suffix}", width) { Picker(LOOKS.first(), density, Section.FEEDBACK, {}, {}, {}) }
        }
    }

    /** What no still of the gallery has: a key and an icon at rest, pressed, and held, in every look. */
    private fun presses(): List<Shot> = LOOKS.map { look ->
        Shot("press-${look.theme.meta.name}-${look.scheme}", Width.PHONE, act = {
            // The held ones first, so the pressed are still short of a hold.
            var finger = 0
            listOf("held" to HOLD_MS, "pressed" to PRESS_MS).forEach { (state, ms) ->
                listOf("key", "icon", "primary").forEach { onNodeWithTag("$it $state").performTouchInput { down(finger++, Offset(width / 4f, height / 4f)) } }
                mainClock.advanceTimeBy(ms)
            }
        }) { Presses(look) }
    }

    @Composable
    private fun Presses(look: Look) = DsTheme({ _, _ -> }, look.theme, look.scheme) {
        Row(Modifier.fillMaxWidth().background(Ds.palette.bg)) {
            listOf("rest", "pressed", "held").forEach { state ->
                // Room for the name a held icon says above itself.
                Column(Modifier.weight(1f).padding(Ds.space.space1), Arrangement.spacedBy(Ds.space.space6)) {
                    Label(state)
                    Keys(named = true) { SampleKey("Enter", KeyTone.CONFIRM, modifier = Modifier.testTag("key $state"), onHold = {}) }
                    IconButton(Icons.log, "Log", "icon", Modifier.testTag("icon $state")) {}
                    IconButton(Icons.share, "Share", "icon", Modifier.testTag("primary $state"), kind = ButtonKind.PRIMARY) {}
                }
            }
        }
    }

    private class Shot(val name: String, val width: Width, val act: DesktopComposeUiTest.() -> Unit = {}, val content: @Composable () -> Unit)

    /** Null when [shot] matches, or was recorded; else what differs. */
    private fun check(shot: Shot): String? {
        val name = shot.name
        val actual = capture(shot.width, shot.act, shot.content)
        val golden = File(shots, "$name.png")
        if (record) {
            shots.mkdirs()
            ImageIO.write(actual, "png", golden)
            return null
        }
        if (!golden.isFile) return "$name: no shot; record with scripts/goldens.sh --record"
        val expected = ImageIO.read(golden)
        val share = differing(expected, actual)
        if (share <= TOLERANCE) return null
        val out = File("build/goldens").apply { mkdirs() }.resolve("$name.png")
        ImageIO.write(actual, "png", out)
        return "$name: ${"%.3f".format(share * PERCENT)} % of pixels differ; actual at ${out.absolutePath}"
    }

    private fun capture(width: Width, act: DesktopComposeUiTest.() -> Unit, content: @Composable () -> Unit): BufferedImage {
        var image: BufferedImage? = null
        runDesktopComposeUiTest((width.dp.value * SCALE).toInt(), HEIGHT_PX) {
            // The indeterminate tracks never settle: a manual clock stops them at one frame.
            mainClock.autoAdvance = false
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(SCALE)) {
                    Box(Modifier.width(width.dp).wrapContentHeight().testTag(ROOT)) { content() }
                }
            }
            mainClock.advanceTimeBy(SETTLE_MS)
            act()
            image = onNodeWithTag(ROOT).captureToImage().toAwtImage()
        }
        return image!!.also { check(it.height < HEIGHT_PX) { "a shot is cut at $HEIGHT_PX px" } }
    }

    /** The share of pixels with any channel apart by more than antialiasing moves one. */
    private fun differing(a: BufferedImage, b: BufferedImage): Double {
        if (a.width != b.width || a.height != b.height) return 1.0
        var off = 0
        for (y in 0 until a.height) for (x in 0 until a.width) {
            val p = a.getRGB(x, y)
            val q = b.getRGB(x, y)
            if ((0..24 step 8).any { abs((p shr it and 0xFF) - (q shr it and 0xFF)) > CHANNEL }) off++
        }
        return off.toDouble() / (a.width * a.height)
    }

    private companion object {
        const val ROOT = "gallery"
        const val SCALE = 2f
        // Taller than any group, which `capture` checks.
        const val HEIGHT_PX = 16_000
        // Past every state change's tween.
        const val SETTLE_MS = 1000L

        // Past the desktop's long press, and short of it with the bloom grown.
        const val HOLD_MS = 800L
        const val PRESS_MS = 200L
        const val CHANNEL = 16
        const val TOLERANCE = 0.001
        const val PERCENT = 100
    }
}

/** Nothing for the default, which most shots are in. */
private val DsDensity.suffix get() = if (this == DsDensity.NORMAL) "" else "-$percent"

private val SHARDS = listOf(Goldens1Test::class, Goldens2Test::class, Goldens3Test::class, Goldens4Test::class, Goldens5Test::class, Goldens6Test::class)

class Goldens1Test : Goldens()
class Goldens2Test : Goldens()
class Goldens3Test : Goldens()
class Goldens4Test : Goldens()
class Goldens5Test : Goldens()
class Goldens6Test : Goldens()
