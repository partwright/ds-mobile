package ds.widgets

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import ds.resources.Res
import ds.resources.ds_step_count
import ds.theme.Ds
import org.jetbrains.compose.resources.stringResource

/**
 * Progress as a hairline track with a thicker fill: [fraction] of it, moving there rather than
 * jumping, or, when null, a segment sweeping across for work of unknown length. [failed] turns the
 * fill the danger colour where it stopped. The [Tag]'s square at the end says running, finished or
 * failed without the colour.
 */
@Composable
fun Progress(fraction: Float?, modifier: Modifier = Modifier, failed: Boolean = false) {
    val tone = when {
        failed -> Tone.DANGER
        fraction != null && fraction >= 1f -> Tone.OK
        else -> Tone.BUSY
    }
    Row(
        modifier.fillMaxWidth().then(if (fraction == null) Modifier.progressSemantics() else Modifier.progressSemantics(fraction.coerceIn(0f, 1f))),
        horizontalArrangement = Arrangement.spacedBy(Ds.space.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Track(fraction, if (failed) Ds.palette.danger else Ds.palette.text, Modifier.weight(1f))
        StateSquare(tone, Ds.type.micro.copy(color = tone.ink()))
    }
}

@Composable
private fun Track(fraction: Float?, fill: Color, modifier: Modifier) {
    if (fraction == null) {
        Sweep(modifier, fill, Ds.palette.line)
        return
    }
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(MOTION_MS * 2))
    Box(modifier.height(TRACK).background(Ds.palette.line)) {
        Box(Modifier.fillMaxWidth(shown).height(TRACK).background(fill))
    }
}

/** A third of the width sweeping left to right on a [track], forever. */
@Composable
internal fun Sweep(modifier: Modifier, color: Color, track: Color) {
    val at by rememberInfiniteTransition().animateFloat(
        initialValue = -SEGMENT,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SWEEP_MS, easing = LinearEasing), RepeatMode.Restart),
    )
    Canvas(modifier.fillMaxWidth().height(TRACK)) {
        drawRect(track)
        val start = (at * size.width).coerceAtLeast(0f)
        val end = ((at + SEGMENT) * size.width).coerceAtMost(size.width)
        if (end > start) drawRect(color, Offset(start, 0f), Size(end - start, size.height))
    }
}

private const val SEGMENT = 0.33f

/**
 * A first run's bottom bar: where step [number] of [count] stands, then its buttons; Back is the top
 * bar's. [place] words the count, "1 of 3" by default.
 */
@Composable
fun StepBar(
    number: Int,
    count: Int,
    modifier: Modifier = Modifier,
    place: String = stringResource(Res.string.ds_step_count, number, count),
    buttons: @Composable RowScope.() -> Unit,
) {
    Rule(color = Ds.palette.line)
    Row(
        modifier.fillMaxWidth().padding(horizontal = Ds.space.space2, vertical = Ds.space.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Ds.space.space1),
    ) {
        // Each side gets half, so neither pushes the other off; the buttons keep to the end.
        BasicText(place, Modifier.weight(1f), style = Ds.type.micro)
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Ds.space.space1, Alignment.End),
            content = buttons,
        )
    }
}
