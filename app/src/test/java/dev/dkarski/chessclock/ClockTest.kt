package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Test

class ClockTest {
    // behavior: clock.start
    @Test fun start() {
        val c = Clock().press(1, 100)
        assertEquals(0, c.side)
        assertEquals(299500L, c.remaining(0, 600))
        assertEquals(300000L, c.remaining(1, 600))
        assertEquals(299500L, c.press(0, 600).remaining(0, 800))
    }

    // behavior: clock.fischer
    @Test fun increment() {
        val c = Clock(3, 2).press(0, 100)
        assertEquals(listOf(182000L, 182000L), c.times)
        repeat(5000) { c.remaining(1, 100L + it) }
        assertEquals(listOf(182000L, 179000L), c.press(1, 5100).times)
    }

    // behavior: clock.pause
    @Test fun interruption() {
        val paused = Clock(3, 2).press(0, 10).pause(110)
        assertEquals(181900L, paused.remaining(1, 900))
        val resumed = paused.resume(1000)
        assertEquals(1, resumed.side)
        assertEquals(181899L, resumed.remaining(1, 1001))
    }
}
