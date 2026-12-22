package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.ResistorState
import com.l0gic0l.casiocalc.math.tools.BandColour
import com.l0gic0l.casiocalc.math.tools.Dimension
import com.l0gic0l.casiocalc.math.tools.ESeries
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.ResistorCodes
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.ConnectedChoice
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.theme.corner
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

private val TABS = listOf("Colour bands", "SMD code", "Standard values")
private val SERIES = listOf(6, 12, 24, 48, 96, 192)

/** Where each band sits: the digits and multiplier are evenly spaced, with a gap before the tolerance band. */
private fun slotCentres(count: Int): List<Float> {
    val gapBefore = if (count >= 4) count - (if (count == 6) 2 else 1) else -1
    val slots = count + if (gapBefore >= 0) 1 else 0
    return List(count) { i ->
        val slot = if (gapBefore in 0..i) i + 1 else i
        0.2f + 0.6f * (slot + 0.5f) / slots
    }
}

private fun digitCount(bands: Int) = if (bands >= 5) 3 else 2

private fun defaultBands(count: Int): List<BandColour> {
    val y = BandColour.YELLOW; val v = BandColour.VIOLET; val k = BandColour.BLACK
    val n = BandColour.BROWN; val r = BandColour.RED; val g = BandColour.GOLD
    return when (count) {
        3 -> listOf(y, v, r)
        4 -> listOf(y, v, r, g)
        5 -> listOf(y, v, k, n, n)
        else -> listOf(y, v, k, n, n, n)
    }
}

/** The colours a band position accepts: digits, then the multiplier, tolerance and temperature coefficient. */
private fun optionsFor(index: Int, count: Int): List<BandColour> {
    val digits = digitCount(count)
    return BandColour.entries.filter {
        when {
            index < digits -> it.digit != null
            index == digits -> it.multiplier != null
            index == digits + 1 && count >= 4 -> it.tolerance != null
            else -> it.tempco != null
        }
    }
}

private fun roleName(index: Int, count: Int): String {
    val digits = digitCount(count)
    return when {
        index < digits -> "Digit ${index + 1}"
        index == digits -> "Multiplier"
        index == digits + 1 && count >= 4 -> "Tolerance"
        else -> "Temperature coefficient"
    }
}

private fun meaning(c: BandColour, index: Int, count: Int): String {
    val digits = digitCount(count)
    return when {
        index < digits -> "${c.digit}"
        index == digits -> "×${plain(c.multiplier!!)}"
        index == digits + 1 && count >= 4 -> "±${plain(c.tolerance!!)} %"
        else -> "${c.tempco} ppm/K"
    }
}

/** [meaning] in the width of one band: ×1M rather than ×1000000. */
private fun shortMeaning(c: BandColour, index: Int, count: Int): String {
    val digits = digitCount(count)
    val multiplier = c.multiplier
    return when {
        index == digits && multiplier != null -> "×" + when {
            multiplier >= 1e9 -> "${plain(multiplier / 1e9)}G"
            multiplier >= 1e6 -> "${plain(multiplier / 1e6)}M"
            multiplier >= 1e3 -> "${plain(multiplier / 1e3)}k"
            else -> plain(multiplier)
        }
        index <= digits + 1 -> meaning(c, index, count).replace(" ", "")
        else -> "${c.tempco}"
    }
}

private fun plain(x: Double): String = BigDecimal.valueOf(x).stripTrailingZeros().toPlainString()

private fun ohmsText(ohms: Double) = Quantity.format(ohms, Dimension.RESISTANCE)

private fun colourOf(name: String): BandColour? = runCatching { BandColour.valueOf(name) }.getOrNull()

/** The saved bands, or the defaults when they no longer make sense for the band count. */
private fun bandsOf(state: ResistorState): List<BandColour> {
    val list = state.colours.map { colourOf(it) ?: return defaultBands(state.bands) }
    return if (state.bands in 3..6 && list.size == state.bands && ResistorCodes.read(list) != null) list else defaultBands(state.bands.coerceIn(3, 6))
}

private fun toleranceOf(state: ResistorState): BandColour =
    colourOf(state.tolerance)?.takeIf { it.tolerance != null && it != BandColour.NONE } ?: BandColour.GOLD

@Composable
fun ResistorScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val state = vm.resistor
    ToolScreen(
        "Resistor codes", onBack, tabs = TABS, initialTab = initialTab,
        actions = { TextButton(onClick = { vm.updateResistor(ResistorState()) }, shapes = ButtonDefaults.shapes()) { Text("Reset") } },
    ) { tab ->
        when (tab) {
            0 -> BandsTab(state, vm::updateResistor)
            1 -> SmdTab(state, vm::updateResistor)
            else -> StandardTab(state, vm::updateResistor)
        }
    }
}

