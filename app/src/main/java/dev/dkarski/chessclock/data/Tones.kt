package dev.dkarski.chessclock.data

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import dev.dkarski.chessclock.R

/** The six samples of APK 04a plus the one fixed warning tone. Defaults are Wood and Falling. */
enum class MoveTone(@RawRes val raw: Int, @StringRes val label: Int) {
    Wood(R.raw.wood, R.string.tone_wood),
    Click(R.raw.tick, R.string.tone_click),
    Felt(R.raw.felt, R.string.tone_felt),
    Knock(R.raw.knock, R.string.tone_knock),
}

enum class EndTone(@RawRes val raw: Int, @StringRes val label: Int) {
    Falling(R.raw.flag, R.string.tone_falling),
    Double(R.raw.pair, R.string.tone_double),
}

val WARNING_RAW = R.raw.warn

/** The saved pair. Unknown or missing names fall back to the defaults. */
data class TonePair(val move: MoveTone = MoveTone.Wood, val end: EndTone = EndTone.Falling) {
    companion object {
        fun parse(move: String?, end: String?) = TonePair(
            MoveTone.entries.firstOrNull { it.name == move } ?: MoveTone.Wood,
            EndTone.entries.firstOrNull { it.name == end } ?: EndTone.Falling,
        )
    }
}
