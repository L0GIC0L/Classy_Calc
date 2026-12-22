package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.data.FloatState
import com.l0gic0l.casiocalc.math.tools.Decoded
import com.l0gic0l.casiocalc.math.tools.FloatClass
import com.l0gic0l.casiocalc.math.tools.FloatFormat
import com.l0gic0l.casiocalc.math.tools.Ieee754
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.calculus.ResultCard
import java.math.BigDecimal
import java.math.MathContext

private const val BITS_PER_ROW = 8

private fun formatOf(state: FloatState) = runCatching { FloatFormat.valueOf(state.format) }.getOrDefault(FloatFormat.SINGLE)

private fun isHexInput(text: String) = text.trim().let { it.startsWith("0x") || it.startsWith("0X") }

/** The pattern the input stands for: hex is taken as it is, anything else is rounded from its exact decimal value. */
private fun bitsOf(input: String, format: FloatFormat): Long? =
    if (isHexInput(input)) Ieee754.fromHex(input, format) else Ieee754.encode(input, format)

private fun className(c: FloatClass) = when (c) {
    FloatClass.ZERO -> "Zero"
    FloatClass.SUBNORMAL -> "Subnormal"
    FloatClass.NORMAL -> "Normal"
    FloatClass.INFINITE -> "Infinity"
    FloatClass.QUIET_NAN -> "Quiet NaN"
    FloatClass.SIGNALING_NAN -> "Signalling NaN"
}

/** About ten significant figures, in plain digits near 1 and in scientific form otherwise. */
private fun approx(x: BigDecimal, digits: Int = 10): String {
    if (x.signum() == 0) return "0"
    val r = x.round(MathContext(digits)).stripTrailingZeros()
    val magnitude = r.precision() - r.scale()
    return if (magnitude in -3..10) r.toPlainString() else r.toString().replace("E+", "E")
}

private fun valueText(d: Decoded, minus: String = if (d.sign == 1) "-" else ""): String = when (d.cls) {
    FloatClass.INFINITE -> "${minus}∞"
    FloatClass.QUIET_NAN, FloatClass.SIGNALING_NAN -> "NaN"
    FloatClass.ZERO -> "${minus}0"
    else -> approx(d.exact!!)
}

/** Converting the typed text to another format keeps the number, not the digits: hex becomes the value it stands for. */
private fun valueAsInput(d: Decoded): String = when (d.cls) {
    FloatClass.INFINITE -> if (d.sign == 1) "-inf" else "inf"
    FloatClass.QUIET_NAN, FloatClass.SIGNALING_NAN -> "nan"
    FloatClass.ZERO -> if (d.sign == 1) "-0" else "0"
    else -> d.exact!!.toPlainString()
}

@Composable
fun Ieee754Screen(vm: CalcViewModel, onBack: () -> Unit) {
    val state = vm.ieee754
    val format = formatOf(state)
    val bits = bitsOf(state.input, format)
    val decoded = bits?.let { Ieee754.decode(it, format) }
    val update = vm::updateIeee754

    ToolScaffold(
        "IEEE 754", onBack,
        actions = { TextButton(onClick = { update(FloatState()) }) { Text("Reset") } },
    ) { m ->
        ToolPage(m) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                FloatFormat.entries.forEachIndexed { i, f ->
                    SegmentedButton(
                        selected = f == format,
                        onClick = {
                            val keep = if (decoded != null && isHexInput(state.input)) valueAsInput(decoded) else state.input
                            update(state.copy(format = f.name, input = keep))
                        },
                        shape = SegmentedButtonDefaults.itemShape(i, FloatFormat.entries.size),
                        icon = {},
                    ) { Text(f.label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                }
            }
            val label = "Decimal, inf, nan or 0x hex"
            OutlinedTextField(
                value = state.input, onValueChange = { update(state.copy(input = it)) },
                label = { Text(label) }, placeholder = { Text("e.g. 0.1 or 0x3DCCCCCD") },
                singleLine = true, isError = state.input.isNotBlank() && bits == null,
                supportingText = {
                    if (state.input.isNotBlank() && bits == null) {
                        Text(if (isHexInput(state.input)) "Needs 1 to ${format.totalBits / 4} hex digits for ${format.label}." else "Not a number this field can read.")
                    }
                },
                keyboardOptions = KeyboardOptions(),
                trailingIcon = {
                    if (state.input.isNotEmpty()) IconButton(onClick = { update(state.copy(input = "")) }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear input")
                    }
                },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
            BitGrid(format, bits ?: 0L, enabled = bits != null || state.input.isBlank()) { flipped ->
                update(state.copy(input = "0x" + Ieee754.hex(flipped, format)))
            }
            if (decoded != null && bits != null) Details(state, format, bits, decoded) { update(state.copy(input = "0x" + Ieee754.hex(it, format))) }
        }
    }
}

// ---- Bits -------------------------------------------------------------------------------------

@Composable
private fun BitGrid(format: FloatFormat, bits: Long, enabled: Boolean, onFlip: (Long) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val total = format.totalBits
    Surface(shape = RoundedCornerShape(24.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Legend("sign", scheme.error)
                Legend("exponent ${format.exponentBits}", scheme.tertiary)
                Legend("fraction ${format.fractionBits}", scheme.primary)
            }
            // Bit 0 is the least significant. Each row holds eight bits, so even binary64 fits a phone.
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (start in total - 1 downTo 0 step BITS_PER_ROW) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (i in start downTo maxOf(start - BITS_PER_ROW + 1, 0)) {
                            if (i != start && (i + 1) % 4 == 0) Box(Modifier.width(6.dp))
                            BitCell(i, format, (bits ushr i) and 1L == 1L, enabled) { onFlip(bits xor (1L shl i)) }
                        }
                    }
                }
            }
            Text("Tap a bit to flip it.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Legend(text: String, colour: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(colour))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BitCell(index: Int, format: FloatFormat, set: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (field, colour, onColour) = when {
        index == format.totalBits - 1 -> Triple("sign", scheme.error, scheme.onError)
        index >= format.fractionBits -> Triple("exponent", scheme.tertiary, scheme.onTertiary)
        else -> Triple("fraction", scheme.primary, scheme.onPrimary)
    }
    Box(
        Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (set) colour else Color.Transparent)
            .border(1.dp, colour, RoundedCornerShape(5.dp))
            .semantics { contentDescription = "Bit $index, $field, ${if (set) 1 else 0}" }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (set) "1" else "0", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium,
            color = if (set) onColour else colour,
        )
    }
}

