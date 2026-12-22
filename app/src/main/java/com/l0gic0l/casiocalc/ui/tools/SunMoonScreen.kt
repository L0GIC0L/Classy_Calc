package com.l0gic0l.casiocalc.ui.tools

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.l0gic0l.casiocalc.data.SunLocation
import com.l0gic0l.casiocalc.math.tools.MoonDay
import com.l0gic0l.casiocalc.math.tools.Polar
import com.l0gic0l.casiocalc.math.tools.Span
import com.l0gic0l.casiocalc.math.tools.SunDay
import com.l0gic0l.casiocalc.math.tools.SunMoon
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.morphPath
import com.l0gic0l.casiocalc.ui.expressive.sideShape
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.motion.rememberSeconds
import com.l0gic0l.casiocalc.ui.theme.corner
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")
private val DAY_TIME = DateTimeFormatter.ofPattern("d MMM HH:mm")

private fun clock(t: ZonedDateTime?) = t?.format(CLOCK) ?: "none"

private fun range(s: Span) = if (Duration.between(s.start, s.end) >= DAY) "all day" else "${clock(s.start)} – ${clock(s.end)}"

private val DAY = Duration.ofHours(24).minusMinutes(1)

/** Both spans of a kind of light on one line, morning and evening. */
private fun ranges(morning: Span?, evening: Span?) = listOfNotNull(morning, evening).joinToString("  ·  ", transform = ::range).ifEmpty { "none" }

private fun length(d: Duration) = "${d.toHours()} h ${d.toMinutes() % 60} min"

private fun coordinate(x: Double) = String.format(Locale.US, "%.4f", x)

/** The newest position the device already knows, from the network or passive provider; null when it knows none or access is missing. */
@Suppress("MissingPermission")
private fun lastKnown(context: Context): Location? {
    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    return listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
        .maxByOrNull { it.time }
}

/** One fresh fix from the network provider, or null after a timeout, refusal or error. */
@Suppress("MissingPermission")
private fun currentFix(context: Context, done: (Location?) -> Unit) {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (manager == null || context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
        !runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
    ) return done(null)
    val cancel = androidx.core.os.CancellationSignal()
    val main = android.os.Handler(android.os.Looper.getMainLooper())
    var finished = false
    fun finish(fix: Location?) { if (!finished) { finished = true; main.removeCallbacksAndMessages(null); done(fix) } }
    main.postDelayed({ cancel.cancel(); finish(null) }, 30_000)
    runCatching {
        androidx.core.location.LocationManagerCompat.getCurrentLocation(
            manager, LocationManager.NETWORK_PROVIDER, cancel, androidx.core.content.ContextCompat.getMainExecutor(context),
        ) { fix -> finish(fix) }
    }.onFailure { finish(null) }
}

/**
 * Sun and moon for a place and day. [today] decides which day is "today" and when "now" is, so a screenshot can
 * pin both; its zone is the device's.
 */
