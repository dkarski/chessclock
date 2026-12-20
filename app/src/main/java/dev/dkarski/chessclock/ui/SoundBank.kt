package dev.dkarski.chessclock.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.dkarski.chessclock.Cue
import dev.dkarski.chessclock.data.EndTone
import dev.dkarski.chessclock.data.MoveTone
import dev.dkarski.chessclock.data.WARNING_RAW

/** Short samples held in a SoundPool. Playing before a sample has loaded is silently skipped. */
internal class SoundBank(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val ids = HashMap<Int, Int>()
    private val ready = HashSet<Int>()

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) ready += id }
        val raws = MoveTone.entries.map { it.raw } + EndTone.entries.map { it.raw } + WARNING_RAW
        for (raw in raws) ids[raw] = pool.load(context, raw, 1)
    }

    fun play(raw: Int) {
        val id = ids[raw] ?: return
        if (id in ready) pool.play(id, 1f, 1f, 1, 0, 1f)
    }

    fun play(cue: Cue, move: MoveTone, end: EndTone) = play(when (cue) {
        Cue.Move -> move.raw
        Cue.End -> end.raw
        Cue.Warning -> WARNING_RAW
    })

    fun release() = pool.release()
}

@Composable
internal fun rememberSoundBank(): SoundBank {
    val context = LocalContext.current.applicationContext
    val bank = remember(context) { SoundBank(context) }
    DisposableEffect(bank) { onDispose { bank.release() } }
    return bank
}
