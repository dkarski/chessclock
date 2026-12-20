package dev.dkarski.chessclock.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.state.ToggleableState
import com.mudita.mmd.components.radio_button.RadioButtonMMD
import com.mudita.mmd.components.checkbox.TriStateCheckboxMMD
import dev.dkarski.chessclock.ui.components.HeaderOutlinedButton
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.IconButton
import dev.dkarski.chessclock.ui.components.HeaderIcon
import com.mudita.mmd.components.switcher.SwitchMMD
import dev.dkarski.ink.ui.DottedDivider

@Composable
internal fun TimeEditor(back: () -> Unit, error: Boolean, mode: Mode, save: (Control) -> Unit) {
    var showPresets by rememberSaveable { mutableStateOf(false) }
    var program by rememberSaveable { mutableStateOf(Program()) }
    var selectedStage by rememberSaveable { mutableIntStateOf(0) }
    var stageDraft by rememberSaveable { mutableStateOf<Program?>(null) }
    var transitionDraft by rememberSaveable { mutableStateOf<Program?>(null) }
    var editing by rememberSaveable { mutableStateOf<NumberField?>(null) }
    var selection by rememberSaveable { mutableStateOf<List<Int>?>(null) }
    val selected = selection
    val extra = stringResource(if (mode == Mode.Fischer) R.string.cc_increment else R.string.cc_delay)
    val detail = stageDraft != null
    val inTransition = transitionDraft != null
    val draft = transitionDraft ?: stageDraft ?: program
    val addingTransition = inTransition && !detail
    val index = when {
        addingTransition -> program.rows.lastIndex
        detail -> selectedStage
        else -> 0
    }
    val current = draft.rows[index]
    val multiple = draft.rows.size > 1
    val stageTitle = stringResource(R.string.cc_stage) + " " + (index + 1)
    val scroll = rememberScrollState()
    fun update(value: Program) {
        if (detail) stageDraft = value else program = value
    }
    val field = editing
    if (field != null) {
        val side = when {
            !draft.split || field == NumberField.Moves -> ""
            field == NumberField.BottomMinutes || field == NumberField.BottomSeconds -> stringResource(R.string.cc_bottom)
            else -> stringResource(R.string.cc_top)
        }
        val context = listOf(if (multiple) stageTitle else "", side).filter { it.isNotEmpty() }.joinToString(" · ")
        NumberEditor(field, current.value(field), context, { editing = null }) { value ->
            val changed = draft.replace(index, current.edit(field, value))
            if (inTransition) transitionDraft = changed else update(changed)
            editing = null
        }
        return
    }
    if (inTransition) {
        TransitionEditor(draft, index, addingTransition, stageDraft?.method, { transitionDraft = it },
            { editing = NumberField.Moves }, { transitionDraft = null }) {
            if (addingTransition) selectedStage = draft.rows.lastIndex
            stageDraft = draft
            transitionDraft = null
        }
        return
    }
    val up: () -> Unit = {
        when {
            selected != null -> selection = null
            showPresets -> showPresets = false
            detail -> stageDraft = null
            else -> back()
        }
    }
    BackHandler(onBack = up)
    val title = when {
        selected != null -> stringResource(R.string.cc_select_stages)
        showPresets -> stringResource(R.string.cc_presets)
        detail -> stageTitle
        else -> stringResource(R.string.cc_add)
    }
    val overview = multiple && !detail
    val compactTitle: (@Composable () -> Unit)? =
        if (overview && LocalConfiguration.current.screenWidthDp < 350) {
            { TextMMD(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black) }
        } else null
    SecondaryLayout(title, up, titleContent = compactTitle, actions = {
        if (overview) {
            HeaderOutlinedButton(stringResource(if (selected == null) R.string.cc_select else R.string.cancel)) {
                selection = if (selected == null) emptyList() else null
            }
        } else if (!showPresets) {
            IconButton(onClick = { showPresets = true }) {
                Icon(painterResource(R.drawable.ic_time_presets), stringResource(R.string.cc_presets),
                    modifier = Modifier.size(HeaderIcon))
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp).padding(bottom = 10.dp)) {
            if (error) TextMMD(stringResource(R.string.cc_error))
            if (showPresets) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 10.dp)) {
                    ControlGrid(presets, null, false) { preset ->
                        val time = preset.stages.single().first
                        val value = Draft(time.minutes, time.seconds)
                        update(draft.replace(index, current.copy(time = value,
                            bottom = current.bottom?.let { value }, original = current.original?.let { value })))
                        showPresets = false
                    }
                }
                return@Column
            }
            if (!detail) {
                Spacer(Modifier.height(10.dp))
                SplitRow(program.split, selected == null) { program = program.toggle() }
                DottedDivider()
            }
            val listScroll = if (overview) scroll else rememberScrollState()
            LaunchedEffect(overview, program.rows.size) {
                if (overview && selectedStage == program.rows.lastIndex && selectedStage > 1)
                    listScroll.scrollTo(listScroll.maxValue)
            }
            Column(Modifier.weight(1f).verticalScroll(listScroll).padding(top = 8.dp)) {
                if (overview) {
                    program.rows.forEachIndexed { i, row ->
                        StageSummary(i, row, program.method, selected?.contains(i)) {
                            if (selected != null) {
                                selection = if (i in selected) selected - i else selected + i
                            } else {
                                selectedStage = i
                                stageDraft = program
                            }
                        }
                    }
                } else {
                    AllocationRows(current.time, extra, if (draft.split) stringResource(R.string.cc_top) else "",
                        false) { editing = it }
                    current.bottom?.let { bottom ->
                        AllocationRows(bottom, extra, stringResource(R.string.cc_bottom), true) { editing = it }
                    }
                }
                if (detail) {
                    Spacer(Modifier.height(8.dp))
                    DottedDivider()
                    if (current.moves != null) {
                        ValueRow(stringResource(R.string.cc_transition), transitionText(current, draft.method)) {
                            transitionDraft = draft
                        }
                    } else {
                        TextMMD(stringResource(R.string.cc_end), modifier = Modifier.padding(vertical = 14.dp),
                            style = MaterialTheme.typography.bodyLarge)
                        if (index == program.rows.lastIndex) {
                            ValueRow(stringResource(R.string.cc_method), methodLabel(draft.method)) {
                                transitionDraft = draft
                            }
                        }
                    }
                }
            }
            if (selected != null && program.rows.size < 5) {
                Spacer(Modifier.height(48.dp))
            } else if (!detail && program.rows.size < 5) {
                TextAction(stringResource(R.string.cc_add_stage), Modifier.fillMaxWidth(), "+") {
                    transitionDraft = program.add()
                }
            }
            if (detail && index == program.rows.lastIndex) {
                TextAction(stringResource(R.string.cc_remove_stage), Modifier.fillMaxWidth(), "−") {
                    program = program.remove()
                    stageDraft = null
                }
            }
            Spacer(Modifier.height(8.dp))
            if (selected != null) {
                AppButton(stringResource(R.string.cc_remove) + " (${selected.size})", {
                    program = program.without(selected.toSet())
                    selectedStage = 0
                    selection = null
                }, enabled = selected.isNotEmpty())
            } else if (detail) {
                AppButton(stringResource(R.string.cc_save_stage), {
                    program = draft
                    stageDraft = null
                })
            } else {
                AppButton(stringResource(R.string.cc_set), { save(program.control()) }, enabled = program.invalid < 0)
            }
        }
    }
}

