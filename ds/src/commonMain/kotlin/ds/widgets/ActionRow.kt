package ds.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ds.theme.Ds

/**
 * Something the app can do: its name and reason, one [action] at the right. Under them a line is
 * kept for what comes and goes: [details], such as a Progress, or the [error] of the last attempt.
 * More than one line pushes the rows below: cut it short or put the rest behind a [Hint].
 */
@Composable
fun ActionRow(
    title: String,
    why: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    details: @Composable ColumnScope.() -> Unit = {},
    action: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = Ds.space.space2, vertical = Ds.space.space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Ds.space.space2),
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = Ds.type.value)
            BasicText(why, style = Ds.type.micro)
            KeptLine {
                Column(verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) {
                    if (error != null) Note(error)
                    details()
                }
            }
        }
        action()
    }
    RowRule()
}
