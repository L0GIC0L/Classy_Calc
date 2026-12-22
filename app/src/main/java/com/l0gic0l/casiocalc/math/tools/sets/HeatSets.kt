package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

private val gravityField = v("g", "Gravity", ACCELERATION, default = STANDARD_GRAVITY, presets = gravities)

private val heating = FormulaSet(
    "heating", "Heating and cooling",
    listOf(
        v("m", "Mass", MASS), v("c", "Specific heat", SPECIFIC_HEAT, presets = specificHeats, metricOnly = true), v("T₁", "Temperature before", TEMPERATURE, "°C"),
        v("T₂", "Temperature after", TEMPERATURE, "°C"), v("Q", "Heat", ENERGY), v("P", "Heating power", POWER), v("t", "Time", TIME),
    ),
    listOf(
        relation(
            "Q = m·c·(T₂ − T₁)",
            "Q" to { x -> x("m") * x("c") * (x("T₂") - x("T₁")) }, "m" to { x -> x("Q") / (x("c") * (x("T₂") - x("T₁"))) },
            "c" to { x -> x("Q") / (x("m") * (x("T₂") - x("T₁"))) }, "T₂" to { x -> x("T₁") + x("Q") / (x("m") * x("c")) },
            "T₁" to { x -> x("T₂") - x("Q") / (x("m") * x("c")) },
        ),
        product("Q = P·t", "Q", "P" to 1, "t" to 1),
    ),
    4,
)

private val latent = FormulaSet(
    "latent", "Melting and boiling",
    listOf(
        v("m", "Mass", MASS),
        v("L", "Latent heat", LATENT_HEAT, "kJ/kg", presets = listOf(Preset("Melt ice", 334e3), Preset("Boil water", 2257e3), Preset("Melt lead", 23e3), Preset("Boil nitrogen", 199e3)), metricOnly = true),
        v("Q", "Heat", ENERGY), v("P", "Heating power", POWER), v("t", "Time", TIME),
    ),
    listOf(product("Q = m·L", "Q", "m" to 1, "L" to 1), product("Q = P·t", "Q", "P" to 1, "t" to 1)),
    2,
)

private val conduction = FormulaSet(
    "conduction", "Heat through a wall",
    listOf(
        v(
            "k", "Thermal conductivity", THERMAL_CONDUCTIVITY,
            presets = listOf(
                Preset("Copper", 401.0), Preset("Aluminium", 237.0), Preset("Steel", 50.0), Preset("Concrete", 1.4), Preset("Glass", 1.0),
                Preset("Brick", 0.7), Preset("Wood", 0.12), Preset("Mineral wool", 0.04), Preset("Air", 0.026),
            ),
        ),
        v("d", "Thickness", LENGTH, "mm"), v("A", "Area", AREA), v("ΔT", "Temperature difference", TEMPERATURE_DIFFERENCE, "K"),
        v("P", "Heat flow", POWER), v("U", "U-value", HEAT_TRANSFER),
    ),
    listOf(
        product("U = k/d", "U", "k" to 1, "d" to -1),
        product("P = U·A·ΔT", "P", "U" to 1, "A" to 1, "ΔT" to 1),
    ),
    4, "The material alone, without the air layers at its surfaces.",
)

private val expansion = FormulaSet(
    "expansion", "Thermal expansion",
    listOf(
        v(
            "α", "Expansion coefficient", EXPANSION, "ppm/K", metricOnly = true,
            presets = listOf(
                Preset("Aluminium", 23.1e-6), Preset("Brass", 19e-6), Preset("Copper", 16.5e-6), Preset("Steel", 12e-6), Preset("Concrete", 12e-6),
                Preset("Glass", 8.5e-6), Preset("Invar", 1.2e-6),
            ),
        ),
        v("L", "Length", LENGTH), v("ΔT", "Temperature change", TEMPERATURE_DIFFERENCE, "K"), v("ΔL", "Change in length", LENGTH, "mm"),
    ),
    listOf(product("ΔL = α·L·ΔT", "ΔL", "α" to 1, "L" to 1, "ΔT" to 1)),
    3,
)

