package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Relation
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tan

private fun square(x: Double) = x * x

/** Gain and phase of a first-order low-pass and high-pass at f, shared by the RC and RL filters. */
private val firstOrder: List<Relation> = listOf(
    relation(
        "G_LP = −10·log(1 + (f/f_c)²)",
        "G_LP" to { x -> -10 * log10(1 + square(x("f") / x("f_c"))) }, "f" to { x -> x("f_c") * sqrt(10.0.pow(-x("G_LP") / 10) - 1) },
        "f_c" to { x -> x("f") / sqrt(10.0.pow(-x("G_LP") / 10) - 1) },
    ),
    relation(
        "G_HP = −10·log(1 + (f_c/f)²)",
        "G_HP" to { x -> -10 * log10(1 + square(x("f_c") / x("f"))) }, "f" to { x -> x("f_c") / sqrt(10.0.pow(-x("G_HP") / 10) - 1) },
        "f_c" to { x -> x("f") * sqrt(10.0.pow(-x("G_HP") / 10) - 1) },
    ),
    relation(
        "φ_LP = −atan(f/f_c)",
        "φ_LP" to { x -> -atan(x("f") / x("f_c")) }, "f" to { x -> x("f_c") * tan(-x("φ_LP")) }, "f_c" to { x -> x("f") / tan(-x("φ_LP")) },
    ),
)

private val response = listOf(
    v("f_c", "Cut-off frequency, −3 dB", FREQUENCY), v("f", "Signal frequency", FREQUENCY), v("G_LP", "Low-pass gain at f", DECIBEL),
    v("G_HP", "High-pass gain at f", DECIBEL), v("φ_LP", "Low-pass phase at f", ANGLE, "°"),
)

private val rcFilter = FormulaSet(
    "rcfilter", "RC filter",
    listOf(v("R", "Resistance", RESISTANCE), v("C", "Capacitance", CAPACITANCE)) + response,
    listOf(product("f_c = 1/(2π·R·C)", "f_c", "R" to -1, "C" to -1, k = 1 / (2 * PI))) + firstOrder,
    2, "Low-pass with the output across C, high-pass with it across R.",
)

private val rlFilter = FormulaSet(
    "rlfilter", "RL filter",
    listOf(v("R", "Resistance", RESISTANCE), v("L", "Inductance", INDUCTANCE)) + response,
    listOf(product("f_c = R/(2π·L)", "f_c", "R" to 1, "L" to -1, k = 1 / (2 * PI))) + firstOrder,
    2, "Low-pass with the output across R, high-pass with it across L.",
)

private val lcFilter = FormulaSet(
    "lcfilter", "LC low-pass",
    listOf(
        v("L", "Series inductor", INDUCTANCE), v("C", "Capacitor to ground", CAPACITANCE), v("f₀", "Natural frequency", FREQUENCY),
        v("Z₀", "Characteristic impedance", RESISTANCE), v("R", "Load", RESISTANCE), v("Q", "Quality factor"),
    ),
    listOf(
        product("f₀ = 1/(2π√(L·C))", "f₀", "L" to -0.5, "C" to -0.5, k = 1 / (2 * PI)),
        product("Z₀ = √(L/C)", "Z₀", "L" to 0.5, "C" to -0.5),
        product("Q = R/Z₀", "Q", "R" to 1, "Z₀" to -1),
        product("L = Z₀/(2πf₀)", "L", "Z₀" to 1, "f₀" to -1, k = 1 / (2 * PI)),
        product("C = 1/(2πf₀·Z₀)", "C", "f₀" to -1, "Z₀" to -1, k = 1 / (2 * PI)),
    ),
    2, "Q = 0.707 gives the flattest (Butterworth) response; more makes a peak. The slope is −40 dB per decade.",
)

private val bandPass = FormulaSet(
    "bandpass", "Band-pass and Q",
    listOf(
        v("f₀", "Centre frequency", FREQUENCY), v("Q", "Quality factor"), v("B", "Bandwidth", FREQUENCY),
        v("f₁", "Lower −3 dB frequency", FREQUENCY), v("f₂", "Upper −3 dB frequency", FREQUENCY),
    ),
    listOf(
        product("B = f₀/Q", "B", "f₀" to 1, "Q" to -1),
        sum("B = f₂ − f₁", "B", "f₂" to 1, "f₁" to -1),
        product("f₀ = √(f₁·f₂)", "f₀", "f₁" to 0.5, "f₂" to 0.5),
        relation("f₁ = √(f₀² + B²/4) − B/2", setOf("f₀", "B"), "f₁" to { x -> sqrt(square(x("f₀")) + square(x("B")) / 4) - x("B") / 2 }),
    ),
    2,
)

private val sallenKey = FormulaSet(
    "sallenkey", "Sallen–Key low-pass",
    listOf(
        v("R₁", "First resistor", RESISTANCE), v("R₂", "Second resistor", RESISTANCE),
        v("C₁", "Capacitor to the output", CAPACITANCE), v("C₂", "Capacitor to ground", CAPACITANCE),
        v("f₀", "Cut-off frequency", FREQUENCY), v("Q", "Quality factor"),
    ),
    listOf(
        product("f₀ = 1/(2π√(R₁·R₂·C₁·C₂))", "f₀", "R₁" to -0.5, "R₂" to -0.5, "C₁" to -0.5, "C₂" to -0.5, k = 1 / (2 * PI)),
        relation(
            "Q = √(R₁·R₂·C₁·C₂)/(C₂·(R₁ + R₂))", setOf("R₁", "R₂", "C₂"),
            "Q" to { x -> sqrt(x("R₁") * x("R₂") * x("C₁") / x("C₂")) / (x("R₁") + x("R₂")) },
            "C₁" to { x -> square(x("Q") * (x("R₁") + x("R₂"))) * x("C₂") / (x("R₁") * x("R₂")) },
        ),
    ),
    4, "Unity gain. Q = 0.707 for a Butterworth response: with equal resistors that is C₁ = 2·C₂.",
)

private val twinT = FormulaSet(
    "twint", "Twin-T notch",
    listOf(v("R", "Resistors R, R and R/2", RESISTANCE), v("C", "Capacitors C, C and 2C", CAPACITANCE), v("f₀", "Notch frequency", FREQUENCY)),
    listOf(product("f₀ = 1/(2π·R·C)", "f₀", "R" to -1, "C" to -1, k = 1 / (2 * PI))),
    2,
)

private val butterworth = FormulaSet(
    "butterworth", "Butterworth order",
    listOf(
        v("f_c", "Cut-off frequency, −3 dB", FREQUENCY), v("f", "Stop-band frequency", FREQUENCY),
        v("n", "Order"), v("A", "Attenuation at f", DECIBEL),
    ),
    listOf(
        relation(
            "A = 10·log(1 + (f/f_c)^(2n))",
            "A" to { x -> 10 * log10(1 + (x("f") / x("f_c")).pow(2 * x("n"))) },
            "n" to { x -> log10(10.0.pow(x("A") / 10) - 1) / (2 * log10(x("f") / x("f_c"))) },
            "f" to { x -> x("f_c") * (10.0.pow(x("A") / 10) - 1).pow(1 / (2 * x("n"))) },
            "f_c" to { x -> x("f") / (10.0.pow(x("A") / 10) - 1).pow(1 / (2 * x("n"))) },
        ),
    ),
    3, "Low-pass. Round the order up to a whole number.",
)

val filters = FormulaGroup("filters", "Filters", listOf(rcFilter, rlFilter, lcFilter, bandPass, sallenKey, twinT, butterworth))
