package dev.kevin.kevrouage.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.game.GameEvent
import dev.kevin.kevrouage.game.GameMode
import dev.kevin.kevrouage.game.GameUiState
import dev.kevin.kevrouage.game.Overlay
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.game_beyond
import dev.kevin.kevrouage.resources.game_daily
import dev.kevin.kevrouage.resources.game_hard
import dev.kevin.kevrouage.resources.game_level
import dev.kevin.kevrouage.resources.game_moves
import dev.kevin.kevrouage.resources.game_moves_short
import dev.kevin.kevrouage.resources.game_pause
import dev.kevin.kevrouage.resources.tool_hint
import dev.kevin.kevrouage.resources.tool_restart
import dev.kevin.kevrouage.resources.tool_undo
import dev.kevin.kevrouage.ui.components.AtelierIcons
import dev.kevin.kevrouage.ui.components.IconButton
import dev.kevin.kevrouage.ui.components.LocalUiFeedback
import dev.kevin.kevrouage.ui.components.pulse
import dev.kevin.kevrouage.ui.etabli.ClePlate
import dev.kevin.kevrouage.ui.etabli.EtabliBois
import dev.kevin.kevrouage.ui.etabli.SteelTag
import dev.kevin.kevrouage.ui.text.stageName
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.Spacing
import dev.kevin.kevrouage.ui.theme.onSteel
import org.jetbrains.compose.resources.stringResource

/** Barre du haut : pause à gauche, niveau au centre, gestes joués et roues de la solution à droite. */
@Composable
fun GameTopBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val movesLabel = stringResource(Res.string.game_moves, state.moves, state.par)
    Box(Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m)) {
        IconButton(
            AtelierIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            when (val mode = state.mode) {
                is GameMode.Route -> {
                    Text(
                        stringResource(Res.string.game_level, mode.number),
                        style = AtelierTheme.type.heading.onSteel(),
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        if (Campaign.isHard(mode.number)) {
                            stringResource(Res.string.game_hard)
                        } else if (mode.number > Campaign.LEVELS) {
                            stringResource(Res.string.game_beyond)
                        } else {
                            stringResource(stageName(Campaign.stage(mode.number)))
                        },
                        style = AtelierTheme.type.label.onSteel(soft = true),
                    )
                }
                is GameMode.Daily ->
                    Text(
                        stringResource(Res.string.game_daily),
                        style = AtelierTheme.type.heading.onSteel(),
                        modifier = Modifier.semantics { heading() },
                    )
            }
        }
        SteelTag(
            Modifier
                .align(Alignment.CenterEnd)
                .testTag("gestes")
                .clearAndSetSemantics { contentDescription = movesLabel },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${state.moves} / ${state.par}", style = AtelierTheme.type.number.onSteel())
                Text(stringResource(Res.string.game_moves_short), style = AtelierTheme.type.caption.onSteel(soft = true))
            }
        }
    }
}

/** Les trois outils, gratuits et sans limite, posés en clés plates sur l'établi : annuler, indice, recommencer. */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val playing = state.game.status == Status.PLAYING && state.overlay == Overlay.None
    EtabliBois(Modifier.fillMaxWidth().height(Dimens.toolBar)) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = Spacing.s),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tools(state, playing, onEvent)
        }
    }
}

@Composable
private fun Tools(
    state: GameUiState,
    playing: Boolean,
    onEvent: (GameEvent) -> Unit,
) {
    Tool(
        AtelierIcons.Undo,
        stringResource(Res.string.tool_undo),
        "annuler",
        enabled = state.canUndo,
        urgent = state.deadEnd && state.canUndo,
    ) { onEvent(GameEvent.UndoClicked) }
    Tool(AtelierIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = playing) { onEvent(GameEvent.HintClicked) }
    Tool(AtelierIcons.Restart, stringResource(Res.string.tool_restart), "recommencer", enabled = state.canUndo) {
        onEvent(GameEvent.RestartClicked)
    }
}

/** Un outil : une clé plate et son nom dessous. [urgent] la peint à l'orange et la fait battre (impasse : il faut annuler). */
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val beat by pulse(urgent)
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        val feedback = LocalUiFeedback.current
        ClePlate(
            icon = icon,
            label = label,
            onClick = {
                feedback()
                onClick()
            },
            enabled = enabled,
            urgent = urgent,
            modifier =
                Modifier.testTag(tag).graphicsLayer {
                    scaleX = 1f + beat * URGENT_GROW
                    scaleY = 1f + beat * URGENT_GROW
                },
        )
        Text(
            label,
            style = AtelierTheme.type.label.onSteel(soft = !enabled),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val URGENT_GROW = 0.12f
