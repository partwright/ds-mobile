package ds.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import ds.theme.Ds
import ds.theme.DsDensity
import ds.theme.DsTheme
import ds.theme.Track
import ds.tokens.PaletteTokens

/** The tag of the box every [stage] draws in. */
const val STAGE = "stage"

/** The ends of the range and its middle: what holds at these holds between. */
val DENSITIES = listOf(75, 100, 125).map(::DsDensity)

/** Past every state change's tween, in ms. */
const val SETTLE_MS = 300L

/** Past a long press and its tween, in ms: also the wait that proves none came. */
const val HOLD_MS = 1000L

/** A phone's screen showing [content] in [look] at [density], [scale] pixels to a dp, reporting to [track], then [test]. */
@OptIn(ExperimentalTestApi::class)
fun stage(
    look: Look = LOOKS.first(),
    density: DsDensity = DsDensity.NORMAL,
    width: Dp = Width.PHONE.dp,
    scale: Float = 2f,
    track: Track = { _, _ -> },
    content: @Composable () -> Unit,
    test: DesktopComposeUiTest.() -> Unit,
) = runDesktopComposeUiTest((width.value * scale).toInt(), STAGE_HEIGHT) {
    // The indeterminate tracks never settle: a manual clock stops them at one frame.
    mainClock.autoAdvance = false
    setContent {
        CompositionLocalProvider(LocalDensity provides Density(scale)) {
            DsTheme(track, look.theme, look.scheme, density) {
                Box(Modifier.width(width / density.factor).wrapContentHeight().background(Ds.palette.bg).testTag(STAGE)) { content() }
            }
        }
    }
    settle()
    test()
}

/** Every tween at its end: one frame starts it, the next lands past it, and none between is drawn. */
@OptIn(ExperimentalTestApi::class)
fun DesktopComposeUiTest.settle() {
    mainClock.advanceTimeByFrame()
    mainClock.advanceTimeBy(SETTLE_MS, ignoreFrameDuration = true)
    mainClock.advanceTimeByFrame()
}

val Look.palette: PaletteTokens get() = theme.schemes.first { it.name == scheme }.palette

/** The pixels of a box's top edge, down to the [sheet], a quarter of the way along it. */
fun SemanticsNodeInteraction.edge(sheet: Color): List<Color> {
    val pixels = captureToImage().toPixelMap()
    return (0 until pixels.height).map { pixels[pixels.width / 4, it] }.takeWhile { it != sheet }
}

private const val STAGE_HEIGHT = 12_000
