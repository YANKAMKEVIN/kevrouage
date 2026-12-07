package dev.kevin.kevrouage.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.kevin.kit.ui.skin.ButtonRank
import dev.kevin.kit.ui.skin.ButtonSpec
import dev.kevin.kit.ui.skin.LocalGameSkin

/** Les trois rangs de bouton : l'action (une seule par écran), le secondaire, le discret. */
typealias ButtonStyle = ButtonRank

/**
 * Bouton à texte du gabarit : il joue le son d'interface et l'effleurement haptique, et laisse sa forme
 * à l'habillage du jeu. [caption] ajoute une ligne de précision sous le texte (le numéro du défi).
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    enabled: Boolean = true,
    small: Boolean = false,
    caption: String? = null,
) {
    val feedback = LocalUiFeedback.current
    LocalGameSkin.current.Button(
        ButtonSpec(text, style, enabled, small, caption),
        {
            feedback()
            onClick()
        },
        modifier,
    )
}