private fun ohmsEntry(label: String, error: String? = null, hint: String = "4.7k or 4k7") = Entry(label, label, hint = hint, error = error, keyboard = KeyboardType.Text)

private const val UNREADABLE = "Not a number this field can read."

// ---- Colour bands -------------------------------------------------------------------------

@Composable
private fun BandsTab(state: ResistorState, update: (ResistorState) -> Unit) {
    val bands = bandsOf(state)
    val count = bands.size
    val tolerance = toleranceOf(state)
    var wanted by rememberSaveable { mutableStateOf("") }
    val tempco = bands.getOrNull(5) ?: BandColour.BROWN

    fun setBands(list: List<BandColour>) {
        val tol = list.getOrNull(digitCount(list.size) + 1)?.takeIf { list.size >= 4 && it != BandColour.NONE } ?: tolerance
        update(state.copy(bands = list.size, colours = list.map { it.name }, tolerance = tol.name))
    }

    ConnectedChoice(listOf(3, 4, 5, 6).map { "$it bands" }, count - 3) { i ->
        val ohms = ResistorCodes.read(bands)?.ohms ?: 0.0
        setBands(ResistorCodes.bandsFor(ohms, i + 3, tolerance, tempco) ?: defaultBands(i + 3))
    }
    ResistorPicture(bands) { index, colour -> setBands(bands.toMutableList().also { it[index] = colour }) }

    val reading = ResistorCodes.read(bands)
    if (reading == null) {
        Verdict(false, "Not a valid code", "No resistor carries these colours.")
    } else {
        AnswerCard("Resistance", ohmsText(reading.ohms), note = listOfNotNull("±${plain(reading.tolerance)} %", reading.tempco?.let { "$it ppm/K" }).joinToString(", "))
        AnswerTiles(listOf("Lowest" to ohmsText(reading.ohms * (1 - reading.tolerance / 100)), "Highest" to ohmsText(reading.ohms * (1 + reading.tolerance / 100))))
    }

    val value = Quantity.parse(wanted, "Ω")?.value
    val error = when {
        wanted.isBlank() -> null
        value == null -> UNREADABLE
        ResistorCodes.bandsFor(value, count, tolerance) != null -> null
        count < 5 && ResistorCodes.bandsFor(value, 5, tolerance) != null -> "Needs 5 bands for 3 significant digits"
        else -> "This value cannot be shown exactly on colour bands."
    }
    EntryRow(ohmsEntry("Show bands for…"), wanted, corner(24.dp), error) { text ->
        wanted = text
        val v = Quantity.parse(text, "Ω")?.value
        if (v != null) ResistorCodes.bandsFor(v, count, tolerance, tempco)?.let { setBands(it) }
    }
}

/**
 * The resistor, with an invisible button over each band that opens its colours. The bands slide apart when
 * there are more of them, and change colour where they are; what each one means stands under it.
 */
@Composable
private fun ResistorPicture(bands: List<BandColour>, onPick: (Int, BandColour) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val count = bands.size
    val centres = slotCentres(count)
    val slot = 0.6f / (count + if (count >= 4) 1 else 0)
    var open by rememberSaveable(count) { mutableIntStateOf(-1) }
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val width by animateFloatAsState((slot * 0.62f).coerceAtMost(0.085f), spring, label = "bandWidth")
    // A band that is not there waits at the end of the body, as thin as a line.
    val drawn = List(6) { i ->
        val c = bands.getOrNull(i)
        val centre by animateFloatAsState(centres.getOrElse(i) { 0.8f }, spring, label = "bandPlace")
        val there by animateFloatAsState(if (c == null) 0f else if (open == i) 1.3f else 1f, spring, label = "bandThere")
        val colour by animateColorAsState(if (c == null) Color(BandColour.GOLD.argb) else Color(c.argb), MaterialTheme.motionScheme.defaultEffectsSpec(), label = "bandColour")
        Triple(centre, there, colour)
    }
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(top = 22.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(BODY + 26.dp)) {
                val w = maxWidth
                Canvas(Modifier.fillMaxWidth().height(BODY)) { drawResistor(drawn, width, bands, scheme.outline) }
                for (i in 0 until count) {
                    val target = 48.dp
                    Box(
                        Modifier
                            .offset(x = w * centres[i] - target / 2)
                            .size(target, BODY)
                            .semantics { role = Role.Button; contentDescription = "${roleName(i, count)}, ${bands[i].label}" }
                            .clip(corner(16.dp))
                            .clickable(onClickLabel = "Change the colour") { open = i },
                    ) { ColourMenu(open == i, { open = -1 }, i, count, bands[i]) { onPick(i, it) } }
                    Text(
                        shortMeaning(bands[i], i, count), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, textAlign = TextAlign.Center,
                        modifier = Modifier.offset(x = w * centres[i] - 40.dp, y = BODY + 6.dp).width(80.dp).clearAndSetSemantics {},
                    )
                }
            }
            Text("Tap a band to change its colour.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

private val BODY = 92.dp

/** The leads, the body and its [bands] (place, how much of it is there, colour), lit from above. */
private fun DrawScope.drawResistor(bands: List<Triple<Float, Float, Color>>, width: Float, colours: List<BandColour>, outline: Color) {
    val lead = 7.dp.toPx()
    val left = size.width * 0.12f
    val body = Size(size.width * 0.76f, size.height)
    val wire = Brush.verticalGradient(listOf(Color(0xFFDADDE2), Color(0xFF8A8F98)), (size.height - lead) / 2, (size.height + lead) / 2)
    drawRect(wire, Offset(0f, (size.height - lead) / 2), Size(size.width, lead))
    val shape = Path().apply { addRoundRect(RoundRect(Rect(Offset(left, 0f), body), CornerRadius(30.dp.toPx()))) }
    clipPath(shape) {
        drawRect(Color(0xFFE8D3A9))
        bands.forEachIndexed { i, (centre, there, colour) ->
            val w = size.width * width * there
            if (w < 1f) return@forEachIndexed
            val x = size.width * centre - w / 2
            if (colours.getOrNull(i) == BandColour.NONE) {
                drawRect(outline, Offset(x, 4.dp.toPx()), Size(w, size.height - 8.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))))
            } else {
                drawRect(colour, Offset(x, 0f), Size(w, size.height))
            }
        }
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.10f), 0.2f to Color.White.copy(alpha = 0.38f), 0.42f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.34f)))
    }
}

