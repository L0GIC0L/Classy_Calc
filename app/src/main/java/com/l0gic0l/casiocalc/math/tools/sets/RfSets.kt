package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.Relation
import com.l0gic0l.casiocalc.math.tools.crossing
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

private fun db(ratio: Double) = 10 * log10(ratio)
private fun undb(decibels: Double) = 10.0.pow(decibels / 10)

private val impedances = listOf(Preset("50 Ω", 50.0), Preset("75 Ω", 75.0), Preset("600 Ω", 600.0))

private val powerRatio = FormulaSet(
    "powerratio", "Power ratio",
    listOf(v("P₁", "Input power", POWER), v("P₂", "Output power", POWER), v("G", "Gain", DECIBEL)),
    listOf(
        relation(
            "G = 10·log(P₂/P₁)",
            "G" to { x -> db(x("P₂") / x("P₁")) }, "P₂" to { x -> x("P₁") * undb(x("G")) }, "P₁" to { x -> x("P₂") / undb(x("G")) },
        ),
    ),
    2, "3 dB doubles the power, 10 dB is ten times.",
)

private val voltageRatio = FormulaSet(
    "voltageratio", "Voltage ratio",
    listOf(v("V₁", "Input voltage", VOLTAGE), v("V₂", "Output voltage", VOLTAGE), v("G", "Gain", DECIBEL)),
    listOf(
        relation(
            "G = 20·log(V₂/V₁)",
            "G" to { x -> 2 * db(x("V₂") / x("V₁")) }, "V₂" to { x -> x("V₁") * undb(x("G") / 2) }, "V₁" to { x -> x("V₂") / undb(x("G") / 2) },
        ),
    ),
    2, "6 dB doubles the voltage, 20 dB is ten times.",
)

private val levels = FormulaSet(
    "levels", "dBm, watts and volts",
    listOf(
        v("L_P", "Power level", POWER_LEVEL), v("P", "Power", POWER), v("R", "Impedance", RESISTANCE, default = 50.0, presets = impedances),
        v("V", "RMS voltage", VOLTAGE), v("L_V", "Voltage level", VOLTAGE_LEVEL),
    ),
    listOf(
        relation("L_P = 10·log(P/1 mW)", "L_P" to { x -> db(x("P") / 1e-3) }, "P" to { x -> 1e-3 * undb(x("L_P")) }),
        product("P = V²/R", "P", "V" to 2, "R" to -1),
        relation("L_V = 20·log(V/1 V)", "L_V" to { x -> 2 * db(x("V")) }, "V" to { x -> undb(x("L_V") / 2) }),
    ),
    1,
)

private val vswr = FormulaSet(
    "vswr", "VSWR and return loss",
    listOf(
        v("S", "VSWR"), v("Γ", "Reflection coefficient"), v("RL", "Return loss", DECIBEL), v("P_r", "Power reflected", RATIO, "%"),
        v("ML", "Mismatch loss", DECIBEL), v("Z₀", "Line impedance", RESISTANCE, default = 50.0, presets = impedances), v("Z_L", "Load, resistive", RESISTANCE),
    ),
    listOf(
        relation("Γ = (S − 1)/(S + 1)", "Γ" to { x -> (x("S") - 1) / (x("S") + 1) }, "S" to { x -> (1 + x("Γ")) / (1 - x("Γ")) }),
        relation("RL = −20·log Γ", "RL" to { x -> -2 * db(x("Γ")) }, "Γ" to { x -> undb(-x("RL") / 2) }),
        product("P_r = Γ²", "P_r", "Γ" to 2),
        relation("ML = −10·log(1 − Γ²)", "ML" to { x -> -db(1 - x("Γ") * x("Γ")) }, "Γ" to { x -> sqrt(1 - undb(-x("ML"))) }),
        relation(
            "Γ = |Z_L − Z₀|/(Z_L + Z₀)", setOf("Z₀"),
            "Γ" to { x -> kotlin.math.abs(x("Z_L") - x("Z₀")) / (x("Z_L") + x("Z₀")) },
            "Z_L" to { x -> x("Z₀") * (1 + x("Γ")) / (1 - x("Γ")) },
        ),
    ),
    1, "From a reflection the load shown is the one above the line's impedance; Z₀²/Z_L reflects just as much.",
)

