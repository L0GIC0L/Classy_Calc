package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.ln

private val inverting = FormulaSet(
    "inverting", "Inverting amplifier",
    listOf(
        v("R_in", "Input resistor", RESISTANCE), v("R_f", "Feedback resistor", RESISTANCE), v("A", "Gain"),
        v("V_in", "Input voltage", VOLTAGE), v("V_out", "Output voltage", VOLTAGE),
    ),
    listOf(product("A = −R_f/R_in", "A", "R_f" to 1, "R_in" to -1, k = -1.0), product("V_out = A·V_in", "V_out", "A" to 1, "V_in" to 1)),
    2,
)

private val nonInverting = FormulaSet(
    "noninverting", "Non-inverting amplifier",
    listOf(
        v("R_f", "Feedback resistor", RESISTANCE), v("R_g", "Resistor to ground", RESISTANCE), v("A", "Gain"),
        v("V_in", "Input voltage", VOLTAGE), v("V_out", "Output voltage", VOLTAGE),
    ),
    listOf(
        relation(
            "A = 1 + R_f/R_g",
            "A" to { x -> 1 + x("R_f") / x("R_g") }, "R_f" to { x -> (x("A") - 1) * x("R_g") }, "R_g" to { x -> x("R_f") / (x("A") - 1) },
        ),
        product("V_out = A·V_in", "V_out", "A" to 1, "V_in" to 1),
    ),
    2,
)

private val difference = FormulaSet(
    "difference", "Difference amplifier",
    listOf(
        v("R₁", "Input resistors", RESISTANCE), v("R₂", "Feedback and ground resistors", RESISTANCE),
        v("V₁", "Inverting input", VOLTAGE), v("V₂", "Non-inverting input", VOLTAGE), v("V_out", "Output voltage", VOLTAGE),
    ),
    listOf(
        relation(
            "V_out = (R₂/R₁)·(V₂ − V₁)",
            "V_out" to { x -> x("R₂") / x("R₁") * (x("V₂") - x("V₁")) }, "V₂" to { x -> x("V_out") * x("R₁") / x("R₂") + x("V₁") },
            "V₁" to { x -> x("V₂") - x("V_out") * x("R₁") / x("R₂") }, "R₂" to { x -> x("V_out") * x("R₁") / (x("V₂") - x("V₁")) },
            "R₁" to { x -> x("R₂") * (x("V₂") - x("V₁")) / x("V_out") },
        ),
    ),
    4,
)

private val instrumentation = FormulaSet(
    "instrumentation", "Instrumentation amplifier",
    listOf(
        v("R", "Each internal resistor", RESISTANCE, default = 24.7e3), v("R_g", "Gain resistor", RESISTANCE), v("A", "Gain"),
        v("V_d", "Difference at the inputs", VOLTAGE), v("V_out", "Output voltage", VOLTAGE),
    ),
    listOf(
        relation(
            "A = 1 + 2R/R_g",
            "A" to { x -> 1 + 2 * x("R") / x("R_g") }, "R" to { x -> (x("A") - 1) * x("R_g") / 2 }, "R_g" to { x -> 2 * x("R") / (x("A") - 1) },
        ),
        product("V_out = A·V_d", "V_out", "A" to 1, "V_d" to 1),
    ),
    1, "Three op-amps with a unity-gain output stage. The default suits an AD620: 1 + 49.4 kΩ/R_g.",
)

private val integrator = FormulaSet(
    "integrator", "Integrator",
    listOf(
        v("R", "Input resistor", RESISTANCE), v("C", "Feedback capacitor", CAPACITANCE), v("V_in", "Steady input", VOLTAGE),
        v("t", "Time", TIME), v("ΔV", "Change at the output", VOLTAGE),
    ),
    listOf(product("ΔV = −V_in·t/(R·C)", "ΔV", "V_in" to 1, "t" to 1, "R" to -1, "C" to -1, k = -1.0)),
    4,
)

