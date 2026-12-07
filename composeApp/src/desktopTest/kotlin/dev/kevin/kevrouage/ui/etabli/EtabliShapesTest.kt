package dev.kevin.kevrouage.ui.etabli

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import dev.kevin.kevrouage.theme.EtabliPalette
import dev.kevin.kevrouage.ui.theme.EtabliColors
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Les pièces de l'habillage « Établi » sont de la géométrie : on vérifie qu'elles tiennent dans leur
 * case (rien ne déborde du bouton, de la clé ou de la tôle) et qu'elles ont la bonne forme.
 */
class EtabliShapesTest {
    @Test
    fun `l'ecrou a six pans reguliers`() {
        val b = hexagon(Offset(50f, 50f), 20f).getBounds()
        assertNear(40f, b.width)
        assertNear(20f * sqrt(3f), b.height)
        assertNear(50f, b.center.x)
        assertNear(50f, b.center.y)
    }

    @Test
    fun `la barre a six pans remplit exactement le bouton`() {
        val b = hexBar(Size(240f, 64f)).getBounds()
        assertNear(0f, b.left)
        assertNear(0f, b.top)
        assertNear(240f, b.right)
        assertNear(64f, b.bottom)
    }

    @Test
    fun `la cle plate tient dans sa case`() {
        val size = Size(100f, 46f)
        val b = wrench(size).getBounds()
        assertTrue(b.left >= 0f && b.top >= 0f && b.right <= size.width + EPS && b.bottom <= size.height + EPS, "clé : $b")
        assertTrue(b.width > size.width * MOSTLY, "la clé occupe sa longueur : $b")
    }

    @Test
    fun `les engrenages au crayon ont le diametre de leur module`() {
        val module = 10f
        val teeth = 18
        val outer = module * (teeth / 2f + 1)
        val b = gearOutline(teeth, module).getBounds()
        assertTrue(b.width <= 2 * outer + EPS && b.width >= 2 * outer * MOSTLY, "roue : $b")
        assertNear(0f, b.center.x, module / 2)
    }

    @Test
    fun `la tole est perforee partout et le bois a son fil`() {
        val size = Size(390f, 844f)
        val holes = perforations(size, 15f, 2.4f).getBounds()
        assertTrue(holes.left < 15f && holes.top < 15f, "trous dès le coin : $holes")
        assertTrue(holes.right >= size.width && holes.bottom >= size.height, "trous jusqu'au bout : $holes")
        assertTrue(perforations(size, 0f, 2f).isEmpty, "pas de pas, pas de trou")
        assertTrue(!woodGrain(Size(390f, 160f), 7f).isEmpty, "le fil du bois")
    }

    @Test
    fun `les roles du gabarit reprennent la palette de la planche`() {
        val roles = EtabliColors.Roles
        assertEquals(EtabliColors.Steel, roles.ground)
        assertEquals(EtabliColors.Tracing, roles.panel)
        assertEquals(EtabliColors.Safety, roles.accent)
        assertEquals(EtabliColors.Pencil, roles.highlight)
        assertEquals(Color(EtabliPalette.SAFETY), EtabliColors.Safety)
    }

    private fun assertNear(
        expected: Float,
        actual: Float,
        tolerance: Float = EPS,
    ) = assertTrue(abs(expected - actual) <= tolerance, "attendu $expected, obtenu $actual")

    private companion object {
        const val EPS = 0.5f
        const val MOSTLY = 0.9f
    }
}
