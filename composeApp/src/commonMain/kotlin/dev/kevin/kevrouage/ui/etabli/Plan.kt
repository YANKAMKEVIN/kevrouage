package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kevrouage.ui.theme.Spacing

/**
 * Le support des textes : une feuille de plan sur papier calque, tenue aux coins par deux bouts de ruban.
 * Un quadrillage très pâle, et le cadre au crayon bleu qu'on trace à un doigt du bord de toute planche.
 */
@Composable
fun Plan(
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .drawWithCache {
                val margin = MARGIN.toPx()
                val grid = GRID.toPx()
                val line = LINE.toPx()
                val drop = DROP.toPx()
                val tape = Size(TAPE_W.toPx(), TAPE_H.toPx())
                onDrawBehind {
                    drawRect(Color.Black.copy(alpha = SHADOW), Offset(drop / 2, drop), size)
                    drawRect(EtabliColors.Tracing)
                    drawGrid(grid, line / 2)
                    drawRect(
                        EtabliColors.Pencil,
                        Offset(margin, margin),
                        Size(size.width - 2 * margin, size.height - 2 * margin),
                        style = Stroke(line),
                    )
                    drawTape(Offset(0f, 0f), tape, -TAPE_TILT)
                    drawTape(Offset(size.width, 0f), tape, TAPE_TILT)
                }
            }.padding(horizontal = Spacing.l + MARGIN, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/** Le quadrillage pâle du calque, un trait tous les [step] pixels. */
internal fun DrawScope.drawGrid(
    step: Float,
    width: Float,
    color: Color = EtabliColors.Pencil,
    alpha: Float = GRID_ALPHA,
) {
    if (step <= 0f) return
    var x = step
    while (x < size.width) {
        drawLine(color, Offset(x, 0f), Offset(x, size.height), width, alpha = alpha)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(color, Offset(0f, y), Offset(size.width, y), width, alpha = alpha)
        y += step
    }
}

/** Un bout de ruban de masquage posé en biais sur un coin. */
internal fun DrawScope.drawTape(
    corner: Offset,
    tape: Size,
    degrees: Float,
) {
    rotate(degrees, corner) {
        drawRect(EtabliColors.Tape, Offset(corner.x - tape.width / 2, corner.y - tape.height / 2), tape)
    }
}

/** Un trait d'axe : le tiret long-court du dessin technique, au crayon bleu. */
internal fun axisDash(unit: Float): PathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * DASH, unit, unit, unit), 0f)

private const val DASH = 6f
private const val SHADOW = 0.35f
private const val GRID_ALPHA = 0.12f
private const val TAPE_TILT = 38f
private val MARGIN = 6.dp
private val GRID = 12.dp
private val LINE = 1.5.dp
private val DROP = 4.dp
private val TAPE_W = 44.dp
private val TAPE_H = 16.dp
