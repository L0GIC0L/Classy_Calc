package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.Variable
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.reciprocals
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.asin
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private val waveSpeeds = listOf(Preset("Sound in air", 343.0), Preset("Sound in water", 1482.0), Preset("Light", LIGHT_SPEED))

private val waves = FormulaSet(
    id = "waves",
    title = "Waves",
    variables = listOf(
        Variable("f", "f", "Frequency", FREQUENCY, "Hz"),
        Variable("lambda", "λ", "Wavelength", LENGTH, "m"),
        Variable("v", "v", "Wave speed", VELOCITY, "m/s", presets = waveSpeeds),
        Variable("T", "T", "Period", TIME, "s"),
    ),
    relations = listOf(
        product("v = f·λ", "v", "f" to 1, "lambda" to 1),
        product("T = 1/f", "T", "f" to -1),
    ),
    inputsNeeded = 2,
)

private val soundSpeed = FormulaSet(
    "soundspeed", "Speed of sound in air",
    listOf(v("T", "Air temperature", TEMPERATURE, "°C"), v("c", "Speed of sound", VELOCITY), v("t", "Delay, flash to thunder", TIME), v("d", "Distance to the storm", LENGTH)),
    listOf(product("c = 331.3·√(T/273.15 K)", "c", "T" to 0.5, k = 331.3 / sqrt(273.15)), product("d = c·t", "d", "c" to 1, "t" to 1)),
    1, "Dry air. T is the absolute temperature.",
)

private val soundLevel = FormulaSet(
    "soundlevel", "Sound level and distance",
    listOf(
        v("L₁", "Level near the source", DECIBEL), v("r₁", "At a distance of", LENGTH, default = 1.0), v("r₂", "Further away, at", LENGTH), v("L₂", "Level there", DECIBEL),
        v("n", "Number of equal sources", default = 1.0), v("L_n", "Level of them all, near", DECIBEL),
    ),
    listOf(
        relation(
            "L₂ = L₁ − 20·log(r₂/r₁)",
            "L₂" to { x -> x("L₁") - 20 * log10(x("r₂") / x("r₁")) }, "L₁" to { x -> x("L₂") + 20 * log10(x("r₂") / x("r₁")) },
            "r₂" to { x -> x("r₁") * 10.0.pow((x("L₁") - x("L₂")) / 20) }, "r₁" to { x -> x("r₂") / 10.0.pow((x("L₁") - x("L₂")) / 20) },
        ),
        relation(
            "L_n = L₁ + 10·log n",
            "L_n" to { x -> x("L₁") + 10 * log10(x("n")) }, "n" to { x -> 10.0.pow((x("L_n") - x("L₁")) / 10) }, "L₁" to { x -> x("L_n") - 10 * log10(x("n")) },
        ),
    ),
    2, "In the open, from a small source: 6 dB less for each doubling of the distance.",
)

private val doppler = FormulaSet(
    "doppler", "Doppler effect",
    listOf(
        v("f", "Frequency of the source", FREQUENCY), v("c", "Speed of the wave", VELOCITY, default = 343.0, presets = waveSpeeds.take(2)),
        v("v_s", "Source, towards you", VELOCITY, default = 0.0), v("v_r", "You, towards the source", VELOCITY, default = 0.0), v("f′", "Frequency you hear", FREQUENCY),
    ),
    listOf(
        relation(
            "f′ = f·(c + v_r)/(c − v_s)", setOf("c"),
            "f′" to { x -> x("f") * (x("c") + x("v_r")) / (x("c") - x("v_s")) }, "f" to { x -> x("f′") * (x("c") - x("v_s")) / (x("c") + x("v_r")) },
            "v_s" to { x -> x("c") - x("f") * (x("c") + x("v_r")) / x("f′") }, "v_r" to { x -> x("f′") * (x("c") - x("v_s")) / x("f") - x("c") },
        ),
    ),
    2, "Moving apart is negative.",
)

