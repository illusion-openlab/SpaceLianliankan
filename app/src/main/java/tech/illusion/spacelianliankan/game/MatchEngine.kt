package tech.illusion.spacelianliankan.game

/** Grid coordinate, (0,0) is top-left. Not a pixel/dp position — [BoardRenderer] maps this to space. */
data class Pt(val col: Int, val row: Int)

enum class TileShape { CIRCLE, TRIANGLE, SQUARE, DIAMOND, STAR, HEXAGON }

/** Fixed game-content hues (design-contract.md, element table): locked via `.withVibrant(Vibrant.None)`
 * at render time, not PicoTheme semantic roles. */
enum class TileColor { CORAL, MARIGOLD, JADE, CORNFLOWER }

data class TilePattern(val shape: TileShape, val color: TileColor)

private enum class Dir { UP, DOWN, LEFT, RIGHT }

private fun Pt.step(d: Dir): Pt = when (d) {
    Dir.UP -> copy(row = row - 1)
    Dir.DOWN -> copy(row = row + 1)
    Dir.LEFT -> copy(col = col - 1)
    Dir.RIGHT -> copy(col = col + 1)
}

private fun perpendicular(d: Dir): List<Dir> = when (d) {
    Dir.UP, Dir.DOWN -> listOf(Dir.LEFT, Dir.RIGHT)
    Dir.LEFT, Dir.RIGHT -> listOf(Dir.UP, Dir.DOWN)
}

/**
 * Pure Kotlin match-3-style board for SpaceLianliankan — no SDK dependency, safe to unit test on the host.
 *
 * Connectivity follows design-contract.md §2: a virtual empty ring one cell wide surrounds the grid (so a
 * path may leave the board and re-enter it), and a path may bend at most twice (three straight segments).
 */
class MatchEngine private constructor(val cols: Int, val rows: Int, seedTiles: Map<Pt, TilePattern>?) {

    constructor(cols: Int = 8, rows: Int = 6) : this(cols, rows, null)

    private val tiles = HashMap<Pt, TilePattern>()

    init {
        if (seedTiles != null) tiles.putAll(seedTiles) else generateBoard()
    }

    companion object {
        private const val MAX_DEAL_ATTEMPTS = 200
        private const val MAX_RESHUFFLE_ATTEMPTS = 200

        /** Test-only seam: build an engine from an explicit hand-drawn layout instead of the random 24x2
         * deal, so connectivity geometry can be exercised on small boards without fighting [generateBoard]'s
         * "exactly 24 patterns x2" invariant, which only holds at the real 8x6 size. */
        internal fun withLayout(cols: Int, rows: Int, tiles: Map<Pt, TilePattern>): MatchEngine =
            MatchEngine(cols, rows, tiles)
    }

    private fun generateBoard() {
        // LevelLibrary levels range from 4x6 (12 pairs) to 8x6 (24 pairs) — fewer cells than the full
        // 24-pattern pool means picking a random subset, not always "all 24".
        val allPatterns = TileShape.entries.flatMap { shape -> TileColor.entries.map { color -> TilePattern(shape, color) } }
        val cellCount = cols * rows
        check(cellCount % 2 == 0) { "cell count must be even to pair up (${cols}x$rows = $cellCount)" }
        val pairsNeeded = cellCount / 2
        check(pairsNeeded <= allPatterns.size) {
            "$cellCount cells need $pairsNeeded distinct patterns, but only ${allPatterns.size} exist"
        }
        val chosenPatterns = allPatterns.shuffled().take(pairsNeeded)

        // A fully-packed deal has no empty interior cells to route through, so a random arrangement is
        // measurably likely (~4% empirically) to leave zero connectable pairs on the very first render.
        // Re-roll the layout (not just re-checking) until at least one pair connects, bounded so an
        // unlucky pattern pool can never spin forever.
        var attempt = 0
        do {
            val shuffled = (chosenPatterns + chosenPatterns).shuffled()
            var i = 0
            for (row in 0 until rows) {
                for (col in 0 until cols) {
                    tiles[Pt(col, row)] = shuffled[i++]
                }
            }
            attempt++
        } while (!hasAnyValidMove() && attempt < MAX_DEAL_ATTEMPTS)
    }

    fun tileAt(p: Pt): TilePattern? = tiles[p]

    fun remainingCount(): Int = tiles.size

    fun isCleared(): Boolean = tiles.isEmpty()

    /** True if `p` can be stepped onto while tracing a path toward `target` — empty cells, the border ring
     * one cell beyond the grid on every side, or `target` itself (the path's destination, still occupied). */
    private fun isPassable(p: Pt, target: Pt): Boolean {
        if (p.col < -1 || p.col > cols || p.row < -1 || p.row > rows) return false
        if (p == target) return true
        if (p.col !in 0 until cols || p.row !in 0 until rows) return true // border ring
        return !tiles.containsKey(p)
    }