@Composable
private fun TextAction(
    label: String, modifier: Modifier, symbol: String, click: () -> Unit
) {
    Row(modifier.heightIn(min = 48.dp)
        .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = click),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        TextMMD(symbol, fontSize = 24.sp, modifier = Modifier.clearAndSetSemantics {})
        Spacer(Modifier.width(6.dp))
        TextMMD(label, style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold)
    }
}

private fun Modifier.actionRow(click: () -> Unit) =
    clickable(interactionSource = null, indication = null, role = Role.Button, onClick = click)

@Composable
private fun Chevron() {
    Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(24.dp),
        tint = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun ValueRow(label: String, value: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).actionRow(click).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        TextMMD(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        TextMMD(value, modifier = Modifier.widthIn(max = 160.dp).padding(start = 4.dp),
            style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End)
        Chevron()
    }
}

@Composable
private fun AllocationRows(time: Draft, extra: String, side: String, bottom: Boolean, edit: (NumberField) -> Unit) {
    Spacer(Modifier.height(12.dp))
    if (side.isNotEmpty()) {
        TextMMD(side, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black,
            modifier = Modifier.padding(bottom = 6.dp).semantics { heading() })
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TimeField(stringResource(R.string.cc_base), "${time.minutes} " + stringResource(R.string.cc_min)) {
            edit(if (bottom) NumberField.BottomMinutes else NumberField.Minutes)
        }
        TimeField(extra, "${time.seconds} " + stringResource(R.string.cc_sec)) {
            edit(if (bottom) NumberField.BottomSeconds else NumberField.Seconds)
        }
    }
}

