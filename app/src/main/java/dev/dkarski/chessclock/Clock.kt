package dev.dkarski.chessclock

enum class Warning(val ms: Long) { Off(0), Five(5000), Ten(10000), Thirty(30000), Minute(60000) }

enum class Phase { Ready, Running, Paused, End }

enum class Transition { Moves, Time }

enum class Mode { Fischer, Bronstein, SimpleDelay }

data class Allocation(val minutes: Int, val seconds: Int = 0) {
    val base get() = minutes * 60000L
    val extra get() = seconds * 1000L
    fun increment(mode: Mode) = if (mode == Mode.Fischer) extra else 0L
    fun delay(mode: Mode) = extra - increment(mode)
}

data class Stage(
    val first: Allocation,
    val second: Allocation = first,
    val moves: Int? = null
) {
    operator fun get(side: Int) = if (side == 0) first else second
}

data class Clock(
    val stages: List<Stage>,
    val mode: Mode = Mode.Fischer,
    val times: List<Long> = List(2) {
        val grant = stages.first()[it]
        grant.base + grant.increment(mode)
    },
    val phase: Phase = Phase.Ready,
    val side: Int = -1,
    val since: Long = 0,
    val delay: Long = 0,
    val periods: List<Int> = listOf(0, 0),
    val moves: List<Int> = listOf(0, 0),
    val transition: Transition = Transition.Moves,
    val warning: Warning = Warning.Off,
    val warned: Set<Int> = emptySet(),
    // Start of each turn, including the current one. Entries never nest.
    val history: List<Clock> = emptyList()
) {
    constructor(minutes: Int = 5, bonus: Int = 0, mode: Mode = Mode.Fischer) :
        this(listOf(Stage(Allocation(minutes, bonus))), mode)

    fun moveCount(player: Int): String {
        val count = moves[player]
        val period = periods[player]
        if (transition == Transition.Time || period == stages.lastIndex) return count.toString()
        val target = stages.take(period + 1).sumOf { requireNotNull(it.moves) }
        return "$count/$target"
    }

    val minutes get() = stages.first().first.minutes
    val bonus get() = stages.first().first.seconds

    fun delayRemaining(now: Long) =
        if (phase == Phase.Running) (delay - (now - since).coerceAtLeast(0)).coerceAtLeast(0)
        else delay

    fun withWarning(value: Warning) =
        if (phase != Phase.Running) copy(warning = value) else this

    // A newly added side is the logical warning event. Never replay it on resume.
    private fun crossing(now: Long): Clock {
        val threshold = warning.ms
        if (phase != Phase.Running || threshold == 0L || side in warned) return this
        val initial = stages.first()[side]
        if (initial.base + initial.increment(mode) <= threshold) return this
        return if (times[side] > threshold && activeTime(now) <= threshold)
            copy(warned = warned + side) else this
    }

    // Carry elapsed time through every crossed period. A period is not a new move.
    private fun throughPeriods(now: Long): Clock {
        if (phase != Phase.Running || transition != Transition.Time) return crossing(now)
        var current = this
        while (current.periods[side] < stages.lastIndex) {
            val duration = current.delay + current.times[side]
            if (now - current.since < duration) break
            val index = current.periods[side] + 1
            current = current.crossing(now).copy(
                since = current.since + duration,
                delay = 0,
                periods = listOf(index, index),
                times = List(2) { i ->
                    val carry = if (i == side) 0L else current.times[i]
                    carry + stages[index][i].base
                }
            )
        }
        return current.crossing(now)
    }

    private fun activeTime(now: Long): Long {
        val elapsed = (now - since).coerceAtLeast(0)
        return (times[side] - (elapsed - delay).coerceAtLeast(0)).coerceAtLeast(0)
    }

    fun remaining(i: Int, now: Long): Long {
        val current = throughPeriods(now)
        return if (phase == Phase.Running && i == side) current.activeTime(now) else current.times[i]
    }

    /** Project from the original anchor so queued input can still precede a displayed deadline. */
    fun at(now: Long): Clock {
        val current = throughPeriods(now)
        return if (phase == Phase.Running && current.activeTime(now) == 0L) current.settled(now)
        else current
    }

    private fun settled(now: Long): Clock {
        val left = activeTime(now)
        return copy(
            times = times.mapIndexed { i, t -> if (i == side) left else t },
            phase = if (left == 0L) Phase.End else Phase.Paused,
            since = now, delay = delayRemaining(now)
        )
    }

    fun pause(now: Long) =
        if (phase == Phase.Running && now >= since) throughPeriods(now).settled(now) else this

    fun resume(now: Long) =
        if (phase == Phase.Paused && now >= since) copy(phase = Phase.Running, since = now) else this

    private fun completedMove(): Clock {
        if (phase == Phase.End) return this
        val index = periods[side]
        val count = moves[side] + 1
        val advance = transition == Transition.Moves && index < stages.lastIndex &&
            count == stages.take(index + 1).sumOf { requireNotNull(it.moves) }
        val target = if (advance) index + 1 else index
        val grant = stages[target][side]
        val credit = grant.increment(mode) + if (advance) grant.base else 0L
        return copy(
            times = times.mapIndexed { i, t -> if (i == side) t + credit else t },
            periods = periods.mapIndexed { i, n -> if (i == side) target else n },
            moves = moves.mapIndexed { i, n -> if (i == side) count else n }
        )
    }

    fun press(i: Int, now: Long): Clock {
        if (now < since || i !in 0..1) return this
        val next = when {
            phase == Phase.Ready -> this
            phase != Phase.Running -> return this
            i != side -> return at(now)
            else -> pause(now).completedMove()
        }
        if (next.phase == Phase.End) return next
        val opponent = 1 - i
        val start = next.copy(history = emptyList(),
            delay = stages[next.periods[opponent]][opponent].delay(mode),
            side = opponent, phase = Phase.Running, since = now
        )
        return start.copy(history = history + start)
    }

    val canUndo get() = phase == Phase.Paused && history.size >= 2

    fun undo(): Clock {
        if (!canUndo) return this
        val retained = history.dropLast(1)
        return retained.last().copy(phase = Phase.Paused, since = since,
            warning = warning, history = retained)
    }
}

