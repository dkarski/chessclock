package dev.dkarski.chessclock

import dev.dkarski.chessclock.ui.displayTime
import dev.dkarski.chessclock.ui.inEdgeStrip
import dev.dkarski.chessclock.ui.isContact
import org.junit.Assert.*
import org.junit.Test

class BoardTest {
    // behavior: board.play
    @Test fun play() {
        val paused = Match().down(0, 0).down(1, 2000).clock.pause(3000)
        assertEquals(0, paused.resume(4000).side)
        assertEquals(listOf(299000L, 298000L), paused.times)
    }

    // behavior: board.time
    @Test fun rounding() {
        assertEquals("0:01", displayTime(50))
        assertEquals("0:00", displayTime(0))
        assertEquals("3:01", displayTime(180001))
        val end = Match(Clock(3, 2)).down(1, 0).clock.at(182000)
        assertEquals(0, end.side)
        assertEquals("3:02", displayTime(Clock(end.minutes, end.bonus).times.first()))
    }

    // behavior: board.input
    @Test fun onlyDown() {
        assertTrue(isContact(false, true))
        assertFalse(isContact(true, true))
        assertFalse(isContact(true, false))
        assertFalse(isContact(false, false))
    }

    // behavior: board.fullscreen
    @Test fun edgeSwipeIsNotAMove() {
        assertTrue(inEdgeStrip(390f, 400f, 24f))
        assertFalse(inEdgeStrip(370f, 400f, 24f))
        // Without full screen no strip is reserved.
        assertFalse(inEdgeStrip(399f, 400f, 0f))
    }
}
