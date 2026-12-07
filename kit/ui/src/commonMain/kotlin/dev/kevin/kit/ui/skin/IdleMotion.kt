package dev.kevin.kit.ui.skin

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Vrai si la personne a demandé au système de réduire les animations (« Supprimer les animations » sur
 * Android, « Réduire les animations » sur iOS). Les mouvements au repos s'arrêtent alors.
 */
@Composable
expect fun prefersReducedMotion(): Boolean

/** Faux quand les mouvements au repos doivent se taire (réglage du système, parcours automatisés). */
val LocalIdleMotion = staticCompositionLocalOf { true }

/**
 * Phase d'un mouvement au repos : elle va de 0 à 1 en [periodMs] puis recommence (ou revient, si
 * [backAndForth]). Reste à [rest] quand les mouvements sont coupés. À lire dans un bloc `graphicsLayer`
 * ou de dessin : la composition n'est alors jamais refaite.
 */
@Composable
fun idlePhase(
    periodMs: Int,
    backAndForth: Boolean = false,
    rest: Float = 0f,
): State<Float> {
    if (!LocalIdleMotion.current) return remember(rest) { mutableFloatStateOf(rest) }
    return rememberInfiniteTransition(label = "repos").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                tween(periodMs, easing = LinearEasing),
                if (backAndForth) RepeatMode.Reverse else RepeatMode.Restart,
            ),
        label = "repos",
    )
}
