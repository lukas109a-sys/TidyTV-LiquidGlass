package dev.tidytv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.unit.dp
import dev.tidytv.app.RescueState
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.IconBadge
import dev.tidytv.app.ui.MoreInfo
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Wifi
import dev.tidytv.app.ui.Bubble
import dev.tidytv.app.ui.HeroMascot
import dev.tidytv.app.ui.Mood
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.NumberedStep
import dev.tidytv.app.ui.Outline
import dev.tidytv.app.ui.SafetyBanner
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.Spinner
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.app.ui.TvCard

/** Boot-loop rescue: keep trying a saved TV and put everything back as soon as it answers. */
@Composable
fun RescueScreen(
    s: RescueState,
    onStop: () -> Unit,
    onTryAgain: () -> Unit,
    onDone: () -> Unit,
) {
    val result = s.result
    val trying = result == null && !s.gaveUp && !s.restoring
    ScreenFrame(
        top = { TextLink("Voltar", onStop, icon = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack) },
        bottom = {
            when {
                result != null -> {
                    BigButton("Concluir", onDone)
                    if (!result.ok) TextLink("Tentar novamente", onTryAgain)
                }
                s.gaveUp -> {
                    BigButton("Tentar novamente", onTryAgain)
                    TextLink("Voltar", onStop)
                }
                trying -> TextLink("Parar de tentar", onStop)
            }
        },
    ) {
        Title("TV travou após uma alteração?")
        if (s.tv != null) TvCard(s.tv.title, s.tv.model)
        when {
            result != null -> {
                HeroMascot(mood = if (result.ok) Mood.CHEER else Mood.WORRIED, height = 120.dp)
                if (result.ok) SafetyBanner(result.message)
                else Note(result.message)
            }
            s.gaveUp -> {
                HeroMascot(mood = Mood.WORRIED, height = 120.dp)
                Note("Sua TV não respondeu por 10 minutos. Confira se está ligada e na mesma rede e tente de novo.")
            }
            s.restoring -> Bubble("A TV respondeu. Reativando tudo…", leading = { Spinner() })
            else -> {
                HeroMascot(mood = Mood.SEARCH, height = 120.dp)
                Bubble("Tentando conectar à TV… tentativa ${s.attempts}", leading = { Spinner() })
                StepCard(Icons.Rounded.PowerSettingsNew, Tidy.Orange, "Tire a TV da tomada por 10 segundos")
                StepCard(Icons.Rounded.Wifi, Tidy.Blue, "Deixe o celular no mesmo Wi-Fi")
                StepCard(Icons.Rounded.Restore, Tidy.Green, "O TidyTV restaura tudo automaticamente")
                MoreInfo("TV travou após uma alteração?", link = "Mais sobre isso") {
                    NumberedStep(1, "Desligue a TV da tomada, aguarde 10 segundos e ligue novamente.")
                    NumberedStep(2, "Mantenha o celular na mesma rede Wi-Fi.")
                    NumberedStep(3, "Assim que a TV responder, o TidyTV reativa tudo o que foi alterado.")
                }
            }
        }
    }
}

@Composable
private fun StepCard(icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color, text: String) {
    Outline {
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconBadge(icon, color, 44.dp)
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width(14.dp))
            androidx.compose.material3.Text(text, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = Tidy.Ink)
        }
    }
}
