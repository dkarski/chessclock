package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GameOptionsTest {
    @get:Rule val folder = TemporaryFolder()
    private val asymmetric = Clock(listOf(Stage(Allocation(5, 3), Allocation(3, 0), 2),
        Stage(Allocation(2, 2), Allocation(1, 5))), Mode.Fischer)

    // behavior: settings.mode
    @Test fun modeChangesOnlyBeforeStartOrAfterEnd() {
        val ready = Match(asymmetric)
        for (mode in Mode.entries) {
            val next = ready.withMode(mode)
            assertEquals(mode, next.clock.mode)
            assertEquals(asymmetric.stages, next.clock.stages)
            assertEquals(Transition.Moves, next.clock.transition)
        }
        val started = Match(asymmetric.press(1, 0))
        val paused = Match(started.clock.pause(500))
        for (locked in listOf(started, paused)) assertSame(locked, locked.withMode(Mode.Bronstein))
        val ended = Match(asymmetric.copy(phase = Phase.End, side = 0))
        assertEquals(Phase.Ready, ended.withMode(Mode.SimpleDelay).clock.phase)
    }

    // behavior: settings.mode
    @Test fun modeAppliesToBothSidesAndKeepsDigits() {
        for (mode in Mode.entries) {
            val clock = Clock(asymmetric.stages, mode)
            val top = clock.stages[0].first
            val bottom = clock.stages[0].second
            assertEquals(top.extra, top.increment(mode) + top.delay(mode))
            assertEquals(bottom.extra, bottom.increment(mode) + bottom.delay(mode))
            assertEquals(listOf(top.base + top.increment(mode), bottom.base + bottom.increment(mode)), clock.times)
        }
        // A side with zero seconds is plain Standard in every mode.
        assertEquals(0L, asymmetric.stages[0].second.increment(Mode.Fischer))
        assertEquals(0L, asymmetric.stages[0].second.delay(Mode.Bronstein))
        assertFalse(Clock(asymmetric.stages, Mode.Bronstein).standard)
        assertTrue(Clock(5, 0, Mode.SimpleDelay).standard)
    }

    // behavior: settings.persistence
    @Test fun gameKeepsItsModeAcrossRestartAndReset() {
        val file = File(folder.root, "match.bin")
        for (mode in Mode.entries) {
            val paused = Clock(asymmetric.stages, mode).press(1, 0).press(0, 1500).pause(2500)
            SessionStore(file).save(paused)
            val restored = requireNotNull(SessionStore(file).load())
            assertEquals(mode, restored.mode)
            assertEquals(paused.times, restored.times)
            assertEquals(mode, Match(restored).resetConfirmed().clock.mode)
        }
    }

    // behavior: settings.game
    @Test fun pausedGameSurvivesPreferenceChanges() {
        val paused = Match(asymmetric.press(1, 0).press(0, 1200).pause(2000))
        val after = paused.withMode(Mode.Bronstein)
        assertSame(paused, after)
        assertEquals(paused.clock.times, after.clock.times)
        assertEquals(Phase.Paused, after.clock.phase)
        // Time control stays read-only: the stored selection is only applied to a game that has not begun.
        assertEquals(paused.clock.stages, after.clock.stages)
    }
}
