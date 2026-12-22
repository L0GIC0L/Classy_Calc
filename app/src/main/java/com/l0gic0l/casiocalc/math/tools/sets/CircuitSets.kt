package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.reciprocals
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln

private val divider = FormulaSet(
    "divider", "Voltage divider",
    listOf(
        v("V_in", "Input voltage", VOLTAGE), v("R₁", "Upper resistor", RESISTANCE), v("R₂", "Lower resistor", RESISTANCE),
        v("V_out", "Output voltage", VOLTAGE), v("I", "Current", CURRENT), v("P", "Power, both resistors", POWER),
    ),
    listOf(
        relation(
            "V_out = V_in·R₂/(R₁ + R₂)",
            "V_out" to { x -> x("V_in") * x("R₂") / (x("R₁") + x("R₂")) },
            "V_in" to { x -> x("V_out") * (x("R₁") + x("R₂")) / x("R₂") },
            "R₁" to { x -> x("R₂") * (x("V_in") / x("V_out") - 1) },
            "R₂" to { x -> x("R₁") * x("V_out") / (x("V_in") - x("V_out")) },
        ),
        relation(
            "I = V_in/(R₁ + R₂)",
            "I" to { x -> x("V_in") / (x("R₁") + x("R₂")) }, "V_in" to { x -> x("I") * (x("R₁") + x("R₂")) },
            "R₁" to { x -> x("V_in") / x("I") - x("R₂") }, "R₂" to { x -> x("V_in") / x("I") - x("R₁") },
        ),
        product("P = V_in·I", "P", "V_in" to 1, "I" to 1),
    ),
    3, "Nothing connected to the output. For a load, use the loaded divider.",
)

private val loadedDivider = FormulaSet(
    "loadeddivider", "Loaded divider",
    listOf(
        v("V_in", "Input voltage", VOLTAGE), v("R₁", "Upper resistor", RESISTANCE), v("R₂", "Lower resistor", RESISTANCE),
        v("R_L", "Load", RESISTANCE), v("R_p", "R₂ and load in parallel", RESISTANCE), v("V_out", "Output voltage", VOLTAGE),
        v("I_L", "Load current", CURRENT),
    ),
    listOf(
        reciprocals("1/R_p = 1/R₂ + 1/R_L", "R_p", "R₂", "R_L"),
        relation(
            "V_out = V_in·R_p/(R₁ + R_p)",
            "V_out" to { x -> x("V_in") * x("R_p") / (x("R₁") + x("R_p")) },
            "V_in" to { x -> x("V_out") * (x("R₁") + x("R_p")) / x("R_p") },
            "R₁" to { x -> x("R_p") * (x("V_in") / x("V_out") - 1) },
            "R_p" to { x -> x("R₁") * x("V_out") / (x("V_in") - x("V_out")) },
        ),
        product("I_L = V_out/R_L", "I_L", "V_out" to 1, "R_L" to -1),
    ),
    4,
)

private val currentDivider = FormulaSet(
    "currentdivider", "Current divider",
    listOf(
        v("I", "Total current", CURRENT), v("R₁", "First resistor", RESISTANCE), v("R₂", "Second resistor", RESISTANCE),
        v("I₁", "Current in R₁", CURRENT), v("I₂", "Current in R₂", CURRENT),
    ),
    listOf(
        relation(
            "I₁ = I·R₂/(R₁ + R₂)",
            "I₁" to { x -> x("I") * x("R₂") / (x("R₁") + x("R₂")) }, "I" to { x -> x("I₁") * (x("R₁") + x("R₂")) / x("R₂") },
            "R₁" to { x -> x("R₂") * (x("I") / x("I₁") - 1) }, "R₂" to { x -> x("R₁") * x("I₁") / (x("I") - x("I₁")) },
        ),
        sum("I = I₁ + I₂", "I", "I₁" to 1, "I₂" to 1),
        relation(
            "I₁·R₁ = I₂·R₂",
            "I₁" to { x -> x("I₂") * x("R₂") / x("R₁") }, "I₂" to { x -> x("I₁") * x("R₁") / x("R₂") },
            "R₁" to { x -> x("I₂") * x("R₂") / x("I₁") }, "R₂" to { x -> x("I₁") * x("R₁") / x("I₂") },
        ),
    ),
    3,
)

private val led = FormulaSet(
    "led", "LED resistor",
    listOf(
        v("V_s", "Supply voltage", VOLTAGE),
        v(
            "V_f", "Forward voltage of one LED", VOLTAGE,
            presets = listOf(Preset("Infrared", 1.2), Preset("Red", 1.8), Preset("Yellow", 2.1), Preset("Green", 2.2), Preset("Blue", 3.2), Preset("White", 3.2)),
        ),
        v("n", "LEDs in series", default = 1.0),
        v("I", "LED current", CURRENT, "mA", default = 0.02),
        v("R", "Resistor", RESISTANCE), v("P", "Power in the resistor", POWER),
    ),
    listOf(
        relation(
            "R = (V_s − n·V_f)/I",
            "R" to { x -> (x("V_s") - x("n") * x("V_f")) / x("I") }, "V_s" to { x -> x("R") * x("I") + x("n") * x("V_f") },
            "V_f" to { x -> (x("V_s") - x("R") * x("I")) / x("n") }, "n" to { x -> (x("V_s") - x("R") * x("I")) / x("V_f") },
            "I" to { x -> (x("V_s") - x("n") * x("V_f")) / x("R") },
        ),
        product("P = I²·R", "P", "I" to 2, "R" to 1),
    ),
    2, "Take the next standard resistor up; Resistor codes finds it.",
)

