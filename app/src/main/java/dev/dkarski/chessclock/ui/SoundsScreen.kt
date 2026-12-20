package dev.dkarski.chessclock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.text.TextMMD
import dev.dkarski.chessclock.R
import dev.dkarski.chessclock.data.EndTone
import dev.dkarski.chessclock.data.MoveTone
import com.mudita.mmd.components.buttons.ButtonMMD
import dev.dkarski.ink.ui.DottedDivider

/** The unsaved pair chosen on the listening screen. Back drops it; Done saves it. */
internal data class ToneDraft(val move: MoveTone, val end: EndTone)

private val TileHeight = 56.dp

/**
 * Listening screen (layout of prototype APK 04a): the sound switch, then the samples as tiles in two columns on one
 * page. A tap selects a tile and, with sound on, plays it; tapping the chosen one plays it again. Done stays pinned.
 */
@Composable
internal fun SoundsScreen(
    draft: ToneDraft,
    sound: Boolean,
    onSound: (Boolean) -> Unit,
    onMove: (MoveTone) -> Unit,
    onEnd: (EndTone) -> Unit,
    onDone: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 16.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsSwitchRow(stringResource(R.string.cc_sound), sound, onSound)
            DottedDivider()
            TextMMD(stringResource(R.string.tone_move), fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Tiles(MoveTone.entries, draft.move, { stringResource(it.label) }, onMove)
            TextMMD(stringResource(R.string.tone_end), fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Tiles(EndTone.entries, draft.end, { stringResource(it.label) }, onEnd)
        }
        ButtonMMD(onClick = onDone, modifier = Modifier.padding(top = 12.dp, bottom = 16.dp).fillMaxWidth().height(TileHeight)) {
            TextMMD(stringResource(R.string.cc_done), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun <T> Tiles(items: List<T>, chosen: T, label: @Composable (T) -> String, onChoose: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (item in pair) Tile(label(item), Modifier.weight(1f), item == chosen) { onChoose(item) }
            }
        }
    }
}

@Composable
private fun Tile(text: String, modifier: Modifier, chosen: Boolean, click: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.heightIn(min = TileHeight).border(2.dp, Color.Black, shape)
            .background(if (chosen) Color.Black else Color.White, shape)
            .semantics { selected = chosen }
            .clickable(interactionSource = null, indication = null, role = Role.RadioButton, onClick = click),
        contentAlignment = Alignment.Center,
    ) {
        TextMMD(text, color = if (chosen) Color.White else Color.Black, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}
