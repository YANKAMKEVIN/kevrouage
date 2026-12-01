package dev.kevin.kevrouage.scene

import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class Pt(
    val x: Float,
    val y: Float,
) {
    fun distanceTo(o: Pt): Float {
        val dx = x - o.x
        val dy = y - o.y
        return sqrt(dx * dx + dy * dy)
    }
}

/**
 * Géométrie du plateau pour une surface de [width] x [height] pixels. En haut la planche, cadrée sur
 * ses axes (avec la place de la plus grande roue autour de chacun) ; en bas, toujours au même endroit,
 * la boîte à roues avec une case par taille.
 */
class BoardGeometry(
    val width: Float,
    val height: Float,
    private val level: Level,
) {
    val trayHeight: Float = height * TRAY_SHARE
    val boardHeight: Float = height - trayHeight
    private val margin = width * MARGIN
    private val minX = level.axles.minOf { it.x } - REACH
    private val maxX = level.axles.maxOf { it.x } + REACH
    private val minY = level.axles.minOf { it.y } - REACH
    private val maxY = level.axles.maxOf { it.y } + REACH

    /** Taille d'un cran en pixels. */
    val unit: Float = min((width - 2 * margin) / (maxX - minX), (boardHeight - 2 * margin) / (maxY - minY))
    private val originX = (width - (maxX - minX) * unit) / 2 - minX * unit
    private val originY = (boardHeight - (maxY - minY) * unit) / 2 - minY * unit

    /** Centre de l'axe [axle]. */
    fun axle(axle: Int): Pt {
        val a = level.axles[axle]
        return Pt(originX + a.x * unit, originY + a.y * unit)
    }

    /** Rayon primitif (là où les dents se touchent) d'une roue [size]. */
    fun radius(size: GearSize): Float = size.radius * unit

    /** Axe le plus proche de [p] à moins de [snap] pixels, ou -1. */
    fun nearestAxle(
        p: Pt,
        snap: Float = unit * SNAP,
    ): Int {
        var best = -1
        var bestDistance = snap
        for (i in level.axles.indices) {
            val d = axle(i).distanceTo(p)
            if (d <= bestDistance) {
                best = i
                bestDistance = d
            }
        }
        return best
    }

    /** Roue du joueur sous le doigt en [p] (la plus proche de son centre), ou -1. */
    fun playerGearAt(
        state: GameState,
        p: Pt,
    ): Int {
        var best = -1
        var bestDistance = Float.MAX_VALUE
        for (i in state.placed.indices) {
            val size = state.placed[i] ?: continue
            val d = axle(i).distanceTo(p)
            if (d <= max(radius(size), unit * SNAP) && d < bestDistance) {
                best = i
                bestDistance = d
            }
        }
        return best
    }

    /** Taille d'une case de la boîte. */
    val slotSize: Float = min(trayHeight * SLOT_HEIGHT, width / (TRAY_SLOTS + 1f))

    /** Centre de la case de la boîte pour la taille [size] (une case par taille, toujours à la même place). */
    fun traySlot(size: GearSize): Pt {
        val pitch = width / TRAY_SLOTS
        return Pt(pitch * (size.ordinal + 0.5f), boardHeight + trayHeight / 2)
    }

    /** Case de la boîte sous le doigt en [p], ou `null`. */
    fun trayAt(p: Pt): GearSize? {
        if (p.y < boardHeight) return null
        return GearSize.entries.firstOrNull { traySlot(it).distanceTo(p) <= slotSize * HALF_SLOT }
    }

    /** Rayon d'une roue [size] dessinée dans sa case de la boîte. */
    fun trayRadius(size: GearSize): Float = slotSize * TRAY_GEAR * size.radius / GearSize.MAX_RADIUS

    companion object {
        const val TRAY_SLOTS = 3
        private const val TRAY_SHARE = 0.2f
        private const val MARGIN = 0.02f
        private const val REACH = 4.6f
        private const val SNAP = 2.2f
        private const val SLOT_HEIGHT = 0.86f
        private const val HALF_SLOT = 0.6f
        private const val TRAY_GEAR = 0.4f
    }
}
