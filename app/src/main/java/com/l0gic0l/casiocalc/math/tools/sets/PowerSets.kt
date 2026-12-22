package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.Relation
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.tan

private val ROOT3 = sqrt(3.0)

/** P, Q, S, the power factor and its angle hang together the same way for one phase and three. */
private val powerTriangle = listOf(
    v("S", "Apparent power", APPARENT_POWER), v("P", "Real power", POWER), v("Q", "Reactive power", REACTIVE_POWER),
    v("pf", "Power factor"), v("φ", "Phase angle", ANGLE, "°"),
)

private val powerTriangleRelations: List<Relation> = listOf(
    product("P = S·pf", "P", "S" to 1, "pf" to 1),
    relation(
        "S² = P² + Q²",
        "S" to { x -> sqrt(x("P") * x("P") + x("Q") * x("Q")) }, "Q" to { x -> sqrt(x("S") * x("S") - x("P") * x("P")) },
        "P" to { x -> sqrt(x("S") * x("S") - x("Q") * x("Q")) },
    ),
    relation("pf = cos φ", "pf" to { x -> cos(x("φ")) }, "φ" to { x -> acos(x("pf")) }),
    relation("Q = P·tan φ", "Q" to { x -> x("P") * tan(x("φ")) }, "P" to { x -> x("Q") / tan(x("φ")) }, "φ" to { x -> atan(x("Q") / x("P")) }),
)

private val singlePhase = FormulaSet(
    "singlephase", "Single-phase power",
    listOf(v("V", "Voltage, RMS", VOLTAGE), v("I", "Current, RMS", CURRENT)) + powerTriangle,
    listOf(product("S = V·I", "S", "V" to 1, "I" to 1)) + powerTriangleRelations,
    3,
)

private val threePhase = FormulaSet(
    "threephase", "Three-phase power",
    listOf(
        v("V_L", "Line voltage", VOLTAGE), v("I_L", "Line current", CURRENT), v("V_ph", "Phase voltage, to neutral", VOLTAGE),
    ) + powerTriangle,
    listOf(product("S = √3·V_L·I_L", "S", "V_L" to 1, "I_L" to 1, k = ROOT3), product("V_ph = V_L/√3", "V_ph", "V_L" to 1, k = 1 / ROOT3)) +
        powerTriangleRelations,
    3, "A balanced load.",
)

private val correction = FormulaSet(
    "pfcorrection", "Power-factor correction",
    listOf(
        v("P", "Real power", POWER, "kW"), v("pf₁", "Power factor now"), v("pf₂", "Power factor wanted", default = 0.95),
        v("Q_c", "Capacitor rating", REACTIVE_POWER), v("V", "Voltage across the capacitor", VOLTAGE), v("f", "Frequency", FREQUENCY, default = 60.0),
        v("C", "Capacitance", CAPACITANCE),
    ),
    listOf(
        relation(
            "Q_c = P·(tan φ₁ − tan φ₂)",
            "Q_c" to { x -> x("P") * (tan(acos(x("pf₁"))) - tan(acos(x("pf₂")))) },
            "P" to { x -> x("Q_c") / (tan(acos(x("pf₁"))) - tan(acos(x("pf₂")))) },
            "pf₁" to { x -> cos(atan(x("Q_c") / x("P") + tan(acos(x("pf₂"))))) },
            "pf₂" to { x -> cos(atan(tan(acos(x("pf₁"))) - x("Q_c") / x("P"))) },
        ),
        product("C = Q_c/(2πf·V²)", "C", "Q_c" to 1, "f" to -1, "V" to -2, k = 1 / (2 * PI)),
    ),
    2, "One capacitor. For three in delta, use the line voltage and share C between them.",
)

private val rms = FormulaSet(
    "rms", "Peak and RMS of a sine",
    listOf(
        v("V_rms", "RMS", VOLTAGE), v("V_p", "Peak", VOLTAGE), v("V_pp", "Peak to peak", VOLTAGE), v("V_avg", "Average, rectified", VOLTAGE),
    ),
    listOf(
        product("V_p = √2·V_rms", "V_p", "V_rms" to 1, k = sqrt(2.0)),
        product("V_pp = 2·V_p", "V_pp", "V_p" to 1, k = 2.0),
        product("V_avg = 2·V_p/π", "V_avg", "V_p" to 1, k = 2 / PI),
    ),
    1,
)

