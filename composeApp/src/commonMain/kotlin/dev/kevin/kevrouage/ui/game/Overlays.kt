package dev.kevin.kevrouage.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevrouage.domain.model.LossReason
import dev.kevin.kevrouage.game.GameEvent
import dev.kevin.kevrouage.game.Overlay
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.lost_loop_text
import dev.kevin.kevrouage.resources.lost_loop_title
import dev.kevin.kevrouage.resources.lost_restart
import dev.kevin.kevrouage.resources.lost_rusted_text
import dev.kevin.kevrouage.resources.lost_rusted_title
import dev.kevin.kevrouage.resources.lost_undo
import dev.kevin.kevrouage.resources.lost_wrong_text
import dev.kevin.kevrouage.resources.lost_wrong_title
import dev.kevin.kevrouage.resources.pause_home
import dev.kevin.kevrouage.resources.pause_restart
import dev.kevin.kevrouage.resources.pause_resume
import dev.kevin.kevrouage.resources.pause_saved
import dev.kevin.kevrouage.resources.pause_title
import dev.kevin.kevrouage.ui.components.AppButton
import dev.kevin.kevrouage.ui.components.ButtonStyle
import dev.kevin.kevrouage.ui.components.Mascot
import dev.kevin.kevrouage.ui.components.Mood
import dev.kevin.kevrouage.ui.components.Panel
import dev.kevin.kevrouage.ui.etabli.PlaqueRivetee
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kevrouage.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Voile d'atelier sombre qui arrête les touchers : le plateau reste visible dessous, à sa place. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(EtabliColors.Scrim)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss?.invoke() } },
        content = content,
    )
}

/** Pause : reprendre est le geste évident ; toucher à côté reprend aussi. */
@Composable
fun PauseSheet(onEvent: (GameEvent) -> Unit) {
    Scrim(Modifier.testTag("pause-fenetre"), onDismiss = { onEvent(GameEvent.ResumeClicked) }) {
        Panel(
            Modifier
                .align(Alignment.Center)
                .padding(Spacing.xl)
                .widthIn(max = Dimens.menuMaxWidth)
                .fillMaxWidth(),
        ) {
            Text(
                stringResource(Res.string.pause_title),
                style = AtelierTheme.type.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            Text(
                stringResource(Res.string.pause_saved),
                style = AtelierTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s),
            )
            AppButton(
                stringResource(Res.string.pause_resume),
                { onEvent(GameEvent.ResumeClicked) },
                Modifier.fillMaxWidth().testTag("reprendre"),
                ButtonStyle.PRIMARY,
            )
            AppButton(
                stringResource(Res.string.pause_restart),
                { onEvent(GameEvent.RestartClicked) },
                Modifier.fillMaxWidth(),
                small = true,
            )
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.fillMaxWidth().testTag("accueil"),
                small = true,
            )
        }
    }
}

/**
 * Échec : court, il dit quelle règle a cassé (sur une plaque rouge de danger), sans punition. Un toucher
 * retire la dernière roue et remet en jeu ; rien n'est perdu, il n'y a ni vies ni attente.
 */
@Composable
fun LostOverlay(
    overlay: Overlay.Lost,
    canUndo: Boolean,
    onEvent: (GameEvent) -> Unit,
) {
    val (title, text) = overlay.reason.texts
    Scrim(Modifier.testTag("echec")) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Spacing.l)
                .padding(bottom = Spacing.xxl)
                .widthIn(max = Dimens.contentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(Mood.SAD, Modifier.size(Dimens.mascotSmall))
            Panel(Modifier.fillMaxWidth()) {
                PlaqueRivetee(
                    stringResource(title),
                    AtelierTheme.type.title,
                    Modifier.align(Alignment.CenterHorizontally).semantics { heading() },
                    face = EtabliColors.Alert,
                    ink = EtabliColors.White,
                )
                Text(
                    stringResource(text),
                    style = AtelierTheme.type.body,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s),
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    if (canUndo) {
                        AppButton(
                            stringResource(Res.string.lost_undo),
                            { onEvent(GameEvent.UndoClicked) },
                            Modifier.fillMaxWidth().testTag("annuler-dernier"),
                            ButtonStyle.PRIMARY,
                        )
                    }
                    AppButton(
                        stringResource(Res.string.lost_restart),
                        { onEvent(GameEvent.RestartClicked) },
                        Modifier.fillMaxWidth().testTag("rejouer"),
                        if (canUndo) ButtonStyle.SECONDARY else ButtonStyle.PRIMARY,
                    )
                }
            }
        }
    }
}

/** Titre et explication de chaque échec : la règle qui a cassé. */
private val LossReason.texts: Pair<StringResource, StringResource>
    get() =
        when (this) {
            LossReason.LOOP -> Res.string.lost_loop_title to Res.string.lost_loop_text
            LossReason.RUSTED -> Res.string.lost_rusted_title to Res.string.lost_rusted_text
            LossReason.WRONG_WAY -> Res.string.lost_wrong_title to Res.string.lost_wrong_text
        }