private val rc = FormulaSet(
    "rc", "RC charging",
    listOf(
        v("R", "Resistance", RESISTANCE), v("C", "Capacitance", CAPACITANCE), v("τ", "Time constant", TIME),
        v("V_s", "Supply, or starting voltage", VOLTAGE), v("t", "Time", TIME),
        v("V_c", "Voltage while charging", VOLTAGE), v("V_d", "Voltage while discharging", VOLTAGE),
    ),
    listOf(
        product("τ = R·C", "τ", "R" to 1, "C" to 1),
        relation(
            "V_c = V_s·(1 − e^(−t/τ))",
            "V_c" to { x -> x("V_s") * -Math.expm1(-x("t") / x("τ")) }, "V_s" to { x -> x("V_c") / -Math.expm1(-x("t") / x("τ")) },
            "t" to { x -> -x("τ") * Math.log1p(-x("V_c") / x("V_s")) }, "τ" to { x -> -x("t") / Math.log1p(-x("V_c") / x("V_s")) },
        ),
        relation(
            "V_d = V_s·e^(−t/τ)",
            "V_d" to { x -> x("V_s") * exp(-x("t") / x("τ")) }, "V_s" to { x -> x("V_d") * exp(x("t") / x("τ")) },
            "t" to { x -> x("τ") * ln(x("V_s") / x("V_d")) }, "τ" to { x -> x("t") / ln(x("V_s") / x("V_d")) },
        ),
    ),
    4, "One time constant reaches 63 %, five reach 99 %.",
)

private val rl = FormulaSet(
    "rl", "RL current rise",
    listOf(
        v("L", "Inductance", INDUCTANCE), v("R", "Resistance", RESISTANCE), v("τ", "Time constant", TIME),
        v("V", "Supply voltage", VOLTAGE), v("I", "Final current", CURRENT), v("t", "Time", TIME), v("i", "Current at time t", CURRENT),
    ),
    listOf(
        product("τ = L/R", "τ", "L" to 1, "R" to -1),
        product("I = V/R", "I", "V" to 1, "R" to -1),
        relation(
            "i = I·(1 − e^(−t/τ))",
            "i" to { x -> x("I") * -Math.expm1(-x("t") / x("τ")) }, "I" to { x -> x("i") / -Math.expm1(-x("t") / x("τ")) },
            "t" to { x -> -x("τ") * Math.log1p(-x("i") / x("I")) }, "τ" to { x -> -x("t") / Math.log1p(-x("i") / x("I")) },
        ),
    ),
    4,
)

private val reactance = FormulaSet(
    "reactance", "Reactance",
    listOf(
        v("f", "Frequency", FREQUENCY), v("C", "Capacitance", CAPACITANCE), v("X_C", "Capacitive reactance", RESISTANCE),
        v("L", "Inductance", INDUCTANCE), v("X_L", "Inductive reactance", RESISTANCE),
    ),
    listOf(
        product("X_C = 1/(2πf·C)", "X_C", "f" to -1, "C" to -1, k = 1 / (2 * PI)),
        product("X_L = 2πf·L", "X_L", "f" to 1, "L" to 1, k = 2 * PI),
    ),
    2,
)

private val resonance = FormulaSet(
    "resonance", "LC resonance",
    listOf(
        v("L", "Inductance", INDUCTANCE), v("C", "Capacitance", CAPACITANCE), v("f₀", "Resonant frequency", FREQUENCY),
        v("Z₀", "Characteristic impedance", RESISTANCE), v("R", "Series resistance", RESISTANCE),
        v("Q", "Quality factor"), v("B", "Bandwidth, −3 dB", FREQUENCY),
    ),
    listOf(
        product("f₀ = 1/(2π√(L·C))", "f₀", "L" to -0.5, "C" to -0.5, k = 1 / (2 * PI)),
        product("Z₀ = √(L/C)", "Z₀", "L" to 0.5, "C" to -0.5),
        product("Q = Z₀/R", "Q", "Z₀" to 1, "R" to -1),
        product("B = f₀/Q", "B", "f₀" to 1, "Q" to -1),
    ),
    2, "Q is for a series circuit, where R is the coil's own resistance.",
)

