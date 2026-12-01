package dev.kevin.kevrouage.domain.rules

import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.LossReason
import dev.kevin.kevrouage.domain.model.Motion
import dev.kevin.kevrouage.domain.model.MoveEvent
import dev.kevin.kevrouage.domain.model.MoveResult
import dev.kevin.kevrouage.domain.model.Preview
import dev.kevin.kevrouage.domain.model.PreviewKind
import dev.kevin.kevrouage.domain.model.Refusal
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.model.Status

/**
 * Règles de l'atelier.
 *  - On pose une roue de la boîte sur un axe libre, on la retire, on la déplace, ou on l'échange.
 *  - Une roue ne peut pas en heurter une autre ; elle engrène si elle la touche juste.
 *  - Gagné quand chaque cloche tourne, dans son sens imposé s'il y en a un.
 *  - Perdu quand tout se coince (boucle impaire, roue rouillée) ou qu'une cloche tourne à l'envers :
 *    on annule d'un toucher, rien n'est perdu.
 */
object Rules {
    fun initial(level: Level): GameState = evaluate(level, List(level.axles.size) { null })

    /** État pour les roues [placed] du joueur : transmission et issue. */
    fun evaluate(
        level: Level,
        placed: List<GearSize?>,
    ): GameState {
        val motion = Mechanism.motion(level, placed)
        val loss = loss(level, motion)
        val status =
            when {
                loss != null -> Status.LOST
                level.bells.all { motion.spins[it.axle] != null } -> Status.WON
                else -> Status.PLAYING
            }
        return GameState(level, placed, motion, status, loss)
    }

    private fun loss(
        level: Level,
        motion: Motion,
    ): LossReason? {
        motion.jam?.let { return it.cause }
        val wrong = level.bells.any { bell -> bell.want != null && motion.spins[bell.axle].let { it != null && it != bell.want } }
        return if (wrong) LossReason.WRONG_WAY else null
    }

    /** Applique le geste [action]. */
    fun apply(
        state: GameState,
        action: Action,
    ): MoveResult {
        if (state.status != Status.PLAYING) return MoveResult.Ignored
        val level = state.level
        val axles = level.axles.indices
        return when (action) {
            is Action.Place -> if (action.axle in axles) place(state, action.axle, action.size) else MoveResult.Ignored
            is Action.Remove -> if (action.axle in axles) remove(state, action.axle) else MoveResult.Ignored
            is Action.Move -> if (action.from in axles && action.to in axles) move(state, action.from, action.to) else MoveResult.Ignored
        }
    }

    private fun place(
        state: GameState,
        axle: Int,
        size: GearSize,
    ): MoveResult {
        if (state.level.fixedAt(axle) != null) return MoveResult.Refused(axle, Refusal.FIXED)
        val previous = state.placed[axle]
        if (previous == size) return MoveResult.Ignored
        if (state.inTray(size) <= 0) return MoveResult.Refused(axle, Refusal.NO_GEAR)
        val gears = Mechanism.gears(state.level, state.placed)
        val other = Mechanism.obstacle(state.level, gears, axle, size)
        if (other >= 0) return MoveResult.Refused(axle, Refusal.COLLIDES, other)
        val placed = state.placed.toMutableList().also { it[axle] = size }
        val events = ArrayList<MoveEvent>()
        if (previous != null) events += MoveEvent.Removed(axle, previous)
        events += MoveEvent.Placed(axle, size)
        return conclude(state, placed, events)
    }

    private fun remove(
        state: GameState,
        axle: Int,
    ): MoveResult {
        if (state.level.fixedAt(axle) != null) return MoveResult.Refused(axle, Refusal.FIXED)
        val size = state.placed[axle] ?: return MoveResult.Ignored
        val placed = state.placed.toMutableList().also { it[axle] = null }
        return conclude(state, placed, listOf(MoveEvent.Removed(axle, size)))
    }

