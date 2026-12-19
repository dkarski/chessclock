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

internal class Session(private val store: SessionStore, initial: Clock) {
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
internal fun rememberSession(): Session? {
    val context = LocalContext.current.applicationContext
    var session by remember { mutableStateOf<Session?>(null) }
    LaunchedEffect(context) {
        val (store, clock) = withContext(dispatcher) {
            val file = SessionStore(File(context.noBackupFilesDir, "match.bin"))
            file to (file.load() ?: Clock())
        }
        session = Session(store, clock)
    }
    return session
}
