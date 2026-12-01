package dev.kevin.kevrouage.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevrouage.domain.model.Belt
import dev.kevin.kevrouage.domain.model.FixedGear
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Role
import dev.kevin.kevrouage.scene.BoardGeometry
import dev.kevin.kevrouage.scene.GearPose
import dev.kevin.kevrouage.ui.theme.AtelierColors
import dev.kevin.kevrouage.ui.theme.MetalColors
import dev.kevin.kevrouage.ui.theme.metal
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.hypot

/** Centre d'un axe en coordonnées de dessin. */
fun BoardGeometry.center(axle: Int): Offset = axle(axle).let { Offset(it.x, it.y) }

/**
 * La planche de bois clair : veinure, et une frise pyrogravée sur le pourtour (traits et points,
 * comme les motifs brûlés des ateliers d'ici). Elle ne bouge jamais.
 */
fun DrawScope.drawPlank(g: BoardGeometry) {
    val inset = g.unit * PLANK_INSET
    val top = Offset(inset, inset)
    val plank = Size(g.width - 2 * inset, g.boardHeight - 2 * inset)
    val corner = CornerRadius(g.unit * CORNER)
    drawRoundRect(AtelierColors.Shadow, top + Offset(0f, g.unit * SHADOW), plank, corner)
    drawRoundRect(AtelierColors.Wood, top, plank, corner)
    var y = top.y + g.unit * GRAIN
    var row = 0
    while (y < top.y + plank.height - g.unit) {
        val wave =
            Path().apply {
                moveTo(top.x + g.unit, y)
                val bend = if (row % 2 == 0) g.unit * BEND else -g.unit * BEND
                quadraticTo(g.width / 2, y + bend, g.width - top.x - g.unit, y)
            }
        drawPath(wave, AtelierColors.WoodGrain, alpha = GRAIN_ALPHA, style = Stroke(g.unit * THIN))
        y += g.unit * GRAIN
        row++
    }
    drawFrieze(top, plank, g.unit)
    drawRoundRect(AtelierColors.WoodEdge, top, plank, corner, style = Stroke(g.unit * EDGE))
}

/** Frise du pourtour : une suite de tirets et de points, régulière. */
private fun DrawScope.drawFrieze(
    top: Offset,
    plank: Size,
    unit: Float,
) {
    val band = unit * BAND
    val step = unit * FRIEZE_STEP
    var x = top.x + band
    var i = 0
    while (x < top.x + plank.width - band) {
        for (y in listOf(top.y + band / 2, top.y + plank.height - band / 2)) {
            if (i % 2 == 0) {
                drawLine(AtelierColors.WoodEdge, Offset(x - step / 4, y), Offset(x + step / 4, y), unit * THIN * 2, StrokeCap.Round)
            } else {
                drawCircle(AtelierColors.WoodEdge, unit * THIN * 1.5f, Offset(x, y))
            }
        }
        x += step / 2
        i++
    }
}

/** Un axe libre : un trou cerclé dans la planche. */
fun DrawScope.drawSocket(
    c: Offset,
    unit: Float,
) {
    drawCircle(AtelierColors.WoodDeep, unit * SOCKET, c)
    drawCircle(AtelierColors.WoodEdge, unit * SOCKET, c, style = Stroke(unit * THIN))
    drawCircle(AtelierColors.Ink, unit * PIN, c)
}

/** Métal d'une roue selon son rôle : la rouille a sa propre teinte, le reste suit la taille. */
fun metalFor(
    size: GearSize,
    role: Role?,
): MetalColors = if (role == Role.RUSTED) MetalColors(AtelierColors.RustLight, AtelierColors.Rust) else size.metal

