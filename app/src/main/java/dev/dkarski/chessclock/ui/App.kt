package dev.dkarski.chessclock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import dev.dkarski.chessclock.data.Highlight
import dev.dkarski.chessclock.data.MoveDisplay
import dev.dkarski.chessclock.data.SettingsStore
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.dkarski.chessclock.AppConfig
import androidx.compose.ui.unit.dp
import dev.dkarski.chessclock.Mode
import dev.dkarski.chessclock.Phase
import dev.dkarski.chessclock.label
import com.mudita.mmd.components.text.TextMMD
import dev.dkarski.ink.ui.DottedDivider
import dev.dkarski.chessclock.R
import dev.dkarski.chessclock.data.AppLanguages
import dev.dkarski.chessclock.ui.components.SecondaryLayout

enum class Screen { Home, Controls, Settings, GameOptions, Mode, Highlight, Counter, Language, About, AboutPrivacy, AboutTerms, AboutLicenses, TipJar }

/** Where Back goes from each screen; null = leave the app. Add domain screens here. */
internal fun Screen.parent(): Screen? = when (this) {
    Screen.Home -> null
    Screen.Controls, Screen.Settings -> Screen.Home
    Screen.GameOptions, Screen.Language, Screen.About -> Screen.Settings
    Screen.Mode, Screen.Highlight, Screen.Counter -> Screen.GameOptions
    Screen.TipJar -> if (AppConfig.TIP_JAR_IN_ABOUT) Screen.About else Screen.Settings
    Screen.AboutPrivacy, Screen.AboutTerms, Screen.AboutLicenses -> Screen.About
}

