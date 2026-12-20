package dev.dkarski.chessclock

internal fun number(old: Int, key: Int, replace: Boolean, limit: Int): Int = when {
    key < 0 -> old / 10
    replace -> key
    old * 10 + key < limit -> old * 10 + key
    else -> old
}

internal data class Draft(val minutes: Int = 5, val seconds: Int = 0) : java.io.Serializable {
    val error get() = when {
        minutes !in 1..180 -> 0
        seconds !in 0..60 -> 1
        else -> null
    }

    fun input(field: Int, key: Int, replace: Boolean) =
        if (field == 0) copy(minutes = number(minutes, key, replace, 1000))
        else copy(seconds = number(seconds, key, replace, 100))
}

internal data class PeriodDraft(
    val time: Draft = Draft(),
    val moves: Int? = null,
    val bottom: Draft? = null,
    val original: Draft? = null
) : java.io.Serializable {
    // Fields 0/1 are the common or top allocation, 2 is shared, 3/4 are the bottom allocation.
    val error get() = time.error ?: bottom?.error?.plus(3) ?: if (moves != null && moves !in 1..99) 2 else null

    fun edit(field: Int, key: Int, replace: Boolean) = when (field) {
        2 -> copy(moves = number(requireNotNull(moves), key, replace, 1000))
        3, 4 -> copy(bottom = requireNotNull(bottom).input(field - 3, key, replace))
        else -> copy(time = time.input(field, key, replace))
    }

    fun split() = copy(bottom = time, original = time)
    fun merge() = copy(time = requireNotNull(original), bottom = null, original = null)

    fun stage(): Stage {
        val top = Allocation(time.minutes, time.seconds)
        return Stage(top, bottom?.let { Allocation(it.minutes, it.seconds) } ?: top, moves)
    }
}

internal data class Program(
    val rows: List<PeriodDraft> = listOf(PeriodDraft()),
    val method: Transition = Transition.Moves
) : java.io.Serializable {
    val split get() = rows.first().bottom != null

    fun toggle() = copy(rows = rows.map { if (split) it.merge() else it.split() })

    val invalid get() = rows.indexOfFirst { it.error != null }

    fun replace(index: Int, row: PeriodDraft) = copy(rows = rows.toMutableList().apply { set(index, row) })

    fun add(): Program {
        if (rows.size >= 5) return this
        return copy(rows = rows.dropLast(1) + rows.last().copy(moves = 40) + (if (split) PeriodDraft().split() else PeriodDraft()))
    }

    fun remove(): Program {
        if (rows.size == 1) return this
        return copy(rows = rows.dropLast(2) + rows[rows.lastIndex - 1].copy(moves = null),
            method = if (rows.size == 2) Transition.Moves else method)
    }

    fun control() = Control(rows.map { it.stage() }, method)
}