/** Une roue de la planche à sa pose, avec ce qui distingue son rôle (manivelle, cloche, fixation, rouille). */
@Suppress("LongParameterList")
fun DrawScope.drawPlankGear(
    g: BoardGeometry,
    axle: Int,
    size: GearSize,
    fixed: FixedGear?,
    pose: GearPose,
    swing: Float,
    alpha: Float = 1f,
) {
    val c = g.center(axle) + Offset(pose.shake * g.unit, 0f)
    val pitch = g.radius(size) * pose.scale
    val unit = g.unit * pose.scale
    drawGear(c, pitch, size.teeth, pose.angle, metalFor(size, fixed?.role), unit, size.ordinal + 1, alpha)
    when (fixed?.role) {
        Role.CRANK -> drawCrankHandle(c, pitch, pose.angle, unit)
        Role.BELL -> drawBell(c, pitch, swing)
        Role.FIXED -> drawBolt(c, unit)
        Role.RUSTED -> drawRust(c, pitch, unit)
        null -> Unit
    }
}

/** Le bras et la poignée de la manivelle, qui tournent avec elle. */
private fun DrawScope.drawCrankHandle(
    c: Offset,
    pitch: Float,
    angle: Float,
    unit: Float,
) {
    val knob = polar(c, pitch * KNOB_AT, angle)
    drawLine(AtelierColors.WoodEdge, c, knob, unit * ARM, StrokeCap.Round)
    drawCircle(AtelierColors.Wood, unit * KNOB, knob)
    drawCircle(AtelierColors.WoodEdge, unit * KNOB, knob, style = Stroke(unit * THIN * 2))
}

/** La cloche au centre de sa roue : elle se balance quand elle sonne. */
private fun DrawScope.drawBell(
    c: Offset,
    pitch: Float,
    swing: Float,
) {
    val h = pitch * BELL_SIZE
    rotate(swing * BELL_SWING, Offset(c.x, c.y - h * HALF)) {
        val dome =
            Path().apply {
                moveTo(c.x - h * HALF, c.y + h * BELL_LIP)
                quadraticTo(c.x - h * BELL_SHOULDER, c.y - h * HALF, c.x, c.y - h * HALF)
                quadraticTo(c.x + h * BELL_SHOULDER, c.y - h * HALF, c.x + h * HALF, c.y + h * BELL_LIP)
                close()
            }
        drawCircle(AtelierColors.SunDeep, h * CLAPPER, Offset(c.x, c.y + h * BELL_LIP + h * CLAPPER * HALF))
        drawPath(dome, AtelierColors.Sun)
        drawPath(dome, AtelierColors.SunDeep, style = Stroke(h * BELL_LINE))
    }
}

/** Une vis cruciforme : cette roue est fixée à la planche. */
private fun DrawScope.drawBolt(
    c: Offset,
    unit: Float,
) {
    drawCircle(AtelierColors.IronLight, unit * BOLT, c)
    drawCircle(AtelierColors.Iron, unit * BOLT, c, style = Stroke(unit * THIN))
    val a = unit * BOLT * BOLT_CROSS
    drawLine(AtelierColors.Iron, Offset(c.x - a, c.y), Offset(c.x + a, c.y), unit * THIN * 2, StrokeCap.Round)
    drawLine(AtelierColors.Iron, Offset(c.x, c.y - a), Offset(c.x, c.y + a), unit * THIN * 2, StrokeCap.Round)
}

/** Taches de rouille : la roue se reconnaît à sa texture, pas seulement à sa teinte. */
private fun DrawScope.drawRust(
    c: Offset,
    pitch: Float,
    unit: Float,
) {
    RUST_SPOTS.forEach { (a, r) -> drawCircle(AtelierColors.Rust, unit * RUST_SPOT, polar(c, pitch * r, a)) }
    drawLine(AtelierColors.Rust, Offset(c.x - unit, c.y - unit), Offset(c.x + unit, c.y + unit), unit * THIN * 2, StrokeCap.Round)
}

/**
 * Une courroie entre deux poulies (une poulie de rayon fixe sur chaque roue) : brins droits tangents,
 * parallèles si elle garde le sens, en X si elle est croisée.
 */
