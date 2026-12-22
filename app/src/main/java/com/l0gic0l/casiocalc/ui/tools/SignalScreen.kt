@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.Signal
import com.l0gic0l.casiocalc.math.tools.SignalScale
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.theme.LocalPrefs
import com.l0gic0l.casiocalc.ui.theme.corner

/**
 * Two boxes for the same thing said two ways: typing in one works out the other. Returns both values,
 * NaN where there is none. [forward] goes from [a] to [b].
 */
@Composable
internal fun twoWay(form: ToolForm, a: Entry, b: Entry, outside: String, forward: (Double) -> Double, backward: (Double) -> Double): Pair<Double, Double> {
    val fromB = form["by"] == b.key
    val typed = if (fromB) b else a
    val x = form.number(typed.key) ?: Double.NaN
    val y = if (x.isNaN()) Double.NaN else if (fromB) backward(x) else forward(x)
    val digits = LocalPrefs.current.toolDigits
    val problem = when {
        form.unreadable(typed.key) -> "Not a number this field can read"
        !x.isNaN() && !y.isFinite() -> outside
        else -> null
    }
    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
        listOf(a, b).forEachIndexed { i, e ->
            val own = e === typed
            EntryRow(
                e, if (own) form[e.key] else if (y.isFinite()) Quantity.figures(y, digits).replace('−', '-') else "", stackShape(i, 2),
                error = if (own) problem else null, computed = !own && y.isFinite(),
            ) { text ->
                form["by"] = e.key
                form[e.key] = text
            }
        }
    }
    return if (fromB) y to x else x to y
}

/** Between a transmitter's current, voltage or pressure and the reading it stands for. */
@Composable
fun SignalScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "signal", "low" to "0", "high" to "100", "unit" to "%", "signalValue" to "12", "by" to "signalValue")
    ToolScreen("Signal scaling", onBack, form) {
        val signal = Signal.entries[form.index("signal", Signal.entries.size)]
        val low = form.number("low") ?: Double.NaN
        val high = form.number("high") ?: Double.NaN
        val unit = form["unit"].trim()
        val root = form["root"] == "1"
        ChoiceCard("Signal", Signal.entries.map { it.label }, signal.ordinal, perRow = 3) { form["signal"] = "$it" }
        ToolEntries(
            form,
            Entry("low", "Reading at ${Quantity.figures(signal.low)} ${signal.unit}", unit = unit),
            Entry("high", "Reading at ${Quantity.figures(signal.high)} ${signal.unit}", unit = unit, error = "It has to differ from the other end".takeIf { low == high }),
            Entry("unit", "Unit of the reading", "e.g. °C, bar, m³/h", keyboard = KeyboardType.Text),
        )
        ChoiceCard("The signal follows", listOf("The reading", "Its square root"), if (root) 1 else 0) { form["root"] = "$it" }
        if (low.isNaN() || high.isNaN() || low == high) return@ToolScreen

        val scale = SignalScale(low, high, root)
        val (x, reading) = twoWay(
            form, Entry("signalValue", "Signal", unit = signal.unit), Entry("reading", "Reading", unit = unit),
            "The square root needs a reading on the full-scale side of ${Quantity.figures(low)}",
            { s -> scale.reading(signal.fraction(s)) }, { r -> signal.at(scale.fraction(r)) },
        )
        if (!x.isFinite() || !reading.isFinite()) return@ToolScreen
        val fraction = signal.fraction(x)
        Gauge(fraction)
        signal.remark(x)?.let { ToolNote(it, wrong = "Fault" in it) }
        SectionTitle("The same on other signals")
        AnswerLines(Signal.entries.filter { it != signal }.map { Line(it.label, "${Quantity.figures(it.at(fraction), 5)} ${it.unit}") })
        SectionTitle("Calibration points")
        AnswerLines(
            listOf(0.0, 0.25, 0.5, 0.75, 1.0).map { f ->
                Line("${Quantity.figures(f * 100)} %", "${Quantity.figures(signal.at(f), 5)} ${signal.unit}", "${figures(scale.reading(f))} $unit".trim())
            },
        )
    }
}

/** A bar filled to [fraction], with marks at every quarter. It swings to a new value like a needle. */
@Composable
private fun Gauge(fraction: Double) {
    val scheme = MaterialTheme.colorScheme
    val level by animateFloatAsState(fraction.toFloat().coerceIn(-0.05f, 1.05f), MaterialTheme.motionScheme.slowSpatialSpec(), label = "gauge")
    val inside = fraction in -1e-9..1.000000001
    val fill = if (inside) scheme.primary else scheme.error
    Surface(shape = corner(32.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp)) {
            Text("Of the range", style = MaterialTheme.typography.titleMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.85f))
            RollingText("${Quantity.figures(fraction * 100, 4)} %", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold))
            Canvas(Modifier.fillMaxWidth().padding(top = 14.dp).height(46.dp).clearAndSetSemantics {}) {
                val bar = 24.dp.toPx()
                val round = CornerRadius(bar / 2)
                drawRoundRect(scheme.surfaceContainerLowest, size = Size(size.width, bar), cornerRadius = round)
                val end = (level * size.width).coerceIn(bar, size.width)
                drawRoundRect(fill, size = Size(end, bar), cornerRadius = round)
                drawCircle(scheme.onPrimary, bar * 0.28f, Offset(end - bar / 2, bar / 2))
                for (i in 0..4) {
                    val x = (size.width * i / 4).coerceIn(2.dp.toPx(), size.width - 2.dp.toPx())
                    drawLine(scheme.onPrimaryContainer.copy(alpha = 0.6f), Offset(x, bar + 6.dp.toPx()), Offset(x, bar + (if (i % 2 == 0) 18 else 12).dp.toPx()), 2.dp.toPx())
                }
            }
        }
    }
}
