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
import dev.dkarski.chessclock.ui.components.*
import dev.dkarski.chessclock.data.SettingsStore
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Icon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import dev.dkarski.ink.ui.DottedDivider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.state.ToggleableState
import androidx.compose.foundation.selection.toggleable
import com.mudita.mmd.components.checkbox.TriStateCheckboxMMD

private fun CollectionView.title() = when (this) {
    CollectionView.All -> R.string.cc_all
    CollectionView.Custom -> R.string.cc_custom
    CollectionView.Bullet -> R.string.cc_bullet
    CollectionView.Blitz -> R.string.cc_blitz
    CollectionView.Rapid -> R.string.cc_rapid
    CollectionView.Classical -> R.string.cc_classical
}

@Composable
internal fun ControlList(session: Session, back: () -> Unit, home: () -> Unit) {
    val context = LocalContext.current
    val settings = remember(context) { SettingsStore(context) }
    var view by remember { mutableStateOf(settings.collection) }
    var picker by rememberSaveable { mutableStateOf(false) }
    var managing by rememberSaveable { mutableStateOf(false) }
    var preview by rememberSaveable { mutableStateOf<String?>(null) }
    val manageScroll = rememberScrollState()
    var selection by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val library = session.library
    val selected = selection
    val scroll = rememberScrollState()
    var resetScroll by remember { mutableIntStateOf(0) }
    LaunchedEffect(resetScroll) { if (resetScroll > 0) scroll.scrollTo(0) }
    fun switch(to: CollectionView) {
        settings.collection = to
        view = to
        picker = false
        resetScroll++
    }
    fun commit(next: Library, activate: Boolean, done: () -> Unit) {
        session.change(next, activate) { saved ->
            error = !saved
            if (saved) done()
        }
    }
    val editId = editing
    if (editId != null) {
        val existing = library.custom.firstOrNull { it.id == editId }
        TimeEditor({ editing = null; error = false }, error, session.state.value.clock.mode, existing) { value, name ->
            commit(library.put(existing?.id, value, name), existing == null) {
                editing = null
                if (existing == null) switch(view.afterAdd())
            }
        }
        return
    }
    val tournament = defaults.firstOrNull { it.id == preview }
    if (tournament != null) {
        TournamentPreview(tournament, session.state.value.clock.mode, false, error, { preview = null; error = false }) {
            commit(library.choose(tournament.id), true, home)
        }
        return
    }
    val up: () -> Unit = {
        when {
            confirming -> confirming = false
            picker -> picker = false
            selected != null -> selection = null
            managing -> managing = false
            else -> back()
        }
        error = false
    }
    BackHandler(enabled = picker || managing, onBack = up)
    val title = stringResource(view.title())
    val selectorLabel = stringResource(R.string.cc_choose_view)
    SecondaryLayout(title, up, close = selected != null, titleContent = {
        if (managing) {
            val heading = when {
                confirming -> stringResource(R.string.cc_delete_title)
                selected != null -> stringResource(R.string.cc_picked, selected.size)
                else -> stringResource(R.string.cc_manage_title)
            }
            TextMMD(heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        } else {
            Row(Modifier.heightIn(min = 48.dp).semantics { contentDescription = "$title, $selectorLabel" }
                .clickable(interactionSource = null, indication = null, role = Role.Button) { picker = !picker },
                verticalAlignment = Alignment.CenterVertically) {
                TextMMD(title, style = if (LocalConfiguration.current.screenWidthDp < 350)
                    MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(if (picker) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                    null, Modifier.size(20.dp))
            }
        }
    }, actions = {
        if (managing && !confirming) {
            if (selected == null) HeaderOutlinedButton(stringResource(R.string.cc_select)) { selection = emptyList() }
            else HeaderOutlinedButton(stringResource(R.string.cc_all)) {
                selection = if (selected.size == library.custom.size) emptyList() else library.custom.map { it.id }
            }
        } else if (!managing && !picker && library.custom.isNotEmpty() &&
            (view == CollectionView.All || view == CollectionView.Custom)) {
            HeaderOutlinedButton(stringResource(R.string.cc_manage)) { managing = true }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp, vertical = 10.dp)) {
            if (error) TextMMD(stringResource(R.string.cc_error))
            if (picker) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    for (category in CollectionView.entries) {
                        RadioSettingRow(stringResource(category.title()), category == view) { switch(category) }
                    }
                }
                AppOutlinedButton(stringResource(R.string.cancel), up)
                return@Column
            }
            if (confirming && selected != null) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
                    TextMMD(stringResource(R.string.cc_delete_question, selected.size),
                        style = MaterialTheme.typography.titleMedium)
                    if (library.active in selected) TextMMD(stringResource(R.string.cc_reset_active),
                        modifier = Modifier.padding(top = 12.dp))
                }
                AppButton(stringResource(R.string.cc_remove) + " (${selected.size})", {
                    val next = library.delete(selected.toSet())
                    commit(next, false) {
                        if (next.custom.isEmpty()) managing = false
                        confirming = false
                        selection = null
                    }
                })
                Spacer(Modifier.height(8.dp))
                AppOutlinedButton(stringResource(R.string.cancel), up)
                return@Column
            }
            if (managing) {
                Column(Modifier.weight(1f).verticalScroll(manageScroll)) {
                    for (entry in library.custom) key(entry.id) {
                        ManagementRow(entry, selected?.contains(entry.id),
                            edit = { editing = entry.id }, toggle = {
                                selection = when {
                                    selected == null -> listOf(entry.id)
                                    entry.id in selected -> selected - entry.id
                                    else -> selected + entry.id
                                }
                            })
                    }
                }
                if (selected != null) AppButton(stringResource(R.string.cc_remove) + " (${selected.size})",
                    { confirming = true }, enabled = selected.isNotEmpty())
                return@Column
            }
            Column(Modifier.weight(1f).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (view == CollectionView.All || view == CollectionView.Custom) {
                    if (view == CollectionView.All && library.custom.isNotEmpty()) CategoryTitle(CollectionView.Custom)
                    if (view == CollectionView.Custom && library.custom.isEmpty()) {
                        TextMMD(stringResource(R.string.cc_empty_custom), modifier = Modifier.padding(vertical = 18.dp))
                    }
                    EntryGrid(library.custom, library.active) { commit(library.choose(it.id), true, home) }
                }
                PresetSections(view, library.active) {
                    if (it.control.stages.size > 1) preview = it.id
                    else commit(library.choose(it.id), true, home)
                }
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(8.dp))
            AppButton(stringResource(R.string.cc_add), { editing = "" })
        }
    }
}

