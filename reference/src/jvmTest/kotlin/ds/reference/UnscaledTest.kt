package ds.reference

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import ds.theme.Ds
import ds.theme.DsDensity
import ds.theme.DsTheme
import ds.theme.DsWindow
import ds.theme.Scaled
import ds.theme.Unscaled
import ds.widgets.Keys
import kotlin.test.Test
import kotlin.test.assertEquals

/** What keeps the screen's dp at any density, and the way in and out of it. */
@OptIn(ExperimentalTestApi::class)
class UnscaledTest {
    /** In pixels: 100 dp, a value's text, a hairline, a target; and whether the subtree says it is scaled. */
    private data class Seen(val dp: Float, val text: Float, val hairline: Float, val target: Float, val scaled: Boolean)

    @Test
    fun everyWayInAndOutComesOutRight() = DENSITIES.forEach { density ->
        val scaled = mutableMapOf<String, Seen>()
        val unscaled = mutableMapOf<String, Seen>()
        stage(density = density, scale = SCALE, content = {
            See("theme", scaled)
            Unscaled {
                See("in", unscaled)
                Unscaled { See("twice", unscaled) }
                Scaled {
                    See("back", scaled)
                    Unscaled { See("in again", unscaled) }
                }
                Popup { NewWindow { See("popup in", unscaled) } }
                Dialog({}, DialogProperties()) {
                    NewWindow {
                        See("dialog in", unscaled)
                        Scaled { See("back in a dialog", scaled) }
                    }
                }
                DsTheme({ _, _ -> }, density = density) {
                    See("theme in", scaled)
                    Unscaled { See("in a theme in", unscaled) }
                }
            }
            Scaled { See("scaled twice", scaled) }
            Popup { NewWindow { Unscaled { See("in a popup", unscaled) } } }
        }) {}
        assertEquals(5, scaled.size)
        assertEquals(7, unscaled.size)
        val text = LOOKS.first().theme.sizes.small.value * density.factor * SCALE
        val target = maxOf(LEAST_TARGET, TARGET * density.factor)
        scaled.forEach { (name, it) -> it.isNear(Seen(100 * density.factor * SCALE, text, SCALE, target * SCALE, true), "$name at $density") }
        unscaled.forEach { (name, it) -> it.isNear(Seen(100 * SCALE, text, SCALE, TARGET * SCALE, false), "$name at $density") }
    }

    @Test
    fun aGestureKeptOutsideMeasuresAsWhatItMoves() = DENSITIES.forEach { density ->
        val seen = mutableListOf<Density>()
        stage(density = density, content = {
            seen += Ds.unscaled
            Unscaled {
                seen += Ds.unscaled
                seen += LocalDensity.current
            }
        }) {}
        assertEquals(1, seen.toSet().size, "$density: $seen")
    }

    /** A widget unscaled by itself: the call says nothing, and what it sizes is in the screen's dp. */
    @Test
    fun aKeyboardIsOneSizeAtEveryDensity() {
        val sizes = DENSITIES.map { density ->
            var size = 0
            stage(density = density, scale = SCALE, content = {
                Keys(named = true) { SampleKey("Enter", modifier = Modifier.size(KEY).testTag("key")) }
            }) { size = onNodeWithTag("key").fetchSemanticsNode().size.width }
            size
        }
        assertEquals(setOf((KEY.value * SCALE).toInt()), sizes.toSet())
    }

    /** A new tracker runs the theme again with nothing else changed, on either side of [Unscaled]. */
    @Test
    fun aThemeRunAgainRedrawsNothingUnderIt() {
        var run by mutableIntStateOf(0)
        var themes = 0
        val drawn = mutableMapOf<String, Int>()
        stage(content = {
            val now = run
            val content = remember<@Composable () -> Unit> { { Counted("scaled", drawn); Unscaled { Counted("unscaled", drawn) } } }
            SideEffect { themes++ }
            DsTheme({ _, _ -> now }, density = DsDensity.NORMAL, content = content)
        }) {
            run++
            settle()
        }
        assertEquals(2, themes)
        assertEquals(mapOf("scaled" to 1, "unscaled" to 1), drawn)
    }

    @Composable
    private fun Counted(name: String, into: MutableMap<String, Int>) {
        val read = listOf(Ds.type.value, Ds.palette, LocalIndication.current, LocalDensity.current)
        SideEffect { if (read.isNotEmpty()) into[name] = (into[name] ?: 0) + 1 }
        Box(Modifier.size(1.dp))
    }

    /** What Android's popup and dialog do to the density, the system's font scale with it. */
    @Composable
    private fun NewWindow(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalDensity provides Density(SCALE, fontScale = 2f)) { DsWindow(content) }

    @Composable
    private fun See(name: String, into: MutableMap<String, Seen>) = with(LocalDensity.current) {
        into[name] = Seen(100.dp.toPx(), Ds.type.value.fontSize.toPx(), Ds.theme.shape.hairline.toPx(), Ds.density.target.toPx(), Ds.scaled)
    }

    private fun Seen.isNear(expected: Seen, at: String) {
        assertEquals(expected.dp, dp, NEAR, "$at: dp")
        assertEquals(expected.text, text, NEAR, "$at: text")
        assertEquals(expected.hairline, hairline, NEAR, "$at: hairline")
        assertEquals(expected.target, target, NEAR, "$at: target")
        assertEquals(expected.scaled, scaled, at)
    }

    private companion object {
        const val SCALE = 2f
        const val NEAR = 0.02f
        const val TARGET = 44f
        const val LEAST_TARGET = 36f
        val KEY = 52.dp
    }
}
