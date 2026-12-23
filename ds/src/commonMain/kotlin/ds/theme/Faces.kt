package ds.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import ds.resources.Res
import ds.resources.inter_400
import ds.resources.inter_400_italic
import ds.resources.inter_500
import ds.resources.inter_600
import ds.resources.inter_700
import ds.resources.jetbrainsmono_400
import ds.resources.jetbrainsmono_400_italic
import ds.resources.jetbrainsmono_500
import ds.resources.jetbrainsmono_600
import ds.resources.jetbrainsmono_700
import ds.tokens.Face
import org.jetbrains.compose.resources.Font

/** The static cuts scripts/fonts.py made of the web half's faces; a face the emitter adds fails here. */
@Composable
fun Face.family(): FontFamily = when (this) {
    Face.INTER -> FontFamily(
        Font(Res.font.inter_400, FontWeight.W400),
        Font(Res.font.inter_500, FontWeight.W500),
        Font(Res.font.inter_600, FontWeight.W600),
        Font(Res.font.inter_700, FontWeight.W700),
        Font(Res.font.inter_400_italic, FontWeight.W400, FontStyle.Italic),
    )
    Face.JETBRAINS_MONO -> FontFamily(
        Font(Res.font.jetbrainsmono_400, FontWeight.W400),
        Font(Res.font.jetbrainsmono_500, FontWeight.W500),
        Font(Res.font.jetbrainsmono_600, FontWeight.W600),
        Font(Res.font.jetbrainsmono_700, FontWeight.W700),
        Font(Res.font.jetbrainsmono_400_italic, FontWeight.W400, FontStyle.Italic),
    )
}
