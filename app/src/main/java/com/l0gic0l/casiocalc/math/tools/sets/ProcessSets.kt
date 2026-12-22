package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.crossing
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

private val density = v("ρ", "Density", DENSITY, default = 1000.0, presets = fluidDensities)
private val gravityConstant = v("g", "Gravity", ACCELERATION, default = STANDARD_GRAVITY, presets = gravities)

private val level = FormulaSet(
    "level", "Level from pressure",
    listOf(v("ΔP", "Pressure at the bottom", PRESSURE, "kPa"), density, gravityConstant, v("h", "Level above the tap", LENGTH, "m")),
    listOf(product("ΔP = ρ·g·h", "ΔP", "ρ" to 1, "g" to 1, "h" to 1)),
    1, "For a closed tank ΔP is the difference between the bottom and the gas above.",
)

private val dpFlow = FormulaSet(
    "dpflow", "Flow from differential pressure",
    listOf(
        v("Q_max", "Flow at full scale", FLOW, "m³/h"), v("ΔP_max", "Differential pressure at full scale", PRESSURE, "kPa"),
        v("ΔP", "Differential pressure", PRESSURE, "kPa"), v("Q", "Flow", FLOW, "m³/h"), v("q", "Flow, of full scale", RATIO, "%"),
    ),
    listOf(
        product("Q = Q_max·√(ΔP/ΔP_max)", "Q", "Q_max" to 1, "ΔP" to 0.5, "ΔP_max" to -0.5),
        product("q = √(ΔP/ΔP_max)", "q", "ΔP" to 0.5, "ΔP_max" to -0.5),
    ),
    3, "A quarter of the pressure is half of the flow.",
)

private val orifice = FormulaSet(
    "orifice", "Orifice plate",
    listOf(
        v("D", "Pipe bore", LENGTH, "mm"), v("d", "Orifice bore", LENGTH, "mm"), v("β", "Diameter ratio"),
        v("C_d", "Discharge coefficient", default = 0.61), v("ΔP", "Pressure drop across it", PRESSURE, "kPa"), density, v("Q", "Flow", FLOW, "m³/h"),
    ),
    run {
        fun perRoot(cd: Double, d: Double, beta: Double) = cd * PI * d * d / 4 / sqrt(1 - beta.pow(4))
        listOf(
            product("β = d/D", "β", "d" to 1, "D" to -1),
            relation(
                "Q = C_d·(πd²/4)·√(2ΔP/ρ)/√(1 − β⁴)", setOf("d", "β"),
                "Q" to { x -> perRoot(x("C_d"), x("d"), x("β")) * sqrt(2 * x("ΔP") / x("ρ")) },
                "ΔP" to { x -> (x("Q") / perRoot(x("C_d"), x("d"), x("β"))).pow(2) * x("ρ") / 2 },
                "C_d" to { x -> x("Q") / (perRoot(1.0, x("d"), x("β")) * sqrt(2 * x("ΔP") / x("ρ"))) },
                "ρ" to { x -> 2 * x("ΔP") * (perRoot(x("C_d"), x("d"), x("β")) / x("Q")).pow(2) },
            ),
        )
    },
    3, "An estimate with a constant coefficient. ISO 5167 corrects it for Reynolds number and tapping.",
)

private val pipeFlow = FormulaSet(
    "pipeflow", "Flow and velocity in a pipe",
    listOf(v("Q", "Flow", FLOW, "m³/h"), v("d", "Bore", LENGTH, "mm"), v("A", "Area", AREA, "cm²"), v("v", "Velocity", VELOCITY)),
    listOf(product("A = π·d²/4", "A", "d" to 2, k = PI / 4), product("Q = v·A", "Q", "v" to 1, "A" to 1)),
    2,
)

/** Darcy friction factor: laminar below Re 2300, Swamee and Jain's fit to Colebrook above. */
internal fun friction(re: Double, relativeRoughness: Double): Double =
    if (re < 2300) 64 / re else 0.25 / log10(relativeRoughness / 3.7 + 5.74 / re.pow(0.9)).pow(2)

