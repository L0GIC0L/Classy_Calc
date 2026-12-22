package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.l0gic0l.casiocalc.data.FloatState
import com.l0gic0l.casiocalc.math.tools.Decoded
import com.l0gic0l.casiocalc.math.tools.FloatClass
import com.l0gic0l.casiocalc.math.tools.FloatFormat
import com.l0gic0l.casiocalc.math.tools.Ieee754
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.ConnectedChoice
import com.l0gic0l.casiocalc.ui.expressive.sideShape
import com.l0gic0l.casiocalc.ui.motion.pressScale
import com.l0gic0l.casiocalc.ui.theme.corner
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
        actions = { TextButton(onClick = { update(FloatState()) }, shapes = ButtonDefaults.shapes()) { Text("Reset") } },
    ) { m ->
        ToolPage(m) {
            Cascade {
                ConnectedChoice(FloatFormat.entries.map { it.label }, format.ordinal) { i ->
                    val keep = if (decoded != null && isHexInput(state.input)) valueAsInput(decoded) else state.input
                    update(state.copy(format = FloatFormat.entries[i].name, input = keep))
                }
                val wrong = when {
                    state.input.isBlank() || bits != null -> null
                    isHexInput(state.input) -> "Needs 1 to ${format.totalBits / 4} hex digits for ${format.label}."
                    else -> "Not a number this field can read."
                }
                EntryRow(Entry("input", "Decimal, inf, nan or 0x hex", hint = "0.1 or 0x3DCCCCCD", keyboard = KeyboardType.Text), state.input, corner(24.dp), wrong) { update(state.copy(input = it)) }
                BitGrid(format, bits ?: 0L, enabled = bits != null || state.input.isBlank()) { flipped ->
                    update(state.copy(input = "0x" + Ieee754.hex(flipped, format)))
                }
                if (decoded != null && bits != null) {
                    Stored(state, format, decoded)
                    AnswerLines(linesOf(format, bits, decoded), code = true)
                    if (decoded.cls != FloatClass.QUIET_NAN && decoded.cls != FloatClass.SIGNALING_NAN) Neighbours(format, bits) { update(state.copy(input = "0x" + Ieee754.hex(it, format))) }
                }
            }
        }
    }
}

// ---- Bits -------------------------------------------------------------------------------------

/** What a bit belongs to. */
private enum class Field(val label: String) { SIGN("sign"), EXPONENT("exponent"), FRACTION("fraction") }

private fun fieldOf(index: Int, format: FloatFormat) = when {
    index == format.totalBits - 1 -> Field.SIGN
    index >= format.fractionBits -> Field.EXPONENT
    else -> Field.FRACTION
}

@Composable
private fun coloursOf(field: Field): Pair<Color, Color> {
    val s = MaterialTheme.colorScheme
    return when (field) {
        Field.SIGN -> s.error to s.onError
        Field.EXPONENT -> s.tertiary to s.onTertiary
        Field.FRACTION -> s.primary to s.onPrimary
    }
}

@Composable
private fun BitGrid(format: FloatFormat, bits: Long, enabled: Boolean, onFlip: (Long) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val total = format.totalBits
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FlowRow(Modifier.padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Legend("sign", coloursOf(Field.SIGN).first)
                Legend("exponent ${format.exponentBits}", coloursOf(Field.EXPONENT).first)
                Legend("fraction ${format.fractionBits}", coloursOf(Field.FRACTION).first)
            }
            // Bit 0 is the least significant. Each row holds eight bits, so even binary64 fits a phone.
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (start in total - 1 downTo 0 step BITS_PER_ROW) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in start downTo maxOf(start - BITS_PER_ROW + 1, 0)) {
                            if (i != start && (i + 1) % 4 == 0) Spacer(Modifier.width(4.dp))
                            BitCell(i, format, (bits ushr i) and 1L == 1L, enabled, Modifier.weight(1f)) { onFlip(bits xor (1L shl i)) }
                        }
                    }
                }
            }
            Text("Tap a bit to flip it.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
        }
    }
}

