package dev.kevin.kevrouage.domain.session

import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.solver.Solver
import dev.kevin.kevrouage.domain.solver.Verdict

/** Pourquoi l'indice propose ce geste. */
enum class HintReason {
    /** Cette roue fait sonner la cloche. */
    RINGS,

    /** Elle reçoit le mouvement et le rapproche de la cloche. */
    TOWARD,

    /** Le chemin le plus court ferait tourner une cloche à l'envers : on passe ailleurs. */
    DIRECTION,

    /** Cette roue ne sert à rien là où elle est. */
    USELESS,

    /** Cette roue prend la place d'une roue utile. */
    IN_THE_WAY,
}

/** Un indice qui s'explique (il montre où et pourquoi, sans jouer à la place du joueur). */
sealed interface Hint {
    data class Place(
        val axle: Int,
        val size: GearSize,
        val reason: HintReason,
    ) : Hint

    data class Remove(
        val axle: Int,
        val reason: HintReason,
    ) : Hint

    /** La partie est perdue : il faut annuler. */
    data object Undo : Hint

    /** Recherche trop longue : pas d'indice sûr. */
    data object None : Hint

    companion object {
        /** Indice pour la position [state] : calcul pur, utilisable hors du fil principal. */
        fun of(
            state: GameState,
            budget: Int = Solver.DEFAULT_BUDGET,
        ): Hint {
            val solution = Solver.solve(state, budget)
            return when (solution.verdict) {
                Verdict.DEAD -> Undo
                Verdict.UNKNOWN -> None
                Verdict.WINNABLE -> solution.moves.firstOrNull()?.let { explain(state, it, solution.moves.size, budget) } ?: None
            }
        }

        private fun explain(
            state: GameState,
            move: Action,
            steps: Int,
            budget: Int,
        ): Hint =
            when (move) {
                is Action.Place -> {
                    val relaxed = Solver.analyse(state.level, budget, countAll = false, ignoreWant = true)
                    val reference = Solver.analyse(state.level, budget, countAll = false)
                    val reason =
                        when {
                            steps == 1 -> HintReason.RINGS
                            relaxed.verdict == Verdict.WINNABLE && relaxed.par < reference.par -> HintReason.DIRECTION
                            else -> HintReason.TOWARD
                        }
                    Place(move.axle, move.size, reason)
                }
                is Action.Remove -> {
                    val idle = !state.motion.turning(move.axle)
                    Remove(move.axle, if (idle) HintReason.USELESS else HintReason.IN_THE_WAY)
                }
                is Action.Move -> Remove(move.from, HintReason.IN_THE_WAY)
            }
    }
}
