package tech.illusion.spacelianliankan.game

/** One level's board size and time limit. design-contract.md caps every level at 48 cells — beyond that,
 * [MatchEngine]'s pattern pool (24 shape/color combinations) can't supply enough distinct pairs. */
data class LevelConfig(val level: Int, val cols: Int, val rows: Int, val timeLimitSeconds: Int) {
    init {
        require(cols * rows <= 48) {
            "level $level grid (${cols}x$rows = ${cols * rows} cells) exceeds the 48-cell pattern budget"
        }
        require((cols * rows) % 2 == 0) {
            "level $level grid (${cols}x$rows) must have an even cell count to pair up"
        }
    }
}

/** The 5-level table from the product spec (ch.3): only grid size and time limit vary, no new mechanics. */
object LevelLibrary {

    val levels: List<LevelConfig> = listOf(
        LevelConfig(level = 1, cols = 4, rows = 6, timeLimitSeconds = 90),
        LevelConfig(level = 2, cols = 6, rows = 6, timeLimitSeconds = 120),
        LevelConfig(level = 3, cols = 8, rows = 6, timeLimitSeconds = 150),
        LevelConfig(level = 4, cols = 8, rows = 6, timeLimitSeconds = 110),
        LevelConfig(level = 5, cols = 8, rows = 6, timeLimitSeconds = 90),
    )

    val levelCount: Int get() = levels.size

    fun forLevel(level: Int): LevelConfig =
        levels.getOrNull(level - 1) ?: error("no config for level $level (valid range 1..$levelCount)")

    fun isLastLevel(level: Int): Boolean = level >= levelCount
}