@Composable
private fun Legend(text: String, colour: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(colour))
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One bit. A 1 is round and filled in the colour of its field, a 0 square and pale, and it turns from one into the other. */
@Composable
private fun BitCell(index: Int, format: FloatFormat, set: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val field = fieldOf(index, format)
    val (colour, onColour) = coloursOf(field)
    val one by animateFloatAsState(if (set) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "bit")
    val shade = one.coerceIn(0f, 1f)
    Box(
        modifier
            .height(34.dp)
            .graphicsLayer {
                // It swells a little on its way.
                val s = 1f + 0.35f * shade * (1f - shade)
                scaleX = s
                scaleY = s
            }
            .clip(corner(lerp(8.dp, 17.dp, one).coerceAtLeast(0.dp)))
            .background(colour.copy(alpha = 0.16f + 0.84f * shade))
            .semantics { contentDescription = "Bit $index, ${field.label}, ${if (set) 1 else 0}" }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (set) "1" else "0", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
            color = lerp(MaterialTheme.colorScheme.onSurface, onColour, shade), modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

// ---- What the pattern stands for --------------------------------------------------------------

/** The value the pattern stores, large, over its digits in full and how far it is from what was typed. */
@Composable
private fun Stored(state: FloatState, format: FloatFormat, d: Decoded) {
    val exact = d.exact
    if (exact == null) {
        AnswerCard("Stored value", valueText(d, if (d.sign == 1) "−" else ""))
        return
    }
    val value = approx(exact).let { if (d.sign == 1 && exact.signum() == 0) "-0" else it }.replace('-', '−')
    AnswerCard("Stored value", value, note = errorLine(state, format, exact)) {
        val digits = (if (exact.signum() == 0) (if (d.sign == 1) "-0" else "0") else exact.toPlainString()).replace('-', '−')
        if (digits == value) return@AnswerCard
        // Subnormal doubles run to about 750 digits: show the start and let a tap open the rest.
        var expanded by rememberSaveable(digits) { mutableStateOf(false) }
        val long = digits.length > 80
        Text(
            if (long && !expanded) {
                val short = exact.round(MathContext(40)).toString().replace("E+", "E")
                val e = short.indexOf('E').takeIf { it >= 0 } ?: short.length
                short.substring(0, e) + "…" + short.substring(e) + " (${exact.precision()} significant digits, tap to show all)"
            } else digits,
            fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium,
            modifier = (if (long) Modifier.clickable { expanded = !expanded } else Modifier).padding(top = 4.dp),
        )
    }
}

private fun linesOf(format: FloatFormat, bits: Long, d: Decoded): List<Line> = buildList {
    add(Line("Hex", "0x" + Ieee754.hex(bits, format), strong = true))
    if (d.exponent != null) {
        val significand = d.exact!!.abs().divide(BigDecimal(2).pow(d.exponent, MathContext(40)), MathContext(12))
        if (d.exact.signum() != 0) add(Line("Significand × power of two", "${approx(significand)} × 2${superscript(d.exponent)}"))
        add(Line("Exponent", "${d.exponent}".replace('-', '−'), "stored as ${d.biasedExponent}, which is ${format.bias} more".takeIf { d.biasedExponent > 0 } ?: "stored as 0, as for every zero and subnormal"))
        add(Line("ulp", approx(d.ulp!!, 6).replace('-', '−'), "gap to the next number"))
    } else {
        add(Line("Exponent", "all ones", "stored as ${d.biasedExponent}"))
        if (d.cls != FloatClass.INFINITE) add(Line("Payload", "0x" + java.lang.Long.toHexString(d.fraction).uppercase()))
    }
    add(Line("Class", className(d.cls)))
}

private fun superscript(n: Int) = "$n".map { if (it == '-') '⁻' else "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")

/** How far the stored value is from what was typed, when a decimal was typed and it was not stored exactly. */
private fun errorLine(state: FloatState, format: FloatFormat, stored: BigDecimal): String? {
    if (isHexInput(state.input)) return null
    val typed = runCatching { BigDecimal(state.input.trim().removePrefix("+").removePrefix("-")) }.getOrNull() ?: return null
    val signed = if (state.input.trim().startsWith("-")) typed.negate() else typed
    val diff = stored.subtract(signed)
    if (Ieee754.encode(state.input, format)?.let { Ieee754.decode(it, format).exact } == null) return null
    if (diff.signum() == 0) return "Stored exactly."
    val relative = diff.abs().divide(signed.abs(), MathContext(3))
    return "Off by ${if (diff.signum() > 0) "+" else "−"}${approx(diff.abs(), 3)}, a relative error of ${approx(relative, 3)}.".replace('-', '−')
}

/** The numbers on either side; a tap goes there. */
@Composable
private fun Neighbours(format: FloatFormat, bits: Long, onJump: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Neighbour("Next down", Icons.Default.KeyboardArrowDown, Ieee754.nextDown(bits, format), format, 0, onJump)
        Neighbour("Next up", Icons.Default.KeyboardArrowUp, Ieee754.nextUp(bits, format), format, 1, onJump)
    }
}

@Composable
private fun RowScope.Neighbour(label: String, icon: ImageVector, target: Long, format: FloatFormat, index: Int, onJump: (Long) -> Unit) {
    val hex = "0x" + Ieee754.hex(target, format)
    val interaction = remember { MutableInteractionSource() }
    val value = valueText(Ieee754.decode(target, format)).replace('-', '−')
    Surface(
        onClick = { onJump(target) }, shape = sideShape(index, 2), color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        interactionSource = interaction,
        modifier = Modifier.weight(1f).fillMaxHeight().pressScale(interaction, 0.95f).semantics(mergeDescendants = true) { contentDescription = "$label, $hex" },
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp).clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(icon, contentDescription = null)
            }
            Text(value, style = MaterialTheme.typography.bodyMedium)
            Text(hex, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
        }
    }
}