/** The colours band [index] can have and what each would mean. */
@Composable
private fun ColourMenu(open: Boolean, onClose: () -> Unit, index: Int, count: Int, current: BandColour, onPick: (BandColour) -> Unit) {
    val options = optionsFor(index, count)
    DropdownMenu(open, onClose, shape = corner(20.dp), containerColor = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.padding(horizontal = 4.dp)) {
        options.forEachIndexed { i, c ->
            SelectableDropdownMenuItem(
                selected = c == current,
                onClick = { onClose(); onPick(c) },
                text = { Text("${c.label}  ·  ${meaning(c, index, count)}") },
                shapes = MenuDefaults.itemShape(i, options.size),
                leadingIcon = { Swatch(c) },
                selectedLeadingIcon = { Swatch(c) },
            )
        }
    }
}

@Composable
private fun Swatch(c: BandColour) {
    Box(Modifier.size(24.dp).clip(CircleShape).background(Color(c.argb)).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
}

// ---- SMD code -------------------------------------------------------------------------------

private fun codeKind(code: String): String = when {
    code == "0" -> "Zero-ohm link"
    'R' in code -> "R notation"
    code.last().isLetter() -> "EIA-96"
    code.length == 3 -> "3-digit"
    else -> "4-digit"
}

@Composable
private fun SmdTab(state: ResistorState, update: (ResistorState) -> Unit) {
    val decoded = ResistorCodes.smdDecode(state.smd)
    var wanted by rememberSaveable { mutableStateOf(ResistorCodes.smdDecode(state.smd)?.let { plain(it) }.orEmpty()) }

    ChipPicture(state.smd)
    EntryRow(ohmsEntry("Marking on the part", hint = "472, 4R7 or 01C"), state.smd, corner(24.dp), "Not a valid SMD code.".takeIf { state.smd.isNotBlank() && decoded == null }) { update(state.copy(smd = it.trim().uppercase())) }
    if (decoded != null) AnswerCard(codeKind(state.smd) + " code", ohmsText(decoded)) else if (state.smd.isBlank()) ToolNote("Type the marking to read it.")

    val value = Quantity.parse(wanted, "Ω")?.value
    EntryRow(ohmsEntry("Codes for a value"), wanted, corner(24.dp), UNREADABLE.takeIf { wanted.isNotBlank() && (value == null || value < 0) }) { wanted = it }
    if (value != null && value >= 0) {
        val codes = ResistorCodes.smdEncode(value)
        if (codes.isEmpty()) ToolNote("No SMD code marks this value exactly.", wrong = true)
        else AnswerLines(codes.map { Line(codeKind(it), it, strong = it == state.smd) }, code = true) { update(state.copy(smd = codes[it])) }
    }
}

/** A chip resistor with its marking. */
@Composable
private fun ChipPicture(code: String) {
    Surface(shape = corner(32.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(224.dp, 104.dp)) {
                val round = CornerRadius(8.dp.toPx())
                // The tinned ends, then the body with its glaze.
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE6E8EC), Color(0xFF9EA3AC))), cornerRadius = round)
                val end = 28.dp.toPx()
                drawRect(Brush.verticalGradient(listOf(Color(0xFF3A3F47), Color(0xFF1B1E23))), Offset(end, 0f), Size(size.width - 2 * end, size.height))
                drawRect(Color.White.copy(alpha = 0.10f), Offset(end, 0f), Size(size.width - 2 * end, 14.dp.toPx()))
            }
            RollingText(code.ifBlank { " " }, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 3.sp, fontSize = if (code.length > 4) 28.sp else 40.sp), color = Color(0xFFF2F3F5))
        }
    }
}

