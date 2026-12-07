package dev.kevin.kevrouage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.Spacing
import dev.kevin.kevrouage.ui.theme.onSteel
import dev.kevin.kit.ui.skin.LocalGameSkin

/** Fond de tous les écrans : celui de l'habillage, contenu dans la zone sûre. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    LocalGameSkin.current.Backdrop(modifier, content)
}

/** Le support des textes hors du plateau : le panneau de l'habillage. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    LocalGameSkin.current.Panel(modifier, content)
}

/** Écran secondaire (réglages, carnet) : bouton retour, titre au pochoir sur la tôle, contenu centré de largeur bornée. */
@Composable
fun MenuScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(Modifier.testTag(tag)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(AtelierIcons.Back, backLabel, onBack, Modifier.testTag("retour"))
                Text(
                    title,
                    style = AtelierTheme.type.title.onSteel(),
                    maxLines = 1,
                    modifier = Modifier.padding(start = Spacing.m).semantics { heading() },
                )
            }
            Column(
                Modifier
                    .widthIn(max = Dimens.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.l)
                    .padding(top = Spacing.m)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/** Jauge de progression (vers le prochain coffre) : celle de l'habillage. */
@Composable
fun ProgressGauge(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    LocalGameSkin.current.Gauge(fraction, modifier)
}

const val MAX_STARS = 3
