package ds.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ds.resources.Res
import ds.resources.ds_arrow_back
import ds.resources.ds_back
import ds.theme.Ds
import ds.theme.Tracked
import ds.theme.dsContext
import ds.theme.focusRing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The way back from a screen: [go] there, and the [event] it reports, saying whether the arrow or the
 * system asked. [tag] is the arrow's test tag.
 */
class Back(val event: String, val tag: String?, val go: () -> Unit) {
    constructor(event: String, go: () -> Unit) : this(event, null, go)
}

/**
 * A screen's title under the status bar's inset; [onBack] is both the arrow and the system back,
 * [back] its spoken name.
 */
@Composable
fun TopBar(
    title: String,
    onBack: Back?,
    modifier: Modifier = Modifier,
    back: String = stringResource(Res.string.ds_back),
    actions: @Composable RowScope.() -> Unit = {},
) {
    Bar(title, onBack, modifier, back, WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal), actions)
}

/** The [TopBar] under the [insets] it is given: a [Screen] has its own. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun Bar(
    title: String,
    onBack: Back?,
    modifier: Modifier = Modifier,
    back: String = stringResource(Res.string.ds_back),
    insets: WindowInsets,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val track = dsContext().track
    val leave = onBack?.let {
        { by: String ->
            track(it.event, mapOf(Tracked.BY to by))
            it.go()
        }
    }
    if (leave != null) BackHandler { leave(Tracked.SYSTEM) }
    // It stays while the page scrolls: a ground of its own, and the rule for an edge.
    Column(modifier.fillMaxWidth().background(Ds.palette.surface)) {
        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(insets)
                .height(BAR).padding(horizontal = BAR_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leave != null) BackArrow(back, onBack?.tag) { leave(Tracked.ARROW) } else Spacer(Modifier.width(Ds.space.space2 - BAR_PADDING))
            BasicText(title, Modifier.semantics { heading() }.weight(1f).padding(end = Ds.space.space1), style = Ds.type.title, overflow = TextOverflow.Ellipsis, maxLines = 1)
            CompositionLocalProvider(LocalInBar provides true) { actions() }
        }
        Rule(color = Ds.palette.line)
    }
}

/** An icon like any other in the bar: it blooms, and a hold says its name. */
@Composable
private fun BackArrow(name: String, tag: String?, onBack: () -> Unit) {
    val saying = remember { Saying() }
    val source = remember { MutableInteractionSource() }
    val bloom = rememberPressBloom()
    val ink = Ds.palette.text
    with(bloom) {
        Box(
            (if (tag == null) Modifier else Modifier.testTag(tag)).size(SIDE)
                .keyPress(name, KeyActions(tap = { onBack() }), bloom, saying, source)
                .clip(Ds.corner).indication(source, focusRing()).bloom(Color.Transparent, ink, Ds.corner),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(Res.drawable.ds_arrow_back), contentDescription = null, Modifier.face().size(ICON), colorFilter = ColorFilter.tint(ink))
            Toast(saying)
        }
    }
}

private val BAR_PADDING = 5.dp
