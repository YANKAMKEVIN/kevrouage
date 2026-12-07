package dev.kevin.kevrouage.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import dev.kevin.kevrouage.ui.etabli.EtabliSkin
import dev.kevin.kit.ui.skin.LocalGameSkin

/**
 * Thème du jeu : l'habillage « Établi et plans au crayon » (tôle perforée, plans sur calque, écrous orange,
 * bois huilé) fourni au gabarit commun, la typographie, et Material 3 accordé pour les composants système.
 */
@Composable
fun AtelierTheme(content: @Composable () -> Unit) {
    val scheme =
        darkColorScheme(
            primary = EtabliColors.Safety,
            onPrimary = EtabliColors.Graphite,
            secondary = EtabliColors.Pencil,
            onSecondary = EtabliColors.Tracing,
            background = EtabliColors.Steel,
            onBackground = EtabliColors.Tracing,
            surface = EtabliColors.Tracing,
            onSurface = EtabliColors.Graphite,
            surfaceVariant = EtabliColors.TracingLight,
            onSurfaceVariant = EtabliColors.GraphiteSoft,
            outline = EtabliColors.Pencil,
            error = EtabliColors.Alert,
            onError = EtabliColors.White,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalAtelierTypography provides atelierTypography(),
            LocalGameSkin provides EtabliSkin,
            content = content,
        )
    }
}

/** Accès court aux styles du jeu : `AtelierTheme.type.title`. */
object AtelierTheme {
    val type: AtelierTypography
        @Composable @ReadOnlyComposable
        get() = LocalAtelierTypography.current
}
