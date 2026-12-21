package dev.dkarski.chessclock.ui

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import dev.dkarski.chessclock.interrupt
import dev.dkarski.chessclock.resetConfirmed
import dev.dkarski.chessclock.ui.theme.outlineBorder
import android.os.SystemClock.uptimeMillis
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.*
import dev.dkarski.chessclock.Cue
import dev.dkarski.chessclock.cue
import dev.dkarski.chessclock.delivery
import dev.dkarski.chessclock.data.MoveTone
import dev.dkarski.chessclock.data.EndTone
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.text.TextMMD
import dev.dkarski.chessclock.Clock
import dev.dkarski.chessclock.data.Highlight
import dev.dkarski.chessclock.data.MoveDisplay
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import dev.dkarski.chessclock.Match
import dev.dkarski.chessclock.Mode
import dev.dkarski.chessclock.standard
import dev.dkarski.chessclock.Phase
import dev.dkarski.chessclock.R
import dev.dkarski.chessclock.ui.theme.AppTheme
import kotlinx.coroutines.delay

internal fun displayTime(ms: Long): String {
    val seconds = (ms + 999) / 1000
    return "${seconds / 60}:" + (seconds % 60).toString().padStart(2, '0')
}

/** Whole seconds of delay still to spend, rounded up like the main digits; blank once spent. */
internal fun delayText(ms: Long) = if (ms > 0) "+" + (ms + 999) / 1000 else null

/** Only Simple Delay shows spare delay, on the side that is counting, whatever the move counter shows. */
internal fun delayIndicator(clock: Clock, side: Int, now: Long): String? =
    if (clock.mode == Mode.SimpleDelay && clock.side == side &&
        (clock.phase == Phase.Running || clock.phase == Phase.Paused)) delayText(clock.delayRemaining(now)) else null

/** Share of the face width for one character; monospace digits are about 0.6 em wide, so six fit with room. */
internal fun digitWidthFraction(length: Int) = minOf(.365f, 1.53f / length)

internal fun barHeight(width: Dp) = maxOf(54.dp, width * .17f)

/** With hidden bars the system takes a swipe from the screen edge. The outer strip of a face is local bottom. */
internal fun inEdgeStrip(y: Float, height: Float, strip: Float) = strip > 0f && y > height - strip

internal fun isContact(wasDown: Boolean, pressed: Boolean) = !wasDown && pressed

/**
 * System bars follow the preference for as long as the board is on screen, in every phase, so the faces and the bar
 * never change position between play, pause and the end of a game. The screen stays awake only while running.
 */
@Composable
private fun PlayingWindow(running: Boolean, fullScreen: Boolean) {
    val window = LocalActivity.current?.window
    val view = LocalView.current
    DisposableEffect(running, view) {
        if (running) view.keepScreenOn = true
        onDispose { if (running) view.keepScreenOn = false }
    }
    DisposableEffect(fullScreen, window) {
        val bars = window?.insetsController
        val old = bars?.systemBarsBehavior
        if (fullScreen) {
            bars?.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars?.hide(WindowInsets.Type.systemBars())
        } else bars?.show(WindowInsets.Type.systemBars())
        onDispose {
            if (fullScreen) {
                bars?.show(WindowInsets.Type.systemBars())
                if (old != null) bars.systemBarsBehavior = old
            }
        }
    }
}

