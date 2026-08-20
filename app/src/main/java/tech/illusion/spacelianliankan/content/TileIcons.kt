package tech.illusion.spacelianliankan.content

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.pico.spatial.ui.foundation.vibrant.Vibrant
import com.pico.spatial.ui.foundation.vibrant.withVibrant
import tech.illusion.spacelianliankan.game.TileColor
import tech.illusion.spacelianliankan.game.TileShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fixed game-content hues (design-contract.md element table): locked via `withVibrant(Vibrant.None)`
 * so a pair's identity never shifts with ambient light or the system Vibrant toggle — unlike
 * PicoTheme's adaptive semantic roles, which these deliberately are not.
 *
 * 2026-08-18 reskin: recolored to the "Neon Grid" cyberpunk palette alongside `SpaceTheme.kt`'s
 * `SpaceLianliankanColorScheme`. The enum member names (CORAL/MARIGOLD/JADE/CORNFLOWER) are stable
 * internal identifiers only — never shown to the player — so they're left as-is even though they no
 * longer describe their assigned hue.
 */
fun TileColor.toFixedColor(): Color = when (this) {
    TileColor.CORAL -> Color(0xFF00F0FF)
    TileColor.MARIGOLD -> Color(0xFFFFE94A)
    TileColor.JADE -> Color(0xFF39FF88)
    TileColor.CORNFLOWER -> Color(0xFFFF7A2E)
}.withVibrant(Vibrant.None)

/** Draws one of the 6 game-content shapes filling `modifier`'s bounds, in the given (already fixed) color. */
@Composable
fun TileShapeIcon(shape: TileShape, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        when (shape) {
            TileShape.CIRCLE -> drawCircle(color = color, radius = size.minDimension / 2f)
            TileShape.SQUARE -> drawSquare(color)
            TileShape.TRIANGLE -> drawPath(trianglePath(size.width, size.height), color = color)
            TileShape.DIAMOND -> drawPath(diamondPath(size.width, size.height), color = color)
            TileShape.STAR -> drawPath(starPath(size.width, size.height), color = color)
            TileShape.HEXAGON -> drawPath(polygonPath(size.width, size.height, sides = 6), color = color)
        }
    }
}

private fun DrawScope.drawSquare(color: Color) {
    val inset = size.width * 0.06f
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(size.width * 0.14f, size.height * 0.14f),
    )
}

private fun trianglePath(w: Float, h: Float) = Path().apply {
    moveTo(w / 2f, h * 0.06f)
    lineTo(w * 0.94f, h * 0.90f)
    lineTo(w * 0.06f, h * 0.90f)
    close()
}

private fun diamondPath(w: Float, h: Float) = Path().apply {
    moveTo(w / 2f, 0f)
    lineTo(w, h / 2f)
    lineTo(w / 2f, h)
    lineTo(0f, h / 2f)
    close()
}

private fun polygonPath(w: Float, h: Float, sides: Int, rotationDeg: Double = -90.0): Path {
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) / 2f
    val rot = Math.toRadians(rotationDeg)
    val path = Path()
    for (i in 0 until sides) {
        val angle = rot + 2 * PI * i / sides
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun starPath(w: Float, h: Float): Path {
    val cx = w / 2f
    val cy = h / 2f
    val outerR = minOf(w, h) / 2f
    val innerR = outerR * 0.44f
    val points = 5
    val rot = Math.toRadians(-90.0)
    val path = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = rot + PI * i / points
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
