package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.EtabliColors

/**
 * Une plaque d'acier rivetée aux quatre coins, le texte frappé dedans au pochoir (un liseré sombre en
 * dessous, comme le métal repoussé) : le nom du jeu, les titres de victoire et d'échec, le compteur.
 */
@Composable
fun PlaqueRivetee(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    padding: Dp = PAD,
    face: Color = EtabliColors.SteelLight,
    ink: Color = EtabliColors.Tracing,
) {
    Box(
        modifier
            .drawWithCache {
                val drop = DROP.toPx()
                val edge = EDGE.toPx()
                val corner = CornerRadius(CORNER.toPx())
                val brushed = Brush.verticalGradient(listOf(face, face.darken(), face))
                onDrawBehind {
                    drawRoundRect(Color.Black.copy(alpha = SHADOW), Offset(0f, drop), size, corner)
                    drawRoundRect(brushed, cornerRadius = corner)
                    drawRoundRect(EtabliColors.SteelDeep, cornerRadius = corner, style = Stroke(edge))
                    drawLine(EtabliColors.SteelShine, Offset(edge * 2, edge * 1.5f), Offset(size.width - edge * 2, edge * 1.5f), edge)
                    drawRivets(RIVET.toPx(), INSET.toPx())
                }
            }.padding(horizontal = padding + INSET, vertical = padding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = style.copy(color = EtabliColors.SteelDeep),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = EMBOSS).clearAndSetSemantics {},
        )
        Text(text, style = style.copy(color = ink), textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = EMBOSS))
    }
}

/** Les quatre rivets : une tête bombée, éclairée en haut à gauche. */
private fun DrawScope.drawRivets(
    r: Float,
    inset: Float,
) {
    val spots = arrayOf(Offset(inset, inset), Offset(size.width - inset, inset), Offset(inset, size.height - inset))
    spots.forEach { drawRivet(it, r) }
    drawRivet(Offset(size.width - inset, size.height - inset), r)
}

internal fun DrawScope.drawRivet(
    c: Offset,
    r: Float,
) {
    drawCircle(EtabliColors.SteelDeep, r, c + Offset(0f, r * DROP_RIVET))
    drawCircle(EtabliColors.SteelShine, r, c)
    drawCircle(EtabliColors.TracingLight, r * HIGHLIGHT, c - Offset(r * HIGHLIGHT, r * HIGHLIGHT), alpha = GLINT)
}

private fun Color.darken(): Color = Color(red * DARK, green * DARK, blue * DARK, alpha)

private const val SHADOW = 0.4f
private const val DARK = 0.82f
private const val HIGHLIGHT = 0.35f
private const val GLINT = 0.7f
private const val DROP_RIVET = 0.25f
private val PAD = 12.dp
private val INSET = 12.dp
private val RIVET = 4.dp
private val DROP = 4.dp
private val EDGE = 2.dp
private val CORNER = 4.dp
private val EMBOSS = 1.5.dp
