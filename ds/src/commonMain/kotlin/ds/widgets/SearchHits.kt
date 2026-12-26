package ds.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.dsContext

/**
 * What a search found, best first: each hit's [title] and in one line the [place] it lives in; [none]
 * when there is nothing. The app matches and ranks, opens the place on [onOpen] and provides the row's
 * key there as [LocalFound]. [event] reports the picked hit's index, never the query or the hit.
 */
@Composable
fun <T> SearchHits(
    hits: List<T>,
    title: @Composable (T) -> String,
    place: @Composable (T) -> String,
    none: String,
    event: String,
    modifier: Modifier = Modifier,
    tag: (T) -> String = { it.toString() },
    onOpen: (T) -> Unit,
) {
    val track = dsContext().track
    Column(modifier) {
        if (hits.isEmpty()) {
            BasicText(
                none,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
                style = Ds.type.micro,
            )
        }
        hits.forEachIndexed { i, hit ->
            ArrowLine(
                title(hit),
                Said.Words(place(hit)),
                null,
                Modifier.testTag(tag(hit)).clickable(role = Role.Button) {
                    track(event, mapOf(Tracked.INDEX to i.toString()))
                    onOpen(hit)
                },
            )
            Rule()
        }
    }
}
