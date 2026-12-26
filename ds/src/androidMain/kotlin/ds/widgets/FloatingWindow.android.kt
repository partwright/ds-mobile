package ds.widgets

import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.Modifier

internal actual fun Modifier.clearOfSystemGestures(): Modifier = systemGestureExclusion()
