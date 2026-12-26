package ds.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import ds.theme.Ds

/**
 * Rows that belong together: the [label] above, one hairline where they start, a gap round them and
 * nothing between: a row's own air divides it from the next. Each of [rows] is as high as its own words.
 */
@Composable
fun Group(label: String?, modifier: Modifier = Modifier, rows: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().padding(top = Ds.space.space2, bottom = Ds.space.space1)) {
        if (label != null) {
            Label(label, Modifier.semantics { heading() }.padding(start = Ds.space.space2, end = Ds.space.space2, bottom = GROUP_GAP))
            Rule(color = Ds.palette.line)
        }
        rows()
    }
}
