package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    private val delays = listOf(Mode.Bronstein, Mode.SimpleDelay)

    // behavior: clock.delay
    @Test fun delayPerTurn() {
        for (mode in delays) {
            val start = Clock(1, 5, mode).press(1, 0)
            for ((elapsed, cost) in listOf(2000L to 0L, 5000L to 0L, 8000L to 3000L)) {
                val next = start.press(0, elapsed)
                assertEquals(60000L - cost, next.times[0])
                assertEquals(5000L, next.delay)
                assertEquals(59000L, next.remaining(1, elapsed + 6000))
            }
        }
    }

    // behavior: clock.delaypause
    @Test fun pauseWithinDelay() {
        for (mode in delays) {
            val start = Clock(1, 5, mode).copy(times = listOf(1000L, 60000L)).press(1, 0)
            val paused = start.pause(3000)
            assertEquals(2000L, paused.delayRemaining(9000))
            val resumed = paused.resume(10000)
            assertEquals(1L, resumed.remaining(0, 12999))
            assertEquals(Phase.End, resumed.press(0, 13000).phase)
        }
    }

    private val tournament = listOf(
        Stage(Allocation(12), moves = 40),
        Stage(Allocation(30, 30), moves = 20),
        Stage(Allocation(10))
    )

    // behavior: clock.moves
    @Test fun independentThresholds() {
        var c = Clock(tournament, Mode.SimpleDelay).press(1, 0)
        repeat(39) { c = c.press(0, 0).press(1, 0) }
        assertEquals(listOf(0, 0), c.periods)
        c = c.press(0, 0)
        assertEquals(listOf(1, 0), c.periods)
        assertEquals(listOf(2520000L, 720000L), c.times)
        c = c.press(1, 0)
        assertEquals(30000L, c.delay)
        repeat(19) { c = c.press(0, 0).press(1, 0) }
        assertEquals(listOf(1, 1), c.periods)
        c = c.press(0, 0)
        assertEquals(listOf(2, 1), c.periods)
        assertEquals(listOf(2, 2), c.press(1, 0).periods)
        assertEquals(3120000L, c.times[0])
    }

    // behavior: clock.stagebonus
    @Test fun nextMoveBonus() {
        var c = Clock(tournament).press(1, 0)
        repeat(40) { c = c.press(0, 0).press(1, 0) }
        assertEquals(listOf(2550000L, 2550000L), c.times)
        assertEquals(Phase.Running, c.phase)
        assertEquals(2579000L, c.press(0, 1000).times[0])
    }

    // behavior: clock.sides
    @Test fun separateGrants() {
        val asymmetric = Stage(Allocation(1, 5), Allocation(2))
        assertEquals(listOf(65000L, 120000L), Clock(listOf(asymmetric)).times)
        for (mode in delays) {
            val clock = Clock(listOf(asymmetric.copy(moves = 1),
                Stage(Allocation(3), Allocation(4, 2))), mode)
            val other = clock.press(1, 0).press(0, 2000)
            assertEquals(0L, other.delay)
            val first = other.press(1, 3000)
            assertEquals(listOf(240000L, 359000L), first.times)
            assertEquals(0L, first.delay)
            assertEquals(2000L, first.press(0, 4000).delay)
            assertEquals(clock, Match(first).resetConfirmed().clock)
        }
    }

    private val timed = Clock(listOf(
        Stage(Allocation(1), Allocation(2), moves = 1),
        Stage(Allocation(2, 3), Allocation(1, 5), moves = 1),
        Stage(Allocation(1))
    ), transition = Transition.Time)

    // behavior: clock.period
    @Test fun manualMoveTargetDoesNotAdvanceTimedStages() {
        for (target in listOf(1, 99)) {
            val clock = timed.copy(stages = listOf(timed.stages.first().copy(moves = target)) + timed.stages.drop(1))
            val afterMove = clock.press(1, 0).press(0, 1000)
            assertEquals(listOf(1, 0), afterMove.moves)
            assertEquals(listOf(0, 0), afterMove.at(120999).periods)
            assertEquals(listOf(1, 1), afterMove.at(121000).periods)
        }
    }

    // behavior: clock.period
    @Test fun carryBothSides() {
        val start = timed.press(1, 0)
        val period = start.at(60000)
        assertEquals(Phase.Running, period.phase)
        assertEquals(0, period.side)
        assertEquals(listOf(1, 1), period.periods)
        assertEquals(listOf(120000L, 180000L), period.times)
        assertEquals(180000L, start.remaining(1, 60001))
        assertEquals(119999L, period.pause(60001).times[0])
        assertEquals(timed, Match(period).resetConfirmed().clock)
        val second = timed.press(0, 0).pause(120000)
        assertEquals(listOf(180000L, 60000L), second.times)
        for (mode in delays) {
            val turn = timed.copy(mode = mode).press(1, 0)
            assertEquals(119000L, turn.remaining(0, 61000))
            assertEquals(5000L, turn.press(0, 61000).delay)
        }
    }

    // behavior: clock.boundary
    @Test fun exactContactAndLateRefresh() {
        val start = Match(timed).down(1, 0)
        assertEquals(Phase.End, start.clock.at(250000).phase)
        val early = start.down(0, 59999).clock
        assertEquals(listOf(0, 0), early.periods)
        assertEquals(1L, early.times[0])
        val boundary = start.down(0, 60000).down(1, 60000).clock
        assertEquals(listOf(123000L, 180000L), boundary.times)
        assertEquals(listOf(1, 0), boundary.moves)
        assertEquals(1, boundary.side)
        assertEquals(122999L, start.down(0, 60001).clock.times[0])
        val late = start.clock.pause(210000)
        assertEquals(listOf(30000L, 240000L), late.times)
        assertEquals(late, start.clock.at(60000).at(180000).pause(210000))
        assertEquals(1L, start.down(0, 239999).clock.times[0])
        for (time in listOf(240000L, 240001L)) {
            val end = start.down(0, time).clock
            assertEquals(Phase.End, end.phase)
            assertEquals(listOf(0, 0), end.moves)
            assertEquals(0L, end.times[0])
        }
    }

    // behavior: clock.moves
    @Test fun countersUseOnlyApplicableTargets() {
        val stages = listOf(Stage(Allocation(1), moves = 40), Stage(Allocation(2), moves = 20), Stage(Allocation(3)))
        val clock = Clock(stages, periods = listOf(1, 0), moves = listOf(45, 39))
        assertEquals("45/60", clock.moveCount(0))
        assertEquals("39/40", clock.moveCount(1))
        assertEquals("45", clock.copy(transition = Transition.Time).moveCount(0))
        assertEquals("65", clock.copy(periods = listOf(2, 1), moves = listOf(65, 50)).moveCount(0))
    }
}
