package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/** Diameter in metres of American wire gauge n: 0.005 in at 36, 0.46 in at 4/0 (−3), geometric between. */
internal fun awgDiameter(n: Double): Double = 0.127e-3 * 92.0.pow((36 - n) / 39)
private fun awgOf(diameter: Double): Double = 36 - 39 * ln(diameter / 0.127e-3) / ln(92.0)

private val resistivity = v("ρ", "Resistivity", RESISTIVITY, default = 1.7241e-8, presets = resistivities)

private val gauges = listOf(
    Preset("4/0", -3.0), Preset("2/0", -1.0), Preset("0", 0.0), Preset("6", 6.0), Preset("10", 10.0), Preset("12", 12.0),
    Preset("14", 14.0), Preset("18", 18.0), Preset("22", 22.0), Preset("26", 26.0), Preset("30", 30.0),
)

private val gauge = FormulaSet(
    "awg", "Wire gauge (AWG)",
    listOf(
        v("n", "Gauge number", presets = gauges), v("d", "Diameter", LENGTH, "mm", metricOnly = true),
        v("A", "Cross-section", AREA, "mm²", metricOnly = true), resistivity, v("R′", "Resistance per length", RESISTANCE_PER_LENGTH, "Ω/km", metricOnly = true),
    ),
    listOf(
        relation("d = 0.127 mm·92^((36 − n)/39)", "d" to { x -> awgDiameter(x("n")) }, "n" to { x -> awgOf(x("d")) }),
        product("A = π·d²/4", "A", "d" to 2, k = PI / 4),
        product("R′ = ρ/A", "R′", "ρ" to 1, "A" to -1),
    ),
    1, "Solid wire at 20 °C. 1/0, 2/0, 3/0 and 4/0 are 0, −1, −2 and −3.",
)

private val wire = FormulaSet(
    "wire", "Wire resistance",
    listOf(
        resistivity, v("L", "Length", LENGTH, "m"), v("d", "Diameter", LENGTH, "mm", metricOnly = true), v("A", "Cross-section", AREA, "mm²", metricOnly = true),
        v("R", "Resistance at 20 °C", RESISTANCE), v("α", "Temperature coefficient", EXPANSION, "1/K", default = 0.00393, metricOnly = true),
        v("T", "Temperature", TEMPERATURE, "°C"), v("R_T", "Resistance at T", RESISTANCE),
    ),
    listOf(
        product("A = π·d²/4", "A", "d" to 2, k = PI / 4),
        product("R = ρ·L/A", "R", "ρ" to 1, "L" to 1, "A" to -1),
        relation(
            "R_T = R·(1 + α·(T − 20 °C))",
            "R_T" to { x -> x("R") * (1 + x("α") * (x("T") - 293.15)) }, "R" to { x -> x("R_T") / (1 + x("α") * (x("T") - 293.15)) },
            "T" to { x -> 293.15 + (x("R_T") / x("R") - 1) / x("α") }, "α" to { x -> (x("R_T") / x("R") - 1) / (x("T") - 293.15) },
        ),
    ),
    2, "The temperature coefficient is copper's.",
)

private val drop = FormulaSet(
    "vdrop", "Voltage drop",
    listOf(
        v("V", "Supply voltage", VOLTAGE), v("I", "Current", CURRENT), v("L", "Length, one way", LENGTH, "m"),
        v("A", "Cross-section", AREA, "mm²", metricOnly = true, presets = listOf(14, 12, 10, 8, 6, 4, 2).map { Preset("$it AWG", awgDiameter(it.toDouble()).pow(2) * PI / 4) }),
        resistivity, v("k", "Wiring factor", default = 2.0, presets = listOf(Preset("DC or one phase", 2.0), Preset("Three phase", sqrt(3.0)))),
        v("ΔV", "Voltage drop", VOLTAGE), v("d", "Drop, of the supply", RATIO, "%"), v("V_L", "Voltage at the load", VOLTAGE),
    ),
    listOf(
        product("ΔV = k·I·ρ·L/A", "ΔV", "k" to 1, "I" to 1, "ρ" to 1, "L" to 1, "A" to -1),
        product("d = ΔV/V", "d", "ΔV" to 1, "V" to -1),
        sum("V_L = V − ΔV", "V_L", "V" to 1, "ΔV" to -1),
    ),
    4, "Resistance only, at 20 °C and unity power factor. Hot conductors drop about a fifth more.",
)

