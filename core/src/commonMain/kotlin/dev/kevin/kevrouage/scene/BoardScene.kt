package dev.kevin.kevrouage.scene

import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.MoveEvent
import dev.kevin.kevrouage.domain.model.Status
import kotlin.math.PI
import kotlin.math.sin

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val popMs: Long = 280,
    val removeMs: Long = 220,
    val runMs: Long = 1_500,
    val winRunMs: Long = 2_600,
    val shakeMs: Long = 450,
    val ringMs: Long = 950,
    val bumpMs: Long = 320,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0, 0)
    }
}

/** Comment dessiner une roue à un instant : angle (radians), échelle (rebond d'apparition), tremblement. */
data class GearPose(
    val angle: Float,
    val scale: Float,
    /** Décalage du tremblement, en crans (blocage, toucher refusé). */
    val shake: Float,
)

/** Une roue qu'on vient de retirer et qui s'efface. */
data class Ghost(
    val axle: Int,
    val size: GearSize,
    val progress: Float,
)

enum class CueKind { PLACE, REMOVE, TURN, RING, WRONG, JAM }

/** Un son à jouer à l'instant [at]. */
data class Cue(
    val at: Long,
    val kind: CueKind,
)

/**
 * La scène animée du plateau, en Kotlin pur. La manivelle tourne par élans (après chaque geste,
 * plus longtemps à la victoire) puis s'arrête : l'écran ne redessine que pendant ces élans. Chaque roue
 * entraînée suit la manivelle à sa vitesse, dents calées sur celles qui la mènent.
 */
