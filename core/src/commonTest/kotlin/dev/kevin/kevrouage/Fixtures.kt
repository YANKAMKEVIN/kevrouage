package dev.kevin.kevrouage

import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.Axle
import dev.kevin.kevrouage.domain.model.Belt
import dev.kevin.kevrouage.domain.model.FixedGear
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.model.Progress
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.model.Spin
import dev.kevin.kevrouage.domain.repository.ProgressRepository
import dev.kevin.kevrouage.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

fun axles(vararg points: Pair<Int, Int>): List<Axle> = points.mapIndexed { i, (x, y) -> Axle(i, x, y) }

val S = GearSize.SMALL
val M = GearSize.MEDIUM
val L = GearSize.LARGE

/** Une ligne droite : manivelle (0), un axe libre (1), une cloche (2). Une moyenne au milieu suffit. */
val LINE =
    Level(
        axles(0 to 12, 0 to 6, 0 to 1),
        listOf(FixedGear(0, M, Role.CRANK), FixedGear(2, S, Role.BELL)),
        listOf(S, M),
    )

/**
 * Le piège du triangle : manivelle (0) et roue fixée (1) engrènent ; une petite en (2) les touche toutes
 * les deux (boucle impaire). La cloche (3) se rejoint par (4).
 */
val TRIANGLE =
    Level(
        axles(8 to 20, 8 to 14, 12 to 17, 16 to 14, 12 to 11),
        listOf(FixedGear(0, M, Role.CRANK), FixedGear(1, M, Role.FIXED), FixedGear(3, M, Role.BELL)),
        listOf(S, S),
    )

/**
 * Une courroie croisée relie les poulies (1) et (2) ; une moyenne en (6) mène à la cloche (3), qui veut
 * tourner dans le sens horaire. Une roue rouillée (5) guette l'axe (4), voisin de la manivelle.
 */
val BELTED =
    Level(
        axles(0 to 20, 0 to 14, 12 to 14, 12 to 3, 6 to 20, 6 to 26, 12 to 8),
        listOf(
            FixedGear(0, M, Role.CRANK),
            FixedGear(1, M, Role.FIXED),
            FixedGear(2, M, Role.FIXED),
            FixedGear(3, S, Role.BELL, want = Spin.CW),
            FixedGear(5, M, Role.RUSTED),
        ),
        listOf(M),
        belts = listOf(Belt(1, 2, crossed = true)),
    )

fun GameState.play(vararg actions: Action): GameState = actions.fold(this) { s, a -> (Rules.apply(s, a) as MoveResult.Moved).state }

fun place(
    axle: Int,
    size: GearSize,
) = Action.Place(axle, size)
