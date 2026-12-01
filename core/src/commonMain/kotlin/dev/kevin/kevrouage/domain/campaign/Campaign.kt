package dev.kevin.kevrouage.domain.campaign

import dev.kevin.kevrouage.domain.generator.GenParams
import dev.kevin.kevrouage.domain.generator.LevelGenerator
import dev.kevin.kevrouage.domain.model.Level

/** Une nouveauté de l'atelier, annoncée à l'avance puis débloquée à son niveau. */
enum class Feature(
    val level: Int,
) {
    BELTS(11),
    RUSTED(21),
    TWO_BELLS(31),
    CROSSED(41),
}

/** Ce que le premier passage d'un niveau apprend au joueur (une règle à la fois, par l'action). */
enum class Lesson { PLACE, SIZES, DIRECTION, JAM }

/**
 * La campagne : 60 niveaux en 6 ateliers de 10. Les quatre premiers sont faits main (ils apprennent les
 * règles), les autres sortent du générateur avec une graine fixe : ils sont figés, et tous vérifiés par
 * le solveur dans les tests. Après le niveau 60, l'atelier continue sans fin : pas de mur.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    fun level(number: Int): Level {
        require(number >= 1) { "Les niveaux commencent à 1" }
        Handmade.LEVELS.getOrNull(number - 1)?.let { return it }
        return LevelGenerator.generate(params(number), seed(number))
    }

    fun lesson(number: Int): Lesson? = Lesson.entries.getOrNull(number - 1)

    /** Atelier (0..5) du niveau ; au-delà de la campagne, le dernier. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Niveaux corsés : le 5e et le 10e de chaque atelier. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain coffre, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    fun seed(number: Int): Long = if (number <= LEVELS) number * SEED_STEP else ENDLESS_SEED + number

    /**
     * Paramètres du générateur : le chemin s'allonge et les leurres se multiplient d'atelier en atelier,
     * avec un pic sur les niveaux corsés et un répit juste après.
     */
    fun params(number: Int): GenParams {
        val stage = stage(number)
        val step = if (number > LEVELS) STAGE - 1 else (number - 1) % STAGE
        val hard = isHard(number) || number > LEVELS
        val base = STAGE_PARAMS[stage]
        return base.copy(
            chain = base.chain + if (hard) 1 else 0,
            decoys = base.decoys + step / GROWTH + if (hard) 1 else 0,
            // Une courroie un niveau sur deux à partir du deuxième atelier, pour varier les mécanismes.
            belts = if (stage >= 1 && (number % 2 == 1 || stage == 1)) 1 else 0,
            crossed = base.crossed && number % 4 != 3,
        )
    }

    private const val GROWTH = 4
    private const val SEED_STEP = 1_009L
    private const val ENDLESS_SEED = 70_000L

    private val STAGE_PARAMS =
        listOf(
            GenParams(chain = 2, decoys = 2, spares = 1, impose = 0.5, width = 14, height = 20),
            GenParams(chain = 2, decoys = 3, spares = 1, impose = 0.5),
            GenParams(chain = 3, decoys = 3, spares = 1, rusted = 1, impose = 0.6, width = 17, height = 23),
            GenParams(chain = 2, branch = 2, decoys = 3, spares = 1, rusted = 1, impose = 0.6, width = 19, height = 25),
            GenParams(chain = 4, decoys = 4, spares = 2, crossed = true, rusted = 1, impose = 0.7, width = 18, height = 24),
            GenParams(chain = 3, branch = 2, decoys = 4, spares = 2, crossed = true, rusted = 1, impose = 0.7, width = 19, height = 25),
        )
}