@Composable
fun SunMoonScreen(
    vm: CalcViewModel,
    onBack: () -> Unit,
    today: ZonedDateTime = ZonedDateTime.now(),
) {
    val zone: ZoneId = today.zone
    val location = vm.sunLocation
    val context = LocalContext.current
    var epochDay by rememberSaveable { mutableLongStateOf(today.toLocalDate().toEpochDay()) }
    val date = LocalDate.ofEpochDay(epochDay)
    var latText by rememberSaveable { mutableStateOf(coordinate(location.lat)) }
    var lonText by rememberSaveable { mutableStateOf(coordinate(location.lon)) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var failed by rememberSaveable { mutableStateOf(false) }

    fun say(text: String?, wrong: Boolean = false) {
        message = text
        failed = wrong
    }

    fun setPlace(lat: Double, lon: Double, name: String) {
        vm.updateSunLocation(SunLocation(lat, lon, name))
        latText = coordinate(lat)
        lonText = coordinate(lon)
    }

    fun useDeviceLocation() {
        val known = lastKnown(context)
        if (known != null) {
            say(null)
            setPlace(known.latitude, known.longitude, "My location")
            return
        }
        // Nothing cached (a fresh device): ask the network provider for one fix.
        say("Finding your location…")
        currentFix(context) { fix ->
            if (fix == null) {
                say("Location not available; type it in", wrong = true)
            } else {
                say(null)
                setPlace(fix.latitude, fix.longitude, "My location")
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) useDeviceLocation() else say("Location permission denied; type the place in", wrong = true)
    }

    fun edited(lat: String, lon: String) {
        val la = degrees(lat, 90.0)
        val lo = degrees(lon, 180.0)
        if (la != null && lo != null) {
            vm.updateSunLocation(SunLocation(la, lo, "Custom"))
            say(null)
        }
    }

    ToolScreen(
        "Sun & moon", onBack,
        actions = {
            TextButton(onClick = {
                setPlace(SunLocation().lat, SunLocation().lon, SunLocation().name)
                epochDay = today.toLocalDate().toEpochDay()
                say(null)
            }, shapes = ButtonDefaults.shapes()) { Text("Reset") }
        },
    ) {
        val sun = remember(date, location, zone) { SunMoon.sunDay(date, location.lat, location.lon, zone) }
        val moon = remember(date, location, zone) { SunMoon.moonDay(date, location.lat, location.lon, zone) }
        val path = remember(date, location, zone) { SunMoon.sunPath(date, location.lat, location.lon, zone, STEPS) }
        val onDate = { d: LocalDate -> epochDay = d.toEpochDay() }

        SunCard(sun, path, location, date, today)
        DayRow(date, today.toLocalDate(), onDate)
        when (sun.polar) {
            Polar.ALWAYS_UP -> ToolNote("The sun does not set today")
            Polar.ALWAYS_DOWN -> ToolNote("The sun does not rise today")
            Polar.NONE -> AnswerTiles(listOf("Sunrise" to clock(sun.sunrise), "Sunset" to clock(sun.sunset)))
        }
        val before = remember(date, location, zone) { SunMoon.sunDay(date.minusDays(1), location.lat, location.lon, zone).dayLength }
        val highest = remember(sun, location) { SunMoon.sunPosition(sun.noon.toInstant(), location.lat, location.lon).altitude }
        AnswerLines(
            listOf(
                Line("Day length", length(sun.dayLength), change(sun.dayLength.minus(before))),
                Line("Solar noon", clock(sun.noon), if (highest >= 0) "${oneDigit(highest)} above the horizon" else "${oneDigit(-highest)} below the horizon"),
            ),
        )

        SectionTitle("Place")
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            fun wrong(text: String, limit: Int) = "Between −$limit and $limit".takeIf { degrees(text, limit.toDouble()) == null }
            Box(Modifier.weight(1f)) {
                EntryRow(Entry("lat", "Latitude", unit = "°", note = "south is negative"), latText, sideShape(0, 2), wrong(latText, 90)) { latText = it; edited(it, lonText) }
            }
            Box(Modifier.weight(1f)) {
                EntryRow(Entry("lon", "Longitude", unit = "°", note = "west is negative"), lonText, sideShape(1, 2), wrong(lonText, 180)) { lonText = it; edited(latText, it) }
            }
        }
        SideButton("Use my location", Modifier.fillMaxWidth(), Icons.Default.MyLocation) {
            if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) useDeviceLocation()
            else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        ToolNote(message ?: "${location.name}, times in ${zone.id}", wrong = failed)

        SectionTitle("Light")
        // The marks have the colours of the sky in the picture above. A light that the sun never sinks out of lasts all day.
        fun twilight(name: String, s: Span?, limit: Double, note: String) =
            Line(name, s?.let(::range) ?: if (path.min() > limit) "all day" else "none", note, mark = skyAt(limit.toFloat()).second)
        AnswerLines(
            listOf(
                Line("Golden hour", ranges(sun.goldenMorning, sun.goldenEvening), mark = skyAt(-0.8f).second),
                Line("Blue hour", ranges(sun.blueMorning, sun.blueEvening), mark = skyAt(-5f).second),
                twilight("Civil twilight", sun.civil, SunMoon.CIVIL_ALTITUDE, "Bright enough to see by"),
                twilight("Nautical twilight", sun.nautical, SunMoon.NAUTICAL_ALTITUDE, "The horizon can be made out"),
                twilight("Astronomical twilight", sun.astronomical, SunMoon.ASTRONOMICAL_ALTITUDE, "Outside it the night is fully dark"),
            ),
        )

        SectionTitle("Moon")
        MoonCard(moon, date, zone, south = location.lat < 0, onDate)
        fun until(t: ZonedDateTime) = ChronoUnit.DAYS.between(date, t.toLocalDate()).let { if (it == 0L) "that day" else if (it == 1L) "a day later" else "$it days later" }
        AnswerLines(
            listOf(
                Line("Moonrise", if (moon.rise == null) "none today" else clock(moon.rise)),
                Line("Moonset", if (moon.set == null) "none today" else clock(moon.set)),
                Line("Next new moon", moon.nextNew.format(DAY_TIME), until(moon.nextNew)),
                Line("Next full moon", moon.nextFull.format(DAY_TIME), until(moon.nextFull)),
            ),
        )

        SectionTitle("${date.year}")
        YearCard(date, location, zone, onDate)
    }
}

/** A coordinate as typed, or null when it is no angle up to [limit]. */
private fun degrees(text: String, limit: Double) = text.replace(',', '.').replace('−', '-').trim().toDoubleOrNull()?.takeIf { it in -limit..limit }

private fun oneDigit(x: Double) = String.format(Locale.US, "%.1f°", x)

/** How much a day gained on the one before it. */
private fun change(d: Duration): String {
    val s = d.abs().seconds
    val text = if (s >= 60) "${s / 60} min ${s % 60} s" else "$s s"
    return if (s == 0L) "as long as the day before" else "$text ${if (d.isNegative) "shorter" else "longer"} than the day before"
}

private fun compass(azimuth: Double): String =
    listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[((azimuth + 22.5) / 45).toInt() % 8]

/** The day, with the ones before and after it a tap away. */
@Composable
private fun DayRow(date: LocalDate, today: LocalDate, onDate: (LocalDate) -> Unit) {
    val tap = rememberTap()
    val name = when (ChronoUnit.DAYS.between(today, date)) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Yesterday"
        else -> "Date"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilledTonalIconButton(onClick = { tap(); onDate(date.minusDays(1)) }, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "The day before") }
        Box(Modifier.weight(1f)) { DateRow(name, date, onPick = onDate) }
        FilledTonalIconButton(onClick = { tap(); onDate(date.plusDays(1)) }, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "The day after") }
    }
}

