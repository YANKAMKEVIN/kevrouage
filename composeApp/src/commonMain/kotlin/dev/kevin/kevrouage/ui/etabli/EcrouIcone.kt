package dev.kevin.kevrouage.ui.etabli

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kit.ui.skin.IconSpec

/**
 * Bouton à icône : un gros écrou d'acier vu de dessus, l'icône frappée au milieu. Sous le doigt il se
 * visse d'un sixième de tour ; l'icône, elle, reste droite. La cible fait au moins 48 dp.
 */
@Composable
fun EcrouIcone(
    spec: IconSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val turn by animateFloatAsState(if (pressed) SIXTH else 0f, if (pressed) tween(TURN_MS) else tween(0))
    Box(
        modifier
            .size(spec.size)
            .graphicsLayer { alpha = if (spec.enabled) 1f else DISABLED_ALPHA }
            .clickable(interactionSource = interaction, indication = null, enabled = spec.enabled, role = Role.Button, onClick = onClick)
            .drawWithCache {
                val path = Path()
                val c = Offset(size.width / 2, size.height / 2)
                val r = size.minDimension / 2 * FILL
                val ring = FOCUS.toPx()
                onDrawBehind {
                    drawNut(c, r, turn, SteelNut, path, hole = 0f)
                    drawCircle(EtabliColors.SteelDeep, r * FACE, c)
                    if (focused) {
                        hexagon(c, r + ring, 0f, path)
                        rotate(turn, c) { drawPath(path, EtabliColors.Safety, style = Stroke(ring)) }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(spec.icon, contentDescription = spec.label, tint = EtabliColors.Tracing, modifier = Modifier.size(Dimens.icon))
    }
}

private const val SIXTH = 60f
private const val TURN_MS = 160
private const val FILL = 0.98f
private const val FACE = 0.6f
private const val DISABLED_ALPHA = 0.4f
private val FOCUS = 3.dp
