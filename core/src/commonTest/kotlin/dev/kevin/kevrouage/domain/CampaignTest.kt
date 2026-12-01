package dev.kevin.kevrouage.domain

import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.domain.campaign.Daily
import dev.kevin.kevrouage.domain.campaign.Feature
import dev.kevin.kevrouage.domain.campaign.Lesson
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.LossReason
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.domain.solver.Solver
import dev.kevin.kevrouage.domain.solver.Verdict
import dev.kevin.kevrouage.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    @Test
    fun `les 60 niveaux sont coherents - gagnables et a solution unique`() {
        for (n in 1..Campaign.LEVELS) {
            val level = Campaign.level(n)
            assertNull(Rules.validate(level), "niveau $n : ${Rules.validate(level)}")
            val analysis = Solver.analyse(level)
            assertEquals(Verdict.WINNABLE, analysis.verdict, "niveau $n")
            assertEquals(1, analysis.solutions, "niveau $n : plusieurs solutions")
            val end = analysis.moves.fold(Rules.initial(level)) { s, a -> s.play(a) }
            assertEquals(Status.WON, end.status, "niveau $n")
        }
    }

    @Test
    fun `la difficulte monte d'atelier en atelier`() {
        val pars = (1..Campaign.LEVELS).map { Solver.analyse(Campaign.level(it)).par }
        val axles = (1..Campaign.LEVELS).map { Campaign.level(it).axles.size }
        val byStage = (0 until Campaign.STAGES).map { s -> pars.subList(s * Campaign.STAGE, (s + 1) * Campaign.STAGE).average() }
        val axlesByStage = (0 until Campaign.STAGES).map { s -> axles.subList(s * Campaign.STAGE, (s + 1) * Campaign.STAGE).average() }
        assertTrue(byStage.zipWithNext().all { (a, b) -> b >= a - 0.5 }, "roues par atelier : $byStage")
        assertTrue(axlesByStage.last() > axlesByStage.first() * 2, "axes par atelier : $axlesByStage")
        assertTrue(byStage.last() >= 4.5, "fin de campagne trop facile : $byStage")
        // Chaque niveau corsé demande plus que le niveau qui le précède.
        (1..Campaign.LEVELS).filter { Campaign.isHard(it) }.forEach { assertTrue(pars[it - 1] > pars[it - 2], "niveau corsé $it") }
    }

    @Test
    fun `le niveau 1 se gagne en un geste - chaque lecon pose sa regle`() {
        val one = Campaign.level(1)
        assertEquals(listOf(Action.Place(1, one.tray.single())), Solver.solve(Rules.initial(one)).moves)
        assertEquals(Status.WON, Rules.initial(one).play(Action.Place(1, one.tray.single())).status)
        // Niveau 2 : la petite roue ne suffit pas, la grande oui.
        val two = Campaign.level(2)
        assertEquals(Status.PLAYING, Rules.initial(two).play(Action.Place(1, two.tray.first())).status)
        // Niveau 3 : le chemin court fait sonner la cloche à l'envers.
        val three = Campaign.level(3)
        assertEquals(LossReason.WRONG_WAY, Rules.initial(three).play(Action.Place(1, three.tray[1])).loss)
        assertEquals(2, Solver.analyse(three).par)
        // Niveau 4 : la petite au plus près coince tout.
        val four = Campaign.level(4)
        assertEquals(LossReason.LOOP, Rules.initial(four).play(Action.Place(2, four.tray.first())).loss)
        assertEquals(listOf(Lesson.PLACE, Lesson.SIZES, Lesson.DIRECTION, Lesson.JAM), (1..4).map { Campaign.lesson(it) })
        assertNull(Campaign.lesson(5))
    }

    @Test
    fun `les nouveautes arrivent a leur niveau et pas avant`() {
        fun has(
            n: Int,
            test: (dev.kevin.kevrouage.domain.model.Level) -> Boolean,
        ) = test(Campaign.level(n))
        assertTrue((1 until Feature.BELTS.level).none { has(it) { l -> l.belts.isNotEmpty() } })
        assertTrue(has(Feature.BELTS.level) { it.belts.isNotEmpty() })
        assertTrue((1 until Feature.RUSTED.level).none { has(it) { l -> l.fixed.any { f -> f.role == Role.RUSTED } } })
        assertTrue(has(Feature.RUSTED.level) { l -> l.fixed.any { it.role == Role.RUSTED } })
        assertTrue((1 until Feature.TWO_BELLS.level).none { has(it) { l -> l.bells.size > 1 } })
        assertTrue(has(Feature.TWO_BELLS.level) { it.bells.size == 2 })
        assertTrue((1 until Feature.CROSSED.level).none { has(it) { l -> l.belts.any { b -> b.crossed } } })
        assertTrue(has(Feature.CROSSED.level) { l -> l.belts.any { it.crossed } })
        assertEquals(Feature.BELTS, Campaign.unlockedAt(11))
        assertNull(Campaign.unlockedAt(12))
    }

    @Test
    fun `ateliers - niveaux corses et coffres`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(500))
        assertTrue(listOf(10, 15, 20, 60).all { Campaign.isHard(it) })
        assertTrue(listOf(5, 11, 59).none { Campaign.isHard(it) })
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(0, Campaign.chests(9))
        assertEquals(6, Campaign.chests(80))
        assertFailsWith<IllegalArgumentException> { Campaign.level(0) }
    }

    @Test
    fun `apres la campagne - l'atelier continue sans fin`() {
        for (n in Campaign.LEVELS + 1..Campaign.LEVELS + 3) {
            val level = Campaign.level(n)
            assertEquals(1, Solver.analyse(level).solutions)
        }
        assertEquals(Campaign.level(61), Campaign.level(61))
    }

    @Test
    fun `le mecanisme du jour est le meme pour tous et fait grandir une serie`() {
        assertEquals(Daily.level(20_000), Daily.level(20_000))
        assertTrue(Daily.level(20_000) != Daily.level(20_001))
        for (day in 20_000L..20_006L) assertEquals(1, Solver.analyse(Daily.level(day)).solutions)
        assertEquals(4, Daily.nextStreak(11, 10, 3))
        assertEquals(3, Daily.nextStreak(10, 10, 3))
        assertEquals(1, Daily.nextStreak(15, 10, 3))
        assertEquals(3, Daily.liveStreak(11, 10, 3))
        assertEquals(0, Daily.liveStreak(12, 10, 3))
    }
}
