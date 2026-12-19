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

