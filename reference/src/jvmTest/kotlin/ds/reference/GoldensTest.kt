package ds.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import ds.theme.DsDensity
import ds.tokens.AllThemes
import ds.tokens.ThemeTokens
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Every group of the gallery in every theme and scheme at a phone's width and normal density,
 * against screenshots/; in the first look alone, at a tablet's width and at the other densities,
 * which move layout, not colour. Every public widget against the gallery.
 * `./gradlew :reference:jvmTest -Pgoldens=record` rewrites the shots after a visual change.
 */
@OptIn(ExperimentalTestApi::class)
class GoldensTest {
    private val shots = File(System.getProperty("ds.screenshots"))
    private val record = System.getProperty("ds.goldens") == "record"

    @Test
    fun everyThemeAndSchemeMatchesItsShot() {
        val phone = AllThemes.flatMap { theme ->
            theme.schemes.flatMap { scheme -> Section.entries.map { Shot(theme, scheme.name, it, Width.PHONE) } }
        }
        val first = AllThemes.first()
        val tablet = Section.entries.map { Shot(first, first.schemes.first().name, it, Width.TABLET) }
        val densities = (DsDensity.entries - DsDensity.NORMAL).flatMap { density ->
            Section.entries.map { Shot(first, first.schemes.first().name, it, Width.PHONE, density) }
        }
        val problems = (phone + tablet + densities).mapNotNull { shot ->
            check(shot.name, shot.width) { Gallery(shot.theme, shot.scheme, shot.group, density = shot.density) }
        }
        if (problems.isNotEmpty()) fail(problems.joinToString("\n"))
    }

    @Test
    fun thePickerMatchesItsShot() {
        val shots = Width.entries.map { it to DsDensity.NORMAL } + (DsDensity.entries - DsDensity.NORMAL).map { Width.PHONE to it }
        val problems = shots.mapNotNull { (width, density) ->
            check("picker-${width.name.lowercase()}${density.suffix}", width) { Picker(LOOKS.first(), density, Section.FEEDBACK, {}, {}, {}) }
        }
        if (problems.isNotEmpty()) fail(problems.joinToString("\n"))
    }

    private class Shot(val theme: ThemeTokens, val scheme: String, val group: Section, val width: Width, val density: DsDensity = DsDensity.NORMAL) {
        val name = "${theme.meta.name}-$scheme-${group.name.lowercase()}-${width.name.lowercase()}${density.suffix}"
    }

    @Test
    fun everyPublicWidgetIsDrawn() {
        val public = Regex("""^fun (?:<[^>]+> )?([A-Z]\w*)\(""", RegexOption.MULTILINE)
        val widgets = File(System.getProperty("ds.widgets")).listFiles { f -> f.extension == "kt" }!!
            .flatMap { f -> public.findAll(f.readText()).map { it.groupValues[1] } }.toSortedSet()
        assertTrue(widgets.isNotEmpty(), "no widgets found under ${System.getProperty("ds.widgets")}")
        assertEquals(widgets, SPECIMENS.map { it.name }.toSortedSet(), "the reference must draw every public widget, and only those")
    }

    /** Null when [name]'s shot matches, or was recorded; else what differs. */
    private fun check(name: String, width: Width, content: @androidx.compose.runtime.Composable () -> Unit): String? {
        val actual = capture(width, content)
        val golden = File(shots, "$name.png")
        if (record) {
            shots.mkdirs()
            ImageIO.write(actual, "png", golden)
            return null
        }
        if (!golden.isFile) return "$name: no shot; record with -Pgoldens=record"
        val expected = ImageIO.read(golden)
        val share = differing(expected, actual)
        if (share <= TOLERANCE) return null
        val out = File("build/goldens").apply { mkdirs() }.resolve("$name.png")
        ImageIO.write(actual, "png", out)
        return "$name: ${"%.3f".format(share * PERCENT)} % of pixels differ; actual at ${out.absolutePath}"
    }

    private fun capture(width: Width, content: @androidx.compose.runtime.Composable () -> Unit): BufferedImage {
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
            image = onNodeWithTag(ROOT).captureToImage().toAwtImage()
        }
        return image!!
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
        // Taller than any group.
        const val HEIGHT_PX = 12_000
        // Past every state change's tween.
        const val SETTLE_MS = 1000L
        const val CHANNEL = 16
        const val TOLERANCE = 0.001
        const val PERCENT = 100
    }
}

/** Nothing for the default, which most shots are in. */
private val DsDensity.suffix get() = if (this == DsDensity.NORMAL) "" else "-${name.lowercase()}"
