package dev.kevin.kevrouage.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.theme.Palette
import dev.kevin.kevrouage.ui.theme.AtelierColors
import dev.kevin.kevrouage.ui.theme.metal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * Les couleurs de l'interface sont celles de [Palette], dont les contrastes et la tenue aux daltonismes
 * sont vérifiés dans les tests du moteur : ici, on vérifie seulement que rien ne s'est perdu en route.
 */
class PaletteTest {
    @Test
    fun `l'interface reprend la palette verifiee`() {
        assertEquals(Color(Palette.INK), AtelierColors.Ink)
        assertEquals(Color(Palette.PAPER), AtelierColors.Paper)
        assertEquals(Color(Palette.ACTION), AtelierColors.Action)
        assertEquals(Color(Palette.DANGER), AtelierColors.Danger)
        assertEquals(Color(Palette.GOOD), AtelierColors.Good)
        assertEquals(Color(Palette.WOOD), AtelierColors.Wood)
    }

    @Test
    fun `chaque taille de roue a son metal`() {
        GearSize.entries.forEach {
            assertEquals(Color(Palette.metal(it)), it.metal.main)
            assertEquals(Color(Palette.metalDeep(it)), it.metal.deep)
        }
        assertNotEquals(GearSize.SMALL.metal, GearSize.LARGE.metal)
    }
}
