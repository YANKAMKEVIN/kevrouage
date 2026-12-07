package dev.kevin.kevrouage.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    /** Écrou principal : au moins 240 x 52 dp, sous le pouce. */
    val buttonHeight = 64.dp
    val buttonHeightMedium = 54.dp
    val buttonHeightSmall = 48.dp
    val buttonMinWidth = 240.dp
    val iconButton = 48.dp
    val icon = 24.dp
    val contentMaxWidth = 520.dp
    val menuMaxWidth = 320.dp
    val topBar = 56.dp
    val toolBar = 80.dp

    /** L'établi à droite de l'accueil, téléphone couché ou ordinateur. */
    val benchSide = 320.dp
    val star = 22.dp
    val starBig = 54.dp
    val mascot = 150.dp
    val mascotHome = 190.dp
    val stamp = 64.dp
    val hand = 54.dp
    val messageStrip = 76.dp
    val toolWidth = 76.dp
    val mascotSmall = 96.dp
    val chip = 36.dp

    /** Plus petite cible tactile. */
    val target = 44.dp
}
