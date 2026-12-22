package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v

/** kT/q, the thermal voltage: 25.7 mV at 25 °C. */
private fun thermalVoltage(kelvin: Double) = BOLTZMANN * kelvin / ELEMENTARY_CHARGE

private val transistorSwitch = FormulaSet(
    "bjtswitch", "Transistor as a switch",
    listOf(
        v("I_C", "Load current", CURRENT, "mA"), v("β", "Least current gain (hFE)"), v("k", "Overdrive", default = 3.0),
        v("I_B", "Base current", CURRENT), v("V_in", "Drive voltage", VOLTAGE), v("V_BE", "Base–emitter voltage", VOLTAGE, default = 0.7),
        v("R_B", "Base resistor", RESISTANCE),
    ),
    listOf(
        product("I_B = k·I_C/β", "I_B", "k" to 1, "I_C" to 1, "β" to -1),
        relation(
            "R_B = (V_in − V_BE)/I_B",
            "R_B" to { x -> (x("V_in") - x("V_BE")) / x("I_B") }, "V_in" to { x -> x("R_B") * x("I_B") + x("V_BE") },
            "V_BE" to { x -> x("V_in") - x("R_B") * x("I_B") }, "I_B" to { x -> (x("V_in") - x("V_BE")) / x("R_B") },
        ),
    ),
    3, "Overdrive is how many times more base current than the gain needs, to keep it saturated.",
)

private val transistor = FormulaSet(
    "bjt", "Transistor currents",
    listOf(
        v("I_B", "Base current", CURRENT), v("I_C", "Collector current", CURRENT), v("I_E", "Emitter current", CURRENT), v("β", "Current gain β"),
        v("α", "Common-base gain α"), v("T", "Temperature", TEMPERATURE, "°C", default = 298.15), v("g_m", "Transconductance", CONDUCTANCE),
        v("r_π", "Base input resistance", RESISTANCE),
    ),
    listOf(
        product("I_C = β·I_B", "I_C", "β" to 1, "I_B" to 1),
        sum("I_E = I_C + I_B", "I_E", "I_C" to 1, "I_B" to 1),
        relation("α = β/(β + 1)", "α" to { x -> x("β") / (x("β") + 1) }, "β" to { x -> x("α") / (1 - x("α")) }),
        product("I_C = α·I_E", "I_C", "α" to 1, "I_E" to 1),
        relation(
            "g_m = I_C/(kT/q)", setOf("T"),
            "g_m" to { x -> x("I_C") / thermalVoltage(x("T")) }, "I_C" to { x -> x("g_m") * thermalVoltage(x("T")) },
        ),
        product("r_π = β/g_m", "r_π", "β" to 1, "g_m" to -1),
    ),
    2,
)

private val diode = FormulaSet(
    "diode", "Diode equation",
    listOf(
        v("I_S", "Saturation current", CURRENT, "nA"), v("n", "Ideality factor", default = 1.0),
        v("T", "Temperature", TEMPERATURE, "°C", default = 298.15), v("V", "Forward voltage", VOLTAGE), v("I", "Current", CURRENT),
    ),
    listOf(
        relation(
            "I = I_S·(e^(qV/(n·kT)) − 1)", setOf("T"),
            "I" to { x -> x("I_S") * Math.expm1(x("V") / (x("n") * thermalVoltage(x("T")))) },
            "V" to { x -> x("n") * thermalVoltage(x("T")) * Math.log1p(x("I") / x("I_S")) },
            "I_S" to { x -> x("I") / Math.expm1(x("V") / (x("n") * thermalVoltage(x("T")))) },
            "n" to { x -> x("V") / (thermalVoltage(x("T")) * Math.log1p(x("I") / x("I_S"))) },
        ),
    ),
    2, "A 1N4148 has about I_S = 2.5 nA and n = 1.75.",
)

private val zener = FormulaSet(
    "zener", "Zener regulator",
    listOf(
        v("V_s", "Lowest supply voltage", VOLTAGE), v("V_Z", "Zener voltage", VOLTAGE), v("I_L", "Load current", CURRENT, "mA"),
        v("I_Z", "Least zener current", CURRENT, "mA", default = 0.005), v("R", "Series resistor", RESISTANCE),
        v("P_R", "Power in the resistor", POWER), v("P_Z", "Zener power with no load", POWER),
    ),
    listOf(
        relation(
            "R = (V_s − V_Z)/(I_L + I_Z)",
            "R" to { x -> (x("V_s") - x("V_Z")) / (x("I_L") + x("I_Z")) }, "V_s" to { x -> x("R") * (x("I_L") + x("I_Z")) + x("V_Z") },
            "V_Z" to { x -> x("V_s") - x("R") * (x("I_L") + x("I_Z")) }, "I_L" to { x -> (x("V_s") - x("V_Z")) / x("R") - x("I_Z") },
            "I_Z" to { x -> (x("V_s") - x("V_Z")) / x("R") - x("I_L") },
        ),
        relation("P_R = (V_s − V_Z)²/R", setOf("V_s", "V_Z", "R"), "P_R" to { x -> (x("V_s") - x("V_Z")).let { it * it } / x("R") }),
        relation("P_Z = V_Z·(V_s − V_Z)/R", setOf("V_s", "V_Z", "R"), "P_Z" to { x -> x("V_Z") * (x("V_s") - x("V_Z")) / x("R") }),
    ),
    3,
)

