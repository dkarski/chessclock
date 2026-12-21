package dev.dkarski.chessclock

import java.io.*
import java.nio.file.Files
import java.nio.file.StandardCopyOption.*
import java.util.zip.CRC32

/** A single commit point for both clocks and every retained turn. */
internal class SessionStore(private val file: File) {
    fun save(clock: Clock) {
        if (clock.phase == Phase.Ready) {
            Files.deleteIfExists(file.toPath())
            return
        }
        require(clock.phase != Phase.Running)
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { out ->
            out.writeInt(1)
            out.writeUTF(clock.mode.name)
            out.writeUTF(clock.transition.name)
            out.writeUTF(clock.warning.name)
            out.writeUTF(clock.phase.name)
            out.writeInt(clock.stages.size)
            for (stage in clock.stages) {
                for (i in 0..1) {
                    out.writeInt(stage[i].minutes)
                    out.writeInt(stage[i].seconds)
                }
                out.writeInt(if (clock.transition == Transition.Time) 0 else stage.moves ?: 0)
            }
            out.writeInt(clock.history.size)
            clock.history.forEach { out.turn(it) }
            out.turn(clock)
        }
        val bytes = buffer.toByteArray()
        val temp = File(file.parentFile, file.name + ".pending")
        FileOutputStream(temp).use {
            it.write(bytes)
            DataOutputStream(it).writeLong(CRC32().apply { update(bytes) }.value)
            it.fd.sync()
        }
        Files.move(temp.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    }

    private fun DataOutputStream.turn(c: Clock) {
        writeInt(c.side)
        writeLong(c.delay)
        for (i in 0..1) {
            writeLong(c.times[i])
            writeInt(c.periods[i])
            writeInt(c.moves[i])
            writeBoolean(i in c.warned)
        }
    }

    fun load(): Clock? = try {
        require(file.length() in 9L..16_777_216L)
        val bytes = file.readBytes()
        val checksum = CRC32().apply { update(bytes, 0, bytes.size - 8) }.value
        val input = DataInputStream(bytes.inputStream())
        input.skipBytes(bytes.size - 8)
        require(input.readLong() == checksum)
        DataInputStream(bytes.inputStream(0, bytes.size - 8)).use { it.decode() }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun DataInputStream.decode(): Clock {
        require(readInt() == 1)
        val mode = Mode.valueOf(readUTF())
        val transition = Transition.valueOf(readUTF())
        val warning = Warning.valueOf(readUTF())
        val phase = Phase.valueOf(readUTF())
        require(phase == Phase.Paused || phase == Phase.End)
        val stages = List(readInt().also { require(it in 1..5) }) {
            Stage(Allocation(readInt(), readInt()), Allocation(readInt(), readInt()),
                readInt().takeIf { it != 0 && transition == Transition.Moves })
        }
        val base = Clock(stages, mode, transition = transition, warning = warning)
        fun turn(): Clock {
            val side = readInt().also { require(it in 0..1) }
            val delay = readLong().also { require(it >= 0) }
            val times = mutableListOf<Long>()
            val periods = mutableListOf<Int>()
            val moves = mutableListOf<Int>()
            val warned = mutableSetOf<Int>()
            for (i in 0..1) {
                times.add(readLong().also { require(it >= 0) })
                periods.add(readInt().also { require(it in stages.indices) })
                moves.add(readInt().also { require(it >= 0) })
                if (readBoolean()) warned.add(i)
            }
            // Uptime belongs to the old process/boot. Resume creates a fresh anchor.
            return base.copy(times = times, phase = Phase.Running, side = side,
                delay = delay, periods = periods, moves = moves, warned = warned)
        }
        val count = readInt()
        require(count > 0 && (count + 1L) * 46 == available().toLong())
        val history = List(count) { turn() }
        return turn().copy(phase = phase, history = history)
    }
}
