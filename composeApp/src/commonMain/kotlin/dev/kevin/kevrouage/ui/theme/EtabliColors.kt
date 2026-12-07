package dev.kevin.kevrouage.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevrouage.theme.EtabliPalette
import dev.kevin.kit.ui.skin.SkinPalette

/**
 * Les couleurs de l'habillage « Établi et plans au crayon », tirées de [EtabliPalette] (contrastes vérifiés
 * par les tests du moteur) : acier sombre, papier calque, orange de sécurité, crayon bleu, bois huilé.
 * [AtelierColors] reste la palette des roues et de leurs repères sur le plateau.
 */
object EtabliColors {
    val Steel = Color(EtabliPalette.STEEL)
    val SteelDeep = Color(EtabliPalette.STEEL_DEEP)
    val SteelLight = Color(EtabliPalette.STEEL_LIGHT)
    val SteelShine = Color(EtabliPalette.STEEL_SHINE)
    val Tracing = Color(EtabliPalette.TRACING)
    val TracingLight = Color(EtabliPalette.TRACING_LIGHT)
    val TracingFaded = Color(EtabliPalette.TRACING_FADED)
    val Safety = Color(EtabliPalette.SAFETY)
    val SafetyDeep = Color(EtabliPalette.SAFETY_DEEP)
    val Pencil = Color(EtabliPalette.PENCIL)
    val PencilDark = Color(EtabliPalette.PENCIL_DARK)
    val Graphite = Color(EtabliPalette.GRAPHITE)
    val GraphiteSoft = Color(EtabliPalette.GRAPHITE_SOFT)
    val Wood = Color(EtabliPalette.OILED_WOOD)
    val WoodDeep = Color(EtabliPalette.OILED_WOOD_DEEP)
    val OilStain = Color(EtabliPalette.OIL_STAIN)
    val Alert = Color(EtabliPalette.ALERT)
    val White = Color(EtabliPalette.WHITE)
    val Scrim = Color(EtabliPalette.SCRIM)

    /** Ruban de masquage qui tient les plans (translucide). */
    val Tape = Color(0xD9CBBE93)

    /** Les mêmes couleurs, rangées par rôle pour le gabarit commun. */
    val Roles =
        SkinPalette(
            ground = Steel,
            onGround = Tracing,
            onGroundSoft = TracingFaded,
            panel = Tracing,
            onPanel = Graphite,
            onPanelSoft = GraphiteSoft,
            accent = Safety,
            onAccent = Graphite,
            highlight = Pencil,
            onHighlight = Tracing,
            danger = Alert,
            onDanger = White,
            scrim = Scrim,
        )
}
