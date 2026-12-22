package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.tools.Orbits
import com.l0gic0l.casiocalc.math.tools.Planet
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.ConnectedChoice
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.overMargin
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.motion.rememberSeconds
import com.l0gic0l.casiocalc.ui.theme.corner
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Days that pass in a second of the animation. */
private val speeds = listOf("Week" to 7.0, "Month" to 30.44, "Year" to 365.25, "Decade" to 3652.5)

/** The Sun's planets where they are now, set in motion on request, with a visitor's weight and age on each. */
@Composable
fun PlanetScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "planets", "planet" to "MARS", "weight" to "75", "born" to "2000-01-01", "speed" to "1")
    ToolScreen("Planets", onBack, form) {
        val planet = Planet.entries.firstOrNull { it.name == form["planet"] } ?: Planet.MARS
        val today = remember { LocalDate.now() }
        var day by rememberSaveable { mutableDoubleStateOf(today.toEpochDay() + 0.5) }
        SkyCard(planet, { day }, today, form.index("speed", speeds.size), { form["speed"] = "$it" }, { day = it }) { form["planet"] = it.name }
        val shelf = rememberScrollState()
        val place = with(LocalDensity.current) { (102.dp * planet.ordinal - 120.dp).roundToPx() }
        LaunchedEffect(place) { shelf.animateScrollTo(place.coerceAtLeast(0)) }
        Row(Modifier.overMargin().fillMaxWidth().horizontalScroll(shelf).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (p in Planet.entries) Ball(p, p == planet) { form["planet"] = p.name }
        }
        SectionTitle("You on ${if (planet == Planet.MOON) "the Moon" else planet.label}")
        ToolEntries(form, Entry("weight", "Your weight on the Earth", unit = "kg", note = "Pounds work as well: the answer is in the same unit"))
        val born = form.date("born", LocalDate.of(2000, 1, 1))
        DateRow("Born", born) { form["born"] = it.toString() }
        val weight = form.number("weight")
        val days = ChronoUnit.DAYS.between(born, today)
        AnswerTiles(
            listOfNotNull(
                weight?.takeIf { it > 0 }?.let { "Scales would show" to Quantity.figures(planet.weight(it), 4) },
                if (days >= 0) "Your age in its years" to Quantity.figures(planet.age(days.toDouble()), 4) else null,
            ),
        )
        if (planet != Planet.EARTH && days >= 0) {
            val birthdays = (planet.age(days.toDouble())).toLong() + 1
            AnswerLines(listOf(Line("Your birthday number $birthdays there", born.plusDays(Math.ceil(birthdays * planet.year).toLong()).format(LONG_DATE))))
        }
        SectionTitle(planet.label)
        Facts(planet, day)
        ToolNote("Places from JPL's orbital elements, good to a degree until 2050. The orbits are drawn closer together than they are. Other figures from NASA's fact sheets.")
    }
}

private fun light(seconds: Double) = if (seconds < 90) "${Quantity.figures(seconds, 3)} s" else if (seconds < 7200) "${Quantity.figures(seconds / 60, 3)} min" else "${Quantity.figures(seconds / 3600, 3)} h"

@Composable
private fun Facts(p: Planet, day: Double) {
    val earth = Planet.EARTH
    val km = when (p) {
        earth -> null
        Planet.MOON -> p.distance * 1e6
        else -> Orbits.place(p, Math.floor(day) + 0.5).to(Orbits.place(earth, Math.floor(day) + 0.5)) * Orbits.AU
    }
    if (km != null) AnswerTiles(listOf("From the Earth that day" to "${Quantity.figures(km / 1e6, 4)} million km", "Light takes" to light(km / 299_792.458)))
    fun times(x: Double) = "${Quantity.figures(x, 3)} × the Earth's"
    AnswerLines(
        listOf(
            Line("Gravity", "${Quantity.figures(p.gravity, 3)} m/s²", if (p == earth) null else times(p.gravity / earth.gravity)),
            Line("Radius", "${Quantity.figures(p.radius, 5)} km", if (p == earth) null else times(p.radius / earth.radius)),
            Line("Mass", "${Quantity.figures(p.mass, 4)} × 10²⁴ kg", if (p == earth) null else times(p.mass / earth.mass)),
            Line(if (p == Planet.MOON) "Once round the Earth" else "Year", if (p.year < 1000) "${Quantity.figures(p.year, 4)} days" else "${Quantity.figures(p.year / 365.25, 4)} years"),
            Line("From noon to noon", if (p.day < 100) "${Quantity.figures(p.day, 3)} h" else "${Quantity.figures(p.day / 24, 4)} days"),
            Line("Mean temperature", "${p.celsius} °C".replace('-', '−')),
            Line(if (p == Planet.MOON) "From the Earth, on average" else "From the Sun, on average", "${Quantity.figures(p.distance, 4)} million km"),
            Line("Speed to escape", "${Quantity.figures(p.escapeSpeed, 3)} km/s"),
        ),
    )
}

