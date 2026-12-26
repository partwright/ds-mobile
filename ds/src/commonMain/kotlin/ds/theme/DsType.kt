package ds.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import ds.tokens.PaletteTokens
import ds.tokens.ThemeTokens

/** The text styles the widgets use, each the web component's: sizes, weights and tracking from the theme. */
@Immutable
class DsType(
    /** A control's value and a row's name: `--ds-size-small`, as the web's Knob and Input. */
    val value: TextStyle,
    /** What a row's note says: `--ds-size-micro`, muted. */
    val micro: TextStyle,
    /** The uppercase tracked label: Label, Tabs, Select's cells. */
    val label: TextStyle,
    /** A screen's title: `--ds-size-base` at the strong weight. */
    val title: TextStyle,
) {
    companion object {
        @Composable
        fun of(theme: ThemeTokens, ink: PaletteTokens): DsType {
            val text = theme.font.sans.family()
            val display = theme.font.display.family()
            // One object while nothing changes: a new one redraws everything under the theme.
            return remember(theme, ink, text, display) { of(theme, ink, text, display) }
        }

        private fun of(theme: ThemeTokens, ink: PaletteTokens, text: FontFamily, display: FontFamily): DsType {
            val sans = TextStyle(fontFamily = text, fontWeight = theme.font.weightText, color = ink.text)
            return DsType(
                value = sans.copy(fontSize = theme.sizes.small),
                micro = sans.copy(fontSize = theme.sizes.micro, color = ink.muted),
                label = sans.copy(
                    fontSize = theme.type.labelSize,
                    fontWeight = theme.font.weightLabel,
                    letterSpacing = theme.type.labelTrack,
                    color = ink.muted,
                ),
                title = TextStyle(
                    fontFamily = display,
                    fontSize = theme.sizes.base,
                    fontWeight = theme.font.weightStrong,
                    color = ink.text,
                ),
            )
        }
    }
}
