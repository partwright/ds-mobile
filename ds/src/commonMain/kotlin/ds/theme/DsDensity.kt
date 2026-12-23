package ds.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import kotlin.math.round

/**
 * How much fits on the screen: [target] is the height, in dp, of a control in a row, and everything
 * grows with it but a button: its side is [button], in dp of the screen.
 */
enum class DsDensity(val target: Int, val button: Int) {
    DENSE(36, 40),
    NORMAL(44, 48),
    ROOMY(52, 56),
    ;

    /** What text, targets, padding and icons are all multiplied by; the theme's own sizes are [DENSE]. */
    val factor: Float get() = target / DENSE_TARGET
}

/**
 * The theme's density again inside a `Popup` or a `Dialog`: on Android each is a window of its own,
 * and Compose gives a new window the system's. What is inside keeps its test tags as Android's
 * resource ids, which the app's own root asks for in its window alone.
 */
@Composable
fun DsWindow(content: @Composable () -> Unit) = CompositionLocalProvider(LocalDensity provides dsContext().scaled) {
    Box(Modifier.tagsAsIds(), propagateMinConstraints = true) { content() }
}

/** Test tags as resource ids in the window this is in, for a walk of the device: Android alone has them. */
internal expect fun Modifier.tagsAsIds(): Modifier

// Font scale 1: the system's is not read, and above 1.03 Compose bends it along Android 14's curve.
internal fun Density.times(density: DsDensity) = Density(this.density * density.factor, fontScale = 1f)

/** This hairline as the same whole pixels under [scaled] as under [screen]. */
internal fun Dp.unscaled(screen: Density, scaled: Density): Dp {
    if (value == 0f) return this
    val px = round(value * screen.density).coerceAtLeast(1f)
    // `border` rounds up: a float error above a whole pixel would draw one more.
    return Dp((px - ROUNDING) / scaled.density)
}

private const val DENSE_TARGET = 36f
private const val ROUNDING = 0.01f
