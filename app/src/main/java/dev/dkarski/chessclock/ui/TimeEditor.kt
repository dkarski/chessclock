package dev.dkarski.chessclock.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.mudita.mmd.components.tabs.PrimaryTabRowMMD
import com.mudita.mmd.components.tabs.TabRowDefaultsMMD
import com.mudita.mmd.components.tabs.TabMMD
import dev.dkarski.ink.ui.DottedDivider

@Composable
internal fun TimeEditor(back: () -> Unit, error: Boolean, save: (Control) -> Unit) {
    var showPresets by rememberSaveable { mutableStateOf(false) }
    var program by rememberSaveable { mutableStateOf(Program()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var summary by rememberSaveable { mutableStateOf(false) }
    var stageDraft by rememberSaveable { mutableStateOf<Program?>(null) }
    var transitionDraft by rememberSaveable { mutableStateOf<Program?>(null) }
    var editing by rememberSaveable { mutableStateOf<NumberField?>(null) }
    val comparing = LocalContext.current.packageName.endsWith(".test")
    val detail = stageDraft != null
    val inTransition = transitionDraft != null
    val draft = transitionDraft ?: stageDraft ?: program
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
        TransitionEditor(draft, index, { transitionDraft = it }, { editing = NumberField.Moves },
            { transitionDraft = null }, { update(draft); transitionDraft = null })
        return
    }
    val up: () -> Unit = {
        when {
            showPresets -> showPresets = false
            detail -> stageDraft = null
            else -> back()
        }
    }
    BackHandler(onBack = up)
    val title = when {
        showPresets -> stringResource(R.string.cc_presets)
        detail -> stageTitle
        else -> stringResource(R.string.cc_add)
    }
    val overview = summary && !detail
    SecondaryLayout(title, up, actions = {
        if (comparing && !showPresets && !detail) {
            for (variant in listOf(false, true)) {
                val active = variant == summary
                val label = stringResource(if (variant) R.string.cc_variant_b else R.string.cc_variant_a)
                Box(Modifier.size(48.dp).semantics {
                    contentDescription = label
                    selected = active
                }.actionRow { summary = variant }, contentAlignment = Alignment.Center) {
                    TextMMD(if (variant) "B" else "A", fontSize = 19.sp,
                        fontWeight = if (active) FontWeight.Black else FontWeight.Normal,
                        textDecoration = if (active) TextDecoration.Underline else TextDecoration.None)
                }
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp).padding(bottom = 10.dp)) {
            if (error) TextMMD(stringResource(R.string.cc_error))
            if (showPresets) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 10.dp)) {
                    ControlGrid(presets, null, false, save)
                }
                return@Column
            }
            if (!summary && multiple) StageTabs(program.rows.size, index) { index = it }
            val compact = multiple && draft.split && !summary
            val listScroll = if (overview) scroll else rememberScrollState()
            LaunchedEffect(overview, index, program.rows.size) {
                if (!overview) listScroll.scrollTo(0)
                else if (index == program.rows.lastIndex && index > 1) listScroll.scrollTo(listScroll.maxValue)
            }
            Column(Modifier.weight(1f).verticalScroll(listScroll).padding(top = if (compact) 1.dp else 10.dp)) {
                if (overview) {
                    program.rows.forEachIndexed { i, row ->
                        StageSummary(i, row, program.method) {
                            index = i
                            stageDraft = program
                        }
                    }
                } else {
                    AllocationRows(current.time, if (draft.split) stringResource(R.string.cc_top) else "",
                        false) { editing = it }
                    current.bottom?.let { bottom ->
                        AllocationRows(bottom, stringResource(R.string.cc_bottom), true) { editing = it }
                    }
                }
                if (!detail) {
                    Spacer(Modifier.height(if (compact) 1.dp else 8.dp))
                    SplitRow(program.split) { program = program.toggle() }
                }
                if (!overview && multiple) {
                    Spacer(Modifier.height(if (compact) 1.dp else 8.dp))
                    if (!compact) DottedDivider()
                    if (current.moves != null) {
                        ValueRow(stringResource(R.string.cc_transition), transitionText(current, draft.method)) {
                            transitionDraft = draft
                        }
                    } else {
                        TextMMD(stringResource(R.string.cc_end), modifier = Modifier.padding(vertical = 14.dp),
                            style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (!detail) {
                    Spacer(Modifier.height(if (compact) 1.dp else 12.dp))
                    StageActions(program.rows.size, add = {
                        program = program.add()
                        index = if (summary) program.rows.lastIndex else program.rows.lastIndex - 1
                    }, remove = {
                        program = program.remove()
                        index = program.rows.lastIndex
                    })
                }
            }
            if (!detail && !multiple && !program.split) {
                TextAction(stringResource(R.string.cc_presets), Modifier.fillMaxWidth(), underline = true) {
                    showPresets = true
                }
            }
            Spacer(Modifier.height(8.dp))
            if (detail) {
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
    label: String, modifier: Modifier, symbol: String? = null, underline: Boolean = false, click: () -> Unit
) {
    Row(modifier.heightIn(min = 48.dp)
        .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = click),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (symbol != null) {
            TextMMD(symbol, fontSize = 24.sp, modifier = Modifier.clearAndSetSemantics {})
            Spacer(Modifier.width(6.dp))
        }
        TextMMD(label, style = MaterialTheme.typography.labelLarge,
            fontWeight = if (underline) FontWeight.Normal else FontWeight.Bold,
            textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None)
    }
}

@Composable
private fun StageActions(count: Int, add: () -> Unit, remove: () -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val cell = Modifier.weight(1f).fillMaxHeight()
        if (count < 5) TextAction(stringResource(R.string.cc_add_stage), cell, "+", click = add)
        if (count > 1) TextAction(stringResource(R.string.cc_remove_stage), cell, "−", click = remove)
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun StageTabs(count: Int, index: Int, select: (Int) -> Unit) {
    val config = LocalConfiguration.current
    val showNames = (config.screenWidthDp - 24) / count >= 108 * config.fontScale
    PrimaryTabRowMMD(index, divider = { DottedDivider() }, indicator = {
        TabRowDefaultsMMD.PrimaryIndicator(
            modifier = Modifier.tabIndicatorOffset(index, matchContentSize = false), width = Dp.Unspecified)
    }) {
        repeat(count) { i ->
            val title = stringResource(R.string.cc_stage) + " " + (i + 1)
            TabMMD(index == i, { select(i) }, text = {
                TextMMD(if (showNames) title else (i + 1).toString(),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = title },
                    fontWeight = if (index == i) FontWeight.Black else FontWeight.Normal, maxLines = 1)
            })
        }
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
private fun AllocationRows(time: Draft, side: String, bottom: Boolean, edit: (NumberField) -> Unit) {
    if (side.isNotEmpty()) {
        TextMMD(side, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black,
            modifier = Modifier.padding(top = 1.dp).semantics { heading() })
    }
    ValueRow(stringResource(R.string.cc_base), "${time.minutes} " + stringResource(R.string.cc_min)) {
        edit(if (bottom) NumberField.BottomMinutes else NumberField.Minutes)
    }
    ValueRow(stringResource(R.string.cc_extra), "${time.seconds} " + stringResource(R.string.cc_sec)) {
        edit(if (bottom) NumberField.BottomSeconds else NumberField.Seconds)
    }
}

@Composable
private fun SplitRow(split: Boolean, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .toggleable(value = split, role = Role.Switch, interactionSource = null, indication = null,
            onValueChange = { toggle() }),
        verticalAlignment = Alignment.CenterVertically) {
        TextMMD(stringResource(R.string.cc_split), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        TextMMD(stringResource(if (split) R.string.cc_yes else R.string.cc_no),
            modifier = Modifier.padding(start = 8.dp, end = 24.dp),
            style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline)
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
private fun StageSummary(index: Int, row: PeriodDraft, method: Transition, edit: () -> Unit) {
    val min = stringResource(R.string.cc_min)
    val sec = stringResource(R.string.cc_sec)
    fun format(time: Draft) = "${time.minutes} $min + ${time.seconds} $sec"
    Row(Modifier.fillMaxWidth().actionRow(edit).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            TextMMD(stringResource(R.string.cc_stage) + " " + (index + 1),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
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
            val threshold = if (method == Transition.Time && row.moves != null)
                " · " + stringResource(R.string.cc_moves) + " ${row.moves}" else ""
            TextMMD(transitionText(row, method) + threshold, style = MaterialTheme.typography.bodyMedium)
        }
        Chevron()
    }
}

@Composable
private fun TransitionEditor(
    draft: Program, index: Int, change: (Program) -> Unit, editMoves: () -> Unit,
    cancel: () -> Unit, save: () -> Unit
) {
    BackHandler(onBack = cancel)
    SecondaryLayout(stringResource(R.string.cc_transition), cancel) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                TextMMD(stringResource(R.string.cc_all_stages), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black, modifier = Modifier.padding(vertical = 10.dp))
                for (method in Transition.entries) {
                    val active = draft.method == method
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .selectable(active, interactionSource = null, indication = null, role = Role.RadioButton,
                            onClick = { change(draft.copy(method = method)) }),
                        verticalAlignment = Alignment.CenterVertically) {
                        TextMMD(stringResource(if (method == Transition.Moves) R.string.cc_by_moves else R.string.cc_by_time),
                            modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        if (active) TextMMD("✓", fontSize = 22.sp, modifier = Modifier.clearAndSetSemantics {})
                    }
                }
                Spacer(Modifier.height(16.dp))
                TextMMD(stringResource(R.string.cc_stage) + " " + (index + 1),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                ValueRow(stringResource(R.string.cc_moves), requireNotNull(draft.rows[index].moves).toString(), editMoves)
                if (draft.method == Transition.Time) {
                    TextMMD(stringResource(R.string.cc_manual), style = MaterialTheme.typography.bodyMedium)
                }
            }
            AppButton(stringResource(R.string.cc_save), save)
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 600)
@Composable
private fun EditorPreview() = dev.dkarski.chessclock.ui.theme.AppTheme { TimeEditor({}, false, {}) }
