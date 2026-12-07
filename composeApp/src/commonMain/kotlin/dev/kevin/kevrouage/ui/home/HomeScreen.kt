package dev.kevin.kevrouage.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.presentation.home.HomeEvent
import dev.kevin.kevrouage.presentation.home.HomeUiState
import dev.kevin.kevrouage.presentation.home.HomeViewModel
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.album_title
import dev.kevin.kevrouage.resources.app_title
import dev.kevin.kevrouage.resources.chest_in
import dev.kevin.kevrouage.resources.game_beyond
import dev.kevin.kevrouage.resources.game_daily
import dev.kevin.kevrouage.resources.game_level
import dev.kevin.kevrouage.resources.home_daily_done
import dev.kevin.kevrouage.resources.home_daily_locked
import dev.kevin.kevrouage.resources.home_daily_pitch
import dev.kevin.kevrouage.resources.home_play
import dev.kevin.kevrouage.resources.home_resume
import dev.kevin.kevrouage.resources.settings_title
import dev.kevin.kevrouage.resources.streak
import dev.kevin.kevrouage.ui.components.AppButton
import dev.kevin.kevrouage.ui.components.AtelierIcons
import dev.kevin.kevrouage.ui.components.ButtonStyle
import dev.kevin.kevrouage.ui.components.IconButton
import dev.kevin.kevrouage.ui.components.Mascot
import dev.kevin.kevrouage.ui.components.Mood
import dev.kevin.kevrouage.ui.components.Panel
import dev.kevin.kevrouage.ui.components.ProgressGauge
import dev.kevin.kevrouage.ui.components.ScreenBackground
import dev.kevin.kevrouage.ui.components.pulse
import dev.kevin.kevrouage.ui.etabli.Cartouche
import dev.kevin.kevrouage.ui.etabli.EngrenageAuCrayon
import dev.kevin.kevrouage.ui.etabli.EtabliBois
import dev.kevin.kevrouage.ui.etabli.PlaqueRivetee
import dev.kevin.kevrouage.ui.etabli.StarTag
import dev.kevin.kevrouage.ui.text.stageName
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kevrouage.ui.theme.Spacing
import dev.kevin.kevrouage.ui.theme.onSteel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil, posé sur l'établi : la plaque rivetée du nom, le plan de l'atelier en cours (Adjo devant
 * un couple d'engrenages au crayon qui tourne lentement, le cartouche et son réglet jusqu'au prochain
 * coffre), puis, sur le plateau de bois huilé sous le pouce, l'écrou orange qui lance le prochain niveau.
 * Téléphone couché ou ordinateur : le plan à gauche, l'établi à droite.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth > maxHeight
            val bench = maxHeight * BENCH_SHARE
            val mascot = min(Dimens.mascotHome, maxHeight * if (wide) MASCOT_WIDE else MASCOT_SHARE)
            Column(Modifier.fillMaxSize()) {
                TopRow(state, onEvent)
                if (wide) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        Column(
                            Modifier.weight(1f).fillMaxHeight().padding(start = Spacing.l, bottom = Spacing.m),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Blueprint(state, mascot, Modifier.weight(1f).fillMaxWidth(), title = true)
                        }
                        EtabliBois(Modifier.width(Dimens.benchSide).fillMaxHeight().padding(start = Spacing.l)) {
                            Actions(state, onEvent, Modifier.padding(Spacing.l), atTop = false)
                        }
                    }
                } else {
                    Title(Modifier.align(Alignment.CenterHorizontally))
                    Blueprint(
                        state,
                        mascot,
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.l),
                        title = false,
                    )
                    // Le plateau de l'établi tient le bas de l'écran : l'écrou d'action tombe sous le pouce (vers 75 %).
                    EtabliBois(Modifier.fillMaxWidth().height(bench), Alignment.TopCenter, loosePieces = true) {
                        Actions(state, onEvent, Modifier.padding(horizontal = Spacing.l).padding(top = Spacing.l), atTop = true)
                    }
                }
            }
        }
    }
}

