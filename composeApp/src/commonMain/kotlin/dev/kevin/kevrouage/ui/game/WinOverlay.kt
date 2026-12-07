package dev.kevin.kevrouage.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.game.GameEvent
import dev.kevin.kevrouage.game.GameMode
import dev.kevin.kevrouage.game.Overlay
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.chest_in
import dev.kevin.kevrouage.resources.game_level
import dev.kevin.kevrouage.resources.pause_home
import dev.kevin.kevrouage.resources.stars
import dev.kevin.kevrouage.resources.streak
import dev.kevin.kevrouage.resources.win_chest_open
import dev.kevin.kevrouage.resources.win_continue
import dev.kevin.kevrouage.resources.win_moves
import dev.kevin.kevrouage.resources.win_praise_1
import dev.kevin.kevrouage.resources.win_praise_2
import dev.kevin.kevrouage.resources.win_praise_3
import dev.kevin.kevrouage.resources.win_unlock
import dev.kevin.kevrouage.ui.components.AppButton
import dev.kevin.kevrouage.ui.components.AtelierIcons
import dev.kevin.kevrouage.ui.components.ButtonStyle
import dev.kevin.kevrouage.ui.components.LocalAnimated
import dev.kevin.kevrouage.ui.components.MAX_STARS
import dev.kevin.kevrouage.ui.components.Mascot
import dev.kevin.kevrouage.ui.components.Mood
import dev.kevin.kevrouage.ui.components.Panel
import dev.kevin.kevrouage.ui.components.ProgressGauge
import dev.kevin.kevrouage.ui.etabli.PlaqueRivetee
import dev.kevin.kevrouage.ui.text.label
import dev.kevin.kevrouage.ui.text.stageName
import dev.kevin.kevrouage.ui.text.victoryTitle
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kevrouage.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Victoire. Le bouton « niveau suivant » est là tout de suite, sous le pouce : la fête (titre sur sa plaque
 * orange rivetée, Adjo l'horlogère dans une pose qui change,
 * étoiles qui tombent une à une, confettis) se joue autour sans jamais faire attendre.
 */
@Composable
fun WinOverlay(
    overlay: Overlay.Won,
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit,
    onChest: () -> Unit,
) {
    val animated = LocalAnimated.current
    var shown by remember { mutableIntStateOf(if (animated) 0 else overlay.stars) }
    LaunchedEffect(Unit) {
        if (animated) {
            repeat(overlay.stars) { i ->
                delay(STAGGER_MS)
                shown = i + 1
                onStar(i)
            }
            delay(STAGGER_MS)
        }
        if (overlay.chest >= 0) onChest()
    }
    Scrim(Modifier.testTag("victoire")) {
        if (animated) Confetti(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            if (maxWidth > maxHeight) {
                // Téléphone couché : la fête à gauche, le bilan et l'écrou du niveau suivant à droite.
                Row(
                    Modifier.fillMaxSize().padding(Spacing.l),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
                    ) { Celebration(overlay, shown, min(Dimens.mascot, screen * MASCOT_WIDE)) }
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
                    ) {
                        Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) { Rewards(overlay) }
                        NextButtons(mode, onEvent)
                    }
                }
            } else {
                Portrait(overlay, mode, shown, screen, onEvent)
            }
        }
    }
}

/** Téléphone debout : la fête au-dessus, l'écrou du niveau suivant à 72 % de la hauteur, sous le pouce. */
@Composable
private fun BoxScope.Portrait(
    overlay: Overlay.Won,
    mode: GameMode,
    shown: Int,
    screen: Dp,
    onEvent: (GameEvent) -> Unit,
) {
    val buttonTop = screen * BUTTON_AT
    Column(
        Modifier
            .fillMaxWidth()
            .height(buttonTop)
            .padding(horizontal = Spacing.l)
            .padding(top = Spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
    ) {
        Celebration(overlay, shown, min(Dimens.mascot, screen * MASCOT_SHARE))
        Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) { Rewards(overlay) }
    }
    Column(Modifier.align(Alignment.TopCenter).offset(y = buttonTop)) { NextButtons(mode, onEvent) }
}