private const val MIL = 25.4e-6

private val trace = FormulaSet(
    "trace", "PCB track width",
    listOf(
        v("I", "Current", CURRENT), v("ΔT", "Temperature rise", TEMPERATURE_DIFFERENCE, "K", default = 10.0),
        v("k", "Layer factor", default = 0.048, presets = listOf(Preset("Outer layer", 0.048), Preset("Inner layer", 0.024))),
        v("t", "Copper thickness", LENGTH, "µm", default = 34.8e-6, presets = listOf(Preset("½ oz", 17.4e-6), Preset("1 oz", 34.8e-6), Preset("2 oz", 69.6e-6)), metricOnly = true),
        v("w", "Track width", LENGTH, "mm", metricOnly = true), v("L", "Track length", LENGTH, "mm", metricOnly = true),
        v("R", "Resistance", RESISTANCE), v("ΔV", "Voltage drop", VOLTAGE), v("P", "Heat", POWER),
    ),
    listOf(
        relation(
            "I = k·ΔT^0.44·(w·t in mil²)^0.725",
            "w" to { x -> (x("I") / (x("k") * x("ΔT").pow(0.44))).pow(1 / 0.725) * MIL * MIL / x("t") },
            "I" to { x -> x("k") * x("ΔT").pow(0.44) * (x("w") * x("t") / (MIL * MIL)).pow(0.725) },
            "ΔT" to { x -> (x("I") / (x("k") * (x("w") * x("t") / (MIL * MIL)).pow(0.725))).pow(1 / 0.44) },
            "t" to { x -> (x("I") / (x("k") * x("ΔT").pow(0.44))).pow(1 / 0.725) * MIL * MIL / x("w") },
            "k" to { x -> x("I") / (x("ΔT").pow(0.44) * (x("w") * x("t") / (MIL * MIL)).pow(0.725)) },
        ),
        product("R = ρ·L/(w·t)", "R", "L" to 1, "w" to -1, "t" to -1, k = 1.7241e-8),
        product("ΔV = I·R", "ΔV", "I" to 1, "R" to 1),
        product("P = I²·R", "P", "I" to 2, "R" to 1),
    ),
    1, "IPC-2221, for up to 35 A and 10 mm wide.",
)

private val airCoil = FormulaSet(
    "aircoil", "Air-core coil",
    listOf(
        v("d", "Coil diameter", LENGTH, "mm", metricOnly = true), v("l", "Coil length", LENGTH, "mm", metricOnly = true), v("N", "Turns"),
        v("L", "Inductance", INDUCTANCE),
    ),
    listOf(
        // Wheeler: L[µH] = r²N²/(9r + 10l) with r and l in inches.
        run {
            fun perTurn(d: Double, l: Double): Double = (d / 2 / 0.0254).let { r -> 1e-6 * r * r / (9 * r + 10 * l / 0.0254) }
            relation(
                "L = r²·N²/(9r + 10l)", setOf("d"),
                "L" to { x -> perTurn(x("d"), x("l")) * x("N") * x("N") }, "N" to { x -> sqrt(x("L") / perTurn(x("d"), x("l"))) },
                "l" to { x -> (x("d") / 2 / 0.0254).let { r -> (1e-6 * r * r * x("N") * x("N") / x("L") - 9 * r) / 10 * 0.0254 } },
            )
        },
    ),
    3, "Wheeler's formula for one layer, within 1 % when the coil is longer than 0.4 of its diameter. In the formula r and l are in inches and L in µH.",
)

private val toroid = FormulaSet(
    "toroid", "Core with A_L",
    listOf(v("A_L", "Inductance per turn squared", INDUCTANCE, "nH"), v("N", "Turns"), v("L", "Inductance", INDUCTANCE)),
    listOf(product("L = A_L·N²", "L", "A_L" to 1, "N" to 2)),
    2,
)

val wires = FormulaGroup("wires", "Wire, PCB & coils", listOf(gauge, wire, drop, trace, airCoil, toroid))
