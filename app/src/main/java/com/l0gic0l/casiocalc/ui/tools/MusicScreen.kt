@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.Music
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.effects.playTone
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.motion.rememberSeconds
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Notes and chords on a small piano, their pitches, and the lengths of notes at a tempo. */
@Composable
fun MusicScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "music", "note" to "69", "a4" to "440", "hertz" to "450", "bpm" to "120", "octave" to "4")
    val sound = form["mute"] != "1"
    ToolScreen(
        "Music", onBack, form, listOf("Piano", "Pitch", "Tempo"), initialTab,
        actions = {
            IconButton(onClick = { form["mute"] = if (sound) "1" else "0" }) {
                Icon(if (sound) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, contentDescription = if (sound) "Sound off" else "Sound on")
            }
        },
    ) { tab ->
        val a4 = form.number("a4")?.takeIf { it in 200.0..900.0 } ?: 440.0
        when (tab) {
            0 -> PianoTab(form, a4, sound)
            1 -> PitchTab(form, a4, sound)
            else -> TempoTab(form, sound)
        }
    }
}

@Composable
private fun PianoTab(form: ToolForm, a4: Double, sound: Boolean) {
    val note = form["note"].toIntOrNull()?.coerceIn(12, 131) ?: 69
    val kinds = listOf<Music.Chord?>(null) + Music.Chord.entries
    val chord = kinds[form.index("chord", kinds.size)]
    val octave = (form["octave"].toIntOrNull() ?: 4).coerceIn(1, 7)
    val notes = (chord?.steps ?: listOf(0)).map { note + it }
    var strikes by remember { mutableIntStateOf(0) }
    val tap = rememberTap()
    fun strike(root: Int) {
        tap()
        form["note"] = "$root"
        strikes++
        if (sound) playTone((chord?.steps ?: listOf(0)).map { Music.frequency((root + it).toDouble(), a4) })
    }
    StringCard(notes, a4, strikes)
    Keyboard(12 * (octave + 1), notes.toSet(), ::strike)
    StepperCard("Octaves $octave and ${octave + 1}", octave, 1..7, { form["octave"] = "$it" })
    ChoiceCard("Play", listOf("Note") + Music.Chord.entries.map { it.label }, form.index("chord", kinds.size), perRow = 3) { form["chord"] = "$it" }
    AnswerLines(
        notes.map { n ->
            val f = Music.frequency(n.toDouble(), a4)
            Line(Music.name(n), "${Quantity.figures(f, 6)} Hz", "MIDI $n, ${Quantity.figures(343 / f, 3)} m long in air")
        },
    )
    ToolEntries(form, Entry("a4", "The A above middle C", "440", unit = "Hz", note = "440 is the standard; many orchestras tune to 442"))
}

