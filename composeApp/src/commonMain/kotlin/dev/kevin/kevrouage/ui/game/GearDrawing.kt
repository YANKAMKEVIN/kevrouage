package dev.kevin.kevrouage.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevrouage.domain.model.Spin
import dev.kevin.kevrouage.ui.theme.AtelierColors
import dev.kevin.kevrouage.ui.theme.MetalColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Point à la distance [r] de [c], dans la direction [a] (radians, l'axe y descend). */
fun polar(
    c: Offset,
    r: Float,
    a: Float,
): Offset = Offset(c.x + r * cos(a), c.y + r * sin(a))

/**
 * Contour d'une roue dentée de rayon primitif [pitch] : [teeth] dents trapézoïdales, la première centrée
 * sur l'angle [angle]. [depth] est la hauteur de référence des dents (un cran de la planche).
 */
fun gearPath(
    center: Offset,
    pitch: Float,
    teeth: Int,
    angle: Float,
    depth: Float,
): Path {
    val outer = pitch + depth * ADDENDUM
    val root = pitch - depth * DEDENDUM
    val step = (2 * PI / teeth).toFloat()
    val path = Path()
    for (k in 0 until teeth) {
        val a = angle + k * step
        val start = polar(center, root, a - step * HALF)
        if (k == 0) path.moveTo(start.x, start.y)
        listOf(
            polar(center, root, a - step * FLANK),
            polar(center, outer, a - step * TIP),
            polar(center, outer, a + step * TIP),
            polar(center, root, a + step * FLANK),
            polar(center, root, a + step * HALF),
        ).forEach { path.lineTo(it.x, it.y) }
    }
    path.close()
    return path
}

/**
 * Une roue de métal : ombre portée, denture, jante, moyeu et ses points de taille (un, deux ou trois :
 * la taille se lit sans la couleur). Les points tournent avec la roue, ce qui montre qu'elle tourne.
 */
@Suppress("LongParameterList")
fun DrawScope.drawGear(
    center: Offset,
    pitch: Float,
    teeth: Int,
    angle: Float,
    metal: MetalColors,
    unit: Float,
    dots: Int,
    alpha: Float = 1f,
) {
    val body = gearPath(center, pitch, teeth, angle, unit)
    translate(0f, unit * SHADOW_DROP) { drawPath(body, AtelierColors.Shadow, alpha = alpha) }
    drawPath(body, metal.main, alpha = alpha)
    drawPath(body, metal.deep, alpha = alpha, style = Stroke(unit * OUTLINE, join = StrokeJoin.Round))
    drawCircle(metal.deep, pitch - unit * RIM, center, alpha = alpha * RIM_ALPHA, style = Stroke(unit * OUTLINE))
    drawCircle(AtelierColors.White, pitch * SHINE, polar(center, pitch * SHINE_AT, -PI.toFloat() * 3 / 4), alpha = alpha * SHINE_ALPHA)
    for (i in 0 until dots) {
        val a = angle + i * (2 * PI / dots).toFloat()
        drawCircle(metal.deep, unit * DOT, polar(center, pitch * DOT_AT, a), alpha = alpha)
    }
    drawCircle(metal.deep, unit * HUB, center, alpha = alpha)
    drawCircle(AtelierColors.Paper, unit * PIN, center, alpha = alpha)
}

/**
 * Flèche courbe autour de [center] qui dit le sens de rotation [spin]. [filled] : flèche pleine
 * (le sens réel) ; sinon creuse (le sens attendu par une cloche).
 */
@Suppress("LongParameterList")
fun DrawScope.drawSpinArrow(
    center: Offset,
    radius: Float,
    spin: Spin,
    color: Color,
    width: Float,
    start: Float = -PI.toFloat() / 2,
) {
    val sweep = ARROW_SWEEP * spin.sign
    drawArc(
        color,
        startAngle = start * DEGREES,
        sweepAngle = sweep * DEGREES,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(width, cap = StrokeCap.Round),
    )
    val end = start + sweep
    val tip = polar(center, radius, end + HEAD_LEAD * spin.sign)
    val back = polar(center, radius, end - HEAD_BACK * spin.sign)
    val outward = Offset(cos(end), sin(end)) * (width * HEAD_WIDTH)
    val head =
        Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(back.x + outward.x, back.y + outward.y)
            lineTo(back.x - outward.x, back.y - outward.y)
            close()
        }
    drawPath(head, color)
}

private const val DEGREES = (180 / PI).toFloat()
private const val ADDENDUM = 0.34f
private const val DEDENDUM = 0.34f
private const val HALF = 0.5f
private const val FLANK = 0.3f
private const val TIP = 0.15f
private const val SHADOW_DROP = 0.16f
private const val OUTLINE = 0.1f
private const val RIM = 0.75f
private const val RIM_ALPHA = 0.5f
private const val SHINE = 0.16f
private const val SHINE_AT = 0.45f
private const val SHINE_ALPHA = 0.35f
private const val DOT = 0.3f
private const val DOT_AT = 0.55f
private const val HUB = 0.55f
private const val PIN = 0.22f
private const val ARROW_SWEEP = (PI * 1.25).toFloat()
private const val HEAD_LEAD = 0.18f
private const val HEAD_BACK = 0.06f
private const val HEAD_WIDTH = 1.4f