private val pipeDrop = FormulaSet(
    "pipedrop", "Pressure drop in a pipe",
    listOf(
        v("Q", "Flow", FLOW, "m³/h"), v("d", "Bore", LENGTH, "mm"), v("v", "Velocity", VELOCITY), density,
        v("µ", "Viscosity", VISCOSITY, "mPa·s", default = 1.002e-3, presets = listOf(Preset("Water, 20 °C", 1.002e-3), Preset("Water, 80 °C", 0.354e-3), Preset("Air", 1.82e-5))),
        v("Re", "Reynolds number"),
        v("ε", "Roughness", LENGTH, "mm", default = 0.045e-3, metricOnly = true, presets = listOf(Preset("Steel", 0.045e-3), Preset("Copper, plastic", 0.0015e-3), Preset("Cast iron", 0.26e-3), Preset("Concrete", 1e-3))),
        v("f", "Friction factor"), v("L", "Length", LENGTH, "m"), v("ΔP", "Pressure drop", PRESSURE),
    ),
    listOf(
        product("Q = v·π·d²/4", "Q", "v" to 1, "d" to 2, k = PI / 4),
        product("Re = ρ·v·d/µ", "Re", "ρ" to 1, "v" to 1, "d" to 1, "µ" to -1),
        relation("f from Re and ε/d", setOf("Re", "ε", "d"), "f" to { x -> friction(x("Re"), x("ε") / x("d")) }),
        product("ΔP = f·(L/d)·ρ·v²/2", "ΔP", "f" to 1, "L" to 1, "d" to -1, "ρ" to 1, "v" to 2, k = 0.5),
    ),
    3, "Darcy–Weisbach. Laminar below Re 2300; between 2300 and 4000 the flow is not settled.",
)

private val valve = FormulaSet(
    "valve", "Valve size, liquids",
    listOf(
        v("Q", "Flow", FLOW, "m³/h"), v("ΔP", "Pressure drop", PRESSURE, "bar"), v("SG", "Specific gravity", default = 1.0),
        v("K_v", "K_v"), v("C_v", "C_v"),
    ),
    listOf(
        // K_v is the flow in m³/h of water with 1 bar across the valve.
        product("K_v = Q·√(SG/ΔP)", "K_v", "Q" to 1, "SG" to 0.5, "ΔP" to -0.5, k = 3600 * sqrt(1e5)),
        product("C_v = 1.156·K_v", "C_v", "K_v" to 1, k = 1.156),
    ),
    2, "Q in m³/h and ΔP in bar in the formula. No flashing or choked flow.",
)

private val pump = FormulaSet(
    "pump", "Pump power",
    listOf(
        v("Q", "Flow", FLOW, "m³/h"), v("H", "Head", LENGTH, "m"), density, gravityConstant, v("P_h", "Hydraulic power", POWER),
        v("η", "Pump efficiency", RATIO, "%", default = 0.7), v("P", "Shaft power", POWER),
    ),
    listOf(
        product("P_h = ρ·g·Q·H", "P_h", "ρ" to 1, "g" to 1, "Q" to 1, "H" to 1),
        product("P = P_h/η", "P", "P_h" to 1, "η" to -1),
    ),
    2,
)

/** Volume of liquid in a horizontal cylinder filled to depth h. */
internal fun horizontalTank(d: Double, l: Double, h: Double): Double {
    val r = d / 2
    if (h < 0 || h > d) return Double.NaN
    return l * (r * r * acos((r - h) / r) - (r - h) * sqrt(maxOf(0.0, 2 * r * h - h * h)))
}

private val tank = FormulaSet(
    "tank", "Horizontal tank",
    listOf(
        v("D", "Diameter", LENGTH, "m"), v("L", "Length", LENGTH, "m"), v("h", "Depth of liquid", LENGTH, "m"), v("V", "Volume of liquid", VOLUME, "L"),
        v("V_t", "Volume when full", VOLUME, "L"), v("p", "Full", RATIO, "%"),
    ),
    listOf(
        product("V_t = π·D²·L/4", "V_t", "D" to 2, "L" to 1, k = PI / 4),
        relation(
            "V = L·(r²·acos((r − h)/r) − (r − h)·√(2rh − h²))", setOf("D"),
            "V" to { x -> horizontalTank(x("D"), x("L"), x("h")) },
            "h" to { x -> crossing(0.0, x("D")) { horizontalTank(x("D"), x("L"), it) - x("V") } },
            "L" to { x -> x("V") / horizontalTank(x("D"), 1.0, x("h")) },
        ),
        product("p = V/V_t", "p", "V" to 1, "V_t" to -1),
    ),
    3, "Flat ends.",
)