    private fun move(
        state: GameState,
        from: Int,
        to: Int,
    ): MoveResult {
        val size = state.placed[from]
        return when {
            from == to || size == null -> MoveResult.Ignored
            state.level.fixedAt(to) != null -> MoveResult.Refused(to, Refusal.FIXED)
            state.placed[to] != null -> MoveResult.Ignored
            else -> {
                val gears = Mechanism.gears(state.level, state.placed)
                val other = Mechanism.obstacle(state.level, gears, to, size, ignoring = from)
                if (other >= 0) return MoveResult.Refused(to, Refusal.COLLIDES, other)
                val placed =
                    state.placed.toMutableList().also {
                        it[from] = null
                        it[to] = size
                    }
                conclude(state, placed, listOf(MoveEvent.Removed(from, size), MoveEvent.Placed(to, size)))
            }
        }
    }

    /** Nouvel état et ce qu'il déclenche : blocage, cloches qui se mettent à tourner. */
    private fun conclude(
        before: GameState,
        placed: List<GearSize?>,
        changes: List<MoveEvent>,
    ): MoveResult.Moved {
        val events = changes.toMutableList()
        val after = evaluate(before.level, placed)
        val jam = after.motion.jam
        if (jam != null) {
            events += MoveEvent.Jammed(jam)
        } else {
            before.level.bells.forEach { bell ->
                val spin = after.motion.spins[bell.axle]
                if (spin != null && before.motion.spins[bell.axle] != spin) {
                    events += MoveEvent.Rang(bell.axle, bell.want == null || bell.want == spin)
                }
            }
        }
        return MoveResult.Moved(after, events)
    }

    /** Ce que donnerait le geste [action], sans le jouer : montré avant de lâcher la roue. */
    fun preview(
        state: GameState,
        action: Action,
    ): Preview {
        val target =
            when (action) {
                is Action.Place -> action.axle
                is Action.Move -> action.to
                is Action.Remove -> return Preview(PreviewKind.IDLE)
            }
        return when (val result = apply(state, action)) {
            is MoveResult.Refused ->
                if (result.reason == Refusal.COLLIDES) Preview(PreviewKind.COLLIDES, other = result.other) else Preview(PreviewKind.IDLE)
            MoveResult.Ignored -> Preview(PreviewKind.IDLE)
            is MoveResult.Moved -> {
                val after = result.state
                val spin = after.motion.spins[target]
                when (after.loss) {
                    LossReason.LOOP, LossReason.RUSTED -> Preview(PreviewKind.JAMS, other = after.motion.jam?.culprit ?: -1)
                    LossReason.WRONG_WAY -> Preview(PreviewKind.WRONG_WAY, spin)
                    null ->
                        when {
                            after.status == Status.WON -> Preview(PreviewKind.RINGS, spin)
                            spin != null -> Preview(PreviewKind.TURNS, spin)
                            else -> Preview(PreviewKind.IDLE)
                        }
                }
            }
        }
    }

    /** Un niveau est cohérent : une manivelle, au moins une cloche, des axes distincts, rien qui se heurte d'avance. */
    fun validate(level: Level): String? {
        val gears = Mechanism.gears(level, emptyList())
        val clash =
            level.fixed.any { f -> f.axle in level.axles.indices && Mechanism.obstacle(level, gears, f.axle, f.size) >= 0 }
        return when {
            level.axles.size > Level.MAX_AXLES -> "Trop d'axes"
            level.axles.withIndex().any { (i, a) -> a.id != i } -> "Identifiants d'axes désordonnés"
            level.axles
                .map { it.x to it.y }
                .toSet()
                .size != level.axles.size -> "Deux axes au même endroit"
            level.fixed.count { it.role == Role.CRANK } != 1 -> "Il faut une seule manivelle"
            level.bells.isEmpty() -> "Aucune cloche"
            level.fixed.any { it.axle !in level.axles.indices } || level.fixed
                .map { it.axle }
                .toSet()
                .size != level.fixed.size ->
                "Roue fixe mal placée"
            level.belts.any { level.fixedAt(it.a) == null || level.fixedAt(it.b) == null } -> "Courroie sans poulie"
            clash -> "Deux roues fixes se heurtent"
            initial(level).status != Status.PLAYING -> "Niveau déjà joué d'avance"
            else -> null
        }
    }
}
