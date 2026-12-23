package ds.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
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
            val sans = TextStyle(fontFamily = theme.font.sans.family(), fontWeight = theme.font.weightText, color = ink.text)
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
                    fontFamily = theme.font.display.family(),
                    fontSize = theme.sizes.base,
                    fontWeight = theme.font.weightStrong,
                    color = ink.text,
                ),
            )
        }
    }
}
