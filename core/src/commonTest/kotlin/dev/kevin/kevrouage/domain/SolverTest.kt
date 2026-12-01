package dev.kevin.kevrouage.domain

import dev.kevin.kevrouage.BELTED
import dev.kevin.kevrouage.LINE
import dev.kevin.kevrouage.M
import dev.kevin.kevrouage.S
import dev.kevin.kevrouage.TRIANGLE
import dev.kevin.kevrouage.axles
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.domain.solver.Solver
import dev.kevin.kevrouage.domain.solver.Verdict
import dev.kevin.kevrouage.place
import dev.kevin.kevrouage.play
import kotlin.test.Test
import kotlin.test.assertEquals

class SolverTest {
    @Test
    fun `le solveur trouve la roue qui manque`() {
        val solution = Solver.solve(Rules.initial(LINE))
        assertEquals(Verdict.WINNABLE, solution.verdict)
        assertEquals(listOf(place(1, M)), solution.moves)
    }

    @Test
    fun `il evite le triangle qui coince et passe par l'autre axe`() {
        assertEquals(listOf(place(4, S)), Solver.solve(Rules.initial(TRIANGLE)).moves)
        val analysis = Solver.analyse(TRIANGLE)
        assertEquals(1, analysis.par)
        assertEquals(1, analysis.solutions)
    }

    @Test
    fun `il compte les solutions les plus courtes`() {
        val twin = Level(axles(0 to 12, 0 to 6, 0 to 1, 6 to 12, 6 to 7), LINE.fixed, listOf(M, M))
        // (3) touche la manivelle mais pas la cloche : une seule solution d'une roue.
        val analysis = Solver.analyse(twin)
        assertEquals(Verdict.WINNABLE, analysis.verdict)
        assertEquals(1, analysis.par)
        assertEquals(1, analysis.solutions)
        // En miroir : une petite à gauche ou à droite, deux solutions.
        val mirror = Level(axles(3 to 0, 0 to 4, 3 to 8, 6 to 4), LINE.fixed.map { it.copy(size = M) }, listOf(S, S))
        assertEquals(2, Solver.analyse(mirror).solutions)
    }

    @Test
    fun `sans retirer - on ne peut parfois plus finir - le solveur retire d'abord`() {
        val blocked = Rules.initial(LINE).play(place(1, S))
        assertEquals(Verdict.DEAD, Solver.extend(blocked).verdict)
        val solution = Solver.solve(blocked)
        assertEquals(listOf(Action.Remove(1), place(1, M)), solution.moves)
    }

    @Test
    fun `partie finie - budget epuise - niveau impossible`() {
        val won = Rules.initial(LINE).play(place(1, M))
        assertEquals(Verdict.WINNABLE, Solver.solve(won).verdict)
        assertEquals(Verdict.WINNABLE, Solver.extend(won).verdict)
        val lost = Rules.initial(TRIANGLE).play(place(2, S))
        assertEquals(Status.LOST, lost.status)
        assertEquals(Verdict.DEAD, Solver.solve(lost).verdict)
        assertEquals(Verdict.DEAD, Solver.extend(lost).verdict)
        assertEquals(Verdict.UNKNOWN, Solver.analyse(BELTED, budget = 0).verdict)
        val impossible = LINE.copy(tray = listOf(S))
        assertEquals(Verdict.DEAD, Solver.analyse(impossible).verdict)
        assertEquals(Verdict.DEAD, Solver.solve(Rules.initial(impossible)).verdict)
        assertEquals(Verdict.DEAD, Solver.analyse(LINE.copy(fixed = LINE.fixed.map { it.copy(size = M) })).verdict)
    }

    @Test
    fun `quand une seule roue retiree ne suffit pas - il repart de la solution de reference`() {
        // Deux roues mal placées : il faut les retirer toutes les deux.
        val fixed = LINE.fixed.map { if (it.axle == 2) it.copy(axle = 3) else it }
        val level = Level(axles(0 to 18, 0 to 12, 0 to 6, 0 to 1), fixed, listOf(S, S, M, M))
        val bad = Rules.initial(level).play(place(1, S), place(2, S))
        val solution = Solver.solve(bad)
        assertEquals(Verdict.WINNABLE, solution.verdict)
        val end = solution.moves.fold(bad) { s, a -> s.play(a) }
        assertEquals(Status.WON, end.status)
    }

    @Test
    fun `sens oublie - le chemin court suffit`() {
        val relaxed = Solver.analyse(BELTED.copy(belts = BELTED.belts.map { it.copy(crossed = false) }), ignoreWant = true)
        assertEquals(1, relaxed.par)
    }
}
