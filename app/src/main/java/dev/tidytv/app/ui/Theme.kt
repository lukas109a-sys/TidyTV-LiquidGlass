package dev.tidytv.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.tidytv.app.R

private data class TidyPalette(
    val backdrop: Color,
    val card: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val blue: Color,
    val blueSoft: Color,
    val green: Color,
    val greenSoft: Color,
    val greenInk: Color,
    val orange: Color,
    val purple: Color,
    val grey: Color,
    val amber: Color,
    val amberInk: Color,
    val red: Color,
    val redSoft: Color,
    val yellow: Color,
    val secondaryBg: Color,
    val padPaper: Color,
    val deepBlue: Color,
    val badgeBg: Color,
)

private val LightPalette = TidyPalette(
    backdrop = Color(0xFFEAF2FB),
    card = Color(0xFFFFFFFF),
    ink = Color(0xFF1B1B3A),
    muted = Color(0xFF4A4A6A),
    line = Color(0xFFE3E7F0),
    blue = Color(0xFF2F6BFF),
    blueSoft = Color(0xFFE8EFFF),
    green = Color(0xFF1E8A4C),
    greenSoft = Color(0xFFE6F6EC),
    greenInk = Color(0xFF145C33),
    orange = Color(0xFFF7862A),
    purple = Color(0xFF8A5CF6),
    grey = Color(0xFFE9ECF2),
    amber = Color(0xFFFFF1E0),
    amberInk = Color(0xFF7A3A00),
    red = Color(0xFFD93A3A),
    redSoft = Color(0xFFFDECEC),
    yellow = Color(0xFFFFE9A8),
    secondaryBg = Color(0xFFFFFFFF),
    padPaper = Color(0xFFF3F7FF),
    deepBlue = Color(0xFF1B4FD8),
    badgeBg = Color(0xFFFFFFFF),
)

private val DarkPalette = TidyPalette(
    backdrop = Color(0xFF0E1117),
    card = Color(0xFF161B22),
    ink = Color(0xFFF0F4F8),
    muted = Color(0xFF9BA5B4),
    line = Color(0xFF2B323D),
    blue = Color(0xFF4C82FF),
    blueSoft = Color(0xFF1B2740),
    green = Color(0xFF22A05B),
    greenSoft = Color(0xFF142E22),
    greenInk = Color(0xFF6EE7A8),
    orange = Color(0xFFEA7C24),
    purple = Color(0xFF8B63F6),
    grey = Color(0xFF21262F),
    amber = Color(0xFF332615),
    amberInk = Color(0xFFFCD38D),
    red = Color(0xFFE5484D),
    redSoft = Color(0xFF35191D),
    yellow = Color(0xFF695017),
    secondaryBg = Color(0xFF21262F),
    padPaper = Color(0xFF1B2230),
    deepBlue = Color(0xFF1D4ED8),
    badgeBg = Color(0xFF11151C),
)

/** Clean Light & Dark theme palette for TidyTV, switchable live by the user. */
object Tidy {
    var isDark by mutableStateOf(true)
        private set

    internal var onDarkModeChange: ((Boolean) -> Unit)? = null

    fun setDarkMode(dark: Boolean) {
        isDark = dark
        onDarkModeChange?.invoke(dark)
    }

    fun toggleTheme() = setDarkMode(!isDark)

    private val palette: TidyPalette get() = if (isDark) DarkPalette else LightPalette

    val Backdrop: Color get() = palette.backdrop
    val Card: Color get() = palette.card
    val Ink: Color get() = palette.ink
    val Muted: Color get() = palette.muted
    val Line: Color get() = palette.line
    val Blue: Color get() = palette.blue
    val BlueSoft: Color get() = palette.blueSoft
    val Green: Color get() = palette.green
    val GreenSoft: Color get() = palette.greenSoft
    val GreenInk: Color get() = palette.greenInk
    val Orange: Color get() = palette.orange
    val Purple: Color get() = palette.purple
    val Grey: Color get() = palette.grey
    val Amber: Color get() = palette.amber
    val AmberInk: Color get() = palette.amberInk
    val Red: Color get() = palette.red
    val RedSoft: Color get() = palette.redSoft
    val Yellow: Color get() = palette.yellow
    val SecondaryBg: Color get() = palette.secondaryBg
    val PadPaper: Color get() = palette.padPaper
    val DeepBlue: Color get() = palette.deepBlue
    val BadgeBg: Color get() = palette.badgeBg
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
    val scheme = if (Tidy.isDark) {
        darkColorScheme(
            primary = Tidy.Blue,
            onPrimary = Color.White,
            background = Tidy.Backdrop,
            surface = Tidy.Card,
            surfaceVariant = Tidy.Grey,
            onSurface = Tidy.Ink,
            onSurfaceVariant = Tidy.Muted,
            onBackground = Tidy.Ink,
            secondary = Tidy.Green,
            onSecondary = Color.White,
            error = Tidy.Red,
            onError = Color.White,
            outline = Tidy.Line,
            surfaceContainerHigh = Tidy.Card,
        )
    } else {
        lightColorScheme(
            primary = Tidy.Blue,
            onPrimary = Color.White,
            background = Tidy.Backdrop,
            surface = Tidy.Card,
            surfaceVariant = Tidy.Grey,
            onSurface = Tidy.Ink,
            onSurfaceVariant = Tidy.Muted,
            onBackground = Tidy.Ink,
            secondary = Tidy.Green,
            onSecondary = Color.White,
            error = Tidy.Red,
            onError = Color.White,
            outline = Tidy.Line,
            surfaceContainerHigh = Tidy.Card,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        content = content,
    )
}
