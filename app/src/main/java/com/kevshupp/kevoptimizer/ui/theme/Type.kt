package com.kevshupp.kevoptimizer.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.kevshupp.kevoptimizer.R

// Pixel Retro: Pixelify Sans (Google Fonts, licencia OFL), fuente variable con un solo archivo para todos los pesos
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun pixelify(weight: FontWeight) = Font(
    R.font.pixelify_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val PixelFontFamily = FontFamily(
    pixelify(FontWeight.Normal), pixelify(FontWeight.Medium), pixelify(FontWeight.SemiBold), pixelify(FontWeight.Bold)
)

/** Todos los estilos de Material con la fuente pixel. */
val PixelTypography: Typography = Typography().let { t ->
    fun TextStyle.px() = copy(fontFamily = PixelFontFamily)
    Typography(
        displayLarge = t.displayLarge.px(), displayMedium = t.displayMedium.px(), displaySmall = t.displaySmall.px(),
        headlineLarge = t.headlineLarge.px(), headlineMedium = t.headlineMedium.px(), headlineSmall = t.headlineSmall.px(),
        titleLarge = t.titleLarge.px(), titleMedium = t.titleMedium.px(), titleSmall = t.titleSmall.px(),
        bodyLarge = t.bodyLarge.px(), bodyMedium = t.bodyMedium.px(), bodySmall = t.bodySmall.px(),
        labelLarge = t.labelLarge.px(), labelMedium = t.labelMedium.px(), labelSmall = t.labelSmall.px()
    )
}