// ---- The sky ----------------------------------------------------------------------------------

private val SPACE = Color(0xFF0B1022)
private val STAR = Color(0xFFDDE4FF)

/** The colours of the sky by the altitude of the sun: high up, and down at the horizon. */
private val skies = listOf(
    Triple(-18f, Color(0xFF070B22), Color(0xFF0D1436)),
    Triple(-12f, Color(0xFF0C1438), Color(0xFF1D2A68)),
    Triple(-6f, Color(0xFF18285F), Color(0xFF5B4E96)),
    Triple(-4f, Color(0xFF233A7C), Color(0xFFB3607F)),
    Triple(-0.8f, Color(0xFF35559D), Color(0xFFFF9457)),
    Triple(3f, Color(0xFF3C74BE), Color(0xFFFFC987)),
    Triple(8f, Color(0xFF2B76CF), Color(0xFFA9D3F2)),
    Triple(25f, Color(0xFF1B66C9), Color(0xFF7DBDF2)),
)

private fun skyAt(altitude: Float): Pair<Color, Color> {
    val i = skies.indexOfFirst { it.first >= altitude }
    if (i == 0) return skies[0].second to skies[0].third
    if (i < 0) return skies.last().second to skies.last().third
    val (a, b) = skies[i - 1] to skies[i]
    val t = (altitude - a.first) / (b.first - a.first)
    return lerp(a.second, b.second, t) to lerp(a.third, b.third, t)
}

