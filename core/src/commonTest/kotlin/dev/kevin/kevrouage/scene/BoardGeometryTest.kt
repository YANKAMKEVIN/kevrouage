package dev.kevin.kevrouage.scene

import dev.kevin.kevrouage.LINE
import dev.kevin.kevrouage.M
import dev.kevin.kevrouage.S
import dev.kevin.kevrouage.domain.campaign.Campaign
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.place
import dev.kevin.kevrouage.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardGeometryTest {
    private val g = BoardGeometry(360f, 560f, LINE)

    @Test
    fun `la planche tient dans sa zone - la boite dessous`() {
        assertEquals(560f * 0.2f, g.trayHeight, 0.01f)
        LINE.axles.indices.forEach { i ->
            val p = g.axle(i)
            val reach = g.radius(GearSize.LARGE)
            assertTrue(p.x - reach >= 0f && p.x + reach <= g.width, "axe $i en x")
            assertTrue(p.y - reach >= 0f && p.y + reach <= g.boardHeight, "axe $i en y")
        }
        assertEquals(g.unit * 3, g.radius(M), 0.001f)
    }

    @Test
    fun `chaque niveau de la campagne tient a l'ecran avec des axes assez espaces pour le doigt`() {
        for (n in 1..Campaign.LEVELS) {
            val level = Campaign.level(n)
            // Plateau d'un téléphone de 360 x 800 dp, une fois les barres retirées.
            val geo = BoardGeometry(360f, 580f, level)
            // Deux axes sont toujours à 4 crans au moins : 4 crans font au moins 44 dp à l'écran.
            assertTrue(geo.unit * 4 >= 44f, "niveau $n : un cran fait ${geo.unit}")
            val close =
                level.axles.minOf { a ->
                    level.axles.filter { it != a }.minOf {
                        (it.x - a.x) * (it.x - a.x) +
                            (it.y - a.y) * (it.y - a.y)
                    }
                }
            assertTrue(close >= 16, "niveau $n : deux axes trop proches")
        }
    }

    @Test
    fun `le doigt trouve l'axe le plus proche et la roue du joueur`() {
        val p = g.axle(1)
        assertEquals(1, g.nearestAxle(Pt(p.x + 3f, p.y - 2f)))
        assertEquals(-1, g.nearestAxle(Pt(-500f, -500f)))
        val state = Rules.initial(LINE).play(place(1, S))
        assertEquals(1, g.playerGearAt(state, Pt(p.x + g.unit, p.y)))
        assertEquals(-1, g.playerGearAt(state, g.axle(0)))
        assertEquals(-1, g.playerGearAt(Rules.initial(LINE), p))
    }

    @Test
    fun `la boite a une case par taille - toujours au meme endroit`() {
        GearSize.entries.forEach { size ->
            val c = g.traySlot(size)
            assertTrue(c.y > g.boardHeight)
            assertEquals(size, g.trayAt(c))
            assertTrue(g.trayRadius(size) <= g.slotSize / 2)
        }
        assertTrue(g.traySlot(GearSize.SMALL).x < g.traySlot(GearSize.LARGE).x)
        assertNull(g.trayAt(Pt(10f, 10f)))
        assertNull(g.trayAt(Pt(g.traySlot(GearSize.SMALL).x, g.height + 400f)))
        assertEquals(5f, Pt(0f, 0f).distanceTo(Pt(3f, 4f)), 0.001f)
    }
}
