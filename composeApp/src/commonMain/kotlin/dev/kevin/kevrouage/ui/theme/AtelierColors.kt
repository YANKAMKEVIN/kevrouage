package dev.kevin.kevrouage.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.theme.Palette

/**
 * Palette de l'atelier, reprise de [Palette] (Kotlin pur, vérifiée par les tests du moteur) : fond
 * crème, encre brune, bois de la planche, une seule couleur d'action (l'indigo). Ce qui se joue est
 * métallique et saturé ; tout le reste est pâle.
 */
object AtelierColors {
    val Sand = Color(Palette.SAND)
    val SandDeep = Color(Palette.SAND_DEEP)
    val SandLine = Color(Palette.SAND_LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_FAINT)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.SUN)
    val SunDeep = Color(Palette.SUN_DEEP)
    val Danger = Color(Palette.DANGER)
    val Good = Color(Palette.GOOD)
    val Wood = Color(Palette.WOOD)
    val WoodDeep = Color(Palette.WOOD_DEEP)
    val WoodGrain = Color(Palette.WOOD_GRAIN)
    val WoodEdge = Color(Palette.WOOD_EDGE)
    val Iron = Color(Palette.IRON)
    val IronLight = Color(Palette.IRON_LIGHT)
    val Rust = Color(Palette.RUST)
    val RustLight = Color(Palette.RUST_LIGHT)
    val Glass = Color(Palette.GLASS)
    val White = Color(Palette.WHITE)
    val Shadow = Color(Palette.SHADOW)
    val Scrim = Color(Palette.SCRIM)
}

/** Métal d'une roue posable et sa nuance sombre (dents, contour, points de taille). */
data class MetalColors(
    val main: Color,
    val deep: Color,
)

val GearSize.metal: MetalColors
    get() = MetalColors(Color(Palette.metal(this)), Color(Palette.metalDeep(this)))