/** A small picture to be stretched smoothly over a large space. */
private inline fun picture(width: Int, height: Int, colour: (Int, Int) -> Color): ImageBitmap {
    val pixels = IntArray(width * height)
    for (y in 0 until height) for (x in 0 until width) pixels[y * width + x] = colour(x, y).toArgb()
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** What the light is called when the sun is this high. */
private fun lightAt(altitude: Double) = when {
    altitude >= SunMoon.GOLDEN_TOP -> "Daylight"
    altitude >= SunMoon.GOLDEN_BOTTOM -> "Golden hour"
    altitude >= SunMoon.CIVIL_ALTITUDE -> "Blue hour"
    altitude >= SunMoon.NAUTICAL_ALTITUDE -> "Nautical twilight"
    altitude >= SunMoon.ASTRONOMICAL_ALTITUDE -> "Astronomical twilight"
    else -> "Night"
}

/** The sun's altitude every ten minutes of the day. */
private const val STEPS = 144

/** The whole day as a sky from midnight to midnight, with the sun on its path, which a finger can move. */
@Composable
private fun SunCard(sun: SunDay, path: FloatArray, location: SunLocation, date: LocalDate, today: ZonedDateTime) {
    val zone = today.zone
    val start = remember(date, zone) { date.atStartOfDay(zone) }
    val millis = remember(date, zone) { Duration.between(start, date.plusDays(1).atStartOfDay(zone)).toMillis() }
    fun part(t: ZonedDateTime) = Duration.between(start, t).toMillis().toFloat() / millis
    val isToday = date == today.toLocalDate()
    val rest = if (isToday) part(today) else part(sun.noon).coerceIn(0f, 1f)

    // Where the sun was put; null leaves it where it stands now.
    var put by rememberSaveable { mutableStateOf<Float?>(null) }
    var held by remember { mutableStateOf(false) }
    var playing by rememberSaveable { mutableStateOf(false) }
    val at = put ?: rest
    // A float keeps the time of day to some hundredths of a second, which must not turn 12:00 into 11:59.
    val time = start.toInstant().plusSeconds((millis * at.toDouble() / 1000).roundToLong())
    val place = SunMoon.sunPosition(time, location.lat, location.lon)
    val light = lightAt(place.altitude)
    val tap = rememberTap()

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var last = withInfiniteAnimationFrameNanos { it }
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                // A day in ten seconds.
                put = ((put ?: rest) + (now - last) / 1e10f).mod(1f)
                last = now
            }
        }
    }
    // Every change of the light can be felt.
    var felt by remember { mutableStateOf(light) }
    LaunchedEffect(light) {
        if (held && light != felt) tap()
        felt = light
    }

    val moving = decorativeMotion()
    var risen by rememberSaveable { mutableStateOf(!moving) }
    LaunchedEffect(Unit) { risen = true }
    val spot = animateFloatAsState(if (risen) at else (at - 0.3f).coerceAtLeast(0f), if (held || playing) snap() else MaterialTheme.motionScheme.slowSpatialSpec(), label = "sun")
    val heights = morphing(path)
    val labels = remember(sun, date) { listOfNotNull(sun.sunrise, sun.sunset).filter { it.toLocalDate() == date }.map { part(it) to clock(it) } }
    val hours = remember(date, zone) { listOf(6, 12, 18).map { part(date.atTime(it, 0).atZone(zone)) to "%02d".format(it) } }

    Surface(shape = corner(32.dp), color = SPACE, contentColor = STAR, modifier = Modifier.fillMaxWidth()) {
        Column {
            SunPicture(
                heights, { spot.value }, labels, hours, moving,
                Modifier.fillMaxWidth().height(224.dp)
                    .pointerInput(Unit) { detectTapGestures { tap(); playing = false; put = (it.x / size.width).coerceIn(0f, 1f) } }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(onDragStart = { held = true; playing = false }, onDragEnd = { held = false }, onDragCancel = { held = false }) { change, _ ->
                            change.consume()
                            put = (change.position.x / size.width).coerceIn(0f, 1f)
                        }
                    }
                    .semantics {
                        contentDescription = "Path of the sun over the day"
                        stateDescription = "${clock(time.atZone(zone))}, $light"
                        progressBarRangeInfo = ProgressBarRangeInfo(at, 0f..1f)
                        setProgress { put = it.coerceIn(0f, 1f); true }
                    },
            )
            Row(Modifier.padding(start = 20.dp, end = 14.dp, top = 6.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("${clock(time.atZone(zone))}  $light", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Altitude ${oneDigit(place.altitude).replace('-', '−')}, azimuth ${String.format(Locale.US, "%.0f", place.azimuth)}° ${compass(place.azimuth)}",
                        style = MaterialTheme.typography.bodyMedium, color = STAR.copy(alpha = 0.85f),
                    )
                }
                AnimatedVisibility(put != null) {
                    FilledTonalIconButton(onClick = { playing = false; put = null }, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.Today, contentDescription = if (isToday) "Back to now" else "Back to noon") }
                }
                FilledIconButton(onClick = { playing = !playing }, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(56.dp)) {
                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (playing) "Stop the sun" else "Set the sun going")
                }
            }
        }
    }
}

