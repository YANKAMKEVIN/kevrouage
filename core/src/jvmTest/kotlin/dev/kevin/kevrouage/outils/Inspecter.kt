package dev.kevin.kevrouage.outils

import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.domain.solver.Solver
import kotlin.test.Test

/**
 * Outil de conception : génère les 60 niveaux de la campagne et affiche, pour chacun, le temps de
 * génération, le nombre de roues de la solution, le nombre d'axes et l'effort du solveur (la courbe de
 * difficulté se lit dans cette dernière colonne). À lancer avec `KEV_INSPECTER=1`.
 */
class Inspecter {
    @Test
    fun `inspecte la campagne`() {
        if (System.getenv("KEV_INSPECTER") == null) return
        for (number in 1..Campaign.LEVELS + 2) {
            val start = System.nanoTime()
            val level = Campaign.level(number)
            val ms = (System.nanoTime() - start) / 1_000_000
            val analysis = Solver.analyse(level)
            println(
                "niveau $number : ${ms} ms, par ${analysis.par}, solutions ${analysis.solutions}, " +
                    "axes ${level.axles.size}, boîte ${level.tray.size}, effort ${analysis.nodes}",
            )
        }
    }
}
