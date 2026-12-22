package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.PlatinumSensor
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.Thermistor
import com.l0gic0l.casiocalc.math.tools.Thermocouple
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.Stack

private val platinum = listOf(100.0, 200.0, 500.0, 1000.0)

/** Temperature from what a thermocouple, a platinum sensor or a thermistor gives, and the other way round. */
@Composable
fun SensorScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "tempsensor", "cold" to "25", "r25" to "10k", "beta" to "3950", "t" to "100")
    ToolScreen("Temperature sensors", onBack, form, listOf("Thermocouple", "Platinum", "Thermistor"), initialTab) { tab ->
        when (tab) {
            0 -> ThermocoupleTab(form)
            1 -> PlatinumTab(form)
            else -> ThermistorTab(form)
        }
    }
}

/** The scale temperatures are typed and shown in. */
private class Scale(val fahrenheit: Boolean) {
    val unit = if (fahrenheit) "°F" else "°C"
    fun shown(c: Double) = if (fahrenheit) c * 1.8 + 32 else c
    fun celsius(x: Double) = if (fahrenheit) (x - 32) / 1.8 else x
    fun text(c: Double) = Quantity.figures(shown(c), 5) + " " + unit
}

/** The choice of °C or °F. A change keeps the temperatures typed, not their digits. */
@Composable
private fun scaleOf(form: ToolForm, vararg keys: String): Scale {
    val scale = Scale(form["f"] == "1")
    ChoiceCard(null, listOf("Celsius", "Fahrenheit"), if (scale.fahrenheit) 1 else 0) { i ->
        val next = Scale(i == 1)
        if (next.fahrenheit != scale.fahrenheit) for (k in keys) form.number(k)?.let { form[k] = Quantity.figures(next.shown(scale.celsius(it)), 6).replace('−', '-') }
        form["f"] = "$i"
    }
    return scale
}

@Composable
private fun ThermocoupleTab(form: ToolForm) {
    val type = Thermocouple.entries[form.index("type", Thermocouple.entries.size)]
    ChoiceCard("Type", Thermocouple.entries.map { it.name }, type.ordinal, perRow = 4) { form["type"] = "$it" }
    val scale = scaleOf(form, "t", "cold")
    val cold = form.number("cold")?.let(scale::celsius) ?: 0.0
    val offset = type.millivolts(cold)
    ToolEntries(form, Entry("cold", "Temperature at the terminals", "0", unit = scale.unit, note = "The cold junction, where the thermocouple meets copper"))
    val (shown, mv) = twoWay(
        form, Entry("t", "Temperature at the tip", unit = scale.unit), Entry("mv", "Voltage at the terminals", unit = "mV"),
        "Type ${type.name} is defined from ${scale.text(type.low)} to ${scale.text(type.high)}",
        { x -> type.millivolts(scale.celsius(x)) - offset }, { x -> type.celsius(x + offset).let(scale::shown) },
    )
    val t = scale.celsius(shown)
    if (t.isFinite() && mv.isFinite()) {
        AnswerTiles(listOf("Changes by" to "${Quantity.figures(type.sensitivity(t), 3)} µV/K", "Against 0 °C" to "${Quantity.figures(type.millivolts(t), 5)} mV"))
    }
    val curve = remember(type, scale.fahrenheit) { sampled(scale.shown(type.low), scale.shown(type.high)) { type.millivolts(scale.celsius(it).coerceIn(type.low, type.high)) } }
    val top = curve.max().toDouble()
    ToolChart(
        listOf(Curve(type.name, curve, MaterialTheme.colorScheme.primary)), scale.shown(type.low), scale.shown(type.high), minOf(curve.min() * 1.15, -0.12 * top), top * 1.08,
        "Millivolts of type ${type.name} against temperature", height = 180.dp,
        dot = if (t.isFinite() && mv.isFinite()) scale.shown(t) to type.millivolts(t) else null, caption = "mV against ${scale.unit}, terminals at ${scale.text(0.0)}",
    )
    AnswerLines(listOf(Line("Made of", type.materials), Line("Good for", type.use), Line("Range", "${scale.text(type.low)} to ${scale.text(type.high)}")))
    Wires(type)
}

private class Wire(val name: String, val argb: Long)

private val white = Wire("white", 0xFFF5F5F5)
private val red = Wire("red", 0xFFD32F2F)
private val black = Wire("black", 0xFF212121)

/** The insulation of the positive wire of extension cable, as on the charts of Omega and WIKA; the negative one is red (ANSI) or white (IEC) throughout. */
private val ansi = mapOf(
    Thermocouple.K to Wire("yellow", 0xFFFBC02D), Thermocouple.J to white, Thermocouple.T to Wire("blue", 0xFF1976D2), Thermocouple.E to Wire("purple", 0xFF7B1FA2),
    Thermocouple.N to Wire("orange", 0xFFF57C00), Thermocouple.R to black, Thermocouple.S to black, Thermocouple.B to Wire("grey", 0xFF9E9E9E),
)
private val iec = mapOf(
    Thermocouple.K to Wire("green", 0xFF388E3C), Thermocouple.J to black, Thermocouple.T to Wire("brown", 0xFF795548), Thermocouple.E to Wire("violet", 0xFF7B1FA2),
    Thermocouple.N to Wire("pink", 0xFFF48FB1), Thermocouple.R to Wire("orange", 0xFFF57C00), Thermocouple.S to Wire("orange", 0xFFF57C00), Thermocouple.B to Wire("grey", 0xFF9E9E9E),
)

