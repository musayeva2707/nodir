package uz.zargar.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.zargar.app.R

/** Colour tokens from the spec ("Colour (light theme)"). Built as tokens so a dark theme is a swap. */
object Zc {
    val Background = Color(0xFFFBF8F3)   // ivory app background
    val Surface = Color(0xFFFFFFFF)      // cards, sheets, inputs
    val SurfaceAlt = Color(0xFFF3EEE6)   // section bands, Promoted label
    val Border = Color(0xFFE8E1D6)       // card borders, dividers
    val TextPrimary = Color(0xFF1F1B16)
    val TextSecondary = Color(0xFF6B6258)
    val Primary = Color(0xFF1E3A5F)      // lapis
    val PrimarySoft = Color(0xFFE6ECF3)
    val Gold = Color(0xFFB8862B)         // stars, done steps, selected swatches; not small text
    val GoldText = Color(0xFF8A6420)
    val GoldSoft = Color(0xFFF6EBD3)
    val Success = Color(0xFF2E7D4F)
    val Warning = Color(0xFFB26A00)
    val Error = Color(0xFFB3261E)
}

@OptIn(ExperimentalTextApi::class)
private fun manrope(weight: Int) = Font(
    R.font.manrope,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

@OptIn(ExperimentalTextApi::class)
private fun playfair(weight: Int) = Font(
    R.font.playfair_display,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Manrope = FontFamily(manrope(400), manrope(500), manrope(600), manrope(700), manrope(800))
val Playfair = FontFamily(playfair(400), playfair(600))

/** Type scale from the spec ("Typography"). */
object Zt {
    val Display = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 40.sp, color = Zc.TextPrimary)
    val Title1 = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp, color = Zc.TextPrimary)
    val Title2 = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp, color = Zc.TextPrimary)
    val Title3 = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp, color = Zc.TextPrimary)
    val Body = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, color = Zc.TextPrimary)
    val BodySmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, color = Zc.TextSecondary)
    val Caption = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, color = Zc.TextSecondary)
    val Button = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)
    val Price = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 24.sp, color = Zc.TextPrimary, fontFeatureSettings = "tnum")
}

private val colorScheme = lightColorScheme(
    primary = Zc.Primary,
    onPrimary = Color.White,
    primaryContainer = Zc.PrimarySoft,
    onPrimaryContainer = Zc.Primary,
    secondary = Zc.Gold,
    onSecondary = Color.White,
    tertiary = Zc.GoldText,
    background = Zc.Background,
    onBackground = Zc.TextPrimary,
    surface = Zc.Surface,
    onSurface = Zc.TextPrimary,
    surfaceVariant = Zc.SurfaceAlt,
    onSurfaceVariant = Zc.TextSecondary,
    surfaceContainer = Zc.Surface,
    surfaceContainerLow = Zc.Background,
    surfaceContainerHigh = Zc.Surface,
    outline = Zc.Border,
    outlineVariant = Zc.Border,
    error = Zc.Error,
)

private val typography = Typography(
    displaySmall = Zt.Display,
    headlineSmall = Zt.Title1,
    titleLarge = Zt.Title2,
    titleMedium = Zt.Title3,
    titleSmall = Zt.Button,
    bodyLarge = Zt.Body,
    bodyMedium = Zt.Body,
    bodySmall = Zt.BodySmall,
    labelLarge = Zt.Button,
    labelMedium = Zt.Caption,
    labelSmall = Zt.Caption,
)

/** Corner radius: cards and images 16, buttons and inputs 12, chips fully rounded. */
object Zs {
    val Card = RoundedCornerShape(16.dp)
    val Control = RoundedCornerShape(12.dp)
    val Pill = RoundedCornerShape(50)
}

@Composable
fun ZargarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = Shapes(small = Zs.Control, medium = Zs.Card, large = Zs.Card),
        content = content,
    )
}
