package tech.illusion.spacelianliankan.content

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.haptic.controllerHapticFeedback
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.graphics.SpatialHoverStyle
import kotlinx.coroutines.delay
import tech.illusion.spacelianliankan.game.GameClock
import tech.illusion.spacelianliankan.game.LevelLibrary
import tech.illusion.spacelianliankan.game.MatchEngine
import tech.illusion.spacelianliankan.game.ProgressStore
import tech.illusion.spacelianliankan.game.Pt
import tech.illusion.spacelianliankan.game.TilePattern

private const val TAG = "SpaceLianliankan"

/** Width of the fixed right-hand column that hosts the HUD (200dp) or result panel (280dp) — fixed at the
 * wider of the two so switching between them never shifts the board's position in the window. */
private val SIDE_COLUMN_WIDTH = 280.dp

private sealed class GamePhase {
    data object NotStarted : GamePhase()
    data object Playing : GamePhase()
    data class Cleared(val elapsedSeconds: Int, val moves: Int, val score: Int) : GamePhase()
    data class AllClear(val totalElapsedSeconds: Int, val totalScore: Int) : GamePhase()
    data class Failed(val pairsCleared: Int, val pairsTotal: Int, val score: Int) : GamePhase()
}

/**
 * Orchestrates the whole play session: start page, 5-level progression, per-level countdown/score HUD,
 * grab-carry-drop matching, and the three result outcomes.
 *
 * Runs inside a plain `WindowContainer` (2D shared-space window), not a `Stage` — every element here is
 * flat Compose content with no genuine 3D geometry, so there was nothing an immersive full-space session
 * bought this game (2026-08-13 user call: "该游戏不用沉浸式，平面窗口模式就挺合适的"). That's why there is
 * no head-pose calibration or 3D anchor/`TransformComponent` positioning here — a `WindowContainer`
 * positions and lets the user move the whole window itself, the same way any other windowed app does.
 *
 * design-contract.md models `start_panel`/`board`/`hud_panel`/`result_panel` as four panels; this renders
 * them from two Compose slots in a `Row` instead — the left slot switches between start content and the
 * tile grid, the right slot switches between HUD and result content. The contract constrains what's shown
 * and when, not how many composables back it, and a screenshot can't tell the difference.
 */
