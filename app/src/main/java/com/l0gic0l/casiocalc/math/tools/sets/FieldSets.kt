package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/** Coulomb's constant, 1/(4πε₀). */
private const val COULOMB = 1 / (4 * PI * ELECTRIC_CONSTANT)

private val coulomb = FormulaSet(
    "coulomb", "Coulomb's law",
    listOf(
        v("q₁", "First charge", CHARGE), v("q₂", "Second charge", CHARGE), v("r", "Distance", LENGTH),
        v("ε_r", "Relative permittivity", default = 1.0, presets = relativePermittivities), v("F", "Force", FORCE),
    ),
    listOf(product("F = q₁·q₂/(4πε₀·ε_r·r²)", "F", "q₁" to 1, "q₂" to 1, "ε_r" to -1, "r" to -2, k = COULOMB)),
    3, "Positive pushes apart, negative pulls together.",
)

private val pointCharge = FormulaSet(
    "pointcharge", "Field of a point charge",
    listOf(v("Q", "Charge", CHARGE), v("r", "Distance", LENGTH), v("E", "Field", ELECTRIC_FIELD), v("V", "Potential", VOLTAGE)),
    listOf(product("E = Q/(4πε₀·r²)", "E", "Q" to 1, "r" to -2, k = COULOMB), product("V = Q/(4πε₀·r)", "V", "Q" to 1, "r" to -1, k = COULOMB)),
    2,
)

private val plates = FormulaSet(
    "plates", "Parallel plates",
    listOf(
        v("A", "Plate area", AREA, "cm²", metricOnly = true), v("d", "Gap", LENGTH, "mm", metricOnly = true),
        v("ε_r", "Relative permittivity", default = 1.0, presets = relativePermittivities), v("C", "Capacitance", CAPACITANCE), v("V", "Voltage", VOLTAGE),
        v("E", "Field in the gap", ELECTRIC_FIELD), v("Q", "Charge", CHARGE),
    ),
    listOf(
        product("C = ε₀·ε_r·A/d", "C", "ε_r" to 1, "A" to 1, "d" to -1, k = ELECTRIC_CONSTANT),
        product("E = V/d", "E", "V" to 1, "d" to -1),
        product("Q = C·V", "Q", "C" to 1, "V" to 1),
    ),
    2, "Air breaks down at about 3 kV/mm.",
)

private val magneticForce = FormulaSet(
    "magneticforce", "Force in a magnetic field",
    listOf(
        v("B", "Magnetic field", MAGNETIC_FIELD), v("I", "Current", CURRENT), v("L", "Length of wire", LENGTH), v("θ", "Angle to the field", ANGLE, "°", default = PI / 2),
        v("F", "Force", FORCE), v("v", "Speed, moving across the field", VELOCITY), v("U", "Voltage it generates", VOLTAGE),
    ),
    listOf(
        relation(
            "F = B·I·L·sin θ",
            "F" to { x -> x("B") * x("I") * x("L") * sin(x("θ")) }, "B" to { x -> x("F") / (x("I") * x("L") * sin(x("θ"))) },
            "I" to { x -> x("F") / (x("B") * x("L") * sin(x("θ"))) }, "L" to { x -> x("F") / (x("B") * x("I") * sin(x("θ"))) },
            "θ" to { x -> asin(x("F") / (x("B") * x("I") * x("L"))) },
        ),
        product("U = B·L·v", "U", "B" to 1, "L" to 1, "v" to 1),
    ),
    3,
)

private val solenoid = FormulaSet(
    "solenoid", "Field of a wire and a coil",
    listOf(
        v("I", "Current", CURRENT), v("r", "Distance from a straight wire", LENGTH), v("B_w", "Field of the wire", MAGNETIC_FIELD),
        v("N", "Turns on the coil"), v("l", "Length of the coil", LENGTH, "cm"), v("µ_r", "Relative permeability", default = 1.0, presets = listOf(Preset("Air", 1.0), Preset("Ferrite", 2000.0), Preset("Iron", 5000.0))),
        v("B", "Field in the coil", MAGNETIC_FIELD), v("A", "Cross-section", AREA, "cm²", metricOnly = true), v("L", "Inductance", INDUCTANCE),
    ),
    listOf(
        product("B_w = µ₀·I/(2π·r)", "B_w", "I" to 1, "r" to -1, k = MAGNETIC_CONSTANT / (2 * PI)),
        product("B = µ₀·µ_r·N·I/l", "B", "µ_r" to 1, "N" to 1, "I" to 1, "l" to -1, k = MAGNETIC_CONSTANT),
        product("L = µ₀·µ_r·N²·A/l", "L", "µ_r" to 1, "N" to 2, "A" to 1, "l" to -1, k = MAGNETIC_CONSTANT),
    ),
    2, "A coil much longer than it is wide, below saturation.",
)

