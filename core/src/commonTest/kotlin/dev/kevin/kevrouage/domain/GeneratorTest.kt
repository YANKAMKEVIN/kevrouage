package dev.kevin.kevrouage.domain

import dev.kevin.kevrouage.domain.generator.GenParams
import dev.kevin.kevrouage.domain.generator.LevelGenerator
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeneratorTest {
    private val params = GenParams(chain = 3, decoys = 3, spares = 1, belts = 1, rusted = 1, impose = 1.0)

    @Test
    fun `meme graine - meme niveau`() {
        assertEquals(LevelGenerator.generate(params, 42), LevelGenerator.generate(params, 42))
        assertTrue(LevelGenerator.generate(params, 42) != LevelGenerator.generate(params, 43))
    }

    @Test
    fun `chaque niveau genere respecte ses parametres et n'a qu'une solution`() {
        for (seed in 1L..12L) {
            val level = LevelGenerator.generate(params, seed)
            assertNull(Rules.validate(level))
            val analysis = Solver.analyse(level)
            assertEquals(params.planned, analysis.par)
            assertEquals(1, analysis.solutions)
            assertEquals(1, level.belts.size)
            assertEquals(1, level.fixed.count { it.role == Role.RUSTED })
            assertTrue(level.bells.all { it.want != null })
            assertEquals(params.planned + params.spares, level.tray.size)
        }
    }

    @Test
    fun `deux cloches et des roues deja posees`() {
        val twin = GenParams(chain = 2, branch = 2, helpers = 1, decoys = 2, impose = 0.0)
        val level = LevelGenerator.generate(twin, 7)
        assertEquals(2, level.bells.size)
        assertTrue(level.bells.all { it.want == null })
        assertEquals(1, level.fixed.count { it.role == Role.FIXED })
        assertEquals(3, Solver.analyse(level).par)
    }

    @Test
    fun `des parametres impossibles sont refuses`() {
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(GenParams(chain = 0, decoys = 0), 1) }
        assertFailsWith<IllegalStateException> { LevelGenerator.generate(GenParams(chain = 6, decoys = 9, width = 6, height = 6), 1) }
    }
}
