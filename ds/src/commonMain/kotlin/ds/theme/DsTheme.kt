package ds.theme

import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import ds.tokens.DefaultScheme
import ds.tokens.Ground
import ds.tokens.MonoTheme
import ds.tokens.PaletteTokens
import ds.tokens.SchemeTokens
import ds.tokens.SpaceSteps
import ds.tokens.ThemeTokens

/**
 * What is in force under a [DsTheme]: the theme, its chosen scheme, the text styles built on them, the
 * app's [track] and the [local] density, scaled from the [screen]'s by the app's [setting] or, inside
 * [Unscaled], in its text alone. [other] is the same theme on the other side of that.
 */
internal class DsContext(
    private val readable: ThemeTokens,
    val scheme: SchemeTokens,
    val type: DsType,
    private val setting: DsDensity,
    val screen: Density,
    val track: Track,
    val scaled: Boolean = true,
    other: DsContext? = null,
) {
    val local: Density = if (scaled) screen.times(setting) else TextDensity(screen.density, setting.factor)
    val density: DsDensity = if (scaled) setting else DsDensity.NORMAL
    val theme: ThemeTokens = readable.copy(shape = readable.shape.copy(hairline = readable.shape.hairline.unscaled(screen, local)))
    val press: Indication = Inversion(scheme.palette.text, scheme.palette.bg, theme.shape.hairline)
    val other: DsContext by lazy { other ?: DsContext(readable, scheme, type, setting, screen, track, !scaled, this) }
}

private val LocalDs = staticCompositionLocalOf<DsContext?> { null }

@Composable
@ReadOnlyComposable
internal fun dsContext(): DsContext = LocalDs.current ?: error("no DsTheme above this composable")

/** The theme in force, read by every widget. */
object Ds {
    /** The theme at 100 %, but its hairline, which does not grow, and text raised to the floor: in this density's dp. */
    val theme: ThemeTokens
        @Composable @ReadOnlyComposable
        get() = dsContext().theme

    val scheme: SchemeTokens
        @Composable @ReadOnlyComposable
        get() = dsContext().scheme

    val palette: PaletteTokens
        @Composable @ReadOnlyComposable
        get() = dsContext().scheme.palette

    val space: SpaceSteps
        @Composable @ReadOnlyComposable
        get() = dsContext().theme.spaces

    val type: DsType
        @Composable @ReadOnlyComposable
        get() = dsContext().type

    /** What a dp is multiplied by here: the app's choice, and normal inside [Unscaled]. */
    val density: DsDensity
        @Composable @ReadOnlyComposable
        get() = dsContext().density

    /** Whether a dp follows the app's density here: not inside [Unscaled]. */
    val scaled: Boolean
        @Composable @ReadOnlyComposable
        get() = dsContext().scaled

    /** The density [Unscaled] draws in, for the state of a gesture on it that is kept outside. */
    val unscaled: Density
        @Composable @ReadOnlyComposable
        get() = dsContext().let { if (it.scaled) it.other.local else it.local }

    /** A floating object's corners: a button, a field, a box. Never a hairline-divided row's. */
    val corner: Shape
        @Composable @ReadOnlyComposable
        get() = RoundedCornerShape(dsContext().theme.shape.radius)
}

/**
 * [theme] with its scheme named [scheme], at [density]: every dp and sp inside is multiplied by its
 * factor, down to the floors and the hairline excepted, whatever the system font scale. A null
 * [scheme], or one the theme lacks, takes the theme's default, the system's night mode deciding
 * between its pair. Anything tapped inside inverts under the finger, and every widget reports to [track], the app's own; an app
 * without analytics passes `{ _, _ -> }`.
 */
@Composable
fun DsTheme(
    track: Track,
    theme: ThemeTokens = MonoTheme,
    scheme: String? = null,
    density: DsDensity = DsDensity.NORMAL,
    content: @Composable () -> Unit,
) {
    val current = LocalDensity.current
    // A theme inside a theme starts from the screen again, or the factors would multiply.
    val above = LocalDs.current?.takeIf { it.local.density == current.density }
    val screen = above?.screen ?: current
    val chosen = theme.schemes.firstOrNull { it.name == scheme } ?: theme.pairScheme(isSystemInDarkTheme())
    val readable = remember(theme, density) { theme.readable(density) }
    val type = DsType.of(readable, chosen.palette)
    // Behind one lambda: a new tracker would otherwise redraw everything under the theme.
    val latest by rememberUpdatedState(track)
    val context = remember(readable, chosen, type, density, screen) {
        DsContext(readable, chosen, type, density, screen, { event, properties -> latest(event, properties) })
    }
    Under(context, content)
}

/**
 * [content] in the screen's own dp at any density, its text still following: for what a finger knows
 * by place or a person sized in dp, as a keyboard is. A widget that is always so wraps its own body
 * in it, and its caller says nothing; the caller's modifier, applied inside, is then unscaled too.
 */
@Composable
fun Unscaled(content: @Composable () -> Unit) = Under(dsContext().let { if (it.scaled) it.other else it }, content)

/** The app's density again, for a part of something [Unscaled] that is to look as on any screen. */
@Composable
fun Scaled(content: @Composable () -> Unit) = Under(dsContext().let { if (it.scaled) it else it.other }, content)

@Composable
private fun Under(context: DsContext, content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalDs provides context,
    LocalDensity provides context.local,
    LocalIndication provides context.press,
    content = content,
)

/** The scheme of the day/night pair the theme's default names, the system deciding when it says so. */
fun ThemeTokens.pairScheme(systemDark: Boolean): SchemeTokens {
    val dark = when (meta.defaultScheme) {
        DefaultScheme.SYSTEM -> systemDark
        DefaultScheme.LIGHT -> false
        DefaultScheme.DARK -> true
    }
    val ground = if (dark) Ground.DARK else Ground.LIGHT
    // The pair leads the list, light first: the emitter's order.
    return schemes.take(PAIR).first { it.ground == ground }
}

private const val PAIR = 2
