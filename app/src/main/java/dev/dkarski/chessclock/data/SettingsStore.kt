package dev.dkarski.chessclock.data

import android.content.Context
import dev.dkarski.chessclock.CollectionView
import dev.dkarski.chessclock.Mode
import dev.dkarski.chessclock.Warning

enum class MoveDisplay { Off, Always, Paused }

/** How the side that is counting (or will resume) is marked. Line is the default. */
enum class Highlight { Line, Frame, Inverse }

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    internal var collection: CollectionView
        get() = CollectionView.entries.firstOrNull { it.name == prefs.getString("collection", null) } ?: CollectionView.All
        set(value) = prefs.edit().putString("collection", value.name).apply()

    var moveDisplay: MoveDisplay
        get() = MoveDisplay.entries.firstOrNull { it.name == prefs.getString("moveDisplay", null) } ?: MoveDisplay.Off
        set(value) = prefs.edit().putString("moveDisplay", value.name).apply()

    var highlight: Highlight
        get() = Highlight.entries.firstOrNull { it.name == prefs.getString("highlight", null) } ?: Highlight.Line
        set(value) = prefs.edit().putString("highlight", value.name).apply()

    /** Undo on the pause bar. The history is kept either way. */
    var undo: Boolean
        get() = prefs.getBoolean("undo", false)
        set(value) = prefs.edit().putBoolean("undo", value).apply()

    /** Sound for move signals; the pause bar speaker and the Sound switch in Settings change this one value. */
    var sound: Boolean
        get() = prefs.getBoolean("sound", true)
        set(value) = prefs.edit().putBoolean("sound", value).apply()

    var moveTone: MoveTone
        get() = MoveTone.entries.firstOrNull { it.name == prefs.getString("moveTone", null) } ?: MoveTone.Wood
        set(value) = prefs.edit().putString("moveTone", value.name).apply()

    var endTone: EndTone
        get() = EndTone.entries.firstOrNull { it.name == prefs.getString("endTone", null) } ?: EndTone.Falling
        set(value) = prefs.edit().putString("endTone", value.name).apply()

    /** Low-time warning threshold; Off by default. A running game keeps the value it started with. */
    var warning: Warning
        get() = Warning.entries.firstOrNull { it.name == prefs.getString("warning", null) } ?: Warning.Off
        set(value) = prefs.edit().putString("warning", value.name).apply()

    /** Hide the system bars on the board in every phase. Off keeps them visible in every phase. */
    var fullScreen: Boolean
        get() = prefs.getBoolean("fullScreen", true)
        set(value) = prefs.edit().putBoolean("fullScreen", value).apply()

    /** Global timing mode. It seeds a new session; a saved game keeps the mode it started with. */
    var mode: Mode
        get() = Mode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: Mode.Fischer
        set(value) = prefs.edit().putString("mode", value.name).apply()

    /** Vibration on app interactions (also off when touch vibration is off in the phone settings). */
    var vibration: Boolean
        get() = prefs.getBoolean(KEY_VIBRATION, true)
        set(value) = prefs.edit().putBoolean(KEY_VIBRATION, value).apply()

    /** BCP 47 tag of the chosen app language (see [AppLanguages]); null = follow the system language. */
    var languageTag: String?
        get() = prefs.getString(KEY_LANGUAGE, null)?.takeIf { AppLanguages.find(it) != null }
        set(value) = prefs.edit().apply { if (value == null) remove(KEY_LANGUAGE) else putString(KEY_LANGUAGE, value) }.apply()

    private companion object {
        const val KEY_LANGUAGE = "language"
        const val KEY_VIBRATION = "vibration"
    }
}
