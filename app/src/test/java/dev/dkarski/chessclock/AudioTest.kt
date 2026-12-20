package dev.dkarski.chessclock

import dev.dkarski.chessclock.data.EndTone
import dev.dkarski.chessclock.data.MoveTone
import dev.dkarski.chessclock.data.TonePair
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

class AudioTest {
    private val running = Clock(5).press(1, 0)

    // behavior: audio.preview
    @Test fun defaultsAndFallbacks() {
        assertEquals(TonePair(MoveTone.Wood, EndTone.Falling), TonePair.parse(null, null))
        assertEquals(TonePair(MoveTone.Wood, EndTone.Falling), TonePair.parse("Gone", "Gone"))
        assertEquals(TonePair(MoveTone.Knock, EndTone.Double), TonePair.parse("Knock", "Double"))
        assertEquals(4, MoveTone.entries.size)
        assertEquals(2, EndTone.entries.size)
    }

    // behavior: audio.save
    @Test fun savedPairRoundTripsForEveryChoice() {
        for (move in MoveTone.entries) for (end in EndTone.entries) {
            assertEquals(TonePair(move, end), TonePair.parse(move.name, end.name))
        }
        // The draft is a separate value: replacing it never touches the saved pair.
        val saved = TonePair()
        val draft = saved.copy(move = MoveTone.Felt)
        assertEquals(MoveTone.Wood, saved.move)
        assertNotEquals(saved, draft)
    }

    // behavior: audio.preview
    @Test fun sixSamplesMatchTheRecordedSources() {
        val sums = mapOf(
            "wood" to "dbeedab3ec476b5f62a5e961606802a0fbafce20febf253bbce7b70e757d3262",
            "tick" to "137dd0ebbe26050814856dc9e1f825fbbbde7843a8e67b252f916693fa24bfc1",
            "felt" to "8a800e37ab896aef444d6783044fb88ea3b959247965cefde72a907042f0accd",
            "knock" to "8095210ad1751aac42e577e6cbae2cf4fe70037914e4d1d8a4e0460cc1da0204",
            "flag" to "cd4c60d9b97fac73b910eb61c34adbb094acd424bbe0236efd4fc1b653206b9f",
            "pair" to "605d2fec0a443a1d3e39146d9bda9a97879628f14e3fb4017bcde54a866bcc26",
            "warn" to "b8251c0e4f51487e552c3bbd3dba6f2ac2addc42af609e38e4873e07c52f2011",
        )
        for ((name, sum) in sums) {
            val file = File("src/main/res/raw/$name.wav")
            assertTrue("$name missing", file.exists())
            val hash = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
            assertEquals(name, sum, hash)
        }
    }

    // behavior: audio.feedback
    @Test fun acceptedEventsProduceCues() {
        assertEquals(Cue.Move, cue(Clock(5), running))
        assertEquals(Cue.Move, cue(running, running.press(0, 1000)))
        val paused = running.pause(2000)
        assertNull(cue(running, paused))
        assertNull(cue(paused, paused.resume(3000)))
        assertNull(cue(paused, paused.withWarning(Warning.Ten)))
        val ended = running.at(10_000_000)
        assertEquals(Cue.End, cue(running, ended))
    }

    // behavior: audio.feedback
    @Test fun rejectedTouchesAndUndoAreSilent() {
        // The inactive side is ignored and the clock is unchanged.
        assertNull(cue(running, running.press(1, 500)))
        val moved = running.press(0, 1000).pause(1500)
        assertNull(cue(moved, moved.undo()))
        assertNull(cue(Clock(5), Clock(5)))
        // Pressing while paused is rejected too.
        assertNull(cue(moved, moved.press(1, 2000)))
    }

    // behavior: audio.feedback
    @Test fun fourCombinationsStayIndependent() {
        for (sound in listOf(true, false)) for (vibration in listOf(true, false)) {
            assertEquals(Delivery(sound, vibration), delivery(sound, vibration))
        }
    }

    // behavior: audio.warning
    @Test fun warningIsOnceAndNeverEndOrMove() {
        val start = Clock(1).withWarning(Warning.Thirty).press(1, 0)
        val before = start.at(29_000)
        assertNull(cue(start, before))
        val after = start.at(30_001)
        assertEquals(Cue.Warning, cue(before, after))
        // Already warned: a later projection changes nothing.
        assertNull(cue(after, start.at(40_000)))
        assertEquals(Cue.End, cue(after, start.at(70_000)))
    }

    // behavior: audio.warning
    @Test fun offThresholdAndStageChangeStaySilent() {
        val plain = Clock(1).press(1, 0)
        assertNull(cue(plain.at(10_000), plain.at(59_000)))
        val staged = Clock(listOf(Stage(Allocation(1), moves = null), Stage(Allocation(2))), Mode.Fischer,
            transition = Transition.Time).withWarning(Warning.Ten).press(1, 0)
        val crossed = staged.at(60_500)
        assertNotEquals(Phase.End, crossed.phase)
        assertNotEquals(Cue.End, cue(staged.at(59_000), crossed))
    }

    // behavior: audio.warning
    @Test fun thresholdChangesOnPauseButNotWhileRunning() {
        assertSame(running, running.withWarning(Warning.Five))
        val paused = running.pause(100)
        assertEquals(Warning.Minute, paused.withWarning(Warning.Minute).warning)
        val match = Match(paused)
        assertEquals(Warning.Five, match.withWarning(Warning.Five).clock.warning)
        assertSame(Match(running).let { it }.clock.phase, Phase.Running)
    }

    // behavior: app.privacy
    @Test fun manifestDeclaresNoPermissionsAndNoBackup() {
        val manifest = File("src/main/AndroidManifest.xml").readText().replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertFalse(manifest.contains("uses-permission"))
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        // The only intent query is the e-mail check; nothing is fetched from a network.
        assertEquals(1, Regex("<intent>").findAll(manifest).count())
        assertTrue(manifest.contains("mailto"))
    }

    // behavior: app.about
    @Test fun contactIsConfiguredAndOptional() {
        assertTrue(AppConfig.DEVELOPER_EMAIL.contains("@"))
        assertTrue(AppConfig.SUPPORT_URL.startsWith("https://"))
        assertTrue(AppConfig.DEVELOPER_NAME.isNotBlank())
    }
}