@Composable
private fun RowScope.TimeField(label: String, value: String, click: () -> Unit) {
    Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 84.dp)
        .border(1.dp, MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.small)
        .actionRow(click).padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        TextMMD(label, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        TextMMD(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SplitRow(split: Boolean, enabled: Boolean, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .toggleable(value = split, enabled = enabled, role = Role.Switch, interactionSource = null, indication = null,
            onValueChange = { toggle() }),
        verticalAlignment = Alignment.CenterVertically) {
        TextMMD(stringResource(R.string.cc_split), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        SwitchMMD(checked = split, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun transitionText(row: PeriodDraft, method: Transition): String {
    val moves = row.moves ?: return stringResource(R.string.cc_end)
    return when (method) {
        Transition.Moves -> stringResource(if (moves == 1) R.string.cc_after_one else R.string.cc_after_n, moves)
        Transition.Time -> stringResource(R.string.cc_by_time)
    }
}

@Composable
private fun StageSummary(index: Int, row: PeriodDraft, method: Transition, checked: Boolean?, edit: () -> Unit) {
    val min = stringResource(R.string.cc_min)
    val sec = stringResource(R.string.cc_sec)
    fun format(time: Draft) = "${time.minutes} $min + ${time.seconds} $sec"
    val action = if (checked == null) Modifier.actionRow(edit) else
        Modifier.toggleable(checked, interactionSource = null, indication = null,
            role = Role.Checkbox, onValueChange = { edit() })
    Row(Modifier.fillMaxWidth().then(action).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextMMD(stringResource(R.string.cc_stage) + " " + (index + 1),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                TextMMD(transitionText(row, method),
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                    textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium)
            }
            if (row.bottom == null) {
                TextMMD(format(row.time), style = MaterialTheme.typography.bodyLarge)
            } else {
                for ((side, time) in listOf(R.string.cc_top to row.time, R.string.cc_bottom to row.bottom)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextMMD(stringResource(side), modifier = Modifier.width(64.dp),
                            style = MaterialTheme.typography.bodyMedium)
                        TextMMD(format(time), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        Box(Modifier.width(42.dp).padding(start = 14.dp), contentAlignment = Alignment.Center) {
            if (checked == null) Chevron()
            else TriStateCheckboxMMD(state = ToggleableState(checked), onClick = null)
        }
    }
}

@Composable
private fun methodLabel(method: Transition) =
    stringResource(if (method == Transition.Moves) R.string.cc_by_moves else R.string.cc_by_time)

@Composable
private fun TransitionEditor(
    draft: Program, index: Int, adding: Boolean, previous: Transition?,
    change: (Program) -> Unit, editMoves: () -> Unit, cancel: () -> Unit, save: () -> Unit
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    val up: () -> Unit = { if (confirming) confirming = false else cancel() }
    BackHandler(onBack = up)
    val chooseMethod = !adding || index == 0
    val moves = draft.rows[index].moves
    val title = when {
        confirming -> stringResource(R.string.cc_change_method)
        adding -> stringResource(R.string.cc_to_stage, index + 2)
        else -> stringResource(R.string.cc_transition)
    }
    SecondaryLayout(title, up) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp, vertical = 10.dp)) {
            if (confirming) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
                    TextMMD(stringResource(R.string.cc_method_effect, methodLabel(draft.method)),
                        style = MaterialTheme.typography.bodyLarge)
                }
                AppButton(stringResource(R.string.cc_apply_all), save)
                return@Column
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (chooseMethod) {
                    Column(Modifier.selectableGroup()) {
                        for (method in Transition.entries) {
                            val active = draft.method == method
                            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                .selectable(active, interactionSource = null, indication = null,
                                    role = Role.RadioButton, onClick = { change(draft.copy(method = method)) }),
                                verticalAlignment = Alignment.CenterVertically) {
                                RadioButtonMMD(selected = active, onClick = null)
                                Spacer(Modifier.width(10.dp))
                                TextMMD(methodLabel(method), style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                    if (moves != null) DottedDivider()
                }
                if (moves != null) {
                    Spacer(Modifier.height(16.dp))
                    TextMMD(stringResource(R.string.cc_stage) + " " + (index + 1),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black,
                        modifier = Modifier.semantics { heading() })
                    if (draft.method == Transition.Time) {
                        TextMMD(stringResource(R.string.cc_manual), style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp))
                        ValueRow(stringResource(R.string.cc_manual_moves), moves.toString(), editMoves)
                    } else {
                        ValueRow(stringResource(R.string.cc_transition), transitionText(draft.rows[index], draft.method), editMoves)
                    }
                }
            }
            AppButton(stringResource(if (adding) R.string.cc_continue else R.string.cc_save), {
                if (previous != null && draft.method != previous) confirming = true else save()
            })
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 600)
@Composable
private fun EditorPreview() = dev.dkarski.chessclock.ui.theme.AppTheme { TimeEditor({}, false, Mode.Fischer, {}) }
