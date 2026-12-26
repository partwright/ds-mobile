package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import ds.theme.Ds

/**
 * The key of the row a search opened, provided round the screen it is on; null for none. [Knob],
 * [CheckRow], [ActionRow], [LinkRow] and [Fold] answer to it by themselves, their key being the name
 * they show unless given another; a row of the app's own takes [found].
 */
val LocalFound = compositionLocalOf<String?> { null }

/** On a row the library has none for: scrolled into view and raised for as long as [LocalFound] is [key]. */
@Composable
fun Modifier.found(key: String): Modifier {
    if (LocalFound.current != key) return this
    val into = remember { BringIntoViewRequester() }
    LaunchedEffect(key) {
        // Nothing has a place in the frame that composes it.
        withFrameNanos {}
        into.bringIntoView()
    }
    // Not `raised`: muted words on it fall under 4.5:1 in Catppuccin's dark.
    return bringIntoViewRequester(into).background(Ds.palette.surfaceHover)
}
