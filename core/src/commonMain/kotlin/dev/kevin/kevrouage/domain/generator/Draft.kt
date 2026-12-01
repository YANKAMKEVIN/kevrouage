package dev.kevin.kevrouage.domain.generator

import dev.kevin.kevrouage.domain.model.Axle
import dev.kevin.kevrouage.domain.model.Belt
import dev.kevin.kevrouage.domain.model.FixedGear
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.rules.Mechanism
import dev.kevin.kit.random.Mulberry32

/**
 * Brouillon d'un niveau : on trace le chemin prévu roue après roue, chaque nouvelle roue n'engrenant
 * qu'avec la précédente, puis on ajoute leurres et pièges. [build] rend `null` si la planche est trop
 * pleine pour tout placer.
 */
internal class Draft(
    private val params: GenParams,
    private val rng: Mulberry32,
) {
    private enum class Kind { CRANK, PATH, FIXED, BELL, PULLEY, RUSTED, DECOY }

    /** Un axe du brouillon ; [size] est la roue prévue (hypothétique pour un leurre). */
    private class Node(
        val x: Int,
        val y: Int,
        val size: GearSize,
        var kind: Kind,
    ) {
        /** Roue posée d'avance (ni leurre ni roue du joueur). */
        val preset: Boolean get() = kind != Kind.DECOY && kind != Kind.PATH
    }

    class Result(
        val level: Level,
        /** Roues du joueur de la solution prévue, par axe. */
        val solution: List<GearSize?>,
    )

    private val nodes = ArrayList<Node>()
    private val spares = List(params.spares) { GearSize.entries[rng.nextInt(GearSize.entries.size)] }
    private val belts = ArrayList<Pair<Node, Node>>()

    fun build(): Result? {
        val crank =
            Node(
                MARGIN + 3 + rng.nextInt(params.width - 2 * MARGIN - 5),
                params.height - MARGIN - rng.nextInt(2),
                if (rng.next() < 0.5) GearSize.MEDIUM else GearSize.LARGE,
                Kind.CRANK,
            )
        nodes += crank
        val path = chain(crank, params.chain, params.belts > 0) ?: return null
        if (params.branch > 0) {
            val roots = nodes.filter { it.kind == Kind.CRANK || it.kind == Kind.PATH }
            chain(roots[rng.nextInt(roots.size)], params.branch, false) ?: return null
        }
        repeat(params.helpers) {
            val candidates = path.filter { it.kind == Kind.PATH }
            candidates[rng.nextInt(candidates.size)].kind = Kind.FIXED
        }
        // Un leurre qui ne trouve pas sa place est simplement omis : la planche est déjà bien remplie.
        repeat(params.decoys) { decoy() }
        repeat(params.rusted) { rusted() ?: return null }
        return assemble()
    }

    /** Trace [count] roues à poser depuis [from], une courroie au passage si [belt], puis une cloche. */
    private fun chain(
        from: Node,
        count: Int,
        belt: Boolean,
    ): List<Node>? {
        val beltAt = if (belt) rng.nextInt(count) else -1
        var current = from
        val placed = ArrayList<Node>()
        for (i in 0 until count) {
            if (i == beltAt) current = belt(current) ?: return null
            current = step(current, GearSize.entries, Kind.PATH) ?: return null
            placed += current
        }
        step(current, BELL_SIZES, Kind.BELL) ?: return null
        return placed
    }

    /** Une poulie engrène avec [from] ; sa courroie mène à une autre poulie plus loin. */
    private fun belt(from: Node): Node? {
        val first = step(from, GearSize.entries, Kind.PULLEY) ?: return null
        repeat(TRIES) {
            val size = GearSize.entries[rng.nextInt(GearSize.entries.size)]
            val x = MARGIN + rng.nextInt(params.width - 2 * MARGIN + 1)
            val y = MARGIN + rng.nextInt(params.height - 2 * MARGIN + 1)
            val candidate = Node(x, y, size, Kind.PULLEY)
            if (far(first, candidate) && fits(candidate, null)) {
                nodes += candidate
                belts += first to candidate
                return candidate
            }
        }
        return null
    }

    /** Pose une roue de genre [kind] qui engrène avec [from] et avec rien d'autre ; vers le haut de préférence. */
    private fun step(
        from: Node,
        sizes: List<GearSize>,
        kind: Kind,
    ): Node? {
        var best: Node? = null
        var bestScore = Double.MAX_VALUE
        var found = 0
        var tries = 0
        while (found < CHOICES && tries++ < TRIES) {
            val size = sizes[rng.nextInt(sizes.size)]
            val vectors = LevelGenerator.vectors(from.size.radius + size.radius)
            val (dx, dy) = vectors[rng.nextInt(vectors.size)]
            val candidate = Node(from.x + dx, from.y + dy, size, kind)
            if (!inside(candidate) || !fits(candidate, from)) continue
            found++
            val score = candidate.y + rng.next() * JITTER
            if (score < bestScore) {
                best = candidate
                bestScore = score
            }
        }
        return best?.also { nodes += it }
    }

    /** Un axe leurre, à portée d'une roue existante. */
    private fun decoy(): Node? {
        repeat(TRIES) {
            val base = nodes[rng.nextInt(nodes.size)]
            // Le leurre a la bonne distance pour une roue de la boîte : il est tentant.
            val sizes = nodes.filter { it.kind == Kind.PATH }.map { it.size } + spares
            val size = sizes[rng.nextInt(sizes.size)]
            val vectors = LevelGenerator.vectors(base.size.radius + size.radius)
            val (dx, dy) = vectors[rng.nextInt(vectors.size)]
            val candidate = Node(base.x + dx, base.y + dy, size, Kind.DECOY)
            val placeable = nodes.none { it.preset && Mechanism.collides(axle(it), it.size, axle(candidate), size) }
            if (inside(candidate) && placeable && nodes.none { distance2(it, candidate) < MIN_GAP2 }) {
                nodes += candidate
                return candidate
            }
        }
        return null
    }

    /** Une roue rouillée que guette un axe leurre : y poser la bonne roue coince tout. */
    private fun rusted(): Node? {
        val lures = nodes.filter { it.kind == Kind.DECOY }
        if (lures.isEmpty()) return null
        return step(lures[rng.nextInt(lures.size)], GearSize.entries, Kind.RUSTED)
    }

    private fun inside(n: Node) = n.x in MARGIN..params.width - MARGIN && n.y in MARGIN..params.height - MARGIN

    /** [n] ne heurte ni n'engrène aucune roue, sauf [from] ; aucun axe trop proche. */
    private fun fits(
        n: Node,
        from: Node?,
    ): Boolean =
        nodes.all { o ->
            when {
                o === from -> true
                distance2(o, n) < MIN_GAP2 -> false
                o.kind == Kind.DECOY -> true
                else -> distance2(o, n) > square(o.size.radius + n.size.radius)
            }
        }

    private fun far(
        a: Node,
        b: Node,
    ) = distance2(a, b) >= square(BELT_SPAN)

    private fun assemble(): Result {
        val order = nodes.indices.toMutableList()
        for (i in order.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            order[i] = order[j].also { order[j] = order[i] }
        }
        val id = IntArray(nodes.size).also { table -> order.forEachIndexed { axle, node -> table[node] = axle } }
        val axles = order.mapIndexed { axle, node -> Axle(axle, nodes[node].x, nodes[node].y) }
        val fixed =
            nodes.indices.mapNotNull { i ->
                val role =
                    when (nodes[i].kind) {
                        Kind.CRANK -> Role.CRANK
                        Kind.BELL -> Role.BELL
                        Kind.FIXED, Kind.PULLEY -> Role.FIXED
                        Kind.RUSTED -> Role.RUSTED
                        Kind.PATH, Kind.DECOY -> null
                    }
                role?.let { FixedGear(id[i], nodes[i].size, it) }
            }
        val solution = arrayOfNulls<GearSize>(nodes.size)
        nodes.forEachIndexed { i, n -> if (n.kind == Kind.PATH) solution[id[i]] = n.size }
        val tray = (solution.filterNotNull() + spares).sortedBy { it.ordinal }
        val links = belts.map { (a, b) -> Belt(id[nodes.indexOf(a)], id[nodes.indexOf(b)], params.crossed) }
        val bare = Level(axles, fixed.sortedBy { it.axle }, tray, links)
        val spins = Mechanism.motion(bare, solution.toList()).spins
        val withWants = bare.fixed.map { f -> if (f.role == Role.BELL && rng.next() < params.impose) f.copy(want = spins[f.axle]) else f }
        return Result(bare.copy(fixed = withWants), solution.toList())
    }

    private fun axle(n: Node) = Axle(0, n.x, n.y)

    private fun distance2(
        a: Node,
        b: Node,
    ): Int = square(a.x - b.x) + square(a.y - b.y)

    private fun square(v: Int) = v * v

    private companion object {
        const val MARGIN = 2
        const val TRIES = 40
        const val CHOICES = 4
        const val JITTER = 5.0
        const val MIN_GAP2 = 16
        const val BELT_SPAN = 7
        val BELL_SIZES = listOf(GearSize.SMALL, GearSize.MEDIUM)
    }
}