@Composable
internal fun Board(state: MutableState<Match>, settings: () -> Unit, session: Session? = null, choose: () -> Unit = {},
                   display: MoveDisplay = MoveDisplay.Off, highlight: Highlight = Highlight.Line,
                   undoEnabled: Boolean = false, sound: Boolean = true, fullScreen: Boolean = true,
                   bank: SoundBank? = null, moveTone: MoveTone = MoveTone.Wood, endTone: EndTone = EndTone.Falling,
                   vibration: Boolean = true, onSound: () -> Unit = {}) {
    val match = state.value
    fun update(value: Match) { session?.update(value) ?: run { state.value = value } }
    val anchor = match.clock
    var now by remember(anchor) { mutableLongStateOf(uptimeMillis()) }
    LaunchedEffect(anchor) {
        var firstTick = true
        while (anchor.phase == Phase.Running) {
            now = uptimeMillis()
            val left = anchor.remaining(anchor.side, now)
            if (!firstTick || left == 0L) session?.checkpoint(anchor, now)
            firstTick = false
            if (left == 0L) break
            val wait = (left - 1) % 1000 + 1
            val pending = if (anchor.mode == Mode.SimpleDelay) anchor.delayRemaining(now) else 0L
            delay(if (pending > 0) minOf(wait, (pending - 1) % 1000 + 1) else wait)
        }
    }
    val clock = anchor.at(now)
    val running = clock.phase == Phase.Running
    // Cues follow accepted changes of the projected game only, so rejected touches, undo, resume and restore stay silent.
    val seen = remember { arrayOf(clock) }
    val view = LocalView.current
    SideEffect {
        val previous = seen[0]
        seen[0] = clock
        val cue = cue(previous, clock) ?: return@SideEffect
        val out = delivery(sound, vibration)
        if (out.play) bank?.play(cue, moveTone, endTone)
        if (out.vibrate) view.vibrate(if (cue == Cue.Move) Haptic.Tap else Haptic.Step)
    }
    PlayingWindow(running, fullScreen)
    val owner = LocalContext.current as? LifecycleOwner
    fun interrupt() { update(state.value.interrupt(uptimeMillis())) }
    DisposableEffect(owner, state) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) interrupt()
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    BackHandler(running) { interrupt() }
    var confirming by remember { mutableStateOf(false) }
    if (confirming) {
        BackHandler { confirming = false }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally) {
            TextMMD(stringResource(R.string.clock_confirm), fontSize = 23.sp)
            val button = Modifier.fillMaxWidth().height(64.dp)
            ButtonMMD(onClick = {
                update(match.resetConfirmed())
                confirming = false
            }, modifier = button) { TextMMD(stringResource(R.string.clock_reset)) }
            OutlinedButtonMMD(onClick = { confirming = false }, modifier = button, border = outlineBorder()) {
                TextMMD(stringResource(R.string.cancel))
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White).semantics { isTraversalGroup = true },
        contentAlignment = Alignment.Center) {
        val bar = barHeight(maxWidth)
        Column {
            for (i in 0..1) {
                val show = when (display) {
                    MoveDisplay.Off -> false
                    MoveDisplay.Always -> clock.phase == Phase.Running || clock.phase == Phase.Paused
                    MoveDisplay.Paused -> clock.phase == Phase.Paused
                }
                val pending = delayIndicator(clock, i, now)
                Face(clock, now, i, if (show) clock.moveCount(i) else null, pending, Modifier.weight(1f).fillMaxWidth(),
                    highlight, clock.side == i, if (running) 0.dp else bar / 2,
                    edgeStrip = if (fullScreen) 24.dp else 0.dp) { time ->
                    update(state.value.down(i, time))
                }
            }
        }
        if (running) {
            Spacer(Modifier.fillMaxWidth().height(2.dp).background(Color.Black))
            Control(R.drawable.clock_pause, R.string.clock_pause,
                Modifier.size(bar * .9f).background(Color.White, CircleShape).border(2.dp, Color.Black, CircleShape)
                    .semantics { traversalIndex = 1f }) {
                interrupt()
            }
        } else {
            Row(Modifier.fillMaxWidth().height(bar).background(Color.White).border(2.dp, Color.Black)
                .semantics { isTraversalGroup = true; traversalIndex = 1f },
                verticalAlignment = Alignment.CenterVertically) {
                if (clock.phase == Phase.Paused && undoEnabled) {
                    // Five equal cells keep Resume in the middle; an unavailable undo leaves its cell empty so nothing moves.
                    val cell = Modifier.weight(1f).fillMaxHeight()
                    Control(R.drawable.clock_reset, R.string.clock_reset, cell) { confirming = true }
                    if (clock.canUndo) Control(R.drawable.clock_undo, R.string.cc_undo, cell) { update(Match(clock.undo())) }
                    else Spacer(cell)
                    Control(R.drawable.clock_play, R.string.clock_resume, cell) { update(Match(clock.resume(uptimeMillis()))) }
                    Control(if (sound) R.drawable.clock_volume else R.drawable.clock_mute,
                        if (sound) R.string.cc_sound_on else R.string.cc_sound_off, cell, onSound)
                    Control(R.drawable.ic_settings, R.string.settings_title, cell) { settings() }
                } else {
                    val slot = Modifier.width(this@BoxWithConstraints.maxWidth * .24f).fillMaxHeight()
                    if (clock.phase == Phase.Paused) {
                        Control(R.drawable.clock_reset, R.string.clock_reset, slot) { confirming = true }
                    } else if (clock.phase == Phase.End) {
                        Control(R.drawable.clock_reset, R.string.clock_new, slot) {
                            update(match.resetConfirmed())
                        }
                    } else Control(if (sound) R.drawable.clock_volume else R.drawable.clock_mute,
                        if (sound) R.string.cc_sound_on else R.string.cc_sound_off, slot, onSound)
                    val center = Modifier.weight(1f).fillMaxHeight()
                    if (clock.phase == Phase.Paused) {
                        Control(R.drawable.clock_play, R.string.clock_resume, center) {
                            update(Match(clock.resume(uptimeMillis())))
                        }
                    } else {
                        val simple = clock.stages.size == 1 && clock.stages.first().first == clock.stages.first().second
                        val control = stringResource(R.string.clock_control)
                        val summary = if (simple) "$control ${clock.minutes}+${clock.bonus}" else control
                        val open = { if (anchor.phase != clock.phase) update(Match(clock)); choose() }
                        Box(center.action(open).clearAndSetSemantics {
                            contentDescription = summary; role = Role.Button; onClick { open(); true }
                        }, contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TextMMD(if (simple) "${clock.minutes}+${clock.bonus}" else stringResource(R.string.clock_control),
                                    fontSize = if (simple) 25.sp else 17.sp, fontWeight = FontWeight.Bold)
                                // Players see the timing method before the first move whenever it is not the default.
                                if (clock.mode != Mode.Fischer) TextMMD(stringResource(when {
                                    clock.standard -> R.string.cc_mode_standard
                                    clock.mode == Mode.Bronstein -> R.string.cc_mode_bronstein
                                    else -> R.string.cc_mode_delay
                                }), fontSize = 14.sp, maxLines = 1)
                            }
                        }
                    }
                    Control(R.drawable.ic_settings, R.string.settings_title, slot) { if (anchor.phase != clock.phase) update(Match(clock)); settings() }
                }
            }
        }
    }
}

