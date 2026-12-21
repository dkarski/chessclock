package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Test

class ContactTest {
    private val game = Match(Clock(3, 2)).down(1, 0)

    // behavior: clock.deadline
    @Test fun delayed() {
        assertEquals(Phase.End, game.clock.at(182010).phase)
        val saved = game.down(0, 181999).clock.at(182010)
        assertEquals(Phase.Running, saved.phase)
        assertEquals(2001L, saved.times[0])
        for (t in listOf(182000L, 182001L)) {
            val end = game.down(0, t).clock
            assertEquals(Phase.End, end.phase)
            assertEquals(0, end.side)
            assertEquals(listOf(0L, 182000L), end.times)
        }
    }

    // behavior: clock.contacts
    @Test fun independent() {
        assertEquals(game.clock, game.down(1, 1).clock)
        val next = game.down(0, 1)
        assertEquals(1, next.clock.side)
        assertEquals(0, next.down(1, 2).clock.side)
        val pause = Match(game.clock.pause(1))
        assertEquals(pause.clock, pause.down(0, 2).clock)
    }

    // behavior: clock.tie
    @Test fun simultaneous() {
        for (i in 0..1) {
            assertEquals(Clock(), Match().down(i, 1).down(1-i, 1).clock)
            assertEquals(game.down(0, 1).clock, game.down(i, 1).down(1-i, 1).clock)
        }
    }
}
