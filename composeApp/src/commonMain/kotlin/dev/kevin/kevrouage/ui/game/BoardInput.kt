package dev.kevin.kevrouage.ui.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevrouage.domain.model.Action
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.domain.rules.Rules
import dev.kevin.kevrouage.game.GameEvent
import dev.kevin.kevrouage.game.GameUiState
import dev.kevin.kevrouage.game.Overlay
import dev.kevin.kevrouage.resources.Res
import dev.kevin.kevrouage.resources.axle_advised
import dev.kevin.kevrouage.resources.tray_selected
import dev.kevin.kevrouage.resources.tray_slot
import dev.kevin.kevrouage.scene.BoardGeometry
import dev.kevin.kevrouage.scene.Pt
import dev.kevin.kevrouage.ui.text.axleLabel
import dev.kevin.kevrouage.ui.text.label
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

// Entrées du plateau : le glissé des roues, et les cibles tactiles (axes, cases de la boîte).

/** Glisser une roue : de la boîte vers un axe, d'un axe à l'autre, ou d'un axe vers la boîte. */
internal fun Modifier.gearDrag(
    g: BoardGeometry,
    state: () -> GameUiState,
    held: MutableState<Held?>,
    send: (GameEvent) -> Unit,
): Modifier =
    pointerInput(g) {
        detectDragGestures(
            onDragStart = { at -> held.value = pick(g, state(), at) },
            onDrag = { change, amount ->
                val h = held.value
                if (h != null) {
                    change.consume()
                    held.value = aim(g, state().game, h.copy(at = h.at + amount))
                }
            },
            onDragEnd = {
                held.value?.let { h -> drop(g, h)?.let { send(GameEvent.Dropped(it)) } }
                held.value = null
            },
            onDragCancel = { held.value = null },
        )
    }

/** Ce que le doigt saisit en [at] : une roue de la boîte, ou une roue du joueur sur la planche. */
private fun pick(
    g: BoardGeometry,
    state: GameUiState,
    at: Offset,
): Held? {
    val game = state.game
    if (state.overlay != Overlay.None || game.status != Status.PLAYING) return null
    val p = Pt(at.x, at.y)
    val fromTray = g.trayAt(p)
    if (fromTray != null) return if (game.inTray(fromTray) > 0) Held(fromTray, -1, at) else null
    val axle = g.playerGearAt(game, p)
    val size = game.placed.getOrNull(axle) ?: return null
    return Held(size, axle, at)
}

/** L'axe visé par la roue tenue et ce que donnerait le geste : le joueur voit le sens avant de lâcher. */
private fun aim(
    g: BoardGeometry,
    game: GameState,
    held: Held,
): Held {
    val target = g.nearestAxle(Pt(held.at.x, held.at.y))
    val action = action(held, target) ?: return held.copy(target = -1, preview = null)
    return held.copy(target = target, preview = Rules.preview(game, action))
}

private fun action(
    held: Held,
    target: Int,
): Action? =
    when {
        target < 0 || target == held.from -> null
        held.from < 0 -> Action.Place(target, held.size)
        else -> Action.Move(held.from, target)
    }

/** Le geste joué en lâchant : sur un axe, poser ou déplacer ; sur la boîte, rendre la roue. */
private fun drop(
    g: BoardGeometry,
    held: Held,
): Action? {
    action(held, held.target)?.let { return it }
    val overTray = held.at.y >= g.boardHeight
    return if (held.from >= 0 && overTray) Action.Remove(held.from) else null
}

/** Cible tactile d'un axe, centrée sur lui : sa roue (ou l'axe libre), son sens, et s'il est conseillé. */
@Composable
internal fun AxleTarget(
    game: GameState,
    axle: Int,
    c: Offset,
    side: Dp,
    advised: Boolean,
    onTap: () -> Unit,
) {
    val label = axleLabel(game, axle)
    val spin = stringResource(game.motion.spins[axle].label)
    val status = if (advised) "$spin, ${stringResource(Res.string.axle_advised)}" else spin
    CenteredTarget(c, side, "axe-$axle", label, status, onTap)
}

/** Cible tactile d'une case de la boîte : sa taille, ce qu'il en reste, et si elle est choisie. */
@Composable
internal fun TraySlot(
    game: GameState,
    size: GearSize,
    c: Offset,
    side: Dp,
    selected: Boolean,
    onTap: () -> Unit,
) {
    val left = game.inTray(size)
    val label = pluralStringResource(Res.plurals.tray_slot, left, left, stringResource(size.label))
    val status = if (selected) stringResource(Res.string.tray_selected) else ""
    CenteredTarget(c, side, "boite-${size.name}", label, status, onTap)
}

@Suppress("LongParameterList")
@Composable
private fun CenteredTarget(
    c: Offset,
    side: Dp,
    tag: String,
    label: String,
    status: String,
    onTap: () -> Unit,
) {
    val half = with(LocalDensity.current) { side.toPx() / 2 }
    Box(
        Modifier
            .offset { IntOffset((c.x - half).roundToInt(), (c.y - half).roundToInt()) }
            .size(side)
            .testTag(tag)
            .semantics {
                contentDescription = label
                if (status.isNotEmpty()) stateDescription = status
            }.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onTap,
            ),
    )
}
