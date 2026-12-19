package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Test

class InterruptionTest {
    private val game = Match(Clock(3, 2)).down(1, 100).down(0, 5100)

    // behavior: board.interrupt
    @Test fun noAutomaticRestart() {
        val paused = game.interrupt(5150)
        assertEquals(Phase.Paused, paused.clock.phase)
        assertEquals(1, paused.clock.side)
        assertEquals(179000L, paused.clock.times[0])
        assertEquals(181950L, paused.clock.remaining(1, 300000))
        assertEquals(paused, paused.interrupt(300000))
        assertEquals(181949L, paused.clock.resume(300000).remaining(1, 300001))
        assertEquals(Phase.End, game.interrupt(187100).clock.phase)
    }

    // behavior: board.reset
    @Test fun resetRestoresPreset() {
        val paused = game.interrupt(5150)
        assertEquals(Match(Clock(3, 2)), paused.resetConfirmed())
        assertEquals(Phase.Paused, paused.clock.phase)
    }
}
