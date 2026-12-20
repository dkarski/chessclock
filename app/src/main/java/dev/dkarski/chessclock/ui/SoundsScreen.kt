package dev.dkarski.chessclock.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.text.TextMMD
import dev.dkarski.chessclock.R
import dev.dkarski.chessclock.data.EndTone
import dev.dkarski.chessclock.data.MoveTone
import dev.dkarski.ink.ui.DottedDivider

/** The unsaved pair chosen on the listening screen. Back drops it; Done saves it. */
internal data class ToneDraft(val move: MoveTone, val end: EndTone)

/**
 * Listening screen: a tap selects a sample and, with sound on, plays it; tapping the selected one plays it again.
 * Done stays pinned at the bottom while only the samples scroll.
 */
@Composable
internal fun SoundsScreen(
    draft: ToneDraft,
    onMove: (MoveTone) -> Unit,
    onEnd: (EndTone) -> Unit,
    onDone: () -> Unit,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(),
) {
    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp).selectableGroup()) {
            TextMMD(stringResource(R.string.tone_move), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            DottedDivider()
            for (tone in MoveTone.entries) {
                RadioSettingRow(stringResource(tone.label), tone == draft.move) { onMove(tone) }
            }
            Spacer(Modifier.height(24.dp))
            TextMMD(stringResource(R.string.tone_end), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            DottedDivider()
            for (tone in EndTone.entries) {
                RadioSettingRow(stringResource(tone.label), tone == draft.end) { onEnd(tone) }
            }
        }
        ButtonMMD(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(16.dp).height(64.dp)) {
            TextMMD(stringResource(R.string.cc_done))
        }
    }
}