private val pathLoss = FormulaSet(
    "pathloss", "Free-space path loss",
    listOf(v("d", "Distance", LENGTH, "km"), v("f", "Frequency", FREQUENCY, "MHz"), v("L", "Path loss", DECIBEL)),
    listOf(
        relation(
            "L = 20·log(4π·d·f/c)",
            "L" to { x -> 2 * db(4 * PI * x("d") * x("f") / LIGHT_SPEED) },
            "d" to { x -> undb(x("L") / 2) * LIGHT_SPEED / (4 * PI * x("f")) }, "f" to { x -> undb(x("L") / 2) * LIGHT_SPEED / (4 * PI * x("d")) },
        ),
    ),
    2,
)

private val linkBudget = FormulaSet(
    "link", "Link budget",
    listOf(
        v("P_t", "Transmitter power", POWER_LEVEL), v("G_t", "Transmit antenna gain", DECIBEL, default = 0.0),
        v("G_r", "Receive antenna gain", DECIBEL, default = 0.0), v("L", "Path loss", DECIBEL), v("L_o", "Cable and other losses", DECIBEL, default = 0.0),
        v("P_r", "Received power", POWER_LEVEL), v("S", "Receiver sensitivity", POWER_LEVEL), v("M", "Margin", DECIBEL),
    ),
    listOf(
        sum("P_r = P_t + G_t + G_r − L − L_o", "P_r", "P_t" to 1, "G_t" to 1, "G_r" to 1, "L" to -1, "L_o" to -1),
        sum("M = P_r − S", "M", "P_r" to 1, "S" to -1),
    ),
    2, "Free-space path loss gives L. Allow 10 dB of margin or more for fading.",
)

private val antenna = FormulaSet(
    "antenna", "Wavelength and antennas",
    listOf(
        v("f", "Frequency", FREQUENCY, "MHz"), v("λ", "Wavelength", LENGTH), v("k", "End correction", default = 0.95),
        v("l_½", "Half-wave dipole, end to end", LENGTH), v("l_¼", "Quarter-wave whip", LENGTH),
    ),
    listOf(
        product("λ = c/f", "λ", "f" to -1, k = LIGHT_SPEED),
        product("l_½ = k·λ/2", "l_½", "k" to 1, "λ" to 1, k = 0.5),
        product("l_¼ = k·λ/4", "l_¼", "k" to 1, "λ" to 1, k = 0.25),
    ),
    1, "A real wire behaves a little longer than it is, about 5 % for thin wire.",
)

private val skinDepth = FormulaSet(
    "skin", "Skin depth",
    listOf(
        v("ρ", "Resistivity", RESISTIVITY, default = 1.7241e-8, presets = resistivities), v("μ_r", "Relative permeability", default = 1.0),
        v("f", "Frequency", FREQUENCY), v("δ", "Skin depth", LENGTH),
    ),
    listOf(product("δ = √(ρ/(π·f·μ₀·μ_r))", "δ", "ρ" to 0.5, "f" to -0.5, "μ_r" to -0.5, k = 1 / sqrt(PI * MAGNETIC_CONSTANT))),
    1,
)

/** √(μ₀/ε₀)/2π, the 60 Ω of coaxial-line formulas. */
private const val COAX = 59.9584916

private val coax = FormulaSet(
    "coax", "Coaxial line",
    listOf(
        v("D", "Inner diameter of the screen", LENGTH, "mm", metricOnly = true), v("d", "Diameter of the core", LENGTH, "mm", metricOnly = true),
        v("ε_r", "Relative permittivity", default = 2.25, presets = relativePermittivities), v("Z₀", "Characteristic impedance", RESISTANCE),
        v("VF", "Velocity factor", RATIO, "%"),
    ),
    listOf(
        relation(
            "Z₀ = 60/√ε_r·ln(D/d)",
            "Z₀" to { x -> COAX / sqrt(x("ε_r")) * ln(x("D") / x("d")) }, "D" to { x -> x("d") * exp(x("Z₀") * sqrt(x("ε_r")) / COAX) },
            "d" to { x -> x("D") / exp(x("Z₀") * sqrt(x("ε_r")) / COAX) }, "ε_r" to { x -> (COAX * ln(x("D") / x("d")) / x("Z₀")).pow(2) },
        ),
        product("VF = 1/√ε_r", "VF", "ε_r" to -0.5),
    ),
    2,
)

