package dev.dkarski.chessclock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.text.TextMMD
import dev.dkarski.chessclock.Clock
import dev.dkarski.chessclock.Phase
import dev.dkarski.chessclock.R
import dev.dkarski.chessclock.data.Highlight

internal fun Highlight.label() = when (this) {
    Highlight.Line -> R.string.cc_hl_line
    Highlight.Frame -> R.string.cc_hl_frame
    Highlight.Inverse -> R.string.cc_hl_inverse
}

/** Arrows wrap around the three styles. */
internal fun Highlight.step(by: Int) = Highlight.entries[(ordinal + by).mod(Highlight.entries.size)]

/** The side that carries the mark in the preview: the one that resumes on pause, otherwise the bottom one. */
internal fun previewSide(clock: Clock) = if (clock.phase == Phase.Paused) clock.side else 1

/**
 * Full-screen preview of the real faces. The arrows change the style, the marked face stays in place, the middle
 * confirms. Back leaves without saving; the caller owns the draft.
 */
@Composable
internal fun HighlightPreview(clock: Clock, draft: Highlight, onDraft: (Highlight) -> Unit, onConfirm: () -> Unit) {
    val label = stringResource(draft.label())
    val confirm = stringResource(R.string.cc_confirm)
    val marked = previewSide(clock)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
        val bar = barHeight(maxWidth)
        Column {
            for (i in 0..1) {
                Face(clock, 0, i, null, null, Modifier.weight(1f).fillMaxWidth(), draft, i == marked, bar / 2, preview = true)
            }
        }
        Row(Modifier.fillMaxWidth().height(bar).background(Color.White).border(2.dp, Color.Black),
            verticalAlignment = Alignment.CenterVertically) {
            val slot = Modifier.width(72.dp).fillMaxHeight()
            Step(R.drawable.ic_chevron_right, R.string.cc_prev, slot.rotate(180f)) {
                onDraft(draft.step(-1))
            }
            Row(Modifier.weight(1f).height(48.dp).border(BorderStroke(2.dp, Color.Black), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp)
                .semantics { contentDescription = "$label, $confirm"; liveRegion = LiveRegionMode.Polite }
                .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onConfirm),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                TextMMD(label, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Icon(painterResource(R.drawable.clock_done), null, Modifier.size(22.dp))
            }
            Step(R.drawable.ic_chevron_right, R.string.cc_next, slot) {
                onDraft(draft.step(1))
            }
        }
    }
}

@Composable
private fun Step(icon: Int, description: Int, modifier: Modifier, click: () -> Unit) {
    Box(modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = click),
        contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), stringResource(description), Modifier.size(28.dp), tint = Color.Black)
    }
}
