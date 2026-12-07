package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.EtabliColors

/**
 * Le fond de tous les écrans : une tôle d'acier perforée, trous en quinconce, éclairée par le haut, avec
 * deux coulures d'huile. Les trous sont rassemblés dans un seul chemin, calculé quand la taille change :
 * le dessin d'une image ne fait que le poser.
 */
@Composable
fun Tole(
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val holes = perforations(size, PITCH.toPx(), HOLE.toPx())
                val rim = RIM.toPx()
                val light = Brush.verticalGradient(listOf(EtabliColors.SteelLight, EtabliColors.Steel, EtabliColors.SteelDeep))
                val vignette =
                    Brush.radialGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = VIGNETTE)),
                        center = Offset(size.width / 2, size.height * VIGNETTE_Y),
                        radius = size.maxDimension * VIGNETTE_R,
                    )
                onDrawBehind {
                    drawRect(light)
                    drawOil(size)
                    translate(top = rim) { drawPath(holes, EtabliColors.SteelShine, alpha = RIM_ALPHA) }
                    drawPath(holes, EtabliColors.SteelDeep)
                    drawRect(vignette)
                }
            }.safeDrawingPadding(),
        content = content,
    )
}

/** Les trous de la tôle : rangées décalées d'un demi-pas, comme une tôle de perforation à 60°. */
internal fun perforations(
    size: Size,
    pitch: Float,
    radius: Float,
): Path {
    val path = Path()
    if (pitch <= 0f) return path
    val rowStep = pitch * ROW
    var row = 0
    var y = pitch / 2
    while (y < size.height + pitch) {
        var x = if (row % 2 == 0) pitch / 2 else pitch
        while (x < size.width + pitch) {
            path.addOval(Rect(Offset(x, y), radius))
            x += pitch
        }
        y += rowStep
        row++
    }
    return path
}

/** Deux taches d'huile sur la tôle, aux bords : de l'usage, pas du décor. */
private fun DrawScope.drawOil(size: Size) {
    OIL_SPOTS.forEach { (x, y, r) ->
        val c = Offset(size.width * x, size.height * y)
        val radius = size.minDimension * r
        drawCircle(
            Brush.radialGradient(listOf(EtabliColors.OilStain, Color.Transparent), center = c, radius = radius),
            radius,
            c,
        )
    }
}

private val PITCH = 15.dp
private val HOLE = 2.4.dp
private val RIM = 0.9.dp
private const val ROW = 0.866f
private const val RIM_ALPHA = 0.35f
private const val VIGNETTE = 0.38f
private const val VIGNETTE_Y = 0.35f
private const val VIGNETTE_R = 0.75f
private val OIL_SPOTS = listOf(Triple(0.08f, 0.62f, 0.32f), Triple(0.9f, 0.22f, 0.22f))
