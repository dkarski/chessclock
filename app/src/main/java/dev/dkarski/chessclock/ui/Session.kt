package dev.dkarski.chessclock.ui

import android.os.Handler
import android.os.Looper
import android.os.SystemClock.uptimeMillis
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import dev.dkarski.chessclock.*
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext

// Reads after activity recreation must follow any pending pause or reset.
private val disk = Executors.newSingleThreadExecutor()
private val dispatcher = disk.asCoroutineDispatcher()

internal class Session(
    private val store: SessionStore, initial: Clock,
    private val controls: LibraryStore, initialLibrary: Library
) {
    var library by mutableStateOf(initialLibrary)
        private set

    fun change(next: Library, activate: Boolean, done: (Boolean) -> Unit) {
        val clock = state.value.clock
        if (clearing || clock.phase == Phase.Paused || clock.phase == Phase.Running) return
        val refresh = activate || next.active != library.active || next.selected != library.selected
        val ready = next.selected.ready(clock)
        clearing = true
        disk.execute {
            val saved = try {
                controls.save(next)
                !refresh || persist(ready)
            } catch (e: IOException) {
                Log.w("ChessClock", "Cannot save controls", e)
                false
            }
            Handler(Looper.getMainLooper()).post {
                if (saved) {
                    library = next
                    if (refresh) state.value = Match(ready)
                }
                clearing = false
                done(saved)
            }
        }
    }

    val state = mutableStateOf(Match(initial))

    private var clearing = false

    fun update(match: Match) {
        if (clearing) return
        val old = state.value.clock
        // Publish readiness only after the previous game has been removed.
        if (match.clock.phase == Phase.Ready && old.phase != Phase.Ready) {
            clearing = true
            disk.execute {
                val cleared = persist(match.clock)
                Handler(Looper.getMainLooper()).post {
                    if (cleared) state.value = match
                    clearing = false
                }
            }
            return
        }
        state.value = match
        if (old !== match.clock && match.clock.phase != Phase.Ready) checkpoint(match.clock, uptimeMillis())
    }

    fun setMode(mode: Mode) {
        val current = state.value
        val next = current.withMode(mode)
        if (next !== current) update(next)
    }

    fun setWarning(value: Warning) {
        val current = state.value
        val next = current.withWarning(value)
        if (next !== current) update(next)
    }

    fun checkpoint(clock: Clock, time: Long) {
        if (clearing || state.value.clock !== clock) return
        val snapshot = clock.pause(maxOf(time, clock.since))
        disk.execute { persist(snapshot) }
    }

    private fun persist(clock: Clock): Boolean = try {
        store.save(clock)
        true
    } catch (e: IOException) {
        Log.w("ChessClock", "Cannot persist session", e)
        false
    }
}

@Composable
internal fun rememberSession(mode: Mode, warning: Warning): Session? {
    val context = LocalContext.current.applicationContext
    var session by remember { mutableStateOf<Session?>(null) }
    LaunchedEffect(context) {
        session = withContext(dispatcher) {
            val file = SessionStore(File(context.noBackupFilesDir, "match.bin"))
            val controls = LibraryStore(File(context.noBackupFilesDir, "controls.bin"))
            val library = controls.load()
            Session(file, file.load() ?: library.selected.ready(Clock(mode = mode).withWarning(warning)), controls, library)
        }
    }
    return session
}
