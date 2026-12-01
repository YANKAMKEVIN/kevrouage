package dev.kevin.kevrouage.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevrouage.domain.campaign.Lesson
import dev.kevin.kevrouage.domain.model.Refusal
import dev.kevin.kevrouage.domain.session.Hint
import dev.kevin.kevrouage.domain.session.HintReason
import dev.kevin.kevrouage.game.GameUiState
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.dead_end
import dev.kevin.kevrouage.resources.hint_direction
import dev.kevin.kevrouage.resources.hint_in_the_way
import dev.kevin.kevrouage.resources.hint_none
import dev.kevin.kevrouage.resources.hint_rings
import dev.kevin.kevrouage.resources.hint_toward
import dev.kevin.kevrouage.resources.hint_useless
import dev.kevin.kevrouage.resources.lesson_direction
import dev.kevin.kevrouage.resources.lesson_jam
import dev.kevin.kevrouage.resources.lesson_place
import dev.kevin.kevrouage.resources.lesson_sizes
import dev.kevin.kevrouage.resources.refused_collides
import dev.kevin.kevrouage.resources.refused_fixed
import dev.kevin.kevrouage.resources.refused_no_gear
import dev.kevin.kevrouage.resources.upcoming
import dev.kevin.kevrouage.ui.components.AtelierIcons
import dev.kevin.kevrouage.ui.text.label
import dev.kevin.kevrouage.ui.theme.AtelierColors
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val background: Color,
    val border: Color,
) {
    INFO(AtelierColors.Paper, AtelierColors.SandLine),
    ADVICE(AtelierColors.Paper, AtelierColors.Sun),
    WARNING(AtelierColors.Paper, AtelierColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (pourquoi un geste est refusé, l'indice demandé, l'impasse, la leçon du niveau, la nouveauté qui approche).
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.cardRadius))
                    .background(message.tone.background)
                    .border(Dimens.border, message.tone.border, RoundedCornerShape(Dimens.cardRadius))
                    .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = AtelierColors.Ink, modifier = Modifier.size(Dimens.star))
                }
                Text(message.text, style = AtelierTheme.type.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val refused = state.refused
    val hint = state.hint
    val lesson = state.lesson
    val upcoming = state.upcoming
    return when {
        refused != null -> Message(stringResource(refused.reason.text), Tone.WARNING, AtelierIcons.Lock)
        hint is Hint.Place || hint is Hint.Remove -> Message(hintText(hint), Tone.ADVICE, AtelierIcons.Hint)
        hint == Hint.Undo || state.deadEnd -> Message(stringResource(Res.string.dead_end), Tone.WARNING, AtelierIcons.Undo)
        hint == Hint.None -> Message(stringResource(Res.string.hint_none), Tone.ADVICE, AtelierIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, AtelierIcons.Lock)
        else -> null
    }
}

/** L'indice dit pourquoi ce geste : c'est ce qui apprend à jouer. */
@Composable
private fun hintText(hint: Hint): String {
    val size = (hint as? Hint.Place)?.size?.let { stringResource(it.label) }.orEmpty()
    val reason =
        when (hint) {
            is Hint.Place -> hint.reason
            is Hint.Remove -> hint.reason
            else -> HintReason.USELESS
        }
    return when (reason) {
        HintReason.RINGS -> stringResource(Res.string.hint_rings, size)
        HintReason.TOWARD -> stringResource(Res.string.hint_toward, size)
        HintReason.DIRECTION -> stringResource(Res.string.hint_direction, size)
        HintReason.USELESS -> stringResource(Res.string.hint_useless)
        HintReason.IN_THE_WAY -> stringResource(Res.string.hint_in_the_way)
    }
}

private val Refusal.text: StringResource
    get() =
        when (this) {
            Refusal.COLLIDES -> Res.string.refused_collides
            Refusal.FIXED -> Res.string.refused_fixed
            Refusal.NO_GEAR -> Res.string.refused_no_gear
        }

private val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.PLACE -> Res.string.lesson_place
            Lesson.SIZES -> Res.string.lesson_sizes
            Lesson.DIRECTION -> Res.string.lesson_direction
            Lesson.JAM -> Res.string.lesson_jam
        }
