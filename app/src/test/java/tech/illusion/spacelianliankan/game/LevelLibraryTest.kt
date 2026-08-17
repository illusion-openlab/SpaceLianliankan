package tech.illusion.spacelianliankan.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelLibraryTest {

    @Test
    fun `every level fits the 48-cell pattern budget`() {
        for (config in LevelLibrary.levels) {
            assertTrue(
                "level ${config.level} has ${config.cols * config.rows} cells, over the 48-cell budget",
                config.cols * config.rows <= 48,
            )
        }
    }

    @Test
    fun `there are exactly 5 levels numbered 1 through 5 in order`() {
        assertEquals(5, LevelLibrary.levelCount)
        LevelLibrary.levels.forEachIndexed { index, config ->
            assertEquals(index + 1, config.level)
        }
    }

    @Test
    fun `forLevel returns the matching config`() {
        val level3 = LevelLibrary.forLevel(3)
        assertEquals(3, level3.level)
        assertEquals(8, level3.cols)
        assertEquals(6, level3.rows)
        assertEquals(150, level3.timeLimitSeconds)
    }

    @Test
    fun `isLastLevel is true only at level 5`() {
        assertFalse(LevelLibrary.isLastLevel(4))
        assertTrue(LevelLibrary.isLastLevel(5))
    }
}
