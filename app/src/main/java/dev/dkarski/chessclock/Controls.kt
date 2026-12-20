package dev.dkarski.chessclock

internal data class Control(val stages: List<Stage>, val transition: Transition = Transition.Moves) {
    constructor(minutes: Int, seconds: Int) : this(listOf(Stage(Allocation(minutes, seconds))))

    init {
        require(stages.size in 1..5 && (stages.size > 1 || transition == Transition.Moves))
        stages.forEachIndexed { index, stage ->
            require(if (transition == Transition.Time || index == stages.lastIndex) stage.moves == null else (stage.moves ?: 0) in NumberField.Moves.range)
            for (side in 0..1) require(stage[side].minutes in NumberField.Minutes.range &&
                stage[side].seconds in NumberField.Seconds.range)
        }
    }

    val asymmetric get() = stages.any { it.first != it.second }

    fun reversed() = copy(stages = stages.map { Stage(it.second, it.first, it.moves) })
    fun ready(previous: Clock) = Clock(stages, previous.mode, transition = transition, warning = previous.warning)
}

internal enum class CollectionView { All, Custom, Bullet, Blitz, Rapid, Classical;
    fun afterAdd() = if (this == All) All else Custom
}

internal data class Entry(
    val id: String,
    val control: Control,
    val name: String = "",
    val group: CollectionView = CollectionView.Custom
)

private fun simple(group: CollectionView, vararg times: Pair<Int, Int>) =
    times.map { (m, s) -> Entry("$m+$s", Control(m, s), group = group) }

internal val defaults =
    simple(CollectionView.Bullet, 1 to 0, 1 to 1, 2 to 1) +
    simple(CollectionView.Blitz, 3 to 0, 3 to 2, 5 to 0, 5 to 1, 5 to 3, 5 to 5) +
    simple(CollectionView.Rapid, 10 to 0, 10 to 5, 15 to 0, 15 to 10, 25 to 10, 30 to 0) +
    simple(CollectionView.Classical, 60 to 0, 60 to 30, 90 to 0, 90 to 30, 120 to 0, 120 to 30) + listOf(
        Entry("cup", Control(listOf(Stage(Allocation(90, 30), moves = 40),
            Stage(Allocation(30, 30)))), "World Cup 2025", CollectionView.Classical),
        Entry("swiss", Control(listOf(Stage(Allocation(100, 30), moves = 40),
            Stage(Allocation(50, 30), moves = 20), Stage(Allocation(15, 30)))),
            "Grand Swiss 2025", CollectionView.Classical)
    )

internal data class Library(val custom: List<Entry> = emptyList(), val active: String = "5+0") {
    val items get() = custom + defaults
    val selected get() = items.first { it.id == active }.control

    fun choose(id: String): Library {
        require(items.any { it.id == id })
        return copy(active = id)
    }

    fun put(id: String?, value: Control, name: String): Library {
        val label = name.trim()
        require(label.length <= 48 && label.none { it.isISOControl() })
        if (id != null) {
            require(custom.any { it.id == id })
            return copy(custom = custom.map { if (it.id == id) it.copy(control = value, name = label) else it })
        }
        val existing = custom.firstOrNull {
            it.name == label && (it.control == value || it.control == value.reversed())
        }
        val entry = existing ?: Entry(java.util.UUID.randomUUID().toString(), value, label)
        return Library(listOf(entry) + custom.filterNot { it.id == entry.id }, entry.id)
    }

    fun delete(ids: Set<String>): Library {
        val kept = custom.filterNot { it.id in ids }
        return Library(kept, if (custom.any { it.id == active && it.id in ids }) "5+0" else active)
    }
}

internal fun Allocation.label() = "$minutes+$seconds"

internal data class Caption(val title: String, val subtitle: String)

internal fun Entry.caption(stages: String, method: String, unequal: String, sides: String): Caption {
    val count = control.stages.size
    val first = control.stages.first()
    val times = if (first.first == first.second) first.first.label()
        else "${first.first.label()} / ${first.second.label()}"
    val title = name.ifBlank { times }
    val subtitle = when {
        count > 1 && name.isNotEmpty() && control.asymmetric ->
            unequal + " · " + stages
        count > 1 && name.isNotEmpty() -> "$times · $stages"
        count > 1 -> "$stages · $method"
        name.isNotEmpty() -> times
        control.asymmetric -> sides
        else -> ""
    }
    return Caption(title, subtitle)
}
