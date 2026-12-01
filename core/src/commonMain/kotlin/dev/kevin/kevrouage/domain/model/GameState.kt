package dev.kevin.kevrouage.domain.model

enum class Status { PLAYING, WON, LOST }

/** Pourquoi la partie est perdue. */
enum class LossReason {
    /** Les roues forment une boucle impaire : deux voisines devraient tourner dans le même sens. */
    LOOP,

    /** Une roue rouillée est entraînée : elle ne tourne pas, tout se coince. */
    RUSTED,

    /** Une cloche tourne dans le mauvais sens. */
    WRONG_WAY,
}

/** Pourquoi la transmission se coince. */
data class Jam(
    val cause: LossReason,
    /** Axes du bloc coincé (tout ce que la manivelle touche). */
    val axles: Set<Int>,
    /** Axe à montrer : la roue rouillée, ou celle où les sens se contredisent. */
    val culprit: Int,
)

/**
 * Ce qui tourne sur la planche : le sens de chaque axe (`null` s'il est immobile), sa vitesse en tours
 * par tour de manivelle (signée), et l'axe qui l'entraîne (pour caler les dents à l'écran).
 */
data class Motion(
    val spins: List<Spin?>,
    val rates: List<Double>,
    val parents: List<Int>,
    val jam: Jam? = null,
) {
    fun turning(axle: Int): Boolean = spins.getOrNull(axle) != null
}

/**
 * État d'une partie : les roues posées par le joueur ([placed], une case par axe, `null` si libre)
 * et ce qui en découle (transmission, issue).
 */
data class GameState(
    val level: Level,
    val placed: List<GearSize?>,
    val motion: Motion,
    val status: Status,
    val loss: LossReason? = null,
) {
    /** Roue sur l'axe [axle] : posée d'avance ou par le joueur. */
    fun gearAt(axle: Int): GearSize? = level.fixedAt(axle)?.size ?: placed.getOrNull(axle)

    /** Roues de taille [size] qui restent dans la boîte. */
    fun inTray(size: GearSize): Int = level.trayCount(size) - placed.count { it == size }

    /** Nombre de roues posées par le joueur. */
    val placedCount: Int get() = placed.count { it != null }

    /** La cloche [axle] tourne dans le bon sens. */
    fun rings(axle: Int): Boolean {
        val bell = level.fixedAt(axle) ?: return false
        val spin = motion.spins.getOrNull(axle) ?: return false
        return bell.role == Role.BELL && (bell.want == null || bell.want == spin)
    }
}

/** Un geste du joueur. */
sealed interface Action {
    /** Poser une roue de taille [size] sur l'axe [axle] (celle qui y était retourne dans la boîte). */
    data class Place(
        val axle: Int,
        val size: GearSize,
    ) : Action

    /** Rendre à la boîte la roue de l'axe [axle]. */
    data class Remove(
        val axle: Int,
    ) : Action

    /** Déplacer la roue de l'axe [from] vers l'axe [to]. */
    data class Move(
        val from: Int,
        val to: Int,
    ) : Action

    /** Code entier pour la sauvegarde. */
    val code: Int
        get() =
            when (this) {
                is Place -> PLACE * KIND + axle * SLOT + size.ordinal
                is Remove -> REMOVE * KIND + axle * SLOT
                is Move -> MOVE * KIND + from * SLOT + to
            }

    companion object {
        private const val PLACE = 1
        private const val REMOVE = 2
        private const val MOVE = 3
        private const val KIND = 10_000
        private const val SLOT = 100

        /** Relit un code de sauvegarde ; `null` s'il ne veut rien dire. */
        fun decode(code: Int): Action? {
            val a = code % KIND / SLOT
            val b = code % SLOT
            return when (code / KIND) {
                PLACE -> GearSize.entries.getOrNull(b)?.let { Place(a, it) }
                REMOVE -> if (b == 0) Remove(a) else null
                MOVE -> Move(a, b)
                else -> null
            }
        }
    }
}

/** Ce qu'un geste a changé, dans l'ordre (l'écran l'anime tel quel). */
sealed interface MoveEvent {
    data class Placed(
        val axle: Int,
        val size: GearSize,
    ) : MoveEvent

    data class Removed(
        val axle: Int,
        val size: GearSize,
    ) : MoveEvent

    /** La transmission se coince. */
    data class Jammed(
        val jam: Jam,
    ) : MoveEvent

    /** Une cloche se met à tourner : elle sonne si son sens est le bon ([right]). */
    data class Rang(
        val axle: Int,
        val right: Boolean,
    ) : MoveEvent
}

/** Pourquoi un geste est refusé. */
enum class Refusal {
    /** La roue heurterait une voisine trop proche. */
    COLLIDES,

    /** L'axe porte une roue posée d'avance. */
    FIXED,

    /** Plus de roue de cette taille dans la boîte. */
    NO_GEAR,
}

/** Résultat d'un geste. */
sealed interface MoveResult {
    data class Moved(
        val state: GameState,
        val events: List<MoveEvent>,
    ) : MoveResult

    /** Geste refusé sur l'axe [axle] ; [other] : l'axe de la roue gênante (collision), sinon -1. */
    data class Refused(
        val axle: Int,
        val reason: Refusal,
        val other: Int = -1,
    ) : MoveResult

    /** Geste sans objet (partie finie, axe inconnu). */
    data object Ignored : MoveResult
}

/** Ce que donnerait un geste, montré avant de lâcher la roue. */
enum class PreviewKind { TURNS, IDLE, COLLIDES, JAMS, WRONG_WAY, RINGS }

data class Preview(
    val kind: PreviewKind,
    /** Sens qu'aurait la roue posée (si elle tourne). */
    val spin: Spin? = null,
    /** Roue gênante (collision) ou fautive (blocage), sinon -1. */
    val other: Int = -1,
)
