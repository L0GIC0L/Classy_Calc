package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

private val molarMasses = listOf(
    Preset("Water", 18.015e-3), Preset("Salt", 58.44e-3), Preset("Glucose", 180.156e-3), Preset("CO₂", 44.009e-3), Preset("O₂", 31.998e-3), Preset("N₂", 28.014e-3),
)

private val moles = FormulaSet(
    "moles", "Moles and mass",
    listOf(v("m", "Mass", MASS, "g", metricOnly = true), v("M", "Molar mass", MOLAR_MASS, "g/mol", presets = molarMasses), v("n", "Amount", AMOUNT), v("N", "Number of particles")),
    listOf(product("n = m/M", "n", "m" to 1, "M" to -1), product("N = n·N_A", "N", "n" to 1, k = AVOGADRO)),
    2, "Molar mass on the main menu works M out from a formula.",
)

private val solution = FormulaSet(
    "solution", "Making a solution",
    listOf(
        v("c", "Concentration", CONCENTRATION, "mol/L"), v("V", "Volume", VOLUME, "mL", metricOnly = true), v("n", "Amount", AMOUNT), v("M", "Molar mass", MOLAR_MASS, "g/mol", presets = molarMasses),
        v("m", "Mass to weigh out", MASS, "g", metricOnly = true),
    ),
    listOf(product("n = c·V", "n", "c" to 1, "V" to 1), product("m = n·M", "m", "n" to 1, "M" to 1)),
    3,
)

private val dilution = FormulaSet(
    "dilution", "Dilution",
    listOf(
        v("c₁", "Concentration of the stock", CONCENTRATION, "mol/L"), v("V₁", "Volume of stock to take", VOLUME, "mL", metricOnly = true), v("c₂", "Concentration wanted", CONCENTRATION, "mol/L"),
        v("V₂", "Final volume", VOLUME, "mL", metricOnly = true), v("V_w", "Solvent to add", VOLUME, "mL", metricOnly = true), v("DF", "Dilution factor"),
    ),
    listOf(
        product("c₁·V₁ = c₂·V₂", "V₁", "c₂" to 1, "V₂" to 1, "c₁" to -1),
        sum("V_w = V₂ − V₁", "V_w", "V₂" to 1, "V₁" to -1),
        product("DF = c₁/c₂", "DF", "c₁" to 1, "c₂" to -1),
    ),
    3,
)

private val idealGas = FormulaSet(
    "idealgas", "Ideal gas",
    listOf(
        v("P", "Pressure", PRESSURE, "kPa"), v("V", "Volume", VOLUME, "L"), v("n", "Amount", AMOUNT), v("T", "Temperature", TEMPERATURE, "°C"), v("M", "Molar mass", MOLAR_MASS, "g/mol", presets = molarMasses + Preset("Air", 28.96e-3)),
        v("m", "Mass", MASS), v("ρ", "Density", DENSITY),
    ),
    listOf(
        product("P·V = n·R·T", "P", "n" to 1, "T" to 1, "V" to -1, k = GAS_CONSTANT),
        product("m = n·M", "m", "n" to 1, "M" to 1),
        product("ρ = P·M/(R·T)", "ρ", "P" to 1, "M" to 1, "T" to -1, k = 1 / GAS_CONSTANT),
    ),
    3, "Absolute pressure: add 101.325 kPa to a gauge reading.",
)

private val gasChange = FormulaSet(
    "gaschange", "Gas before and after",
    listOf(
        v("P₁", "Pressure before", PRESSURE, "kPa"), v("V₁", "Volume before", VOLUME, "L"), v("T₁", "Temperature before", TEMPERATURE, "°C", default = 293.15),
        v("P₂", "Pressure after", PRESSURE, "kPa"), v("V₂", "Volume after", VOLUME, "L"), v("T₂", "Temperature after", TEMPERATURE, "°C", default = 293.15),
    ),
    listOf(product("P₁V₁/T₁ = P₂V₂/T₂", "P₂", "P₁" to 1, "V₁" to 1, "T₁" to -1, "V₂" to -1, "T₂" to 1)),
    3, "Boyle, Charles and Gay-Lussac in one. Absolute pressures.",
)

private val acidity = FormulaSet(
    "ph", "pH",
    listOf(v("pH", "pH", presets = listOf(Preset("Lemon", 2.2), Preset("Coffee", 5.0), Preset("Sea water", 8.1), Preset("Bleach", 12.6))), v("H", "Hydrogen ions", CONCENTRATION, "mol/L"), v("pOH", "pOH"), v("OH", "Hydroxide ions", CONCENTRATION, "mol/L")),
    listOf(
        relation("pH = −log[H⁺]", "pH" to { x -> -log10(x("H") / 1e3) }, "H" to { x -> 1e3 * 10.0.pow(-x("pH")) }),
        relation("pH + pOH = 14", "pOH" to { x -> 14 - x("pH") }, "pH" to { x -> 14 - x("pOH") }),
        relation("pOH = −log[OH⁻]", "pOH" to { x -> -log10(x("OH") / 1e3) }, "OH" to { x -> 1e3 * 10.0.pow(-x("pOH")) }),
    ),
    1, "At 25 °C.",
)

