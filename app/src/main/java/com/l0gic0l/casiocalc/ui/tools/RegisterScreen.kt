package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.Registers
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.Stack
import com.l0gic0l.casiocalc.ui.theme.corner

/** Numbers spread over 16-bit registers, in each of the orders that devices put them in. */
@Composable
fun RegisterScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "registers", "words" to "4048 F5C3", "number" to "3.14")
    ToolScreen("Registers", onBack, form, listOf("Read", "Write"), initialTab) { tab ->
        val decimal = form["base"] == "1"
        ChoiceCard("Registers are written in", listOf("Hexadecimal", "Decimal"), if (decimal) 1 else 0) { i ->
            // The same registers in the other base.
            if ((i == 1) != decimal) Registers.parse(form["words"], decimal)?.let { form["words"] = it.joinToString(" ") { w -> show(w, i == 1) } }
            form["base"] = "$i"
        }
        if (tab == 0) ReadTab(form, decimal) else WriteTab(form, decimal)
    }
}

private fun show(word: Int, decimal: Boolean) = if (decimal) "$word" else "%04X".format(word)

@Composable
private fun ReadTab(form: ToolForm, decimal: Boolean) {
    val words = Registers.parse(form["words"], decimal)
    ToolEntries(
        form,
        Entry(
            "words", "Registers as they arrive", if (decimal) "e.g. 16456 62915" else "e.g. 4048 F5C3", keyboard = KeyboardType.Text,
            note = when (words?.size) { 1 -> "16 bits"; 2 -> "32 bits"; 4 -> "64 bits"; else -> null },
            error = when {
                form["words"].isBlank() -> null
                words == null -> if (decimal) "Numbers from 0 to 65535, with spaces between them" else "Up to four hex digits for each, with spaces between them"
                words.size !in listOf(1, 2, 4) -> "One, two or four registers make up a number"
                else -> null
            },
        ),
    )
    val count = words?.size ?: return
    // One register has no words to swap.
    val orders = if (count == 1) listOf(Registers.Order.ABCD, Registers.Order.BADC) else Registers.Order.entries
    val readings = orders.mapNotNull { Registers.read(words, it) }
    val copy = rememberCopy()
    val scheme = MaterialTheme.colorScheme
    Stack(readings) { r, shape ->
        val main = written(r.float.ifEmpty { r.signed })
        Surface(shape = shape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.clickable(onClickLabel = "Copy") { copy(r.float.ifEmpty { r.signed }) }.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = corner(10.dp), color = scheme.primary, contentColor = scheme.onPrimary) {
                        Text(if (count == 1) r.order.label.take(2) else r.order.label, style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    Text(r.order.note, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
                Text(main, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { contentDescription = "${r.order.label} = $main" })
                val whole = if (r.signed == r.unsigned) "As an integer ${r.signed}" else "As an integer ${written(r.signed)}, unsigned ${r.unsigned}"
                Text(if (r.float.isEmpty()) "Unsigned ${r.unsigned}" else whole, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
    ToolNote("The right order is the one that gives a sensible number. A device's manual may count registers from 0 or from 1.")
}

private val kinds = listOf("32-bit float", "32-bit integer", "64-bit float", "16-bit integer")

@Composable
private fun WriteTab(form: ToolForm, decimal: Boolean) {
    val kind = form.index("kind", kinds.size)
    ChoiceCard("Store it as", kinds, kind, perRow = 2) { form["kind"] = "$it" }
    val x = form.number("number")
    val whole = x != null && x == Math.rint(x)
    val count = when (kind) { 2 -> 4; 3 -> 1; else -> 2 }
    val bits: Long? = when {
        x == null -> null
        kind == 0 -> java.lang.Float.floatToIntBits(x.toFloat()).toLong() and 0xFFFFFFFFL
        kind == 2 -> java.lang.Double.doubleToLongBits(x)
        // Unsigned values share the registers with negative ones, so both ranges are let through.
        kind == 1 -> x.toLong().takeIf { whole && x >= Int.MIN_VALUE.toDouble() && x <= 4294967295.0 }?.and(0xFFFFFFFFL)
        else -> x.toLong().takeIf { whole && x in -32768.0..65535.0 }?.and(0xFFFFL)
    }
    ToolEntries(
        form,
        Entry(
            "number", "Number to store", "e.g. 3.14",
            error = if (x == null || bits != null) null else if (!whole) "An integer has no decimals" else "Too large for ${if (kind == 1) "two registers" else "one register"}",
        ),
    )
    if (bits == null) return
    val orders = if (count == 1) listOf(Registers.Order.ABCD, Registers.Order.BADC) else Registers.Order.entries
    AnswerLines(orders.map { o -> Line(if (count == 1) o.label.take(2) else o.label, Registers.write(bits, count, o).joinToString(" ") { show(it, decimal) }, o.note) }, code = true)
    if (kind == 0 && x != null && x.toFloat().toDouble() != x) ToolNote("32 bits hold it as ${x.toFloat().toDouble().toBigDecimal().toPlainString().take(24)}.")
}
