package dev.kevin.kevrouage.domain

import dev.kevin.kevrouage.BELTED
import dev.kevin.kevrouage.LINE
import dev.kevin.kevrouage.M
import dev.kevin.kevrouage.S
import dev.kevin.kevrouage.TRIANGLE
import dev.kevin.kevrouage.axles
import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.session.GameSession
import dev.kevin.kevrouage.domain.session.Hint
import dev.kevin.kevrouage.domain.session.HintReason
import dev.kevin.kevrouage.domain.session.SavedRun
import dev.kevin.kevrouage.place
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionTest {
    @Test
    fun `annuler revient en arriere - meme apres un echec - mais pas apres une victoire`() {
        val s = GameSession(TRIANGLE, par = 1)
        assertFalse(s.canUndo)
        assertFalse(s.undo())
        s.play(place(2, S))
        assertEquals(Status.LOST, s.state.status)
        assertTrue(s.undo())
        assertEquals(Status.PLAYING, s.state.status)
        assertEquals(1, s.undos)
        s.play(place(4, S))
        assertEquals(Status.WON, s.state.status)
        assertFalse(s.canUndo)
        assertEquals(2, s.stars())
    }

    @Test
    fun `les etoiles - sans aide ni detour 3 - sans indice 2 - sinon 1`() {
        val perfect = GameSession(LINE, par = 1)
        perfect.play(place(1, M))
        assertEquals(3, perfect.stars())
        val detour = GameSession(LINE, par = 1)
        detour.play(place(1, S))
        detour.play(place(1, M))
        assertEquals(2, detour.stars())
        val helped = GameSession(LINE, par = 1)
        assertIs<Hint.Place>(helped.hint())
        helped.play(place(1, M))
        assertEquals(1, helped.stars())
        assertEquals(Hint.None, helped.hint())
        assertEquals(1, helped.hints)
    }

    @Test
    fun `la partie se sauvegarde geste par geste et se reprend`() {
        val s = GameSession(LINE, par = 1)
        s.play(place(1, S))
        s.play(Action.Remove(1))
        s.useHint()
        val saved = s.snapshot()
        assertEquals(SavedRun(listOf(place(1, S).code, Action.Remove(1).code), 0, 1), saved)
        val again = GameSession(LINE, 1, saved)
        assertEquals(s.state, again.state)
        assertEquals(listOf(place(1, S), Action.Remove(1)), again.moves)
        assertEquals(1, again.hints)
    }

    @Test
    fun `une sauvegarde abimee s'arrete au premier geste impossible`() {
        val broken = SavedRun(listOf(place(1, S).code, 99_999, place(1, M).code))
        assertEquals(1, GameSession(LINE, 1, broken).moves.size)
        val refused = SavedRun(listOf(place(0, S).code, place(1, M).code))
        assertTrue(GameSession(LINE, 1, refused).moves.isEmpty())
    }

    @Test
    fun `recommencer efface tout`() {
        val s = GameSession(LINE, 1, SavedRun(listOf(place(1, S).code), undos = 2, hints = 1))
        s.restart()
        assertEquals(0, s.state.placedCount)
        assertEquals(0, s.undos)
        assertEquals(0, s.hints)
        assertFalse(s.canUndo)
    }

    @Test
    fun `impasse - plus moyen de finir sans retirer une roue`() {
        val s = GameSession(LINE, 1)
        assertEquals(false, s.isDeadEnd())
        s.play(place(1, S))
        assertEquals(true, s.isDeadEnd())
        assertNull(GameSession(BELTED, 1).isDeadEnd(budget = 0))
        s.play(Action.Remove(1))
        s.play(place(1, M))
        assertEquals(false, s.isDeadEnd())
    }

    @Test
    fun `l'indice explique son conseil`() {
        assertEquals(Hint.Place(1, M, HintReason.RINGS), Hint.of(GameSession(LINE, 1).state))
        val idle = GameSession(LINE, 1).also { it.play(place(1, S)) }
        assertEquals(Hint.Remove(1, HintReason.USELESS), Hint.of(idle.state))
        val lost = GameSession(TRIANGLE, 1).also { it.play(place(2, S)) }
        assertEquals(Hint.Undo, Hint.of(lost.state))
        assertEquals(Hint.None, Hint.of(GameSession(BELTED, 1).state, budget = 0))
        // Niveau 3 : le chemin court fait tourner la cloche à l'envers, l'indice le dit.
        val three = GameSession(Campaign.level(3), 2)
        val hint = Hint.of(three.state)
        assertIs<Hint.Place>(hint)
        assertEquals(HintReason.DIRECTION, hint.reason)
        three.play(Action.Place(hint.axle, hint.size))
        assertEquals(HintReason.RINGS, (Hint.of(three.state) as Hint.Place).reason)
    }

    @Test
    fun `une roue qui tourne mais gene est signalee comme encombrante`() {
        // La moyenne en (1) tourne mais prend la place : la cloche (3) veut deux roues ailleurs.
        val level =
            Level(
                axles(0 to 12, 0 to 6, 0 to 0, 6 to 12, 12 to 12, 12 to 6),
                listOf(LINE.fixed[0], LINE.fixed[1].copy(axle = 5, size = M)),
                listOf(M, M),
            )
        val s = GameSession(level, 2)
        assertIs<MoveResult.Moved>(s.play(place(1, M)))
        val hint = Hint.of(s.state)
        assertEquals(Hint.Remove(1, HintReason.IN_THE_WAY), hint)
    }
}
