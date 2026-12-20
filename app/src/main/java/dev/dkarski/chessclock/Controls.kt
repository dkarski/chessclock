package dev.dkarski.chessclock

import java.io.*
import java.nio.file.Files
import java.nio.file.StandardCopyOption.*

internal data class Control(val stages: List<Stage>, val transition: Transition = Transition.Moves) {
    constructor(minutes: Int, seconds: Int) : this(listOf(Stage(Allocation(minutes, seconds))))

    init {
        require(stages.size in 1..5 && (stages.size > 1 || transition == Transition.Moves))
        stages.forEachIndexed { index, stage ->
            require(if (transition == Transition.Time || index == stages.lastIndex) stage.moves == null else (stage.moves ?: 0) in 1..99)
            for (side in 0..1) require(stage[side].minutes in 1..180 && stage[side].seconds in 0..60)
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

internal class LibraryStore(private val file: File) {
    fun save(library: Library) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        DataOutputStream(tmp.outputStream().buffered()).use { out ->
            out.writeInt(2)
            out.writeUTF(library.active)
            out.writeInt(library.custom.size)
            for (entry in library.custom) {
                out.writeUTF(entry.id)
                out.writeUTF(entry.name)
                val item = entry.control
                out.writeUTF(item.transition.name)
                out.writeByte(item.stages.size)
                for (stage in item.stages) {
                    for (i in 0..1) {
                        out.writeByte(stage[i].minutes)
                        out.writeByte(stage[i].seconds)
                    }
                    out.writeByte(stage.moves ?: 0)
                }
            }
        }
        Files.move(tmp.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    }

    fun load(): Library = try {
        DataInputStream(file.inputStream().buffered()).use { input ->
            val version = input.readInt().also { require(it in 1..2) }
            val index = if (version == 1) input.readInt() else -1
            val active = if (version == 2) input.readUTF() else ""
            val count = input.readInt()
            require(count in 0..(file.length() / 10))
            fun allocation() = Allocation(input.readUnsignedByte(), input.readUnsignedByte())
            fun readControl(): Control {
                val method = Transition.valueOf(input.readUTF())
                return Control(List(input.readUnsignedByte()) {
                    Stage(allocation(), allocation(), input.readUnsignedByte().takeIf { it > 0 && method == Transition.Moves })
                }, method)
            }
            val result = if (version == 2) {
                val ids = defaults.map { it.id }.toMutableSet()
                val entries = List(count) {
                    val id = input.readUTF().also { require(it.isNotBlank() && ids.add(it)) }
                    val name = input.readUTF().also { require(it.length <= 48) }
                    Entry(id, readControl(), name)
                }
                Library(entries).choose(active)
            } else {
                // In v1 only the original twelve simple controls were built in.
                val legacyIds = setOf("1+0", "2+1", "3+0", "3+2", "5+0", "5+3",
                    "10+0", "10+5", "15+10", "30+0", "60+0", "90+30")
                val original = defaults.filter { it.id in legacyIds }
                val known = original.associateBy { it.control }.toMutableMap()
                val entries = mutableListOf<Entry>()
                var selected = ""
                repeat(count) { i ->
                    val control = readControl()
                    val match = known[control] ?: known[control.reversed()] ?: Entry("legacy-$i", control).also {
                        known[control] = it
                        entries.add(it)
                    }
                    if (index == i) selected = match.id
                }
                Library(entries).choose(selected)
            }
            require(input.read() == -1)
            result
        }
    } catch (_: IOException) {
        Library()
    } catch (_: IllegalArgumentException) {
        Library()
    }
}

internal fun Allocation.label() = "$minutes+$seconds"

internal fun Control.summary(top: String, bottom: String, timed: String, after: (Int) -> String): String =
    stages.joinToString(if (asymmetric || transition == Transition.Moves) "\n" else " → ") { stage ->
        val time = if (asymmetric) "$top ${stage.first.label()} · $bottom ${stage.second.label()}"
            else stage.first.label()
        if (stage.moves != null) "$time · ${after(stage.moves)}" else time
    }.let { if (transition == Transition.Time) "$timed\n$it" else it }

internal fun Control.toProgram(): Program {
    fun Allocation.draft() = Draft(minutes, seconds)
    return Program(stages.map {
        val time = it.first.draft()
        if (asymmetric) PeriodDraft(time, it.moves, it.second.draft(), time) else PeriodDraft(time, it.moves)
    }, transition)
}
