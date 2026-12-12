package space.pawswap.bigsister.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.toFontFamily
import space.pawswap.bigsister.shared.R

actual val displayFontFamily: FontFamily
    get() =
        FontFamily(
            Font(R.font.momo_trust_display, weight = FontWeight.Normal),
        )
actual val bodyFontFamily: FontFamily
    // Variable width font, so hopefully this works?
    get() = Font(R.font.momo_trust_sans).toFontFamily()
