package space.pawswap.bigsister.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily

// sadly the resource loading method is different for ios and android, so it cant just be in one
// place. I dont know how to do resource loading on IOS (and cannot test it), so I have left it
// unimplemented. We cannot just use  `import bigsister.shared.generated.resources.momo_trust_sans`
// and `Res.font.momo_trust_sans` because that gives a FontResource, which is not the same as a
// FontFamily, and cannot be converted to one. If someone finds a less annoying way to do this,
// please fix it!

expect val bodyFontFamily: FontFamily

expect val displayFontFamily: FontFamily

// Default Material 3 typography values
val baseline = Typography()

val AppTypography =
    Typography(
        displayLarge = baseline.displayLarge.copy(fontFamily = displayFontFamily),
        displayMedium = baseline.displayMedium.copy(fontFamily = displayFontFamily),
        displaySmall = baseline.displaySmall.copy(fontFamily = displayFontFamily),
        headlineLarge = baseline.headlineLarge.copy(fontFamily = displayFontFamily),
        headlineMedium = baseline.headlineMedium.copy(fontFamily = displayFontFamily),
        headlineSmall = baseline.headlineSmall.copy(fontFamily = displayFontFamily),
        titleLarge = baseline.titleLarge.copy(fontFamily = bodyFontFamily),
        titleMedium = baseline.titleMedium.copy(fontFamily = bodyFontFamily),
        titleSmall = baseline.titleSmall.copy(fontFamily = bodyFontFamily),
        bodyLarge = baseline.bodyLarge.copy(fontFamily = bodyFontFamily),
        bodyMedium = baseline.bodyMedium.copy(fontFamily = bodyFontFamily),
        bodySmall = baseline.bodySmall.copy(fontFamily = bodyFontFamily),
        labelLarge = baseline.labelLarge.copy(fontFamily = bodyFontFamily),
        labelMedium = baseline.labelMedium.copy(fontFamily = bodyFontFamily),
        labelSmall = baseline.labelSmall.copy(fontFamily = bodyFontFamily),
    )
