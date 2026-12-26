package ds.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import ds.resources.Res
import ds.resources.ds_back
import ds.resources.ds_close
import ds.resources.ds_empty
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.Unscaled
import ds.theme.dsContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * [places] a person arranges things in, each holding what [at] says or nothing. A tap picks up what is
 * in a place, a second lets it go, and a tap on another place trades the two, an empty one included. A
 * hold takes out what is there. An empty place, tapped or held, asks for one of [offered], which stand
 * where the places stood until one is picked; the cross before them goes back. So what was taken out is
 * put back from there: the app offers whatever stands nowhere.
 *
 * The app keeps the arrangement and changes it when told: [onSwap] by the two places, [onTakeOut] by
 * the one, [onPut] by the thing and its place. [surface] lays `count` cells out as the thing being
 * arranged does, `offers` telling the offered from the places, and calls `cell` for each with its size.
 * [content] is a picture and answers no finger itself; `chosen` is the one picked up, which it shows.
 * [name] is said for it. A place not [movable] shows what is in it and is out of every trade. [empty] and
 * [wayBack] draw a place with nothing in it and the way back from the offered, each filling its cell.
 *
 * [event] is reported with [Tracked.FROM] and [Tracked.TO], places from 0: both for a trade, the first
 * alone for what was taken out, the second alone for what was put in, and never which thing it was.
 * [Unscaled] by itself.
 */
@Composable
fun <P : Any, T : Any> Swap(
    places: List<P>,
    at: (P) -> T?,
    offered: List<T>,
    name: @Composable (T) -> String,
    event: String,
    onSwap: (from: P, to: P) -> Unit,
    onTakeOut: (from: P) -> Unit,
    onPut: (thing: T, to: P) -> Unit,
    movable: (P) -> Boolean = { true },
    empty: @Composable () -> Unit = { Empty() },
    wayBack: @Composable () -> Unit = { WayBack() },
    surface: @Composable (count: Int, offers: Boolean, cell: @Composable (index: Int, modifier: Modifier) -> Unit) -> Unit,
    content: @Composable (thing: T, chosen: Boolean) -> Unit,
) = Unscaled {
    val track = dsContext().track
    var picked by remember { mutableStateOf<P?>(null) }
    var filling by remember { mutableStateOf<P?>(null) }
    val report = { from: P?, to: P? ->
        track(event, listOfNotNull(from?.let { Tracked.FROM to "${places.indexOf(it)}" }, to?.let { Tracked.TO to "${places.indexOf(it)}" }).toMap())
    }
    // A place that is gone, as a grid made narrower loses one, holds nothing up, nor when it is back.
    LaunchedEffect(places) {
        if (picked?.let { it in places } == false) picked = null
        if (filling?.let { it in places } == false) filling = null
    }
    val from = picked?.takeIf { it in places }
    val asking = filling?.takeIf { it in places }
    if (asking != null) {
        surface(offered.size + 1, true) { index, modifier ->
            val thing = offered.getOrNull(index - 1)
            if (thing == null) {
                Place(stringResource(Res.string.ds_back), modifier, onTap = { filling = null }) { wayBack() }
            } else {
                val put = {
                    filling = null
                    report(null, asking)
                    onPut(thing, asking)
                }
                Place(name(thing), modifier, onTap = put) { content(thing, false) }
            }
        }
    } else {
        surface(places.size, false) { index, modifier ->
            val place = places[index]
            val thing = at(place)
            val tap = {
                picked = null
                when {
                    from == place -> Unit
                    from != null -> {
                        report(from, place)
                        onSwap(from, place)
                    }
                    thing == null -> filling = place
                    else -> picked = place
                }
            }
            val hold = {
                if (thing == null) {
                    filling = place
                } else {
                    if (from == place) picked = null
                    report(place, null)
                    onTakeOut(place)
                }
            }
            val moves = movable(place)
            Place(thing?.let { name(it) } ?: stringResource(Res.string.ds_empty), modifier, place == from, tap.takeIf { moves }, hold.takeIf { moves }) {
                if (thing == null) empty() else content(thing, place == from)
            }
        }
    }
}

/** A tap and a hold that only arrange; with neither, a picture with a name. */
@Composable
private fun Place(name: String, modifier: Modifier, chosen: Boolean = false, onTap: (() -> Unit)?, onHold: (() -> Unit)? = null, face: @Composable () -> Unit) {
    val tap by rememberUpdatedState(onTap)
    val hold by rememberUpdatedState(onHold)
    Box(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = name
            if (onTap != null) {
                role = Role.Button
                onClick { tap?.invoke(); true }
            }
            if (chosen) selected = true
            if (onHold != null) onLongClick { hold?.invoke(); true }
        }.pointerInput(Unit) { detectTapGestures(onTap = { tap?.invoke() }, onLongPress = { hold?.invoke() }) },
        propagateMinConstraints = true,
    ) { face() }
}

@Composable
private fun Empty() = Box(Modifier.fillMaxSize().background(Ds.palette.bg).border(Ds.theme.shape.hairline, Ds.palette.line))

@Composable
private fun WayBack() = Box(Modifier.fillMaxSize().background(Ds.palette.raised), Alignment.Center) {
    Image(painterResource(Res.drawable.ds_close), contentDescription = null, Modifier.fillMaxSize(HALF), colorFilter = ColorFilter.tint(Ds.palette.danger))
}

private const val HALF = 0.5f
