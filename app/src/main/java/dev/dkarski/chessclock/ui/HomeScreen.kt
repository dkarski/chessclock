package dev.dkarski.chessclock.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import dev.dkarski.chessclock.R
import dev.dkarski.chessclock.ui.components.AppHeader
import dev.dkarski.chessclock.ui.components.HeaderIcon
import dev.dkarski.chessclock.ui.theme.AppTheme

/** Replace the empty content with your app's domain UI. */
@Composable
fun HomeScreen(onSettings: () -> Unit, content: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxSize()) {
        AppHeader(
            title = stringResource(R.string.app_name),
            actions = {
                IconButton(onClick = onSettings) {
                    Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings_title), Modifier.size(HeaderIcon))
                }
            },
        )
        Box(Modifier.fillMaxWidth().weight(1f)) { content() }
    }
}

@Preview(widthDp = 360, heightDp = 600, showBackground = true)
@Composable
private fun HomePreview() { AppTheme { HomeScreen({}) } }
