package dev.dkarski.chessclock

/** What the player should notice. End outranks Move, Move outranks Warning when they land together. */
enum class Cue { Move, Warning, End }

/**
 * The cue for a change between two views of the same game, or null. Only accepted events differ: a rejected touch,
 * pause, resume, undo, reset and a stage change leave nothing to report. A new warned side means a warning only
 * while running, so undo (which shrinks the set) and a restored game are silent.
 */
fun cue(before: Clock, after: Clock): Cue? = when {
    after.phase == Phase.End && before.phase == Phase.Running -> Cue.End
    after.phase == Phase.Running && before.phase == Phase.Ready -> Cue.Move
    after.phase == Phase.Running && before.phase == Phase.Running && after.side != before.side -> Cue.Move
    after.phase == Phase.Running && before.phase == Phase.Running && (after.warned - before.warned).isNotEmpty() -> Cue.Warning
    else -> null
}

/** Sound and vibration are independent preferences; the speaker on the pause bar changes only sound. */
data class Delivery(val play: Boolean, val vibrate: Boolean)

fun delivery(sound: Boolean, vibration: Boolean) = Delivery(sound, vibration)