private val SPACE = Color(0xFF0B1022)
private val STAR = Color(0xFFDDE4FF)

/** The map with its controls: a night sky, whatever the theme. */
@Composable
private fun SkyCard(planet: Planet, day: () -> Double, today: LocalDate, speed: Int, onSpeed: (Int) -> Unit, onDay: (Double) -> Unit, onPick: (Planet) -> Unit) {
    var playing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(playing, speed) {
        if (!playing) return@LaunchedEffect
        var last = withInfiniteAnimationFrameNanos { it }
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                // The elements lose their footing further out, so the clock starts over at 2100.
                val next = day() + (now - last) / 1e9 * speeds[speed].second
                onDay(if (next > 47_482) today.toEpochDay() + 0.5 else next)
                last = now
            }
        }
    }
    Surface(shape = corner(32.dp), color = SPACE, contentColor = STAR, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OrbitMap(planet, day, onPick)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(LocalDate.ofEpochDay(Math.floor(day()).toLong()).format(LONG_DATE), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(if (playing) "${speeds[speed].first} a second" else "Tap a planet, or set them going", style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalIconButton(onClick = { playing = false; onDay(today.toEpochDay() + 0.5) }) { Icon(Icons.Default.Today, contentDescription = "Back to today") }
                FilledIconButton(onClick = { playing = !playing }, modifier = Modifier.size(56.dp)) {
                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (playing) "Stop the planets" else "Set the planets going")
                }
            }
            if (playing) ConnectedChoice(speeds.map { it.first }, speed, onSelect = onSpeed)
        }
    }
}

/** Distances are drawn as their 0.45th power, or the inner planets would vanish in the Sun. */
private fun drawnAt(p: Orbits.Place, scale: Float): Offset {
    val r = hypot(p.x, p.y)
    val shown = r.pow(0.45) * scale
    val a = atan2(p.y, p.x)
    return Offset((shown * cos(a)).toFloat(), (-shown * sin(a)).toFloat())
}