fun DrawScope.drawBelt(
    g: BoardGeometry,
    belt: Belt,
) {
    val a = g.center(belt.a)
    val b = g.center(belt.b)
    val r = g.unit * PULLEY
    for (c in listOf(a, b)) {
        drawCircle(AtelierColors.Iron, r, c)
        drawCircle(AtelierColors.IronLight, r * HALF, c)
    }
    val d = hypot(b.x - a.x, b.y - a.y)
    if (d <= 2 * r) return
    val base = atan2(b.y - a.y, b.x - a.x)
    for (side in listOf(1f, -1f)) {
        val (p, q) =
            if (belt.crossed) {
                val t = acos(2 * r / d)
                polar(a, r, base + side * t) to polar(b, r, base + PI.toFloat() + side * t)
            } else {
                val n = base + side * PI.toFloat() / 2
                polar(a, r, n) to polar(b, r, n)
            }
        drawLine(AtelierColors.Ink, p, q, g.unit * STRAP, StrokeCap.Round)
    }
    if (belt.crossed) {
        val mid = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)
        drawCircle(AtelierColors.Paper, g.unit * THIN * 2, mid)
    }
}

/** Un anneau de couleur autour d'un axe (indice en or, faute en rouge, bonne cloche en bleu). */
fun DrawScope.drawRing(
    g: BoardGeometry,
    axle: Int,
    size: GearSize?,
    color: Color,
    strength: Float,
) {
    if (strength <= 0f) return
    val r = (size?.let { g.radius(it) } ?: g.unit) + g.unit * RING_GAP
    drawCircle(color, r, g.center(axle), alpha = strength, style = Stroke(g.unit * RING_WIDTH))
}

/** Les cloches et leur sens voulu (flèche creuse) ; pleine et colorée une fois qu'elles tournent. */
fun DrawScope.drawBellArrows(
    g: BoardGeometry,
    state: GameState,
) {
    state.level.bells.forEach { bell ->
        val want = bell.want ?: return@forEach
        val spin = state.motion.spins[bell.axle]
        val color =
            when {
                spin == null -> AtelierColors.InkSoft
                spin == want -> AtelierColors.Good
                else -> AtelierColors.Danger
            }
        val r = g.radius(bell.size) + g.unit * ARROW_GAP
        drawSpinArrow(g.center(bell.axle), r, want, color, g.unit * ARROW_WIDTH)
    }
    val crank = state.level.crank
    val r = g.radius(crank.size) + g.unit * ARROW_GAP
    drawSpinArrow(g.center(crank.axle), r, state.level.crankSpin, AtelierColors.InkSoft, g.unit * ARROW_WIDTH * HALF)
}

private const val PLANK_INSET = 0.3f
private const val CORNER = 1.2f
private const val SHADOW = 0.25f
private const val GRAIN = 1.6f
private const val BEND = 0.5f
private const val GRAIN_ALPHA = 0.45f
private const val THIN = 0.08f
private const val EDGE = 0.2f
private const val BAND = 0.9f
private const val FRIEZE_STEP = 1.4f
private const val SOCKET = 0.5f
private const val PIN = 0.2f
private const val KNOB_AT = 0.72f
private const val ARM = 0.42f
private const val KNOB = 0.62f
private const val HALF = 0.5f
private const val BELL_SIZE = 0.95f
private const val BELL_SWING = 22f
private const val BELL_LIP = 0.36f
private const val BELL_SHOULDER = 0.42f
private const val BELL_LINE = 0.07f
private const val CLAPPER = 0.16f
private const val BOLT = 0.5f
private const val BOLT_CROSS = 0.6f
private const val RUST_SPOT = 0.26f
private val RUST_SPOTS = listOf(0.4f to 0.7f, 2.1f to 0.45f, 3.6f to 0.75f, 5.0f to 0.55f)
private const val PULLEY = 0.9f
private const val STRAP = 0.3f
private const val RING_GAP = 0.55f
private const val RING_WIDTH = 0.28f
private const val ARROW_GAP = 0.85f
private const val ARROW_WIDTH = 0.26f
