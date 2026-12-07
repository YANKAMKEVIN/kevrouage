package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.EtabliColors

/**
 * Le plateau de l'établi : du bois huilé, son fil sombre, les auréoles d'huile laissées par les pièces, et
 * le chant clair de l'avant. C'est là qu'on pose ce qu'on prend en main (boutons d'action, clés).
 * Le fil est un seul chemin, calculé quand la taille change.
 */
@Composable
fun EtabliBois(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    loosePieces: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier.drawWithCache {
            val grain = woodGrain(size, GRAIN.toPx())
            val edge = EDGE.toPx()
            val wood = Brush.verticalGradient(listOf(EtabliColors.Wood, EtabliColors.WoodDeep))
            val stains =
                STAINS.map { (x, y, r) ->
                    val c = Offset(size.width * x, size.height * y)
                    val radius = size.minDimension * r
                    Triple(c, radius, Brush.radialGradient(listOf(EtabliColors.OilStain, Color.Transparent), c, radius))
                }
            val piece = PIECE.toPx()
            val nut = Path()
            onDrawBehind {
                drawRect(Color.Black.copy(alpha = SHADOW), Offset(0f, -edge * 2), Size(size.width, edge * 2))
                drawRect(wood)
                drawPath(grain, EtabliColors.WoodDeep, alpha = GRAIN_ALPHA, style = Stroke(edge / 2))
                clipRect {
                    stains.forEach { (c, r, brush) ->
                        drawCircle(brush, r, c)
                        drawCircle(EtabliColors.WoodDeep, r * RING, c, alpha = RING_ALPHA, style = Stroke(edge / 2))
                    }
                }
                drawRect(EtabliColors.TracingFaded, Offset.Zero, Size(size.width, edge), alpha = LIP_ALPHA)
                if (loosePieces) drawLoosePieces(piece, nut)
            }
        },
        contentAlignment = contentAlignment,
        content = content,
    )
}

/** Quelques pièces laissées sur l'établi, en bas : deux écrous et une rondelle. */
private fun DrawScope.drawLoosePieces(
    r: Float,
    nut: Path,
) {
    drawNut(Offset(size.width * NUT_A_X, size.height - r * 2), r, NUT_A_TURN, SteelNut, nut)
    drawNut(Offset(size.width * NUT_B_X, size.height - r * 3), r * SMALLER, NUT_B_TURN, SteelNut, nut)
    val washer = Offset(size.width * WASHER_X, size.height - r * 2.2f)
    drawCircle(Color.Black, r, washer + Offset(0f, r * DROP), alpha = SHADOW)
    drawCircle(EtabliColors.SteelShine, r, washer)
    drawCircle(EtabliColors.WoodDeep, r * WASHER_HOLE, washer)
}

/** Le fil du bois : de longues ondes presque horizontales, une tous les [step] pixels. */
internal fun woodGrain(
    size: Size,
    step: Float,
): Path {
    val path = Path()
    if (step <= 0f) return path
    var y = step / 2
    var row = 0
    while (y < size.height) {
        val bend = if (row % 2 == 0) step * BEND else -step * BEND
        path.moveTo(0f, y)
        path.cubicTo(size.width * 0.3f, y + bend, size.width * 0.6f, y - bend, size.width, y + bend / 2)
        y += step
        row++
    }
    return path
}

private const val SHADOW = 0.3f
private const val GRAIN_ALPHA = 0.55f
private const val BEND = 0.6f
private const val RING = 0.55f
private const val RING_ALPHA = 0.35f
private const val LIP_ALPHA = 0.3f
private val GRAIN = 7.dp
private val PIECE = 14.dp
private const val NUT_A_X = 0.12f
private const val NUT_B_X = 0.22f
private const val WASHER_X = 0.86f
private const val NUT_A_TURN = 12f
private const val NUT_B_TURN = 41f
private const val SMALLER = 0.7f
private const val WASHER_HOLE = 0.45f
private const val DROP = 0.15f
private val EDGE = 3.dp
private val STAINS = listOf(Triple(0.16f, 0.65f, 0.45f), Triple(0.86f, 0.3f, 0.35f))