private val schmitt = FormulaSet(
    "schmitt", "Schmitt trigger",
    listOf(
        v("R₁", "Resistor to ground", RESISTANCE), v("R₂", "Feedback resistor", RESISTANCE),
        v("V_H", "Output when high", VOLTAGE), v("V_L", "Output when low", VOLTAGE),
        v("V_+", "Upper threshold", VOLTAGE), v("V_−", "Lower threshold", VOLTAGE), v("ΔV", "Hysteresis", VOLTAGE),
    ),
    listOf(
        relation(
            "V_+ = V_H·R₁/(R₁ + R₂)",
            "V_+" to { x -> x("V_H") * x("R₁") / (x("R₁") + x("R₂")) }, "V_H" to { x -> x("V_+") * (x("R₁") + x("R₂")) / x("R₁") },
            "R₂" to { x -> x("R₁") * (x("V_H") / x("V_+") - 1) }, "R₁" to { x -> x("R₂") / (x("V_H") / x("V_+") - 1) },
        ),
        relation(
            "V_− = V_L·R₁/(R₁ + R₂)",
            "V_−" to { x -> x("V_L") * x("R₁") / (x("R₁") + x("R₂")) }, "V_L" to { x -> x("V_−") * (x("R₁") + x("R₂")) / x("R₁") },
            "R₂" to { x -> x("R₁") * (x("V_L") / x("V_−") - 1) }, "R₁" to { x -> x("R₂") / (x("V_L") / x("V_−") - 1) },
        ),
        sum("ΔV = V_+ − V_−", "ΔV", "V_+" to 1, "V_−" to -1),
    ),
    4, "Inverting: the signal goes to the − input, and the + input sits on the divider from the output to ground.",
)

private val bandwidth = FormulaSet(
    "gbw", "Bandwidth and slew rate",
    listOf(
        v("GBW", "Gain–bandwidth product", FREQUENCY, "MHz"), v("A", "Closed-loop gain"), v("f_3dB", "Bandwidth", FREQUENCY),
        v("V_p", "Peak output voltage", VOLTAGE), v("SR", "Slew rate", SLEW_RATE, "V/µs"), v("f_p", "Full-power bandwidth", FREQUENCY),
    ),
    listOf(
        product("f_3dB = GBW/A", "f_3dB", "GBW" to 1, "A" to -1),
        product("SR = 2π·f_p·V_p", "SR", "f_p" to 1, "V_p" to 1, k = 2 * PI),
    ),
    2,
)

private val astable = FormulaSet(
    "astable", "555 astable",
    listOf(
        v("R₁", "R₁, supply to pin 7", RESISTANCE), v("R₂", "R₂, pin 7 to pin 6", RESISTANCE), v("C", "Timing capacitor", CAPACITANCE),
        v("f", "Frequency", FREQUENCY), v("T", "Period", TIME), v("t_H", "Time high", TIME), v("t_L", "Time low", TIME), v("D", "Duty cycle", RATIO, "%"),
    ),
    listOf(
        relation(
            "t_H = ln 2·(R₁ + R₂)·C",
            "t_H" to { x -> ln(2.0) * (x("R₁") + x("R₂")) * x("C") }, "R₁" to { x -> x("t_H") / (ln(2.0) * x("C")) - x("R₂") },
            "R₂" to { x -> x("t_H") / (ln(2.0) * x("C")) - x("R₁") }, "C" to { x -> x("t_H") / (ln(2.0) * (x("R₁") + x("R₂"))) },
        ),
        product("t_L = ln 2·R₂·C", "t_L", "R₂" to 1, "C" to 1, k = ln(2.0)),
        sum("T = t_H + t_L", "T", "t_H" to 1, "t_L" to 1),
        product("f = 1/T", "f", "T" to -1),
        product("D = t_H/T", "D", "t_H" to 1, "T" to -1),
        relation(
            "T = ln 2·(R₁ + 2R₂)·C",
            "T" to { x -> ln(2.0) * (x("R₁") + 2 * x("R₂")) * x("C") }, "R₁" to { x -> x("T") / (ln(2.0) * x("C")) - 2 * x("R₂") },
            "R₂" to { x -> (x("T") / (ln(2.0) * x("C")) - x("R₁")) / 2 }, "C" to { x -> x("T") / (ln(2.0) * (x("R₁") + 2 * x("R₂"))) },
        ),
    ),
    3, "The duty cycle is always above 50 % without a diode across R₂.",
)

private val monostable = FormulaSet(
    "monostable", "555 monostable",
    listOf(v("R", "Timing resistor", RESISTANCE), v("C", "Timing capacitor", CAPACITANCE), v("t", "Pulse length", TIME)),
    listOf(product("t = ln 3·R·C", "t", "R" to 1, "C" to 1, k = ln(3.0))),
    2, "ln 3 is the 1.1 of the data sheet.",
)

val opAmps = FormulaGroup(
    "opamp", "Op-amps & 555",
    listOf(inverting, nonInverting, difference, instrumentation, integrator, schmitt, bandwidth, astable, monostable),
)