/** Le nom du jeu frappé sur sa plaque, légèrement de biais comme vissé à la main. */
@Composable
private fun Title(modifier: Modifier = Modifier) {
    PlaqueRivetee(
        stringResource(Res.string.app_title),
        AtelierTheme.type.display,
        modifier.padding(top = Spacing.s).rotate(TITLE_TILT).semantics { heading() },
    )
}

/** Le plan de l'atelier en cours : le dessin et Adjo, puis le cartouche. */
@Composable
private fun Blueprint(
    state: HomeUiState,
    mascot: Dp,
    modifier: Modifier,
    title: Boolean,
) {
    Panel(modifier) {
        if (title) Title(Modifier.align(Alignment.CenterHorizontally))
        EngrenageAuCrayon(Modifier.weight(1f).fillMaxWidth()) {
            Mascot(Mood.HAPPY, Modifier.size(mascot))
        }
        Journey(state)
    }
}

/** Les étoiles à gauche ; carnet d'Adjo et réglages à droite, deux écrous. */
@Composable
private fun TopRow(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        StarTag(state.stars)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
            IconButton(
                AtelierIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            IconButton(
                AtelierIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

/** Le cartouche du plan : l'atelier en cours et le réglet jusqu'au prochain coffre. */
@Composable
private fun ColumnScope.Journey(state: HomeUiState) {
    val beyond = state.level > Campaign.LEVELS
    Cartouche(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally)) {
        Text(
            stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
            style = AtelierTheme.type.heading,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!beyond) {
            ProgressGauge((Campaign.STAGE - state.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
            Text(
                pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest),
                style = AtelierTheme.type.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Sur l'établi : l'écrou orange du prochain niveau, puis le mécanisme du jour. */
@Composable
private fun Actions(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier,
    atTop: Boolean,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m, if (atTop) Alignment.Top else Alignment.CenterVertically),
    ) {
        val beat by pulse(active = state.level == 1 && !state.inProgress)
        AppButton(
            stringResource(Res.string.home_play),
            { onEvent(HomeEvent.PlayClicked) },
            Modifier
                .widthIn(min = Dimens.buttonMinWidth)
                .testTag("jouer")
                .graphicsLayer {
                    scaleX = 1f + beat * PLAY_GROW
                    scaleY = 1f + beat * PLAY_GROW
                },
            ButtonStyle.PRIMARY,
            caption = stringResource(if (state.inProgress) Res.string.home_resume else Res.string.game_level, state.level),
        )
        Daily(state, onEvent)
    }
}

/** Le départ du jour : un casse-tête par jour, qui fait grandir une série. Fermé tant que les règles s'apprennent. */
@Composable
private fun Daily(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val label = AtelierTheme.type.label.onSteel(soft = true)
    if (!state.dailyOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Icon(AtelierIcons.Lock, contentDescription = null, tint = EtabliColors.TracingFaded, modifier = Modifier.size(Dimens.star))
            Text(stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM + 1), style = label)
        }
        return
    }
    AppButton(
        stringResource(if (state.dailyDone) Res.string.home_daily_done else Res.string.game_daily),
        { onEvent(HomeEvent.DailyClicked) },
        Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("jour"),
        enabled = !state.dailyDone,
        small = true,
    )
    if (state.streak > 0) {
        Text(pluralStringResource(Res.plurals.streak, state.streak, state.streak), style = label)
    } else {
        Text(stringResource(Res.string.home_daily_pitch), style = label, textAlign = TextAlign.Center)
    }
}

private const val MASCOT_SHARE = 0.23f
private const val MASCOT_WIDE = 0.28f
private const val PLAY_GROW = 0.05f
private const val TITLE_TILT = -2f
private const val BENCH_SHARE = 0.3f
