package dev.dkarski.chessclock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldDefaultsMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import dev.dkarski.chessclock.NumberField
import dev.dkarski.chessclock.R
import dev.dkarski.chessclock.ui.components.HeaderButton
import dev.dkarski.chessclock.ui.components.SecondaryLayout

@Composable
internal fun NumberEditor(
    field: NumberField, initial: Int, context: String, cancel: () -> Unit, save: (Int) -> Unit
) {
    val title = stringResource(when (field) {
        NumberField.Minutes, NumberField.BottomMinutes -> R.string.cc_minutes
        NumberField.Seconds, NumberField.BottomSeconds -> R.string.cc_seconds
        NumberField.Moves -> R.string.cc_moves
    })
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val text = if (field == NumberField.Moves && initial == 0) "" else initial.toString()
        mutableStateOf(TextFieldValue(text, TextRange(0, text.length)))
    }
    val value = input.text.toIntOrNull()?.takeIf { it in field.range }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    fun confirm() { value?.let { keyboard?.hide(); save(it) } }
    fun back() { keyboard?.hide(); cancel() }
    BackHandler { back() }
    SecondaryLayout(title, ::back, actions = {
        HeaderButton(stringResource(R.string.cc_save), ::confirm, enabled = value != null)
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextFieldMMD(
                value = input,
                onValueChange = { next ->
                    field.normalize(next.text)?.let { text ->
                        input = if (text == next.text) next else TextFieldValue(text, TextRange(text.length))
                    }
                },
                label = { TextMMD(context.ifEmpty { title }) },
                textStyle = MaterialTheme.typography.headlineMedium,
                singleLine = true,
                isError = value == null && input.text.isNotEmpty() && input.text != "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { confirm() }),
                colors = TextFieldDefaultsMMD.colors(cursorColor = Color.Transparent, errorCursorColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            TextMMD("${stringResource(R.string.cc_range)} ${field.range.first}–${field.range.last}",
                style = MaterialTheme.typography.bodyMedium)
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus(); keyboard?.show() }
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 600)
@Composable
private fun NumberPreview() = dev.dkarski.chessclock.ui.theme.AppTheme {
    NumberEditor(NumberField.Minutes, 5, "", {}, {})
}