private val linearRegulator = FormulaSet(
    "regulator", "Linear regulator",
    listOf(
        v("V_in", "Input voltage", VOLTAGE), v("V_out", "Output voltage", VOLTAGE), v("I", "Load current", CURRENT),
        v("I_q", "Quiescent current", CURRENT, "mA", default = 0.0), v("P", "Heat in the regulator", POWER), v("η", "Efficiency", RATIO, "%"),
    ),
    listOf(
        relation(
            "P = (V_in − V_out)·I + V_in·I_q", setOf("I_q"),
            "P" to { x -> (x("V_in") - x("V_out")) * x("I") + x("V_in") * x("I_q") },
            "I" to { x -> (x("P") - x("V_in") * x("I_q")) / (x("V_in") - x("V_out")) },
            "V_in" to { x -> (x("P") + x("V_out") * x("I")) / (x("I") + x("I_q")) },
            "V_out" to { x -> x("V_in") - (x("P") - x("V_in") * x("I_q")) / x("I") },
        ),
        relation(
            "η = V_out·I/(V_in·(I + I_q))", setOf("V_in", "V_out", "I", "I_q"),
            "η" to { x -> x("V_out") * x("I") / (x("V_in") * (x("I") + x("I_q"))) },
        ),
    ),
    3,
)

private val lm317 = FormulaSet(
    "lm317", "LM317 output",
    listOf(
        v("R₁", "R₁, output to adjust", RESISTANCE, default = 240.0), v("R₂", "R₂, adjust to ground", RESISTANCE),
        v("V_ref", "Reference voltage", VOLTAGE, default = 1.25), v("I_adj", "Adjust pin current", CURRENT, "µA", default = 50e-6),
        v("V_out", "Output voltage", VOLTAGE),
    ),
    listOf(
        relation(
            "V_out = V_ref·(1 + R₂/R₁) + I_adj·R₂",
            "V_out" to { x -> x("V_ref") * (1 + x("R₂") / x("R₁")) + x("I_adj") * x("R₂") },
            "R₂" to { x -> (x("V_out") - x("V_ref")) / (x("V_ref") / x("R₁") + x("I_adj")) },
            "R₁" to { x -> x("V_ref") * x("R₂") / (x("V_out") - x("V_ref") - x("I_adj") * x("R₂")) },
            "V_ref" to { x -> (x("V_out") - x("I_adj") * x("R₂")) / (1 + x("R₂") / x("R₁")) },
            "I_adj" to { x -> (x("V_out") - x("V_ref") * (1 + x("R₂") / x("R₁"))) / x("R₂") },
        ),
    ),
    1,
)

private val heatsink = FormulaSet(
    "heatsink", "Heatsink",
    listOf(
        v("P", "Heat", POWER), v("T_a", "Air temperature", TEMPERATURE, "°C", default = 298.15), v("R_jc", "Junction to case", THERMAL_RESISTANCE, "°C/W"),
        v("R_cs", "Case to heatsink", THERMAL_RESISTANCE, "°C/W", default = 0.5), v("R_sa", "Heatsink to air", THERMAL_RESISTANCE, "°C/W"),
        v("T_j", "Junction temperature", TEMPERATURE, "°C"),
    ),
    listOf(
        relation(
            "T_j = T_a + P·(R_jc + R_cs + R_sa)",
            "T_j" to { x -> x("T_a") + x("P") * (x("R_jc") + x("R_cs") + x("R_sa")) }, "T_a" to { x -> x("T_j") - x("P") * (x("R_jc") + x("R_cs") + x("R_sa")) },
            "R_sa" to { x -> (x("T_j") - x("T_a")) / x("P") - x("R_jc") - x("R_cs") }, "R_jc" to { x -> (x("T_j") - x("T_a")) / x("P") - x("R_sa") - x("R_cs") },
            "R_cs" to { x -> (x("T_j") - x("T_a")) / x("P") - x("R_sa") - x("R_jc") }, "P" to { x -> (x("T_j") - x("T_a")) / (x("R_jc") + x("R_cs") + x("R_sa")) },
        ),
    ),
    3, "Enter the highest junction temperature to find the heatsink it needs.",
)

