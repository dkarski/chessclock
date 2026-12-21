package dev.dkarski.chessclock

import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class ControlsTest {
    private val pair = Stage(Allocation(180, 60), Allocation(3, 2))
    private val multi = Control(listOf(pair.copy(moves = 40), pair))

    // behavior: controls.library
    @Test fun defaultsAndSelection() {
        val library = Library()
        assertEquals(23, defaults.size)
        assertEquals(defaults.size, defaults.distinctBy { it.id }.size)
        assertEquals(Control(5, 0), library.selected)
        assertTrue(library.custom.isEmpty())
        assertEquals(listOf(3, 6, 6, 8), defaults.groupBy { it.group }.values.map { it.size })
        assertEquals("1+0 1+1 2+1 3+0 3+2 5+0 5+1 5+3 5+5 10+0 10+5 15+0 15+10 25+10 30+0 60+0 60+30 90+0 90+30 120+0 120+30",
            defaults.take(21).joinToString(" ") { it.control.stages.single().first.label() })
    }

    // behavior: controls.summary
    @Test fun simpleSummary() {
        assertEquals(Caption("5+0", ""), Entry("a", Control(5, 0)).display())
        assertEquals(Caption("Club", "5+0"), Entry("a", Control(5, 0), "Club").display())
        assertEquals(Caption("180+60 / 3+2", "Top / Bottom"), Entry("a", Control(listOf(pair))).display())
    }

    // behavior: controls.identity
    @Test fun wholeReversalOnly() {
        val saved = Library().put(null, multi, "Liga")
        assertEquals(saved, saved.put(null, multi.reversed(), "Liga"))
        assertEquals(2, saved.put(null, multi, "Klub").custom.size)
        assertEquals(2, saved.put(null, Control(listOf(pair, pair), Transition.Time), "Liga").custom.size)
        assertEquals(2, saved.put(null, Control(listOf(multi.stages.first(), multi.reversed().stages.last())), "Liga").custom.size)
        assertFalse(Control(listOf(Stage(pair.first, pair.first))).asymmetric)
    }

    // behavior: controls.keep
    @Test fun restart() {
        val file = Files.createTempFile("controls", ".bin").toFile()
        try {
            val library = Library().put(null, multi, "  Łódź  ").put(null, Control(5, 0), "")
            assertEquals("Łódź", library.custom.last().name)
            val edited = library.put(library.active, Control(8, 2), "Partia")
            assertEquals(library.active, edited.active)
            assertEquals(Control(8, 2), edited.selected)
            val saved = edited.delete(setOf(edited.custom.last().id))
            LibraryStore(file).save(saved)
            assertEquals(saved, LibraryStore(file).load())
            file.writeBytes(byteArrayOf(1))
            assertEquals(Library(), LibraryStore(file).load())
        } finally { file.delete() }
    }

    // behavior: controls.list
    @Test fun customFirstAndViewAfterAdd() {
        assertEquals(CollectionView.All, CollectionView.All.afterAdd())
        for (view in CollectionView.entries.drop(1)) assertEquals(CollectionView.Custom, view.afterAdd())
        val library = Library().put(null, multi, "").put(null, Control(5, 0), "")
        assertEquals(library.active, library.items.first().id)
        assertEquals(defaults, library.items.drop(2))
        assertEquals(library.custom, library.choose("swiss").custom)
    }

    private fun Entry.display() = caption("${control.stages.size} stages",
        if (control.transition == Transition.Time) "Time" else "Moves", "Unequal", "Top / Bottom")

    // behavior: controls.summary
    @Test fun compactSummary() {
        assertEquals(Caption("180+60 / 3+2", "2 stages · Moves"), Entry("a", multi).display())
        assertEquals(Caption("Liga", "Unequal · 2 stages"), Entry("a", multi, "Liga").display())
        assertEquals(Caption("Grand Swiss 2025", "100+30 · 3 stages"), defaults.single { it.id == "swiss" }.display())
        assertEquals(multi, multi.toProgram().control())
    }

    // behavior: controls.remove
    @Test fun onlyCustomCanBeManaged() {
        val library = Library().put(null, multi, "A").put(null, Control(5, 0), "B")
        assertThrows(IllegalArgumentException::class.java) { library.put("cup", multi, "") }
        assertEquals(library, library.delete(defaults.map { it.id }.toSet()))
        assertEquals(library, library.delete(emptySet()))
        assertEquals("5+0", library.delete(setOf(library.active)).active)
        assertEquals(Library(), library.delete(library.custom.map { it.id }.toSet()))
        assertEquals("swiss", library.choose("swiss").delete(setOf(library.active)).active)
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
        assertFalse(bad.isValid)
        assertFalse(bad.copy(minutes = 180).isValid)
        assertFalse(bad.copy(seconds = 60).isValid)
        assertTrue(Draft(180, 60).isValid)
    }

    // behavior: controls.presets
    @Test fun templatesRoundTripWithoutChangingBuiltIns() {
        for (entry in defaults) assertEquals(entry.control, entry.control.toProgram().control())
        assertEquals(listOf("cup", "swiss"), defaults.filter { it.control.stages.size > 1 }.map { it.id })
        assertTrue(defaults.takeLast(2).all { it.group == CollectionView.Classical })
        val swiss = Library().choose("swiss").selected
        assertEquals(listOf(40, 20, null), swiss.stages.map { it.moves })
        assertEquals(listOf(100, 50, 15), swiss.stages.map { it.first.minutes })
        val cup = Library().choose("cup").selected
        assertEquals(listOf(40, null), cup.stages.map { it.moves })
        assertEquals(listOf(90, 30), cup.stages.map { it.first.minutes })
        assertTrue((swiss.stages + cup.stages).all { it.first.seconds == 30 })
    }

    // behavior: controls.stages
    @Test fun finalStage() {
        val two = Program().add()
        assertEquals(listOf(40, null), two.rows.map { it.moves })
        assertEquals(Program(), two.timed().remove())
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
        assertFalse(invalid.rows[1].isValid)
        val choice = initial.timed().replace(1, PeriodDraft(Draft(2, 5))).control()
        val file = Files.createTempFile("stages", ".bin").toFile()
        try {
            LibraryStore(file).save(Library().put(null, choice, ""))
            val restored = LibraryStore(file).load().selected.ready(Clock())
            assertEquals(Transition.Time, restored.transition)
            assertEquals(listOf(Stage(Allocation(5)), Stage(Allocation(2, 5))), restored.stages)
        } finally { file.delete() }
    }

    // behavior: controls.asymmetry
    @Test fun splitAll() {
        val base = Program().add().timed().replace(1, PeriodDraft(Draft(10, 4)))
        val split = base.toggle()
        assertFalse(split.rows[1].copy(bottom = Draft(2, 65)).isValid)
        assertTrue(split.rows.all { it.time == it.bottom })
        val edited = split.replace(1, split.rows[1].edit(NumberField.BottomSeconds, 8)).control()
        assertEquals(Stage(Allocation(10, 4), Allocation(10, 8)), edited.stages[1])
        assertNull(edited.stages.first().moves)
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
        val library = Library().put(null, multi, "").choose("5+0").put(null, multi.reversed(), "")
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
            PeriodDraft(Draft(5), 10), PeriodDraft(Draft(1)))).toggle()
        val two = program.without(setOf(1, 3))
        assertEquals(listOf(10, 5), two.rows.map { it.time.minutes })
        assertEquals(listOf(30, null), two.rows.map { it.moves })
        assertEquals(Transition.Moves, two.control().transition)
        val one = program.without(setOf(0, 2, 3))
        assertEquals(Program(listOf(PeriodDraft(Draft(20)).split())), one)
        assertEquals(Program(), program.without(program.rows.indices.toSet()))
        assertEquals(program, program.without(emptySet()))
    }

    // behavior: controls.transition
    @Test fun switchBothWaysAndReopen() {
        val original = Program().add().add().add().add().toggle()
        val timed = original.withTransitions(original.timed())
        assertTrue(timed.rows.all { it.moves == null })
        assertTrue(timed.add().control().stages.all { it.moves == null })
        assertThrows(IllegalArgumentException::class.java) { original.control().copy(transition = Transition.Time) }
        var pending = timed.copy(method = Transition.Moves)
        for (i in 0..3) {
            assertEquals(i, pending.invalid)
            assertThrows(IllegalArgumentException::class.java) { pending.control() }
            pending = pending.replace(i, pending.rows[i].edit(NumberField.Moves, 10 + i))
        }
        val converted = timed.withTransitions(pending)
        assertEquals(-1, converted.invalid)
        val file = Files.createTempFile("transition", ".bin").toFile()
        try {
            var library = Library()
            for (p in listOf(timed, converted, timed)) {
                LibraryStore(file).save(library.put(null, p.control(), ""))
                library = LibraryStore(file).load()
                assertEquals(p.control(), library.selected)
                assertEquals(p.rows.map { it.moves }, library.selected.stages.map { it.moves })
            }
            assertEquals(defaults.size + 2, library.items.size)
        } finally { file.delete() }
    }

    // behavior: controls.keep
    @Test fun legacyTimedTargetsMergeWithoutLosingSelection() {
        val file = Files.createTempFile("legacy", ".bin").toFile()
        try {
            java.io.DataOutputStream(file.outputStream()).use { out ->
                out.writeInt(1); out.writeInt(2); out.writeInt(3)
                for (n in listOf(0, 20, 40)) {
                    out.writeUTF(if (n == 0) "Moves" else "Time")
                    out.writeByte(if (n == 0) 1 else 2)
                    out.write(byteArrayOf(5, 0, 5, 0, n.toByte()))
                    if (n > 0) out.write(byteArrayOf(2, 1, 2, 1, 0))
                }
            }
            val library = LibraryStore(file).load()
            assertEquals(1, library.custom.size)
            assertEquals(Transition.Time, library.selected.transition)
            assertTrue(library.selected.stages.all { it.moves == null })
            assertEquals(Caption("5+0", "2 stages · Time"), Entry("a", library.selected).display())
            LibraryStore(file).save(library)
            assertEquals(library, LibraryStore(file).load())
        } finally { file.delete() }
    }

    // behavior: controls.keep
    @Test fun newlyBuiltInTimesRemainEditableWhenMigratingCustomEntries() {
        val file = Files.createTempFile("old-library", ".bin").toFile()
        try {
            java.io.DataOutputStream(file.outputStream()).use { out ->
                out.writeInt(1); out.writeInt(0); out.writeInt(1)
                out.writeUTF("Moves"); out.writeByte(1)
                out.write(byteArrayOf(120, 30, 120, 30, 0))
            }
            val library = LibraryStore(file).load()
            assertEquals(Control(120, 30), library.custom.single().control)
            assertEquals(library.custom.single().id, library.active)
            assertEquals(Control(120, 30), library.delete(setOf(library.active)).choose("120+30").selected)
        } finally { file.delete() }
    }
}