private val seriesImpedance = FormulaSet(
    "impedance", "Impedance, series RLC",
    listOf(
        v("f", "Frequency", FREQUENCY), v("R", "Resistance", RESISTANCE), v("L", "Inductance", INDUCTANCE), v("C", "Capacitance", CAPACITANCE),
        v("X_L", "Inductive reactance", RESISTANCE), v("X_C", "Capacitive reactance", RESISTANCE), v("X", "Net reactance", RESISTANCE),
        v("Z", "Impedance", RESISTANCE), v("φ", "Phase angle", ANGLE, "°"),
    ),
    listOf(
        product("X_L = 2πf·L", "X_L", "f" to 1, "L" to 1, k = 2 * PI),
        product("X_C = 1/(2πf·C)", "X_C", "f" to -1, "C" to -1, k = 1 / (2 * PI)),
        sum("X = X_L − X_C", "X", "X_L" to 1, "X_C" to -1),
        relation(
            "Z = √(R² + X²)",
            "Z" to { x -> sqrt(x("R") * x("R") + x("X") * x("X")) }, "R" to { x -> sqrt(x("Z") * x("Z") - x("X") * x("X")) },
            "X" to { x -> sqrt(x("Z") * x("Z") - x("R") * x("R")) },
        ),
        relation("φ = atan(X/R)", "φ" to { x -> atan(x("X") / x("R")) }, "X" to { x -> x("R") * tan(x("φ")) }, "R" to { x -> x("X") / tan(x("φ")) }),
    ),
    4, "A positive angle is inductive: the current lags. Enter 0 for a part that is not there.",
)

private val neutral = FormulaSet(
    "neutral", "Neutral current",
    listOf(v("I_A", "Phase A", CURRENT), v("I_B", "Phase B", CURRENT), v("I_C", "Phase C", CURRENT), v("I_N", "Neutral", CURRENT)),
    listOf(
        relation(
            "I_N = √(I_A² + I_B² + I_C² − I_A·I_B − I_B·I_C − I_C·I_A)", setOf("I_A", "I_B", "I_C"),
            "I_N" to { x ->
                val (a, b, c) = Triple(x("I_A"), x("I_B"), x("I_C"))
                sqrt(maxOf(0.0, a * a + b * b + c * c - a * b - b * c - c * a))
            },
        ),
    ),
    3, "The same power factor in every phase, and no harmonics.",
)

private val perUnit = FormulaSet(
    "perunit", "Per-unit bases",
    listOf(
        v("S_b", "Base power", APPARENT_POWER, "MVA"), v("V_b", "Base voltage, line", VOLTAGE, "kV"), v("I_b", "Base current", CURRENT),
        v("Z_b", "Base impedance", RESISTANCE), v("Z", "Impedance", RESISTANCE), v("z", "Impedance, per unit"),
    ),
    listOf(
        product("I_b = S_b/(√3·V_b)", "I_b", "S_b" to 1, "V_b" to -1, k = 1 / ROOT3),
        product("Z_b = V_b²/S_b", "Z_b", "V_b" to 2, "S_b" to -1),
        product("z = Z/Z_b", "z", "Z" to 1, "Z_b" to -1),
    ),
    2, "Three-phase.",
)

val acPower = FormulaGroup(
    "acpower", "AC power", listOf(singlePhase, threePhase, correction, rms, seriesImpedance, neutral, perUnit),
)

private val transformer = FormulaSet(
    "transformer", "Transformer",
    listOf(
        v("N_p", "Primary turns"), v("N_s", "Secondary turns"), v("a", "Turns ratio"), v("V_p", "Primary voltage", VOLTAGE),
        v("V_s", "Secondary voltage", VOLTAGE), v("I_p", "Primary current", CURRENT), v("I_s", "Secondary current", CURRENT),
        v("Z_s", "Load on the secondary", RESISTANCE), v("Z_p", "Load seen by the primary", RESISTANCE),
    ),
    listOf(
        product("a = N_p/N_s", "a", "N_p" to 1, "N_s" to -1),
        product("a = V_p/V_s", "a", "V_p" to 1, "V_s" to -1),
        product("a = I_s/I_p", "a", "I_s" to 1, "I_p" to -1),
        product("Z_p = a²·Z_s", "Z_p", "a" to 2, "Z_s" to 1),
        product("I_s = V_s/Z_s", "I_s", "V_s" to 1, "Z_s" to -1),
    ),
    2, "Ideal: no losses.",
)

