package dev.kevin.kit.ui.skin

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp

/** Les trois rangs de bouton : l'action (une seule par écran), le secondaire, le discret. */
enum class ButtonRank { PRIMARY, SECONDARY, GHOST }

/** Le ton d'une consigne. Il se lit aussi à l'icône, jamais à la seule couleur. */
enum class NoticeTone { INFO, ADVICE, WARNING }

/**
 * Les couleurs d'un habillage, par rôle : le fond de l'écran ([ground]), les panneaux posés dessus
 * ([panel]), l'action principale ([accent]), ce qui est choisi ou gagné ([highlight]) et l'alerte
 * ([danger]). Chaque fond a sa couleur de texte (`on…`) : le contraste se vérifie par paires.
 */
@Immutable
data class SkinPalette(
    val ground: Color,
    val onGround: Color,
    val onGroundSoft: Color,
    val panel: Color,
    val onPanel: Color,
    val onPanelSoft: Color,
    val accent: Color,
    val onAccent: Color,
    val highlight: Color,
    val onHighlight: Color,
    val danger: Color,
    val onDanger: Color,
    val scrim: Color,
)

/** Ce qu'un bouton à texte doit dire : son texte, son rang, et une ligne de précision facultative. */
@Immutable
data class ButtonSpec(
    val text: String,
    val rank: ButtonRank = ButtonRank.SECONDARY,
    val enabled: Boolean = true,
    val small: Boolean = false,
    val caption: String? = null,
)

/** Ce qu'un bouton à icône doit montrer ; [label] est lu par le lecteur d'écran. */
@Immutable
data class IconSpec(
    val icon: ImageVector,
    val label: String,
    val size: Dp,
    val enabled: Boolean = true,
)

/**
 * L'habillage d'un jeu : le gabarit commun (écrans, fenêtres, barres) ne dessine rien lui-même, il
 * demande chaque pièce à l'habillage courant. Un jeu change de matière, de forme de bouton et de
 * mouvement en fournissant le sien, sans toucher au gabarit ni le recopier.
 */
@Stable
interface GameSkin {
    val palette: SkinPalette

    /** Le fond de tous les écrans, contenu dans la zone sûre. */
    @Composable
    fun Backdrop(
        modifier: Modifier,
        content: @Composable BoxScope.() -> Unit,
    )

    /** Le support des textes hors du plateau (fenêtres, fiches). */
    @Composable
    fun Panel(
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    )

    /** Un bouton à texte ; la cible tactile fait au moins 48 dp de haut. */
    @Composable
    fun Button(
        spec: ButtonSpec,
        onClick: () -> Unit,
        modifier: Modifier,
    )

    /** Un bouton à icône, de 48 dp au moins. */
    @Composable
    fun IconButton(
        spec: IconSpec,
        onClick: () -> Unit,
        modifier: Modifier,
    )

    /** Une consigne d'une ou deux lignes (remplace la bulle). */
    @Composable
    fun Notice(
        text: String,
        tone: NoticeTone,
        icon: ImageVector?,
        modifier: Modifier,
    )

    /** Une jauge de progression, [fraction] entre 0 et 1. */
    @Composable
    fun Gauge(
        fraction: Float,
        modifier: Modifier,
    )
}

/** L'habillage courant. Le jeu le fournit à la racine de son thème. */
val LocalGameSkin = staticCompositionLocalOf<GameSkin> { error("Aucun habillage : fournir LocalGameSkin à la racine de l'appli") }
