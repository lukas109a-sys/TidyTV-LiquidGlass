package com.tidytv.clone.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object TidyColors {
    val Background = Color(0xFFEFF4FB)
    val DotColor = Color(0xFFD5E1F2)
    val CardTidyBlue = Color(0xFF2563EB)
    val CardRemotePurple = Color(0xFF8B5CF6)
    val CardSendOrange = Color(0xFFF97316)
    val CardHomeGreen = Color(0xFF16A34A)
    val CardAppsBlue = Color(0xFF0EA5E9)
    val CardCheckYellow = Color(0xFFEAB308)
    val CardFreeTeal = Color(0xFF0D9488)
    val CardBlockLavender = Color(0xFFA855F7)
    val CardRestoreSlate = Color(0xFF475569)
    val InkDark = Color(0xFF0F172A)
    val InkMuted = Color(0xFF475569)
    val PillSurface = Color(0xB8FFFFFF)
}

private val LightPalette = lightColorScheme(
    primary = TidyColors.CardTidyBlue,
    onPrimary = Color.White,
    background = TidyColors.Background,
    surface = Color(0xCCFFFFFF),
    onBackground = TidyColors.InkDark,
    onSurface = TidyColors.InkDark
)

@Composable
fun TidyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightPalette,
        content = content
    )
}

/**
 * Liquid Glass ambient backdrop: soft frosted light gradient with subtle luminous color orbs
 * and micro-grid sheen so translucent glass surfaces visibly refract light.
 */
fun Modifier.dottedGridBackground(): Modifier = this
    .background(
        Brush.verticalGradient(
            listOf(
                Color(0xFFE8F1FF),
                Color(0xFFF4F8FF),
                Color(0xFFEAF7F5)
            )
        )
    )
    .drawBehind {
        // Soft ambient liquid-glass light orbs
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x553B82F6), Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.10f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.12f, size.height * 0.10f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44A855F7), Color.Transparent),
                center = Offset(size.width * 0.90f, size.height * 0.35f),
                radius = size.width * 0.60f
            ),
            radius = size.width * 0.60f,
            center = Offset(size.width * 0.90f, size.height * 0.35f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x4014B8A6), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.85f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.25f, size.height * 0.85f)
        )
    }

/**
 * Frosted white Liquid Glass panel with specular top-left border highlight.
 */
fun Modifier.liquidGlassCard(cornerRadius: Dp = 22.dp): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = Color(0x220F172A),
            spotColor = Color(0x220F172A)
        )
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xD9FFFFFF),
                    Color(0x99F8FAFC)
                )
            )
        )
        .border(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xF2FFFFFF),
                    Color(0x44FFFFFF),
                    Color(0x66CBD5E1)
                )
            ),
            shape = shape
        )
}

/**
 * Tinted Liquid Glass tile for the colorful dashboard cards (Tidy up, Remote, etc.).
 */
fun Modifier.liquidGlassTintCard(tint: Color, cornerRadius: Dp = 24.dp): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(
            elevation = 12.dp,
            shape = shape,
            ambientColor = tint.copy(alpha = 0.30f),
            spotColor = tint.copy(alpha = 0.35f)
        )
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    tint.copy(alpha = 0.86f),
                    tint.copy(alpha = 0.64f)
                )
            )
        )
        .border(
            width = 1.3.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.78f),
                    Color.White.copy(alpha = 0.18f),
                    tint.copy(alpha = 0.45f)
                )
            ),
            shape = shape
        )
}
