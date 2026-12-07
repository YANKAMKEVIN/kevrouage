package dev.kevin.kevrouage.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import dev.kevin.kevrouage.domain.model.GameState
import dev.kevin.kevrouage.domain.model.GearSize
import dev.kevin.kevrouage.domain.model.Preview
import dev.kevin.kevrouage.domain.model.PreviewKind
import dev.kevin.kevrouage.domain.model.Status
import dev.kevin.kevrouage.scene.BoardGeometry
import dev.kevin.kevrouage.scene.BoardScene
import dev.kevin.kevrouage.scene.GearPose
import dev.kevin.kevrouage.ui.theme.AtelierColors
import dev.kevin.kevrouage.ui.theme.EtabliColors
import dev.kevin.kevrouage.ui.theme.metal

/** Ce que le dessin d'une image doit savoir en plus de la scène. */
class Marks(
    /** Axe montré par l'indice, ou -1, et la taille conseillée. */
    val hintAxle: Int,
    val hintSize: GearSize?,
    /** Roue gênante du dernier refus, ou -1, et l'éclat de son anneau (0..1). */
    val culprit: Int,
    val flash: Float,
    /** Battement des repères (0..1). */
    val beat: Float,
    val selected: GearSize?,
)

/** Une roue tenue sous le doigt : d'où elle vient (-1 : la boîte), où elle tomberait, et ce que ça donnerait. */
data class Held(
    val size: GearSize,
    val from: Int,
    val at: Offset,
    val target: Int = -1,
    val preview: Preview? = null,
)

/** Une image du plateau à l'instant [t] : planche, roues, courroies, repères, roue tenue, puis la boîte. */
@Suppress("LongParameterList")
fun DrawScope.drawBoard(
    g: BoardGeometry,
    game: GameState,
    scene: BoardScene,
    t: Long,
    marks: Marks,
    held: Held?,
    measurer: TextMeasurer,
    countStyle: TextStyle,
) {
    val level = game.level
    drawPlank(g)
    level.axles.indices.forEach { if (game.gearAt(it) == null || it == held?.from) drawSocket(g.center(it), g.unit) }
    drawRing(g, marks.hintAxle.coerceAtLeast(0), marks.hintSize, EtabliColors.Pencil, if (marks.hintAxle >= 0) marks.beat else 0f)
    level.axles.indices.forEach { axle ->
        val size = game.gearAt(axle) ?: return@forEach
        if (axle == held?.from) return@forEach
        drawPlankGear(g, axle, size, level.fixedAt(axle), scene.pose(axle, t), scene.bellSwing(axle, t))
    }
    level.belts.forEach { drawBelt(g, it) }
    scene.ghosts(t).forEach { ghost ->
        val pose = GearPose(0f, 1f + ghost.progress * GHOST_GROW, 0f)
        drawPlankGear(g, ghost.axle, ghost.size, null, pose, 0f, alpha = 1f - ghost.progress)
    }
    drawBellArrows(g, game)
    if (marks.culprit >= 0) drawRing(g, marks.culprit, game.gearAt(marks.culprit), EtabliColors.Alert, marks.flash)
    val jam = game.motion.jam
    if (game.status == Status.LOST) {
        jam?.axles?.forEach { drawRing(g, it, game.gearAt(it), EtabliColors.Alert, JAM_RING) }
        if (jam == null) level.bells.forEach { drawRing(g, it.axle, it.size, EtabliColors.Alert, JAM_RING) }
    }
    drawTray(g, game, marks, held, measurer, countStyle)
    if (held != null) drawHeld(g, game, held)
}

