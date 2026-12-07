package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kevrouage.ui.theme.Spacing
import dev.kevin.kit.ui.skin.NoticeTone

/**
 * La consigne : une fiche d'atelier sur calque, son onglet de couleur à gauche (acier pour une annonce,
 * crayon bleu pour un conseil, rouge pour un geste refusé). Le refus se lit aussi à l'icône et à la bande
 * de danger jaune et noire sous la fiche, jamais à la seule couleur.
 */
@Composable
fun Fiche(
    text: String,
    tone: NoticeTone,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
) {
    val tab = tone.tab
    Row(
        modifier
            .height(IntrinsicSize.Min)
            .drawWithCache {
                val drop = DROP.toPx()
                val stripe = STRIPE.toPx()
                val path = Path()
                onDrawBehind {
                    drawRect(Color.Black.copy(alpha = SHADOW), Offset(0f, drop), size)
                    drawRect(EtabliColors.Tracing)
                    if (tone == NoticeTone.WARNING) clipRect { drawHazard(size.height - stripe, stripe, path) }
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(TAB).fillMaxHeight().drawWithCache { onDrawBehind { drawRect(tab) } }, Alignment.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = tone.onTab, modifier = Modifier.size(ICON))
            } else {
                val path = remember { Path() }
                Canvas(Modifier.size(ICON).clearAndSetSemantics {}) {
                    drawNut(Offset(size.width / 2, size.height / 2), size.minDimension / 2, 0f, SafetyNut, path)
                }
            }
        }
        Text(
            text,
            style = AtelierTheme.type.bodyStrong.copy(fontSize = TEXT, lineHeight = LINE),
            maxLines = MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = Spacing.m, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs + STRIPE),
        )
    }
}

/** La bande de danger : chevrons noirs sur orange, au pied de la fiche. */
private fun DrawScope.drawHazard(
    top: Float,
    height: Float,
    path: Path,
) {
    drawRect(EtabliColors.Safety, Offset(0f, top), Size(size.width, height))
    var x = -height
    while (x < size.width) {
        path.reset()
        path.moveTo(x, top + height)
        path.lineTo(x + height, top)
        path.lineTo(x + height * 2, top)
        path.lineTo(x + height, top + height)
        path.close()
        drawPath(path, EtabliColors.Graphite)
        x += height * 2
    }
}

private val NoticeTone.tab: Color
    get() =
        when (this) {
            NoticeTone.INFO -> EtabliColors.Steel
            NoticeTone.ADVICE -> EtabliColors.PencilDark
            NoticeTone.WARNING -> EtabliColors.Alert
        }

private val NoticeTone.onTab: Color
    get() = if (this == NoticeTone.WARNING) EtabliColors.White else EtabliColors.Tracing

private val TAB = 34.dp
private val TEXT = 15.sp
private val LINE = 19.sp
private const val MAX_LINES = 3
private val ICON = 22.dp
private val DROP = 3.dp
private val STRIPE = 5.dp
private const val SHADOW = 0.35f