private val induction = FormulaSet(
    "faraday", "Faraday's law",
    listOf(
        v("N", "Turns", default = 1.0), v("ΔB", "Change in the field", MAGNETIC_FIELD), v("A", "Area", AREA, "cm²", metricOnly = true), v("ΔΦ", "Change in flux", MAGNETIC_FLUX),
        v("Δt", "Over a time of", TIME), v("U", "Voltage", VOLTAGE),
    ),
    listOf(product("ΔΦ = ΔB·A", "ΔΦ", "ΔB" to 1, "A" to 1), product("U = N·ΔΦ/Δt", "U", "N" to 1, "ΔΦ" to 1, "Δt" to -1)),
    3,
)

private val PROTON_MASS = 1.67262192595e-27
private val particles = listOf(Preset("Electron", ELECTRON_MASS), Preset("Proton", PROTON_MASS), Preset("Neutron", 1.67492750056e-27), Preset("Alpha", 6.6446573450e-27))

private val cyclotron = FormulaSet(
    "cyclotron", "Charge circling in a field",
    listOf(
        v("m", "Mass", MASS, presets = particles, metricOnly = true), v("q", "Charge", CHARGE, "C", default = ELEMENTARY_CHARGE), v("B", "Magnetic field", MAGNETIC_FIELD),
        v("v", "Speed", VELOCITY), v("r", "Radius", LENGTH), v("f", "Turns per second", FREQUENCY),
    ),
    listOf(
        product("r = m·v/(q·B)", "r", "m" to 1, "v" to 1, "q" to -1, "B" to -1),
        product("f = q·B/(2π·m)", "f", "q" to 1, "B" to 1, "m" to -1, k = 1 / (2 * PI)),
    ),
    3, "Slow enough for relativity not to matter.",
)

val fields = FormulaGroup("fields", "Electricity & magnetism", listOf(coulomb, pointCharge, plates, magneticForce, solenoid, induction, cyclotron))

private val photon = FormulaSet(
    "photon", "Photon",
    listOf(
        v("λ", "Wavelength", LENGTH, "nm", metricOnly = true, presets = listOf(Preset("Red", 650e-9), Preset("Green", 532e-9), Preset("Blue", 450e-9), Preset("Wi-Fi", LIGHT_SPEED / 2.45e9), Preset("X-ray", 0.154e-9))),
        v("f", "Frequency", FREQUENCY), v("E", "Energy", ENERGY, "eV"), v("p", "Momentum", MOMENTUM),
    ),
    listOf(
        product("f = c/λ", "f", "λ" to -1, k = LIGHT_SPEED),
        product("E = h·f", "E", "f" to 1, k = PLANCK),
        product("p = h/λ", "p", "λ" to -1, k = PLANCK),
    ),
    1,
)

private val photoelectric = FormulaSet(
    "photoelectric", "Photoelectric effect",
    listOf(
        v("λ", "Wavelength of the light", LENGTH, "nm", metricOnly = true), v("E", "Photon energy", ENERGY, "eV"),
        v("W", "Work function", ENERGY, "eV", presets = listOf(Preset("Caesium", 1.95), Preset("Sodium", 2.36), Preset("Zinc", 3.63), Preset("Copper", 4.53), Preset("Platinum", 5.12)).map { Preset(it.name, it.si * ELEMENTARY_CHARGE) }),
        v("E_k", "Fastest electrons", ENERGY, "eV"), v("U", "Stopping voltage", VOLTAGE), v("λ₀", "Longest wavelength that works", LENGTH, "nm", metricOnly = true),
    ),
    listOf(
        product("E = h·c/λ", "E", "λ" to -1, k = PLANCK * LIGHT_SPEED),
        relation(
            "E_k = E − W",
            "E_k" to { x -> (x("E") - x("W")).takeIf { it >= 0 } ?: Double.NaN }, "E" to { x -> x("E_k") + x("W") }, "W" to { x -> x("E") - x("E_k") },
        ),
        product("U = E_k/e", "U", "E_k" to 1, k = 1 / ELEMENTARY_CHARGE),
        product("λ₀ = h·c/W", "λ₀", "W" to -1, k = PLANCK * LIGHT_SPEED),
    ),
    2, "No electrons come out when the photon has less energy than the work function.",
)

private val deBroglie = FormulaSet(
    "debroglie", "Matter waves",
    listOf(
        v("m", "Mass", MASS, presets = particles, metricOnly = true), v("v", "Speed", VELOCITY), v("p", "Momentum", MOMENTUM), v("λ", "Wavelength", LENGTH),
    ),
    listOf(product("p = m·v", "p", "m" to 1, "v" to 1), product("λ = h/p", "λ", "p" to -1, k = PLANCK)),
    2, "Slow enough for relativity not to matter.",
)

