package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.DataOutputStream
import java.io.File

/** One continuous journey and the storage the next build finds: restart across a stage, library migration. */
class JourneyTest {
    @get:Rule val folder = TemporaryFolder()
    private val match get() = File(folder.root, "match.bin")
    private val library get() = File(folder.root, "library.bin")

    private val control = Control(listOf(
        Stage(Allocation(1, 2), Allocation(1, 2), moves = 2), Stage(Allocation(1, 3), Allocation(1, 3))))

    private fun same(a: Clock, b: Clock) {
        assertEquals(a.side, b.side); assertEquals(a.times, b.times); assertEquals(a.periods, b.periods)
        assertEquals(a.moves, b.moves); assertEquals(a.delay, b.delay); assertEquals(a.warned, b.warned)
        assertEquals(a.history.size, b.history.size)
    }

    // behavior: session.journey
    @Test fun undoAfterStageAndRestartRepeatsTheMoveWithoutDoubleBonus() {
        for (mode in Mode.entries) {
            val ready = control.ready(Clock()).copy(mode = mode).withWarning(Warning.Thirty)
            // Side 0 plays move 1, waits until it is below the threshold, then completes move 2 (stage change).
            val running = ready.press(1, 0).press(0, 100).press(1, 200).at(40_000)
            assertEquals(setOf(0), running.warned)
            val crossed = running.press(0, 40_000)
            assertEquals(listOf(1, 0), crossed.periods)
            val paused = crossed.pause(40_500)
            match.delete()
            SessionStore(match).save(paused)
            var restored = requireNotNull(SessionStore(match).load())
            same(paused, restored)
            // Undo the stage-changing move in both worlds, then play it again in both.
            val undone = paused.undo()
            val undoneRestored = restored.undo()
            same(undone, undoneRestored)
            assertEquals(listOf(0, 0), undoneRestored.periods)
            assertEquals(listOf(1, 1), undoneRestored.moves)
            val again = undone.resume(41_000).press(0, 41_000)
            val againRestored = undoneRestored.resume(41_000).press(0, 41_000)
            same(again, againRestored)
            assertEquals(listOf(1, 0), again.periods)
            assertEquals(listOf(2, 1), again.moves)
            // The stage grant is credited exactly once: the base plus one increment of the new stage.
            val grant = control.stages[1][0]
            assertEquals(undone.times[0] + grant.base + grant.increment(mode), again.times[0])
            // Undone back to the threshold-free past, the warning is gone and may fire once more.
            assertFalse(0 in undone.warned)
        }
    }

    private fun writeV1(vararg controls: Triple<Int, Int, Int>, selected: Int) =
        DataOutputStream(library.outputStream()).use { out ->
            out.writeInt(1); out.writeInt(selected); out.writeInt(controls.size)
            for ((m, s, _) in controls) { out.writeUTF("Moves"); out.writeByte(1); out.write(byteArrayOf(m.toByte(), s.toByte(), m.toByte(), s.toByte(), 0)) }
        }

    // behavior: session.upgrade
    @Test fun removedEntriesStayRemovedAndV1FactoryEntriesComeBackProtected() {
        // Previous build (v1): one factory time and one own time, own selected.
        writeV1(Triple(5, 0, 0), Triple(7, 3, 0), selected = 1)
        val migrated = LibraryStore(library).load()
        assertEquals(1, migrated.custom.size)               // 5+0 maps to the protected factory entry
        assertEquals(Control(7, 3), migrated.selected)
        assertTrue(defaults.any { it.id == "5+0" })
        val id = migrated.custom.single().id
        LibraryStore(library).save(migrated)
        val v2 = LibraryStore(library).load()
        assertEquals(migrated, v2)                           // ids and selection are stable across the rewrite
        // A stale tmp file from an interrupted save never replaces the committed library.
        File(folder.root, "library.bin.tmp").writeBytes(byteArrayOf(0, 0, 0, 2, 1))
        assertEquals(v2, LibraryStore(library).load())
        // An own entry the player removes in v2 is not resurrected by the next load or save.
        val removed = v2.delete(setOf(id))
        LibraryStore(library).save(removed)
        assertEquals(removed, LibraryStore(library).load())
        assertTrue(LibraryStore(library).load().custom.isEmpty())
        assertEquals("5+0", LibraryStore(library).load().active)  // fall back to the protected default
        // Interruption between library and session writes: the saved game keeps its own stages.
        val paused = control.ready(Clock()).press(1, 0).press(0, 100).pause(200)
        SessionStore(match).save(paused)
        LibraryStore(library).save(Library())
        val game = requireNotNull(SessionStore(match).load())
        assertEquals(control.stages, game.stages)
        same(paused, game)
    }
}