@Composable
private fun Wires(type: Thermocouple) {
    SectionTitle("Wire colours")
    val rows = listOf(Triple("ANSI MC96.1", ansi.getValue(type), red), Triple("IEC 60584-3", iec.getValue(type), white))
    val scheme = MaterialTheme.colorScheme
    Stack(rows) { (standard, plus, minus), shape ->
        Surface(shape = shape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(standard, style = MaterialTheme.typography.bodyLarge)
                    Text("+ ${plus.name}, − ${minus.name}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                Canvas(Modifier.width(96.dp).height(34.dp).clearAndSetSemantics {}) {
                    for ((i, w) in listOf(plus, minus).withIndex()) {
                        val y = size.height * (0.25f + 0.5f * i)
                        // An outline keeps white wires visible on a light screen and black ones on a dark one.
                        drawLine(scheme.outline, Offset(8.dp.toPx(), y), Offset(size.width - 8.dp.toPx(), y), 12.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(w.argb), Offset(8.dp.toPx(), y), Offset(size.width - 8.dp.toPx(), y), 10.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatinumTab(form: ToolForm) {
    val r0 = platinum[form.index("pt", platinum.size)]
    ChoiceCard("Resistance at 0 °C", platinum.map { "Pt${it.toInt()}" }, platinum.indexOf(r0)) { form["pt"] = "$it" }
    val scale = scaleOf(form, "t", "cold")
    val (shown, ohms) = twoWay(
        form, Entry("t", "Temperature", unit = scale.unit), Entry("ohms", "Resistance", unit = "Ω"),
        "IEC 60751 goes from ${scale.text(PlatinumSensor.LOW)} to ${scale.text(PlatinumSensor.HIGH)}",
        { x -> PlatinumSensor.ohms(scale.celsius(x), r0) }, { x -> PlatinumSensor.celsius(x, r0).let(scale::shown) },
    )
    val t = scale.celsius(shown)
    if (!t.isFinite() || !ohms.isFinite()) return
    val slope = (PlatinumSensor.ohms((t + 0.5).coerceAtMost(850.0), r0) - PlatinumSensor.ohms((t - 0.5).coerceAtLeast(-200.0), r0)) / ((t + 0.5).coerceAtMost(850.0) - (t - 0.5).coerceAtLeast(-200.0))
    AnswerTiles(listOf("Changes by" to "${Quantity.figures(slope, 4)} Ω/K", "1 Ω of cable reads" to "+${Quantity.figures(1 / slope * if (scale.fahrenheit) 1.8 else 1.0, 3)} ${scale.unit}"))
    val curve = remember(r0, scale.fahrenheit) { sampled(scale.shown(-200.0), scale.shown(850.0)) { PlatinumSensor.ohms(scale.celsius(it).coerceIn(-200.0, 850.0), r0) } }
    ToolChart(
        listOf(Curve("Pt", curve, MaterialTheme.colorScheme.primary)), scale.shown(-200.0), scale.shown(850.0), -0.35 * r0, 4.1 * r0, "Resistance against temperature",
        height = 180.dp, dot = scale.shown(t) to ohms, caption = "Ω against ${scale.unit}",
    )
    SectionTitle("Tolerance here")
    AnswerLines(PlatinumSensor.tolerances(t).map { (name, k) -> Line("Class $name", "±${Quantity.figures(k * if (scale.fahrenheit) 1.8 else 1.0, 3)} ${scale.unit}") })
    ToolNote("For sensors to IEC 60751 (α = 0.00385). Two-wire connections add the cable's resistance; three or four wires take it out again.")
}

@Composable
private fun ThermistorTab(form: ToolForm) {
    val scale = scaleOf(form, "t", "cold")
    val r25 = form.number("r25")
    val beta = form.number("beta")
    ToolEntries(form, Entry("r25", "Resistance at 25 °C", "e.g. 10k", unit = "Ω", keyboard = KeyboardType.Text), Entry("beta", "Constant B", "e.g. 3950", unit = "K", note = "From the data sheet, usually between 3000 and 4500"))
    if (r25 == null || beta == null || r25 <= 0 || beta <= 0) return
    val sensor = Thermistor(r25, beta)
    val (shown, ohms) = twoWay(
        form, Entry("t", "Temperature", unit = scale.unit), Entry("ntc", "Resistance", unit = "Ω", keyboard = KeyboardType.Text),
        "Outside what a thermistor can do",
        { x -> scale.celsius(x).let { if (it > -100 && it < 400) sensor.ohms(it) else Double.NaN } },
        { x -> if (x > 0) sensor.celsius(x).let { if (it > -100 && it < 400) scale.shown(it) else Double.NaN } else Double.NaN },
    )
    val t = scale.celsius(shown)
    if (!t.isFinite() || !ohms.isFinite()) return
    AnswerTiles(listOf("Changes by" to "${Quantity.figures(-beta / ((t + 273.15) * (t + 273.15)) * 100, 3)} %/K", "Of its 25 °C value" to "${Quantity.figures(ohms / r25 * 100, 3)} %"))
    val from = scale.shown(-20.0)
    val to = scale.shown(120.0)
    val curve = remember(r25, beta, scale.fahrenheit) { sampled(from, to) { sensor.ohms(scale.celsius(it)) / 1000 } }
    val top = sensor.ohms(0.0) / 1000
    ToolChart(
        listOf(Curve("NTC", curve, MaterialTheme.colorScheme.primary)), from, to, -0.12 * top, top, "Resistance against temperature", height = 180.dp,
        dot = if (t in 0.0..120.0) scale.shown(t) to ohms / 1000 else null, caption = "kΩ against ${scale.unit}",
    )
    ToolNote("The B equation is good to about a degree between 0 and 70 °C. The table in the data sheet is better further out.")
}