private val cooling = FormulaSet(
    "cooling", "Newton's law of cooling",
    listOf(
        v("T₀", "Temperature at the start", TEMPERATURE, "°C"), v("T_a", "Surroundings", TEMPERATURE, "°C", default = 293.15),
        v("τ", "Time constant", TIME, "min"), v("t", "Time", TIME, "min"), v("T", "Temperature then", TEMPERATURE, "°C"),
    ),
    listOf(
        relation(
            "T = T_a + (T₀ − T_a)·e^(−t/τ)", setOf("T_a"),
            "T" to { x -> x("T_a") + (x("T₀") - x("T_a")) * exp(-x("t") / x("τ")) },
            "T₀" to { x -> x("T_a") + (x("T") - x("T_a")) * exp(x("t") / x("τ")) },
            "t" to { x -> x("τ") * ln((x("T₀") - x("T_a")) / (x("T") - x("T_a"))) },
            "τ" to { x -> x("t") / ln((x("T₀") - x("T_a")) / (x("T") - x("T_a"))) },
        ),
    ),
    3, "Measure it once to find the time constant, then ask when the coffee is ready.",
)

private val radiation = FormulaSet(
    "radiation", "Thermal radiation",
    listOf(
        v("ε", "Emissivity", default = 0.95, presets = listOf(Preset("Black body", 1.0), Preset("Paint, skin", 0.95), Preset("Rusty steel", 0.8), Preset("Polished metal", 0.05))),
        v("A", "Area", AREA), v("T", "Temperature", TEMPERATURE, "°C"), v("T_s", "Surroundings", TEMPERATURE, "°C", default = 293.15),
        v("P", "Net power radiated", POWER),
    ),
    listOf(
        relation(
            "P = ε·σ·A·(T⁴ − T_s⁴)",
            "P" to { x -> x("ε") * STEFAN_BOLTZMANN * x("A") * (x("T").pow(4) - x("T_s").pow(4)) },
            "T" to { x -> (x("P") / (x("ε") * STEFAN_BOLTZMANN * x("A")) + x("T_s").pow(4)).pow(0.25) },
            "A" to { x -> x("P") / (x("ε") * STEFAN_BOLTZMANN * (x("T").pow(4) - x("T_s").pow(4))) },
            "ε" to { x -> x("P") / (x("A") * STEFAN_BOLTZMANN * (x("T").pow(4) - x("T_s").pow(4))) },
            "T_s" to { x -> (x("T").pow(4) - x("P") / (x("ε") * STEFAN_BOLTZMANN * x("A"))).pow(0.25) },
        ),
    ),
    2,
)

private val heatEngine = FormulaSet(
    "carnot", "Heat engines and heat pumps",
    listOf(
        v("T_h", "Hot side", TEMPERATURE, "°C"), v("T_c", "Cold side", TEMPERATURE, "°C"), v("η", "Best possible efficiency", RATIO, "%"),
        v("Q_h", "Heat taken in", ENERGY), v("W", "Most work out", ENERGY), v("COP_h", "Best heat pump, heating"), v("COP_c", "Best heat pump, cooling"),
    ),
    listOf(
        relation("η = 1 − T_c/T_h", "η" to { x -> 1 - x("T_c") / x("T_h") }, "T_h" to { x -> x("T_c") / (1 - x("η")) }, "T_c" to { x -> x("T_h") * (1 - x("η")) }),
        product("W = η·Q_h", "W", "η" to 1, "Q_h" to 1),
        product("COP_h = 1/η", "COP_h", "η" to -1),
        relation("COP_c = COP_h − 1", "COP_c" to { x -> x("COP_h") - 1 }, "COP_h" to { x -> x("COP_c") + 1 }),
    ),
    2, "Carnot's limit. Real machines reach about half of it.",
)

private val dewPoint = FormulaSet(
    "dewpoint", "Humidity and dew point",
    listOf(
        v("T", "Air temperature", TEMPERATURE, "°C"), v("RH", "Relative humidity", RATIO, "%"), v("T_d", "Dew point", TEMPERATURE, "°C"),
        v("p", "Water vapour pressure", PRESSURE, "Pa"), v("ρ_w", "Water in the air", DENSITY, "kg/m³", metricOnly = true),
    ),
    run {
        // Magnus formula over water with the WMO coefficients (Sonntag 1990).
        fun saturation(kelvin: Double) = 611.2 * exp(17.62 * (kelvin - 273.15) / (243.12 + kelvin - 273.15))
        fun dew(pressure: Double) = ln(pressure / 611.2).let { 273.15 + 243.12 * it / (17.62 - it) }
        listOf(
            relation(
                "p = RH·p_s(T)",
                "p" to { x -> x("RH") * saturation(x("T")) }, "RH" to { x -> x("p") / saturation(x("T")) }, "T" to { x -> dew(x("p") / x("RH")) },
            ),
            relation("p = p_s(T_d)", "T_d" to { x -> dew(x("p")) }, "p" to { x -> saturation(x("T_d")) }),
            relation(
                "ρ_w = p/(461.5·T)", setOf("p", "T"),
                "ρ_w" to { x -> x("p") / (461.523 * x("T")) },
            ),
        )
    },
    2, "Magnus formula, −45 to 60 °C.",
)