/** Le titre sur sa plaque orange rivetée, Adjo dans sa pose du jour, et les étoiles. */
@Composable
private fun Celebration(
    overlay: Overlay.Won,
    shown: Int,
    mascot: Dp,
) {
    PlaqueRivetee(
        stringResource(victoryTitle(overlay.title)),
        AtelierTheme.type.title,
        Modifier.rotate(TITLE_TILT).semantics { heading() },
        face = EtabliColors.Safety,
        ink = EtabliColors.Graphite,
    )
    Mascot(victoryMood(overlay), Modifier.size(mascot))
    Stars(overlay.stars, shown)
}

/** L'écrou du niveau suivant, tout de suite sous le pouce, et le retour à l'accueil en discret. */
@Composable
private fun NextButtons(
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        AppButton(
            when (mode) {
                is GameMode.Route -> stringResource(Res.string.game_level, mode.number + 1)
                is GameMode.Daily -> stringResource(Res.string.win_continue)
            },
            { onEvent(GameEvent.NextClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("suivant"),
            ButtonStyle.PRIMARY,
        )
        if (mode is GameMode.Route) {
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.testTag("victoire-accueil"),
                ButtonStyle.GHOST,
                small = true,
            )
        }
    }
}

/** Les étoiles gagnées tombent une à une, avec un rebond ; les autres restent creuses. */
@Composable
private fun Stars(
    earned: Int,
    shown: Int,
) {
    val label = pluralStringResource(Res.plurals.stars, earned, earned)
    Row(Modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(MAX_STARS) { i ->
            val lit = i < shown
            val scale = remember { Animatable(1f) }
            LaunchedEffect(lit) {
                if (lit) {
                    scale.snapTo(POP_FROM)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
            }
            Icon(
                AtelierIcons.Star,
                contentDescription = null,
                tint = if (lit) EtabliColors.Safety else EtabliColors.Tracing.copy(alpha = EMPTY_STAR),
                modifier =
                    Modifier.size(starSize(i)).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            )
        }
    }
}

/** La pose d'Adjo change d'une victoire à l'autre : bras levés, clin d'œil, sourire. */
private fun victoryMood(overlay: Overlay.Won): Mood =
    when {
        overlay.stars == MAX_STARS && overlay.title % 2 == 0 -> Mood.CHEER
        overlay.stars == MAX_STARS -> Mood.WINK
        overlay.title % 2 == 0 -> Mood.HAPPY
        else -> Mood.WINK
    }

private fun starSize(index: Int): Dp = if (index == 1) Dimens.starBig else Dimens.starBig * SIDE_STAR

/** Ce que la victoire rapporte : la phrase sur la performance, puis la prochaine récompense, toujours visible. */
@Composable
private fun Rewards(overlay: Overlay.Won) {
    Text(
        stringResource(
            when (overlay.stars) {
                MAX_STARS -> Res.string.win_praise_3
                2 -> Res.string.win_praise_2
                else -> Res.string.win_praise_1
            },
        ),
        style = AtelierTheme.type.bodyStrong,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    if (overlay.par > 0) {
        Text(
            stringResource(Res.string.win_moves, overlay.moves, overlay.par),
            style = AtelierTheme.type.label,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    when {
        overlay.chest >= 0 ->
            Text(
                stringResource(Res.string.win_chest_open, stringResource(stageName(overlay.chest))),
                style = AtelierTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("coffre"),
            )
        overlay.toChest > 0 -> {
            ProgressGauge((Campaign.STAGE - overlay.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
            Text(
                pluralStringResource(Res.plurals.chest_in, overlay.toChest, overlay.toChest),
                style = AtelierTheme.type.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    overlay.unlocks?.let {
        Text(
            stringResource(Res.string.win_unlock, stringResource(it.label)),
            style = AtelierTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (overlay.streak > 0) {
        Text(
            pluralStringResource(Res.plurals.streak, overlay.streak, overlay.streak),
            style = AtelierTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val STAGGER_MS = 300L
private const val BUTTON_AT = 0.72f
private const val MASCOT_SHARE = 0.2f
private const val MASCOT_WIDE = 0.3f
private const val POP_FROM = 0.2f
private const val EMPTY_STAR = 0.35f
private const val SIDE_STAR = 0.8f
private const val TITLE_TILT = -2f
