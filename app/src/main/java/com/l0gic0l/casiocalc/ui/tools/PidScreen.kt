package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.CriticalGain
import com.l0gic0l.casiocalc.math.tools.LoopResponse
import com.l0gic0l.casiocalc.math.tools.PidGains
import com.l0gic0l.casiocalc.math.tools.Process
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.TuningRule
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle

/** Controller settings from a step test or from the gain at which the loop swings, with the loop's answer drawn. */
@Composable
fun PidScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "pid", "k" to "2", "theta" to "3", "tau" to "10", "rule" to "1", "kc" to "1", "ti" to "10", "td" to "0", "ku" to "8", "pu" to "4")
    ToolScreen("PID tuning", onBack, form, listOf("Step test", "Critical gain"), initialTab) { tab -> if (tab == 0) StepTab(form) else CriticalTab(form) }
}

private fun seconds(x: Double) = if (x.isInfinite()) "off" else "${Quantity.figures(x, 4)} s"

@Composable
private fun Settings(g: PidGains) {
    AnswerTiles(listOf("Gain K_c".replace("_c", "ₚ") to Quantity.figures(g.kc, 4), "Integral time Tᵢ" to seconds(g.ti), "Derivative time" to seconds(g.td)), perRow = 3)
}

@Composable
private fun StepTab(form: ToolForm) {
    val k = form.number("k")
    val theta = form.number("theta")
    val tau = form.number("tau")
    ToolEntries(
        form,
        Entry("k", "Process gain", note = "How far the reading moves per unit of controller output", error = "It cannot be zero".takeIf { k == 0.0 }),
        Entry("theta", "Dead time", unit = "s", note = "Until the reading starts to move", error = "It has to be more than zero".takeIf { theta != null && theta <= 0 }),
        Entry("tau", "Time constant", unit = "s", note = "From there to 63 % of the change", error = "It has to be more than zero".takeIf { tau != null && tau <= 0 }),
    )
    if (k == null || theta == null || tau == null || k == 0.0 || theta <= 0 || tau <= 0) return
    val process = Process(k, theta, tau)
    val rules = TuningRule.entries
    val picked = form.index("rule", rules.size + 1)
    ChoiceCard("Rule", rules.map { it.label.replace("Ziegler–Nichols", "Z–N") } + "My own", picked, perRow = 2) { i ->
        // Trying things out starts from the rule last looked at.
        if (i == rules.size && picked < rules.size) rules[picked].gains(process).let {
            form["kc"] = Quantity.figures(it.kc, 4)
            form["ti"] = Quantity.figures(it.ti, 4)
            form["td"] = Quantity.figures(it.td, 4)
        }
        form["rule"] = "$i"
    }
    val own = picked == rules.size
    if (own) ToolEntries(form, Entry("kc", "Gain Kₚ"), Entry("ti", "Integral time Tᵢ", "empty for none", unit = "s"), Entry("td", "Derivative time", "empty for none", unit = "s"))
    val gains = if (own) PidGains(form.number("kc") ?: 0.0, form.number("ti")?.takeIf { it > 0 } ?: Double.POSITIVE_INFINITY, form.number("td")?.coerceAtLeast(0.0) ?: 0.0) else rules[picked].gains(process)
    if (!own) Settings(gains)
    val r = remember(k, theta, tau, gains) { LoopResponse(process, gains) }
    val scheme = MaterialTheme.colorScheme
    // As much time as the loop needs to come to rest and a little more, in fewer points than the simulation has.
    val shown = if (r.settles) minOf(r.span, 1.8 * r.settlingTime) else r.span
    val last = (shown / r.dt).toInt().coerceIn(300, r.output.size - 1)
    fun thin(a: DoubleArray, scale: Double) = FloatArray(301) { (a[it * last / 300] * scale).coerceIn(-50.0, 50.0).toFloat() }
    val top = r.output.maxOrNull()?.takeIf { it.isFinite() }?.coerceIn(1.15, 3.0) ?: 3.0
    ToolChart(
        listOf(Curve("Controller output × gain", thin(r.control, k), scheme.tertiary.copy(alpha = 0.6f), 2.dp), Curve("Reading", thin(r.output, 1.0), scheme.primary, 4.dp)),
        0.0, last * r.dt, -0.15, maxOf(top * 1.08, 1.3), "The reading after the setpoint goes up by one", level = 1.0, caption = "Seconds after the setpoint goes up by 1",
    )
    if (r.settles) {
        AnswerTiles(listOf("Overshoot" to "${Quantity.figures(r.overshoot * 100, 2)} %", "Rises in" to seconds(r.riseTime), "Settles in" to seconds(r.settlingTime)), perRow = 3)
    } else {
        ToolNote("This loop does not settle: it keeps swinging, or it takes longer than the time drawn.", wrong = true)
    }
    if (!own) ToolNote(rules[picked].note + ".")
    SectionTitle("For controllers with three gains")
    AnswerLines(
        listOf(Line("Proportional", Quantity.figures(gains.kc, 4), "Kₚ"), Line("Integral", if (gains.ti.isInfinite()) "0" else Quantity.figures(gains.ki, 4), "Kᵢ = Kₚ/Tᵢ, per second"), Line("Derivative", Quantity.figures(gains.kd, 4), "K_d = Kₚ·T_d, seconds".replace("_d", "d"))),
    )
    ToolNote("A sketch for a first setting, not a promise: real processes change with load, and valves stick. Try it with the smallest gain first.")
}

@Composable
private fun CriticalTab(form: ToolForm) {
    val ku = form.number("ku")
    val pu = form.number("pu")
    ToolEntries(
        form,
        Entry("ku", "Critical gain", note = "With only the proportional part on, the gain at which the loop just keeps swinging"),
        Entry("pu", "Period of the swing", unit = "s"),
    )
    if (ku == null || pu == null || ku <= 0 || pu <= 0) return
    for ((name, gains) in CriticalGain.table(ku, pu)) {
        SectionTitle(name)
        Settings(gains)
    }
    ToolNote("Tyreus and Luyben's settings are calmer than Ziegler and Nichols'. Only bring a loop to its critical gain where swinging does no harm.")
}