/** Android reports contacts separately, even within one millisecond. */
data class Match(
    val clock: Clock = Clock(),
    private val before: Clock = clock,
    private val stamp: Long = -1,
    private val fields: Set<Int> = emptySet(),
) {
    fun down(field: Int, time: Long): Match {
        if (time < stamp || field !in 0..1 || time < clock.since) return this
        val base = if (time == stamp) before else clock
        val hits = if (time == stamp) fields + field else setOf(field)
        val result = when {
            hits.size == 1 -> base.press(field, time)
            base.phase == Phase.Running -> base.press(base.side, time)
            else -> base
        }
        return Match(result, base, time, hits)
    }
}

fun Match.interrupt(time: Long): Match =
    if (clock.phase == Phase.Running) Match(clock.pause(time)) else this

fun Match.resetConfirmed(): Match = Match(Clock(clock.stages, clock.mode, transition = clock.transition, warning = clock.warning))

/** Zero seconds on every side mean plain Standard timing, whatever the chosen mode. */
val Clock.standard get() = stages.all { stage -> (0..1).all { stage[it].seconds == 0 } }

/** The mode is global and may change only before a game starts or after one has ended. */
fun Match.withMode(mode: Mode): Match =
    if (clock.mode == mode || (clock.phase != Phase.Ready && clock.phase != Phase.End)) this
    else Match(Clock(clock.stages, mode, transition = clock.transition, warning = clock.warning))

/** The threshold changes on the Ready or Paused clock, and after the end for the next game. */
fun Match.withWarning(value: Warning): Match =
    if (clock.warning == value || clock.phase == Phase.Running) this else Match(clock.withWarning(value))
