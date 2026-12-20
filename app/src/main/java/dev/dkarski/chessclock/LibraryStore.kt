package dev.dkarski.chessclock

import java.io.*
import java.nio.file.Files
import java.nio.file.StandardCopyOption.*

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