private val heatDuty = FormulaSet(
    "heatduty", "Heating a flow",
    listOf(
        v("m", "Mass flow", MASS_FLOW, "kg/h"), v("c", "Specific heat", SPECIFIC_HEAT, "kJ/(kg·K)", default = 4184.0, metricOnly = true, presets = specificHeats),
        v("T₁", "Temperature in", TEMPERATURE, "°C"), v("T₂", "Temperature out", TEMPERATURE, "°C"), v("P", "Heat needed", POWER, "kW"),
    ),
    listOf(
        relation(
            "P = m·c·(T₂ − T₁)", setOf("m", "c"),
            "P" to { x -> x("m") * x("c") * (x("T₂") - x("T₁")) }, "m" to { x -> x("P") / (x("c") * (x("T₂") - x("T₁"))) },
            "T₂" to { x -> x("T₁") + x("P") / (x("m") * x("c")) }, "T₁" to { x -> x("T₂") - x("P") / (x("m") * x("c")) },
            "c" to { x -> x("P") / (x("m") * (x("T₂") - x("T₁"))) },
        ),
    ),
    3,
)

private val exchanger = FormulaSet(
    "exchanger", "Heat exchanger",
    listOf(
        v("ΔT₁", "Difference at one end", TEMPERATURE_DIFFERENCE, "K"), v("ΔT₂", "Difference at the other end", TEMPERATURE_DIFFERENCE, "K"),
        v("ΔT_lm", "Log mean difference", TEMPERATURE_DIFFERENCE, "K"), v("U", "Heat transfer coefficient", HEAT_TRANSFER),
        v("A", "Area", AREA), v("P", "Heat transferred", POWER, "kW"),
    ),
    listOf(
        relation(
            "ΔT_lm = (ΔT₁ − ΔT₂)/ln(ΔT₁/ΔT₂)", setOf("ΔT₁", "ΔT₂"),
            "ΔT_lm" to { x ->
                val a = x("ΔT₁"); val b = x("ΔT₂")
                if (abs(a - b) < 1e-9 * abs(a)) a else (a - b) / ln(a / b)
            },
        ),
        product("P = U·A·ΔT_lm", "P", "U" to 1, "A" to 1, "ΔT_lm" to 1),
    ),
    4,
)

val process = FormulaGroup(
    "process", "Process & flow", listOf(level, dpFlow, orifice, pipeFlow, pipeDrop, valve, pump, tank, heatDuty, exchanger),
)

private val firstOrder = FormulaSet(
    "firstorder", "First-order response",
    listOf(
        v("K", "Process gain", default = 1.0), v("Δu", "Step in the input"), v("τ", "Time constant", TIME), v("t", "Time", TIME),
        v("y", "Change in the output"), v("p", "Of the way there", RATIO, "%"), v("t_r", "Rise time, 10 to 90 %", TIME), v("t_s", "Settling time, to 2 %", TIME),
    ),
    listOf(
        relation("p = 1 − e^(−t/τ)", "p" to { x -> -Math.expm1(-x("t") / x("τ")) }, "t" to { x -> -x("τ") * Math.log1p(-x("p")) }, "τ" to { x -> -x("t") / Math.log1p(-x("p")) }),
        product("y = K·Δu·p", "y", "K" to 1, "Δu" to 1, "p" to 1),
        product("t_r = 2.197·τ", "t_r", "τ" to 1, k = ln(9.0)),
        product("t_s = 3.912·τ", "t_s", "τ" to 1, k = ln(50.0)),
    ),
    2,
)

private val secondOrder = FormulaSet(
    "secondorder", "Second-order response",
    listOf(
        v("ω_n", "Natural frequency", ANGULAR_SPEED), v("ζ", "Damping ratio"), v("ω_d", "Damped frequency", ANGULAR_SPEED),
        v("M_p", "Overshoot", RATIO, "%"), v("t_p", "Time of the peak", TIME), v("t_s", "Settling time, to 2 %", TIME),
    ),
    listOf(
        relation(
            "M_p = e^(−π·ζ/√(1 − ζ²))",
            "M_p" to { x -> exp(-PI * x("ζ") / sqrt(1 - x("ζ") * x("ζ"))) },
            "ζ" to { x -> ln(x("M_p")).let { -it / sqrt(PI * PI + it * it) } },
        ),
        relation(
            "ω_d = ω_n·√(1 − ζ²)", setOf("ζ"),
            "ω_d" to { x -> x("ω_n") * sqrt(1 - x("ζ") * x("ζ")) }, "ω_n" to { x -> x("ω_d") / sqrt(1 - x("ζ") * x("ζ")) },
        ),
        product("t_p = π/ω_d", "t_p", "ω_d" to -1, k = PI),
        product("t_s = 4/(ζ·ω_n)", "t_s", "ζ" to -1, "ω_n" to -1, k = 4.0),
    ),
    2, "Underdamped: ζ below 1.",
)

val control = FormulaGroup("control", "Step response", listOf(firstOrder, secondOrder))
