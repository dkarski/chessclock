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
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal fun TimeEditor(back: () -> Unit, error: Boolean, save: (Control) -> Unit) {
    var showPresets by rememberSaveable { mutableStateOf(false) }
    var program by rememberSaveable { mutableStateOf(Program()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val current = program.rows[index]
    val compact = LocalConfiguration.current.screenHeightDp < 550
    val multiple = program.rows.size > 1
    val scroll = rememberScrollState()
    var field by rememberSaveable { mutableIntStateOf(0) }
    var replace by rememberSaveable { mutableStateOf(true) }
    fun focus(stage: Int, target: Int = 0) {
        index = stage
        field = target
        replace = true
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    LaunchedEffect(index, multiple, program.split, field, compact, current.error) {
        val offset = when {
            field == 2 && program.split && compact -> 54.dp
            field >= 3 && compact && current.bottom?.error != null -> 24.dp
            else -> 0.dp
        }
        scroll.scrollTo(with(density) { offset.roundToPx() })
    }
    val up = { if (showPresets) showPresets = false else back() }
    BackHandler(onBack = up)
    val title = stringResource(if (showPresets) R.string.cc_presets else R.string.cc_add)
    SecondaryLayout(title, up) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp).padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            index == i, height = 48.dp) { focus(i, row.error ?: 0) }
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!multiple && !program.split) {
                    Tile(stringResource(R.string.cc_presets), Modifier.fillMaxWidth(), height = 48.dp) {
                        showPresets = true
                    }
                }
                TimeFields(current.time, if (program.split) stringResource(R.string.cc_top) else "",
                    0, field) { focus(index, it) }
                current.bottom?.let {
                    TimeFields(it, stringResource(R.string.cc_bottom), 3, field) { target -> focus(index, target) }
                }
                current.moves?.let { count ->
                    val range = if (count !in 1..99) " 1–99" else ""
                    val moves = stringResource(R.string.cc_moves)
                    Tile("$moves · $count$range", Modifier.fillMaxWidth(), field == 2, height = 48.dp) {
                        focus(index, 2)
                    }
                }
                if (multiple) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (method in Transition.entries) {
                            val label = if (method == Transition.Moves) R.string.cc_by_moves else R.string.cc_by_time
                            Tile(stringResource(label), Modifier.weight(1f), program.method == method, height = 48.dp) {
                                program = program.copy(method = method)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (program.rows.size < 5) {
                        Tile(stringResource(R.string.cc_add_stage), Modifier.weight(1f), height = 48.dp) {
                            program = program.add()
                            focus(program.rows.lastIndex - 1, 2)
                        }
                    }
                    if (multiple) {
                        Tile(stringResource(R.string.cc_remove_stage), Modifier.weight(1f), height = 48.dp) {
                            program = program.remove()
                            focus(program.rows.lastIndex)
                        }
                    }
                }
                SettingsSwitchRow(stringResource(R.string.cc_split), program.split) {
                    program = program.toggle()
                    focus(index)
                }
            }
            Keypad(compact) { key ->
                program = program.replace(index, current.edit(field, key, replace))
                replace = false
            }
            val bad = program.invalid
            if (bad >= 0 && bad != index) {
                Tile(stringResource(R.string.cc_correct) + " " + (bad + 1), Modifier.fillMaxWidth(), height = 48.dp) {
                    focus(bad, requireNotNull(program.rows[bad].error))
                }
            } else {
                AppButton(stringResource(R.string.cc_set), { save(program.control()) }, enabled = bad < 0)
            }
        }
    }
}

@Composable
private fun Keypad(compact: Boolean, input: (Int) -> Unit) {
    val delete = stringResource(R.string.cc_delete)
    val rows = if (compact) listOf("123⌫", "4560", "789") else listOf("123", "456", "789", "0⌫")
    for (row in rows) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (key in row) {
                val modifier = Modifier.weight(if (!compact && key == '0') 2f else 1f)
                Tile(key.toString(), if (key == '⌫') modifier.semantics { contentDescription = delete }
                    else modifier, height = 48.dp) { input(key.digitToIntOrNull() ?: -1) }
            }
        }
    }
}

@Composable
private fun TimeFields(value: Draft, side: String, offset: Int, field: Int, select: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (side.isNotEmpty()) TextMMD(side, modifier = Modifier.width(64.dp), fontSize = 16.sp)
        val min = stringResource(R.string.cc_min)
        val sec = stringResource(R.string.cc_sec)
        val m = if (value.minutes > 180) "\n1–180" else ""
        val s = if (value.seconds > 60) "\n0–60" else ""
        Tile("${value.minutes} $min$m", Modifier.weight(1f).semantics {
            contentDescription = "$side ${value.minutes} $min$m"
        }, field == offset, height = 48.dp) { select(offset) }
        Tile("${value.seconds} $sec$s", Modifier.weight(1f).semantics {
            contentDescription = "$side ${value.seconds} $sec$s"
        }, field == offset + 1, height = 48.dp) { select(offset + 1) }
    }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 600)
@Composable
private fun EditorPreview() = dev.dkarski.chessclock.ui.theme.AppTheme { TimeEditor({}, false, {}) }
