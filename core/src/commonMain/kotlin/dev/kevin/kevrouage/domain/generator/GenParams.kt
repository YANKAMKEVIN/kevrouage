package dev.kevin.kevrouage.domain.generator

/**
 * Paramètres d'un niveau généré. Les distances sont en crans ; la planche fait [width] x [height].
 */
data class GenParams(
    /** Roues à poser sur le chemin de la manivelle à la première cloche. */
    val chain: Int,
    /** Axes leurres, plantés près du mécanisme. */
    val decoys: Int,
    /** Roues en trop dans la boîte. */
    val spares: Int = 0,
    /** Courroies sur le chemin (0 ou 1). */
    val belts: Int = 0,
    /** Courroie croisée (elle inverse le sens). */
    val crossed: Boolean = false,
    /** Roues rouillées, chacune guettée par un axe leurre. */
    val rusted: Int = 0,
    /** Roues à poser vers une deuxième cloche (0 : une seule cloche). */
    val branch: Int = 0,
    /** Roues du chemin déjà posées d'avance (fixées). */
    val helpers: Int = 0,
    /** Probabilité qu'une cloche impose son sens. */
    val impose: Double = 0.5,
    val width: Int = 16,
    val height: Int = 22,
) {
    /** Nombre de roues de la solution prévue. */
    val planned: Int get() = chain + branch - helpers
}