/** The names of the notes over the wave they make, which swings when they are struck and dies away. */
@Composable
private fun StringCard(notes: List<Int>, a4: Double, strikes: Int) {
    val scheme = MaterialTheme.colorScheme
    val seconds = rememberSeconds(decorativeMotion())
    val swing = remember { Animatable(0.25f) }
    LaunchedEffect(strikes) {
        if (strikes == 0) return@LaunchedEffect
        swing.snapTo(1f)
        swing.animateTo(0.25f, tween(1400))
    }
    val root = Music.frequency(notes[0].toDouble(), a4)
    Surface(shape = corner(32.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                RollingText(notes.joinToString(" ") { Music.name(it) }, Modifier.weight(1f), MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black))
                Text("${Quantity.figures(root, 5)} Hz", style = MaterialTheme.typography.titleMedium)
            }
            Canvas(Modifier.fillMaxWidth().height(84.dp).clearAndSetSemantics {}) {
                val path = Path()
                val t = seconds.floatValue
                val waves = notes.map { Music.frequency(it.toDouble(), a4) / root }
                var x = 0f
                while (x <= size.width) {
                    val at = x / size.width
                    // Pinned at both ends like a string.
                    val pinned = sin(at * PI.toFloat())
                    val y = waves.sumOf { sin(2 * PI * (4 * it * at) - 5.0 * t) } / waves.size * pinned * swing.value
                    val py = center.y + (y * size.height * 0.46).toFloat()
                    if (x == 0f) path.moveTo(x, py) else path.lineTo(x, py)
                    x += 3f
                }
                drawPath(path, scheme.primary, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

private val whites = listOf(0, 2, 4, 5, 7, 9, 11)
private val blacks = listOf(1 to 1, 3 to 2, 6 to 4, 8 to 5, 10 to 6)

/** Two octaves of keys up from [lowest]. */
@Composable
private fun Keyboard(lowest: Int, down: Set<Int>, onStrike: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth / 14
        Box(Modifier.fillMaxWidth().height(172.dp)) {
            for (octave in 0..1) for ((i, step) in whites.withIndex()) {
                val note = lowest + 12 * octave + step
                PianoKey(note, note in down, Color(0xFFFDFCF8), scheme.primary, Modifier.offset(width * (7 * octave + i)).size(width, 172.dp).padding(horizontal = 1.dp), if (step == 0) Music.name(note) else null, onStrike)
            }
            for (octave in 0..1) for ((step, before) in blacks) {
                val note = lowest + 12 * octave + step
                PianoKey(note, note in down, Color(0xFF23252B), scheme.tertiary, Modifier.offset(width * (7 * octave + before) - width * 0.31f).size(width * 0.62f, 106.dp), null, onStrike)
            }
        }
    }
}

@Composable
private fun PianoKey(note: Int, down: Boolean, colour: Color, lit: Color, modifier: Modifier, label: String?, onStrike: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (down) lit else colour, MaterialTheme.motionScheme.fastEffectsSpec(), label = "key")
    val sink by animateFloatAsState(if (down) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "sink")
    val strike by rememberUpdatedState(onStrike)
    Box(
        modifier.graphicsLayer { translationY = 5.dp.toPx() * sink }.background(fill, RoundedCornerShape(bottomStart = 9.dp, bottomEnd = 9.dp, topStart = 3.dp, topEnd = 3.dp))
            .then(if (label != null || colour.red > 0.5f) Modifier.background(scheme.outline.copy(alpha = 0.06f), RoundedCornerShape(9.dp)) else Modifier)
            // A piano speaks when the finger lands, not when it lifts.
            .pointerInput(note) { awaitEachGesture { awaitFirstDown(); strike(note) } }
            .semantics(mergeDescendants = true) {
                contentDescription = Music.name(note)
                role = Role.Button
                onClick { strike(note); true }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (label != null) Text(label, style = MaterialTheme.typography.labelSmall, color = if (down) scheme.onPrimary else Color(0xFF55585F), modifier = Modifier.padding(bottom = 8.dp).clearAndSetSemantics {})
    }
}

@Composable
private fun PitchTab(form: ToolForm, a4: Double, sound: Boolean) {
    val hertz = form.number("hertz")
    ToolEntries(
        form,
        Entry("hertz", "Frequency", unit = "Hz", error = "Between 8 and 20 000 Hz".takeIf { hertz != null && hertz !in 8.0..20_000.0 }),
        Entry("a4", "The A above middle C", "440", unit = "Hz"),
    )
    if (hertz == null || hertz !in 8.0..20_000.0) return
    val (note, cents) = Music.nearest(hertz, a4)
    val scheme = MaterialTheme.colorScheme
    val needle by animateFloatAsState(cents.toFloat(), MaterialTheme.motionScheme.slowSpatialSpec(), label = "needle")
    val good = abs(cents) < 5
    Surface(shape = corner(32.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("The nearest note", style = MaterialTheme.typography.titleMedium)
            RollingText(Music.name(note), style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Black))
            Canvas(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp).clearAndSetSemantics {}) {
                fun x(c: Float) = size.width * (c + 50) / 100
                for (c in -50..50 step 5) {
                    val tall = if (c % 25 == 0) 30.dp else 16.dp
                    drawLine(scheme.onPrimaryContainer.copy(alpha = if (c == 0) 1f else 0.4f), androidx.compose.ui.geometry.Offset(x(c.toFloat()), size.height - tall.toPx()), androidx.compose.ui.geometry.Offset(x(c.toFloat()), size.height), 2.dp.toPx())
                }
                drawLine(if (good) scheme.primary else scheme.error, androidx.compose.ui.geometry.Offset(x(needle), 0f), androidx.compose.ui.geometry.Offset(x(needle), size.height), 5.dp.toPx(), StrokeCap.Round)
            }
            Text(if (good) "In tune" else "${Quantity.figures(abs(cents), 3)} cents ${if (cents > 0) "too high" else "too low"}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
        }
    }
    AnswerLines((note - 1..note + 1).map { Line(Music.name(it), "${Quantity.figures(Music.frequency(it.toDouble(), a4), 6)} Hz", strong = it == note) })
    if (sound) MainButton("Listen", Icons.Default.PlayArrow) { playTone(listOf(hertz)) }
}

@Composable
private fun TempoTab(form: ToolForm, sound: Boolean) {
    val bpm = form.number("bpm")?.takeIf { it in 20.0..400.0 }
    var running by remember { mutableStateOf(false) }
    var beat by remember { mutableIntStateOf(-1) }
    val tempo by rememberUpdatedState(bpm ?: 120.0)
    val loud by rememberUpdatedState(sound)
    LaunchedEffect(running) {
        beat = -1
        if (!running) return@LaunchedEffect
        // Each beat is timed from the one before, not from when this woke up, so it does not drift.
        var next = SystemClock.uptimeMillis().toDouble()
        while (true) {
            beat++
            if (loud) playTone(listOf(if (beat % 4 == 0) 1320.0 else 880.0), 0.08)
            next += 60_000 / tempo
            delay((next - SystemClock.uptimeMillis()).toLong().coerceAtLeast(1))
        }
    }
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(32.dp), color = scheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { for (i in 0..3) Beat(i, running && beat >= 0 && beat % 4 == i, beat) }
            RollingText(bpm?.let { Quantity.figures(it, 4) } ?: "–", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black))
            Text("beats a minute", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
        }
    }
    MainButton(if (running) "Stop" else "Start the beat", if (running) Icons.Default.Stop else Icons.Default.PlayArrow) { running = !running }
    TapTempo { form["bpm"] = "$it" }
    ToolEntries(form, Entry("bpm", "Tempo", unit = "bpm", keyboard = KeyboardType.Decimal, error = "Between 20 and 400".takeIf { form.number("bpm") != null && bpm == null }))
    Slider(value = (bpm ?: 120.0).toFloat(), onValueChange = { form["bpm"] = "${it.roundToInt()}" }, valueRange = 40f..240f, modifier = Modifier.semantics { contentDescription = "Tempo slider" })
    if (bpm == null) return
    SectionTitle("Note lengths")
    AnswerLines(Music.lengths.map { (name, beats) -> Music.milliseconds(beats, bpm).let { Line(name, "${Quantity.figures(it, 5)} ms", "${Quantity.figures(1000 / it, 3)} a second") } })
    AnswerLines(listOf(Line("A bar of four", "${Quantity.figures(Music.milliseconds(4.0, bpm) / 1000, 4)} s"), Line("Sixteen bars", "${Quantity.figures(Music.milliseconds(64.0, bpm) / 1000, 4)} s")))
}

