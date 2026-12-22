package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.data.ResistorState
import com.l0gic0l.casiocalc.math.tools.BandColour
import com.l0gic0l.casiocalc.math.tools.BandReading
import com.l0gic0l.casiocalc.math.tools.Dimension
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.ResistorCodes
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.calculus.CheckNote
import com.l0gic0l.casiocalc.ui.calculus.ResultCard
import java.math.BigDecimal
import java.math.MathContext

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
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    val state = vm.resistor
    ToolScaffold(
        "Resistor codes", onBack,
        actions = { TextButton(onClick = { vm.updateResistor(ResistorState()) }) { Text("Reset") } },
    ) { m ->
        Column(m) {
            PrimaryTabRow(selectedTabIndex = tab) {
                TABS.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t, maxLines = 1) }) }
            }
            ToolPage(Modifier) {
                when (tab) {
                    0 -> BandsTab(state, vm::updateResistor)
                    1 -> SmdTab(state, vm::updateResistor)
                    else -> StandardTab(state, vm::updateResistor)
                }
            }
        }
    }
}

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

    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        listOf(3, 4, 5, 6).forEachIndexed { i, n ->
            SegmentedButton(
                selected = n == count,
                onClick = {
                    val ohms = ResistorCodes.read(bands)?.ohms ?: 0.0
                    setBands(ResistorCodes.bandsFor(ohms, n, tolerance, tempco) ?: defaultBands(n))
                },
                shape = SegmentedButtonDefaults.itemShape(i, 4),
            ) { Text("$n bands", maxLines = 1) }
        }
    }

    ResistorPicture(bands) { index, colour -> setBands(bands.toMutableList().also { it[index] = colour }) }
    Text(
        "Tap a band to change its colour.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    val reading = ResistorCodes.read(bands)
    ResultCard { if (reading != null) ReadingText(reading) else CheckNote(false, "These colours do not make a valid code.") }

    val value = Quantity.parse(wanted, "Ω")?.value
    ValueField(
        value = wanted, label = "Show bands for…", placeholder = "e.g. 4.7k or 4k7",
        onChange = { text ->
            wanted = text
            val v = Quantity.parse(text, "Ω")?.value
            if (v != null) ResistorCodes.bandsFor(v, count, tolerance, tempco)?.let { setBands(it) }
        },
        isError = wanted.isNotBlank() && (value == null || ResistorCodes.bandsFor(value, count, tolerance) == null),
    )
    if (wanted.isNotBlank()) {
        when {
            value == null -> NoteText("Not a number this field can read.")
            ResistorCodes.bandsFor(value, count, tolerance) != null -> {}
            count < 5 && ResistorCodes.bandsFor(value, 5, tolerance) != null -> NoteText("Needs 5 bands for 3 significant digits")
            else -> NoteText("This value cannot be shown exactly on colour bands.")
        }
    }
}

@Composable
private fun ReadingText(r: BandReading) {
    val scheme = MaterialTheme.colorScheme
    Text("${ohmsText(r.ohms)} ±${plain(r.tolerance)} %", style = MaterialTheme.typography.headlineMedium, color = scheme.onSecondaryContainer)
    val low = r.ohms * (1 - r.tolerance / 100)
    val high = r.ohms * (1 + r.tolerance / 100)
    Text("Between ${ohmsText(low)} and ${ohmsText(high)}", style = MaterialTheme.typography.bodyMedium, color = scheme.onSecondaryContainer)
    r.tempco?.let { Text("$it ppm/K", style = MaterialTheme.typography.bodyMedium, color = scheme.onSecondaryContainer) }
}