private val pressure = FormulaSet(
    "pressure", "Pressure and depth",
    listOf(
        v("F", "Force", FORCE), v("A", "Area", AREA, "cm²"), v("p", "Pressure", PRESSURE), v("ρ", "Density", DENSITY, default = 1000.0, presets = fluidDensities), gravityField,
        v("h", "Depth that gives it", LENGTH), v("p_abs", "Absolute, at sea level", PRESSURE),
    ),
    listOf(
        product("p = F/A", "p", "F" to 1, "A" to -1),
        product("p = ρ·g·h", "p", "ρ" to 1, "g" to 1, "h" to 1),
        relation("p_abs = p + 1 atm", "p_abs" to { x -> x("p") + 101325 }, "p" to { x -> x("p_abs") - 101325 }),
    ),
    1,
)

private val buoyancy = FormulaSet(
    "buoyancy", "Floating and sinking",
    listOf(
        v("m", "Mass of the object", MASS), v("V", "Its volume", VOLUME, "L"), v("ρ", "Its density", DENSITY, presets = densities),
        v("ρ_f", "Density of the fluid", DENSITY, default = 1000.0, presets = fluidDensities), gravityField,
        v("F_b", "Lift when submerged", FORCE), v("F_w", "Weight when submerged", FORCE), v("s", "Part under the surface", RATIO, "%"),
    ),
    listOf(
        product("ρ = m/V", "ρ", "m" to 1, "V" to -1),
        product("F_b = ρ_f·V·g", "F_b", "ρ_f" to 1, "V" to 1, "g" to 1),
        relation("F_w = m·g − F_b", setOf("g", "F_b"), "F_w" to { x -> x("m") * x("g") - x("F_b") }, "m" to { x -> (x("F_w") + x("F_b")) / x("g") }),
        product("s = ρ/ρ_f", "s", "ρ" to 1, "ρ_f" to -1),
    ),
    2, "It floats when s is below 100 %; above that it sinks.",
)

private val outflow = FormulaSet(
    "outflow", "Flow out of a tank",
    listOf(
        v("h", "Depth above the hole", LENGTH), gravityField, v("v", "Speed of the jet", VELOCITY), v("d", "Hole diameter", LENGTH, "mm"),
        v("C_d", "Discharge coefficient", default = 0.62), v("Q", "Flow", FLOW, "L/min"),
    ),
    listOf(
        product("v = √(2·g·h)", "v", "g" to 0.5, "h" to 0.5, k = sqrt(2.0)),
        product("Q = C_d·(π·d²/4)·v", "Q", "C_d" to 1, "d" to 2, "v" to 1, k = PI / 4),
    ),
    1, "Torricelli's law, for a sharp-edged hole.",
)

private val venturi = FormulaSet(
    "venturi", "Bernoulli in a narrowing pipe",
    listOf(
        v("d₁", "Wide bore", LENGTH, "mm"), v("d₂", "Narrow bore", LENGTH, "mm"), v("v₁", "Speed in the wide part", VELOCITY), v("v₂", "Speed in the narrow part", VELOCITY),
        v("ρ", "Density", DENSITY, default = 1000.0, presets = fluidDensities), v("Δp", "Pressure difference", PRESSURE),
    ),
    listOf(
        product("v₂ = v₁·(d₁/d₂)²", "v₂", "v₁" to 1, "d₁" to 2, "d₂" to -2),
        relation(
            "Δp = ½·ρ·(v₂² − v₁²)",
            "Δp" to { x -> 0.5 * x("ρ") * (x("v₂") * x("v₂") - x("v₁") * x("v₁")) },
            "v₂" to { x -> sqrt(2 * x("Δp") / x("ρ") + x("v₁") * x("v₁")) }, "v₁" to { x -> sqrt(x("v₂") * x("v₂") - 2 * x("Δp") / x("ρ")) },
            "ρ" to { x -> 2 * x("Δp") / (x("v₂") * x("v₂") - x("v₁") * x("v₁")) },
        ),
    ),
    3, "No friction, and the pipe level.",
)

