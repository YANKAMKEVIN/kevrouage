package dev.kevin.kevrouage.ui.etabli

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevrouage.ui.theme.EtabliColors

/**
 * Un outil de la partie (annuler, indice, recommencer) : une clé mixte posée à plat sur l'établi, l'icône
 * dans son œil à six pans. Sous le doigt, la clé tourne d'un cran autour de son œil. [urgent] la repeint
 * à l'orange de sécurité : c'est elle qu'il faut prendre (impasse : annuler).
 */
@Composable
fun ClePlate(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    urgent: Boolean = false,
    width: Dp = WIDTH,
    height: Dp = HEIGHT,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val turn by animateFloatAsState(if (pressed) NOTCH else 0f, tween(TURN_MS))
    val eye = height / 2
    Box(
        modifier
            .size(width, height)
            .graphicsLayer {
                alpha = if (enabled) 1f else DISABLED_ALPHA
                rotationZ = turn
                transformOrigin = TransformOrigin(eye / width, 0.5f)
            }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .drawWithCache {
                val body = wrench(size)
                val h = size.height
                val hex = hexagon(Offset(h / 2, h / 2), h * EYE_HEX, 0f, Path())
                val drop = DROP.toPx()
                val edge = EDGE.toPx()
                val ring = FOCUS.toPx()
                onDrawBehind {
                    translate(top = drop) { drawPath(body, Color.Black, alpha = SHADOW) }
                    drawPath(body, if (urgent) EtabliColors.Safety else EtabliColors.SteelShine)
                    drawPath(body, if (urgent) EtabliColors.SafetyDeep else EtabliColors.SteelDeep, style = Stroke(edge))
                    drawLine(
                        EtabliColors.TracingLight,
                        Offset(h * HANDLE_FROM, h * (0.5f - HANDLE / 2) + edge * 1.5f),
                        Offset(size.width - h * JAW_X, h * (0.5f - HANDLE / 2) + edge * 1.5f),
                        edge,
                        alpha = SHINE,
                    )
                    drawPath(hex, EtabliColors.SteelDeep)
                    if (focused) drawPath(body, EtabliColors.Pencil, style = Stroke(ring))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = EtabliColors.Tracing,
            modifier = Modifier.offset(x = eye - ICON / 2).size(ICON),
        )
    }
}

/**
 * Le contour d'une clé mixte dans un rectangle : l'œil fermé à gauche, le manche, la fourche ouverte à
 * droite. Calculé une fois par taille.
 */
internal fun wrench(size: Size): Path {
    val h = size.height
    val w = size.width
    val eye = Path().apply { addOval(Rect(Offset(h / 2, h / 2), h * EYE)) }
    val bar = Rect(h * HANDLE_FROM, h * (0.5f - HANDLE / 2), w - h * JAW_X, h * (0.5f + HANDLE / 2))
    val handle = Path().apply { addRoundRect(RoundRect(bar, CornerRadius(h * HANDLE / 2))) }
    val jawCenter = Offset(w - h * JAW_X, h / 2)
    val jaw = Path().apply { addOval(Rect(jawCenter, h * JAW)) }
    val notch = Path().apply { addRect(Rect(jawCenter.x, h / 2 - h * NOTCH_W / 2, w, h / 2 + h * NOTCH_W / 2)) }
    val body = Path.combine(PathOperation.Union, eye, handle)
    val withJaw = Path.combine(PathOperation.Union, body, jaw)
    return Path.combine(PathOperation.Difference, withJaw, notch)
}

private const val NOTCH = -14f
private const val TURN_MS = 120
private const val DISABLED_ALPHA = 0.4f
private const val EYE = 0.48f
private const val EYE_HEX = 0.31f
private const val HANDLE = 0.34f
private const val HANDLE_FROM = 0.8f
private const val JAW = 0.36f
private const val JAW_X = 0.4f
private const val NOTCH_W = 0.3f
private const val SHADOW = 0.35f
private const val SHINE = 0.55f
private val WIDTH = 100.dp
private val HEIGHT = 46.dp
private val ICON = 20.dp
private val DROP = 3.dp
private val EDGE = 1.5.dp
private val FOCUS = 3.dp
