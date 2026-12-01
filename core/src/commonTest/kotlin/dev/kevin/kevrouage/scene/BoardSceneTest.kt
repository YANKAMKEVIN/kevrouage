package dev.kevin.kevrouage.scene

import dev.kevin.kevrouage.LINE
import dev.kevin.kevrouage.M
import dev.kevin.kevrouage.S
import dev.kevin.kevrouage.TRIANGLE
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.place
import dev.kevin.kevrouage.play
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardSceneTest {
    private val timing = Timing()

    private fun moved(
        state: dev.kevin.kevrouage.domain.model.GameState,
        action: Action,
    ) = Rules.apply(state, action) as MoveResult.Moved

    @Test
    fun `poser une roue - elle rebondit - la manivelle donne un elan - la cloche sonne`() {
        val scene = BoardScene(LINE, timing)
        val start = Rules.initial(LINE)
        scene.reset(start)
        assertFalse(scene.animating(0))
        val move = moved(start, place(1, M))
        val cues = scene.apply(move.state, move.events, 1_000)
        assertEquals(listOf(CueKind.PLACE, CueKind.TURN, CueKind.RING), cues.map { it.kind })
        assertEquals(1_000 + timing.popMs / 2 + timing.ringMs, scene.resultAt)
        assertTrue(scene.animating(1_000))
        assertEquals(0f, scene.pose(1, 1_000).scale, 0.001f)
        assertEquals(1f, scene.pose(1, 1_000 + timing.popMs).scale, 0.001f)
        assertTrue(scene.bellSwing(2, 1_000 + timing.popMs / 2 + timing.ringMs / 10) != 0f)
        assertEquals(0f, scene.bellSwing(2, 999))
        assertTrue(scene.rangRight(2))
        // Pendant l'élan, la roue du milieu tourne en sens inverse de la manivelle, à la même vitesse.
        val t0 = 1_000L
        val t1 = 1_000L + timing.winRunMs / 2
        val crank = scene.pose(0, t1).angle - scene.pose(0, t0).angle
        val middle = scene.pose(1, t1).angle - scene.pose(1, t0).angle
        assertTrue(crank > 0f)
        assertEquals(-crank, middle, 0.001f)
        val bell = scene.pose(2, t1).angle - scene.pose(2, t0).angle
        assertEquals(crank * 1.5f, bell, 0.001f)
        assertFalse(scene.animating(1_000 + timing.winRunMs + 1))
    }

    @Test
    fun `les dents de deux roues qui engrenent tombent dans les creux`() {
        val scene = BoardScene(TRIANGLE, timing)
        val won = Rules.initial(TRIANGLE).play(place(4, S))
        scene.reset(won)
        for (t in listOf(0L, 500L)) {
            listOf(0 to 1, 1 to 4, 4 to 3).forEach { (a, b) -> assertMeshed(won, scene, a, b, t) }
        }
        scene.run(0)
        listOf(0 to 1, 1 to 4, 4 to 3).forEach { (a, b) -> assertMeshed(won, scene, a, b, timing.runMs / 3) }
    }

    private fun assertMeshed(
        state: dev.kevin.kevrouage.domain.model.GameState,
        scene: BoardScene,
        a: Int,
        b: Int,
        t: Long,
    ) {
        val pa = state.level.axles[a]
        val pb = state.level.axles[b]
        val ra = state.gearAt(a)!!.radius
        val rb = state.gearAt(b)!!.radius
        val phi = atan2((pb.y - pa.y).toDouble(), (pb.x - pa.x).toDouble())
        val pitch = 2 * PI / 5
        val u = ra * (scene.pose(a, t).angle - phi)
        val v = -rb * (scene.pose(b, t).angle - phi - PI)
        val gap = ((v - u) % pitch + pitch) % pitch
        assertTrue(abs(gap - pitch / 2) < 1e-3, "$a et $b mal calées : $gap")
    }

    @Test
    fun `un blocage fait trembler tout le bloc - sans elan`() {
        val scene = BoardScene(TRIANGLE, timing)
        val start = Rules.initial(TRIANGLE)
        scene.reset(start)
        val move = moved(start, place(2, S))
        val cues = scene.apply(move.state, move.events, 0)
        assertEquals(listOf(CueKind.PLACE, CueKind.JAM), cues.map { it.kind })
        assertEquals(timing.shakeMs, scene.resultAt)
        assertTrue(scene.pose(0, timing.shakeMs / 12).shake != 0f)
        assertEquals(0f, scene.pose(0, timing.shakeMs).shake)
        assertEquals(scene.pose(0, 0).angle, scene.pose(0, timing.runMs).angle)
    }

    @Test
    fun `retirer une roue l'efface - un refus la fait tressaillir`() {
        val scene = BoardScene(LINE, timing)
        val idle = Rules.initial(LINE).play(place(1, S))
        scene.reset(idle)
        val move = moved(idle, Action.Remove(1))
        assertEquals(listOf(CueKind.REMOVE), scene.apply(move.state, move.events, 0).map { it.kind })
        assertEquals(listOf(Ghost(1, S, 0.5f)), scene.ghosts(timing.removeMs / 2))
        assertTrue(scene.ghosts(timing.removeMs).isEmpty())
        scene.bump(0, 100)
        assertTrue(scene.animating(100 + timing.bumpMs - 1))
        assertTrue(scene.pose(0, 100 + timing.bumpMs / 12).shake != 0f)
    }

    @Test
    fun `une cloche a l'envers sonne faux`() {
        val three =
            dev.kevin.kevrouage.domain.campaign.Campaign
                .level(3)
        val scene = BoardScene(three, timing)
        val start = Rules.initial(three)
        scene.reset(start)
        val move = moved(start, place(1, M))
        assertTrue(CueKind.WRONG in scene.apply(move.state, move.events, 0).map { it.kind })
        assertFalse(scene.rangRight(2))
    }

    @Test
    fun `en mode rapide - rien ne dure`() {
        val scene = BoardScene(LINE, Timing.INSTANT)
        val start = Rules.initial(LINE)
        scene.reset(start)
        val move = moved(start, place(1, M))
        scene.apply(move.state, move.events, 50)
        assertFalse(scene.animating(50))
        assertEquals(1f, scene.pose(1, 50).scale)
        assertEquals(scene.crankAt(50), scene.crankAt(10_000))
    }
}