private val transformerSize = FormulaSet(
    "transformersize", "Transformer full-load current",
    listOf(
        v("S", "Rating", APPARENT_POWER, "kVA"), v("k", "Phases", default = ROOT3, presets = listOf(Preset("Single phase", 1.0), Preset("Three phase", ROOT3))),
        v("V_p", "Primary voltage", VOLTAGE), v("I_p", "Primary current", CURRENT), v("V_s", "Secondary voltage", VOLTAGE), v("I_s", "Secondary current", CURRENT),
    ),
    listOf(
        product("I_p = S/(k·V_p)", "I_p", "S" to 1, "k" to -1, "V_p" to -1),
        product("I_s = S/(k·V_s)", "I_s", "S" to 1, "k" to -1, "V_s" to -1),
    ),
    2, "k is √3 for three phases and 1 for one.",
)

private val induction = FormulaSet(
    "induction", "Synchronous speed and slip",
    listOf(
        v("f", "Supply frequency", FREQUENCY, default = 60.0), v("p", "Poles", presets = listOf(2, 4, 6, 8).map { Preset("$it", it.toDouble()) }),
        v("n_s", "Synchronous speed", ANGULAR_SPEED, "rpm"), v("n", "Shaft speed", ANGULAR_SPEED, "rpm"), v("s", "Slip", RATIO, "%"),
        v("f_r", "Rotor frequency", FREQUENCY),
    ),
    listOf(
        product("n_s = 120·f/p", "n_s", "f" to 1, "p" to -1, k = 4 * PI),
        relation(
            "s = (n_s − n)/n_s",
            "s" to { x -> (x("n_s") - x("n")) / x("n_s") }, "n" to { x -> x("n_s") * (1 - x("s")) }, "n_s" to { x -> x("n") / (1 - x("s")) },
        ),
        product("f_r = s·f", "f_r", "s" to 1, "f" to 1),
    ),
    1, "120·f/p gives rpm.",
)

private val motorCurrent = FormulaSet(
    "motorcurrent", "Motor current",
    listOf(
        v("P", "Shaft power", POWER, "hp"), v("V", "Voltage, line to line", VOLTAGE), v("η", "Efficiency", RATIO, "%", default = 0.9),
        v("pf", "Power factor", default = 0.85), v("k", "Phases", default = ROOT3, presets = listOf(Preset("DC or one phase", 1.0), Preset("Three phase", ROOT3))),
        v("I", "Current", CURRENT), v("P_in", "Input power", POWER, "kW"),
    ),
    listOf(
        product("P_in = P/η", "P_in", "P" to 1, "η" to -1),
        product("I = P_in/(k·V·pf)", "I", "P_in" to 1, "k" to -1, "V" to -1, "pf" to -1),
    ),
    2, "k is √3 for three phases. For protection use the nameplate and the code tables, not this estimate.",
)

private val shaft = FormulaSet(
    "shaft", "Power, torque and speed",
    listOf(v("P", "Power", POWER, "kW"), v("T", "Torque", TORQUE), v("n", "Speed", ANGULAR_SPEED, "rpm")),
    listOf(product("P = T·ω", "P", "T" to 1, "n" to 1)),
    2, "ω is the speed in rad/s: 2π·rpm/60.",
)

private val gears = FormulaSet(
    "gears", "Gears, belts and pulleys",
    listOf(
        v("N₁", "Driving teeth or diameter"), v("N₂", "Driven teeth or diameter"), v("i", "Ratio"), v("n₁", "Input speed", ANGULAR_SPEED, "rpm"),
        v("n₂", "Output speed", ANGULAR_SPEED, "rpm"), v("T₁", "Input torque", TORQUE), v("η", "Efficiency", RATIO, "%", default = 1.0), v("T₂", "Output torque", TORQUE),
    ),
    listOf(
        product("i = N₂/N₁", "i", "N₂" to 1, "N₁" to -1),
        product("n₂ = n₁/i", "n₂", "n₁" to 1, "i" to -1),
        product("T₂ = T₁·i·η", "T₂", "T₁" to 1, "i" to 1, "η" to 1),
    ),
    3,
)

val motors = FormulaGroup("motors", "Motors & transformers", listOf(transformer, transformerSize, induction, motorCurrent, shaft, gears))
