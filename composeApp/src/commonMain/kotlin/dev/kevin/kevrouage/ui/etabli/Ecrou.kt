package dev.kevin.kevrouage.ui.etabli

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.kevin.kevrouage.ui.theme.EtabliColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Contour d'un hexagone régulier de rayon [radius] (centre-sommet), le premier sommet à [angle] radians. */
fun hexagon(
    center: Offset,
    radius: Float,
    angle: Float = 0f,
    into: Path = Path(),
): Path {
    into.reset()
    for (k in 0 until SIDES) {
        val a = angle + k * STEP
        val p = Offset(center.x + radius * cos(a), center.y + radius * sin(a))
        if (k == 0) into.moveTo(p.x, p.y) else into.lineTo(p.x, p.y)
    }
    into.close()
    return into
}

/**
 * Barre à six pans vue de profil : un rectangle dont les deux bouts finissent en pointe à 120°, la forme
 * des boutons à texte. La pointe mesure [BAR_POINT] fois la hauteur.
 */
fun hexBar(
    size: Size,
    top: Float = 0f,
    into: Path = Path(),
): Path {
    val h = size.height - top
    val k = h * BAR_POINT
    into.reset()
    into.moveTo(k, top)
    into.lineTo(size.width - k, top)
    into.lineTo(size.width, top + h / 2)
    into.lineTo(size.width - k, size.height)
    into.lineTo(k, size.height)
    into.lineTo(0f, top + h / 2)
    into.close()
    return into
}

/** La barre à six pans comme forme Compose (contour de focus, découpe). */
object HexBarShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Generic(hexBar(size))
}

/** L'écrou vu de dessus comme forme Compose. */
object NutShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Generic(hexagon(Offset(size.width / 2, size.height / 2), min(size.width, size.height) / 2))
}

/** Les couleurs d'un écrou : sa face, l'arête du chanfrein, son reflet, et le trou taraudé. */
class NutColors(
    val face: Color,
    val edge: Color,
    val shine: Color,
    val hole: Color,
)

val SteelNut = NutColors(EtabliColors.SteelLight, EtabliColors.SteelDeep, EtabliColors.SteelShine, EtabliColors.SteelDeep)
val SafetyNut = NutColors(EtabliColors.Safety, EtabliColors.SafetyDeep, EtabliColors.TracingLight, EtabliColors.SteelDeep)

/**
 * Un écrou vu de dessus, tourné de [degrees] : six pans, l'ombre portée, le cercle du chanfrein, le trou
 * et ses filets. [path] est réutilisé d'une image à l'autre (aucune allocation pendant une animation).
 */
@Suppress("LongParameterList")
fun DrawScope.drawNut(
    center: Offset,
    radius: Float,
    degrees: Float,
    colors: NutColors,
    path: Path,
    hole: Float = HOLE,
) {
    val line = radius * LINE
    hexagon(center + Offset(0f, radius * DROP), radius, 0f, path)
    rotate(degrees, center + Offset(0f, radius * DROP)) { drawPath(path, Color.Black, alpha = SHADOW_ALPHA) }
    hexagon(center, radius, 0f, path)
    rotate(degrees, center) {
        drawPath(path, colors.face)
        drawPath(path, colors.edge, style = Stroke(line))
        // Les pans éclairés par le haut : un trait clair sur les trois arêtes supérieures.
        drawLine(colors.shine, center + polarOf(radius * INNER, PI.toFloat()), center + polarOf(radius * INNER, -PI.toFloat() / 3), line)
    }
    drawCircle(colors.edge, radius * CHAMFER, center, style = Stroke(line), alpha = CHAMFER_ALPHA)
    if (hole > 0f) {
        drawCircle(colors.hole, radius * hole, center)
        drawCircle(colors.edge, radius * hole * THREAD, center, style = Stroke(line * HALF))
    }
}

private fun polarOf(
    r: Float,
    a: Float,
) = Offset(r * cos(a), r * sin(a))

private const val SIDES = 6
private const val STEP = (2 * PI / SIDES).toFloat()
const val BAR_POINT = 0.29f
private const val HOLE = 0.44f
private const val THREAD = 0.8f
private const val CHAMFER = 0.82f
private const val CHAMFER_ALPHA = 0.55f
private const val INNER = 0.9f
private const val LINE = 0.07f
private const val DROP = 0.1f
private const val SHADOW_ALPHA = 0.35f
private const val HALF = 0.5f