private val string = FormulaSet(
    "string", "Vibrating string",
    listOf(
        v("L", "Length", LENGTH, "cm"), v("F", "Tension", FORCE), v("µ", "Mass per length", LINEAR_DENSITY, "g/m", metricOnly = true), v("v", "Wave speed on it", VELOCITY),
        v("n", "Harmonic", default = 1.0), v("f", "Frequency", FREQUENCY),
    ),
    listOf(
        product("v = √(F/µ)", "v", "F" to 0.5, "µ" to -0.5),
        product("f = n·v/(2L)", "f", "n" to 1, "v" to 1, "L" to -1, k = 0.5),
    ),
    3,
)

private val indices = listOf(Preset("Air", 1.000293), Preset("Water", 1.333), Preset("Glass", 1.52), Preset("Diamond", 2.417))

private val snell = FormulaSet(
    "snell", "Refraction",
    listOf(
        v("n₁", "Index it comes from", default = 1.000293, presets = indices), v("θ₁", "Angle it comes in at", ANGLE, "°"), v("n₂", "Index it goes into", presets = indices),
        v("θ₂", "Angle it goes on at", ANGLE, "°"), v("θ_c", "Critical angle", ANGLE, "°"),
    ),
    listOf(
        relation(
            "n₁·sin θ₁ = n₂·sin θ₂",
            "θ₂" to { x -> asin(x("n₁") * sin(x("θ₁")) / x("n₂")) }, "θ₁" to { x -> asin(x("n₂") * sin(x("θ₂")) / x("n₁")) },
            "n₂" to { x -> x("n₁") * sin(x("θ₁")) / sin(x("θ₂")) }, "n₁" to { x -> x("n₂") * sin(x("θ₂")) / sin(x("θ₁")) },
        ),
        relation("θ_c = asin(n₂/n₁)", setOf("n₁", "n₂"), "θ_c" to { x -> asin(x("n₂") / x("n₁")) }),
    ),
    2, "Angles are from the perpendicular. There is a critical angle only when going into a lower index.",
)

private val lens = FormulaSet(
    "lens", "Thin lens and mirror",
    listOf(
        v("f", "Focal length", LENGTH, "mm", metricOnly = true), v("d_o", "Object distance", LENGTH), v("d_i", "Image distance", LENGTH), v("m", "Magnification"),
        v("h_o", "Object height", LENGTH, "cm"), v("h_i", "Image height", LENGTH, "cm"),
    ),
    listOf(
        reciprocals("1/f = 1/d_o + 1/d_i", "f", "d_o", "d_i"),
        product("m = −d_i/d_o", "m", "d_i" to 1, "d_o" to -1, k = -1.0),
        product("h_i = m·h_o", "h_i", "m" to 1, "h_o" to 1),
    ),
    2, "A negative image distance is a virtual image, a negative magnification an upside-down one.",
)

private val grating = FormulaSet(
    "grating", "Diffraction grating",
    listOf(
        v("d", "Spacing of the lines", LENGTH, "µm", presets = listOf(Preset("300 per mm", 1e-3 / 300), Preset("600 per mm", 1e-3 / 600), Preset("CD", 1.6e-6), Preset("DVD", 0.74e-6)), metricOnly = true),
        v("n", "Order", default = 1.0), v("λ", "Wavelength", LENGTH, "nm", metricOnly = true), v("θ", "Angle", ANGLE, "°"),
    ),
    listOf(
        relation(
            "d·sin θ = n·λ",
            "θ" to { x -> asin(x("n") * x("λ") / x("d")) }, "λ" to { x -> x("d") * sin(x("θ")) / x("n") }, "d" to { x -> x("n") * x("λ") / sin(x("θ")) },
            "n" to { x -> x("d") * sin(x("θ")) / x("λ") },
        ),
    ),
    2,
)

val light = FormulaGroup("light", "Waves & light", listOf(waves, soundSpeed, soundLevel, doppler, string, snell, lens, grating))