@Composable
private fun NoteText(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

/** The resistor drawn on a canvas, with an invisible button over each band that opens its colour menu. */
@Composable
private fun ResistorPicture(bands: List<BandColour>, onPick: (Int, BandColour) -> Unit) {
    val count = bands.size
    val centres = slotCentres(count)
    val slotWidth = 0.6f / (count + if (count >= 4) 1 else 0)
    val outline = MaterialTheme.colorScheme.outline
    val lead = MaterialTheme.colorScheme.outlineVariant
    BoxWithConstraints(Modifier.fillMaxWidth().height(120.dp)) {
        val w = maxWidth
        val bodyHeight = 84.dp
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val cy = size.height / 2
            val bodyTop = cy - bodyHeight.toPx() / 2
            drawLine(lead, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 6.dp.toPx())
            val body = Offset(size.width * 0.12f, bodyTop)
            val bodySize = Size(size.width * 0.76f, bodyHeight.toPx())
            val corner = CornerRadius(26.dp.toPx())
            drawRoundRect(Color(0xFFE8D3A9), body, bodySize, corner)
            drawRoundRect(Color(0x33000000), body, bodySize, corner, style = Stroke(1.dp.toPx()))
            val bandWidth = (size.width * slotWidth * 0.6f).coerceAtMost(26.dp.toPx())
            for (i in 0 until count) {
                val x = size.width * centres[i] - bandWidth / 2
                val c = bands[i]
                if (c == BandColour.NONE) {
                    drawRect(outline, Offset(x, bodyTop + 4.dp.toPx()), Size(bandWidth, bodyHeight.toPx() - 8.dp.toPx()), style = Stroke(1.dp.toPx()))
                } else {
                    drawRect(Color(c.argb), Offset(x, bodyTop + 1.dp.toPx()), Size(bandWidth, bodyHeight.toPx() - 2.dp.toPx()))
                }
            }
        }
        for (i in 0 until count) {
            var open by rememberSaveable(i, count) { mutableStateOf(false) }
            val target = 48.dp
            Box(
                Modifier
                    .offset(x = w * centres[i] - target / 2, y = (120.dp - bodyHeight) / 2)
                    .size(target, bodyHeight)
                    .semantics { role = Role.Button; contentDescription = "${roleName(i, count)}, ${bands[i].label}" }
                    .clickable { open = true },
            ) {
                DropdownMenu(open, { open = false }) {
                    for (c in optionsFor(i, count)) {
                        DropdownMenuItem(
                            leadingIcon = { Swatch(c) },
                            text = { Text("${c.label}  ·  ${meaning(c, i, count)}") },
                            onClick = { open = false; onPick(i, c) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(c: BandColour, size: Dp = 20.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Color(c.argb)).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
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

    ValueField(
        value = state.smd, label = "Marking on the part", placeholder = "e.g. 472, 4R7 or 01C",
        onChange = { update(state.copy(smd = it.trim().uppercase())) },
        isError = state.smd.isNotBlank() && decoded == null,
    )
    ResultCard {
        when {
            state.smd.isBlank() -> Text("Type the marking to read it.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            decoded == null -> CheckNote(false, "Not a valid SMD code.")
            else -> {
                Text(ohmsText(decoded), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(codeKind(state.smd), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }

    val value = Quantity.parse(wanted, "Ω")?.value
    ValueField(
        value = wanted, label = "Codes for a value", placeholder = "e.g. 4.7k or 4k7",
        onChange = { wanted = it }, isError = wanted.isNotBlank() && (value == null || value < 0),
    )
    if (value != null && value >= 0) {
        val codes = ResistorCodes.smdEncode(value)
        if (codes.isEmpty()) NoteText("No SMD code marks this value exactly.")
        for (code in codes) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { update(state.copy(smd = code)) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(code, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Monospace, modifier = Modifier.width(96.dp))
                Text(codeKind(code), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        SERIES.forEachIndexed { i, s ->
            SegmentedButton(
                selected = s == series, onClick = { update(state.copy(series = s)) },
                shape = SegmentedButtonDefaults.itemShape(i, SERIES.size),
                label = { Text("E$s", maxLines = 1) },
            )
        }
    }
    val target = Quantity.parse(state.target, "Ω")?.value
    ValueField(
        value = state.target, label = "Resistance", placeholder = "e.g. 5k or 4k7",
        onChange = { update(state.copy(target = it)) }, isError = state.target.isNotBlank() && (target == null || target <= 0),
    )
    if (target != null && target > 0) {
        val (below, above) = ResistorCodes.nearest(target, series)
        ResultCard {
            if (below == above) {
                CheckNote(true, "${ohmsText(target)} is a standard E$series value.")
            } else {
                NeighbourRow("Next below", below, target)
                NeighbourRow("Next above", above, target)
            }
        }
    }
}

@Composable
private fun NeighbourRow(label: String, value: Double, target: Double) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = scheme.onSecondaryContainer)
            Text(ohmsText(value), style = MaterialTheme.typography.headlineSmall, color = scheme.onSecondaryContainer)
        }
        Text(errorText(value, target), style = MaterialTheme.typography.titleMedium, color = scheme.onSecondaryContainer)
    }
}

// ---- Shared ---------------------------------------------------------------------------------

@Composable
private fun ValueField(value: String, label: String, placeholder: String, onChange: (String) -> Unit, isError: Boolean) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label) }, placeholder = { Text(placeholder) },
        singleLine = true, isError = isError,
        keyboardOptions = KeyboardOptions(),
        trailingIcon = {
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Default.Close, contentDescription = "Clear $label") }
        },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
    )
}