private val buffer = FormulaSet(
    "buffer", "Buffer",
    listOf(v("pK_a", "pK of the acid", presets = listOf(Preset("Acetic acid", 4.76), Preset("Carbonic acid", 6.35), Preset("Phosphate", 7.21), Preset("Tris", 8.07), Preset("Ammonium", 9.25))), v("A", "Base", CONCENTRATION, "mol/L"), v("HA", "Acid", CONCENTRATION, "mol/L"), v("pH", "pH")),
    listOf(
        relation(
            "pH = pK_a + log([A⁻]/[HA])",
            "pH" to { x -> x("pK_a") + log10(x("A") / x("HA")) }, "pK_a" to { x -> x("pH") - log10(x("A") / x("HA")) },
            "A" to { x -> x("HA") * 10.0.pow(x("pH") - x("pK_a")) }, "HA" to { x -> x("A") / 10.0.pow(x("pH") - x("pK_a")) },
        ),
    ),
    3, "Henderson–Hasselbalch.",
)

private val absorbance = FormulaSet(
    "absorbance", "Beer–Lambert law",
    listOf(v("A", "Absorbance"), v("ε", "Molar absorptivity", ABSORPTIVITY, "L/(mol·cm)"), v("c", "Concentration", CONCENTRATION, "mol/L"), v("l", "Path", LENGTH, "cm", default = 0.01, metricOnly = true), v("T", "Light let through", RATIO, "%")),
    listOf(
        product("A = ε·c·l", "A", "ε" to 1, "c" to 1, "l" to 1),
        relation("T = 10^(−A)", "T" to { x -> 10.0.pow(-x("A")) }, "A" to { x -> -log10(x("T")) }),
    ),
    2,
)

private val nernst = FormulaSet(
    "nernst", "Nernst equation",
    listOf(v("E₀", "Standard potential", VOLTAGE), v("n", "Electrons", default = 1.0), v("Q", "Reaction quotient"), v("T", "Temperature", TEMPERATURE, "°C", default = 298.15), v("E", "Potential", VOLTAGE)),
    listOf(
        run {
            fun slope(x: (String) -> Double) = GAS_CONSTANT * x("T") / (x("n") * FARADAY)
            relation(
                "E = E₀ − (R·T/(n·F))·ln Q", setOf("n", "T"),
                "E" to { x -> x("E₀") - slope(x) * ln(x("Q")) }, "E₀" to { x -> x("E") + slope(x) * ln(x("Q")) }, "Q" to { x -> exp((x("E₀") - x("E")) / slope(x)) },
            )
        },
    ),
    2,
)

private val arrhenius = FormulaSet(
    "arrhenius", "Reaction rate and temperature",
    listOf(v("E_a", "Activation energy", MOLAR_ENERGY, "kJ/mol"), v("T₁", "First temperature", TEMPERATURE, "°C"), v("T₂", "Second temperature", TEMPERATURE, "°C"), v("k", "Times faster at T₂")),
    listOf(
        relation(
            "ln k = (E_a/R)·(1/T₁ − 1/T₂)",
            "k" to { x -> exp(x("E_a") / GAS_CONSTANT * (1 / x("T₁") - 1 / x("T₂"))) }, "E_a" to { x -> GAS_CONSTANT * ln(x("k")) / (1 / x("T₁") - 1 / x("T₂")) },
            "T₂" to { x -> 1 / (1 / x("T₁") - GAS_CONSTANT * ln(x("k")) / x("E_a")) }, "T₁" to { x -> 1 / (1 / x("T₂") + GAS_CONSTANT * ln(x("k")) / x("E_a")) },
        ),
    ),
    3, "Also how accelerated ageing is worked out: k is the acceleration factor.",
)

private val gibbs = FormulaSet(
    "gibbs", "Gibbs energy",
    listOf(v("ΔH", "Enthalpy", MOLAR_ENERGY, "kJ/mol"), v("ΔS", "Entropy", MOLAR_ENTROPY), v("T", "Temperature", TEMPERATURE, "°C", default = 298.15), v("ΔG", "Gibbs energy", MOLAR_ENERGY, "kJ/mol"), v("K", "Equilibrium constant")),
    listOf(
        relation(
            "ΔG = ΔH − T·ΔS",
            "ΔG" to { x -> x("ΔH") - x("T") * x("ΔS") }, "ΔH" to { x -> x("ΔG") + x("T") * x("ΔS") }, "ΔS" to { x -> (x("ΔH") - x("ΔG")) / x("T") }, "T" to { x -> (x("ΔH") - x("ΔG")) / x("ΔS") },
        ),
        relation("K = e^(−ΔG/(R·T))", setOf("T"), "K" to { x -> exp(-x("ΔG") / (GAS_CONSTANT * x("T"))) }, "ΔG" to { x -> -GAS_CONSTANT * x("T") * ln(x("K")) }),
    ),
    2, "Negative ΔG: the reaction runs by itself.",
)

val chemistry = FormulaGroup("chemistry", "Chemistry", listOf(moles, solution, dilution, idealGas, gasChange, acidity, buffer, absorbance, nernst, arrhenius, gibbs))
