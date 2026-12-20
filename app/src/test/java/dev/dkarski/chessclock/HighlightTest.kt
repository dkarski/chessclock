package dev.dkarski.chessclock

import dev.dkarski.chessclock.data.Highlight
import dev.dkarski.chessclock.ui.previewSide
import dev.dkarski.chessclock.ui.step
import org.junit.Assert.*
import org.junit.Test

class HighlightTest {
    // behavior: board.highlight
    @Test fun lineIsTheDefaultAndThePausedSideIsMarked() {
        assertEquals(Highlight.Line, Highlight.entries.first())
        val running = Clock(5, 0).press(1, 0)
        assertEquals(0, running.side)
        val paused = running.pause(1000)
        assertEquals(0, previewSide(paused))
        assertEquals(1, previewSide(Clock(5, 0)))
        // After a move the other side is the one that resumes.
        assertEquals(1, previewSide(running.press(0, 500).pause(900)))
    }

    // behavior: board.preview
    @Test fun arrowsWrapAndNeverMoveTheMarker() {
        assertEquals(Highlight.Frame, Highlight.Line.step(1))
        assertEquals(Highlight.Line, Highlight.Inverse.step(1))
        assertEquals(Highlight.Inverse, Highlight.Line.step(-1))
        val paused = Clock(5, 0).press(1, 0).pause(10)
        assertEquals(0, previewSide(paused))
        // A full lap returns to the start: Back-discard and confirm start from the saved value.
        assertEquals(Highlight.Frame, Highlight.Frame.step(1).step(1).step(1))
    }
}