@Composable
private fun CategoryTitle(group: CollectionView) {
    TextMMD(stringResource(group.title()), style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 4.dp).semantics { heading() })
}

@Composable
internal fun PresetSections(
    view: CollectionView = CollectionView.All, active: String? = null,
    singleOnly: Boolean = false, choose: (Entry) -> Unit
) {
    for ((category, entries) in defaults.groupBy { it.group }) {
        if (view != CollectionView.All && category != view) continue
        if (view == CollectionView.All) CategoryTitle(category)
        val simple = entries.filter { it.control.stages.size == 1 }
        for (row in simple.chunked(3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (entry in row) {
                    val chosen = active == entry.id
                    Box(Modifier.weight(1f).heightIn(min = 60.dp).tile(chosen)
                        .clickable(interactionSource = null, indication = null, role = Role.Button) { choose(entry) },
                        contentAlignment = Alignment.Center) {
                        TextMMD(entry.control.stages.single().first.label(), fontSize = 18.sp,
                            color = if (chosen) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        val tournaments = entries.filter { it.control.stages.size > 1 }
        if (!singleOnly && tournaments.isNotEmpty()) {
            TextMMD(stringResource(R.string.cc_tournaments), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
            EntryGrid(tournaments, active, choose)
        }
    }
}

@Composable
private fun Modifier.tile(active: Boolean): Modifier {
    val shape = RoundedCornerShape(8.dp)
    val ink = MaterialTheme.colorScheme.onBackground
    return border(2.dp, ink, shape).background(if (active) ink else MaterialTheme.colorScheme.background, shape)
        .semantics { if (active) selected = true }
}

@Composable
private fun EntryGrid(entries: List<Entry>, active: String?, choose: (Entry) -> Unit) {
    for (pair in entries.chunked(2)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (entry in pair) {
                val current = entry.id == active
                val ink = if (current) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
                Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 68.dp).tile(current)
                    .clickable(interactionSource = null, indication = null, role = Role.Button) { choose(entry) }
                    .padding(horizontal = 5.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    EntryText(entry, ink)
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun EntryText(entry: Entry, ink: androidx.compose.ui.graphics.Color, centered: Boolean = true) {
    val control = entry.control
    val count = control.stages.size
    val first = control.stages.first()
    val times = if (first.first == first.second) first.first.label()
        else "${first.first.label()} / ${first.second.label()}"
    val stages = stringResource(if (count == 5) R.string.cc_periods_many else R.string.cc_periods, count)
    val title = entry.name.ifBlank { times }
    val narrow = centered && LocalConfiguration.current.screenWidthDp < 350
    val tournament = entry.group == CollectionView.Classical
    val method = stringResource(if (control.transition == Transition.Time) R.string.cc_short_time else R.string.cc_short_moves)
    val subtitle = when {
        count > 1 && entry.name.isNotEmpty() && control.asymmetric ->
            stringResource(R.string.cc_unequal) + " · " + stages
        count > 1 && entry.name.isNotEmpty() -> "$times · $stages"
        count > 1 -> "$stages · $method"
        entry.name.isNotEmpty() -> times
        control.asymmetric -> stringResource(R.string.cc_top) + " / " + stringResource(R.string.cc_bottom)
        else -> ""
    }
    val alignment = if (centered) TextAlign.Center else TextAlign.Start
    TextMMD(title, color = ink, fontWeight = FontWeight.Black, textAlign = alignment,
        style = if (narrow) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
        fontSize = if (tournament) (if (narrow) 14.sp else 16.sp) else TextUnit.Unspecified,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (subtitle.isNotEmpty()) TextMMD(subtitle, color = ink, textAlign = alignment,
        style = if (narrow || (centered && subtitle.length > 18))
            MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ManagementRow(entry: Entry, checked: Boolean?, edit: () -> Unit, toggle: () -> Unit) {
    val touch = if (checked != null) Modifier.toggleable(checked, interactionSource = null,
        indication = null, role = Role.Checkbox, onValueChange = { toggle() })
    else Modifier.combinedClickable(interactionSource = null, indication = null, role = Role.Button,
        onClick = edit, onLongClick = toggle, onLongClickLabel = stringResource(R.string.cc_select))
    Row(Modifier.fillMaxWidth().heightIn(min = ListRowHeight).then(touch),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
            EntryText(entry, MaterialTheme.colorScheme.onSurface, centered = false)
        }
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (checked == null) Icon(painterResource(R.drawable.ic_edit),
                stringResource(R.string.cc_edit_entry, entry.name.ifEmpty { entry.control.stages.first().first.label() }),
                Modifier.size(24.dp))
            else TriStateCheckboxMMD(state = ToggleableState(checked), onClick = null)
        }
    }
    DottedDivider()
}

@Composable
internal fun TournamentPreview(
    entry: Entry, mode: Mode, template: Boolean, error: Boolean, back: () -> Unit, choose: () -> Unit
) {
    BackHandler(onBack = back)
    SecondaryLayout(entry.name, back) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                for ((i, stage) in entry.control.stages.withIndex()) {
                    if (i > 0) DottedDivider()
                    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextMMD(stringResource(R.string.cc_period_number, i + 1), Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                            val moves = stage.moves
                            TextMMD(if (moves == null) stringResource(R.string.cc_end)
                                else stringResource(R.string.cc_after_n, moves), style = MaterialTheme.typography.bodyMedium)
                        }
                        Parameter(stringResource(R.string.cc_player_time),
                            "${stage.first.minutes} " + stringResource(R.string.cc_min))
                        Parameter(stringResource(if (mode == Mode.Fischer) R.string.cc_increment_move else R.string.cc_delay_move),
                            "${stage.first.seconds} " + stringResource(R.string.cc_sec))
                    }
                }
            }
            if (error) TextMMD(stringResource(R.string.cc_error))
            AppButton(stringResource(if (template) R.string.cc_use_template else R.string.cc_choose_time), choose)
        }
    }
}

@Composable
private fun Parameter(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        TextMMD(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        TextMMD(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
