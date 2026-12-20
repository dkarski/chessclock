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

internal val presets = listOf(
    Control(1, 0), Control(2, 1), Control(3, 0), Control(3, 2),
    Control(5, 0), Control(5, 3), Control(10, 0), Control(10, 5),
    Control(15, 10), Control(30, 0), Control(60, 0), Control(90, 30)
)

internal data class Library(val items: List<Control> = presets, val selected: Control = Control(5, 0)) {
    fun select(value: Control): Library {
        val reverse = value.reversed()
        val existing = items.find { it == value || it == reverse }
        return if (existing == null) Library(items + value, value) else copy(selected = existing)
    }

    fun remove(value: Control) = if (selected == value) this else copy(items = items - value)
}

internal class LibraryStore(private val file: File) {
    fun save(library: Library) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        DataOutputStream(tmp.outputStream().buffered()).use { out ->
            out.writeInt(1)
            out.writeInt(library.items.indexOf(library.selected))
            out.writeInt(library.items.size)
            for (item in library.items) {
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
            require(input.readInt() == 1)
            val index = input.readInt()
            val count = input.readInt()
            require(count in 1..(file.length() / 10))
            fun allocation() = Allocation(input.readUnsignedByte(), input.readUnsignedByte())
            val items = List(count) {
                val method = Transition.valueOf(input.readUTF())
                Control(List(input.readUnsignedByte()) {
                    Stage(allocation(), allocation(), input.readUnsignedByte().takeIf { it > 0 && method == Transition.Moves })
                }, method)
            }
            require(index in items.indices && input.read() == -1)
            // Older timed entries may differ only by a discarded target or player orientation.
            val unique = linkedMapOf<Control, Control>()
            for (item in items) {
                val first = unique[item.reversed()] ?: item
                unique[item] = first
            }
            Library(unique.values.distinct(), unique.getValue(items[index]))
        }
    } catch (_: IOException) {
        Library()
    } catch (_: IllegalArgumentException) {
        Library()
    }
}

internal val Control.group get() = (if (stages.size > 1) 2 else 0) + (if (asymmetric) 1 else 0)
private val Allocation.rank get() = minutes * 61 + seconds
internal fun Library.sortedControls() = items.sortedWith(compareBy(
    { it.group },
    { minOf(it.stages.first().first.rank, it.stages.first().second.rank) },
    { maxOf(it.stages.first().first.rank, it.stages.first().second.rank) }
))

internal fun Allocation.label() = "$minutes+$seconds"

internal fun Control.summary(method: String, top: String, bottom: String, moves: String) = buildString {
    if (stages.size > 1) appendLine(method)
    stages.forEachIndexed { index, stage ->
        if (index > 0) appendLine()
        if (stage.moves != null) append("$moves ${stage.moves} · ")
        if (asymmetric) append("$top ${stage.first.label()}  $bottom ${stage.second.label()}")
        else append(stage.first.label())
    }
}
