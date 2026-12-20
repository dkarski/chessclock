package dev.dkarski.chessclock.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.material3.MaterialTheme
import com.mudita.mmd.components.text.TextMMD
import dev.dkarski.chessclock.*
import dev.dkarski.chessclock.R
import dev.dkarski.ink.ui.AppButton
import dev.dkarski.chessclock.ui.components.SecondaryLayout
import dev.dkarski.chessclock.ui.components.HeaderOutlinedButton
import dev.dkarski.chessclock.ui.components.HeaderButton
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal fun Tile(label: String, modifier: Modifier, active: Boolean = false,
                  enabled: Boolean = true, height: Dp = 60.dp, click: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background
    val shape = RoundedCornerShape(8.dp)
    Box(modifier.heightIn(min = height).border(2.dp, ink, shape)
        .background(if (active) ink else paper, shape)
        .semantics { if (active) selected = true }
        .clickable(interactionSource = null, indication = null, enabled = enabled,
            role = Role.Button, onClick = click).padding(6.dp), contentAlignment = Alignment.Center) {
        TextMMD(label, fontSize = 18.sp, color = if (active) paper else ink)
    }
}

@Composable
internal fun ControlList(session: Session, back: () -> Unit, home: () -> Unit) {
    var deleting by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    fun applyControl(value: Control, remove: Boolean) {
        session.change(value, remove) { saved ->
            error = !saved
            if (saved && !remove) home()
        }
    }
    if (editing) {
        TimeEditor({ editing = false }, error, session.state.value.clock.mode) { value ->
            applyControl(value, false)
        }
        return
    }
    val library = session.library
    val up = { if (deleting) deleting = false else back() }
    BackHandler(enabled = deleting, onBack = up)
    val title = when {
        deleting -> R.string.cc_removing
        LocalConfiguration.current.screenWidthDp < 350 -> R.string.cc_times
        else -> R.string.clock_control
    }
    SecondaryLayout(stringResource(title), up, actions = {
        if (deleting) HeaderButton(stringResource(R.string.cc_finish), { deleting = false })
        else HeaderOutlinedButton(stringResource(R.string.cc_remove)) { deleting = true }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp).padding(top = 10.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val sorted = remember(library.items) { library.sortedControls() }
                ControlGrid(sorted.takeWhile { it.group == 0 }, library.selected, deleting) {
                    applyControl(it, deleting)
                }
                for (item in sorted.dropWhile { it.group == 0 }) {
                    val method = stringResource(if (item.transition == Transition.Moves) R.string.cc_by_moves else R.string.cc_by_time)
                    val label = item.summary(method, stringResource(R.string.cc_top),
                        stringResource(R.string.cc_bottom), stringResource(R.string.cc_moves))
                    val active = item == library.selected
                    Tile(if (deleting && !active) stringResource(R.string.cc_remove) + " · " + label else label,
                        Modifier.fillMaxWidth(), active, !active || !deleting) {
                        applyControl(item, deleting)
                    }
                }
            }
            if (error) TextMMD(stringResource(R.string.cc_error))
            if (!deleting) {
                AppButton(stringResource(R.string.cc_add), { editing = true },
                    Modifier.fillMaxWidth().padding(vertical = 10.dp))
            }
        }
    }
}

@Composable
internal fun ControlGrid(items: List<Control>, current: Control?, deleting: Boolean, click: (Control) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in items.chunked(3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (item in row) {
                    val active = current == item
                    val label = item.stages.first().first.label()
                    val remove = stringResource(R.string.cc_remove)
                    val description = if (deleting && !active) "$remove $label" else label
                    Tile(if (deleting && !active) "× $label" else label,
                        Modifier.weight(1f).semantics { contentDescription = description },
                        active, !active || !deleting) { click(item) }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
