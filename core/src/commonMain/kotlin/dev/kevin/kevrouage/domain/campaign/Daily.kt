package dev.kevin.kevrouage.domain.campaign

import dev.kevin.kevrouage.domain.generator.GenParams
import dev.kevin.kevrouage.domain.generator.LevelGenerator
import dev.kevin.kevrouage.domain.model.Level

/** Le mécanisme du jour : un niveau par jour, le même pour tout le monde (la graine est le jour). */
object Daily {
    private val PARAMS = GenParams(chain = 3, decoys = 3, spares = 1, belts = 1, rusted = 1, impose = 0.6)

    fun level(day: Long): Level = LevelGenerator.generate(PARAMS, DAY_SEED + day)

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
}
