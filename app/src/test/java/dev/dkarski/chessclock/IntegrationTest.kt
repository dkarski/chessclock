package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Whole-game sequences across stages, modes, undo and restart. */
class IntegrationTest {
    @get:Rule val folder = TemporaryFolder()
    private val file get() = File(folder.root, "match.bin")

    /** Starts a game and alternates `presses` contacts 100 ms apart; returns the running clock. */
    private fun play(clock: Clock, presses: Int, step: Long = 100): Clock {
        var current = clock.press(1, 0)
        repeat(presses) { n -> current = current.press(current.side, (n + 1) * step) }
        return current
    }

    private fun sameTurn(a: Clock, b: Clock) {
        assertEquals(a.side, b.side)
        assertEquals(a.times, b.times)
        assertEquals(a.periods, b.periods)
        assertEquals(a.moves, b.moves)
        assertEquals(a.delay, b.delay)
        assertEquals(a.warned, b.warned)
    }

    private fun staged(transition: Transition, asymmetric: Boolean, mode: Mode): Clock {
        val bottom = { m: Int, s: Int -> if (asymmetric) Allocation(m + 5, s + 1) else Allocation(m, s) }
        return Clock(listOf(
            Stage(Allocation(40, 3), bottom(40, 3), moves = if (transition == Transition.Moves) 3 else null),
            Stage(Allocation(20, 2), bottom(20, 2), moves = if (transition == Transition.Moves) 2 else null),
            Stage(Allocation(10, 1), bottom(10, 1))), mode, transition = transition)
    }

    // behavior: board.counter
    @Test fun counterShowsTargetThenOnlyTheTotal() {
        val clock = Clock(listOf(Stage(Allocation(90, 0), moves = 40), Stage(Allocation(30, 0), moves = 20),
            Stage(Allocation(15, 0))), transition = Transition.Moves)
        // 45 own moves put a side in the second stage, which asks for 60.
        val current = clock.copy(moves = listOf(45, 10), periods = listOf(1, 0))
        assertEquals("45/60", current.moveCount(0))
        assertEquals("10/40", current.moveCount(1))
        assertEquals("70", current.copy(moves = listOf(70, 0), periods = listOf(2, 0)).moveCount(0))
        assertEquals("5", clock.copy(transition = Transition.Time).copy(moves = listOf(5, 0)).moveCount(0))
    }

    // behavior: board.counter
    @Test fun fourThresholdsOfNinetyNineReach396() {
        val stages = List(4) { Stage(Allocation(500, 0), moves = 99) } + Stage(Allocation(500, 0))
        var clock = Clock(stages, Mode.Fischer, transition = Transition.Moves).press(1, 0)
        var seen396 = false
        repeat(900) { n ->
            clock = clock.press(clock.side, (n + 1) * 10L)
            if (clock.moveCount(0) == "300/396") seen396 = true
            if (clock.periods[0] == 3 && clock.moves[0] == 395) assertEquals("395/396", clock.moveCount(0))
        }
        assertEquals(Phase.Running, clock.phase)
        assertEquals(4, clock.periods[0])
        // In the last stage the total keeps growing past the target without a denominator.
        assertTrue(clock.moves[0] > 396)
        assertEquals(clock.moves[0].toString(), clock.moveCount(0))
        assertTrue(seen396)
    }

    // behavior: board.counter
    @Test fun sidesCountAndAdvanceIndependently() {
        val clock = staged(Transition.Moves, true, Mode.Fischer)
        val after = play(clock, 8)
        // Four moves each; one side must be in stage two when the other reached the same count only by turn order.
        assertEquals(after.moves.sum(), 8)
        assertEquals(listOf(1, 1), after.periods)
        assertEquals("4/5", after.moveCount(0))
        assertEquals("4/5", after.moveCount(1))
    }

    // behavior: board.undo
    @Test fun undoStepsBackOverEarlierMovesWithoutRunningTheClock() {
        val clock = staged(Transition.Moves, false, Mode.Bronstein)
        val running = play(clock, 6)
        val paused = running.pause(10_000)
        assertTrue(paused.canUndo)
        val back = paused.undo()
        assertEquals(Phase.Paused, back.phase)
        assertEquals(paused.history.size - 1, back.history.size)
        // Later moves can still be undone after the option was off: history is never dropped.
        var walk = back
        while (walk.canUndo) walk = walk.undo()
        assertEquals(Phase.Paused, walk.phase)
        assertEquals(listOf(0, 0), walk.moves)
        assertFalse(walk.canUndo)
    }

    // behavior: clock.undo
    @Test fun undoAcrossStageBoundaryForEveryModeAndTransition() {
        for (mode in Mode.entries) for (transition in Transition.entries) for (asymmetric in listOf(false, true)) {
            val clock = staged(transition, asymmetric, mode)
            val running = if (transition == Transition.Moves) play(clock, 7) else {
                // Time-based: after one completed move the second player's first stage runs out.
                val side1 = clock.stages[0][1]
                val turn = clock.press(1, 0).press(0, 200)
                turn.at(200 + turn.delay + turn.times[1] + 1)
            }
            assertTrue("$mode $transition", running.periods.max() >= 1)
            var walk = running.pause(running.since + 50)
            val states = mutableListOf(walk)
            while (walk.canUndo) { walk = walk.undo(); states += walk }
            // After undoing everything both sides are back in stage one with the initial allocation.
            assertEquals(listOf(0, 0), walk.periods)
            assertEquals(listOf(0, 0), walk.moves)
            assertEquals(clock.times.map { it }, walk.times)
        }
    }

    // behavior: settings.mode
    @Test fun asymmetricAllocationsFollowTheirOwnSideInEveryMode() {
        for (mode in Mode.entries) {
            val clock = staged(Transition.Moves, true, mode)
            val a = clock.stages[0][0]
            val b = clock.stages[0][1]
            assertEquals(listOf(a.base + a.increment(mode), b.base + b.increment(mode)), clock.times)
            val first = clock.press(1, 0)
            assertEquals(a.delay(mode), first.delay)
            val second = first.press(0, 1000)
            assertEquals(b.delay(mode), second.delay)
            // Side zero paid its own elapsed second beyond its own delay, then earned its own increment.
            val charged = maxOf(0L, 1000 - a.delay(mode))
            assertEquals(a.base + a.increment(mode) - charged + a.increment(mode), second.times[0])
            assertEquals(b.base + b.increment(mode), second.times[1])
        }
    }

    // behavior: session.restore
    @Test fun historySurvivesRestartAndStillUndoesAcrossStages() {
        for (mode in Mode.entries) for (transition in Transition.entries) {
            val clock = staged(transition, true, mode)
            val running = if (transition == Transition.Moves) play(clock, 7) else
                clock.press(1, 0).press(0, 200).press(1, 400).at(clock.stages[0][1].base + 5000)
            val paused = running.pause(running.since + 25)
            SessionStore(file).save(paused)
            var restored = requireNotNull(SessionStore(file).load())
            var original = paused
            assertEquals(original.history.size, restored.history.size)
            sameTurn(original, restored)
            while (original.canUndo) {
                assertTrue(restored.canUndo)
                original = original.undo()
                restored = restored.undo()
                sameTurn(original, restored)
            }
            assertFalse(restored.canUndo)
        }
    }
}
