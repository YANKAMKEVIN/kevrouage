package dev.kevin.kevrouage.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.max
import dev.kevin.kevrouage.domain.session.Hint
import dev.kevin.kevrouage.game.GameEvent
import dev.kevin.kevrouage.game.GameUiState
import dev.kevin.kevrouage.game.Pointer
import dev.kevin.kevrouage.scene.BoardGeometry
import dev.kevin.kevrouage.scene.BoardScene
import dev.kevin.kevrouage.ui.components.AtelierIcons
import dev.kevin.kevrouage.ui.components.LocalAnimated
import dev.kevin.kevrouage.ui.theme.AtelierColors
import dev.kevin.kevrouage.ui.theme.AtelierTheme
import dev.kevin.kevrouage.ui.theme.Dimens
import dev.kevin.kevrouage.ui.theme.onSteel
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Le plateau : la planche et ses axes, puis la boîte à roues, dessinés d'après la scène à l'instant
 * présent. Il ne redessine en continu que pendant une animation (ou un repère qui bat) ; au repos, il ne
 * coûte rien. On joue au toucher (choisir dans la boîte, puis un axe) ou en faisant glisser une roue :
 * tant qu'elle est tenue, l'axe visé montre le sens qu'elle y prendrait. Chaque axe et chaque case est
 * une cible tactile d'au moins 44 dp, lisible par un lecteur d'écran.
 */
@Composable
fun BoardView(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = state.game
    val level = game.level
    val animated = LocalAnimated.current
    val hintAxle = hintAxle(state)
    var frame by remember { mutableLongStateOf(now()) }
    var flashAt by remember { mutableLongStateOf(LONG_AGO) }
    val held = remember { mutableStateOf<Held?>(null) }
    LaunchedEffect(state.refused?.stamp) { if (state.refused != null) flashAt = now() }
    val pulsing = animated && (hintAxle >= 0 || state.pointAt != null)
    LaunchedEffect(game, state.refused?.stamp, state.turns, pulsing) {
        do {
            withFrameNanos { }
            val t = now()
            frame = t
        } while (scene.animating(t) || pulsing || (animated && t < flashAt + FLASH_MS))
    }
    val measurer = rememberTextMeasurer()
    val countStyle = AtelierTheme.type.label.onSteel()
    val current by rememberUpdatedState(state)
    val send by rememberUpdatedState(onEvent)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, level) {
                BoardGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), level)
            }
        val marks = marks(state, hintAxle, frame, flashAt, animated)
        // Le glissé est capté par la boîte qui contient aussi les cibles : on peut saisir une roue sur son axe.
        Box(Modifier.fillMaxSize().gearDrag(g, { current }, held) { send(it) }) {
            Canvas(Modifier.fillMaxSize().testTag("plateau")) {
                drawBoard(g, game, scene, frame, marks, held.value, measurer, countStyle)
            }
            val target = with(density) { max(Dimens.target, (g.unit * TARGET_UNITS).toDp()) }
            level.axles.indices.forEach { axle ->
                AxleTarget(game, axle, g.center(axle), target, axle == hintAxle) { send(GameEvent.AxleTapped(axle)) }
            }
            val slot = with(density) { max(Dimens.target, g.slotSize.toDp()) }
            level.traySizes.forEach { size ->
                val c = g.traySlot(size)
                TraySlot(game, size, Offset(c.x, c.y), slot, size == state.selected) { send(GameEvent.TrayTapped(size)) }
            }
            state.pointAt?.let { TutorialHand(g, it, frame, animated) }
        }
    }
}

/** Axe à faire briller : celui de l'indice, ou celui que montre le tutoriel ; -1 sinon. */
private fun hintAxle(state: GameUiState): Int =
    when (val hint = state.hint) {
        is Hint.Place -> hint.axle
        is Hint.Remove -> hint.axle
        else -> (state.pointAt as? Pointer.AtAxle)?.axle ?: -1
    }

private fun marks(
    state: GameUiState,
    hintAxle: Int,
    frame: Long,
    flashAt: Long,
    animated: Boolean,
): Marks {
    val beat = if (animated) (sin(frame % GLOW_MS / GLOW_MS.toFloat() * 2 * PI.toFloat()) + 1f) / 2f else 1f
    val hintSize = (state.hint as? Hint.Place)?.size ?: state.game.gearAt(hintAxle.coerceAtLeast(0)).takeIf { hintAxle >= 0 }
    return Marks(
        hintAxle = hintAxle,
        hintSize = hintSize,
        culprit = state.refused?.other ?: -1,
        flash = if (animated) (1f - (frame - flashAt).toFloat() / FLASH_MS).coerceIn(0f, 1f) else 0f,
        beat = GLOW_MIN + (1f - GLOW_MIN) * beat,
        selected = state.selected,
    )
}

/** La main du tutoriel, qui montre une case de la boîte ou un axe en se balançant doucement. */
@Composable
private fun TutorialHand(
    g: BoardGeometry,
    pointer: Pointer,
    frame: Long,
    animated: Boolean,
) {
    val c =
        when (pointer) {
            is Pointer.AtTray -> g.traySlot(pointer.size).let { Offset(it.x, it.y) }
            is Pointer.AtAxle -> g.center(pointer.axle)
        }
    val bob = if (animated) sin(frame % BOB_MS / BOB_MS.toFloat() * 2 * PI.toFloat()) else 0f
    val hand = with(LocalDensity.current) { Dimens.hand.toPx() }
    Icon(
        AtelierIcons.Hand,
        contentDescription = null,
        tint = AtelierColors.Ink,
        modifier =
            Modifier
                .offset { IntOffset((c.x - hand * HAND_TIP_X).roundToInt(), (c.y - hand * HAND_TIP_Y).roundToInt()) }
                .size(Dimens.hand)
                .graphicsLayer { translationY = bob * hand * BOB_AMOUNT },
    )
}

private const val LONG_AGO = -100_000L
private const val FLASH_MS = 700L
private const val GLOW_MS = 1100L
private const val GLOW_MIN = 0.35f
private const val BOB_MS = 900L
private const val BOB_AMOUNT = 0.14f
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
private const val TARGET_UNITS = 3.4f
