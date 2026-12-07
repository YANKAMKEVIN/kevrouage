package dev.kevin.kevrouage.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kit.ui.skin.IconSpec
import dev.kevin.kit.ui.skin.LocalGameSkin

/**
 * Bouton à icône du gabarit (pause, réglages, carnet, retour), cible de 48 dp au moins : il joue le son
 * d'interface et l'effleurement haptique, et laisse sa forme à l'habillage du jeu.
 */
@Composable
fun IconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = Dimens.iconButton,
) {
    val feedback = LocalUiFeedback.current
    LocalGameSkin.current.IconButton(
        IconSpec(icon, contentDescription, size, enabled),
        {
            feedback()
            onClick()
        },
        modifier,
    )
}
