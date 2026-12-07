package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.EtabliColors

/**
 * La jauge : un réglet d'acier gradué en dix, et le coulisseau orange qui avance jusqu'à la mesure.
 * Les grandes graduations tombent sur chaque dixième : un niveau gagné, un trait franchi.
 */
@Composable
fun Regle(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val f = fraction.coerceIn(0f, 1f)
    Box(
        modifier
            .height(HEIGHT)
            .drawWithCache {
                val edge = EDGE.toPx()
                val cursor = Path()
                val w = size.width
                val h = size.height
                val fill = w * f
                cursor.moveTo(fill, h * CURSOR_TOP)
                cursor.lineTo(fill + h * CURSOR, h + edge)
                cursor.lineTo(fill - h * CURSOR, h + edge)
                cursor.close()
                onDrawBehind {
                    drawRect(EtabliColors.SteelDeep, Offset(0f, edge), size)
                    drawRect(EtabliColors.SteelLight)
                    drawRect(EtabliColors.Safety, Offset.Zero, Size(fill, h))
                    for (i in 1 until TICKS * 2) {
                        val x = w * i / (TICKS * 2)
                        val major = i % 2 == 0
                        val color = if (x < fill) EtabliColors.Graphite else EtabliColors.Tracing
                        drawLine(color, Offset(x, 0f), Offset(x, h * if (major) MAJOR else MINOR), edge)
                    }
                    drawLine(EtabliColors.SteelShine, Offset(0f, edge / 2), Offset(w, edge / 2), edge, alpha = SHINE)
                    drawPath(cursor, EtabliColors.Graphite)
                }
            },
    )
}

private const val TICKS = 10
private const val MAJOR = 0.6f
private const val MINOR = 0.32f
private const val CURSOR = 0.35f
private const val CURSOR_TOP = 0.55f
private const val SHINE = 0.5f
private val HEIGHT = 16.dp
private val EDGE = 1.5.dp