/** Navigation and shared preferences. Add domain state/screens here when starting an app. */
@Composable
fun App(
    languageTag: String?,
    onLanguageChange: (String?) -> Unit,
    vibration: Boolean,
    onVibrationChange: (Boolean) -> Unit,
    appSettings: (@Composable () -> Unit)? = null,
    settingsBottomAction: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val store = remember(context) { SettingsStore(context) }
    var display by remember(store) { mutableStateOf(store.moveDisplay) }
    var undo by remember(store) { mutableStateOf(store.undo) }
    var fullScreen by remember(store) { mutableStateOf(store.fullScreen) }
    var sound by remember(store) { mutableStateOf(store.sound) }
    var highlight by remember(store) { mutableStateOf(store.highlight) }
    // Unsaved choice of the preview; Back drops it, so a later visit starts from the saved style.
    var draft by remember { mutableStateOf<Highlight?>(null) }
    val session = rememberSession(store.mode) ?: return
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    val screenStates = rememberSaveableStateHolder()
    var origin by rememberSaveable { mutableStateOf(Screen.Home) }
    val back: () -> Unit = {
        if (screen == Screen.Controls) {
            screenStates.removeState(Screen.Controls.name)
            screen = origin
        } else screen.parent()?.let { screen = it }
    }
    val choose = {
        origin = screen
        screen = Screen.Controls
    }
    val editable = session.state.value.clock.phase in listOf(Phase.Ready, Phase.End)
    BackHandler(enabled = screen.parent() != null, onBack = back)
    val about = remember(context) {
        AboutInfo(
            context.getString(R.string.app_name),
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
            AppConfig.DEVELOPER_NAME,
        )
    }
    var emailAvailable by remember { mutableStateOf(hasEmailApp(context)) }
    var contactCopied by rememberSaveable { mutableStateOf(false) }
    val contact = if (AppConfig.DEVELOPER_EMAIL.isBlank()) null else ContactState(AppConfig.DEVELOPER_EMAIL, emailAvailable, contactCopied)
    val supportEnabled = isSupportUrl(AppConfig.SUPPORT_URL)
    Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), color = MaterialTheme.colorScheme.background) {
        screenStates.SaveableStateProvider(screen.name) {
            when (screen) {
                Screen.Home -> Board(session.state, { screen = Screen.Settings }, session, choose, display, highlight, undo, sound, fullScreen) {
                    sound = !sound
                    store.sound = sound
                }
                Screen.Controls -> ControlList(session, back) {
                    screenStates.removeState(Screen.Controls.name)
                    screen = Screen.Home
                }
                Screen.Settings -> SecondaryLayout(stringResource(R.string.settings_title), back) { padding ->
                    SettingsScreen(
                        vibration = vibration,
                        onVibrationChange = onVibrationChange,
                        languageName = AppLanguages.find(languageTag)?.nativeName ?: stringResource(R.string.language_system_default),
                        onLanguage = { screen = Screen.Language },
                        onAbout = { contactCopied = false; screen = Screen.About },
                        onTipJar = if (supportEnabled && !AppConfig.TIP_JAR_IN_ABOUT) { { screen = Screen.TipJar } } else null,
                        contentPadding = padding,
                        appSettings = {
                            val entry = session.library.items.first { it.id == session.library.active }
                            SettingsRow(stringResource(R.string.clock_control), choose, enabled = editable,
                                value = entry.name.ifBlank { entry.control.stages.first().let { st ->
                                    if (st.first == st.second) st.first.label() else stringResource(R.string.cc_unequal) } })
                            DottedDivider()
                            SettingsRow(stringResource(R.string.cc_game_options), { screen = Screen.GameOptions })
                            appSettings?.invoke()
                        },
                        bottomAction = settingsBottomAction,
                    )
                }
                Screen.GameOptions -> SecondaryLayout(stringResource(R.string.cc_game_options), back) { padding ->
                    Column(Modifier.padding(padding).padding(start = 16.dp)) {
                        SettingsRow(stringResource(R.string.cc_mode), { screen = Screen.Mode },
                            value = stringResource(session.state.value.clock.mode.label()), enabled = editable)
                        if (!editable) TextMMD(stringResource(R.string.cc_locked), style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 8.dp))
                        DottedDivider()
                        SettingsRow(stringResource(R.string.cc_highlight), { draft = highlight; screen = Screen.Highlight },
                            value = stringResource(highlight.label()))
                        DottedDivider()
                        SettingsRow(stringResource(R.string.cc_counter), { screen = Screen.Counter },
                            value = stringResource(display.label()))
                        DottedDivider()
                        SettingsSwitchRow(stringResource(R.string.cc_undo_option), undo) { undo = it; store.undo = it }
                        DottedDivider()
                        SettingsSwitchRow(stringResource(R.string.cc_fullscreen), fullScreen) { fullScreen = it; store.fullScreen = it }
                        DottedDivider()
                    }
                }
                Screen.Mode -> SecondaryLayout(stringResource(R.string.cc_mode), back) { padding ->
                    Column(Modifier.padding(padding).selectableGroup()) {
                        for (choice in Mode.entries) {
                            RadioSettingRow(stringResource(choice.label()), choice == session.state.value.clock.mode) {
                                session.setMode(choice)
                                store.mode = choice
                                back()
                            }
                        }
                    }
                }
                Screen.Highlight -> {
                    BackHandler { draft = null; back() }
                    HighlightPreview(session.state.value.clock, draft ?: highlight, { draft = it }) {
                        highlight = draft ?: highlight
                        store.highlight = highlight
                        draft = null
                        back()
                    }
                }
                Screen.Counter -> SecondaryLayout(stringResource(R.string.cc_counter), back) { padding ->
                    Column(Modifier.padding(padding).selectableGroup()) {
                        for (choice in MoveDisplay.entries) {
                            RadioSettingRow(stringResource(choice.label()), choice == display) {
                                display = choice
                                store.moveDisplay = choice
                                back()
                            }
                        }
                    }
                }
                Screen.Language -> LanguageScreen(languageTag, onSelect = { tag ->
                    screen = Screen.Settings
                    onLanguageChange(tag)
                }, onBack = back)
                Screen.About -> SecondaryLayout(stringResource(R.string.about_title), back) { padding ->
                    AboutScreen(
                        about = about,
                        contact = contact,
                        onContact = { if (!openContactEmail(context, AppConfig.CONTACT_SUBJECT)) emailAvailable = false },
                        onCopyEmail = { copyDeveloperEmail(context); contactCopied = true },
                        onPage = { screen = when (it) { AboutPage.Privacy -> Screen.AboutPrivacy; AboutPage.Terms -> Screen.AboutTerms; AboutPage.Licenses -> Screen.AboutLicenses } },
                        onTipJar = if (supportEnabled && AppConfig.TIP_JAR_IN_ABOUT) { { screen = Screen.TipJar } } else null,
                        contentPadding = padding,
                    )
                }
                Screen.AboutPrivacy, Screen.AboutTerms, Screen.AboutLicenses -> {
                    val page = when (screen) { Screen.AboutPrivacy -> AboutPage.Privacy; Screen.AboutTerms -> AboutPage.Terms; else -> AboutPage.Licenses }
                    AboutPageScreen(page, about, contact, onBack = back)
                }
                Screen.TipJar -> SecondaryLayout(stringResource(R.string.about_tip_jar), back) { padding ->
                    TipJarScreen(AppConfig.SUPPORT_URL, padding)
                }
            }
        }
    }
}

private fun MoveDisplay.label() = when (this) {
    MoveDisplay.Off -> R.string.cc_off
    MoveDisplay.Always -> R.string.cc_always
    MoveDisplay.Paused -> R.string.cc_paused
}

private fun Mode.label() = when (this) {
    Mode.Fischer -> R.string.cc_mode_fischer
    Mode.Bronstein -> R.string.cc_mode_bronstein
    Mode.SimpleDelay -> R.string.cc_mode_delay
}
