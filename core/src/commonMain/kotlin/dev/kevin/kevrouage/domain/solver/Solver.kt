package dev.kevin.kevrouage.domain.solver

import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Mechanism
import dev.kevin.kevrouage.domain.rules.Rules

enum class Verdict { WINNABLE, DEAD, UNKNOWN }

/** Résultat d'une recherche : verdict, et les gestes qui gagnent (les moins nombreux) si c'est possible. */
data class Solution(
    val verdict: Verdict,
    val moves: List<Action> = emptyList(),
    val nodes: Int = 0,
)

/** Analyse d'un niveau : nombre de roues de la solution ([par]) et nombre de solutions de cette taille. */
data class Analysis(
    val verdict: Verdict,
    val par: Int,
    val solutions: Int,
    val nodes: Int,
    val moves: List<Action>,
)

/**
 * Solveur : recherche en largeur sur les roues à poser. Une solution la plus courte n'utilise que des
 * roues entraînées (une roue qui ne tourne pas ne sert à rien), et ajouter une roue ne fait jamais
 * disparaître un blocage : on n'essaie donc que des roues qui engrènent avec ce qui tourne déjà, et on
 * abandonne toute planche coincée. Sert à vérifier les niveaux (gagnables, solution unique), à donner
 * un indice qui s'explique et à signaler qu'on ne peut plus finir sans retirer une roue.
 */
object Solver {
    const val DEFAULT_BUDGET = 40_000

    /** Plus courte suite de gestes gagnante depuis [state], en retirant au besoin des roues mal placées. */
    fun solve(
        state: GameState,
        budget: Int = DEFAULT_BUDGET,
    ): Solution {
        if (state.status == Status.WON) return Solution(Verdict.WINNABLE)
        if (state.status == Status.LOST) return Solution(Verdict.DEAD)
        val direct = extend(state, budget)
        if (direct.verdict != Verdict.DEAD) return direct
        var nodes = direct.nodes
        var best: Solution? = null
        for (axle in state.placed.indices) {
            if (state.placed[axle] == null) continue
            val after = (Rules.apply(state, Action.Remove(axle)) as? MoveResult.Moved)?.state ?: continue
            if (after.status != Status.PLAYING) continue
            val found = extend(after, budget)
            nodes += found.nodes
            if (found.verdict == Verdict.WINNABLE && (best == null || found.moves.size + 1 < best.moves.size)) {
                best = Solution(Verdict.WINNABLE, listOf(Action.Remove(axle)) + found.moves)
            }
        }
        return best?.copy(nodes = nodes) ?: rebuild(state, budget, nodes)
    }

    /** Dernier recours : retirer ce qui n'est pas dans la solution de référence, puis la poser. */
    private fun rebuild(
        state: GameState,
        budget: Int,
        spent: Int,
    ): Solution {
        val reference = analyse(state.level, budget, countAll = false)
        if (reference.verdict != Verdict.WINNABLE) return Solution(reference.verdict, nodes = spent + reference.nodes)
        val target = arrayOfNulls<GearSize>(state.placed.size)
        reference.moves.filterIsInstance<Action.Place>().forEach { target[it.axle] = it.size }
        val removals =
            state.placed.indices
                .filter { state.placed[it] != null && state.placed[it] != target[it] }
                .map { Action.Remove(it) }
        val placements = reference.moves.filterIsInstance<Action.Place>().filter { state.placed[it.axle] != it.size }
        return Solution(Verdict.WINNABLE, removals + placements, spent + reference.nodes)
    }

    /** Plus courte suite de roues à ajouter depuis [state], sans rien retirer. DEAD : impossible sans retirer. */
    fun extend(
        state: GameState,
        budget: Int = DEFAULT_BUDGET,
    ): Solution {
        if (state.status == Status.WON) return Solution(Verdict.WINNABLE)
        if (state.status == Status.LOST) return Solution(Verdict.DEAD)
        val search = Search(state.level, budget, countAll = false, ignoreWant = false)
        val result = search.run(state.placed)
        return Solution(result.verdict, result.moves, search.nodes)
    }

