package dev.kevin.kevrouage.ui.etabli

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.EtabliColors

/**
 * Le plateau de jeu : une planche de calque scotchée sur l'établi, quadrillée au crayon bleu, avec son
 * cadre, ses repères d'angle et le coin de son cartouche. Tout est en traits droits, sans chemin ni effet :
 * le plateau se redessine à chaque image sans rien allouer.
 */
fun DrawScope.drawBlueprintSheet(
    top: Offset,
    sheet: Size,
) {
    val unit = DECOR.toPx()
    val line = unit * LINE
    drawRect(Color.Black.copy(alpha = SHADOW), top + Offset(unit * DROP / 2, unit * DROP), sheet)
    drawRect(EtabliColors.Tracing, top, sheet)
    val step = unit * GRID
    var x = top.x + step
    var i = 1
    while (x < top.x + sheet.width) {
        val major = i % MAJOR_EVERY == 0
        drawLine(EtabliColors.Pencil, Offset(x, top.y), Offset(x, top.y + sheet.height), line, alpha = if (major) MAJOR else MINOR)
        x += step
        i++
    }
    var y = top.y + step
    i = 1
    while (y < top.y + sheet.height) {
        val major = i % MAJOR_EVERY == 0
        drawLine(EtabliColors.Pencil, Offset(top.x, y), Offset(top.x + sheet.width, y), line, alpha = if (major) MAJOR else MINOR)
        y += step
        i++
    }
    val m = unit * MARGIN
    val frameTop = top + Offset(m, m)
    val frame = Size(sheet.width - 2 * m, sheet.height - 2 * m)
    drawRect(EtabliColors.Pencil, frameTop, frame, style = Stroke(line * FRAME))
    drawCornerTicks(frameTop, frame, unit * TICK, line * FRAME)
    drawTitleCorner(frameTop, frame, unit, line)
    val tape = Size(unit * TAPE_W, unit * TAPE_H)
    drawTape(top, tape, -TAPE_TILT)
    drawTape(Offset(top.x + sheet.width, top.y), tape, TAPE_TILT)
    drawTape(Offset(top.x, top.y + sheet.height), tape, TAPE_TILT)
    drawTape(Offset(top.x + sheet.width, top.y + sheet.height), tape, -TAPE_TILT)
}

/** Les repères de coupe : de petits traits qui prolongent le cadre aux quatre coins. */
private fun DrawScope.drawCornerTicks(
    o: Offset,
    s: Size,
    tick: Float,
    width: Float,
) {
    val right = o.x + s.width
    val bottom = o.y + s.height
    drawLine(EtabliColors.PencilDark, Offset(o.x - tick, o.y), Offset(o.x, o.y), width)
    drawLine(EtabliColors.PencilDark, Offset(o.x, o.y - tick), Offset(o.x, o.y), width)
    drawLine(EtabliColors.PencilDark, Offset(right, o.y), Offset(right + tick, o.y), width)
    drawLine(EtabliColors.PencilDark, Offset(right, o.y - tick), Offset(right, o.y), width)
    drawLine(EtabliColors.PencilDark, Offset(o.x - tick, bottom), Offset(o.x, bottom), width)
    drawLine(EtabliColors.PencilDark, Offset(o.x, bottom), Offset(o.x, bottom + tick), width)
    drawLine(EtabliColors.PencilDark, Offset(right, bottom), Offset(right + tick, bottom), width)
    drawLine(EtabliColors.PencilDark, Offset(right, bottom), Offset(right, bottom + tick), width)
}

/** Le coin du cartouche, en bas à droite : deux cases réglées, laissées blanches. */
private fun DrawScope.drawTitleCorner(
    o: Offset,
    s: Size,
    unit: Float,
    line: Float,
) {
    val w = unit * TITLE_W
    val h = unit * TITLE_H
    if (w * 2 > s.width || h * 2 > s.height) return
    val left = o.x + s.width - w
    val topY = o.y + s.height - h
    drawRect(EtabliColors.TracingLight, Offset(left, topY), Size(w, h))
    drawRect(EtabliColors.Pencil, Offset(left, topY), Size(w, h), style = Stroke(line * FRAME))
    drawLine(EtabliColors.Pencil, Offset(left, topY + h / 2), Offset(left + w, topY + h / 2), line)
    drawLine(EtabliColors.Pencil, Offset(left + w * SPLIT, topY), Offset(left + w * SPLIT, topY + h), line)
}

/**
 * Un axe libre dessiné sur le plan : son cercle, et la croix d'axe en traits interrompus qui déborde,
 * comme on repère un perçage. Le point central marque la broche.
 */
fun DrawScope.drawCenterMark(
    c: Offset,
    unit: Float,
) {
    val line = MARK.toPx()
    val r = unit * SOCKET
    drawCircle(EtabliColors.TracingLight, r, c)
    drawCircle(EtabliColors.PencilDark, r, c, style = Stroke(line))
    val gap = r * GAP
    val reach = r * REACH
    drawLine(EtabliColors.Pencil, Offset(c.x - reach, c.y), Offset(c.x - gap, c.y), line)
    drawLine(EtabliColors.Pencil, Offset(c.x + gap, c.y), Offset(c.x + reach, c.y), line)
    drawLine(EtabliColors.Pencil, Offset(c.x, c.y - reach), Offset(c.x, c.y - gap), line)
    drawLine(EtabliColors.Pencil, Offset(c.x, c.y + gap), Offset(c.x, c.y + reach), line)
    drawCircle(EtabliColors.Graphite, unit * PIN, c)
}

private const val LINE = 0.1f
private val DECOR = 12.dp
private val MARK = 1.5.dp
private const val FRAME = 2f
private const val GRID = 1f
private const val MAJOR_EVERY = 5
private const val MAJOR = 0.32f
private const val MINOR = 0.14f
private const val MARGIN = 0.7f
private const val TICK = 0.5f
private const val DROP = 0.3f
private const val SHADOW = 0.4f
private const val TITLE_W = 6f
private const val TITLE_H = 1.6f
private const val SPLIT = 0.35f
private const val TAPE_W = 2.6f
private const val TAPE_H = 0.9f
private const val TAPE_TILT = 40f
private const val SOCKET = 0.5f
private const val PIN = 0.18f
private const val GAP = 0.45f
private const val REACH = 1.9f
