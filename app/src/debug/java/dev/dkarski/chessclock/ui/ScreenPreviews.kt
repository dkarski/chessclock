package dev.dkarski.chessclock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text.TextMMD
import dev.dkarski.ink.ui.AppButton
import dev.dkarski.chessclock.R
import dev.dkarski.chessclock.ui.components.AppOutlinedButton
import dev.dkarski.chessclock.ui.components.HeaderButton
import dev.dkarski.chessclock.ui.components.SecondaryLayout
import dev.dkarski.chessclock.ui.theme.AppTheme

// Debug-only examples. Move product labels to translated resources when adapting a pattern.
@Preview(widthDp = 360, heightDp = 600)
@Composable
internal fun EmptyHomePreview() {
    AppTheme {
        Surface {
            HomeScreen(onSettings = {}) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    TextMMD("No entries yet", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.weight(1f))
                    AppButton("Add entry", onClick = {})
                }
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 600)
@Composable
internal fun EditPreview() {
    AppTheme { EntryEditor(onCancel = {}, onSave = {}) }
}

@Composable
private fun EntryEditor(onCancel: () -> Unit, onSave: (String) -> Unit) {
    var draft by rememberSaveable { mutableStateOf("") }
    BackHandler(onBack = onCancel)
    SecondaryLayout(
        title = "New entry",
        close = true,
        onBack = onCancel,
        actions = { HeaderButton("Save", { onSave(draft.trim()) }, enabled = draft.isNotBlank()) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            TextMMD("Name", style = MaterialTheme.typography.titleMedium)
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.surface),
            )
            HorizontalDividerMMD()
        }
    }
}

@Preview(widthDp = 360, heightDp = 600)
@Composable
internal fun ConfirmPreview() {
    AppTheme { ConfirmRemoval("First entry", onCancel = {}, onRemove = {}) }
}

@Composable
private fun ConfirmRemoval(name: String, onCancel: () -> Unit, onRemove: () -> Unit) {
    BackHandler(onBack = onCancel)
    SecondaryLayout("Delete entry?", onCancel) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                TextMMD(name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                TextMMD("This cannot be undone.", style = MaterialTheme.typography.bodyLarge)
            }
            AppOutlinedButton("Delete", onRemove)
            Spacer(Modifier.height(12.dp))
            AppButton(stringResource(R.string.cancel), onCancel)
        }
    }
}

@Preview(widthDp = 360)
@Composable
internal fun ActionsPreview() = ActionStates(dark = false)

@Preview(widthDp = 360)
@Composable
internal fun DarkActionsPreview() = ActionStates(dark = true)

@Composable
private fun ActionStates(dark: Boolean) {
    AppTheme(dark) {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppButton("Save", {})
                AppButton("Save", {}, enabled = false)
                AppOutlinedButton("Edit", {})
                AppOutlinedButton("Edit", {}, enabled = false)
            }
        }
    }
}
