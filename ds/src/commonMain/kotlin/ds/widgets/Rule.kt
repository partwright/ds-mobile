package ds.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.TextStyle
import ds.theme.Ds

/** The web's Rule: a hairline across the width, `lineSoft` unless a stronger seam is asked for. */
@Composable
fun Rule(modifier: Modifier = Modifier, color: Color = Ds.palette.lineSoft) =
    Box(modifier.fillMaxWidth().height(Ds.theme.shape.hairline).background(color))

/**
 * The web's Label: uppercase, tracked, muted. Compose trims the line height above the first line and
 * under the last, so it is the step between the lines of one that wraps and moves no other.
 */
@Composable
fun Label(text: String, modifier: Modifier = Modifier) =
    BasicText(text.uppercase(), modifier, style = labelStyle())

@Composable
internal fun labelStyle(): TextStyle = Ds.type.label.copy(lineHeight = LINE)

private val LINE = 1.3.em
