package tech.illusion.spacelianliankan.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import tech.illusion.spacelianliankan.game.TilePattern

/** How much bigger than a plain grid cell the carried tile renders while lifted — shared with
 * [tech.illusion.spacelianliankan.content.BoardGridContent]'s overlap-based drop-target detection so the
 * hit area always matches what's actually drawn on screen. */
const val CARRIED_TILE_SCALE = 1.14f

/** design-contract.md §2/§3: the tile currently "in hand" — follows the raw pointer continuously
 * (unlike the grid cells it hovers over, which are snapped), lifted and glowing to read as picked up. */
@Composable
fun CarriedTileOverlay(pattern: TilePattern, pointerPx: Offset, cellSizePx: Float, density: Density) {
    val liftedSizePx = cellSizePx * CARRIED_TILE_SCALE
    val sizeDp = with(density) { liftedSizePx.toDp() }
    val leftDp = with(density) { (pointerPx.x - liftedSizePx / 2f).toDp() }
    val topDp = with(density) { (pointerPx.y - liftedSizePx / 2f).toDp() }
    Box(modifier = Modifier.offset(x = leftDp, y = topDp).size(sizeDp)) {
        TileShapeIcon(
            shape = pattern.shape,
            color = pattern.color.toFixedColor(),
            modifier = Modifier.size(sizeDp * 0.58f).offset(x = sizeDp * 0.21f, y = sizeDp * 0.21f),
        )
    }
}

/** design-contract.md §2: origin-slot -> candidate connect line, only rendered while the candidate is a
 * legal match (design-contract.md: "仅在图案相同且连通判定成立时才渲染"). [waypoints] is the actual route
 * [tech.illusion.spacelianliankan.game.MatchEngine.findPath] found (already mapped to panel-local pixel
 * centers, virtual border-ring cells clamped onto the nearest visible edge since the board panel clips
 * anything drawn outside it) — drawn as a real polyline instead of a fixed bend, so the line traces
 * through the same empty cells the match logic actually used rather than cutting across occupied ones. */
@Composable
fun ConnectLineOverlay(modifier: Modifier, waypoints: List<Offset>) {
    if (waypoints.size < 2) return
    val glow = PicoTheme.colorScheme.labelPrimaryLight
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(waypoints.first().x, waypoints.first().y)
            for (point in waypoints.drop(1)) lineTo(point.x, point.y)
        }
        drawPath(
            path = path,
            color = glow,
            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Shown for a few seconds, centered over the board, when a release holds the same pattern as the origin
 * but [MatchEngine.canConnect] still rejects it — otherwise indistinguishable from a plain miss to the
 * player, and repeatedly mistaken for a bug in practice ("identical tiles won't connect") when it's
 * actually the 2-turn connectivity rule correctly blocking a pair the current board layout doesn't have
 * room for yet. Light fill (matching the board's own glass tone) with dark label text reads as a gentle
 * explanation — the earlier solid dark fill read as too heavy/alarming for a non-error hint. */
@Composable
fun BlockedHintBanner(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth(0.86f)
            .clip(RoundedCornerShape(16.dp))
            .background(PicoTheme.colorScheme.fillLight)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "这两张图案相同，不过牌墙还没消开，暂时连不通～",
            style = PicoTheme.typography.bodyMedium,
            color = PicoTheme.colorScheme.labelPrimary,
            textAlign = TextAlign.Center,
        )
    }
}
