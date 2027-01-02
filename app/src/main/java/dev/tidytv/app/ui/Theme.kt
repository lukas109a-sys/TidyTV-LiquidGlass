package dev.tidytv.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.tidytv.app.R

/** Dark Obsidian + Crimson Red + Deep Purple theme. */
object Tidy {
    val Backdrop = Color(0xFF07050C)
    val Card = Color(0xFF130E1D)
    val Ink = Color(0xFFF6F2FF)
    val Muted = Color(0xFFA799BE)
    val Line = Color(0xFF2E2046)
    /** Primary accent: Crimson Red. */
    val Blue = Color(0xFFE11D48)
    val BlueSoft = Color(0xFF291124)
    val Green = Color(0xFF16A34A)
    val GreenSoft = Color(0xFF0D261B)
    val GreenInk = Color(0xFF6EE7B7)
    /** Deep Ruby accent. */
    val Orange = Color(0xFFB91C1C)
    /** Deep Royal Purple accent. */
    val Purple = Color(0xFF6D28D9)
    val Grey = Color(0xFF1E162E)
    val Amber = Color(0xFF2B180A)
    val AmberInk = Color(0xFFFBBF24)
    val Red = Color(0xFFFF3B5C)
    val RedSoft = Color(0xFF330F1B)
    /** Deep Violet surface for highlight chips & banners. */
    val Yellow = Color(0xFF4C1D95)
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun nunito(weight: Int) = Font(
    R.font.nunito, FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Nunito = FontFamily(nunito(500), nunito(600), nunito(700), nunito(800), nunito(900))

private val typography = Typography(
    headlineLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight(900), fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight(900), fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight(800), fontSize = 19.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight(800), fontSize = 16.sp, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight(600), fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight(600), fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight(800), fontSize = 17.sp),
    labelMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight(700), fontSize = 13.sp),
)

@Composable
fun TidyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Tidy.Blue,
            onPrimary = Color.White,
            background = Tidy.Backdrop,
            surface = Tidy.Card,
            surfaceVariant = Tidy.Grey,
            onSurface = Tidy.Ink,
            onBackground = Tidy.Ink,
            secondary = Tidy.Purple,
            onSecondary = Color.White,
            error = Tidy.Red,
            onError = Color.White,
            outline = Tidy.Line,
        ),
        typography = typography,
        content = content,
    )
}
