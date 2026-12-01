package dev.kevin.kevrouage.domain.model

/**
 * Tailles de roue. Le rayon est compté en crans de la planche (la grille des axes) ; toutes les roues
 * ont la même finesse de denture, donc n'importe lesquelles engrènent entre elles.
 */
enum class GearSize(
    val radius: Int,
) {
    SMALL(2),
    MEDIUM(3),
    LARGE(4),
    ;

    /** Nombre de dents : proportionnel au rayon. */
    val teeth: Int get() = radius * TEETH_PER_NOTCH

    companion object {
        const val TEETH_PER_NOTCH = 5
        val MAX_RADIUS: Int = LARGE.radius
    }
}

/** Sens de rotation vu de face (l'axe y descend : horaire = angle croissant). */
enum class Spin(
    val sign: Int,
) {
    CW(1),
    CCW(-1),
    ;

    val reversed: Spin get() = if (this == CW) CCW else CW
}

/** Un axe planté dans la planche, en crans. */
data class Axle(
    val id: Int,
    val x: Int,
    val y: Int,
)

/** Rôle d'une roue posée d'avance. */
enum class Role {
    /** La manivelle : c'est elle qui tourne et entraîne tout. */
    CRANK,

    /** Une cloche à faire sonner, parfois dans un sens imposé. */
    BELL,

    /** Une roue fixée à son axe : elle tourne librement mais ne se retire pas. */
    FIXED,

    /** Une roue rouillée : elle ne tourne pas, et coince tout ce qui l'entraîne. */
    RUSTED,
}

/** Roue posée d'avance sur l'axe [axle], qu'on ne peut pas retirer. [want] : sens imposé (cloches). */
data class FixedGear(
    val axle: Int,
    val size: GearSize,
    val role: Role,
    val want: Spin? = null,
)

/** Courroie entre deux axes à roue fixe : ils tournent dans le même sens, ou en sens inverse si elle est croisée. */
data class Belt(
    val a: Int,
    val b: Int,
    val crossed: Boolean = false,
)

/**
 * Un niveau : les axes de la planche, les roues posées d'avance (une manivelle, une ou deux cloches,
 * parfois des roues fixées ou rouillées), les courroies, et la boîte de roues à poser ([tray]).
 */
data class Level(
    val axles: List<Axle>,
    val fixed: List<FixedGear>,
    val tray: List<GearSize>,
    val belts: List<Belt> = emptyList(),
    val crankSpin: Spin = Spin.CW,
) {
    private val byAxle: Array<FixedGear?> =
        arrayOfNulls<FixedGear>(axles.size).also { table -> fixed.forEach { if (it.axle in table.indices) table[it.axle] = it } }

    val crank: FixedGear get() = fixed.first { it.role == Role.CRANK }

    val bells: List<FixedGear> get() = fixed.filter { it.role == Role.BELL }

    /** Roue posée d'avance sur l'axe [axle], s'il y en a une. */
    fun fixedAt(axle: Int): FixedGear? = byAxle.getOrNull(axle)

    /** Nombre de roues de taille [size] dans la boîte au départ. */
    fun trayCount(size: GearSize): Int = tray.count { it == size }

    /** Tailles présentes dans la boîte, de la plus petite à la plus grande. */
    val traySizes: List<GearSize> get() = tray.distinct().sortedBy { it.ordinal }

    companion object {
        /** Au plus 30 axes : l'état d'une planche tient dans un entier de 64 bits (2 bits par axe). */
        const val MAX_AXLES = 30
    }
}
