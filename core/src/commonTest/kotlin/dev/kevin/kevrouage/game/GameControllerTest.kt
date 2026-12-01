package dev.kevin.kevrouage.game

import dev.kevin.kevrouage.FakeProgressRepository
import dev.kevin.kevrouage.L
import dev.kevin.kevrouage.M
import dev.kevin.kevrouage.S
import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.domain.campaign.Daily
import dev.kevin.kevrouage.domain.campaign.Feature
import dev.kevin.kevrouage.domain.campaign.Lesson
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.DailyProgress
import dev.kevin.kevrouage.domain.model.LossReason
import dev.kevin.kevrouage.domain.model.Progress
import dev.kevin.kevrouage.domain.model.Refusal
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.domain.session.Hint
import dev.kevin.kevrouage.domain.session.HintReason
import dev.kevin.kevrouage.domain.session.SavedRun
import dev.kevin.kevrouage.domain.solver.Solver
import dev.kevin.kevrouage.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevrouage.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevrouage.domain.usecase.RecordWinUseCase
import dev.kevin.kevrouage.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevrouage.domain.usecase.SaveRunUseCase
import dev.kevin.kevrouage.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun place() = log.add("place").let { }

    override fun remove() = log.add("remove").let { }

    override fun turn() = log.add("turn").let { }

    override fun ring(right: Boolean) = log.add(if (right) "ring" else "wrong").let { }

    override fun jam() = log.add("jam").let { }

    override fun refused() = log.add("refused").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }

    override fun lose() = log.add("lose").let { }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    /** Laisse passer assez de temps pour toutes les animations et recherches (y compris en tâche de fond). */
    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.send(
        c: GameController,
        vararg events: GameEvent,
    ) {
        events.forEach { c.onEvent(it) }
        settle()
    }

    private fun TestScope.tap(
        c: GameController,
        vararg axles: Int,
    ) = send(c, *axles.map { GameEvent.AxleTapped(it) }.toTypedArray())

    private fun TestScope.solve(c: GameController) =
        send(
            c,
            *Solver
                .solve(c.state.value.game)
                .moves
                .map { GameEvent.Dropped(it) }
                .toTypedArray(),
        )

    private fun progressAt(level: Int) = FakeProgressRepository(Progress(level = level, stars = List(level - 1) { 3 }))

    @Test
    fun `le premier niveau montre l'axe a toucher et se gagne en un geste`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            assertEquals(Lesson.PLACE, c.state.value.lesson)
            assertEquals(Pointer.AtAxle(1), c.state.value.pointAt)
            assertEquals(M, c.state.value.selected)
            assertEquals(Feature.BELTS, c.state.value.upcoming)
            assertEquals(1, c.state.value.par)
            tap(c, 1)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(1, won.moves)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(listOf("place", "ring", "turn", "win"), feedback.log)
        }

    @Test
    fun `niveau 2 - la main montre la grande roue dans la boite - puis l'axe`() =
        runTest {
            val c = controller(GameMode.Route(2), progressAt(2))
            assertEquals(S, c.state.value.selected)
            assertEquals(Pointer.AtTray(L), c.state.value.pointAt)
            send(c, GameEvent.TrayTapped(L))
            assertEquals(L, c.state.value.selected)
            assertEquals(Pointer.AtAxle(1), c.state.value.pointAt)
            tap(c, 0)
            assertEquals(listOf("turn"), feedback.log)
            tap(c, 2)
            assertEquals(RefusedTap(2, Refusal.FIXED, -1, 1), c.state.value.refused)
            assertEquals("refused", feedback.log.last())
            tap(c, 1)
            assertIs<Overlay.Won>(c.state.value.overlay)
        }

    @Test
    fun `chaque geste est sauvegarde et la partie reprend`() =
        runTest {
            val repo = progressAt(3)
            val c = controller(GameMode.Route(3), repo)
            tap(c, 3)
            assertEquals(SavedRun(listOf(Action.Place(3, S).code)), repo.progress.value.run)
            val again = controller(GameMode.Route(3), repo)
            assertEquals(S, again.state.value.game.placed[3])
            assertTrue(again.state.value.canUndo)
            assertEquals(M, again.state.value.selected)
            // La partie en cours d'un autre niveau n'est pas reprise.
            assertEquals(
                0,
                controller(GameMode.Route(2), repo)
                    .state.value.game.placedCount,
            )
        }

    @Test
    fun `retirer - deplacer - collision - chaque geste a sa reponse`() =
        runTest {
            val c = controller(GameMode.Route(3), progressAt(3))
            tap(c, 1)
            assertEquals(S, c.state.value.game.placed[1])
            send(c, GameEvent.TrayTapped(S))
            assertEquals(M, c.state.value.selected)
            tap(c, 3)
            assertEquals(RefusedTap(3, Refusal.COLLIDES, 0, 1), c.state.value.refused)
            send(c, GameEvent.Dropped(Action.Move(1, 3)))
            assertEquals(S, c.state.value.game.placed[3])
            tap(c, 3)
            assertEquals(0, c.state.value.game.placedCount)
            assertEquals(listOf("place", "refused", "remove", "place", "turn", "remove"), feedback.log)
            assertEquals(3, c.state.value.moves)
            tap(c, 0)
            assertEquals(1, c.state.value.turns)
            assertEquals("turn", feedback.log.last())
        }

    @Test
    fun `un echec s'explique puis s'annule gratuitement`() =
        runTest {
            val repo = progressAt(3)
            val c = controller(GameMode.Route(3), repo)
            send(c, GameEvent.TrayTapped(M))
            tap(c, 1)
            assertEquals(Overlay.Lost(LossReason.WRONG_WAY), c.state.value.overlay)
            assertEquals("lose", feedback.log.last())
            // Les touchers sous la fenêtre sont ignorés.
            tap(c, 3)
            send(c, GameEvent.Dropped(Action.Place(3, S)))
            assertEquals(1, c.state.value.game.placedCount)
            send(c, GameEvent.UndoClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(Status.PLAYING, c.state.value.game.status)
            assertNull(repo.progress.value.run)
            send(c, GameEvent.TrayTapped(S))
            tap(c, 3)
            send(c, GameEvent.TrayTapped(M))
            tap(c, 4)
            assertEquals(2, assertIs<Overlay.Won>(c.state.value.overlay).stars)
        }

    @Test
    fun `une partie perdue sauvegardee se rouvre sur l'echec`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 4, stars = listOf(3, 3, 3), run = SavedRun(listOf(Action.Place(2, S).code))))
            val c = controller(GameMode.Route(4), repo)
            assertEquals(Overlay.Lost(LossReason.LOOP), c.state.value.overlay)
            send(c, GameEvent.RestartClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertNull(repo.progress.value.run)
            assertEquals(0, c.state.value.game.placedCount)
        }

    @Test
    fun `une impasse est signalee et l'indice dit quelle roue retirer`() =
        runTest {
            val c = controller(GameMode.Route(2), progressAt(2))
            assertFalse(c.state.value.deadEnd)
            tap(c, 1)
            assertEquals(Status.PLAYING, c.state.value.game.status)
            assertTrue(c.state.value.deadEnd)
            send(c, GameEvent.HintClicked)
            assertEquals(Hint.Remove(1, HintReason.USELESS), c.state.value.hint)
            send(c, GameEvent.UndoClicked)
            assertFalse(c.state.value.deadEnd)
            assertNull(c.state.value.hint)
        }

    @Test
    fun `l'indice choisit la taille - se compte et s'efface au geste suivant`() =
        runTest {
            val repo = progressAt(3)
            val c = controller(GameMode.Route(3), repo)
            send(c, GameEvent.TrayTapped(M), GameEvent.HintClicked)
            val hint = assertIs<Hint.Place>(c.state.value.hint)
            assertEquals(HintReason.DIRECTION, hint.reason)
            assertEquals(hint.size, c.state.value.selected)
            send(c, GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            send(c, GameEvent.HintClicked)
            tap(c, hint.axle)
            assertNull(c.state.value.hint)
            assertEquals(
                2,
                repo.progress.value.run
                    ?.hints,
            )
            solve(c)
            assertEquals(1, assertIs<Overlay.Won>(c.state.value.overlay).stars)
            assertEquals(listOf(3, 3, 1), repo.progress.value.stars)
        }

    @Test
    fun `la pause s'ouvre et se referme sans toucher au plateau`() =
        runTest {
            val c = controller(GameMode.Route(1))
            send(c, GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            tap(c, 1)
            send(c, GameEvent.TrayTapped(M), GameEvent.HintClicked)
            assertEquals(0, c.state.value.game.placedCount)
            assertNull(c.state.value.hint)
            send(c, GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            send(c, GameEvent.ResumeClicked, GameEvent.NextClicked, GameEvent.HomeClicked, GameEvent.AxleTapped(99))
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `le dixieme niveau ouvre le coffre et annonce la nouveaute`() =
        runTest {
            val repo = progressAt(10)
            val c = controller(GameMode.Route(10), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.pointAt)
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(Feature.BELTS, won.unlocks)
            assertEquals(11, repo.progress.value.level)
        }

    @Test
    fun `apres la campagne il n'y a plus de coffre ni de nouveaute`() =
        runTest {
            val c = controller(GameMode.Route(70), progressAt(70))
            assertNull(c.state.value.upcoming)
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(-1, won.chest)
            assertEquals(0, won.toChest)
        }

    @Test
    fun `le mecanisme du jour garde sa partie et fait avancer la serie`() =
        runTest {
            val day = 20_800L
            val repo = FakeProgressRepository(Progress(daily = DailyProgress(lastWin = day - 1, streak = 2, bestStreak = 2)))
            val c = controller(GameMode.Daily(day), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.upcoming)
            val moves = Solver.solve(Rules.initial(Daily.level(day))).moves
            send(c, GameEvent.Dropped(moves.first()))
            assertEquals(day, repo.progress.value.daily.runDay)
            assertEquals(SavedRun(listOf(moves.first().code)), repo.progress.value.daily.run)
            val again = controller(GameMode.Daily(day), repo)
            assertTrue(again.state.value.canUndo)
            send(again, *moves.drop(1).map { GameEvent.Dropped(it) }.toTypedArray())
            val won = assertIs<Overlay.Won>(again.state.value.overlay)
            assertEquals(3, won.streak)
            assertEquals(3, repo.progress.value.daily.streak)
            assertNull(repo.progress.value.daily.run)
            assertEquals(1, repo.progress.value.level)
            // La partie d'hier n'est pas reprise aujourd'hui.
            val stale =
                FakeProgressRepository(Progress(daily = DailyProgress(runDay = day - 1, run = SavedRun(listOf(moves.first().code)))))
            assertFalse(controller(GameMode.Daily(day), stale).state.value.canUndo)
        }

    @Test
    fun `la victoire attend que la cloche ait sonne et les sons suivent la scene`() =
        runTest {
            val c = controller(GameMode.Route(1), timing = Timing())
            c.onEvent(GameEvent.AxleTapped(1))
            advanceTimeBy(100)
            assertEquals(Status.WON, c.state.value.game.status)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(listOf("place", "turn"), feedback.log)
            assertTrue(c.scene.animating(currentTime))
            advanceTimeBy(c.scene.resultAt - currentTime - 1)
            assertEquals(Overlay.None, c.state.value.overlay)
            advanceTimeBy(2)
            runCurrent()
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals("win", feedback.log.last())
        }

    @Test
    fun `annuler pendant l'animation d'un echec annule aussi la fenetre`() =
        runTest {
            val c = controller(GameMode.Route(4), progressAt(4), Timing())
            c.onEvent(GameEvent.AxleTapped(2))
            advanceTimeBy(50)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertFalse("lose" in feedback.log)
            assertEquals("undo", feedback.log.last())
        }
}