/** An altitude as it is drawn: true above the horizon, and closer and closer together the deeper the sun is below it. */
private fun drawn(altitude: Float) = if (altitude >= 0) altitude else altitude / (1 - altitude / 25f)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SunPicture(heights: () -> FloatArray, spot: () -> Float, labels: List<Pair<Float, String>>, hours: List<Pair<Float, String>>, moving: Boolean, modifier: Modifier) {
    val seconds = rememberSeconds(moving)
    val measurer = rememberTextMeasurer()
    val rays = remember { Morph(MaterialShapes.Sunny, MaterialShapes.VerySunny) }
    val stars = remember { Random(11).let { r -> List(90) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }
    val small = MaterialTheme.typography.labelMedium
    Spacer(
        modifier.drawWithCache {
            val h = heights()
            val sky = picture(h.size, 20) { x, y -> skyAt(h[x]).let { (top, low) -> lerp(top, low, (y / 19f).pow(1.7f)) } }
            val top = maxOf(h.max(), 12f) * 1.32f
            val bottom = minOf(drawn(h.min()), -4f) - 4f
            // The ground is never too low for the hours that are written on it.
            val horizon = minOf(size.height * top / (top - bottom), size.height - 30.dp.toPx())
            fun y(altitude: Float) = drawn(altitude).let { if (it >= 0) horizon * (1 - it / top) else horizon + (size.height - horizon) * it / bottom }
            fun height(t: Float) = (t.coerceIn(0f, 1f) * STEPS).let { at -> at.toInt().coerceAtMost(STEPS - 1).let { i -> h[i] + (h[i + 1] - h[i]) * (at - i) } }
            val path = Path().apply { h.forEachIndexed { i, a -> (size.width * i / STEPS).let { x -> if (i == 0) moveTo(x, y(a)) else lineTo(x, y(a)) } } }
            onDrawBehind {
                drawImage(sky, dstSize = IntSize(size.width.roundToInt(), horizon.roundToInt()), filterQuality = FilterQuality.Medium)
                for ((x, y, z) in stars) {
                    val dark = ((-height(x) - 9f) / 7f).coerceIn(0f, 1f)
                    if (dark > 0f) drawCircle(STAR.copy(alpha = dark * (0.35f + 0.6f * z) * if (moving) 0.6f + 0.4f * sin(seconds.floatValue * (0.6f + z) + 40 * z) else 0.8f), (0.5f + z).dp.toPx(), Offset(x * size.width, y * horizon * 0.94f))
                }
                for ((t, name) in hours) {
                    val text = measurer.measure(name, small.copy(color = STAR.copy(alpha = 0.75f)))
                    drawLine(STAR.copy(alpha = 0.25f), Offset(t * size.width, horizon), Offset(t * size.width, horizon + 5.dp.toPx()), 1.dp.toPx())
                    drawText(text, topLeft = Offset(t * size.width - text.size.width / 2, size.height - text.size.height - 2.dp.toPx()))
                }
                clipRect(bottom = horizon) { drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)) }
                clipRect(top = horizon) { drawPath(path, STAR.copy(alpha = 0.3f), style = Stroke(2.dp.toPx())) }
                drawLine(STAR.copy(alpha = 0.45f), Offset(0f, horizon), Offset(size.width, horizon), 1.dp.toPx())
                val sunAt = spot().coerceIn(0f, 1f)
                for ((t, name) in labels) {
                    val x = t * size.width
                    drawCircle(SPACE, 6.dp.toPx(), Offset(x, horizon))
                    drawCircle(Color.White, 4.dp.toPx(), Offset(x, horizon))
                    // Written on the night's side of it, where the path does not run, and out of the sun's way.
                    val text = measurer.measure(name, small.copy(color = Color.White, fontWeight = FontWeight.Bold))
                    val gap = maxOf(9.dp.toPx(), 24.dp.toPx() - abs(sunAt * size.width - x))
                    val left = if (height(t + 0.01f) > height(t - 0.01f)) x - gap - text.size.width else x + gap
                    drawText(text, topLeft = Offset(left.coerceIn(4.dp.toPx(), size.width - text.size.width - 4.dp.toPx()), horizon - text.size.height - 5.dp.toPx()))
                }
                // The sun: rays that turn and swell by day, a pale disc below the horizon.
                val altitude = height(sunAt)
                val c = Offset(sunAt * size.width, y(altitude))
                val up = ((altitude + 1.5f) / 3f).coerceIn(0f, 1f)
                drawLine(Color.White.copy(alpha = 0.35f), Offset(c.x, minOf(c.y, horizon)), Offset(c.x, horizon), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                val glow = 64.dp.toPx()
                if (up > 0f) drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9A8).copy(alpha = 0.75f * up), Color.Transparent), c, glow), glow, c)
                val r = 17.dp.toPx() * (0.7f + 0.3f * up)
                val beat = (sin(seconds.floatValue * 1.4f) + 1) / 2
                translate(c.x - r, c.y - r) {
                    drawPath(morphPath(rays, beat, Size(2 * r, 2 * r), seconds.floatValue * 14f), lerp(Color(0xFF8E93B0), Color(0xFFFFD257), up))
                }
                drawCircle(lerp(Color(0xFFB9BEDB), Color(0xFFFFF3C9), up), r * 0.55f, c)
            }
        },
    )
}