// ---- Details ----------------------------------------------------------------------------------

@Composable
private fun Details(state: FloatState, format: FloatFormat, bits: Long, d: Decoded, onJump: (Long) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val on = scheme.onSecondaryContainer
    val up = Ieee754.nextUp(bits, format)
    val down = Ieee754.nextDown(bits, format)
    ResultCard {
        val exact = d.exact
        if (exact != null) {
            Text(approx(exact).let { if (d.sign == 1 && exact.signum() == 0) "-0" else it }, style = MaterialTheme.typography.headlineMedium, color = on)
            Row(verticalAlignment = Alignment.Top) {
                Text("Stored value", style = MaterialTheme.typography.labelMedium, color = on)
            }
            val digits = if (exact.signum() == 0) (if (d.sign == 1) "-0" else "0") else exact.toPlainString()
            // Subnormal doubles run to about 750 digits: show the start and let a tap open the rest.
            var expanded by rememberSaveable(digits) { mutableStateOf(false) }
            val long = digits.length > 80
            Text(
                if (long && !expanded) {
                    val short = exact.round(java.math.MathContext(40)).toString().replace("E+", "E")
                    val e = short.indexOf('E').takeIf { it >= 0 } ?: short.length
                    short.substring(0, e) + "…" + short.substring(e) +
                        " (${exact.precision()} significant digits, tap to show all)"
                } else digits,
                fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = on,
                modifier = if (long) Modifier.clickable { expanded = !expanded } else Modifier,
            )
            errorLine(state, format, exact)?.let { Row { Text(it, style = MaterialTheme.typography.bodyMedium, color = on) } }
        } else {
            Text(valueText(d), style = MaterialTheme.typography.headlineMedium, color = on)
        }
        InfoRow("Class", className(d.cls), on)
        InfoRow("Hex", "0x" + Ieee754.hex(bits, format), on, mono = true)
        if (d.exponent != null) {
            InfoRow("Exponent", "${d.exponent} (biased ${d.biasedExponent})", on)
            InfoRow("ulp", approx(d.ulp!!, 6), on)
        } else {
            InfoRow("Exponent", "all ones (${d.biasedExponent})", on)
            if (d.cls != FloatClass.INFINITE) InfoRow("Payload", "0x" + java.lang.Long.toHexString(d.fraction).uppercase(), on, mono = true)
        }
        NeighbourRow("Next up", up, format, on) { onJump(up) }
        NeighbourRow("Next down", down, format, on) { onJump(down) }
    }
}

/** How far the stored value is from what was typed, when a decimal was typed and it was not stored exactly. */
private fun errorLine(state: FloatState, format: FloatFormat, stored: BigDecimal): String? {
    if (isHexInput(state.input)) return null
    val typed = runCatching { BigDecimal(state.input.trim().removePrefix("+").removePrefix("-")) }.getOrNull() ?: return null
    val signed = if (state.input.trim().startsWith("-")) typed.negate() else typed
    val diff = stored.subtract(signed)
    if (Ieee754.encode(state.input, format)?.let { Ieee754.decode(it, format).exact } == null) return null
    if (diff.signum() == 0) return "Stored exactly."
    val relative = diff.abs().divide(signed.abs(), MathContext(3)).toDouble()
    return "Error ${if (diff.signum() > 0) "+" else "-"}${approx(diff.abs(), 3)} (${"%.2e".format(java.util.Locale.ROOT, relative)} relative)."
}

@Composable
private fun InfoRow(label: String, value: String, colour: Color, mono: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colour, modifier = Modifier.width(88.dp))
        Text(
            value, style = MaterialTheme.typography.bodyMedium, color = colour,
            fontFamily = if (mono) FontFamily.Monospace else null, modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NeighbourRow(label: String, target: Long, format: FloatFormat, colour: Color, onClick: () -> Unit) {
    val d = Ieee754.decode(target, format)
    val hex = "0x" + Ieee754.hex(target, format)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClickLabel = "Show $label", onClick = onClick)
            .semantics { contentDescription = "$label, $hex" },
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colour, modifier = Modifier.width(88.dp))
        Column(Modifier.weight(1f)) {
            Text(hex, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium, color = colour)
            Text(valueText(d), style = MaterialTheme.typography.bodySmall, color = colour)
        }
    }
}
