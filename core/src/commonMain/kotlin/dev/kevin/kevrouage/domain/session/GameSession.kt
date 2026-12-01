package dev.kevin.kevrouage.domain.session

import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.domain.solver.Solver
import dev.kevin.kevrouage.domain.solver.Verdict

/** Partie en cours, telle qu'on la sauvegarde : les gestes joués (codes) et l'aide utilisée. */
data class SavedRun(
    val moves: List<Int> = emptyList(),
    val undos: Int = 0,
    val hints: Int = 0,
)

/**
 * Une partie sur un niveau : état courant, historique pour annuler (gratuit et illimité, même après
 * un échec), indices et décompte de l'aide utilisée pour les étoiles.
 */
class GameSession(
    val level: Level,
    /** Nombre de roues de la solution la plus courte (pour la troisième étoile). */
    val par: Int,
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()
    private val played = ArrayList<Action>()

    var state: GameState = Rules.initial(level)
        private set

    var undos: Int = saved.undos
        private set

    var hints: Int = saved.hints
        private set

    val moves: List<Action> get() = played.toList()

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    init {
        // Une sauvegarde abîmée s'arrête au premier geste impossible : la partie reste jouable.
        for (code in saved.moves) {
            val action = Action.decode(code) ?: break
            if (play(action) !is MoveResult.Moved) break
        }
    }

    fun play(action: Action): MoveResult {
        val result = Rules.apply(state, action)
        if (result is MoveResult.Moved) {
            history += state
            played += action
            state = result.state
        }
        return result
    }

    fun undo(): Boolean {
        if (!canUndo) return false
        state = history.removeAt(history.lastIndex)
        played.removeAt(played.lastIndex)
        undos++
        return true
    }

    fun restart() {
        history.clear()
        played.clear()
        state = Rules.initial(level)
        undos = 0
        hints = 0
    }

    fun snapshot(): SavedRun = SavedRun(played.map { it.code }, undos, hints)

    /** Vrai si l'on ne peut plus finir sans retirer une roue (`null` si la recherche n'a pas conclu). */
    fun isDeadEnd(budget: Int = Solver.DEFAULT_BUDGET): Boolean? =
        when (Solver.extend(state, budget).verdict) {
            Verdict.DEAD -> state.status == Status.PLAYING
            Verdict.WINNABLE -> false
            Verdict.UNKNOWN -> null
        }

    /** Compte un indice demandé (il coûte des étoiles). */
    fun useHint() {
        hints++
    }

    /** Demande un indice sur la position actuelle. */
    fun hint(budget: Int = Solver.DEFAULT_BUDGET): Hint {
        if (state.status != Status.PLAYING) return Hint.None
        useHint()
        return Hint.of(state, budget)
    }

    /** Étoiles d'une victoire : 3 sans aide ni détour (pas plus de gestes que de roues utiles), 2 sans indice, 1 sinon. */
    fun stars(): Int =
        when {
            hints == 0 && undos == 0 && played.size <= par -> 3
            hints == 0 -> 2
            else -> 1
        }
}