private val relativity = FormulaSet(
    "relativity", "Special relativity",
    listOf(
        v("v", "Speed", VELOCITY, "c", metricOnly = true), v("γ", "Lorentz factor"), v("t₀", "Time on board", TIME), v("t", "Time at rest", TIME),
        v("L₀", "Length at rest", LENGTH), v("L", "Length seen moving", LENGTH), v("m", "Mass", MASS), v("E₀", "Rest energy", ENERGY), v("E_k", "Kinetic energy", ENERGY),
    ),
    listOf(
        relation(
            "γ = 1/√(1 − v²/c²)",
            "γ" to { x -> 1 / sqrt((1 - x("v") / LIGHT_SPEED) * (1 + x("v") / LIGHT_SPEED)) },
            "v" to { x -> LIGHT_SPEED * sqrt((x("γ") - 1) * (x("γ") + 1)) / x("γ") },
        ),
        product("t = γ·t₀", "t", "γ" to 1, "t₀" to 1),
        product("L = L₀/γ", "L", "L₀" to 1, "γ" to -1),
        product("E₀ = m·c²", "E₀", "m" to 1, k = LIGHT_SPEED * LIGHT_SPEED),
        relation(
            "E_k = (γ − 1)·E₀",
            "E_k" to { x -> (x("γ") - 1) * x("E₀") }, "γ" to { x -> 1 + x("E_k") / x("E₀") }, "E₀" to { x -> x("E_k") / (x("γ") - 1) },
        ),
    ),
    1,
)

private const val YEAR = 31557600.0

private val decay = FormulaSet(
    "decay", "Radioactive decay",
    listOf(
        v(
            "T_½", "Half-life", TIME,
            // NUBASE2020
            presets = listOf(
                Preset("Tc-99m", 6.0072 * 3600), Preset("I-131", 8.0249 * 86400), Preset("Co-60", 5.2712 * YEAR), Preset("Sr-90", 28.91 * YEAR), Preset("Cs-137", 30.04 * YEAR),
                Preset("C-14", 5700 * YEAR), Preset("U-238", 4.463e9 * YEAR),
            ),
        ),
        v("t", "Time gone by", TIME), v("p", "Left", RATIO, "%"), v("N₀", "Amount or activity at the start"), v("N", "Amount or activity now"),
        v("τ", "Mean life", TIME),
    ),
    listOf(
        relation(
            "p = 2^(−t/T_½)",
            "p" to { x -> exp(-ln(2.0) * x("t") / x("T_½")) }, "t" to { x -> -x("T_½") * ln(x("p")) / ln(2.0) }, "T_½" to { x -> -ln(2.0) * x("t") / ln(x("p")) },
        ),
        product("N = N₀·p", "N", "N₀" to 1, "p" to 1),
        product("τ = T_½/ln 2", "τ", "T_½" to 1, k = 1 / ln(2.0)),
    ),
    2,
)

private val blackBody = FormulaSet(
    "blackbody", "Glow of a hot body",
    listOf(
        v("T", "Temperature", TEMPERATURE, "K", metricOnly = true, presets = listOf(Preset("Skin", 306.0), Preset("Candle", 1900.0), Preset("Halogen lamp", 3200.0), Preset("Sun", 5772.0), Preset("Sirius", 9940.0))),
        v("λ_max", "Brightest wavelength", LENGTH), v("M", "Power radiated per area", INTENSITY),
    ),
    listOf(
        product("λ_max = b/T", "λ_max", "T" to -1, k = 2.897771955e-3),
        product("M = σ·T⁴", "M", "T" to 4, k = STEFAN_BOLTZMANN),
    ),
    1, "Wien's law and the Stefan–Boltzmann law.",
)

private val hydrogen = FormulaSet(
    "hydrogen", "Hydrogen lines",
    listOf(v("n₁", "Lower level", default = 2.0, presets = listOf(Preset("Lyman", 1.0), Preset("Balmer", 2.0), Preset("Paschen", 3.0))), v("n₂", "Upper level"), v("λ", "Wavelength", LENGTH, "nm", metricOnly = true), v("E", "Photon energy", ENERGY, "eV")),
    listOf(
        // The Rydberg constant for hydrogen: R∞ less the correction for the moving proton.
        run {
            val rydberg = 10973731.568157 / (1 + ELECTRON_MASS / PROTON_MASS)
            relation(
                "1/λ = R_H·(1/n₁² − 1/n₂²)", setOf("n₁"),
                "λ" to { x -> 1 / (rydberg * (1 / (x("n₁") * x("n₁")) - 1 / (x("n₂") * x("n₂")))) },
                "n₂" to { x -> 1 / sqrt(1 / (x("n₁") * x("n₁")) - 1 / (x("λ") * rydberg)) },
            )
        },
        product("E = h·c/λ", "E", "λ" to -1, k = PLANCK * LIGHT_SPEED),
    ),
    1, "Wavelengths in vacuum.",
)

val modern = FormulaGroup("modern", "Modern physics", listOf(photon, photoelectric, deBroglie, relativity, decay, blackBody, hydrogen))