private fun Modifier.action(click: () -> Unit) =
    clickable(interactionSource = null, indication = null, role = Role.Button, onClick = click)

@Composable
private fun Control(icon: Int, label: Int, modifier: Modifier, click: () -> Unit) {
    Box(modifier.action(click), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(28.dp), tint = Color.Black)
    }
}

@Composable
internal fun Face(clock: Clock, now: Long, i: Int, counter: String?, pending: String?, modifier: Modifier,
                  highlight: Highlight, marked: Boolean, barEdge: Dp, preview: Boolean = false, edgeStrip: Dp = 0.dp,
                  press: (Long) -> Unit = {}) {
    val active = clock.side == i
    val inverse = marked && highlight == Highlight.Inverse
    val ink = if (inverse) Color.White else Color.Black
    val label = stringResource(if (i == 0) R.string.clock_top else R.string.clock_bottom)
    val time = displayTime(clock.remaining(i, now))
    val counterLabel = stringResource(R.string.cc_moves)
    val delayLabel = stringResource(R.string.cc_delay)
    val flagged = active && clock.phase == Phase.End
    val expired = stringResource(R.string.clock_expired)
    val activeLabel = stringResource(R.string.cc_highlight)
    val latest by rememberUpdatedState(press)
    val face = modifier.rotate(if (i == 0) 180f else 0f)
        .background(if (inverse) Color.Black else Color.White)
        .drawBehind { if (marked) drawMark(highlight, barEdge.toPx()) }
        .pointerInput(edgeStrip) {
            if (preview) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    for (change in awaitPointerEvent().changes) {
                        if (isContact(change.previousPressed, change.pressed) &&
                            !inEdgeStrip(change.position.y, size.height.toFloat(), edgeStrip.toPx())) latest(change.uptimeMillis)
                    }
                }
            }
        }.clearAndSetSemantics {
            // Reading order: top clock, the control bar, bottom clock, whatever the rotation does to the geometry.
            traversalIndex = if (i == 0) 0f else 2f
            if (preview) { invisibleToUser(); return@clearAndSetSemantics }
            contentDescription = "$label $time" + (counter?.let { ", $counterLabel $it" } ?: "") +
                (pending?.let { ", $delayLabel $it" } ?: "") + if (flagged) " $expired" else ""
            // The marked side is also named for a screen reader; the digits stay out of live regions on purpose.
            if (active && (clock.phase == Phase.Running || clock.phase == Phase.Paused)) stateDescription = activeLabel
            if (clock.phase == Phase.Ready || (active && clock.phase == Phase.Running)) {
                role = Role.Button
                onClick { latest(uptimeMillis()); true }
            }
        }
    BoxWithConstraints(face, contentAlignment = Alignment.Center) {
        val size = minOf(maxWidth * digitWidthFraction(time.length), maxHeight * .54f)
        val font = with(androidx.compose.ui.platform.LocalDensity.current) { size.toSp() }
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
            var baseline by remember { mutableStateOf(Float.NaN) }
            for (c in time) {
                if (c == ':') RaisedColon(size, baseline, ink)
                else androidx.compose.material3.Text(c.toString(), color = ink, fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold, fontSize = font, lineHeight = font, maxLines = 1,
                    onTextLayout = { baseline = it.getLineBaseline(0) })
            }
        }
        if (counter != null) TextMMD(counter, color = ink, fontSize = 18.sp,
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 8.dp, end = 16.dp))
        if (pending != null) TextMMD(pending, color = ink, fontSize = 18.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 8.dp, start = 16.dp))
        if (flagged) TextMMD("⚑", color = ink, fontSize = 24.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 29.dp))
    }
}