private val drag = FormulaSet(
    "drag", "Drag and terminal velocity",
    listOf(
        v("ρ", "Density of the fluid", DENSITY, default = 1.204, presets = listOf(Preset("Air", 1.204), Preset("Water", 1000.0))),
        v("C_d", "Drag coefficient", presets = listOf(Preset("Sphere", 0.47), Preset("Skydiver, flat", 1.0), Preset("Car", 0.3), Preset("Cyclist", 0.9), Preset("Parachute", 1.4), Preset("Flat plate", 1.17))),
        v("A", "Frontal area", AREA), v("v", "Speed", VELOCITY), v("F", "Drag", FORCE), v("P", "Power to keep going", POWER),
        v("m", "Mass falling", MASS), gravityField, v("v_t", "Terminal velocity", VELOCITY),
    ),
    listOf(
        product("F = ½·ρ·v²·C_d·A", "F", "ρ" to 1, "v" to 2, "C_d" to 1, "A" to 1, k = 0.5),
        product("P = F·v", "P", "F" to 1, "v" to 1),
        product("v_t = √(2·m·g/(ρ·C_d·A))", "v_t", "m" to 0.5, "g" to 0.5, "ρ" to -0.5, "C_d" to -0.5, "A" to -0.5, k = sqrt(2.0)),
    ),
    3,
)

/** The index the United States and Canada brought in in 2001, for °C and km/h; it has no meaning in mild or still air. */
private val windChill = FormulaSet(
    "windchill", "Wind chill",
    listOf(v("T", "Air temperature", TEMPERATURE, "°C"), v("v", "Wind", VELOCITY, "km/h"), v("W", "Feels like", TEMPERATURE, "°C")),
    run {
        fun defined(kelvin: Double, speed: Double) = kelvin <= 283.15 && speed * 3.6 >= 4.8
        listOf(
            relation(
                "W = 13.12 + 0.6215·T − 11.37·v^0.16 + 0.3965·T·v^0.16",
                "W" to { x ->
                    val t = x("T") - 273.15
                    val k = (x("v") * 3.6).pow(0.16)
                    if (defined(x("T"), x("v"))) 273.15 + 13.12 + 0.6215 * t - 11.37 * k + 0.3965 * t * k else Double.NaN
                },
                "T" to { x ->
                    val k = (x("v") * 3.6).pow(0.16)
                    (273.15 + (x("W") - 273.15 - 13.12 + 11.37 * k) / (0.6215 + 0.3965 * k)).takeIf { defined(it, x("v")) } ?: Double.NaN
                },
                "v" to { x ->
                    val t = x("T") - 273.15
                    (((x("W") - 273.15 - 13.12 - 0.6215 * t) / (0.3965 * t - 11.37)).pow(1 / 0.16) / 3.6).takeIf { defined(x("T"), it) } ?: Double.NaN
                },
            ),
        )
    },
    2, "For 10 °C (50 °F) and below, and wind from 5 km/h (3 mph).",
)

/**
 * The heat index as the US weather service works it out, in °F and per cent: a simple sum in mild weather, and
 * Rothfusz's fit to Steadman's table, with its two corrections, once that comes to 79 °F.
 */
private fun heatIndex(f: Double, rh: Double): Double {
    if (f <= 40) return f
    val simple = 0.5 * (f + 61 + (f - 68) * 1.2 + rh * 0.094)
    if (simple < 79) return simple
    val full = -42.379 + 2.04901523 * f + 10.14333127 * rh - 0.22475541 * f * rh - 0.00683783 * f * f - 0.05481717 * rh * rh +
        0.00122874 * f * f * rh + 0.00085282 * f * rh * rh - 0.00000199 * f * f * rh * rh
    return when {
        rh <= 13 && f in 80.0..112.0 -> full - (13 - rh) / 4 * sqrt((17 - abs(f - 95)) / 17)
        rh > 85 && f in 80.0..87.0 -> full + (rh - 85) / 10 * (87 - f) / 5
        else -> full
    }
}

private val heatFeel = FormulaSet(
    "heatindex", "Heat index",
    listOf(v("T", "Air temperature", TEMPERATURE, "°C"), v("RH", "Relative humidity", RATIO, "%"), v("H", "Feels like", TEMPERATURE, "°C")),
    listOf(
        relation(
            "H: the US weather service's formula in T and RH", setOf("T", "RH"),
            "H" to { x -> if (x("RH") in 0.0..1.0) (heatIndex(x("T") * 1.8 - 459.67, x("RH") * 100) + 459.67) / 1.8 else Double.NaN },
        ),
    ),
    2, "In the shade and with a light wind; full sun can add up to 8 °C (15 °F).",
)

val heat = FormulaGroup(
    "heat", "Heat & fluids",
    listOf(heating, latent, conduction, expansion, cooling, radiation, heatEngine, dewPoint, heatFeel, windChill, pressure, buoyancy, outflow, venturi, drag),
)
