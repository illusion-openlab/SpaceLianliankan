package tech.illusion.spacelianliankan.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchEngineTest {

    @Test
    fun `board has exactly 24 patterns each appearing twice`() {
        val engine = MatchEngine()
        assertEquals(48, engine.remainingCount())

        val counts = HashMap<TilePattern, Int>()
        for (row in 0 until engine.rows) {
            for (col in 0 until engine.cols) {
                val tile = engine.tileAt(Pt(col, row))
                assertTrue("every cell must be occupied on a fresh board", tile != null)
                counts[tile!!] = (counts[tile] ?: 0) + 1
            }
        }
        assertEquals(24, counts.size)
        assertTrue(counts.values.all { it == 2 })
    }

    @Test
    fun `a smaller level grid still fills with exactly-twice patterns from a subset`() {
        // LevelLibrary's level 1 is 4x6 (12 pairs) — fewer than the full 24-pattern pool.
        val engine = MatchEngine(cols = 4, rows = 6)
        assertEquals(24, engine.remainingCount())

        val counts = HashMap<TilePattern, Int>()
        for (row in 0 until engine.rows) {
            for (col in 0 until engine.cols) {
                val tile = engine.tileAt(Pt(col, row))
                assertTrue("every cell must be occupied on a fresh board", tile != null)
                counts[tile!!] = (counts[tile] ?: 0) + 1
            }
        }
        assertEquals(12, counts.size)
        assertTrue(counts.values.all { it == 2 })
    }

    /** Builds an engine from an explicit hand-drawn layout instead of the random 24x2 deal, so
     * connectivity tests aren't at the mercy of the random deal. `null` = empty cell. Rows are given
     * top-to-bottom, matching [Pt] (row 0 = top). */
    private fun engineWithLayout(vararg rows: List<TilePattern?>): MatchEngine {
        val tiles = HashMap<Pt, TilePattern>()
        rows.forEachIndexed { r, row ->
            row.forEachIndexed { c, pattern ->
                if (pattern != null) tiles[Pt(c, r)] = pattern
            }
        }
        return MatchEngine.withLayout(cols = rows[0].size, rows = rows.size, tiles = tiles)
    }

    private val a = TilePattern(TileShape.CIRCLE, TileColor.CORAL)
    private val b = TilePattern(TileShape.STAR, TileColor.JADE)

    @Test
    fun `zero-turn straight line connects when the row between is clear`() {
        // row: A . . B
        val engine = engineWithLayout(listOf(a, null, null, a))
        assertTrue(engine.canConnect(Pt(0, 0), Pt(3, 0)))
    }

    @Test
    fun `an occupied cell between blocks the direct route but a route around the border still connects`() {
        // row: A other A -- the middle cell holds a *different* tile, so the 0-turn path is blocked, but
        // the border ring one cell above the grid is always open: up, across, down connects them in 2
        // turns. This is the same property the dedicated border-ring test below checks; it's asserted here
        // too because it's easy to wrongly assume a single blocker between same-row tiles means "stuck" —
        // on a small board the wraparound rule usually finds another way.
        val engine = engineWithLayout(listOf(a, b, a))
        assertTrue(engine.canConnect(Pt(0, 0), Pt(2, 0)))
    }

    @Test
    fun `one-turn L-shape connects around a corner`() {
        // row0: A . .
        // row1: . . A
        val engine = engineWithLayout(
            listOf(a, null, null),
            listOf(null, null, a),
        )
        assertTrue(engine.canConnect(Pt(0, 0), Pt(2, 1)))
    }

    @Test
    fun `two-turn path connects when a one-turn path does not exist`() {
        // row0: A x .
        // row1: . x .
        // row2: . x A
        // the middle column is fully blocked and going straight down column 0 dead-ends into it, so the
        // path has to dip into the border below the grid, cross under column 1, and come back up column 2:
        // down/down/down(into border row 3), turn right, right, right, turn up into (2,2) — 2 turns.
        val engine = engineWithLayout(
            listOf(a, b, null),
            listOf(null, b, null),
            listOf(null, b, a),
        )
        assertTrue(engine.canConnect(Pt(0, 0), Pt(2, 2)))
    }

    @Test
    fun `a tile fully boxed in by occupied neighbors cannot connect anywhere`() {
        // 3x3, A dead center with an occupied neighbor on all 4 sides. Every cell that touches the board
        // edge can always take a first step into the border ring (the ring surrounds the whole grid), but
        // a fully-interior cell with no empty neighbor has no legal first step at all.
        // row0: . b .
        // row1: b A b
        // row2: . b .
        val engine = engineWithLayout(
            listOf(null, b, null),
            listOf(b, a, b),
            listOf(null, b, null),
        )
        assertFalse(engine.canConnect(Pt(1, 1), Pt(2, 2)))
    }

    @Test
    fun `path needing three turns is rejected even though the cells are reachable`() {
        // Opposite corners of a fully-packed 3x3, everything but the two A's is a blocker:
        // row0: A b b
        // row1: b b b
        // row2: b b A
        // (0,0)'s only legal first steps are into the border (UP or LEFT); (2,2) can only be *entered*
        // from (2,3)-moving-UP or (3,2)-moving-LEFT, since its other two neighbors are occupied. Tracing
        // either border route around the frame (left-then-down-then-right, or up-then-right-then-down)
        // arrives next to the target moving parallel to the edge, not pointed at it — reaching it needs a
        // third turn to pivot into the target cell, one more than this engine allows.
        val engine = engineWithLayout(
            listOf(a, b, b),
            listOf(b, b, b),
            listOf(b, b, a),
        )
        assertFalse(engine.canConnect(Pt(0, 0), Pt(2, 2)))
    }

    @Test
    fun `border ring lets a path leave and re-enter the grid`() {
        // Two tiles at opposite ends of the bottom row, with every in-grid route blocked (the row above is
        // a solid wall, so "up and over" isn't available) — but the border ring below the grid is always
        // open: down into the border, across, and back up connects them in 2 turns.
        val blockerRow = List(4) { b }
        val engine = engineWithLayout(
            blockerRow,
            listOf(a, b, b, a),
        )
        assertTrue(engine.canConnect(Pt(0, 1), Pt(3, 1)))
    }

    @Test
    fun `canMatch is a pure query and does not remove tiles`() {
        val engine = engineWithLayout(listOf(a, null, a))
        assertTrue(engine.canMatch(Pt(0, 0), Pt(2, 0)))
        assertEquals(2, engine.remainingCount()) // unchanged (2 occupied cells in [a, null, a]) — canMatch must not mutate
        assertFalse(engine.canMatch(Pt(0, 0), Pt(0, 0))) // same cell is never a match
    }

    @Test
    fun `tryMatch removes both tiles only when pattern matches and path is clear`() {
        val engine = engineWithLayout(listOf(a, null, a))
        assertTrue(engine.tryMatch(Pt(0, 0), Pt(2, 0)))
        assertNull(engine.tileAt(Pt(0, 0)))
        assertNull(engine.tileAt(Pt(2, 0)))
        assertEquals(0, engine.remainingCount())
    }

    @Test
    fun `tryMatch fails and leaves the board untouched on pattern mismatch`() {
        val engine = engineWithLayout(listOf(a, null, b))
        assertFalse(engine.tryMatch(Pt(0, 0), Pt(2, 0)))
        assertEquals(2, engine.remainingCount())
    }

    @Test
    fun `tryMatch fails when the same pattern exists but no path connects them`() {
        // Reuses the verified-unreachable opposite-corners layout from the three-turns test above.
        val engine = engineWithLayout(
            listOf(a, b, b),
            listOf(b, b, b),
            listOf(b, b, a),
        )
        assertFalse(engine.tryMatch(Pt(0, 0), Pt(2, 2)))
        assertEquals(9, engine.remainingCount())
    }

    @Test
    fun `hasAnyValidMove is false on a fully blocked board`() {
        // Same opposite-corners geometry, but every filler cell gets its *own distinct* pattern instead of
        // reusing `b` — hasAnyValidMove scans every same-pattern pair on the board, and adjacent same-
        // pattern fillers would trivially connect to each other (0 turns, nothing between them), which
        // would make this pass for the wrong reason. With unique fillers, the two A's are the only pair
        // that exists at all, and that pair needs three turns.
        val fillers = TileShape.entries.drop(1).flatMap { shape -> TileColor.entries.map { color -> TilePattern(shape, color) } }
        val engine = engineWithLayout(
            listOf(a, fillers[0], fillers[1]),
            listOf(fillers[2], fillers[3], fillers[4]),
            listOf(fillers[5], fillers[6], a),
        )
        assertFalse(engine.hasAnyValidMove())
    }

    @Test
    fun `hasAnyValidMove is true when at least one pair connects`() {
        val engine = engineWithLayout(listOf(a, null, a, b, null, b))
        assertTrue(engine.hasAnyValidMove())
    }

    /** A path's turn count is exactly its direction-change count — verifying "consecutive orthogonal
     * steps, <=2 direction changes" on the reconstructed route is a structural check on [findPath] that
     * doesn't depend on which of several equally-legal routes the BFS happened to return. */
    private fun assertIsLegalRoute(path: List<Pt>, from: Pt, to: Pt) {
        assertEquals(from, path.first())
        assertEquals(to, path.last())
        val directions = path.zipWithNext { p, q ->
            val dc = q.col - p.col
            val dr = q.row - p.row
            assertTrue("steps must be single orthogonal moves, got $p -> $q", (dc == 0) xor (dr == 0) && kotlin.math.abs(dc + dr) == 1)
            dc to dr
        }
        val turns = directions.zipWithNext().count { (a, b) -> a != b }
        assertTrue("route needs at most 2 turns, had $turns: $path", turns <= 2)
    }

    @Test
    fun `findPath returns null exactly when canConnect is false`() {
        val engine = engineWithLayout(
            listOf(a, b, b),
            listOf(b, b, b),
            listOf(b, b, a),
        )
        assertFalse(engine.canConnect(Pt(0, 0), Pt(2, 2)))
        assertNull(engine.findPath(Pt(0, 0), Pt(2, 2)))
    }

    @Test
    fun `findPath reconstructs a legal zero-turn route`() {
        val engine = engineWithLayout(listOf(a, null, null, a))
        val path = engine.findPath(Pt(0, 0), Pt(3, 0))
        assertTrue(path != null)
        assertIsLegalRoute(path!!, Pt(0, 0), Pt(3, 0))
    }

    @Test
    fun `findPath reconstructs a legal border-ring route`() {
        val blockerRow = List(4) { b }
        val engine = engineWithLayout(
            blockerRow,
            listOf(a, b, b, a),
        )
        val path = engine.findPath(Pt(0, 1), Pt(3, 1))
        assertTrue(path != null)
        assertIsLegalRoute(path!!, Pt(0, 1), Pt(3, 1))
        // the whole point of this layout is that the route must actually leave the grid
        assertTrue("route should dip into the border ring below the grid", path.any { it.row >= engine.rows })
    }

    @Test
    fun `findPath reconstructs a legal two-turn route`() {
        val engine = engineWithLayout(
            listOf(a, b, null),
            listOf(null, b, null),
            listOf(null, b, a),
        )
        val path = engine.findPath(Pt(0, 0), Pt(2, 2))
        assertTrue(path != null)
        assertIsLegalRoute(path!!, Pt(0, 0), Pt(2, 2))
    }

    @Test
    fun `a freshly dealt board always has at least one valid move`() {
        // Empirically, an unguarded random deal on a fully-packed board is stuck (zero valid moves) about
        // 3.5-4.4% of the time depending on grid size — generateBoard() re-rolls until solvable, bounded.
        // 500 iterations per size makes a regression here overwhelmingly likely to fail if that guard breaks.
        for ((cols, rows) in listOf(4 to 6, 6 to 6, 8 to 6)) {
            repeat(500) {
                val engine = MatchEngine(cols = cols, rows = rows)
                assertTrue("fresh ${cols}x$rows deal must have a valid move", engine.hasAnyValidMove())
            }
        }
    }

    @Test
    fun `reshuffle always leaves a valid move`() {
        val engine = MatchEngine()
        repeat(200) {
            engine.reshuffle()
            assertTrue(engine.hasAnyValidMove())
        }
    }

    @Test
    fun `reshuffle preserves the occupied set and the pattern multiset`() {
        val engine = MatchEngine()
        val before = (0 until engine.rows).flatMap { row -> (0 until engine.cols).map { col -> Pt(col, row) } }
            .associateWith { engine.tileAt(it) }

        engine.reshuffle()

        val occupiedBefore = before.filterValues { it != null }.keys
        val occupiedAfter = (0 until engine.rows).flatMap { row -> (0 until engine.cols).map { col -> Pt(col, row) } }
            .filter { engine.tileAt(it) != null }
            .toSet()
        assertEquals(occupiedBefore, occupiedAfter)

        val multisetBefore = before.values.filterNotNull().groupingBy { it }.eachCount()
        val multisetAfter = occupiedAfter.map { engine.tileAt(it)!! }.groupingBy { it }.eachCount()
        assertEquals(multisetBefore, multisetAfter)
    }
}