/**
 * The font's colon sits low because it is drawn for lowercase text. As in the launcher icon, the two dots are centred on
 * the digits instead: digits are about .714 em tall, dots are .18 of that and sit .224 of it above and below the middle.
 */
@Composable
private fun RaisedColon(size: androidx.compose.ui.unit.Dp, baseline: Float, ink: Color) {
    val em = with(androidx.compose.ui.platform.LocalDensity.current) { size.toPx() }
    Canvas(Modifier.width(size * .6f).fillMaxHeight()) {
        val digit = .714f * em
        val middle = if (baseline.isNaN()) this.size.height / 2 else baseline - digit / 2
        for (sign in listOf(-1f, 1f))
            drawCircle(ink, radius = .09f * digit, center = Offset(this.size.width / 2, middle + sign * .224f * digit))
    }
}

/** Line and frame are drawn in the face's own coordinates, so the rotated top face mirrors the bottom one. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMark(style: Highlight, barEdge: Float) {
    val w = size.width
    val h = size.height
    when (style) {
        Highlight.Line -> drawRect(Color.Black, Offset(w * .365f, h - .10f * w), Size(w * .27f, .03f * w))
        Highlight.Frame -> {
            val stroke = .027f * w
            val inset = stroke / 2
            // The centre bar hides the inner edge of both faces unless the game is running.
            drawRect(Color.Black, Offset(inset, inset + barEdge), Size(w - 2 * inset, h - 2 * inset - barEdge), style = Stroke(stroke))
        }
        Highlight.Inverse -> Unit
    }
}

@Preview(widthDp = 360, heightDp = 600)
@Composable
private fun BoardPreview() = AppTheme { Board(remember { mutableStateOf(Match()) }, {}) }