class BoardScene(
    private val level: Level,
    private val timing: Timing = Timing(),
) {
    private val n = level.axles.size
    private val anchor = DoubleArray(n)
    private val anchorCrank = DoubleArray(n)
    private val rate = DoubleArray(n)
    private val turning = BooleanArray(n)
    private val popAt = LongArray(n) { NEVER }
    private val shakeAt = LongArray(n) { NEVER }
    private val shakeMs = LongArray(n)
    private val ringAt = LongArray(n) { NEVER }
    private val ringRight = BooleanArray(n)
    private val goneAt = LongArray(n) { NEVER }
    private val goneSize = arrayOfNulls<GearSize>(n)
    private var crankBase = 0.0
    private var runStart = NEVER
    private var runLength = 0L

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Instant où l'issue du dernier geste (victoire, blocage) peut être présentée. */
    var resultAt: Long = PAST
        private set

    /** Remet la scène dans l'état [state], sans animation (reprise, annulation, nouveau niveau). */
    fun reset(state: GameState) {
        popAt.fill(NEVER)
        shakeAt.fill(NEVER)
        ringAt.fill(NEVER)
        goneAt.fill(NEVER)
        goneSize.fill(null)
        runStart = NEVER
        settleAt = PAST
        resultAt = PAST
        recalibrate(state, PAST, fresh = true)
    }

    /** Programme les animations d'un geste joué à l'instant [now] ; renvoie les sons, dans l'ordre. */
    fun apply(
        state: GameState,
        events: List<MoveEvent>,
        now: Long,
    ): List<Cue> {
        val cues = ArrayList<Cue>()
        var jammed = false
        for (event in events) {
            when (event) {
                is MoveEvent.Placed -> {
                    popAt[event.axle] = now
                    goneAt[event.axle] = NEVER
                    settle(now + timing.popMs)
                    cues += Cue(now, CueKind.PLACE)
                }
                is MoveEvent.Removed -> {
                    goneAt[event.axle] = now
                    goneSize[event.axle] = event.size
                    settle(now + timing.removeMs)
                    cues += Cue(now, CueKind.REMOVE)
                }
                is MoveEvent.Jammed -> {
                    jammed = true
                    event.jam.axles.forEach { shake(it, now, timing.shakeMs) }
                    resultAt = maxOf(resultAt, now + timing.shakeMs)
                    cues += Cue(now, CueKind.JAM)
                }
                is MoveEvent.Rang -> {
                    val at = now + timing.popMs / 2
                    ringAt[event.axle] = at
                    ringRight[event.axle] = event.right
                    settle(at + timing.ringMs)
                    resultAt = maxOf(resultAt, at + timing.ringMs)
                    cues += Cue(at, if (event.right) CueKind.RING else CueKind.WRONG)
                }
            }
        }
        recalibrate(state, now, fresh = false)
        if (!jammed && state.motion.spins.count { it != null } > 1) {
            run(now, if (state.status == Status.WON) timing.winRunMs else timing.runMs)
            cues += Cue(now, CueKind.TURN)
        }
        return cues.sortedBy { it.at }
    }

    /** La manivelle donne un élan à partir de [now] pendant [length] ms. */
    fun run(
        now: Long,
        length: Long = timing.runMs,
    ) {
        crankBase = crankAt(now)
        runStart = now
        runLength = length
        settle(now + length)
    }

    /** Le toucher sur l'axe [axle] est refusé : sa roue tressaille. */
    fun bump(
        axle: Int,
        now: Long,
    ) = shake(axle, now, timing.bumpMs)

    private fun shake(
        axle: Int,
        now: Long,
        length: Long,
    ) {
        shakeAt[axle] = now
        shakeMs[axle] = length
        settle(now + length)
    }

    /** Angle parcouru par la manivelle à l'instant [t] (un élan : trois quarts de tour, doux au départ et à l'arrivée). */
    fun crankAt(t: Long): Double {
        if (runStart == NEVER || t <= runStart) return crankBase
        val p = ratio(t, runStart, runLength).toDouble()
        val eased = p * p * (3 - 2 * p)
        return crankBase + RUN_TURN * runLength / timing.runMs.coerceAtLeast(1) * eased
    }

    private fun angleAt(
        axle: Int,
        t: Long,
    ): Double = if (turning[axle]) anchor[axle] + rate[axle] * (crankAt(t) - anchorCrank[axle]) else anchor[axle]

    /**
     * Fige l'angle de chaque roue à l'instant [now], prend la nouvelle transmission, et cale les dents de
     * chaque roue qui se met à tourner sur celles de la roue qui la mène.
     */
    private fun recalibrate(
        state: GameState,
        now: Long,
        fresh: Boolean,
    ) {
        val crank = crankAt(now)
        val before = turning.copyOf()
        for (i in 0 until n) {
            anchor[i] = if (fresh) 0.0 else angleAt(i, now)
            anchorCrank[i] = crank
        }
        val motion = state.motion
        for (i in 0 until n) {
            turning[i] = motion.spins[i] != null
            rate[i] = motion.rates[i]
        }
        for (axle in Teeth.order(motion.parents)) {
            val parent = motion.parents[axle]
            val from = state.gearAt(parent) ?: continue
            val to = state.gearAt(axle) ?: continue
            val starting = fresh || !before[axle]
            if (starting && Teeth.meshes(state.level, parent, from, axle, to)) {
                anchor[axle] = Teeth.align(state.level, parent, from, anchor[parent], axle, to)
            }
        }
    }

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    fun animating(now: Long): Boolean = now < settleAt

    fun pose(
        axle: Int,
        now: Long,
    ): GearPose {
        val pop = if (popAt[axle] != NEVER && now < popAt[axle] + timing.popMs) backOut(ratio(now, popAt[axle], timing.popMs)) else 1f
        val shaking = shakeAt[axle] != NEVER && now < shakeAt[axle] + shakeMs[axle]
        val shake =
            if (shaking) {
                val p = ratio(now, shakeAt[axle], shakeMs[axle])
                sin(p * SHAKES * PI.toFloat()) * (1f - p) * SHAKE
            } else {
                0f
            }
        return GearPose(angleAt(axle, now).toFloat(), pop, shake)
    }

    /** Balancement de la cloche [axle] (-1..1) pendant qu'elle sonne. */
    fun bellSwing(
        axle: Int,
        now: Long,
    ): Float {
        val at = ringAt[axle]
        if (at == NEVER || now < at || now >= at + timing.ringMs) return 0f
        val p = ratio(now, at, timing.ringMs)
        return sin(p * SWINGS * PI.toFloat()) * (1f - p)
    }

    /** La cloche [axle] a sonné dans le bon sens à son dernier coup. */
    fun rangRight(axle: Int): Boolean = ringRight[axle]

    /** Roues retirées en train de s'effacer. */
    fun ghosts(now: Long): List<Ghost> =
        (0 until n).mapNotNull { i ->
            val size = goneSize[i]
            val at = goneAt[i]
            if (size != null && at != NEVER && now < at + timing.removeMs) Ghost(i, size, ratio(now, at, timing.removeMs)) else null
        }

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    private fun backOut(t: Float): Float {
        val u = t - 1f
        return 1f + BACK_C3 * u * u * u + BACK_C1 * u * u
    }

    private companion object {
        const val NEVER = Long.MAX_VALUE
        const val PAST = Long.MIN_VALUE / 4
        const val RUN_TURN = 1.5 * PI
        const val SHAKES = 6f
        const val SHAKE = 0.18f
        const val SWINGS = 5f
        const val BACK_C1 = 1.70158f
        const val BACK_C3 = BACK_C1 + 1f
    }
}