@Composable
fun BoardStage() {
    val context = LocalContext.current
    val progressStore = remember { ProgressStore(context) }

    var phase by remember { mutableStateOf<GamePhase>(GamePhase.NotStarted) }
    var currentLevel by remember { mutableIntStateOf(1) }
    var engine by remember { mutableStateOf<MatchEngine?>(null) }
    var clock by remember { mutableStateOf<GameClock?>(null) }
    var cumulativeScore by remember { mutableIntStateOf(0) }
    var movesThisLevel by remember { mutableIntStateOf(0) }
    var totalElapsedSeconds by remember { mutableIntStateOf(0) }
    // GameClock/MatchEngine mutate their own fields in place rather than exposing Compose state; bumping
    // this after every such mutation is what makes their side reliably recompose.
    var tick by remember { mutableIntStateOf(0) }

    fun startLevel(level: Int) {
        val config = LevelLibrary.forLevel(level)
        engine = MatchEngine(cols = config.cols, rows = config.rows)
        clock = GameClock(config.timeLimitSeconds)
        currentLevel = level
        movesThisLevel = 0
        phase = GamePhase.Playing
        tick++
    }

    fun startNewGame() {
        cumulativeScore = 0
        totalElapsedSeconds = 0
        startLevel(1)
    }

    // Called once per drag release (match or snapback) — the only place score/moves/win advance.
    fun onMatchAttempt(matched: Boolean) {
        movesThisLevel++
        if (matched) cumulativeScore += 100
        val e = engine
        val c = clock
        if (matched && e != null && c != null && e.isCleared()) {
            val config = LevelLibrary.forLevel(currentLevel)
            val elapsed = config.timeLimitSeconds - c.remainingSeconds
            totalElapsedSeconds += elapsed
            if (LevelLibrary.isLastLevel(currentLevel)) {
                progressStore.submitScore(cumulativeScore)
                phase = GamePhase.AllClear(totalElapsedSeconds, cumulativeScore)
            } else {
                phase = GamePhase.Cleared(elapsed, movesThisLevel, cumulativeScore)
            }
        }
        tick++
    }

    // ── per-second countdown, only while actually playing ──────────────────────
    LaunchedEffect(phase, clock) {
        val c = clock
        if (phase !is GamePhase.Playing || c == null) return@LaunchedEffect
        while (!c.isExpired) {
            delay(1000)
            c.tick()
            tick++
            if (c.isExpired) {
                val config = LevelLibrary.forLevel(currentLevel)
                val pairsTotal = (config.cols * config.rows) / 2
                val pairsCleared = pairsTotal - ((engine?.remainingCount() ?: 0) / 2)
                progressStore.submitScore(cumulativeScore)
                phase = GamePhase.Failed(pairsCleared, pairsTotal, cumulativeScore)
            }
        }
    }

    // design-style: opaque-root — manifest windowcontainer.materialbackground is off (see AndroidManifest),
    // so nothing else paints this window's background. The approved mockup calls for a deliberate
    // deep-space canvas (SpaceLianliankanColorScheme.fillSecondary), not the system's ambient-adaptive
    // glass; the starfield is the cheap atmosphere that actually makes it read as "space" rather than
    // just a flat dark rectangle.
    Box(
        modifier = Modifier.fillMaxSize().background(PicoTheme.colorScheme.fillSecondary),
    ) {
        StarfieldBackground(modifier = Modifier.fillMaxSize())

        Row(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val currentTick = tick // read so this slot recomposes on every tick/match/reshuffle
                val e = engine
                val isFrozen = phase is GamePhase.Failed
                if (phase is GamePhase.NotStarted || e == null) {
                    StartPanelContent(bestScore = progressStore.bestScore(), onStart = { startNewGame() })
                } else {
                    BoardGridContent(
                        engine = e,
                        tick = currentTick,
                        frozen = isFrozen || phase !is GamePhase.Playing,
                        onMatchAttempt = ::onMatchAttempt,
                        onReshuffle = { e.reshuffle(); tick++ },
                    )
                }
            }
            Box(modifier = Modifier.width(SIDE_COLUMN_WIDTH), contentAlignment = Alignment.Center) {
                @Suppress("UNUSED_VARIABLE") val currentTick = tick // see left slot: same reason
                val c = clock
                when (val p = phase) {
                    is GamePhase.Playing -> if (c != null) {
                        HudPanelContent(
                            level = currentLevel,
                            levelCount = LevelLibrary.levelCount,
                            remainingTimeText = c.formatted(),
                            isLowTime = c.isLowTime,
                            score = cumulativeScore,
                            onRestart = { startLevel(currentLevel) },
                        )
                    }
                    is GamePhase.Cleared -> ResultPanelContent(
                        outcome = ResultOutcome.Cleared(p.elapsedSeconds, p.moves, p.score),
                        onPrimaryAction = { startLevel(currentLevel + 1) },
                    )
                    is GamePhase.AllClear -> ResultPanelContent(
                        outcome = ResultOutcome.AllClear(p.totalElapsedSeconds, p.totalScore),
                        onPrimaryAction = { phase = GamePhase.NotStarted },
                    )
                    is GamePhase.Failed -> ResultPanelContent(
                        outcome = ResultOutcome.Failed(p.pairsCleared, p.pairsTotal, p.score),
                        onPrimaryAction = { startLevel(currentLevel) },
                    )
                    is GamePhase.NotStarted -> Unit // nothing docked beside the start page
                }
            }
        }
    }
}

private val CELL_SIZE = 70.dp
private val CELL_GAP = 7.dp
private val BOARD_PADDING = 30.dp

