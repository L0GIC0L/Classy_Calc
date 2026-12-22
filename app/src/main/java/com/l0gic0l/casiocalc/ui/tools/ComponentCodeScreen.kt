package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.tools.ComponentCodes
import com.l0gic0l.casiocalc.math.tools.Dimension
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.UnitDef
import com.l0gic0l.casiocalc.math.tools.Units
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle

/** The codes printed on capacitors and inductors, read and written. */
@Composable
fun ComponentCodeScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "capcodes", "cap" to "104K", "ind" to "101", "diel" to "X7R")
    ToolScreen("Capacitor codes", onBack, form, listOf("Capacitors", "Inductors", "Ceramics"), initialTab) { tab ->
        when (tab) {
            0 -> CodeTab(
                form, "cap", "Code on the capacitor", "104K", Dimension.CAPACITANCE, listOf("pF", "nF", "µF"),
                ComponentCodes::capacitor, ComponentCodes::capacitorCode, coil = false,
                "Two figures and a number of zeros, in picofarads. R, n or µ stands where the decimal point goes. A digit and a letter in front, such as 2A, give the voltage.",
            )
            1 -> CodeTab(
                form, "ind", "Code on the inductor", "101", Dimension.INDUCTANCE, listOf("nH", "µH", "mH"),
                ComponentCodes::inductor, ComponentCodes::inductorCode, coil = true,
                "Two figures and a number of zeros, in microhenries. R stands for the decimal point; N for it in nanohenries.",
            )
            else -> CeramicTab(form)
        }
    }
}

@Composable
private fun CodeTab(
    form: ToolForm, key: String, label: String, hint: String, dimension: Dimension, units: List<String>,
    read: (String) -> ComponentCodes.Reading?, write: (Double) -> String?, coil: Boolean, help: String,
) {
    val code = form[key]
    val reading = read(code)
    PartPicture(code.trim().ifEmpty { "?" }, coil)
    ToolEntries(
        form,
        Entry(
            key, label, "e.g. $hint", keyboard = KeyboardType.Text, capitals = KeyboardCapitalization.Characters,
            error = "This is not a code this screen knows".takeIf { code.isNotBlank() && reading == null },
        ),
    )
    if (reading != null) {
        AnswerCard("Value", Quantity.format(reading.value, dimension))
        val extras = listOfNotNull(reading.tolerance?.let { "Tolerance" to it }, reading.volts?.let { "Rated voltage" to "${Quantity.figures(it)} V" })
        if (extras.isNotEmpty()) AnswerTiles(extras)
        AnswerLines(units.map { u -> Line("In $u", Quantity.figures(checkNotNull(Units.find(dimension, u) as UnitDef?).fromSi(reading.value), 6) + " $u") })
    }
    SectionTitle("The other way round")
    val base = Units.base(dimension).symbol
    val wanted = Quantity.parse(form["${key}Value"], base)?.value
    val answer = wanted?.let(write)
    ToolEntries(
        form,
        Entry(
            "${key}Value", "Value to look for", if (coil) "e.g. 4.7u or 47n" else "e.g. 100n or 4.7u", unit = base, keyboard = KeyboardType.Text,
            error = when {
                form["${key}Value"].isBlank() || answer != null -> null
                wanted == null -> "Not a value this field can read"
                else -> "This value has more than two figures or is out of range"
            },
        ),
    )
    if (answer != null) AnswerLines(listOf(Line("Look for", answer, Quantity.format(wanted, dimension), strong = true)), code = true)
    ToolNote(help)
}

@Composable
private fun CeramicTab(form: ToolForm) {
    val d = ComponentCodes.dielectric(form["diel"])
    ToolEntries(
        form,
        Entry(
            "diel", "Code of the ceramic", "e.g. X7R", keyboard = KeyboardType.Text, capitals = KeyboardCapitalization.Characters,
            error = "Not a code from EIA-198".takeIf { form["diel"].isNotBlank() && d == null },
        ),
    )
    if (d != null) {
        AnswerCard("Changes by up to", d.change, "over its whole temperature range")
        AnswerTiles(listOf("From" to "${d.low} °C".replace('-', '−'), "To" to "${d.high} °C"))
    }
    ToolNote("X7R and X5R also lose capacitance as the voltage across them rises, often half of it at the rated voltage. C0G (NP0) does not.")
}

/** The part with its code on it: a ceramic disc on two leads, or a chip inductor with its windings. */
@Composable
private fun PartPicture(code: String, coil: Boolean) {
    val lead = MaterialTheme.colorScheme.outline
    val body = if (coil) listOf(Color(0xFF4A4F57), Color(0xFF2B2F35)) else listOf(Color(0xFFE59A3C), Color(0xFFC06F1C))
    val print = if (coil) Color(0xFFF2F2F2) else Color(0xFF3B1F06)
    Box(Modifier.fillMaxWidth().height(150.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val c = Offset(size.width / 2, size.height * 0.42f)
            if (coil) {
                val s = Size(150.dp.toPx(), 92.dp.toPx())
                val at = Offset(c.x - s.width / 2, size.height / 2 - s.height / 2)
                val pad = Size(26.dp.toPx(), 56.dp.toPx())
                for (x in listOf(at.x - 10.dp.toPx(), at.x + s.width - 16.dp.toPx())) {
                    drawRoundRect(Color(0xFFC9CDD2), Offset(x, size.height / 2 - pad.height / 2), pad, CornerRadius(5.dp.toPx()))
                }
                drawRoundRect(Brush.verticalGradient(body, at.y, at.y + s.height), at, s, CornerRadius(20.dp.toPx()))
            } else {
                for (side in listOf(-1, 1)) drawLine(lead, c + Offset(side * 26.dp.toPx(), 0f), Offset(c.x + side * 26.dp.toPx(), size.height), 4.dp.toPx())
                drawCircle(Brush.verticalGradient(body, c.y - 58.dp.toPx(), c.y + 58.dp.toPx()), 58.dp.toPx(), c)
            }
        }
        val size = if (code.length <= 4) 30.sp else if (code.length <= 7) 20.sp else 13.sp
        RollingText(code.take(12), if (coil) Modifier else Modifier.offset(y = (-12).dp), MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = size), print)
    }
}