private val mosfet = FormulaSet(
    "mosfet", "MOSFET losses",
    listOf(
        v("I", "Current when on", CURRENT), v("R_DS", "On resistance, hot", RESISTANCE), v("D", "Duty cycle", RATIO, "%", default = 1.0),
        v("P_on", "Conduction loss", POWER), v("V", "Voltage switched", VOLTAGE), v("t_sw", "Rise plus fall time", TIME, "ns"),
        v("f", "Switching frequency", FREQUENCY, "kHz"), v("P_sw", "Switching loss", POWER), v("P", "Total", POWER),
    ),
    listOf(
        product("P_on = I²·R_DS·D", "P_on", "I" to 2, "R_DS" to 1, "D" to 1),
        product("P_sw = ½·V·I·t_sw·f", "P_sw", "V" to 1, "I" to 1, "t_sw" to 1, "f" to 1, k = 0.5),
        sum("P = P_on + P_sw", "P", "P_on" to 1, "P_sw" to 1),
    ),
    2,
)

private val buck = FormulaSet(
    "buck", "Buck converter",
    listOf(
        v("V_in", "Input voltage", VOLTAGE), v("V_out", "Output voltage", VOLTAGE), v("D", "Duty cycle", RATIO, "%"),
        v("f", "Switching frequency", FREQUENCY, "kHz"), v("ΔI", "Ripple current, peak to peak", CURRENT), v("L", "Inductor", INDUCTANCE),
        v("ΔV", "Output ripple", VOLTAGE, "mV"), v("C", "Output capacitor", CAPACITANCE),
    ),
    listOf(
        product("D = V_out/V_in", "D", "V_out" to 1, "V_in" to -1),
        relation(
            "L = V_out·(1 − D)/(f·ΔI)", setOf("V_out", "D"),
            "L" to { x -> x("V_out") * (1 - x("D")) / (x("f") * x("ΔI")) }, "f" to { x -> x("V_out") * (1 - x("D")) / (x("L") * x("ΔI")) },
            "ΔI" to { x -> x("V_out") * (1 - x("D")) / (x("f") * x("L")) },
        ),
        product("C = ΔI/(8·f·ΔV)", "C", "ΔI" to 1, "f" to -1, "ΔV" to -1, k = 0.125),
    ),
    2, "Ideal parts, inductor current never reaching zero. Ripple of 20 to 40 % of the load current is usual.",
)

private val boost = FormulaSet(
    "boost", "Boost converter",
    listOf(
        v("V_in", "Input voltage", VOLTAGE), v("V_out", "Output voltage", VOLTAGE), v("D", "Duty cycle", RATIO, "%"),
        v("I_out", "Load current", CURRENT), v("I_L", "Average inductor current", CURRENT), v("f", "Switching frequency", FREQUENCY, "kHz"),
        v("ΔI", "Ripple current, peak to peak", CURRENT), v("L", "Inductor", INDUCTANCE), v("ΔV", "Output ripple", VOLTAGE, "mV"),
        v("C", "Output capacitor", CAPACITANCE),
    ),
    listOf(
        relation(
            "D = 1 − V_in/V_out",
            "D" to { x -> 1 - x("V_in") / x("V_out") }, "V_out" to { x -> x("V_in") / (1 - x("D")) }, "V_in" to { x -> x("V_out") * (1 - x("D")) },
        ),
        relation(
            "I_L = I_out/(1 − D)", setOf("D"),
            "I_L" to { x -> x("I_out") / (1 - x("D")) }, "I_out" to { x -> x("I_L") * (1 - x("D")) },
        ),
        product("L = V_in·D/(f·ΔI)", "L", "V_in" to 1, "D" to 1, "f" to -1, "ΔI" to -1),
        product("C = I_out·D/(f·ΔV)", "C", "I_out" to 1, "D" to 1, "f" to -1, "ΔV" to -1),
    ),
    2, "Ideal parts, inductor current never reaching zero.",
)

private val rectifier = FormulaSet(
    "rectifier", "Rectifier smoothing",
    listOf(
        v("I", "Load current", CURRENT), v("f_r", "Ripple frequency", FREQUENCY, presets = listOf(Preset("50 Hz bridge", 100.0), Preset("60 Hz bridge", 120.0))),
        v("C", "Smoothing capacitor", CAPACITANCE), v("ΔV", "Ripple, peak to peak", VOLTAGE),
    ),
    listOf(product("C = I/(f_r·ΔV)", "C", "I" to 1, "f_r" to -1, "ΔV" to -1)),
    3, "A little pessimistic: it takes the capacitor to supply the load for the whole cycle.",
)

val semiconductors = FormulaGroup(
    "semis", "Transistors & power",
    listOf(transistorSwitch, transistor, diode, zener, linearRegulator, lm317, heatsink, mosfet, buck, boost, rectifier),
)