/**
 * The tile grid plus the grab-carry-drop interaction (design-contract.md §2/§3): ray-point + pinch grabs
 * a tile, it follows the raw pointer while dragging, the nearest hovered occupied cell becomes the
 * candidate, and a connect-line preview lights up whenever [MatchEngine.canMatch] holds for
 * (origin, candidate) — recomputed on every pointer move, which is cheap at this board size. Releasing
 * resolves the attempt via [MatchEngine.tryMatch] (snapback is implicit: origin is never removed from
 * `engine` until a real match commits, so a failed release just clears the drag state and the tile
 * reappears where it always was).
 */
@Composable
private fun BoardGridContent(
    engine: MatchEngine,
    tick: Int,
    frozen: Boolean,
    onMatchAttempt: (matched: Boolean) -> Unit,
    onReshuffle: () -> Unit,
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    var dragOrigin by remember(engine) { mutableStateOf<Pt?>(null) }
    var pointerPx by remember(engine) { mutableStateOf(Offset.Zero) }
    // Same pattern but the connectivity rule rejects it — visually indistinguishable from a genuine bug
    // to a player (confirmed by repeated reports of "identical tiles won't connect" that turned out to be
    // correct 2-turn-limit rejections, not bugs). A brief, self-dismissing hint tells the player their aim
    // was fine but the board isn't open enough yet, instead of silently snapping back like a plain miss.
    var showBlockedHint by remember(engine) { mutableStateOf(false) }

    LaunchedEffect(showBlockedHint) {
        if (showBlockedHint) {
            delay(6000)
            showBlockedHint = false
        }
    }

    // The countdown can flip `frozen` to true asynchronously (clock expiry), independent of any gesture
    // event and without replacing `engine` — the up/down handlers that normally clear drag state never
    // run in that path, so a mid-drag freeze would otherwise leave the origin cell hidden and the carried
    // tile frozen mid-air forever on the result screen. Clear explicitly whenever a freeze lands.
    LaunchedEffect(frozen) {
        if (frozen) {
            dragOrigin = null
            pointerPx = Offset.Zero
        }
    }

    val cellPx = with(density) { CELL_SIZE.toPx() }
    val gapPx = with(density) { CELL_GAP.toPx() }
    val paddingPx = with(density) { BOARD_PADDING.toPx() }
    val stridePx = cellPx + gapPx

    fun pxToCell(x: Float, y: Float): Pt? {
        val localX = x - paddingPx
        val localY = y - paddingPx
        if (localX < 0f || localY < 0f) return null
        val col = (localX / stridePx).toInt()
        val row = (localY / stridePx).toInt()
        if (col !in 0 until engine.cols || row !in 0 until engine.rows) return null
        return Pt(col, row)
    }

    fun cellCenterPx(p: Pt): Offset = Offset(
        x = paddingPx + p.col * stridePx + cellPx / 2f,
        y = paddingPx + p.row * stridePx + cellPx / 2f,
    )

    // The board Box clips at its rounded corners, so a virtual border-ring cell (col/row outside the
    // grid) can never actually be drawn where it geometrically belongs — project it onto the nearest
    // visible edge cell instead. The line still bends where the real route bends, it just hugs the wall
    // for the part that's conceptually outside, instead of vanishing or being clipped mid-segment.
    fun cellCenterPxClamped(p: Pt): Offset =
        cellCenterPx(Pt(p.col.coerceIn(0, engine.cols - 1), p.row.coerceIn(0, engine.rows - 1)))

    // The drop target is "whichever cell the carried tile visually overlaps the most", not "whichever
    // cell contains one exact point" — pxToCell's point test made the release brittle right at a cell
    // boundary (a couple of accumulated-position pixels either way flips the whole verdict); comparing
    // areas against the tile's own rendered rect (same CARRIED_TILE_SCALE the overlay actually draws at)
    // degrades gracefully instead, matching how a real drag-and-drop drop zone is judged.
    fun overlapCell(carriedCenterPx: Offset): Pt? {
        val liftedSizePx = cellPx * CARRIED_TILE_SCALE
        val half = liftedSizePx / 2f
        val left = carriedCenterPx.x - half
        val top = carriedCenterPx.y - half
        val right = carriedCenterPx.x + half
        val bottom = carriedCenterPx.y + half
        var bestCell: Pt? = null
        var bestArea = 0f
        for (row in 0 until engine.rows) {
            for (col in 0 until engine.cols) {
                val c = cellCenterPx(Pt(col, row))
                val overlapW = (minOf(right, c.x + cellPx / 2f) - maxOf(left, c.x - cellPx / 2f)).coerceAtLeast(0f)
                val overlapH = (minOf(bottom, c.y + cellPx / 2f) - maxOf(top, c.y - cellPx / 2f)).coerceAtLeast(0f)
                val area = overlapW * overlapH
                if (area > bestArea) {
                    bestArea = area
                    bestCell = Pt(col, row)
                }
            }
        }
        return bestCell
    }

    val origin = dragOrigin
    val candidate = origin?.let { o -> overlapCell(pointerPx)?.takeIf { it != o && engine.tileAt(it) != null } }
    // engine.canMatch(a, b) is (a != b) && tileAt(a) == tileAt(b) && canConnect(a, b) — candidate is
    // already known distinct and occupied, so only the pattern check remains before finding the real
    // route (findPath is canConnect's own implementation, so this does no extra connectivity work).
    val matchPath: List<Pt>? = if (origin != null && candidate != null && engine.tileAt(origin) == engine.tileAt(candidate)) {
        engine.findPath(origin, candidate)
    } else {
        null
    }
    val previewMatches = matchPath != null
    val isStuck = !frozen && !engine.hasAnyValidMove()

    val boardWidth = CELL_SIZE * engine.cols + CELL_GAP * (engine.cols - 1) + BOARD_PADDING * 2
    val boardHeight = CELL_SIZE * engine.rows + CELL_GAP * (engine.rows - 1) + BOARD_PADDING * 2

    Box(
        modifier = Modifier
            .size(width = boardWidth, height = boardHeight)
            .spacePanel(26.dp)
            .then(
                if (frozen) {
                    Modifier
                } else {
                    // Deliberately NOT detectSpatialPointerEvent + raw info.x/info.y for tracking-during-drag or
                    // for the release target: StockQuote's DetailScreen.kt (this workspace, dated 2026-08-11,
                    // measured from real ViewRootImpl input logs) found that on-device gaze+pinch drags fire a 2D
                    // ACTION_MOVE almost exactly once per gesture, because the gaze point barely moves while the
                    // hand does the moving — the hand's actual displacement only exists in the 3D drag-delta
                    // fields. Trusting x/y as "where the pointer is now" mid-drag or at release is exactly what
                    // produced the corner-release-lands-on-the-wrong-column bug (verified on-device: grab was
                    // accurate, the accumulated release position was not). detectSpatialDragGesture's per-event
                    // dragAmount is a relative delta in the same view-local pixel space as x/y, proven reliable
                    // by SpaceCube's V2ControlSurface.kt and StockQuote's ChartPan.kt in this same workspace — so
                    // origin is read once (a discrete grab point, which IS accurate) and every cell after that is
                    // reached by summing deltas onto that known-good starting position, never by re-reading an
                    // absolute coordinate.
                    Modifier.pointerInput(engine) {
                        detectSpatialDragGesture(
                            context = context,
                            onDragStart = { offset, _ ->
                                val cell = pxToCell(offset.x, offset.y)
                                Log.e(TAG, "dragStart offset=(${offset.x},${offset.y}) -> cell=$cell tile=${cell?.let { engine.tileAt(it) }}")
                                if (cell != null && engine.tileAt(cell) != null) {
                                    dragOrigin = cell
                                    pointerPx = cellCenterPx(cell)
                                }
                            },
                            onDragEnd = { _ ->
                                val o = dragOrigin
                                if (o != null) {
                                    val target = overlapCell(pointerPx)
                                    val matched = target != null && engine.tryMatch(o, target)
                                    if (!matched && target != null && target != o && engine.tileAt(o) == engine.tileAt(target)) {
                                        showBlockedHint = true
                                    }
                                    Log.e(TAG, "dragEnd accumulated=($pointerPx) origin=$o -> target=$target matched=$matched")
                                    dragOrigin = null
                                    onMatchAttempt(matched)
                                }
                            },
                            onDragCancel = { _ -> dragOrigin = null },
                        ) { value ->
                            if (dragOrigin != null) {
                                pointerPx = Offset(pointerPx.x + value.dragAmount.x, pointerPx.y + value.dragAmount.y)
                            }
                        }
                    }
                },
            ),
    ) {
        Column(
            // The box's own size includes BOARD_PADDING on every side (see boardWidth/boardHeight above)
            // so this padding must actually consume that space — otherwise Compose stretches every cell
            // to fill it, and pxToCell/cellCenterPx (which assume exactly CELL_SIZE-sized cells starting
            // at a BOARD_PADDING inset) silently drift from the real rendered geometry, worst at the far
            // corners.
            modifier = Modifier.fillMaxSize().padding(BOARD_PADDING),
            verticalArrangement = Arrangement.spacedBy(CELL_GAP),
        ) {
            for (row in 0 until engine.rows) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
                ) {
                    for (col in 0 until engine.cols) {
                        val pt = Pt(col, row)
                        TileCell(
                            tile = engine.tileAt(pt),
                            hiddenForDrag = pt == origin,
                            isCandidate = pt == candidate,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }

        if (matchPath != null) {
            val pixelPoints = matchPath.map { cellCenterPxClamped(it) }
            val waypoints = pixelPoints.filterIndexed { index, point -> index == 0 || point != pixelPoints[index - 1] }
            ConnectLineOverlay(modifier = Modifier.fillMaxSize(), waypoints = waypoints)
        }
        if (origin != null) {
            val originPattern = engine.tileAt(origin)
            if (originPattern != null) {
                CarriedTileOverlay(pattern = originPattern, pointerPx = pointerPx, cellSizePx = cellPx, density = density)
            }
        }
        if (isStuck) {
            ReshuffleButton(onClick = onReshuffle, modifier = Modifier.align(Alignment.BottomEnd))
        }
        if (showBlockedHint) {
            BlockedHintBanner(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun TileCell(tile: TilePattern?, hiddenForDrag: Boolean, isCandidate: Boolean, modifier: Modifier) {
    val ringColor = if (isCandidate) PicoTheme.colorScheme.labelPrimaryLight else null
    val slotFill = PicoTheme.colorScheme.fillTertiary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(
                // A fraction of the slot's OWN alpha, not a hardcoded absolute value — fillTertiary is
                // already a low-alpha glass tint in the dark theme (SpaceTheme.kt), so a fixed 0.15f here
                // would have made empty/hidden slots render MORE opaque than occupied ones.
                if (tile != null && !hiddenForDrag) slotFill else slotFill.copy(alpha = slotFill.alpha * 0.35f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (tile != null && !hiddenForDrag) {
            TileShapeIcon(
                shape = tile.shape,
                color = tile.color.toFixedColor(),
                modifier = Modifier.fillMaxSize(0.58f),
            )
        }
        if (ringColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(11.dp))
                    .background(ringColor.copy(alpha = 0.16f)),
            )
        }
    }
}

@Composable
private fun ReshuffleButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = PicoTheme.colorScheme.fillLight),
        modifier = modifier
            .padding(14.dp)
            .spatialHoverEffect(SpatialHoverStyle.Highlight)
            .controllerHapticFeedback(),
    ) {
        Text(text = "↻ 重新排列", style = PicoTheme.typography.labelMedium)
    }
}
