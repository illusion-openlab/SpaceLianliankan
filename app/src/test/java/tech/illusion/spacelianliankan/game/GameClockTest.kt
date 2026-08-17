package tech.illusion.spacelianliankan.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameClockTest {

    @Test
    fun `starts at the full time limit and formats as MM colon SS`() {
        val clock = GameClock(90)
        assertEquals(90, clock.remainingSeconds)
        assertEquals("01:30", clock.formatted())
        assertFalse(clock.isExpired)
    }

    @Test
    fun `tick counts down by one second and stops at zero`() {
        val clock = GameClock(2)
        clock.tick()
        assertEquals(1, clock.remainingSeconds)
        clock.tick()
        assertEquals(0, clock.remainingSeconds)
        assertTrue(clock.isExpired)
        clock.tick() // ticking past zero must not go negative
        assertEquals(0, clock.remainingSeconds)
    }

    @Test
    fun `isLowTime is true at 10 seconds and below, false above`() {
        val clock = GameClock(11)
        assertFalse(clock.isLowTime)
        clock.tick()
        assertTrue(clock.isLowTime) // now at 10
    }

    @Test
    fun `reset restores the original time limit after ticking`() {
        val clock = GameClock(90)
        repeat(5) { clock.tick() }
        assertEquals(85, clock.remainingSeconds)
        clock.reset()
        assertEquals(90, clock.remainingSeconds)
    }
}