@Composable
private fun OrbitMap(planet: Planet, day: () -> Double, onPick: (Planet) -> Unit) {
    val moving = decorativeMotion()
    val seconds = rememberSeconds(moving)
    val arrival by rememberDrawIn(true)
    val measurer = rememberTextMeasurer()
    val stars = remember { Random(7).let { r -> List(110) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }
    val orbits = remember { Orbits.planets.associateWith { p -> Orbits.path(p, 9_500.0, 120) } }
    val pick by rememberUpdatedState(onPick)
    val scaleOf = { width: Float -> width / 2 * 0.95f / 49.3.pow(0.45).toFloat() }
    Canvas(
        Modifier.fillMaxWidth().widthIn(max = 480.dp).aspectRatio(1f).pointerInput(Unit) {
            detectTapGestures { at ->
                val scale = scaleOf(size.width.toFloat())
                val centre = Offset(size.width / 2f, size.height / 2f)
                val near = Orbits.planets.minBy { (centre + drawnAt(Orbits.place(it, day()), scale) - at).getDistance() }
                if ((centre + drawnAt(Orbits.place(near, day()), scale) - at).getDistance() < 48.dp.toPx()) pick(near)
            }
        }.semantics { contentDescription = "Map of the planets round the Sun" },
    ) {
        val scale = scaleOf(size.width)
        for ((x, y, z) in stars) {
            val twinkle = if (moving) 0.55f + 0.45f * sin(seconds.floatValue * (0.5f + z) + 40 * z) else 0.8f
            drawCircle(STAR.copy(alpha = (0.25f + 0.55f * z) * twinkle), (0.5f + z).dp.toPx(), Offset(x * size.width, y * size.height))
        }
        for ((p, places) in orbits) {
            val path = Path()
            places.forEachIndexed { i, place -> drawnAt(place, scale * arrival).let { if (i == 0) path.moveTo(center.x + it.x, center.y + it.y) else path.lineTo(center.x + it.x, center.y + it.y) } }
            path.close()
            drawPath(path, if (p == planet) STAR.copy(alpha = 0.75f) else STAR.copy(alpha = 0.18f), style = Stroke((if (p == planet) 1.6f else 1f).dp.toPx()))
        }
        val beat = 1f + 0.05f * sin(seconds.floatValue * 1.6f)
        drawCircle(Brush.radialGradient(listOf(Color(0xCCFFD257), Color(0x33FF9E2C), Color.Transparent), center, 30.dp.toPx() * beat), 30.dp.toPx() * beat)
        drawCircle(Color(0xFFFFE08A), 9.dp.toPx())
        val now = day()
        for (p in Orbits.planets) {
            // They spiral out from the Sun to their places when the screen opens.
            val spin = (1 - arrival) * 2.4f
            val flat = drawnAt(Orbits.place(p, now), scale * arrival)
            val at = center + Offset(flat.x * cos(spin) - flat.y * sin(spin), flat.x * sin(spin) + flat.y * cos(spin))
            val r = when { p.radius > 50_000 -> 9.5f; p.radius > 20_000 -> 7.5f; p.radius > 5_000 -> 5.5f; else -> 4f }.dp.toPx()
            if (p == planet) drawCircle(STAR, r + 5.dp.toPx() + 1.5.dp.toPx() * sin(seconds.floatValue * 3), at, style = Stroke(1.5.dp.toPx()))
            globe(p, at, r, 0f)
            if (p == planet) {
                val name = measurer.measure(p.label, TextStyle(color = STAR, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                val x = (at.x - name.size.width / 2).coerceIn(0f, size.width - name.size.width)
                val below = at.y + r + 9.dp.toPx()
                drawText(name, topLeft = Offset(x, if (below + name.size.height > size.height) at.y - r - 9.dp.toPx() - name.size.height else below))
            }
        }
    }
}

/** One planet to choose, turning while it is the chosen one. */
@Composable
private fun Ball(p: Planet, chosen: Boolean, onTap: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val seconds = rememberSeconds(chosen && decorativeMotion())
    val size by animateFloatAsState(if (chosen) 1f else 0.72f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "ball")
    Surface(shape = corner(24.dp), color = if (chosen) scheme.primaryContainer else scheme.surfaceContainer, contentColor = if (chosen) scheme.onPrimaryContainer else scheme.onSurface) {
        Column(Modifier.clip(corner(24.dp)).clickable(onClickLabel = "Choose", onClick = onTap).padding(horizontal = 12.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Canvas(Modifier.size(72.dp, 56.dp).clearAndSetSemantics {}) { globe(p, center, 25.dp.toPx() * size, seconds.floatValue * 0.06f) }
            Text(p.label, style = MaterialTheme.typography.labelLarge, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

/** A marking on a globe: where it lies in degrees and its width and height as parts of the radius. */
private class Mark(val east: Float, val north: Float, val width: Float, val height: Float, val argb: Long)

private val marks: Map<Planet, List<Mark>> = mapOf(
    Planet.MERCURY to listOf(Mark(0f, 20f, 0.4f, 0.36f, 0x55605C57), Mark(70f, -30f, 0.55f, 0.5f, 0x55605C57), Mark(160f, 10f, 0.35f, 0.3f, 0x55605C57), Mark(240f, -10f, 0.5f, 0.46f, 0x55605C57), Mark(310f, 40f, 0.3f, 0.28f, 0x55605C57)),
    Planet.VENUS to listOf(Mark(0f, 30f, 1.4f, 0.22f, 0x55FFF3D6), Mark(120f, -5f, 1.5f, 0.26f, 0x55B98A45), Mark(230f, -40f, 1.3f, 0.2f, 0x55FFF3D6)),
    Planet.EARTH to listOf(Mark(0f, 15f, 0.7f, 0.95f, 0xFF4E9A51), Mark(25f, 45f, 0.8f, 0.5f, 0xFF5FA85A), Mark(110f, 40f, 1.1f, 0.7f, 0xFF4E9A51), Mark(130f, -25f, 0.5f, 0.36f, 0xFFB08D4F), Mark(260f, 40f, 0.8f, 0.7f, 0xFF4E9A51), Mark(295f, -15f, 0.5f, 0.8f, 0xFF3F8B48), Mark(0f, 90f, 1.3f, 0.34f, 0xFFF4F8FF), Mark(0f, -90f, 1.4f, 0.36f, 0xFFF4F8FF)),
    Planet.MOON to listOf(Mark(-20f, 25f, 0.7f, 0.6f, 0x668A8A8A), Mark(35f, 10f, 0.5f, 0.45f, 0x668A8A8A), Mark(5f, -50f, 0.22f, 0.2f, 0x99F5F5F5), Mark(150f, 0f, 0.4f, 0.4f, 0x558A8A8A), Mark(230f, -20f, 0.5f, 0.45f, 0x558A8A8A)),
    Planet.MARS to listOf(Mark(10f, -10f, 1f, 0.34f, 0x88803A22), Mark(130f, 15f, 0.7f, 0.4f, 0x88803A22), Mark(240f, -25f, 0.9f, 0.36f, 0x88803A22), Mark(0f, 90f, 0.9f, 0.24f, 0xFFF8F1EC), Mark(0f, -90f, 0.7f, 0.18f, 0xFFF8F1EC)),
    Planet.JUPITER to listOf(Mark(40f, -24f, 0.5f, 0.26f, 0xFFC4553B)),
    Planet.NEPTUNE to listOf(Mark(30f, -20f, 0.5f, 0.24f, 0x99253F9E), Mark(200f, 25f, 0.6f, 0.08f, 0xAAE6EEFF), Mark(70f, 40f, 0.5f, 0.07f, 0xAAE6EEFF)),
    Planet.PLUTO to listOf(Mark(0f, -5f, 0.9f, 0.7f, 0xAAF2E3D0), Mark(140f, 0f, 0.9f, 0.5f, 0x88704A35), Mark(250f, -10f, 0.8f, 0.4f, 0x88704A35)),
)

private val bands: Map<Planet, List<Triple<Float, Float, Long>>> = mapOf(
    Planet.JUPITER to listOf(Triple(-0.62f, 0.16f, 0x77A8693A), Triple(-0.26f, 0.2f, 0x99B5713F), Triple(0.18f, 0.18f, 0x99A8653A), Triple(0.56f, 0.14f, 0x66A8693A)),
    Planet.SATURN to listOf(Triple(-0.5f, 0.16f, 0x55B4924F), Triple(0f, 0.18f, 0x44B4924F), Triple(0.45f, 0.16f, 0x55B4924F)),
    Planet.URANUS to listOf(Triple(0.3f, 0.5f, 0x22FFFFFF)),
)

/** [p] as a globe at [at], lit from the upper left. [turn] counts revolutions, which carry its markings along. */
private fun DrawScope.globe(p: Planet, at: Offset, r: Float, turn: Float) {
    val base = Color(p.argb)
    fun ring(front: Boolean) {
        if (p != Planet.SATURN) return
        rotate(-18f, at) {
            for ((wide, colour) in listOf(2.05f to Color(0xCCD8C08A), 1.62f to Color(0x99B79A5E))) {
                val w = wide * r
                val h = w * 0.3f
                drawArc(colour, if (front) 0f else 180f, 180f, false, Offset(at.x - w, at.y - h), Size(2 * w, 2 * h), style = Stroke(r * 0.26f))
            }
        }
    }
    ring(front = false)
    val disc = Path().apply { addOval(Rect(at, r)) }
    clipPath(disc) {
        drawCircle(base, r, at)
        for ((y, h, colour) in bands[p].orEmpty()) drawRect(Color(colour), Offset(at.x - r, at.y + (y - h / 2) * r), Size(2 * r, h * r))
        for (m in marks[p].orEmpty()) {
            val lat = Math.toRadians(m.north.toDouble()).toFloat()
            val angle = 2 * PI.toFloat() * turn + Math.toRadians(m.east.toDouble()).toFloat()
            // The caps at the poles stay put; everything else goes round the back.
            val pole = Math.abs(m.north) == 90f
            val facing = if (pole) 1f else cos(angle)
            if (facing <= 0.02f) continue
            val x = at.x + if (pole) 0f else r * cos(lat) * sin(angle)
            val y = at.y - r * sin(lat)
            val w = m.width * r * facing
            drawOval(Color(m.argb), Offset(x - w / 2, y - m.height * r / 2), Size(w, m.height * r))
        }
        val light = at - Offset(r * 0.45f, r * 0.45f)
        drawCircle(Brush.radialGradient(0f to lerp(base, Color.White, 0.75f).copy(alpha = 0.55f), 0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.6f), center = light, radius = r * 1.75f), r, at)
    }
    ring(front = true)
}
