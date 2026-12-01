package dev.kevin.kevrouage.domain

import dev.kevin.kevrouage.BELTED
import dev.kevin.kevrouage.L
import dev.kevin.kevrouage.LINE
import dev.kevin.kevrouage.M
import dev.kevin.kevrouage.S
import dev.kevin.kevrouage.TRIANGLE
import dev.kevin.kevrouage.axles
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.Belt
import dev.kevin.kevrouage.domain.model.FixedGear
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.LossReason
import dev.kevin.kevrouage.domain.model.MoveEvent
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.model.PreviewKind
import dev.kevin.kevrouage.domain.model.Refusal
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.model.Spin
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Mechanism
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.place
import dev.kevin.kevrouage.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    @Test
    fun `deux roues engrenent a la somme exacte de leurs rayons - se heurtent en deca`() {
        val (a, b, c) = axles(0 to 0, 3 to 4, 0 to 4)
        assertTrue(Mechanism.meshes(a, S, b, M))
        assertTrue(!Mechanism.collides(a, S, b, M))
        assertTrue(Mechanism.collides(a, S, c, M))
        assertTrue(Mechanism.meshes(a, S, c, S))
        assertEquals(25, Mechanism.distance2(a, b))
    }

    @Test
    fun `au depart rien n'est pose et la cloche est immobile`() {
        val start = Rules.initial(LINE)
        assertEquals(Status.PLAYING, start.status)
        assertEquals(Spin.CW, start.motion.spins[0])
        assertNull(start.motion.spins[2])
        assertEquals(1, start.inTray(M))
        assertEquals(0, start.placedCount)
    }

    @Test
    fun `chaque engrenement inverse le sens et la vitesse suit les rayons`() {
        val won = Rules.initial(LINE).play(place(1, M))
        assertEquals(Status.WON, won.status)
        assertEquals(listOf(Spin.CW, Spin.CCW, Spin.CW), won.motion.spins)
        assertEquals(-1.0, won.motion.rates[1])
        assertEquals(1.5, won.motion.rates[2])
        assertEquals(listOf(-1, 0, 1), won.motion.parents)
        assertTrue(won.rings(2))
        assertTrue(!won.rings(0))
    }

    @Test
    fun `une roue qui ne touche rien reste immobile`() {
        val state = Rules.initial(LINE).play(place(1, S))
        assertEquals(Status.PLAYING, state.status)
        assertNull(state.motion.spins[1])
        assertEquals(0, state.inTray(S))
        assertEquals(S, state.gearAt(1))
    }

    @Test
    fun `poser joue la cloche - retirer et deplacer rendent la roue`() {
        val placed = Rules.apply(Rules.initial(LINE), place(1, M))
        assertIs<MoveResult.Moved>(placed)
        assertEquals(listOf(MoveEvent.Placed(1, M), MoveEvent.Rang(2, true)), placed.events)
        val idle = Rules.initial(LINE).play(place(1, S))
        val removed = Rules.apply(idle, Action.Remove(1)) as MoveResult.Moved
        assertEquals(listOf(MoveEvent.Removed(1, S)), removed.events)
        assertEquals(1, removed.state.inTray(S))
        val swapped = Rules.apply(idle, place(1, M)) as MoveResult.Moved
        assertEquals(MoveEvent.Removed(1, S), swapped.events.first())
        assertEquals(Status.WON, swapped.state.status)
    }

    @Test
    fun `deplacer une roue d'un axe a l'autre`() {
        val level =
            LINE.copy(
                axles =
                    LINE.axles +
                        dev.kevin.kevrouage.domain.model
                            .Axle(3, 6, 6),
                tray = listOf(M),
            )
        val idle = Rules.initial(level).play(place(3, M))
        assertEquals(Status.PLAYING, idle.status)
        val moved = Rules.apply(idle, Action.Move(3, 1)) as MoveResult.Moved
        assertEquals(listOf(MoveEvent.Removed(3, M), MoveEvent.Placed(1, M), MoveEvent.Rang(2, true)), moved.events)
        assertEquals(Status.WON, moved.state.status)
        assertEquals(MoveResult.Refused(2, Refusal.FIXED), Rules.apply(idle, Action.Move(3, 2)))
        assertEquals(MoveResult.Ignored, Rules.apply(idle, Action.Move(1, 3)))
        assertEquals(MoveResult.Ignored, Rules.apply(idle, Action.Move(3, 3)))
        val crowded = Level(axles(0 to 0, 4 to 0, 0 to 8, 9 to 9), LINE.fixed, listOf(L))
        val far = Rules.initial(crowded).play(place(3, L))
        assertEquals(MoveResult.Refused(1, Refusal.COLLIDES, 0), Rules.apply(far, Action.Move(3, 1)))
    }

    @Test
    fun `gestes refuses - roue fixe - boite vide - collision`() {
        val start = Rules.initial(LINE)
        assertEquals(MoveResult.Refused(0, Refusal.FIXED), Rules.apply(start, place(0, S)))
        assertEquals(MoveResult.Refused(2, Refusal.FIXED), Rules.apply(start, Action.Remove(2)))
        assertEquals(MoveResult.Refused(1, Refusal.NO_GEAR), Rules.apply(start, place(1, L)))
        val crowded = Level(axles(0 to 0, 4 to 0, 0 to 8), LINE.fixed, listOf(L))
        assertEquals(MoveResult.Refused(1, Refusal.COLLIDES, 0), Rules.apply(Rules.initial(crowded), place(1, L)))
        assertEquals(MoveResult.Ignored, Rules.apply(start, Action.Remove(1)))
        assertEquals(MoveResult.Ignored, Rules.apply(start, place(9, S)))
        assertEquals(MoveResult.Ignored, Rules.apply(start, Action.Remove(-1)))
        assertEquals(MoveResult.Ignored, Rules.apply(start, Action.Move(0, 9)))
        val same = start.play(place(1, S))
        assertEquals(MoveResult.Ignored, Rules.apply(same, place(1, S)))
    }

    @Test
    fun `une boucle impaire coince tout`() {
        val jammed = Rules.initial(TRIANGLE).play(place(2, S))
        assertEquals(Status.LOST, jammed.status)
        assertEquals(LossReason.LOOP, jammed.loss)
        val jam = assertNotNull(jammed.motion.jam)
        assertEquals(setOf(0, 1, 2, 3), jam.axles)
        assertTrue(jammed.motion.spins.all { it == null })
        assertEquals(MoveResult.Ignored, Rules.apply(jammed, place(4, S)))
    }

    @Test
    fun `une courroie croisee inverse le sens - une roue rouillee coince`() {
        val start = Rules.initial(BELTED)
        assertEquals(Spin.CCW, start.motion.spins[1])
        assertEquals(Spin.CW, start.motion.spins[2])
        val won = start.play(place(6, M))
        assertEquals(Status.WON, won.status)
        assertEquals(Spin.CW, won.motion.spins[3])
        val rusted = start.play(place(4, M))
        assertEquals(LossReason.RUSTED, rusted.loss)
        assertEquals(5, rusted.motion.jam?.culprit)
        val open = BELTED.copy(belts = listOf(Belt(1, 2)))
        val wrong = Rules.initial(open).play(place(6, M))
        assertEquals(LossReason.WRONG_WAY, wrong.loss)
    }

    @Test
    fun `l'apercu dit ce que donnerait le geste avant de lacher`() {
        val start = Rules.initial(TRIANGLE)
        assertEquals(PreviewKind.JAMS, Rules.preview(start, place(2, S)).kind)
        val rings = Rules.preview(start, place(4, S))
        assertEquals(PreviewKind.RINGS, rings.kind)
        assertEquals(Spin.CW, rings.spin)
        assertEquals(PreviewKind.IDLE, Rules.preview(Rules.initial(LINE), place(1, S)).kind)
        assertEquals(PreviewKind.IDLE, Rules.preview(start, Action.Remove(2)).kind)
        assertEquals(PreviewKind.IDLE, Rules.preview(start, place(0, S)).kind)
        val crowded = Level(axles(0 to 0, 4 to 0, 0 to 8), LINE.fixed, listOf(L))
        val blocked = Rules.preview(Rules.initial(crowded), place(1, L))
        assertEquals(PreviewKind.COLLIDES, blocked.kind)
        assertEquals(0, blocked.other)
        val wrong = Rules.preview(Rules.initial(BELTED.copy(belts = listOf(Belt(1, 2)))), place(6, M))
        assertEquals(PreviewKind.WRONG_WAY, wrong.kind)
        val turns = Rules.preview(Rules.initial(BELTED), Action.Move(4, 6))
        assertEquals(PreviewKind.IDLE, turns.kind)
        val chain = Level(axles(0 to 12, 0 to 6, 0 to 0, 6 to 6), LINE.fixed.map { if (it.axle == 2) it.copy(axle = 3) else it }, listOf(M))
        assertEquals(PreviewKind.TURNS, Rules.preview(Rules.initial(chain), place(1, M)).kind)
    }

    @Test
    fun `les niveaux incoherents sont reperes`() {
        assertNull(Rules.validate(LINE))
        assertNull(Rules.validate(BELTED))
        val bell = FixedGear(2, S, Role.BELL)
        val crank = FixedGear(0, M, Role.CRANK)
        val cases =
            listOf(
                LINE.copy(axles = axles(0 to 12, 0 to 6, 0 to 6)),
                LINE.copy(
                    axles =
                        axles(0 to 12, 0 to 6) +
                            dev.kevin.kevrouage.domain.model
                                .Axle(5, 0, 0),
                ),
                LINE.copy(fixed = listOf(bell)),
                LINE.copy(fixed = listOf(crank)),
                LINE.copy(fixed = listOf(crank, bell, FixedGear(7, S, Role.FIXED))),
                LINE.copy(belts = listOf(Belt(0, 1))),
                LINE.copy(fixed = listOf(crank, bell, FixedGear(1, L, Role.FIXED))),
                LINE.copy(fixed = listOf(crank, bell, FixedGear(1, M, Role.FIXED))),
                LINE.copy(
                    axles =
                        List(Level.MAX_AXLES + 1) {
                            dev.kevin.kevrouage.domain.model
                                .Axle(it, it * 10, 0)
                        },
                ),
            )
        cases.forEach { assertNotNull(Rules.validate(it), "$it") }
    }

    @Test
    fun `les codes de geste font l'aller retour`() {
        val actions = listOf(place(3, L), place(0, S), Action.Remove(12), Action.Move(4, 0), Action.Move(0, 29))
        actions.forEach { assertEquals(it, Action.decode(it.code)) }
        listOf(0, 10_003, 20_101, 40_000, -5).forEach { assertNull(Action.decode(it)) }
    }
}
