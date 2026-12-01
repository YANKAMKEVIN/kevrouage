package dev.kevin.kevrouage.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevrouage.domain.campaign.Feature
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.model.Spin
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.axle_free
import dev.kevin.kevrouage.resources.feature_belts
import dev.kevin.kevrouage.resources.feature_crossed
import dev.kevin.kevrouage.resources.feature_rusted
import dev.kevin.kevrouage.resources.feature_two_bells
import dev.kevin.kevrouage.resources.gear_bell
import dev.kevin.kevrouage.resources.gear_crank
import dev.kevin.kevrouage.resources.gear_fixed
import dev.kevin.kevrouage.resources.gear_player
import dev.kevin.kevrouage.resources.gear_rusted
import dev.kevin.kevrouage.resources.size_large
import dev.kevin.kevrouage.resources.size_medium
import dev.kevin.kevrouage.resources.size_small
import dev.kevin.kevrouage.resources.spin_ccw
import dev.kevin.kevrouage.resources.spin_cw
import dev.kevin.kevrouage.resources.spin_none
import dev.kevin.kevrouage.resources.spin_want_ccw
import dev.kevin.kevrouage.resources.spin_want_cw
import dev.kevin.kevrouage.resources.stage_0
import dev.kevin.kevrouage.resources.stage_1
import dev.kevin.kevrouage.resources.stage_2
import dev.kevin.kevrouage.resources.stage_3
import dev.kevin.kevrouage.resources.stage_4
import dev.kevin.kevrouage.resources.stage_5
import dev.kevin.kevrouage.resources.win_title_0
import dev.kevin.kevrouage.resources.win_title_1
import dev.kevin.kevrouage.resources.win_title_2
import dev.kevin.kevrouage.resources.win_title_3
import dev.kevin.kevrouage.resources.win_title_4
import dev.kevin.kevrouage.resources.win_title_5
import dev.kevin.kevrouage.resources.win_title_6
import dev.kevin.kevrouage.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Nom d'une taille de roue (la couleur n'est jamais seule : points de taille à l'écran, nom à l'oral). */
val GearSize.label: StringResource
    get() =
        when (this) {
            GearSize.SMALL -> Res.string.size_small
            GearSize.MEDIUM -> Res.string.size_medium
            GearSize.LARGE -> Res.string.size_large
        }

/** Sens de rotation, dit à voix haute. */
val Spin?.label: StringResource
    get() =
        when (this) {
            Spin.CW -> Res.string.spin_cw
            Spin.CCW -> Res.string.spin_ccw
            null -> Res.string.spin_none
        }

/** Sens imposé à une cloche. */
val Spin.wantLabel: StringResource
    get() = if (this == Spin.CW) Res.string.spin_want_cw else Res.string.spin_want_ccw

/** « Roue moyenne », « Manivelle », « Axe libre »… pour les lecteurs d'écran. */
@Composable
fun axleLabel(
    state: GameState,
    axle: Int,
): String {
    val fixed = state.level.fixedAt(axle)
    val size = state.gearAt(axle) ?: return stringResource(Res.string.axle_free)
    val sizeName = stringResource(size.label)
    return when (fixed?.role) {
        null -> stringResource(Res.string.gear_player, sizeName)
        Role.CRANK -> stringResource(Res.string.gear_crank)
        Role.BELL -> stringResource(Res.string.gear_bell)
        Role.FIXED -> stringResource(Res.string.gear_fixed, sizeName)
        Role.RUSTED -> stringResource(Res.string.gear_rusted, sizeName)
    }
}

/** Nom d'un atelier de la campagne. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté de la campagne. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.BELTS -> Res.string.feature_belts
            Feature.RUSTED -> Res.string.feature_rusted
            Feature.TWO_BELLS -> Res.string.feature_two_bells
            Feature.CROSSED -> Res.string.feature_crossed
        }

/** Titres de victoire : ils tournent d'un niveau à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
