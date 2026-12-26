package ds.theme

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
 * What is in force under a [DsTheme]: the theme, its chosen scheme, the text styles built on them,
 * the density, with the [screen]'s own and the [scaled] one the widgets measure in, and the app's
 * [track].
 */
internal class DsContext(
    val theme: ThemeTokens,
    val scheme: SchemeTokens,
    val type: DsType,
    val density: DsDensity,
    val screen: Density,
    val scaled: Density,
    val track: Track,
)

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

    val density: DsDensity
        @Composable @ReadOnlyComposable
        get() = dsContext().density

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
    val above = LocalDs.current?.takeIf { it.scaled.density == current.density }
    val screen = above?.screen ?: current
    val chosen = theme.schemes.firstOrNull { it.name == scheme } ?: theme.pairScheme(isSystemInDarkTheme())
    val readable = remember(theme, density) { theme.readable(density) }
    val type = DsType.of(readable, chosen.palette)
    // Behind one lambda: a new tracker would otherwise redraw everything under the theme.
    val latest by rememberUpdatedState(track)
    val context = remember(readable, chosen, type, density, screen) {
        val scaled = screen.times(density)
        val hairline = readable.shape.hairline.unscaled(screen, scaled)
        DsContext(readable.copy(shape = readable.shape.copy(hairline = hairline)), chosen, type, density, screen, scaled) { event, properties ->
            latest(event, properties)
        }
    }
    CompositionLocalProvider(
        LocalDs provides context,
        LocalDensity provides context.scaled,
        LocalIndication provides Inversion(chosen.palette.text, chosen.palette.bg, context.theme.shape.hairline),
        content = content,
    )
}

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
