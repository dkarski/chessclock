package dev.dkarski.chessclock

enum class Phase { Ready, Running, Paused, End }

data class Clock(
    val minutes: Int = 5, val bonus: Int = 0,
    val times: List<Long> = List(2) { minutes * 60000L + bonus * 1000L },
    val phase: Phase = Phase.Ready, val side: Int = -1,
    val since: Long = 0
) {
    fun remaining(i: Int, now: Long) =
        if (phase == Phase.Running && i == side)
            (times[i] - (now - since).coerceAtLeast(0)).coerceAtLeast(0)
        else times[i]

    private fun settled(now: Long, add: Long = 0): Clock {
        val left = remaining(side, now)
        val expired = left == 0L
        return copy(times = times.mapIndexed { i, t ->
            if (i != side) t else if (expired) 0L else left + add
        }, phase = if (expired) Phase.End else Phase.Paused, since = now)
    }

    fun pause(now: Long) =
        if (phase == Phase.Running && now >= since) settled(now) else this

    fun resume(now: Long) =
        if (phase == Phase.Paused && now >= since) copy(phase = Phase.Running, since = now) else this

    fun press(i: Int, now: Long): Clock {
        if (now < since || i !in 0..1) return this
        val next = when {
            phase == Phase.Ready -> this
            phase != Phase.Running -> return this
            i != side -> return if (remaining(side, now) == 0L) settled(now) else this
            else -> settled(now, bonus * 1000L)
        }
        if (next.phase == Phase.End) return next
        return next.copy(side = 1-i, phase = Phase.Running, since = now)
    }
}

/** Rendering a deadline must not discard the anchor for queued input. */
fun Clock.at(now: Long): Clock =
    if (phase == Phase.Running && remaining(side, now) == 0L) pause(now) else this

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

fun Match.resetConfirmed(): Match = Match(Clock(clock.minutes, clock.bonus))