    /**
     * Analyse le niveau depuis la planche vide : nombre minimal de roues et nombre de solutions de cette
     * taille (si [countAll]). [ignoreWant] oublie les sens imposés (sert à expliquer un indice).
     */
    fun analyse(
        level: Level,
        budget: Int = DEFAULT_BUDGET,
        countAll: Boolean = true,
        ignoreWant: Boolean = false,
    ): Analysis {
        val start = Rules.initial(level)
        if (start.status != Status.PLAYING) return Analysis(Verdict.DEAD, 0, 0, 0, emptyList())
        val search = Search(level, budget, countAll, ignoreWant)
        val result = search.run(start.placed)
        return Analysis(result.verdict, result.moves.size, result.wins, search.nodes, result.moves)
    }

    private class Result(
        val verdict: Verdict,
        val moves: List<Action> = emptyList(),
        val wins: Int = 0,
    )

    private class Search(
        private val level: Level,
        private val budget: Int,
        private val countAll: Boolean,
        private val ignoreWant: Boolean,
    ) {
        var nodes = 0
        private val parent = HashMap<Long, Long>()
        private val via = HashMap<Long, Action.Place>()

        fun run(start: List<GearSize?>): Result {
            val root = key(start)
            parent[root] = root
            var frontier = listOf(root)
            while (frontier.isNotEmpty()) {
                val next = ArrayList<Long>()
                val wins = ArrayList<Long>()
                for (k in frontier) {
                    if (!expand(k, next, wins)) return Result(Verdict.UNKNOWN)
                    if (wins.isNotEmpty() && !countAll) return Result(Verdict.WINNABLE, path(wins.first()), 1)
                }
                if (wins.isNotEmpty()) return Result(Verdict.WINNABLE, path(wins.first()), wins.size)
                frontier = next
            }
            return Result(Verdict.DEAD)
        }

        /** Ajoute à [next] les planches à une roue de plus, à [wins] celles qui gagnent ; faux si le budget est épuisé. */
        private fun expand(
            k: Long,
            next: MutableList<Long>,
            wins: MutableList<Long>,
        ): Boolean {
            val placed = decode(k)
            val gears = Mechanism.gears(level, placed)
            val motion = Mechanism.motion(level, placed)
            for (axle in gears.indices) {
                if (gears[axle] != null) continue
                for (size in GearSize.entries) {
                    if (!candidate(placed, gears, motion.spins, axle, size)) continue
                    val child = k or (size.ordinal + 1L shl (axle * 2))
                    if (child in parent) continue
                    parent[child] = k
                    via[child] = Action.Place(axle, size)
                    if (++nodes > budget) return false
                    when (outcome(decode(child))) {
                        Status.WON -> wins += child
                        Status.PLAYING -> next += child
                        Status.LOST -> Unit
                    }
                    if (wins.isNotEmpty() && !countAll) return true
                }
            }
            return true
        }

        /** Une roue [size] reste dans la boîte, tient sur [axle] sans heurter, et engrène avec ce qui tourne. */
        private fun candidate(
            placed: List<GearSize?>,
            gears: List<GearSize?>,
            spins: List<*>,
            axle: Int,
            size: GearSize,
        ): Boolean =
            level.trayCount(size) - placed.count { it == size } > 0 &&
                driven(gears, spins, axle, size) &&
                Mechanism.obstacle(level, gears, axle, size) < 0

        /** La roue [size] posée sur [axle] engrène avec une roue qui tourne. */
        private fun driven(
            gears: List<GearSize?>,
            spins: List<*>,
            axle: Int,
            size: GearSize,
        ): Boolean =
            gears.indices.any { b ->
                val g = gears[b]
                g != null && spins[b] != null && Mechanism.meshes(level.axles[axle], size, level.axles[b], g)
            }

        private fun outcome(placed: List<GearSize?>): Status {
            val state = Rules.evaluate(level, placed)
            if (!ignoreWant || state.motion.jam != null) return state.status
            return if (level.bells.all { state.motion.spins[it.axle] != null }) Status.WON else Status.PLAYING
        }

        private fun path(end: Long): List<Action> {
            val list = ArrayList<Action>()
            var k = end
            while (parent[k] != k) {
                list += via.getValue(k)
                k = parent.getValue(k)
            }
            return list.reversed()
        }

        private fun key(placed: List<GearSize?>): Long {
            var k = 0L
            placed.forEachIndexed { i, s -> if (s != null) k = k or (s.ordinal + 1L shl (i * 2)) }
            return k
        }

        private fun decode(k: Long): List<GearSize?> =
            List(level.axles.size) { i ->
                val v = ((k shr (i * 2)) and MASK).toInt()
                if (v == 0) null else GearSize.entries[v - 1]
            }
    }

    private const val MASK = 3L
}
