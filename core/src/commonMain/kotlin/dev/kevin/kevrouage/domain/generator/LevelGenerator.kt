package dev.kevin.kevrouage.domain.generator

import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.domain.solver.Solver
import dev.kevin.kevrouage.domain.solver.Verdict
import dev.kevin.kit.random.Mulberry32

/**
 * Générateur de niveaux reproductible (même graine, même niveau). Il trace d'abord un vrai chemin de
 * roues de la manivelle à la cloche (une courroie au passage, parfois une deuxième cloche), plante
 * ensuite des axes leurres et des roues rouillées qui guettent, puis ne garde le niveau que si le
 * solveur confirme : gagnable, avec une seule solution la plus courte, de la taille prévue.
 */
object LevelGenerator {
    private const val ATTEMPTS = 400
    const val ANALYSIS_BUDGET = 60_000

    fun generate(
        params: GenParams,
        seed: Long,
    ): Level {
        require(params.chain >= 1 && params.helpers < params.chain + params.branch) { "Chemin trop court" }
        val rng = Mulberry32(seed)
        repeat(ATTEMPTS) {
            val draft = Draft(params, rng).build() ?: return@repeat
            if (accepts(draft, params)) return draft.level
        }
        error("Aucun niveau pour $params (graine $seed)")
    }

    private fun accepts(
        draft: Draft.Result,
        params: GenParams,
    ): Boolean {
        val level = draft.level
        if (Rules.validate(level) != null) return false
        if (Rules.evaluate(level, draft.solution).status != Status.WON) return false
        val analysis = Solver.analyse(level, ANALYSIS_BUDGET)
        return analysis.verdict == Verdict.WINNABLE && analysis.solutions == 1 && analysis.par == params.planned
    }

    /** Vecteurs entiers de longueur exacte [length] (engrènements possibles entre deux axes). */
    internal fun vectors(length: Int): List<Pair<Int, Int>> = VECTORS.getValue(length)

    private val VECTORS: Map<Int, List<Pair<Int, Int>>> =
        (2 * GearSize.SMALL.radius..2 * GearSize.MAX_RADIUS).associateWith { s ->
            (-s..s).flatMap { dx -> (-s..s).map { dy -> dx to dy } }.filter { (dx, dy) -> dx * dx + dy * dy == s * s }
        }
}
