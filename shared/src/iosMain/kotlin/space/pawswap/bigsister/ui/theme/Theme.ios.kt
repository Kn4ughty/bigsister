package space.pawswap.bigsister.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

@Composable
actual fun platformColorScheme(
    darkTheme: Boolean,
    dynamicColor: Boolean
): ColorScheme {
    // No dynamic colors on ios
    return if (darkTheme) darkScheme else lightScheme
}