// ---- Standard values ------------------------------------------------------------------------

private fun errorText(value: Double, target: Double): String {
    val e = (value - target) / target * 100
    if (e == 0.0) return "exact"
    val d = BigDecimal(Math.abs(e)).round(MathContext(3)).toPlainString()
    return (if (e < 0) "−" else "+") + d + " %"
}

@Composable
private fun StandardTab(state: ResistorState, update: (ResistorState) -> Unit) {
    val series = state.series.takeIf { it in SERIES } ?: 24
    ConnectedChoice(SERIES.map { "E$it" }, SERIES.indexOf(series), perRow = 6) { update(state.copy(series = SERIES[it])) }
    val target = Quantity.parse(state.target, "Ω")?.value
    EntryRow(ohmsEntry("Resistance", hint = "5k or 4k7"), state.target, corner(24.dp), UNREADABLE.takeIf { state.target.isNotBlank() && (target == null || target <= 0) }) { update(state.copy(target = it)) }
    if (target == null || target <= 0) return
    val (below, above) = ResistorCodes.nearest(target, series)
    if (below == above) {
        Verdict(true, ohmsText(target), "A standard E$series value")
    } else {
        // Judged by ratio, as the series is spaced.
        val lower = target / below <= above / target
        BetweenValues(below, target, above)
        AnswerLines(
            listOf(Line("Next below", ohmsText(below), errorText(below, target), strong = lower), Line("Next above", ohmsText(above), errorText(above, target), strong = !lower)),
        )
    }
    if (series <= 48) SeriesValues(series, below, above) { update(state.copy(target = ohmsText(it).removeSuffix("Ω").replace(" ", ""))) }
}

/** Where the value lies between its two neighbours, on a scale of ratios. */
@Composable
private fun BetweenValues(below: Double, target: Double, above: Double) {
    val scheme = MaterialTheme.colorScheme
    val at by animateFloatAsState((ln(target / below) / ln(above / below)).toFloat(), MaterialTheme.motionScheme.defaultSpatialSpec(), label = "between")
    Surface(shape = corner(32.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
            Text("Resistance", style = MaterialTheme.typography.titleMedium)
            RollingText(ohmsText(target), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
            Canvas(Modifier.fillMaxWidth().padding(top = 14.dp).height(28.dp)) {
                val y = size.height / 2
                val r = 7.dp.toPx()
                val from = Offset(r, y)
                val to = Offset(size.width - r, y)
                drawLine(scheme.onPrimaryContainer.copy(alpha = 0.35f), from, to, 4.dp.toPx(), StrokeCap.Round)
                for (p in listOf(from, to)) drawCircle(scheme.onPrimaryContainer, r, p)
                val p = Offset(from.x + (to.x - from.x) * at, y)
                drawCircle(scheme.primaryContainer, 14.dp.toPx(), p)
                drawCircle(scheme.primary, 11.dp.toPx(), p)
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(ohmsText(below), style = MaterialTheme.typography.labelLarge)
                Text(ohmsText(above), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** All values of the series in the decade of [below]; a tap looks one up. */
@Composable
private fun SeriesValues(series: Int, below: Double, above: Double, onPick: (Double) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val decade = 10.0.pow(floor(log10(below) + 1e-9))
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("All of E$series from ${ohmsText(decade)} up", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (mantissa in ESeries.mantissas(series)) {
                    val value = mantissa * decade
                    val near = abs(value - below) < below * 1e-6 || abs(value - above) < above * 1e-6
                    val container by animateColorAsState(if (near) scheme.primary else scheme.surfaceContainerHighest, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "value")
                    val round by animateDpAsState(if (near) 20.dp else 10.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "value")
                    Surface(onClick = { onPick(value) }, shape = corner(round.coerceAtLeast(0.dp)), color = container, contentColor = if (near) scheme.onPrimary else scheme.onSurface) {
                        Text(
                            BigDecimal(mantissa).round(MathContext(3)).setScale(if (series > 24) 2 else 1, RoundingMode.HALF_UP).toPlainString(),
                            style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}