/** La roue tenue : son aperçu sur l'axe visé (avec le sens qu'elle y prendrait), puis la roue sous le doigt. */
private fun DrawScope.drawHeld(
    g: BoardGeometry,
    game: GameState,
    held: Held,
) {
    val preview = held.preview
    if (held.target >= 0 && preview != null) {
        val c = g.center(held.target)
        val pitch = g.radius(held.size)
        drawGear(c, pitch, held.size.teeth, 0f, held.size.metal, g.unit, held.size.ordinal + 1, PREVIEW_ALPHA)
        val color =
            when (preview.kind) {
                PreviewKind.TURNS -> AtelierColors.Ink
                PreviewKind.RINGS -> AtelierColors.Good
                PreviewKind.IDLE -> AtelierColors.InkSoft
                PreviewKind.COLLIDES, PreviewKind.JAMS, PreviewKind.WRONG_WAY -> EtabliColors.Alert
            }
        val spin = preview.spin
        if (spin != null) drawSpinArrow(c, pitch + g.unit * ARROW_GAP, spin, color, g.unit * ARROW_WIDTH)
        if (preview.kind == PreviewKind.COLLIDES || preview.kind == PreviewKind.JAMS) {
            drawRing(g, held.target, held.size, color, 1f)
            if (preview.other >= 0) drawRing(g, preview.other, game.gearAt(preview.other), color, 1f)
        }
    }
    val unit = g.unit * LIFT
    drawGear(held.at, g.radius(held.size) * LIFT, held.size.teeth, 0f, held.size.metal, unit, held.size.ordinal + 1, HELD_ALPHA)
}

/**
 * La boîte à roues, toujours au même endroit sous la planche : une case par taille, la roue dessinée
 * à l'échelle de la case, le nombre qu'il en reste, et la case choisie cerclée de la couleur d'action.
 */
private fun DrawScope.drawTray(
    g: BoardGeometry,
    game: GameState,
    marks: Marks,
    held: Held?,
    measurer: TextMeasurer,
    countStyle: TextStyle,
) {
    val unit = g.slotSize * TRAY_UNIT
    val box = Offset(g.width * TRAY_SIDE, g.boardHeight + g.trayHeight * TRAY_TOP)
    val boxSize = Size(g.width * (1 - 2 * TRAY_SIDE), g.trayHeight * (1 - 2 * TRAY_TOP))
    drawRoundRect(EtabliColors.Steel, box, boxSize, CornerRadius(unit))
    drawRoundRect(EtabliColors.SteelShine, box, boxSize, CornerRadius(unit), style = Stroke(unit * TRAY_EDGE))
    GearSize.entries.forEach { size ->
        val c = g.traySlot(size).let { Offset(it.x, it.y) }
        val half = g.slotSize / 2
        val total = game.level.trayCount(size)
        val left = game.inTray(size) - if (held != null && held.from == -1 && held.size == size) 1 else 0
        drawRoundRect(EtabliColors.SteelDeep, Offset(c.x - half, c.y - half), Size(g.slotSize, g.slotSize), CornerRadius(unit))
        if (total == 0) return@forEach
        val r = g.trayRadius(size)
        val gearUnit = r / size.radius
        drawGear(c, r, size.teeth, 0f, size.metal, gearUnit, size.ordinal + 1, if (left > 0) 1f else EMPTY_ALPHA)
        if (size == marks.selected && left > 0) {
            drawRoundRect(
                EtabliColors.Safety,
                Offset(c.x - half, c.y - half),
                Size(g.slotSize, g.slotSize),
                CornerRadius(unit),
                style = Stroke(unit * SELECTED),
            )
        }
        val text = measurer.measure("×$left", countStyle)
        drawText(text, topLeft = Offset(c.x + half - text.size.width - unit * COUNT_PAD, c.y + half - text.size.height))
    }
}

private const val GHOST_GROW = 0.25f
private const val JAM_RING = 0.9f
private const val PREVIEW_ALPHA = 0.55f
private const val HELD_ALPHA = 0.92f
private const val LIFT = 1.06f
private const val ARROW_GAP = 0.85f
private const val ARROW_WIDTH = 0.3f
private const val TRAY_UNIT = 0.1f
private const val TRAY_SIDE = 0.03f
private const val TRAY_TOP = 0.04f
private const val TRAY_EDGE = 0.3f
private const val EMPTY_ALPHA = 0.3f
private const val SELECTED = 0.5f
private const val COUNT_PAD = 0.6f
