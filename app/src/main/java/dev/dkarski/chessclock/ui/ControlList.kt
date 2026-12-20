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
import androidx.compose.material3.IconButton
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
    val up: () -> Unit = {
        when {
            confirming -> confirming = false
            picker -> picker = false
            selected != null -> selection = null
            else -> back()
        }
        error = false
    }
    BackHandler(enabled = picker || selected != null, onBack = up)
    val title = stringResource(view.title())
    val selectorLabel = stringResource(R.string.cc_choose_view)
    SecondaryLayout(title, up, close = selected != null, titleContent = {
        if (selected != null) {
            TextMMD(stringResource(if (confirming) R.string.cc_delete_title else R.string.cc_custom),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        } else {
            Row(Modifier.heightIn(min = 48.dp).semantics { contentDescription = "$title, $selectorLabel" }
                .clickable(interactionSource = null, indication = null, role = Role.Button) { picker = !picker },
                verticalAlignment = Alignment.CenterVertically) {
                TextMMD(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(if (picker) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                    null, Modifier.size(20.dp))
            }
        }
    }, actions = {
        if (!picker && !confirming && view == CollectionView.Custom && library.custom.isNotEmpty()) {
            if (selected == null) HeaderOutlinedButton(stringResource(R.string.cc_select)) { selection = emptyList() }
            else HeaderOutlinedButton(stringResource(R.string.cc_all)) {
                selection = if (selected.size == library.custom.size) emptyList() else library.custom.map { it.id }
            }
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
                    commit(library.delete(selected.toSet()), false) {
                        confirming = false
                        selection = null
                    }
                })
                Spacer(Modifier.height(8.dp))
                AppOutlinedButton(stringResource(R.string.cancel), up)
                return@Column
            }
            Column(Modifier.weight(1f).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (view == CollectionView.All || view == CollectionView.Custom) {
                    if (view == CollectionView.All && library.custom.isNotEmpty()) CategoryTitle(CollectionView.Custom)
                    if (view == CollectionView.Custom && library.custom.isEmpty()) {
                        TextMMD(stringResource(R.string.cc_empty_custom), modifier = Modifier.padding(vertical = 18.dp))
                    }
                    for (entry in library.custom) key(entry.id) {
                        EntryRow(entry, library.active == entry.id, selected?.contains(entry.id),
                            edit = { editing = entry.id }) {
                            if (selected != null) selection = if (entry.id in selected) selected - entry.id else selected + entry.id
                            else commit(library.choose(entry.id), true, home)
                        }
                    }
                }
                PresetSections(view, library.active) { commit(library.choose(it.id), true, home) }
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(8.dp))
            if (selected != null) AppButton(stringResource(R.string.cc_remove) + " (${selected.size})",
                { confirming = true }, enabled = selected.isNotEmpty())
            else AppButton(stringResource(R.string.cc_add), { editing = "" })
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
        if (!singleOnly) for (entry in entries.filter { it.control.stages.size > 1 }) {
            EntryRow(entry, active == entry.id) { choose(entry) }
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
private fun EntryRow(
    entry: Entry, active: Boolean, checked: Boolean? = null, edit: (() -> Unit)? = null, click: () -> Unit
) {
    val context = LocalContext.current
    val label = entry.control.summary(stringResource(R.string.cc_top), stringResource(R.string.cc_bottom),
        stringResource(R.string.cc_by_time)) { count ->
        context.getString(if (count == 1) R.string.cc_after_one else R.string.cc_after_n, count)
    }
    val current = active && checked == null
    val ink = if (current) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
    val action = if (checked == null) Modifier else Modifier.toggleable(checked,
        interactionSource = null, indication = null, role = Role.Checkbox, onValueChange = { click() })
    Row(Modifier.fillMaxWidth().then(action), verticalAlignment = Alignment.CenterVertically) {
        val tap = if (checked != null) Modifier else Modifier.clickable(
            interactionSource = null, indication = null, role = Role.Button, onClick = click)
        Column(Modifier.weight(1f).heightIn(min = 60.dp).tile(current).then(tap).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (entry.name.isNotEmpty()) TextMMD(entry.name, fontWeight = FontWeight.Black, color = ink,
                style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (entry.name.isNotEmpty()) Spacer(Modifier.height(3.dp))
            TextMMD(label, color = ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = if (entry.name.isEmpty() && entry.control.stages.size == 1)
                    MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium)
        }
        if (checked != null) Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            TriStateCheckboxMMD(state = ToggleableState(checked), onClick = null)
        } else if (edit != null) IconButton(onClick = edit) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.cc_edit_entry, entry.name.ifBlank { label }))
        }
    }
}
