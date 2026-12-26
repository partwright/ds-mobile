package ds.reference

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The reference's own icons: an app brings its set, the library has none. */
object Icons {
    // First: the icons under it read it as they are made.
    private val SIDE = 24.dp

    val restore = icon("restore", "M4 5v5h5M5 10a8 8 0 1 1-1 5")
    val share = icon("share", "M12 15V3M7 8l5-5 5 5M5 13v8h14v-8")
    val log = icon("log", "M5 3h14v18H5zM9 8h6M9 12h6M9 16h3")
    val undo = icon("undo", "M9 5 4 10l5 5M4 10h10a6 6 0 0 1 0 12h-3")
    val enter = icon("enter", "M20 5v8H5M10 8l-5 5 5 5")
    val cross = icon("cross", "M6 6l12 12M18 6 6 18")
    val left = icon("left", "M20 12H5M11 6l-6 6 6 6")
    val delete = icon("delete", "M4 6h16M9 6V3h6v3M6 6l1 15h10l1-15M10 11v6M14 11v6")

    private const val GRID = 24f
    private const val STROKE = 1.7f

    private fun icon(name: String, path: String) = ImageVector.Builder(name, SIDE, SIDE, GRID, GRID)
        .addPath(addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = STROKE).build()
}