    /** Is there a path from [a] to [b] of at most 3 straight segments (2 turns), through empty cells /
     * the virtual border ring, ending at [b]? Both cells are assumed occupied and distinct by callers that
     * care about game semantics ([tryMatch], [hasAnyValidMove]); this function only checks geometry. */
    fun canConnect(a: Pt, b: Pt): Boolean = findPath(a, b) != null

    private data class PathState(val pos: Pt, val dir: Dir, val turns: Int)

    /** Same legality rules as [canConnect], but reconstructs the actual cells visited (including any
     * virtual border-ring cells outside the grid) instead of a plain yes/no — the connect-line preview
     * renders the real route instead of a fixed shape that ignores whatever is actually in the way.
     * Returns null when no legal route exists. The returned list includes both [a] and [b]. */
    fun findPath(a: Pt, b: Pt): List<Pt>? {
        if (a == b) return null

        // State = (position reached, direction of the segment that reached it, turns used so far).
        // turns increases only when the direction changes, and only by 1 per turn, so a state space keyed
        // by (position, direction, turns) never needs to be revisited once seen — no priority ordering needed.
        // Mapping each state to its predecessor (null for a first step out of `a`) doubles as the visited
        // set and lets the winning state be walked back into a concrete cell-by-cell route.
        val cameFrom = HashMap<PathState, PathState?>()
        val queue = ArrayDeque<PathState>()

        for (d in Dir.entries) {
            val next = a.step(d)
            if (isPassable(next, b)) {
                val state = PathState(next, d, 0)
                if (!cameFrom.containsKey(state)) {
                    cameFrom[state] = null
                    queue.add(state)
                }
            }
        }

        var goal: PathState? = null
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current.pos == b) {
                goal = current
                break
            }

            // continue straight — same segment, no new turn
            val straight = current.pos.step(current.dir)
            if (isPassable(straight, b)) {
                val next = PathState(straight, current.dir, current.turns)
                if (!cameFrom.containsKey(next)) {
                    cameFrom[next] = current
                    queue.add(next)
                }
            }

            // bend into a perpendicular direction — costs one of the two allowed turns
            if (current.turns < 2) {
                for (d2 in perpendicular(current.dir)) {
                    val bent = current.pos.step(d2)
                    if (isPassable(bent, b)) {
                        val next = PathState(bent, d2, current.turns + 1)
                        if (!cameFrom.containsKey(next)) {
                            cameFrom[next] = current
                            queue.add(next)
                        }
                    }
                }
            }
        }

        val terminal = goal ?: return null
        val cells = ArrayDeque<Pt>()
        var cursor: PathState? = terminal
        while (cursor != null) {
            cells.addFirst(cursor.pos)
            cursor = cameFrom[cursor]
        }
        cells.addFirst(a)
        return cells
    }

    /** Pure query, no mutation — same pattern and a legal connection, used both by [tryMatch] and by the
     * drag UI's live connect-line preview (design-contract.md: recomputed on every candidate change). */
    fun canMatch(a: Pt, b: Pt): Boolean {
        if (a == b) return false
        val ta = tiles[a] ?: return false
        val tb = tiles[b] ?: return false
        return ta == tb && canConnect(a, b)
    }

    /** Attempts to remove the pair at [a]/[b]. Returns true and clears both cells only if they hold the
     * same pattern and a legal connection exists; otherwise leaves the board untouched. */
    fun tryMatch(a: Pt, b: Pt): Boolean {
        if (!canMatch(a, b)) return false
        tiles.remove(a)
        tiles.remove(b)
        return true
    }

    /** design-contract.md §5: stuck detection is required, not optional — a solvable deal at generation
     * time does not guarantee an immediately-clearable pair exists after every removal. */
    fun hasAnyValidMove(): Boolean {
        val byPattern = HashMap<TilePattern, MutableList<Pt>>()
        for ((p, pattern) in tiles) byPattern.getOrPut(pattern) { mutableListOf() }.add(p)
        for (cells in byPattern.values) {
            for (i in cells.indices) {
                for (j in i + 1 until cells.size) {
                    if (canConnect(cells[i], cells[j])) return true
                }
            }
        }
        return false
    }

    /** Reshuffles the patterns among the currently-occupied cells only; cleared slots stay cleared.
     * Player-triggered only (design-contract.md §5: no auto-reshuffle). Re-rolls (bounded) until the
     * result itself has a valid move — a single unverified shuffle was empirically found to still be
     * stuck ~3-5% of the time, which would leave the "reshuffle" button dead on the very tap meant to
     * fix it. */
    fun reshuffle() {
        val positions = tiles.keys.toList()
        val originalPatterns = tiles.values.toList()
        var attempt = 0
        do {
            val shuffledPatterns = originalPatterns.shuffled()
            positions.forEachIndexed { index, p -> tiles[p] = shuffledPatterns[index] }
            attempt++
        } while (!hasAnyValidMove() && attempt < MAX_RESHUFFLE_ATTEMPTS)
    }
}
