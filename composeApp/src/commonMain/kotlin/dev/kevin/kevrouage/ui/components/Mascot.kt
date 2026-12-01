package dev.kevin.kevrouage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.ui.game.drawGear
import dev.kevin.kevrouage.ui.theme.AtelierColors
import dev.kevin.kevrouage.ui.theme.metal

/** Humeurs et poses d'Adjo, l'horlogère. */
enum class Mood { HAPPY, CHEER, WINK, SAD }

/**
 * Adjo, la souris horlogère, vue de face : un foulard en wax noué entre ses grandes oreilles, une loupe
 * d'horloger vissée à l'œil droit, un tablier à poche. Dessinée en code, elle reste nette à toutes les
 * tailles ; sa pose suit le moment (sourire, bras levés avec une roue, clin d'œil, oreilles basses).
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

private class Grid(
    val u: Float,
    val left: Float,
    val top: Float,
) {
    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)
}

private fun DrawScope.drawMascot(mood: Mood) {
    val u = size.minDimension / UNITS
    val g = Grid(u, (size.width - UNITS * u) / 2, (size.height - UNITS * u) / 2)
    drawOval(AtelierColors.Shadow, g.at(22f, 92f), Size(56 * u, 7 * u))
    drawBody(g, mood)
    drawEars(g, mood == Mood.SAD)
    drawCircle(MascotColors.FurDark, 27 * u, g.at(50f, 52f))
    drawCircle(MascotColors.Fur, 25.5f * u, g.at(50f, 52f))
    drawCircle(MascotColors.Muzzle, 12 * u, g.at(50f, 63f))
    drawScarf(g)
    drawFace(g, mood)
}

/** Le tablier, et les bras : levés avec une roue quand elle exulte. */
private fun DrawScope.drawBody(
    g: Grid,
    mood: Mood,
) {
    val u = g.u
    drawRoundRect(MascotColors.FurDark, g.at(29f, 70f), Size(42 * u, 25 * u), CornerRadius(14 * u))
    drawRoundRect(MascotColors.Fur, g.at(30.5f, 71.5f), Size(39 * u, 22 * u), CornerRadius(12 * u))
    drawRoundRect(AtelierColors.Paper, g.at(36f, 76f), Size(28 * u, 18 * u), CornerRadius(5 * u))
    drawRoundRect(AtelierColors.SandLine, g.at(42f, 83f), Size(16 * u, 7 * u), CornerRadius(2 * u))
    drawLine(AtelierColors.Iron, g.at(46f, 79f), g.at(48f, 86f), 1.6f * u, StrokeCap.Round)
    if (mood == Mood.CHEER) {
        drawLine(MascotColors.FurDark, g.at(31f, 76f), g.at(16f, 58f), 6 * u, StrokeCap.Round)
        drawLine(MascotColors.FurDark, g.at(69f, 76f), g.at(84f, 58f), 6 * u, StrokeCap.Round)
        drawGear(g.at(84f, 52f), 7 * u, GearSize.SMALL.teeth, 0.3f, GearSize.MEDIUM.metal, 3.2f * u, 1)
        drawCircle(MascotColors.Muzzle, 3.4f * u, g.at(16f, 57f))
    } else {
        drawLine(MascotColors.FurDark, g.at(32f, 76f), g.at(26f, 88f), 6 * u, StrokeCap.Round)
        drawLine(MascotColors.FurDark, g.at(68f, 76f), g.at(74f, 88f), 6 * u, StrokeCap.Round)
    }
}

/** Les grandes oreilles rondes ; tombantes quand ça coince. */
private fun DrawScope.drawEars(
    g: Grid,
    droop: Boolean,
) {
    val y = if (droop) 38f else 28f
    for (x in listOf(23f, 77f)) {
        val shift = if (droop) (if (x < 50) -4f else 4f) else 0f
        drawCircle(MascotColors.FurDark, 16 * g.u, g.at(x + shift, y))
        drawCircle(MascotColors.Fur, 14.5f * g.u, g.at(x + shift, y))
        drawCircle(MascotColors.EarInner, 9 * g.u, g.at(x + shift, y + 1))
    }
}

/** Le foulard en wax : une calotte orange semée de cercles indigo, nouée sur le dessus. */
private fun DrawScope.drawScarf(g: Grid) {
    val u = g.u
    val cap =
        Path().apply {
            moveTo(g.left + 25 * u, g.top + 47 * u)
            cubicTo(g.left + 25 * u, g.top + 22 * u, g.left + 75 * u, g.top + 22 * u, g.left + 75 * u, g.top + 47 * u)
            quadraticTo(g.left + 50 * u, g.top + 38 * u, g.left + 25 * u, g.top + 47 * u)
            close()
        }
    drawPath(cap, MascotColors.Wax)
    WAX_DOTS.forEach { (x, y) ->
        drawCircle(AtelierColors.Action, 2.4f * u, g.at(x, y))
        drawCircle(MascotColors.Wax, 1.1f * u, g.at(x, y))
    }
    drawPath(cap, MascotColors.WaxDeep, style = Stroke(1.4f * u))
    drawOval(MascotColors.Wax, g.at(38f, 17f), Size(11 * u, 9 * u))
    drawOval(MascotColors.Wax, g.at(51f, 17f), Size(11 * u, 9 * u))
    drawCircle(MascotColors.WaxDeep, 3.2f * u, g.at(50f, 23f))
}

