package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.stars
import dev.kevin.kevrouage.ui.components.AtelierIcons
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kevrouage.ui.theme.Spacing
import dev.kevin.kevrouage.ui.theme.onSteel
import org.jetbrains.compose.resources.pluralStringResource

/**
 * Le cartouche d'un plan : le cadre à double trait du coin d'une planche, où l'on écrit le nom de la pièce.
 * Un trait épais à la mine appuyée dehors, un trait fin au crayon bleu dedans, sur un calque plus clair.
 */
@Composable
fun Cartouche(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .drawWithCache {
                val thick = THICK.toPx()
                val thin = THIN.toPx()
                val gap = GAP.toPx()
                onDrawBehind {
                    drawRect(EtabliColors.TracingLight)
                    drawRect(EtabliColors.PencilDark, style = Stroke(thick))
                    drawRect(
                        EtabliColors.Pencil,
                        Offset(gap, gap),
                        Size(size.width - 2 * gap, size.height - 2 * gap),
                        style = Stroke(thin),
                    )
                }
            }.padding(horizontal = Spacing.m, vertical = Spacing.s + GAP),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        content = content,
    )
}

/** Une étiquette d'acier vissée, pour un compteur posé sur la tôle (étoiles, gestes). */
@Composable
fun SteelTag(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .drawWithCache {
                val corner = CornerRadius(CORNER.toPx())
                val drop = DROP.toPx()
                val edge = THIN.toPx()
                val rivet = RIVET.toPx()
                onDrawBehind {
                    drawRoundRect(Color.Black.copy(alpha = SHADOW), Offset(0f, drop), size, corner)
                    drawRoundRect(EtabliColors.SteelDeep, cornerRadius = corner)
                    drawRoundRect(EtabliColors.SteelShine, cornerRadius = corner, style = Stroke(edge), alpha = EDGE_ALPHA)
                    drawRivet(Offset(rivet * 2, size.height / 2), rivet)
                }
            }.padding(start = Spacing.l, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        content = content,
    )
}

/** Les étoiles gagnées, sur leur étiquette d'acier. */
@Composable
fun StarTag(
    stars: Int,
    modifier: Modifier = Modifier,
) {
    val label = pluralStringResource(Res.plurals.stars, stars, stars)
    SteelTag(modifier.clearAndSetSemantics { contentDescription = label }) {
        Icon(AtelierIcons.Star, contentDescription = null, tint = EtabliColors.Safety, modifier = Modifier.size(Dimens.star))
        Text("$stars", style = AtelierTheme.type.number.onSteel())
    }
}

private val THICK = 2.5.dp
private val THIN = 1.dp
private val GAP = 4.dp
private val CORNER = 3.dp
private val DROP = 3.dp
private val RIVET = 3.dp
private const val SHADOW = 0.4f
private const val EDGE_ALPHA = 0.6f
