package dev.kevin.kevrouage.domain.rules

import dev.kevin.kevrouage.domain.model.Axle
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Jam
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.LossReason
import dev.kevin.kevrouage.domain.model.Motion
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.model.Spin

/**
 * La mécanique, en nombres entiers : deux roues engrènent quand la distance entre leurs axes vaut
 * exactement la somme de leurs rayons, se heurtent quand elle est plus courte. La rotation part de la
 * manivelle ; chaque engrènement inverse le sens, une courroie le garde (ou l'inverse si elle est croisée).
 * Si deux chemins imposent deux sens contraires à une même roue (boucle impaire), tout se coince.
 */
object Mechanism {
    fun distance2(
        a: Axle,
        b: Axle,
    ): Int {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return dx * dx + dy * dy
    }

    fun meshes(
        a: Axle,
        ra: GearSize,
        b: Axle,
        rb: GearSize,
    ): Boolean = distance2(a, b) == square(ra.radius + rb.radius)

    fun collides(
        a: Axle,
        ra: GearSize,
        b: Axle,
        rb: GearSize,
    ): Boolean = distance2(a, b) < square(ra.radius + rb.radius)

    /** Roue de [gears] que heurterait une roue [size] posée sur [axle] (en ignorant l'axe [ignoring]), ou -1. */
    fun obstacle(
        level: Level,
        gears: List<GearSize?>,
        axle: Int,
        size: GearSize,
        ignoring: Int = -1,
    ): Int {
        val here = level.axles[axle]
        for (other in gears.indices) {
            val g = gears[other] ?: continue
            if (other != axle && other != ignoring && collides(here, size, level.axles[other], g)) return other
        }
        return -1
    }

    /** Toutes les roues de la planche : posées d'avance, puis celles du joueur. */
    fun gears(
        level: Level,
        placed: List<GearSize?>,
    ): List<GearSize?> = List(level.axles.size) { level.fixedAt(it)?.size ?: placed.getOrNull(it) }

    /** Calcule ce qui tourne quand on actionne la manivelle. */
    fun motion(
        level: Level,
        placed: List<GearSize?>,
    ): Motion {
        val gears = gears(level, placed)
        val n = gears.size
        val spins = arrayOfNulls<Spin>(n)
        val rates = DoubleArray(n)
        val parents = IntArray(n) { -1 }
        val crank = level.crank.axle
        spins[crank] = level.crankSpin
        rates[crank] = level.crankSpin.sign.toDouble()
        val queue = ArrayDeque<Int>().apply { add(crank) }
        var conflict = -1
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            val uSpin = spins[u] ?: continue
            for (link in links(level, gears, u)) {
                val want = if (link.flips) uSpin.reversed else uSpin
                val seen = spins[link.to]
                if (seen == null) {
                    spins[link.to] = want
                    rates[link.to] = rates[u] * link.ratio
                    parents[link.to] = u
                    queue.add(link.to)
                } else if (seen != want && conflict < 0) {
                    conflict = link.to
                }
            }
        }
        val block = spins.indices.filter { spins[it] != null }.toSet()
        val rusted = block.firstOrNull { level.fixedAt(it)?.role == Role.RUSTED }
        val jam =
            when {
                rusted != null -> Jam(LossReason.RUSTED, block, rusted)
                conflict >= 0 -> Jam(LossReason.LOOP, block, conflict)
                else -> null
            }
        if (jam != null) return Motion(List(n) { null }, List(n) { 0.0 }, List(n) { -1 }, jam)
        return Motion(spins.toList(), rates.toList(), parents.toList())
    }

    /** Un lien de transmission depuis un axe : vers [to], en inversant le sens ou non, avec ce rapport de vitesse. */
    private class Link(
        val to: Int,
        val flips: Boolean,
        val ratio: Double,
    )

    private fun links(
        level: Level,
        gears: List<GearSize?>,
        from: Int,
    ): List<Link> {
        val size = gears[from] ?: return emptyList()
        val here = level.axles[from]
        val list = ArrayList<Link>()
        for (other in gears.indices) {
            val g = gears[other] ?: continue
            if (other != from && meshes(here, size, level.axles[other], g)) {
                list += Link(other, true, -size.radius.toDouble() / g.radius)
            }
        }
        for (belt in level.belts) {
            val other =
                when (from) {
                    belt.a -> belt.b
                    belt.b -> belt.a
                    else -> continue
                }
            if (gears[other] != null) list += Link(other, belt.crossed, if (belt.crossed) -1.0 else 1.0)
        }
        return list
    }

    private fun square(v: Int) = v * v
}
