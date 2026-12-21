package dev.dkarski.chessclock

import dev.dkarski.chessclock.ui.delayIndicator
import dev.dkarski.chessclock.ui.delayText
import dev.dkarski.chessclock.ui.digitWidthFraction
import dev.dkarski.chessclock.ui.displayTime
import org.junit.Assert.*
import org.junit.Test

class BoardDigitsTest {
    private val minute = 60000L

    // behavior: board.digits
    @Test fun threeDigitMinutesFitBothFaces() {
        assertEquals("99:59", displayTime(99 * minute + 59000))
        assertEquals("100:00", displayTime(100 * minute))
        assertEquals("181:00", displayTime(181 * minute))
        for (text in listOf("99:59", "100:00", "181:00")) {
            // Monospace advance is about 0.6 em. The row must stay inside the face width.
            assertTrue(text.length * .6f * digitWidthFraction(text.length) < .95f)
        }
        // A carried stage can really reach 181:00; displaying seconds changes no accounting.
        val carried = Clock(listOf(Stage(Allocation(1, 0)), Stage(Allocation(180, 0))), transition = Transition.Time)
            .press(1, 0).at(minute)
        assertEquals("181:00", displayTime(carried.remaining(1, minute)))
        assertEquals(180 * minute, carried.remaining(0, minute))
        assertEquals(180 * minute - 1000, carried.remaining(0, minute + 1000))
    }

    // behavior: board.digits
    @Test fun asymmetricFacesShowTheirOwnLongTimes() {
        val clock = Clock(listOf(Stage(Allocation(181, 0), Allocation(99, 59))))
        assertEquals(listOf("181:00", "99:59"), clock.times.map(::displayTime))
    }

    // behavior: board.delay
    @Test fun simpleDelayShowsSpareDelayUntilSpent() {
        val clock = Clock(5, 3, Mode.SimpleDelay).press(1, 0)
        assertEquals("+3", delayIndicator(clock, 0, 0))
        assertEquals("+3", delayIndicator(clock, 0, 500))
        assertEquals("+1", delayIndicator(clock, 0, 2500))
        assertNull(delayIndicator(clock, 0, 3000))
        assertNull(delayIndicator(clock, 1, 0))
        assertEquals("+2", delayIndicator(clock.pause(1000), 0, 99999))
        assertEquals("+3", delayText(2001))
        assertNull(delayText(0))
    }

    // behavior: board.delay
    @Test fun otherModesKeepOneCounter() {
        for (mode in listOf(Mode.Fischer, Mode.Bronstein)) {
            assertNull(delayIndicator(Clock(5, 3, mode).press(1, 0), 0, 0))
        }
        assertNull(delayIndicator(Clock(5, 3, Mode.SimpleDelay), 0, 0))
    }
}
