package ds.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import ds.tokens.DensityTokens
import ds.tokens.ThemeTokens
import kotlin.jvm.JvmInline
import kotlin.math.round

/**
 * How much fits on the screen, as a [percent] of normal: one of [ALL], any other throws. Text, spacing
 * and targets are all multiplied by its [factor], down to the floors: nothing tapped under 36 dp of the
 * screen, no text under 9. A hairline does not grow.
 */
@JvmInline
value class DsDensity(val percent: Int) {
    init {
        require(percent in RANGE && percent % DensityTokens.PERCENT_STEP == 0) {
            "density $percent % is not in $RANGE by ${DensityTokens.PERCENT_STEP}"
        }
    }

    val factor: Float get() = percent / HUNDRED

    /** The height of a control in a row, and its least width, in dp under a [DsTheme] at this density. */
    val target: Dp get() = floored(DensityTokens.target)

    /** A button's height and an icon button's square, in the same dp. */
    val button: Dp get() = floored(DensityTokens.button)

    private fun floored(size: Dp): Dp = maxOf(size, DensityTokens.leastTarget / factor)

    companion object {
        /** The theme's own sizes, and what an app starts from. */
        val NORMAL = DsDensity(DensityTokens.NORMAL)

        /** What an app offers, the densest first. */
        val ALL: List<DsDensity> = (RANGE step DensityTokens.PERCENT_STEP).map(::DsDensity)
    }
}

/** This theme with no text under the floor once [density] multiplies it. */
internal fun ThemeTokens.readable(density: DsDensity): ThemeTokens {
    val least = DensityTokens.leastText / density.factor
    fun TextUnit.floored() = if (value < least.value) least else this
    return copy(
        type = type.copy(base = type.base.floored(), labelSize = type.labelSize.floored()),
        sizes = sizes.copy(micro = sizes.micro.floored(), small = sizes.small.floored(), base = sizes.base.floored()),
    )
}

/** This style, no smaller than the floor, where an app gives a size of its own. */
@Composable
@ReadOnlyComposable
internal fun TextStyle.readable(): TextStyle = with(LocalDensity.current) {
    val least = DensityTokens.leastText.value * dsContext().screen.density
    if (fontSize.toPx() < least) copy(fontSize = least.toSp()) else this@readable
}

/**
 * The density around a `Popup` or a `Dialog` again inside it, scaled or [Unscaled]: on Android each is
 * a window of its own, and Compose gives a new window the system's. What is inside keeps its test tags as Android's
 * resource ids, which the app's own root asks for in its window alone.
 */
@Composable
fun DsWindow(content: @Composable () -> Unit) = CompositionLocalProvider(LocalDensity provides dsContext().local) {
    Box(Modifier.tagsAsIds(), propagateMinConstraints = true) { content() }
}

/** Test tags as resource ids in the window this is in, for a walk of the device: Android alone has them. */
internal expect fun Modifier.tagsAsIds(): Modifier

// Font scale 1: the system's is not read, and above 1.03 Compose bends it along Android 14's curve.
internal fun Density.times(density: DsDensity) = Density(this.density * density.factor, fontScale = 1f)

/** [density] pixels to a dp, an sp [fontScale] of them: linear, where Compose's own would take that curve. */
internal data class TextDensity(override val density: Float, override val fontScale: Float) : Density {
    override fun TextUnit.toDp(): Dp = Dp(value * fontScale)

    override fun Dp.toSp(): TextUnit = (value / fontScale).sp
}

/** This hairline as the same whole pixels under [scaled] as under [screen]. */
internal fun Dp.unscaled(screen: Density, scaled: Density): Dp {
    if (value == 0f) return this
    val px = round(value * screen.density).coerceAtLeast(1f)
    // `border` rounds up: a float error above a whole pixel would draw one more.
    return Dp((px - ROUNDING) / scaled.density)
}

private val RANGE = DensityTokens.LEAST_PERCENT..DensityTokens.MOST_PERCENT
private const val HUNDRED = 100f
private const val ROUNDING = 0.01f
