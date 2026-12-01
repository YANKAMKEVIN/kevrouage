package dev.kevin.kevrouage.scene

import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.rules.Mechanism
import kotlin.math.PI
import kotlin.math.atan2

/** Calage des dents : deux roues qui engrènent se présentent une dent face à un creux. */
internal object Teeth {
    /** Pas des dents le long du cercle primitif, en crans (le même pour toutes les roues). */
    private const val PITCH = 2 * PI / GearSize.TEETH_PER_NOTCH

    fun meshes(
        level: Level,
        a: Int,
        sa: GearSize,
        b: Int,
        sb: GearSize,
    ): Boolean = Mechanism.meshes(level.axles[a], sa, level.axles[b], sb)

    /**
     * Angle à donner à la roue [b] pour que ses dents tombent dans les creux de la roue [a] (d'angle [angleA]).
     * Une dent de A décalée de ε au point de contact y avance de rA·ε ; une dent de B décalée de η y recule de rB·η.
     */
    fun align(
        level: Level,
        a: Int,
        sa: GearSize,
        angleA: Double,
        b: Int,
        sb: GearSize,
    ): Double {
        val pa = level.axles[a]
        val pb = level.axles[b]
        val phi = atan2((pb.y - pa.y).toDouble(), (pb.x - pa.x).toDouble())
        return phi + PI - (sa.radius * (angleA - phi) + PITCH / 2) / sb.radius
    }

    /** Axes rangés de sorte que chacun vienne après celui qui le mène (racines exclues). */
    fun order(parents: List<Int>): List<Int> {
        fun depth(i: Int): Int {
            var d = 0
            var k = i
            while (parents[k] >= 0 && d <= parents.size) {
                k = parents[k]
                d++
            }
            return d
        }
        return parents.indices.filter { parents[it] >= 0 }.sortedBy { depth(it) }
    }
}
