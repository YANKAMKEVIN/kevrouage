package dev.kevin.kevrouage.game

import dev.kevin.kevrouage.domain.campaign.Feature
import dev.kevin.kevrouage.domain.campaign.Lesson
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.LossReason
import dev.kevin.kevrouage.domain.model.Refusal
import dev.kevin.kevrouage.domain.session.Hint

/** Ce qu'on joue : un niveau de la campagne, ou le mécanisme du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Niveaux restants avant le prochain coffre (campagne seulement). */
        val toChest: Int,
        /** Atelier dont le coffre vient de s'ouvrir, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après ce mécanisme du jour, ou 0 dans la campagne. */
        val streak: Int,
        /** Gestes joués et nombre de roues de la solution la plus courte. */
        val moves: Int = 0,
        val par: Int = 0,
    ) : Overlay

    data class Lost(
        val reason: LossReason,
    ) : Overlay
}

/** Un geste refusé : l'écran montre pourquoi (et la roue gênante s'il y en a une). */
data class RefusedTap(
    val axle: Int,
    val reason: Refusal,
    val other: Int,
    /** Change à chaque refus, pour rejouer l'effet. */
    val stamp: Int,
)

/** Ce que montre la main du tutoriel : une case de la boîte, ou un axe. */
sealed interface Pointer {
    data class AtTray(
        val size: GearSize,
    ) : Pointer

    data class AtAxle(
        val axle: Int,
    ) : Pointer
}

data class GameUiState(
    val mode: GameMode,
    val game: GameState,
    /** Taille de roue choisie dans la boîte (posée au prochain toucher sur un axe libre). */
    val selected: GearSize? = null,
    val canUndo: Boolean = false,
    /** On ne peut plus finir sans retirer une roue : le bouton Annuler se signale. */
    val deadEnd: Boolean = false,
    val hint: Hint? = null,
    val refused: RefusedTap? = null,
    val lesson: Lesson? = null,
    val pointAt: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la campagne, annoncée sous le plateau. */
    val upcoming: Feature? = null,
    /** Roues de la solution la plus courte, et gestes joués. */
    val par: Int = 0,
    val moves: Int = 0,
    /** Élans de manivelle donnés à la main : change à chaque fois, pour relancer l'animation. */
    val turns: Int = 0,
)

sealed interface GameEvent {
    /** Toucher sur un axe : poser la roue choisie, retirer la sienne, ou lancer la manivelle. */
    data class AxleTapped(
        val axle: Int,
    ) : GameEvent

    /** Choisir une taille dans la boîte. */
    data class TrayTapped(
        val size: GearSize,
    ) : GameEvent

    /** Une roue glissée puis lâchée : posée, déplacée ou rendue à la boîte. */
    data class Dropped(
        val action: Action,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    fun place()

    fun remove()

    /** La manivelle donne un élan : cliquetis. */
    fun turn()

    /** Une cloche se met à tourner : elle sonne juste ([right]) ou fait un bruit de travers. */
    fun ring(right: Boolean)

    fun jam()

    fun refused()

    fun undo()

    fun hint()

    fun win()

    fun lose()

    object Silent : BoardFeedback {
        override fun place() = Unit

        override fun remove() = Unit

        override fun turn() = Unit

        override fun ring(right: Boolean) = Unit

        override fun jam() = Unit

        override fun refused() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
