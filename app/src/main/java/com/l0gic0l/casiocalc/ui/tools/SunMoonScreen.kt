package com.l0gic0l.casiocalc.ui.tools

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.data.SunLocation
import com.l0gic0l.casiocalc.math.tools.MoonDay
import com.l0gic0l.casiocalc.math.tools.Polar
import com.l0gic0l.casiocalc.math.tools.Span
import com.l0gic0l.casiocalc.math.tools.SunDay
import com.l0gic0l.casiocalc.math.tools.SunMoon
import com.l0gic0l.casiocalc.ui.CalcViewModel
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.PI

private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")
private val DAY = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
private val DAY_TIME = DateTimeFormatter.ofPattern("d MMM HH:mm")

private fun clock(t: ZonedDateTime?) = t?.format(CLOCK) ?: "none"

private fun range(s: Span?) = s?.let { "${clock(it.start)} – ${clock(it.end)}" } ?: "none"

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
 * pin both; [zone] is the device zone.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var picking by rememberSaveable { mutableStateOf(false) }

    fun setPlace(lat: Double, lon: Double, name: String) {
        vm.updateSunLocation(SunLocation(lat, lon, name))
        latText = coordinate(lat)
        lonText = coordinate(lon)
    }

    fun useDeviceLocation() {
        val known = lastKnown(context)
        if (known != null) {
            message = null
            setPlace(known.latitude, known.longitude, "My location")
            return
        }
        // Nothing cached (a fresh device): ask the network provider for one fix.
        message = "Finding your location…"
        currentFix(context) { fix ->
            if (fix == null) {
                message = "Location not available; type it in"
            } else {
                message = null
                setPlace(fix.latitude, fix.longitude, "My location")
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) useDeviceLocation() else message = "Location permission denied; type the place in"
    }

    fun edited(lat: String, lon: String) {
        val la = lat.replace(',', '.').toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
        val lo = lon.replace(',', '.').toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
        if (la != null && lo != null) {
            vm.updateSunLocation(SunLocation(la, lo, "Custom"))
            message = null
        }
    }

    ToolScaffold(
        "Sun & moon", onBack,
        actions = {
            TextButton(onClick = {
                setPlace(SunLocation().lat, SunLocation().lon, SunLocation().name)
                epochDay = today.toLocalDate().toEpochDay()
                message = null
            }) { Text("Reset") }
        },
    ) { m ->
        ToolPage(m) {
            // ---- Place and day ----
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it; edited(it, lonText) },
                    label = { Text("Latitude") },
                    singleLine = true,
                    isError = latText.replace(',', '.').toDoubleOrNull()?.let { it in -90.0..90.0 } != true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = lonText,
                    onValueChange = { lonText = it; edited(latText, it) },
                    label = { Text("Longitude") },
                    singleLine = true,
                    isError = lonText.replace(',', '.').toDoubleOrNull()?.let { it in -180.0..180.0 } != true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = {
                    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) useDeviceLocation()
                    else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, Modifier.size(18.dp))
                    Text("  Use my location")
                }
                AssistChip(
                    onClick = { picking = true },
                    label = { Text(date.format(DAY)) },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, Modifier.size(18.dp)) },
                )
            }
            Text(
                message ?: "${location.name}, times in ${zone.id}",
                style = MaterialTheme.typography.bodySmall,
                color = if (message != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val valid = location.lat in -90.0..90.0 && location.lon in -180.0..180.0
            if (valid) {
                val sun = remember(date, location, zone) { SunMoon.sunDay(date, location.lat, location.lon, zone) }
                val moon = remember(date, location, zone) { SunMoon.moonDay(date, location.lat, location.lon, zone) }
                SunCard(sun, location, date, today)
                MoonCard(moon)
            }
        }
    }

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { epochDay = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() }
                    picking = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun CardBox(title: String, content: @Composable () -> Unit) {
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            content()
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun SunCard(sun: SunDay, location: SunLocation, date: LocalDate, today: ZonedDateTime) {
    CardBox("Sun") {
        when (sun.polar) {
            Polar.ALWAYS_UP -> Text("The sun does not set today", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Polar.ALWAYS_DOWN -> Text("The sun does not rise today", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Polar.NONE -> {
                Line("Sunrise", clock(sun.sunrise))
                Line("Sunset", clock(sun.sunset))
            }
        }
        Line("Solar noon", clock(sun.noon))
        Line("Day length", length(sun.dayLength))
        Line("Civil twilight", range(sun.civil))
        Line("Nautical twilight", range(sun.nautical))
        Line("Astronomical twilight", range(sun.astronomical))
        Line("Golden hour, morning", range(sun.goldenMorning))
        Line("Golden hour, evening", range(sun.goldenEvening))
        Line("Blue hour, morning", range(sun.blueMorning))
        Line("Blue hour, evening", range(sun.blueEvening))
        val now = date == today.toLocalDate()
        val at = if (now) today.toInstant() else sun.noon.toInstant()
        val p = SunMoon.sunPosition(at, location.lat, location.lon)
        Line(if (now) "Now: altitude" else "At noon: altitude", String.format(Locale.US, "%.1f°", p.altitude))
        Line(if (now) "Now: azimuth" else "At noon: azimuth", String.format(Locale.US, "%.0f° %s", p.azimuth, compass(p.azimuth)))
    }
}

private fun compass(azimuth: Double): String =
    listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[((azimuth + 22.5) / 45).toInt() % 8]

@Composable
private fun MoonCard(moon: MoonDay) {
    CardBox("Moon") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            MoonDisc(moon.phase, Modifier.size(84.dp))
            Column {
                Text(moon.phaseName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text("${(moon.illuminated * 100).toInt()} % lit", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Line("Moonrise", if (moon.rise == null) "none today" else clock(moon.rise))
        Line("Moonset", if (moon.set == null) "none today" else clock(moon.set))
        Line("Next new moon", moon.nextNew.format(DAY_TIME))
        Line("Next full moon", moon.nextFull.format(DAY_TIME))
    }
}

/** The moon as seen from the northern hemisphere: lit on the right while waxing, on the left while waning. */
@Composable
private fun MoonDisc(phase: Double, modifier: Modifier = Modifier) {
    val lit = Color(0xFFF3EFD8)
    val dark = Color(0xFF2B2F3A)
    val percent = (((1 - cos(2 * PI * phase)) / 2) * 100).toInt()
    Canvas(modifier.semantics { contentDescription = "Moon phase, $percent per cent lit" }) {
        val r = size.minDimension / 2 - 2f
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(dark, r, c)
        val waxing = phase < 0.5
        val k = cos(2 * PI * phase).toFloat()
        val rx = r * abs(k)
        val crescent = k > 0
        val path = Path().apply {
            val circle = Rect(c.x - r, c.y - r, c.x + r, c.y + r)
            val ellipse = Rect(c.x - rx, c.y - r, c.x + rx, c.y + r)
            // Outer limb on the lit side from the top to the bottom, then the terminator back up.
            if (waxing) {
                arcTo(circle, -90f, 180f, true)
                arcTo(ellipse, 90f, if (crescent) -180f else 180f, false)
            } else {
                arcTo(circle, -90f, -180f, true)
                arcTo(ellipse, 90f, if (crescent) 180f else -180f, false)
            }
            close()
        }
        drawPath(path, lit)
        drawCircle(lit.copy(alpha = 0.5f), r, c, style = Stroke(width = 1.5f))
    }
}
