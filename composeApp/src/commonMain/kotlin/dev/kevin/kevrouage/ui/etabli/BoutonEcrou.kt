package dev.kevin.kevrouage.ui.etabli

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kevrouage.ui.theme.Spacing
import dev.kevin.kit.ui.skin.ButtonRank
import dev.kevin.kit.ui.skin.ButtonSpec

/**
 * Le bouton du jeu : une barre à six pans couchée, avec son écrou. L'action principale est peinte à
 * l'orange de sécurité et porte un écrou d'acier à gauche ; les autres sont en acier brut, avec une
 * rondelle. Sous le doigt, la barre s'enfonce sur sa cale et l'écrou se visse d'un sixième de tour
 * (ses six pans retombent alors exactement sur leur place : il est prêt pour le tour suivant).
 * Le bouton discret n'est qu'un mot souligné au crayon.
 */
@Composable
fun BoutonEcrou(
    spec: ButtonSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (spec.rank == ButtonRank.GHOST) MotSouligne(spec, onClick, modifier) else BarreEcrou(spec, onClick, modifier)
}

/** Le bouton discret : un mot souligné, au calque sur l'acier ; orange quand il a le focus. */
@Composable
private fun MotSouligne(
    spec: ButtonSpec,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        modifier
            .graphicsLayer { alpha = if (spec.enabled) 1f else DISABLED_ALPHA }
            .clickable(interactionSource = interaction, indication = null, enabled = spec.enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = Dimens.buttonHeightSmall)
            .padding(horizontal = Spacing.l),
        Alignment.Center,
    ) {
        Text(
            spec.text,
            style =
                AtelierTheme.type.heading.copy(
                    color = if (focused) EtabliColors.Safety else EtabliColors.Tracing,
                    textDecoration = TextDecoration.Underline,
                ),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** La barre à six pans et son écrou (action principale) ou sa rondelle (secondaire). */
@Composable
private fun BarreEcrou(
    spec: ButtonSpec,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val turn by animateFloatAsState(if (pressed) SIXTH else 0f, if (pressed) tween(TURN_MS) else tween(0))
    val sink by animateFloatAsState(if (pressed) 1f else 0f, tween(SINK_MS))
    val base =
        modifier
            .graphicsLayer { alpha = if (spec.enabled) 1f else DISABLED_ALPHA }
            .clickable(interactionSource = interaction, indication = null, enabled = spec.enabled, role = Role.Button, onClick = onClick)
    val primary = spec.rank == ButtonRank.PRIMARY
    val height =
        when {
            primary -> Dimens.buttonHeight
            spec.small -> Dimens.buttonHeightSmall
            else -> Dimens.buttonHeightMedium
        }
    Box(
        base
            .height(height)
            .drawWithCache {
                val lip = LIP.toPx()
                val bar = hexBar(size, 0f, Path())
                val face = hexBar(size.copy(height = size.height - lip), 0f, Path())
                val nutPath = Path()
                val h = size.height - lip
                val nutCenter = Offset(h * BAR_POINT + h * NUT_X, h / 2)
                val ring = FOCUS.toPx()
                val edge = EDGE.toPx()
                onDrawBehind {
                    drawPath(bar, if (primary) EtabliColors.SafetyDeep else EtabliColors.SteelDeep)
                    translate(top = sink * lip) {
                        drawPath(face, if (primary) EtabliColors.Safety else EtabliColors.SteelLight)
                        drawLine(
                            if (primary) EtabliColors.TracingLight else EtabliColors.SteelShine,
                            Offset(h * BAR_POINT, edge),
                            Offset(size.width - h * BAR_POINT, edge),
                            edge,
                            alpha = SHINE,
                        )
                        if (primary) {
                            drawNut(nutCenter, h * NUT, turn, SteelNut, nutPath)
                        } else {
                            drawCircle(EtabliColors.SteelDeep, h * WASHER, nutCenter)
                            drawCircle(EtabliColors.SteelShine, h * WASHER, nutCenter, style = Stroke(edge))
                            drawCircle(EtabliColors.Steel, h * WASHER * WASHER_HOLE, nutCenter)
                        }
                        if (focused) drawPath(face, EtabliColors.Pencil, style = Stroke(ring))
                    }
                }
            }.padding(start = height * (BAR_POINT + NUT_X * 2), end = height * BAR_POINT, bottom = LIP),
        contentAlignment = Alignment.Center,
    ) {
        Label(spec, primary) { sink * LIP.toPx() }
    }
}

/** Le texte frappé sur la barre, et sa précision dessous ; il descend avec la barre. */
@Composable
private fun Label(
    spec: ButtonSpec,
    primary: Boolean,
    drop: Density.() -> Float,
) {
    val ink = if (primary) EtabliColors.Graphite else EtabliColors.Tracing
    Column(
        Modifier.graphicsLayer { translationY = drop() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            spec.text,
            style = AtelierTheme.type.button.copy(color = ink, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(MIN_TEXT, if (primary) AtelierTheme.type.button.fontSize else SMALL_TEXT, 1.sp),
        )
        spec.caption?.let {
            Text(it, style = AtelierTheme.type.label.copy(color = ink), maxLines = 1)
        }
    }
}

private const val SIXTH = 60f
private const val TURN_MS = 160
private const val SINK_MS = 90
private const val DISABLED_ALPHA = 0.45f
private const val NUT = 0.3f
private const val NUT_X = 0.36f
private const val WASHER = 0.2f
private const val WASHER_HOLE = 0.5f
private const val SHINE = 0.6f
private val LIP = 4.dp
private val FOCUS = 3.dp
private val EDGE = 1.5.dp
private val MIN_TEXT = 11.sp
private val SMALL_TEXT = 18.sp
