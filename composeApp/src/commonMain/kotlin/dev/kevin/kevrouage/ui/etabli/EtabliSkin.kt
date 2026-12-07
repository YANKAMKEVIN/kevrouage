package dev.kevin.kevrouage.ui.etabli

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kit.ui.skin.ButtonSpec
import dev.kevin.kit.ui.skin.GameSkin
import dev.kevin.kit.ui.skin.IconSpec
import dev.kevin.kit.ui.skin.NoticeTone
import dev.kevin.kit.ui.skin.SkinPalette

/**
 * L'habillage « Établi et plans au crayon » de Rouages, pièce par pièce pour le gabarit commun :
 *  - la matière : la tôle d'acier perforée ([Tole]) et le papier calque des plans ([Plan]) ;
 *  - le bouton : une barre à six pans et son écrou qui se visse d'un sixième de tour ([BoutonEcrou]),
 *    un écrou seul pour les icônes ([EcrouIcone]) ;
 *  - la consigne : une fiche d'atelier à onglet ([Fiche]) ;
 *  - la jauge : un réglet gradué en dix ([Regle]).
 * Les pièces propres à ce jeu (plaque rivetée, établi de bois huilé, clés plates, engrenage au crayon)
 * sont dans ce même dossier et posées directement par les écrans.
 */
object EtabliSkin : GameSkin {
    override val palette: SkinPalette = EtabliColors.Roles

    @Composable
    override fun Backdrop(
        modifier: Modifier,
        content: @Composable BoxScope.() -> Unit,
    ) = Tole(modifier, content)

    @Composable
    override fun Panel(
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) = Plan(modifier, content)

    @Composable
    override fun Button(
        spec: ButtonSpec,
        onClick: () -> Unit,
        modifier: Modifier,
    ) = BoutonEcrou(spec, onClick, modifier)

    @Composable
    override fun IconButton(
        spec: IconSpec,
        onClick: () -> Unit,
        modifier: Modifier,
    ) = EcrouIcone(spec, onClick, modifier)

    @Composable
    override fun Notice(
        text: String,
        tone: NoticeTone,
        icon: ImageVector?,
        modifier: Modifier,
    ) = Fiche(text, tone, icon, modifier)

    @Composable
    override fun Gauge(
        fraction: Float,
        modifier: Modifier,
    ) = Regle(fraction, modifier)
}