@Composable
private fun Beat(index: Int, on: Boolean, beat: Int) {
    val scheme = MaterialTheme.colorScheme
    val shape = rememberMorphingShape(if (on) (if (index == 0) MaterialShapes.SoftBurst else MaterialShapes.Cookie9Sided) else MaterialShapes.Circle, turn = 90f)
    val fill by animateColorAsState(if (on) (if (index == 0) scheme.tertiary else scheme.primary) else scheme.surfaceContainerHighest, MaterialTheme.motionScheme.fastEffectsSpec(), label = "beat")
    val size by animateFloatAsState(if (on) 1f else 0.72f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "size")
    Box(Modifier.size(62.dp).graphicsLayer { scaleX = size; scaleY = size }.background(fill, shape).semantics { if (on) contentDescription = "Beat ${beat % 4 + 1}" })
}

/** Works the tempo out from taps, forgetting them after two seconds of silence. */
@Composable
private fun TapTempo(onTempo: (Int) -> Unit) {
    var taps by remember { mutableStateOf(emptyList<Long>()) }
    val feel = rememberTap()
    FilledTonalButton(
        onClick = {
            feel()
            val now = SystemClock.uptimeMillis()
            taps = (if (taps.isNotEmpty() && now - taps.last() > 2000) emptyList() else taps.takeLast(7)) + now
            if (taps.size > 1) onTempo((60_000.0 * (taps.size - 1) / (taps.last() - taps.first())).roundToInt().coerceIn(20, 400))
        },
        shapes = androidx.compose.material3.ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().height(56.dp),
    ) {
        Icon(Icons.Default.TouchApp, contentDescription = null)
        Text(if (taps.size < 2) "Tap the beat here" else "Keep tapping", modifier = Modifier.padding(start = 10.dp).width(150.dp))
    }
}
