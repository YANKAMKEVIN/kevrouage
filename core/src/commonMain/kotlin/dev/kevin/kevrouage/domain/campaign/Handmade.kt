package dev.kevin.kevrouage.domain.campaign

import dev.kevin.kevrouage.domain.model.Axle
import dev.kevin.kevrouage.domain.model.FixedGear
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Level
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.model.Spin

/**
 * Les quatre niveaux faits main : une règle chacun, apprise en jouant.
 *  1. Poser une roue : un seul geste fait sonner la cloche.
 *  2. Les tailles : seule la grande roue comble l'écart.
 *  3. Le sens : le chemin court fait tourner la cloche à l'envers, il faut deux roues.
 *  4. Le blocage : trois roues en boucle se coincent ; l'autre chemin passe.
 */
internal object Handmade {
    private fun axles(vararg points: Pair<Int, Int>) = points.mapIndexed { i, (x, y) -> Axle(i, x, y) }

    private fun crank(axle: Int) = FixedGear(axle, GearSize.MEDIUM, Role.CRANK)

    val LEVELS: List<Level> =
        listOf(
            Level(
                axles(8 to 18, 8 to 12, 8 to 7),
                listOf(crank(0), FixedGear(2, GearSize.SMALL, Role.BELL)),
                listOf(GearSize.MEDIUM),
            ),
            Level(
                axles(8 to 19, 8 to 12, 8 to 6),
                listOf(crank(0), FixedGear(2, GearSize.SMALL, Role.BELL)),
                listOf(GearSize.SMALL, GearSize.LARGE),
            ),
            Level(
                axles(8 to 20, 8 to 14, 8 to 9, 12 to 17, 12 to 12),
                listOf(crank(0), FixedGear(2, GearSize.SMALL, Role.BELL, want = Spin.CCW)),
                listOf(GearSize.SMALL, GearSize.MEDIUM, GearSize.MEDIUM),
            ),
            Level(
                axles(8 to 20, 8 to 14, 12 to 17, 16 to 14, 12 to 11),
                listOf(crank(0), FixedGear(1, GearSize.MEDIUM, Role.FIXED), FixedGear(3, GearSize.MEDIUM, Role.BELL)),
                listOf(GearSize.SMALL, GearSize.SMALL),
            ),
        )
}
