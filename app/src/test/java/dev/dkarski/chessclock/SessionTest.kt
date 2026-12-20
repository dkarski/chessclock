package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.system.measureNanoTime

class SessionTest {
    @get:Rule val folder = TemporaryFolder()
    private val file get() = File(folder.root, "match.bin")
    private val game = Clock(listOf(Stage(Allocation(1, 2), Allocation(2, 4), 1),
        Stage(Allocation(3, 5))), Mode.SimpleDelay, warning = Warning.Five)
        .press(1, 1000).press(0, 58000).press(1, 59000).pause(60000)

    // behavior: session.restore
    @Test fun restartedBeforePreviousUptime() {
        SessionStore(file).save(game)
        val restored = requireNotNull(SessionStore(file).load())
        assertEquals(game.copy(since = 0, history = game.history.map { it.copy(since = 0) }), restored)
        assertEquals(4000L, restored.resume(1).delay)
        assertEquals(setOf(0), restored.warned)
        assertTrue(restored.undo().undo().warned.isEmpty())
        assertEquals(game.times[0], restored.remaining(0, 9999999))
    }

    // behavior: session.crash
    @Test fun interruptedAndCorrupted() {
        val store = SessionStore(file)
        assertNull(store.load())
        store.save(game)
        File(folder.root, "match.bin.pending").writeBytes(byteArrayOf(1))
        assertEquals(game.times, store.load()?.times)
        val bytes = file.readBytes()
        file.writeBytes(bytes.copyOf(bytes.size / 2))
        assertNull(store.load())
        bytes[30] = (bytes[30].toInt() xor 1).toByte()
        file.writeBytes(bytes)
        assertNull(store.load())
    }

    // behavior: session.clear
    @Test fun replaceAndClear() {
        val store = SessionStore(file)
        store.save(game)
        store.save(game.undo())
        assertEquals(2, store.load()?.history?.size)
        assertEquals(game.undo().times, store.load()?.times)
        store.save(Match(game).resetConfirmed().clock)
        assertNull(store.load())
        store.save(Clock().press(0, 5).pause(8))
        assertEquals(1, store.load()?.history?.size)
        assertEquals(listOf(300000L, 299997L), store.load()?.times)
    }

    // behavior: session.crash
    @Test fun checkpointCost() {
        val store = SessionStore(file)
        var clock = Clock().press(1, 0)
        repeat(200) { clock = clock.press(clock.side, it + 1L) }
        val costs = List(50) { index ->
            val snapshot = clock.pause(200L + index * 1000)
            measureNanoTime { store.save(snapshot) } / 1000
        }.sorted()
        val last = requireNotNull(store.load())
        val drift = last.times[0] - clock.remaining(0, 50199)
        assertEquals(999L, drift)
        println("201 turns, ${file.length()} bytes, us median=${costs[24]} p95=${costs[47]} max=${costs.last()}, drift=$drift ms")
    }

    // behavior: session.restore
    @Test fun timedSessionKeepsActualCountsWithoutTargets() {
        val clock = Clock(listOf(Stage(Allocation(1)), Stage(Allocation(2))), transition = Transition.Time)
            .press(1, 0).press(0, 500).pause(1000)
        SessionStore(file).save(clock)
        // Emulate a v1 timed checkpoint carrying a legacy target, including its checksum.
        val bytes = file.readBytes()
        val input = java.io.DataInputStream(bytes.inputStream())
        input.readInt()
        repeat(4) { input.readUTF() }
        input.readInt()
        repeat(4) { input.readInt() }
        val buffer = java.nio.ByteBuffer.wrap(bytes)
        buffer.putInt(bytes.size - input.available(), 40)
        buffer.putLong(bytes.size - 8, java.util.zip.CRC32().apply { update(bytes, 0, bytes.size - 8) }.value)
        file.writeBytes(bytes)
        val loaded = requireNotNull(SessionStore(file).load())
        assertEquals("1", loaded.moveCount(0))
        assertEquals(Transition.Time, loaded.transition)
        assertTrue(loaded.stages.all { it.moves == null })
        assertEquals(clock.history.size, loaded.history.size)
    }
}