/** Hammerstad and Jensen (1980), for a strip of no thickness: effective permittivity and impedance. */
internal fun microstrip(w: Double, h: Double, er: Double): Pair<Double, Double> {
    val u = w / h
    val a = 1 + ln((u.pow(4) + (u / 52).pow(2)) / (u.pow(4) + 0.432)) / 49 + ln(1 + (u / 18.1).pow(3)) / 18.7
    val b = 0.564 * ((er - 0.9) / (er + 3)).pow(0.053)
    val effective = (er + 1) / 2 + (er - 1) / 2 * (1 + 10 / u).pow(-a * b)
    val f = 6 + (2 * PI - 6) * exp(-(30.666 / u).pow(0.7528))
    return effective to COAX / sqrt(effective) * ln(f / u + sqrt(1 + 4 / (u * u)))
}

private val microstripSet: FormulaSet = run {
    val geometry = setOf("w", "h", "ε_r")
    FormulaSet(
        "microstrip", "Microstrip",
        listOf(
            v("w", "Track width", LENGTH, "mm", metricOnly = true), v("h", "Height above the ground plane", LENGTH, "mm", metricOnly = true),
            v("ε_r", "Relative permittivity", default = 4.4, presets = relativePermittivities),
            v("Z₀", "Characteristic impedance", RESISTANCE), v("ε_eff", "Effective permittivity"),
        ),
        listOf(
            relation(
                "Z₀ from w/h and ε_r (Hammerstad–Jensen)", geometry,
                "Z₀" to { x -> microstrip(x("w"), x("h"), x("ε_r")).second },
                "w" to { x -> x("h") * crossing(1e-3, 1e3) { u -> microstrip(u, 1.0, x("ε_r")).second - x("Z₀") } },
                "h" to { x -> x("w") / crossing(1e-3, 1e3) { u -> microstrip(u, 1.0, x("ε_r")).second - x("Z₀") } },
            ),
            relation("ε_eff from w/h and ε_r", geometry, "ε_eff" to { x -> microstrip(x("w"), x("h"), x("ε_r")).first }),
        ),
        2, "A thin track on one side of a board with a ground plane on the other.",
    )
}

private val noise = FormulaSet(
    "noise", "Thermal noise",
    listOf(
        v("T", "Temperature", TEMPERATURE, "K", default = 290.0), v("B", "Bandwidth", FREQUENCY), v("P_n", "Noise power", POWER_LEVEL),
        v("R", "Resistance", RESISTANCE), v("V_n", "Open-circuit noise, RMS", VOLTAGE),
    ),
    listOf(
        relation(
            "P_n = 10·log(k·T·B/1 mW)",
            "P_n" to { x -> db(BOLTZMANN * x("T") * x("B") / 1e-3) }, "B" to { x -> 1e-3 * undb(x("P_n")) / (BOLTZMANN * x("T")) },
            "T" to { x -> 1e-3 * undb(x("P_n")) / (BOLTZMANN * x("B")) },
        ),
        product("V_n = √(4k·T·B·R)", "V_n", "T" to 0.5, "B" to 0.5, "R" to 0.5, k = 2 * sqrt(BOLTZMANN)),
    ),
    1, "−174 dBm in each hertz at 290 K.",
)

private val sensitivity = FormulaSet(
    "sensitivity", "Receiver sensitivity",
    listOf(
        v("B", "Bandwidth", FREQUENCY), v("NF", "Noise figure", DECIBEL), v("SNR", "Signal-to-noise needed", DECIBEL), v("S", "Sensitivity", POWER_LEVEL),
    ),
    listOf(
        run {
            val floor = db(BOLTZMANN * 290 / 1e-3)
            Relation(
                "S = −174 + 10·log B + NF + SNR",
                mapOf(
                    "S" to { x -> floor + db(x("B")) + x("NF") + x("SNR") }, "B" to { x -> undb(x("S") - floor - x("NF") - x("SNR")) },
                    "NF" to { x -> x("S") - floor - db(x("B")) - x("SNR") }, "SNR" to { x -> x("S") - floor - db(x("B")) - x("NF") },
                ),
            )
        },
    ),
    3,
)

val rf = FormulaGroup(
    "rf", "dB & RF",
    listOf(powerRatio, voltageRatio, levels, vswr, pathLoss, linkBudget, antenna, skinDepth, coax, microstripSet, noise, sensitivity),
)
