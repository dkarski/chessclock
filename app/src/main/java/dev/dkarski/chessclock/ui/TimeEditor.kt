package dev.dkarski.chessclock.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.mudita.mmd.components.text.TextMMD
import dev.dkarski.chessclock.*
import dev.dkarski.chessclock.R
import dev.dkarski.ink.ui.AppButton
import dev.dkarski.chessclock.ui.components.SecondaryLayout
import androidx.activity.compose.BackHandler

@Composable
internal fun TimeEditor(back: () -> Unit, error: Boolean, save: (Control) -> Unit) {
    var showPresets by rememberSaveable { mutableStateOf(false) }
    var program by rememberSaveable { mutableStateOf(Program()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val current = program.rows[index]
    val multiple = program.rows.size > 1
    val scroll = rememberScrollState()
    var editing by rememberSaveable { mutableStateOf<NumberField?>(null) }
    val field = editing
    if (field != null) {
        val side = when {
            !program.split || field == NumberField.Moves -> ""
            field == NumberField.BottomMinutes || field == NumberField.BottomSeconds -> stringResource(R.string.cc_bottom)
            else -> stringResource(R.string.cc_top)
        }
        val stage = if (multiple) stringResource(R.string.cc_stage) + " " + (index + 1) else ""
        val context = listOf(stage, side).filter { it.isNotEmpty() }.joinToString(" · ")
        NumberEditor(field, current.value(field), context, { editing = null }) { value ->
            program = program.replace(index, current.edit(field, value))
            editing = null
        }
        return
    }
    LaunchedEffect(index) { scroll.scrollTo(0) }
    val up = { if (showPresets) showPresets = false else back() }
    BackHandler(onBack = up)
    val title = stringResource(if (showPresets) R.string.cc_presets else R.string.cc_add)
    SecondaryLayout(title, up) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp).padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (error) TextMMD(stringResource(R.string.cc_error))
            if (showPresets) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ControlGrid(presets, null, false, save)
                }
                return@Column
            }
            if (multiple) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    program.rows.forEachIndexed { i, row ->
                        val title = stringResource(R.string.cc_stage) + " " + (i + 1)
                        val mark = if (row.error == null) "" else " !"
                        Tile("${i+1}$mark", Modifier.weight(1f).semantics { contentDescription = title },
                            index == i, height = 48.dp) { index = i }
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!multiple && !program.split) {
                    Tile(stringResource(R.string.cc_presets), Modifier.fillMaxWidth(), height = 48.dp) {
                        showPresets = true
                    }
                }
                TimeFields(current.time, if (program.split) stringResource(R.string.cc_top) else "",
                    bottom = false) { editing = it }
                current.bottom?.let { bottom ->
                    TimeFields(bottom, stringResource(R.string.cc_bottom), bottom = true) { editing = it }
                }
                current.moves?.let { count ->
                    val moves = stringResource(R.string.cc_moves)
                    Tile("$moves · $count", Modifier.fillMaxWidth(), height = 48.dp) {
                        editing = NumberField.Moves
                    }
                }
                if (multiple) {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (method in Transition.entries) {
                            val label = if (method == Transition.Moves) R.string.cc_by_moves else R.string.cc_by_time
                            Tile(stringResource(label), Modifier.weight(1f).fillMaxHeight(), program.method == method, height = 48.dp) {
                                program = program.copy(method = method)
                            }
                        }
                    }
                }
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (program.rows.size < 5) {
                        Tile(stringResource(R.string.cc_add_stage), Modifier.weight(1f).fillMaxHeight(), height = 48.dp) {
                            program = program.add()
                            index = program.rows.lastIndex - 1
                        }
                    }
                    if (multiple) {
                        Tile(stringResource(R.string.cc_remove_stage), Modifier.weight(1f).fillMaxHeight(), height = 48.dp) {
                            program = program.remove()
                            index = program.rows.lastIndex
                        }
                    }
                }
                SettingsSwitchRow(stringResource(R.string.cc_split), program.split) {
                    program = program.toggle()
                }
            }
            AppButton(stringResource(R.string.cc_set), { save(program.control()) }, enabled = program.invalid < 0)
        }
    }
}

@Composable
private fun TimeFields(value: Draft, side: String, bottom: Boolean, select: (NumberField) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (side.isNotEmpty()) TextMMD(side, modifier = Modifier.width(64.dp), fontSize = 16.sp)
        val min = stringResource(R.string.cc_min)
        val sec = stringResource(R.string.cc_sec)
        Tile("${value.minutes} $min", Modifier.weight(1f).fillMaxHeight().semantics {
            contentDescription = "$side ${value.minutes} $min".trim()
        }, height = 48.dp) { select(if (bottom) NumberField.BottomMinutes else NumberField.Minutes) }
        Tile("${value.seconds} $sec", Modifier.weight(1f).fillMaxHeight().semantics {
            contentDescription = "$side ${value.seconds} $sec".trim()
        }, height = 48.dp) { select(if (bottom) NumberField.BottomSeconds else NumberField.Seconds) }
    }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 600)
@Composable
private fun EditorPreview() = dev.dkarski.chessclock.ui.theme.AppTheme { TimeEditor({}, false, {}) }