/** Les yeux (la loupe grossit le droit), le nez, la bouche et les moustaches. */
private fun DrawScope.drawFace(
    g: Grid,
    mood: Mood,
) {
    val u = g.u
    val line = Stroke(2.2f * u, cap = StrokeCap.Round)
    when (mood) {
        Mood.WINK, Mood.CHEER -> arc(g, 40f, 52f, 4f, up = true, line)
        else -> eye(g, 40f, 52f, 3.6f)
    }
    drawCircle(AtelierColors.Glass, 9.5f * u, g.at(61f, 51f), alpha = LOUPE_GLASS)
    if (mood == Mood.CHEER) arc(g, 61f, 52f, 5f, up = true, line) else eye(g, 61f, 51f, 5.2f)
    drawLine(AtelierColors.Ink, g.at(70f, 48f), g.at(76f, 45f), 2 * u, StrokeCap.Round)
    drawCircle(AtelierColors.Ink, 9.5f * u, g.at(61f, 51f), style = Stroke(2.6f * u))
    if (mood == Mood.SAD) {
        drawLine(AtelierColors.Ink, g.at(34f, 44f), g.at(45f, 46.5f), 2 * u, StrokeCap.Round)
    }
    drawOval(MascotColors.Nose, g.at(46.5f, 57.5f), Size(7 * u, 5 * u))
    for (side in listOf(-1f, 1f)) {
        for (dy in listOf(-1.5f, 2f)) {
            drawLine(MascotColors.FurDark, g.at(50 + side * 9, 61f), g.at(50 + side * 22, 59f + dy * 2), 0.9f * u, StrokeCap.Round)
        }
    }
    val mouth = Path()
    when (mood) {
        Mood.SAD -> {
            mouth.moveTo(g.left + 45 * u, g.top + 69 * u)
            mouth.quadraticTo(g.left + 50 * u, g.top + 64.5f * u, g.left + 55 * u, g.top + 69 * u)
            drawPath(mouth, AtelierColors.Ink, style = line)
        }
        Mood.CHEER -> {
            mouth.moveTo(g.left + 43 * u, g.top + 64 * u)
            mouth.quadraticTo(g.left + 50 * u, g.top + 76 * u, g.left + 57 * u, g.top + 64 * u)
            mouth.close()
            drawPath(mouth, AtelierColors.Ink)
            drawOval(MascotColors.Nose, g.at(47f, 68.5f), Size(6 * u, 3.5f * u))
        }
        Mood.HAPPY, Mood.WINK -> {
            mouth.moveTo(g.left + 44 * u, g.top + 64.5f * u)
            mouth.quadraticTo(g.left + 50 * u, g.top + 70.5f * u, g.left + 56 * u, g.top + 64.5f * u)
            drawPath(mouth, AtelierColors.Ink, style = line)
        }
    }
}

private fun DrawScope.eye(
    g: Grid,
    x: Float,
    y: Float,
    r: Float,
) {
    drawCircle(AtelierColors.Ink, r * g.u, g.at(x, y))
    drawCircle(AtelierColors.White, r * HIGHLIGHT * g.u, g.at(x - r * HIGHLIGHT, y - r * HIGHLIGHT))
}

/** Œil fermé : un arc (vers le haut, de joie). */
private fun DrawScope.arc(
    g: Grid,
    x: Float,
    y: Float,
    r: Float,
    up: Boolean,
    line: Stroke,
) {
    val p = Path()
    val bend = if (up) -r else r
    p.moveTo(g.left + (x - r) * g.u, g.top + y * g.u)
    p.quadraticTo(g.left + x * g.u, g.top + (y + bend) * g.u, g.left + (x + r) * g.u, g.top + y * g.u)
    drawPath(p, AtelierColors.Ink, style = line)
}

private object MascotColors {
    val Fur = Color(0xFFB09A88)
    val FurDark = Color(0xFF6B5446)
    val Muzzle = Color(0xFFE4D3C3)
    val EarInner = Color(0xFFE8A9A0)
    val Nose = Color(0xFFD9707A)
    val Wax = Color(0xFFE9812F)
    val WaxDeep = Color(0xFF9A4A12)
}

private val WAX_DOTS = listOf(34f to 38f, 44f to 31f, 56f to 31f, 66f to 38f, 50f to 38f)
private const val UNITS = 100f
private const val LOUPE_GLASS = 0.28f
private const val HIGHLIGHT = 0.35f
