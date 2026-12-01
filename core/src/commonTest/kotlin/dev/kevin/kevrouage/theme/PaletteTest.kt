package dev.kevin.kevrouage.theme

import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.theme.ColorVision.View
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG), lisibilité des marques posées sur
 * les roues, et couleurs qui portent une règle (les trois métaux, la rouille, juste / faux) qui restent
 * distinctes pour les trois daltonismes.
 */
class PaletteTest {
    @Test
    fun `les textes ont un contraste d'au moins 4 -5 sur leurs fonds`() {
        val pairs =
            mapOf(
                "encre sur papier" to (Palette.INK to Palette.PAPER),
                "encre sur crème" to (Palette.INK to Palette.SAND),
                "encre sur crème foncé" to (Palette.INK to Palette.SAND_DEEP),
                "encre sur jaune" to (Palette.INK to Palette.SUN),
                "encre douce sur papier" to (Palette.INK_SOFT to Palette.PAPER),
                "encre douce sur crème" to (Palette.INK_SOFT to Palette.SAND),
                "encre douce sur crème foncé" to (Palette.INK_SOFT to Palette.SAND_DEEP),
                "blanc sur le bouton d'action" to (Palette.WHITE to Palette.ACTION),
                "blanc sur son contour" to (Palette.WHITE to Palette.ACTION_DEEP),
                "blanc sur le voile" to (Palette.WHITE to Palette.SCRIM_SOLID),
            )
        pairs.forEach { (name, colors) ->
            val ratio = ColorVision.contrast(colors.first, colors.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `les marques des roues se lisent sur leur metal`() {
        GearSize.entries.forEach { size ->
            val ratio = ColorVision.contrast(Palette.metalDeep(size), Palette.metal(size))
            assertTrue(ratio >= MARK_CONTRAST, "$size : $ratio")
            assertTrue(ColorVision.contrast(Palette.metalDeep(size), Palette.WOOD) >= MARK_CONTRAST, "$size sur le bois")
        }
        assertTrue(ColorVision.contrast(Palette.WHITE, Palette.RUST) >= MARK_CONTRAST)
        assertTrue(ColorVision.contrast(Palette.WHITE, Palette.IRON) >= MARK_CONTRAST)
    }

    @Test
    fun `les couleurs qui portent une regle restent distinctes pour les trois daltonismes`() {
        val rule = GearSize.entries.map { Palette.metal(it) } + Palette.RUST + Palette.IRON
        View.entries.forEach { view ->
            for (i in rule.indices) {
                for (j in i + 1 until rule.size) {
                    val d = ColorVision.deltaE(rule[i], rule[j], view)
                    assertTrue(d >= MIN_DISTANCE, "$view : couleurs $i et $j trop proches ($d)")
                }
            }
            val verdict = ColorVision.deltaE(Palette.GOOD, Palette.DANGER, view)
            assertTrue(verdict >= MIN_DISTANCE, "$view : juste et faux trop proches ($verdict)")
        }
    }

    @Test
    fun `aucun metal ne ressemble a la couleur d'action`() {
        GearSize.entries.forEach { size ->
            val d = ColorVision.deltaE(Palette.metal(size), Palette.ACTION)
            assertTrue(d >= MIN_DISTANCE, "$size trop proche de l'indigo ($d)")
        }
    }

    @Test
    fun `les mesures de reference`() {
        assertEquals(21.0, ColorVision.contrast(0xFF000000, 0xFFFFFFFF), 0.01)
        assertEquals(1.0, ColorVision.contrast(Palette.INK, Palette.INK), 0.0001)
        assertEquals(0.0, ColorVision.deltaE(Palette.SUN, Palette.SUN, View.TRITAN), 0.0001)
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val MARK_CONTRAST = 3.0

        /** Écart (ΔE 1976) en dessous duquel deux teintes se confondent d'un coup d'œil. */
        const val MIN_DISTANCE = 12.0
    }
}