// ---- The moon ---------------------------------------------------------------------------------

/** The moon over a night sky, with the week that follows. */
@Composable
private fun MoonCard(moon: MoonDay, date: LocalDate, zone: ZoneId, south: Boolean, onDate: (LocalDate) -> Unit) {
    val moving = decorativeMotion()
    val seconds = rememberSeconds(moving)
    val stars = remember { Random(5).let { r -> List(70) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }
    Surface(shape = corner(32.dp), color = SPACE, contentColor = STAR, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.drawBehind {
                for ((x, y, z) in stars) {
                    val twinkle = if (moving) 0.6f + 0.4f * sin(seconds.floatValue * (0.5f + z) + 40 * z) else 0.8f
                    drawCircle(STAR.copy(alpha = (0.2f + 0.5f * z) * twinkle), (0.5f + z).dp.toPx(), Offset(x * size.width, y * size.height))
                }
            }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                val percent = (moon.illuminated * 100).toInt()
                MoonDisc(turned(moon.phase, moving), south, Modifier.size(132.dp).semantics { contentDescription = "Moon phase, $percent per cent lit" }, large = true)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(moon.phaseName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    RollingText("$percent % lit", style = MaterialTheme.typography.titleLarge, color = STAR)
                }
            }
            Row(Modifier.fillMaxWidth()) {
                for (i in 1L..7L) {
                    val day = date.plusDays(i)
                    val phase = remember(day, zone) { SunMoon.moonPhase(day.atTime(12, 0).atZone(zone).toInstant()) }
                    val name = day.format(WEEKDAY)
                    Column(
                        Modifier.weight(1f).clip(corner(16.dp)).clickable(onClickLabel = "Go to that day") { onDate(day) }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MoonDisc(phase.toFloat(), south, Modifier.size(28.dp).semantics { contentDescription = "${(lit(phase.toFloat()) * 100).toInt()} per cent lit" })
                        Text(name, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

private val WEEKDAY = DateTimeFormatter.ofPattern("EEE", Locale.UK)

/** How much of the disc is lit at [phase]. */
private fun lit(phase: Float) = (1 - cos(2 * PI.toFloat() * phase)) / 2

/** [phase] on its way from the last one, the shorter way round, so that the day after the old moon is a small step on. */
@Composable
private fun turned(phase: Double, moving: Boolean): Float {
    val last = remember { doubleArrayOf(phase) }
    val goal = last[0] + (phase - last[0] + 0.5).mod(1.0) - 0.5
    SideEffect { last[0] = goal }
    var shown by rememberSaveable { mutableStateOf(!moving) }
    LaunchedEffect(Unit) { shown = true }
    val at by animateFloatAsState((if (shown) goal else goal - 0.25).toFloat(), MaterialTheme.motionScheme.slowSpatialSpec(), label = "phase")
    return at.mod(1f)
}

/** Dark plains on the moon: how far right of the middle and above it, and how wide, as parts of the radius. */
private val seas = listOf(Triple(-0.38f, 0.34f, 0.34f), Triple(0.05f, 0.42f, 0.22f), Triple(0.32f, 0.22f, 0.24f), Triple(0.62f, 0.30f, 0.13f), Triple(-0.62f, -0.02f, 0.26f), Triple(-0.2f, -0.28f, 0.17f), Triple(0.42f, -0.12f, 0.15f))

/** The moon as it stands in the sky: in the north lit on the right while it grows, in the [south] on the left. */
@Composable
private fun MoonDisc(phase: Float, south: Boolean, modifier: Modifier, large: Boolean = false) {
    val bright = Color(0xFFF6F1DC)
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2 * if (large) 0.86f else 1f
        if (large) {
            val glow = size.minDimension / 2
            drawCircle(Brush.radialGradient(0.8f to bright.copy(alpha = 0.32f * lit(phase)), 1f to Color.Transparent, center = c, radius = glow), glow, c)
        }
        rotate(if (south) 180f else 0f) {
            drawCircle(Color(0xFF242A44), r, c)
            val waxing = phase < 0.5f
            val k = cos(2 * PI.toFloat() * phase)
            val rx = r * abs(k)
            val crescent = k > 0
            val circle = Rect(c, r)
            val path = Path().apply {
                val ellipse = Rect(c.x - rx, c.y - r, c.x + rx, c.y + r)
                // Outer limb on the lit side from the top to the bottom, then the terminator back up.
                arcTo(circle, -90f, if (waxing) 180f else -180f, true)
                arcTo(ellipse, 90f, if (waxing == crescent) -180f else 180f, false)
                close()
            }
            drawPath(path, bright)
            if (large) {
                clipPath(Path().apply { addOval(circle) }) {
                    for ((x, y, size) in seas) drawCircle(Color(0xFF6E6A5E).copy(alpha = 0.22f), size * r, Offset(c.x + x * r, c.y - y * r))
                    // The limb falls away from the light.
                    drawCircle(Brush.radialGradient(0.7f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.28f), center = c, radius = r), r, c)
                }
            }
        }
    }
}

// ---- The year ---------------------------------------------------------------------------------

/** The light of a whole year: the months across, midnight to midnight down. A finger picks the day. */
@Composable
private fun YearCard(date: LocalDate, location: SunLocation, zone: ZoneId, onDate: (LocalDate) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val days = date.lengthOfYear()
    val sky = remember(date.year, location, zone) {
        val columns = List(YEAR_COLUMNS) { SunMoon.sunPath(LocalDate.ofYearDay(date.year, 1 + it * (days - 1) / (YEAR_COLUMNS - 1)), location.lat, location.lon, zone, YEAR_ROWS) }
        picture(YEAR_COLUMNS, YEAR_ROWS + 1) { x, y -> skyAt(columns[x][y]).let { (top, low) -> lerp(top, low, 0.45f) } }
    }
    val ends = remember(date.year, location, zone) { yearEnds(date.year, location, zone) }
    val at by animateFloatAsState((date.dayOfYear - 1f) / (days - 1), MaterialTheme.motionScheme.defaultSpatialSpec(), label = "day")
    val drawn by rememberDrawIn(true)
    val measurer = rememberTextMeasurer()
    val small = MaterialTheme.typography.labelMedium
    val pick by rememberUpdatedState { x: Float -> onDate(LocalDate.ofYearDay(date.year, 1 + (x.coerceIn(0f, 1f) * (days - 1)).roundToInt())) }
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Canvas(
                Modifier.fillMaxWidth().height(200.dp).clip(corner(18.dp))
                    .pointerInput(Unit) { detectTapGestures { pick(it.x / size.width) } }
                    .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); pick(change.position.x / size.width) } }
                    .semantics { contentDescription = "Light through the year. $ends" },
            ) {
                clipRect(right = size.width * drawn) { drawImage(sky, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium) }
                for (hour in listOf(6, 12, 18)) {
                    val y = size.height * hour / 24
                    drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    val text = measurer.measure("%02d".format(hour), small.copy(color = Color.White))
                    drawText(text, topLeft = Offset(6.dp.toPx(), y - text.size.height - 1.dp.toPx()))
                }
                val x = (at * size.width).coerceIn(2.dp.toPx(), size.width - 2.dp.toPx())
                drawLine(SPACE.copy(alpha = 0.6f), Offset(x, 0f), Offset(x, size.height), 5.dp.toPx())
                drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
            }
            Row(Modifier.fillMaxWidth()) {
                for (month in "JFMAMJJASOND") Text("$month", style = small, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).clearAndSetSemantics {})
            }
            Text(ends, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

private const val YEAR_COLUMNS = 74
private const val YEAR_ROWS = 48

/** The longest and the shortest day, which fall on or next to the solstices. */
private fun yearEnds(year: Int, location: SunLocation, zone: ZoneId): String {
    val days = listOf(6, 12).flatMap { m -> (19..23).map { LocalDate.of(year, m, it) } }
        .map { it to SunMoon.sunDay(it, location.lat, location.lon, zone) }
    val (longest, most) = days.maxBy { it.second.dayLength }
    val (shortest, least) = days.minBy { it.second.dayLength }
    fun day(d: LocalDate) = d.format(DAY_MONTH)
    // Near the poles many days are the longest, with the solstice in their middle.
    val up = if (most.polar == Polar.ALWAYS_UP) "Around ${day(longest.withDayOfMonth(21))} the sun does not set" else "The longest day is ${day(longest)}, ${length(most.dayLength)}"
    val down = if (least.polar == Polar.ALWAYS_DOWN) "around ${day(shortest.withDayOfMonth(21))} it does not rise" else "the shortest ${day(shortest)}, ${length(least.dayLength)}"
    return "$up; $down."
}

private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMMM", Locale.UK)
