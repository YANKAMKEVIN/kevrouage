package dev.kevin.kevrouage.theme

import dev.kevin.kevrouage.domain.model.GearSize

/**
 * La palette de l'atelier, en entiers ARGB (Kotlin pur : vérifiée par les tests du moteur, reprise
 * telle quelle par l'interface). Fond crème, encre brune, une seule couleur d'action (l'indigo des
 * pagnes teints), le bois de la planche ; les trois tailles de roue ont chacune leur métal (cuivre,
 * laiton, acier), en plus de leur nombre de points et de dents.
 */
object Palette {
    const val SAND = 0xFFF8EED9
    const val SAND_DEEP = 0xFFEEDDBB
    const val SAND_LINE = 0xFFD9BF8C
    const val PAPER = 0xFFFFFBF2
    const val INK = 0xFF43281A
    const val INK_SOFT = 0xFF6A4A35
    const val INK_FAINT = 0x666A4A35
    const val ACTION = 0xFF3550A8
    const val ACTION_LIGHT = 0xFF5B78D0
    const val ACTION_DEEP = 0xFF22387E
    const val SUN = 0xFFFFC53D
    const val SUN_DEEP = 0xFFD98A0B
    const val DANGER = 0xFFD2452B
    const val GOOD = 0xFF1C7FA0
    const val WOOD = 0xFFE4BA7E
    const val WOOD_DEEP = 0xFFCB9660
    const val WOOD_GRAIN = 0xFFB98450
    const val WOOD_EDGE = 0xFF8E5A33
    const val IRON = 0xFF4A5563
    const val IRON_LIGHT = 0xFF6E7B8B
    const val RUST = 0xFF7A3B22
    const val RUST_LIGHT = 0xFFA4583A
    const val GLASS = 0xFF23344A
    const val WHITE = 0xFFFFFFFF
    const val SHADOW = 0x33301808
    const val SCRIM = 0xB82A1608

    /** Le voile, opaque (pour vérifier le contraste du texte posé dessus). */
    const val SCRIM_SOLID = 0xFF2A1608

    /** Métal d'une roue posable, et sa nuance sombre (dents, contour). */
    fun metal(size: GearSize): Long =
        when (size) {
            GearSize.SMALL -> 0xFFDA7B3E
            GearSize.MEDIUM -> 0xFFE8BD45
            GearSize.LARGE -> 0xFF8FA6B8
        }

    fun metalDeep(size: GearSize): Long =
        when (size) {
            GearSize.SMALL -> 0xFF6E2E0C
            GearSize.MEDIUM -> 0xFF6E5006
            GearSize.LARGE -> 0xFF2F4354
        }
}

/** Mesures de couleur : contraste WCAG et simulation des daltonismes (Machado, 2009), en Kotlin pur. */
object ColorVision {
    enum class View(
        val matrix: Array<DoubleArray>,
    ) {
        NORMAL(arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))),
        PROTAN(
            arrayOf(
                doubleArrayOf(0.152286, 1.052583, -0.204868),
                doubleArrayOf(0.114503, 0.786281, 0.099216),
                doubleArrayOf(-0.003882, -0.048116, 1.051998),
            ),
        ),
        DEUTAN(
            arrayOf(
                doubleArrayOf(0.367322, 0.860646, -0.227968),
                doubleArrayOf(0.280085, 0.672501, 0.047413),
                doubleArrayOf(-0.011820, 0.042940, 0.968881),
            ),
        ),
        TRITAN(
            arrayOf(
                doubleArrayOf(1.255528, -0.076749, -0.178779),
                doubleArrayOf(-0.078411, 0.930809, 0.147602),
                doubleArrayOf(0.004733, 0.691367, 0.303900),
            ),
        ),
    }

    private fun channel(
        argb: Long,
        shift: Int,
    ): Double {
        val c = ((argb shr shift) and BYTE).toDouble() / BYTE
        return if (c <= SRGB_KNEE) c / SRGB_SLOPE else kotlin.math.exp(SRGB_GAMMA * kotlin.math.ln((c + SRGB_OFFSET) / (1 + SRGB_OFFSET)))
    }

    private fun linear(argb: Long) = doubleArrayOf(channel(argb, RED), channel(argb, GREEN), channel(argb, BLUE))

    fun luminance(argb: Long): Double = linear(argb).let { LUMA_R * it[0] + LUMA_G * it[1] + LUMA_B * it[2] }

    /** Rapport de contraste WCAG entre deux couleurs opaques. */
    fun contrast(
        a: Long,
        b: Long,
    ): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + FLARE) / (minOf(la, lb) + FLARE)
    }

    /** Écart de couleur (ΔE 1976) entre [a] et [b] telles que les voit [view]. */
    fun deltaE(
        a: Long,
        b: Long,
        view: View = View.NORMAL,
    ): Double {
        val la = lab(simulate(linear(a), view.matrix))
        val lb = lab(simulate(linear(b), view.matrix))
        return kotlin.math.sqrt((0..2).sumOf { (la[it] - lb[it]) * (la[it] - lb[it]) })
    }

    private fun simulate(
        v: DoubleArray,
        m: Array<DoubleArray>,
    ) = DoubleArray(3) { r -> (m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2]).coerceIn(0.0, 1.0) }

    private fun lab(v: DoubleArray): DoubleArray {
        fun f(t: Double) = if (t > LAB_KNEE) kotlin.math.cbrt(t) else LAB_SLOPE * t + LAB_OFFSET
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / WHITE_X)
        val fy = f(LUMA_R * v[0] + LUMA_G * v[1] + LUMA_B * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / WHITE_Z)
        return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private const val BYTE = 0xFFL
    private const val RED = 16
    private const val GREEN = 8
    private const val BLUE = 0
    private const val SRGB_KNEE = 0.04045
    private const val SRGB_SLOPE = 12.92
    private const val SRGB_GAMMA = 2.4
    private const val SRGB_OFFSET = 0.055
    private const val LUMA_R = 0.2126
    private const val LUMA_G = 0.7152
    private const val LUMA_B = 0.0722
    private const val FLARE = 0.05
    private const val LAB_KNEE = 0.008856
    private const val LAB_SLOPE = 7.787
    private const val LAB_OFFSET = 16.0 / 116
    private const val WHITE_X = 0.95047
    private const val WHITE_Z = 1.08883
}