private val capacitor = FormulaSet(
    "capacitor", "Capacitor charge and energy",
    listOf(
        v("C", "Capacitance", CAPACITANCE), v("V", "Voltage", VOLTAGE), v("Q", "Charge", CHARGE), v("E", "Stored energy", ENERGY),
        v("I", "Constant current", CURRENT), v("t", "Time to charge", TIME),
    ),
    listOf(
        product("Q = C·V", "Q", "C" to 1, "V" to 1),
        product("E = ½·C·V²", "E", "C" to 1, "V" to 2, k = 0.5),
        product("Q = I·t", "Q", "I" to 1, "t" to 1),
    ),
    2,
)

private val inductor = FormulaSet(
    "inductor", "Inductor voltage and energy",
    listOf(
        v("L", "Inductance", INDUCTANCE), v("I", "Current", CURRENT), v("E", "Stored energy", ENERGY),
        v("ΔI", "Change in current", CURRENT), v("Δt", "Over a time of", TIME), v("V", "Voltage across it", VOLTAGE),
    ),
    listOf(
        product("E = ½·L·I²", "E", "L" to 1, "I" to 2, k = 0.5),
        product("V = L·ΔI/Δt", "V", "L" to 1, "ΔI" to 1, "Δt" to -1),
    ),
    2,
)

private val battery = FormulaSet(
    "battery", "Battery life",
    listOf(
        v(
            "Q", "Capacity", CHARGE, "mAh",
            presets = listOf(Preset("CR2032", 0.225 * 3600), Preset("AAA", 1.2 * 3600), Preset("AA", 2.5 * 3600), Preset("18650", 3.0 * 3600), Preset("9 V", 0.5 * 3600)),
        ),
        v("η", "Usable part", RATIO, "%", default = 0.8), v("I", "Average current", CURRENT, "mA"), v("t", "Run time", TIME),
        v("V", "Battery voltage", VOLTAGE), v("E", "Energy", ENERGY, "Wh"),
    ),
    listOf(
        product("t = η·Q/I", "t", "η" to 1, "Q" to 1, "I" to -1),
        product("E = V·Q", "E", "V" to 1, "Q" to 1),
    ),
    2, "The usable part allows for the cut-off voltage, age and temperature.",
)

private val bridge = FormulaSet(
    "bridge", "Wheatstone bridge",
    listOf(
        v("V_s", "Supply", VOLTAGE), v("R₁", "R₁, top left", RESISTANCE), v("R₂", "R₂, bottom left", RESISTANCE),
        v("R₃", "R₃, top right", RESISTANCE), v("R_x", "Rₓ, bottom right", RESISTANCE),
        v("V_g", "Bridge voltage, right minus left", VOLTAGE), v("R_b", "Rₓ that balances it", RESISTANCE),
    ),
    listOf(
        relation(
            "V_g = V_s·(R_x/(R₃ + R_x) − R₂/(R₁ + R₂))", setOf("R₁", "R₂", "R₃"),
            "V_g" to { x -> x("V_s") * (x("R_x") / (x("R₃") + x("R_x")) - x("R₂") / (x("R₁") + x("R₂"))) },
            "V_s" to { x -> x("V_g") / (x("R_x") / (x("R₃") + x("R_x")) - x("R₂") / (x("R₁") + x("R₂"))) },
            "R_x" to { x -> (x("V_g") / x("V_s") + x("R₂") / (x("R₁") + x("R₂"))).let { k -> x("R₃") * k / (1 - k) } },
        ),
        product("R_b = R₃·R₂/R₁", "R_b", "R₃" to 1, "R₂" to 1, "R₁" to -1),
    ),
    5,
)

private val starDelta = run {
    fun star(symbol: String, a: String, b: String, opposite: String) = relation(
        "$symbol = $a·$b/(R_AB + R_BC + R_CA)", setOf(a, b, opposite),
        symbol to { x -> x(a) * x(b) / (x("R_AB") + x("R_BC") + x("R_CA")) },
    )
    fun delta(symbol: String, opposite: String) = relation(
        "$symbol = (R_A·R_B + R_B·R_C + R_C·R_A)/$opposite", setOf("R_A", "R_B", "R_C"),
        symbol to { x -> (x("R_A") * x("R_B") + x("R_B") * x("R_C") + x("R_C") * x("R_A")) / x(opposite) },
    )
    FormulaSet(
        "stardelta", "Star and delta",
        listOf(
            v("R_A", "Star, at A", RESISTANCE), v("R_B", "Star, at B", RESISTANCE), v("R_C", "Star, at C", RESISTANCE),
            v("R_AB", "Delta, A to B", RESISTANCE), v("R_BC", "Delta, B to C", RESISTANCE), v("R_CA", "Delta, C to A", RESISTANCE),
        ),
        listOf(
            star("R_A", "R_AB", "R_CA", "R_BC"), star("R_B", "R_AB", "R_BC", "R_CA"), star("R_C", "R_BC", "R_CA", "R_AB"),
            delta("R_AB", "R_C"), delta("R_BC", "R_A"), delta("R_CA", "R_B"),
        ),
        3, "Enter the three star values or the three delta values.",
    )
}

val circuits = FormulaGroup(
    "circuits", "Circuits",
    listOf(divider, loadedDivider, currentDivider, led, rc, rl, reactance, resonance, capacitor, inductor, battery, bridge, starDelta),
)
