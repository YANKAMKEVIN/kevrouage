package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kit.ui.skin.idlePhase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Le mouvement signature : un couple d'engrenages tracé au crayon bleu sur le plan, avec ses traits
 * d'axe et sa cote, qui tourne lentement comme si le dessin s'essayait. La grande roue fait un tour en
 * [PERIOD_MS], la petite suit au rapport des dents. Les contours sont calculés une fois par taille ;
 * l'angle est lu au dessin seulement (aucune recomposition). Immobile si les animations sont coupées.
 */
@Composable
fun EngrenageAuCrayon(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val phase by idlePhase(PERIOD_MS)
    Box(
        modifier.drawWithCache {
            val module = min(size.width / SPAN_X, size.height / SPAN_Y)
            val big = gearOutline(BIG, module)
            val small = gearOutline(SMALL, module)
            val rBig = module * BIG / 2
            val rSmall = module * SMALL / 2
            val cBig = Offset(size.width / 2 - rSmall * SHIFT, size.height / 2 + rSmall * DROP)
            val reach = rBig + rSmall
            val cSmall = Offset(cBig.x + reach * cos(CONTACT_RAD), cBig.y + reach * sin(CONTACT_RAD))
            // Au repos, une dent de la grande roue tombe dans un creux de la petite, sur la ligne des centres.
            val smallAt = CONTACT + HALF_TURN - (FULL / SMALL) * (HALF - CONTACT / (FULL / BIG))
            val line = LINE.toPx()
            val dash = axisDash(line * DASH_UNIT)
            val axis = Stroke(line, pathEffect = dash)
            onDrawBehind {
                val angle = phase * FULL
                drawAxes(cBig, rBig * AXIS, axis)
                drawAxes(cSmall, rSmall * AXIS, axis)
                drawCircle(EtabliColors.Pencil, rBig, cBig, alpha = PITCH_ALPHA, style = axis)
                translateGear(big, cBig, angle, line)
                translateGear(small, cSmall, smallAt - angle * BIG / SMALL, line)
                drawCircle(EtabliColors.Pencil, rBig * HUB, cBig, style = Stroke(line))
                drawCircle(EtabliColors.Pencil, rSmall * HUB, cSmall, style = Stroke(line))
                drawDimension(cBig, rBig, line)
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Une roue au crayon : le contour posé sur son centre, tourné de [degrees]. */
private fun DrawScope.translateGear(
    outline: Path,
    c: Offset,
    degrees: Float,
    line: Float,
) {
    rotate(degrees, c) {
        translate(c.x, c.y) { drawPath(outline, EtabliColors.Pencil, alpha = GEAR_ALPHA, style = Stroke(line * BOLD)) }
    }
}

/** Les deux traits d'axe en croix, qui débordent de la roue. */
private fun DrawScope.drawAxes(
    c: Offset,
    reach: Float,
    style: Stroke,
) {
    drawLine(EtabliColors.Pencil, Offset(c.x - reach, c.y), Offset(c.x + reach, c.y), style.width, pathEffect = style.pathEffect)
    drawLine(EtabliColors.Pencil, Offset(c.x, c.y - reach), Offset(c.x, c.y + reach), style.width, pathEffect = style.pathEffect)
}

/** La cote du diamètre sous la grande roue : deux lignes de rappel et la flèche double. */
private fun DrawScope.drawDimension(
    c: Offset,
    r: Float,
    line: Float,
) {
    val y = c.y + r * DIM_Y
    val head = line * HEAD
    drawLine(EtabliColors.Pencil, Offset(c.x - r, c.y + r * EXT_FROM), Offset(c.x - r, y + head), line)
    drawLine(EtabliColors.Pencil, Offset(c.x + r, c.y + r * EXT_FROM), Offset(c.x + r, y + head), line)
    drawLine(EtabliColors.Pencil, Offset(c.x - r, y), Offset(c.x + r, y), line)
    drawLine(EtabliColors.Pencil, Offset(c.x - r, y), Offset(c.x - r + head * 2, y - head), line)
    drawLine(EtabliColors.Pencil, Offset(c.x - r, y), Offset(c.x - r + head * 2, y + head), line)
    drawLine(EtabliColors.Pencil, Offset(c.x + r, y), Offset(c.x + r - head * 2, y - head), line)
    drawLine(EtabliColors.Pencil, Offset(c.x + r, y), Offset(c.x + r - head * 2, y + head), line)
}

/** Le contour d'une roue de [teeth] dents au module [module], centré sur l'origine. */
internal fun gearOutline(
    teeth: Int,
    module: Float,
): Path {
    val path = Path()
    val pitch = module * teeth / 2
    val outer = pitch + module
    val root = pitch - module * ROOT
    val step = 2 * PI / teeth
    for (k in 0 until teeth) {
        val a = k * step
        val points =
            arrayOf(
                root to a - step * 0.25,
                outer to a - step * 0.12,
                outer to a + step * 0.12,
                root to a + step * 0.25,
            )
        points.forEachIndexed { i, (r, t) ->
            val x = (r * cos(t)).toFloat()
            val y = (r * sin(t)).toFloat()
            if (k == 0 && i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
    }
    path.close()
    return path
}

private const val PERIOD_MS = 36_000
private const val FULL = 360f
private const val BIG = 18
private const val SMALL = 11
private const val HALF = 0.5f
private const val HALF_TURN = 180f
private const val CONTACT = -28f
private val CONTACT_RAD = (CONTACT * PI / 180).toFloat()
private const val DROP = 0.35f
private const val BOLD = 1.4f
private const val SPAN_X = 34f
private const val SPAN_Y = 28f
private const val SHIFT = 1f
private const val ROOT = 1.25f
private const val AXIS = 1.3f
private const val HUB = 0.22f
private const val PITCH_ALPHA = 0.6f
private const val GEAR_ALPHA = 0.9f
private const val DIM_Y = 1.28f
private const val EXT_FROM = 0.2f
private const val HEAD = 3f
private const val DASH_UNIT = 2f
private val LINE = 1.5.dp
