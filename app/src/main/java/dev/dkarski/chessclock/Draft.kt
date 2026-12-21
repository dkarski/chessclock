package dev.dkarski.chessclock

internal enum class NumberField(val range: IntRange, val digits: Int) {
    Minutes(1..180, 3), Seconds(0..60, 2), Moves(1..99, 3),
    BottomMinutes(Minutes.range, Minutes.digits), BottomSeconds(Seconds.range, Seconds.digits);

    fun normalize(input: String): String? {
        if (!input.all(Char::isDigit)) return null
        val digitsOnly = input.map { it.digitToInt() }.joinToString("").trimStart('0').ifEmpty { "0" }
        return digitsOnly.takeIf { it.length <= digits }
    }
}

internal data class Draft(val minutes: Int = 5, val seconds: Int = 0) : java.io.Serializable {
    val isValid get() = minutes in NumberField.Minutes.range && seconds in NumberField.Seconds.range
}

internal data class PeriodDraft(
    val time: Draft = Draft(),
    val moves: Int? = null,
    val bottom: Draft? = null,
    val original: Draft? = null
) : java.io.Serializable {
    val isValid get() = time.isValid && bottom?.isValid != false &&
        (moves == null || moves in NumberField.Moves.range)

    fun value(field: NumberField): Int = when (field) {
        NumberField.Minutes -> time.minutes
        NumberField.Seconds -> time.seconds
        NumberField.Moves -> moves ?: 0
        NumberField.BottomMinutes -> requireNotNull(bottom).minutes
        NumberField.BottomSeconds -> requireNotNull(bottom).seconds
    }

    fun edit(field: NumberField, value: Int): PeriodDraft {
        require(value in field.range)
        return when (field) {
            NumberField.Minutes -> copy(time = time.copy(minutes = value))
            NumberField.Seconds -> copy(time = time.copy(seconds = value))
            NumberField.Moves -> copy(moves = value)
            NumberField.BottomMinutes -> copy(bottom = requireNotNull(bottom).copy(minutes = value))
            NumberField.BottomSeconds -> copy(bottom = requireNotNull(bottom).copy(seconds = value))
        }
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

    val invalid get() = rows.indices.firstOrNull { i ->
        val row = rows[i]
        val needsTarget = method == Transition.Moves && i < rows.lastIndex
        !row.isValid || needsTarget != (row.moves != null)
    } ?: -1

    fun withTransitions(source: Program): Program {
        require(rows.size == source.rows.size)
        return copy(method = source.method, rows = rows.mapIndexed { i, row ->
            row.copy(moves = if (source.method == Transition.Moves) source.rows[i].moves else null)
        })
    }

    fun timed() = withTransitions(copy(method = Transition.Time))

    fun replace(index: Int, row: PeriodDraft) = copy(rows = rows.toMutableList().apply { set(index, row) })

    fun add(): Program {
        if (rows.size >= 5) return this
        return copy(rows = rows.dropLast(1) + rows.last().copy(moves = if (method == Transition.Moves) 40 else null) + (if (split) PeriodDraft().split() else PeriodDraft()))
    }

    fun remove() = without(setOf(rows.lastIndex))

    fun without(indices: Set<Int>): Program {
        val kept = rows.filterIndexed { i, _ -> i !in indices }
        if (kept.isEmpty()) return Program()
        return copy(rows = kept.dropLast(1) + kept.last().copy(moves = null),
            method = if (kept.size == 1) Transition.Moves else method)
    }

    fun control() = Control(rows.map { it.stage() }, method)
}

internal fun Control.toProgram(): Program {
    fun Allocation.draft() = Draft(minutes, seconds)
    return Program(stages.map {
        val time = it.first.draft()
        if (asymmetric) PeriodDraft(time, it.moves, it.second.draft(), time) else PeriodDraft(time, it.moves)
    }, transition)
}
