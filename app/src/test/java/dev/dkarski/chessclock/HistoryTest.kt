package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Test

class HistoryTest {
    // behavior: clock.undo
    @Test fun rewindAcrossStage() {
        for (mode in Mode.entries) {
            val first = Clock(listOf(Stage(Allocation(1, 2), moves = 1), Stage(Allocation(3, 5))),
                mode, warning = Warning.Five).press(1, 0)
            val second = first.press(0, 57000)
            assertFalse(second.canUndo)
            assertEquals(setOf(0), second.warned)
            val back = second.pause(58000).undo()
            assertEquals(first.pause(0).copy(since = 58000), back)
            val replay = back.resume(60000).press(0, 117000)
            assertEquals(second.times, replay.times)
            assertEquals(second.warned, replay.warned)
        }
    }

    // behavior: clock.history
    @Test fun branchAndReset() {
        val first = Match().down(1, 0)
        val third = first.down(1, 1).down(0, 100).down(1, 200).interrupt(300).clock
        assertEquals(3, third.history.size)
        val back = third.undo().undo()
        assertFalse(back.canUndo)
        assertSame(back, back.undo())
        val changed = back.resume(400).press(0, 900)
        assertEquals(2, changed.history.size)
        assertEquals(299500L, changed.times[0])
        assertEquals(Match(), Match(changed).resetConfirmed())
    }
}
