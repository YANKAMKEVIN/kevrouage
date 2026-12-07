package dev.kevin.kevrouage.theme

import dev.kevin.kevrouage.domain.model.GearSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** L'habillage « Établi et plans au crayon » est vérifié, pas supposé : chaque texte se lit sur ce qui le porte. */
class EtabliPaletteTest {
    private fun assertContrast(
        name: String,
        fg: Long,
        bg: Long,
        min: Double = TEXT,
    ) {
        val c = ColorVision.contrast(fg, bg)
        assertTrue(c >= min, "$name : $c")
    }

    @Test
    fun `le calque se lit sur l'acier et sur le bois de l'etabli`() {
        val grounds = listOf(EtabliPalette.STEEL, EtabliPalette.STEEL_DEEP, EtabliPalette.OILED_WOOD, EtabliPalette.OILED_WOOD_DEEP)
        grounds.forEach { bg ->
            assertContrast("calque sur ${bg.toString(HEX)}", EtabliPalette.TRACING, bg)
            assertContrast("calque passé sur ${bg.toString(HEX)}", EtabliPalette.TRACING_FADED, bg)
        }
        assertContrast("calque sur la face d'un écrou", EtabliPalette.TRACING, EtabliPalette.STEEL_LIGHT)
        assertContrast("calque sur le voile", EtabliPalette.TRACING, EtabliPalette.SCRIM_SOLID)
    }

    @Test
    fun `le graphite et la mine bleue se lisent sur le calque`() {
        for (paper in listOf(EtabliPalette.TRACING, EtabliPalette.TRACING_LIGHT)) {
            assertContrast("graphite", EtabliPalette.GRAPHITE, paper)
            assertContrast("graphite doux", EtabliPalette.GRAPHITE_SOFT, paper)
            assertContrast("crayon appuyé", EtabliPalette.PENCIL_DARK, paper)
            assertContrast("alerte", EtabliPalette.ALERT, paper)
            // Le crayon bleu ne sert qu'aux traits (cotes, axes) : il lui faut le contraste d'un élément graphique.
            assertContrast("trait de crayon", EtabliPalette.PENCIL, paper, GRAPHIC)
        }
    }

    @Test
    fun `l'action orange porte du graphite, et l'alerte du blanc`() {
        assertContrast("graphite sur orange", EtabliPalette.GRAPHITE, EtabliPalette.SAFETY)
        assertContrast("blanc sur alerte", EtabliPalette.WHITE, EtabliPalette.ALERT)
        assertContrast("orange (icônes, étoiles) sur l'acier", EtabliPalette.SAFETY, EtabliPalette.STEEL, GRAPHIC)
        assertContrast("biseau de l'orange sur le calque", EtabliPalette.SAFETY_DEEP, EtabliPalette.TRACING, GRAPHIC)
    }

    @Test
    fun `les roues et leurs marques se detachent du plan`() {
        GearSize.entries.forEach { size ->
            assertContrast("$size sur le calque", Palette.metalDeep(size), EtabliPalette.TRACING, GRAPHIC)
            assertContrast("$size dans la boîte d'acier", Palette.metal(size), EtabliPalette.STEEL_DEEP, GRAPHIC)
        }
    }

    @Test
    fun `les quatre couleurs de la planche sont celles de la direction artistique`() {
        assertEquals(0xFF3B4046, EtabliPalette.STEEL)
        assertEquals(0xFFD8D2C2, EtabliPalette.TRACING)
        assertEquals(0xFFE08A1E, EtabliPalette.SAFETY)
        assertEquals(0xFF2F6FB0, EtabliPalette.PENCIL)
    }

    private companion object {
        const val TEXT = 4.5
        const val GRAPHIC = 3.0
        const val HEX = 16
    }
}
