package dev.kevin.kevrouage.game

import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.domain.campaign.Daily
import dev.kevin.kevrouage.domain.campaign.Feature
import dev.kevin.kevrouage.domain.campaign.Lesson
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.LossReason
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.model.Refusal
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.session.GameSession
import dev.kevin.kevrouage.domain.session.Hint
import dev.kevin.kevrouage.domain.session.SavedRun
import dev.kevin.kevrouage.domain.solver.Solver
import dev.kevin.kevrouage.domain.solver.Verdict
import dev.kevin.kevrouage.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevrouage.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevrouage.domain.usecase.RecordWinUseCase
import dev.kevin.kevrouage.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevrouage.domain.usecase.SaveRunUseCase
import dev.kevin.kevrouage.scene.BoardScene
import dev.kevin.kevrouage.scene.Cue
import dev.kevin.kevrouage.scene.CueKind
import dev.kevin.kevrouage.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul du solveur (indices, impasses). */
    val solver: CoroutineDispatcher,
)

/**
 * Le déroulé d'une partie, en Kotlin pur : il applique les gestes aux règles, programme la scène
 * animée et les sons, sauvegarde à chaque geste, signale les impasses et présente victoire ou échec
 * une fois la cloche sonnée (ou le mécanisme coincé).
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    val level: Level
    private val session: GameSession
    val scene: BoardScene
    private val mutable: MutableStateFlow<GameUiState>
    private var refusals = 0
    private var outcome: Job? = null

    /** Geste que montre le tutoriel, s'il y en a un. */
    private var teach: Action.Place? = null
    private var analysis: Job? = null

    val state: StateFlow<GameUiState>

    init {
        val progress = deps.observeProgress().value
        val saved: SavedRun?
        when (mode) {
            is GameMode.Route -> {
                level = Campaign.level(mode.number)
                saved = progress.run.takeIf { mode.number == progress.level }
            }
            is GameMode.Daily -> {
                level = Daily.level(mode.day)
                saved = progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            }
        }
        val par = Solver.analyse(level, countAll = false).par
        session = GameSession(level, par, saved ?: SavedRun())
        scene = BoardScene(level, deps.timing).also { it.reset(session.state) }
        val first = level.traySizes.firstOrNull { session.state.inTray(it) > 0 }
        mutable = MutableStateFlow(snapshot(GameUiState(mode, session.state, selected = first, par = par)))
        state = mutable.asStateFlow()
        if (session.state.status == Status.LOST) mutable.update { it.copy(overlay = lostOverlay()) }
        analyse()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.AxleTapped -> tapAxle(event.axle)
            is GameEvent.TrayTapped -> select(event.size)
            is GameEvent.Dropped -> if (state.value.overlay == Overlay.None) play(event.action)
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    /** Un toucher sur un axe : la manivelle tourne, une roue fixe refuse, la sienne revient, un axe libre reçoit. */
    private fun tapAxle(axle: Int) {
        if (state.value.overlay != Overlay.None || axle !in level.axles.indices) return
        val game = session.state
        val fixed = level.fixedAt(axle)
        when {
            fixed?.role == Role.CRANK && game.status == Status.PLAYING && game.motion.jam == null -> {
                scene.run(deps.clock())
                deps.feedback.turn()
                mutable.update { it.copy(game = session.state, turns = it.turns + 1) }
            }
            fixed != null -> refuse(MoveResult.Refused(axle, Refusal.FIXED))
            game.placed[axle] != null -> play(Action.Remove(axle))
            else -> {
                val size = state.value.selected
                if (size == null ||
                    game.inTray(size) <= 0
                ) {
                    refuse(MoveResult.Refused(axle, Refusal.NO_GEAR))
                } else {
                    play(Action.Place(axle, size))
                }
            }
        }
    }

    private fun select(size: GearSize) {
        if (state.value.overlay != Overlay.None || session.state.inTray(size) <= 0) return
        mutable.update { it.copy(selected = size, refused = null, pointAt = pointer(teach, size)) }
    }

    private fun play(action: Action) {
        when (val result = session.play(action)) {
            is MoveResult.Moved -> {
                cue(scene.apply(result.state, result.events, deps.clock()))
                save()
                mutable.update { snapshot(it).copy(hint = null, refused = null, deadEnd = false) }
                when (result.state.status) {
                    Status.WON -> won()
                    Status.LOST -> lost()
                    Status.PLAYING -> analyse()
                }
            }
            is MoveResult.Refused -> refuse(result)
            MoveResult.Ignored -> Unit
        }
    }

    private fun refuse(result: MoveResult.Refused) {
        scene.bump(result.axle, deps.clock())
        deps.feedback.refused()
        mutable.update { it.copy(refused = RefusedTap(result.axle, result.reason, result.other, ++refusals)) }
    }

    private fun undo() {
        if (!session.undo()) return
        outcome?.cancel()
        scene.reset(session.state)
        deps.feedback.undo()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, refused = null, deadEnd = false) }
        analyse()
    }

    private fun restart() {
        outcome?.cancel()
        session.restart()
        scene.reset(session.state)
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, refused = null, deadEnd = false) }
        analyse()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || session.state.status != Status.PLAYING) return
        deps.feedback.hint()
        session.useHint()
        save()
        val current = session.state
        scope.launch {
            val hint = withContext(deps.solver) { Hint.of(current) }
            if (session.state !== current) return@launch
            val select = (hint as? Hint.Place)?.size?.takeIf { current.inTray(it) > 0 }
            mutable.update { it.copy(hint = hint, selected = select ?: it.selected, deadEnd = it.deadEnd || hint == Hint.Undo) }
        }
    }

    /** Cherche en arrière-plan si l'on peut encore finir sans rien retirer, et quoi montrer pendant le tutoriel. */
    private fun analyse() {
        analysis?.cancel()
        if (session.state.status != Status.PLAYING) return
        val current = session.state
        val teaching = lesson() == Lesson.PLACE || lesson() == Lesson.SIZES
        analysis =
            scope.launch {
                val solution = withContext(deps.solver) { Solver.extend(current, ANALYSIS_BUDGET) }
                if (session.state !== current) return@launch
                teach = if (teaching) solution.moves.firstOrNull() as? Action.Place else null
                mutable.update { it.copy(deadEnd = solution.verdict == Verdict.DEAD, pointAt = pointer(teach, it.selected)) }
            }
    }

    /** La main du tutoriel montre d'abord la bonne case de la boîte, puis l'axe où poser la roue. */
    private fun pointer(
        target: Action.Place?,
        selected: GearSize?,
    ): Pointer? =
        when {
            target == null -> null
            selected != target.size -> Pointer.AtTray(target.size)
            else -> Pointer.AtAxle(target.axle)
        }

    private fun won() {
        val stars = session.stars()
        val moves = session.moves.size
        val overlay =
            when (mode) {
                is GameMode.Route -> {
                    deps.recordWin(mode.number, stars)
                    val inCampaign = mode.number <= Campaign.LEVELS
                    Overlay.Won(
                        stars = stars,
                        title = (mode.number * TITLE_STEP + stars) % VICTORY_TITLES,
                        toChest = if (inCampaign) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                        chest = if (inCampaign && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                        unlocks = Campaign.unlockedAt(mode.number + 1),
                        streak = 0,
                        moves = moves,
                        par = session.par,
                    )
                }
                is GameMode.Daily -> {
                    deps.recordDailyWin(mode.day)
                    val streak =
                        deps
                            .observeProgress()
                            .value.daily.streak
                    val title = ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES
                    Overlay.Won(stars, title, 0, -1, null, streak, moves, session.par)
                }
            }
        conclude(overlay) { deps.feedback.win() }
    }

    private fun lost() = conclude(lostOverlay()) { deps.feedback.lose() }

    private fun lostOverlay(): Overlay = Overlay.Lost(session.state.loss ?: LossReason.LOOP)

    /** Présente l'issue une fois la cloche sonnée ou le blocage montré. */
    private fun conclude(
        overlay: Overlay,
        cue: () -> Unit,
    ) {
        outcome?.cancel()
        outcome =
            scope.launch {
                delay((scene.resultAt - deps.clock()).coerceIn(0, MAX_CUE_DELAY))
                cue()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun cue(cues: List<Cue>) {
        if (cues.isEmpty()) return
        scope.launch {
            for (c in cues) {
                delay((c.at - deps.clock()).coerceIn(0, MAX_CUE_DELAY))
                when (c.kind) {
                    CueKind.PLACE -> deps.feedback.place()
                    CueKind.REMOVE -> deps.feedback.remove()
                    CueKind.TURN -> deps.feedback.turn()
                    CueKind.RING -> deps.feedback.ring(true)
                    CueKind.WRONG -> deps.feedback.ring(false)
                    CueKind.JAM -> deps.feedback.jam()
                }
            }
        }
    }

    private fun save() {
        val run = session.snapshot().takeIf { session.state.status != Status.WON }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    private fun snapshot(previous: GameUiState): GameUiState {
        val game = session.state
        val keep = previous.selected?.takeIf { game.inTray(it) > 0 }
        return previous.copy(
            game = game,
            selected = keep ?: level.traySizes.firstOrNull { game.inTray(it) > 0 } ?: previous.selected,
            canUndo = session.canUndo,
            lesson = lesson(),
            upcoming = upcoming(),
            pointAt = null,
            moves = session.moves.size,
        )
    }

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val ANALYSIS_BUDGET = 20_000
        private const val MAX_CUE_DELAY = 5_000L
    }
}
