package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Test

class WarningTest {
    // behavior: clock.warning
    @Test fun independentCrossings() {
        assertTrue(Clock().press(1, 0).at(300000).warned.isEmpty())
        for (threshold in Warning.entries.drop(1)) {
            val start = Clock(2).withWarning(threshold).press(1, 0)
            val t = 120000 - threshold.ms
            assertTrue(start.at(t - 1).warned.isEmpty())
            assertEquals(setOf(0), start.at(t).warned)
            assertEquals(setOf(0, 1), start.press(0, t).pause(t * 2).warned)
        }
        assertTrue(Clock(1).withWarning(Warning.Minute).press(1, 0).pause(1).warned.isEmpty())
        val timed = Clock(List(2) { Stage(Allocation(2)) }, transition = Transition.Time,
            warning = Warning.Ten).press(1, 0)
        assertEquals(setOf(0), timed.at(120001).warned)
    }

    // behavior: clock.threshold
    @Test fun pausedChangeAndIncrement() {
        val paused = Clock(1, 15).press(1, 0).pause(55000).withWarning(Warning.Thirty)
        val again = paused.resume(56000).press(0, 56000).press(1, 56001)
        assertTrue(again.at(61000).warned.isEmpty())
        val spent = again.pause(61001).withWarning(Warning.Ten)
        assertEquals(setOf(0), spent.resume(62000).at(82000).warned)
    }
}
