package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class ControlsTest {
    private val pair = Stage(Allocation(180, 60), Allocation(3, 2))
    private val multi = Control(listOf(pair.copy(moves = 40), pair))

    // behavior: controls.library
    @Test fun defaultsAndSelection() {
        val initial = Library()
        assertEquals("1+0 2+1 3+0 3+2 5+0 5+3 10+0 10+5 15+10 30+0 60+0 90+30",
            initial.items.joinToString(" ") { with(it.stages.single().first) { "$minutes+$seconds" } })
        assertEquals(Control(5, 0), initial.selected)
        val added = initial.select(multi)
        assertEquals(multi, added.selected)
        assertEquals(added, added.select(presets.first()).select(multi))
    }

    // behavior: controls.identity
    @Test fun wholeReversalOnly() {
        val saved = Library().select(multi)
        assertEquals(saved, saved.select(multi.reversed()))
        assertEquals(14, saved.select(multi.copy(transition = Transition.Time)).items.size)
        assertEquals(14, saved.select(Control(listOf(multi.stages.first(), multi.reversed().stages.last()))).items.size)
        assertFalse(Control(listOf(Stage(pair.first, pair.first))).asymmetric)
    }

    // behavior: controls.keep
    @Test fun restart() {
        val file = Files.createTempFile("controls", ".bin").toFile()
        try {
            val library = Library().select(multi).remove(presets.first())
            LibraryStore(file).save(library.remove(multi))
            assertEquals(library, LibraryStore(file).load())
            file.writeBytes(byteArrayOf(1))
            assertEquals(Library(), LibraryStore(file).load())
        } finally { file.delete() }
    }

    // behavior: controls.list
    @Test fun order() {
        val single = Control(listOf(pair))
        val symmetric = Control(listOf(Stage(pair.first, moves = 1), Stage(pair.first)))
        val shorter = Control(listOf(Stage(Allocation(6), Allocation(1))))
        val library = Library(listOf(multi, single, symmetric, shorter, Control(5, 0)))
        val sorted = library.sortedControls()
        assertEquals(listOf(Control(5, 0), shorter, single, symmetric, multi), sorted)
        assertEquals(sorted, library.select(single).sortedControls())
    }

    // behavior: controls.summary
    @Test fun fullSummary() {
        assertEquals("Moves\nmoves 40 · Top 180+60  Bottom 3+2\nTop 180+60  Bottom 3+2",
            multi.summary("Moves", "Top", "Bottom", "moves"))
    }

    // behavior: controls.remove
    @Test fun removeOnlyInactive() {
        val last = Library().let { it.items.fold(it) { lib, item -> lib.remove(item) } }
        assertEquals(listOf(last.selected), last.items)
        assertEquals(listOf(multi), last.select(multi).remove(last.selected).items)
    }

    // behavior: controls.input
    @Test fun digitEntry() {
        val minutes = NumberField.Minutes
        assertEquals("0", minutes.normalize(""))
        assertEquals("1", minutes.normalize("0001"))
        assertNull(minutes.normalize("-1"))
        assertNull(minutes.normalize("1234"))
        assertFalse(0 in minutes.range)
        assertTrue(0 in NumberField.Seconds.range)
    }

    // behavior: controls.range
    @Test fun limits() {
        val bad = Draft(181, 65)
        assertEquals("181", NumberField.Minutes.normalize("181"))
        assertEquals("65", NumberField.Seconds.normalize("65"))
        assertNull(NumberField.Seconds.normalize("123"))
        assertEquals("100", NumberField.Moves.normalize("100"))
        assertFalse(100 in NumberField.Moves.range)
        assertEquals(0, bad.error)
        assertEquals(1, bad.copy(minutes = 180).error)
        assertEquals(0, bad.copy(seconds = 60).error)
        assertNull(Draft(180, 60).error)
    }

    // behavior: controls.presets
    @Test fun restoreOne() {
        val lib = Library().remove(presets[0]).remove(presets[1])
        val restored = lib.select(presets[0])
        assertEquals(11, restored.items.size)
        assertEquals(restored, restored.select(presets[0]))
        assertEquals(presets[0], restored.selected)
    }

    // behavior: controls.stages
    @Test fun finalStage() {
        val two = Program().add()
        assertEquals(listOf(40, null), two.rows.map { it.moves })
        assertEquals(Program(), two.copy(method = Transition.Time).remove())
    }

    // behavior: controls.limits
    @Test fun moveBounds() {
        val five = Program().add().add().add().add()
        assertEquals(5, five.add().control().stages.size)
        for (i in 0..3) for (value in listOf(0, 1, 99, 100)) {
            val changed = five.replace(i, PeriodDraft(moves = value))
            assertEquals(if (value in 1..99) -1 else i, changed.invalid)
        }
        assertNull(five.rows.last().moves)
    }

    // behavior: controls.transition
    @Test fun stagesPersist() {
        val initial = Program().add()
        assertEquals(Transition.Moves, initial.method)
        val invalid = initial.replace(1, PeriodDraft(Draft(1, 65)))
        assertEquals(1, invalid.invalid)
        assertEquals(1, invalid.rows[1].error)
        val choice = initial.copy(method = Transition.Time).replace(1, PeriodDraft(Draft(2, 5))).control()
        val file = Files.createTempFile("stages", ".bin").toFile()
        try {
            LibraryStore(file).save(Library().select(choice))
            val restored = LibraryStore(file).load().selected.ready(Clock())
            assertEquals(Transition.Time, restored.transition)
            assertEquals(listOf(Stage(Allocation(5), moves = 40), Stage(Allocation(2, 5))), restored.stages)
        } finally { file.delete() }
    }

    // behavior: controls.asymmetry
    @Test fun splitAll() {
        val base = Program().add().copy(method = Transition.Time).replace(1, PeriodDraft(Draft(10, 4)))
        val split = base.toggle()
        assertEquals(4, split.rows[1].copy(bottom = Draft(2, 65)).error)
        assertTrue(split.rows.all { it.time == it.bottom })
        val edited = split.replace(1, split.rows[1].edit(NumberField.BottomSeconds, 8)).control()
        assertEquals(Stage(Allocation(10, 4), Allocation(10, 8)), edited.stages[1])
        assertEquals(40, edited.stages.first().moves)
        assertEquals(Transition.Time, edited.transition)
    }

    // behavior: controls.symmetric
    @Test fun restoreOriginal() {
        val base = Program(listOf(PeriodDraft(Draft(8, 3)))).toggle().add().add().remove()
        val edited = base.replace(0, base.rows[0].edit(NumberField.Minutes, 9).edit(NumberField.Moves, 1))
            .replace(1, base.rows[1].edit(NumberField.BottomMinutes, 7))
        assertEquals(listOf(Stage(Allocation(8, 3), moves = 1), Stage(Allocation(5))),
            edited.toggle().control().stages)
    }

    // behavior: controls.orientation
    @Test fun retainFaces() {
        val library = Library().select(multi).select(Control(5, 0)).select(multi.reversed())
        val clock = library.selected.ready(Clock())
        assertEquals(listOf(181 * 60000L, 182000L), clock.times)
        assertEquals(clock.times, Match(clock).resetConfirmed().clock.times)
    }

    // behavior: controls.edit
    @Test fun saveOnlyChosenField() {
        val initial = Program().add().toggle()
        for (field in NumberField.entries) {
            val row = initial.rows.first()
            val updated = initial.replace(0, row.edit(field, 12))
            for (other in NumberField.entries) {
                assertEquals(if (field == other) 12 else row.value(other), updated.rows.first().value(other))
            }
            assertEquals(initial.rows.last(), updated.rows.last())
            assertEquals(Program().add().toggle(), initial)
            assertTrue(runCatching { row.edit(field, field.range.last + 1) }.isFailure)
        }
    }

    // behavior: controls.stages
    @Test fun removingPeriodsKeepsOutgoingThresholdsAndClearsTheNewLast() {
        val program = Program(listOf(PeriodDraft(Draft(10), 30), PeriodDraft(Draft(20), 15),
            PeriodDraft(Draft(5), 10), PeriodDraft(Draft(1))), Transition.Time).toggle()
        val two = program.without(setOf(1, 3))
        assertEquals(listOf(10, 5), two.rows.map { it.time.minutes })
        assertEquals(listOf(30, null), two.rows.map { it.moves })
        assertEquals(Transition.Time, two.control().transition)
        val one = program.without(setOf(0, 2, 3))
        assertEquals(Program(listOf(PeriodDraft(Draft(20)).split())), one)
        assertEquals(Program(), program.without(program.rows.indices.toSet()))
        assertEquals(program, program.without(emptySet()))
    }
}
