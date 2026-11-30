package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Variable
import com.l0gic0l.casiocalc.math.tools.relation
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cbrt
import kotlin.math.sin
import kotlin.math.sqrt

private const val STANDARD_GRAVITY = 9.80665

/** Newtonian constant of gravitation, CODATA 2018, in m³·kg⁻¹·s⁻². */
private const val G = 6.67430e-11

private val kinematics = FormulaSet(
    id = "kinematics",
    title = "Kinematics",
    variables = listOf(
        Variable("u", "u", "Initial velocity", VELOCITY, "m/s"),
        Variable("v", "v", "Final velocity", VELOCITY, "m/s"),
        Variable("a", "a", "Acceleration", ACCELERATION, "m/s²"),
        Variable("s", "s", "Displacement", LENGTH, "m"),
        Variable("t", "t", "Time", TIME, "s"),
    ),
    relations = listOf(
        relation(
            "v = u + at",
            "v" to { x -> x("u") + x("a") * x("t") }, "u" to { x -> x("v") - x("a") * x("t") },
            "a" to { x -> (x("v") - x("u")) / x("t") }, "t" to { x -> (x("v") - x("u")) / x("a") },
        ),
        relation(
            "s = ut + ½at²",
            "s" to { x -> x("u") * x("t") + 0.5 * x("a") * x("t") * x("t") },
            "u" to { x -> (x("s") - 0.5 * x("a") * x("t") * x("t")) / x("t") },
            "a" to { x -> 2 * (x("s") - x("u") * x("t")) / (x("t") * x("t")) },
            "t" to { x ->
                // The smaller non-negative root of ½a·t² + u·t − s = 0.
                val a = 0.5 * x("a"); val b = x("u"); val c = -x("s")
                val roots = if (a == 0.0) listOf(-c / b) else {
                    val d = b * b - 4 * a * c
                    if (d < 0) emptyList() else listOf((-b - sqrt(d)) / (2 * a), (-b + sqrt(d)) / (2 * a))
                }
                roots.filter { it >= 0 }.minOrNull() ?: Double.NaN
            },
        ),
        relation(
            "v² = u² + 2as",
            "v" to { x -> sqrt(x("u") * x("u") + 2 * x("a") * x("s")) },
            "u" to { x -> sqrt(x("v") * x("v") - 2 * x("a") * x("s")) },
            "a" to { x -> (x("v") * x("v") - x("u") * x("u")) / (2 * x("s")) },
            "s" to { x -> (x("v") * x("v") - x("u") * x("u")) / (2 * x("a")) },
        ),
        relation(
            "s = ½(u + v)t",
            "s" to { x -> 0.5 * (x("u") + x("v")) * x("t") }, "u" to { x -> 2 * x("s") / x("t") - x("v") },
            "v" to { x -> 2 * x("s") / x("t") - x("u") }, "t" to { x -> 2 * x("s") / (x("u") + x("v")) },
        ),
    ),
    inputsNeeded = 3,
    note = "Constant acceleration in a straight line.",
)

private val projectile = FormulaSet(
    id = "projectile",
    title = "Projectile motion",
    variables = listOf(
        Variable("v0", "v₀", "Launch speed", VELOCITY, "m/s"),
        Variable("theta", "θ", "Launch angle", ANGLE, "°"),
        Variable("g", "g", "Gravity", ACCELERATION, "m/s²", default = STANDARD_GRAVITY),
        Variable("R", "R", "Range", LENGTH, "m"),
        Variable("H", "H", "Maximum height", LENGTH, "m"),
        Variable("T", "T", "Time of flight", TIME, "s"),
    ),
    relations = listOf(
        relation(
            "R = v₀²·sin 2θ/g",
            "R" to { x -> x("v0") * x("v0") * sin(2 * x("theta")) / x("g") },
            "v0" to { x -> sqrt(x("R") * x("g") / sin(2 * x("theta"))) },
            // asin gives 0° to 90°, so this is the angle up to 45°; 90° − θ lands at the same range.
            "theta" to { x -> 0.5 * asin(x("R") * x("g") / (x("v0") * x("v0"))) },
            "g" to { x -> x("v0") * x("v0") * sin(2 * x("theta")) / x("R") },
        ),
        relation(
            "H = v₀²·sin²θ/(2g)", setOf("g"),
            "H" to { x -> x("v0") * x("v0") * sin(x("theta")).let { it * it } / (2 * x("g")) },
            "v0" to { x -> sqrt(2 * x("g") * x("H")) / sin(x("theta")) },
            "theta" to { x -> asin(sqrt(2 * x("g") * x("H")) / x("v0")) },
        ),
        relation(
            "T = 2v₀·sin θ/g", setOf("g"),
            "T" to { x -> 2 * x("v0") * sin(x("theta")) / x("g") },
            "v0" to { x -> x("T") * x("g") / (2 * sin(x("theta"))) },
            "theta" to { x -> asin(x("T") * x("g") / (2 * x("v0"))) },
        ),
    ),
    inputsNeeded = 2,
    note = "Level ground, no air resistance. From a range the angle shown is the one up to 45°; " +
        "the other angle with the same range is 90° − θ.",
)

private val pendulum = FormulaSet(
    id = "pendulum",
    title = "Pendulum",
    variables = listOf(
        Variable("L", "L", "Length", LENGTH, "m"),
        Variable("g", "g", "Gravity", ACCELERATION, "m/s²", default = STANDARD_GRAVITY),
        Variable("T", "T", "Period", TIME, "s"),
    ),
    relations = listOf(
        relation(
            "T = 2π√(L/g)",
            "T" to { x -> 2 * PI * sqrt(x("L") / x("g")) },
            "L" to { x -> x("g") * (x("T") / (2 * PI)).let { it * it } },
            "g" to { x -> 4 * PI * PI * x("L") / (x("T") * x("T")) },
        ),
    ),
    inputsNeeded = 1,
    note = "A small swing of a simple pendulum.",
)

private val force = FormulaSet(
    id = "force",
    title = "Force and momentum",
    variables = listOf(
        Variable("m", "m", "Mass", MASS, "kg"),
        Variable("a", "a", "Acceleration", ACCELERATION, "m/s²"),
        Variable("F", "F", "Force", FORCE, "N"),
        Variable("v", "v", "Velocity", VELOCITY, "m/s"),
        Variable("p", "p", "Momentum", MOMENTUM, "kg·m/s"),
        Variable("dt", "Δt", "Time interval", TIME, "s"),
        Variable("J", "J", "Impulse", MOMENTUM, "kg·m/s"),
    ),
    relations = listOf(
        relation(
            "F = m·a",
            "F" to { x -> x("m") * x("a") }, "m" to { x -> x("F") / x("a") }, "a" to { x -> x("F") / x("m") },
        ),
        relation(
            "p = m·v",
            "p" to { x -> x("m") * x("v") }, "m" to { x -> x("p") / x("v") }, "v" to { x -> x("p") / x("m") },
        ),
        relation(
            "J = F·Δt",
            "J" to { x -> x("F") * x("dt") }, "F" to { x -> x("J") / x("dt") }, "dt" to { x -> x("J") / x("F") },
        ),
    ),
    inputsNeeded = 2,
)

private val energy = FormulaSet(
    id = "energy",
    title = "Work and energy",
    variables = listOf(
        Variable("m", "m", "Mass", MASS, "kg"),
        Variable("v", "v", "Velocity", VELOCITY, "m/s"),
        Variable("Ek", "Eₖ", "Kinetic energy", ENERGY, "J"),
        Variable("g", "g", "Gravity", ACCELERATION, "m/s²", default = STANDARD_GRAVITY),
        Variable("h", "h", "Height", LENGTH, "m"),
        Variable("Ep", "Eₚ", "Potential energy", ENERGY, "J"),
        Variable("F", "F", "Force", FORCE, "N"),
        Variable("d", "d", "Distance", LENGTH, "m"),
        Variable("W", "W", "Work", ENERGY, "J"),
        Variable("t", "t", "Time", TIME, "s"),
        Variable("P", "P", "Power", POWER, "W"),
    ),
    relations = listOf(
        relation(
            "Eₖ = ½mv²",
            "Ek" to { x -> 0.5 * x("m") * x("v") * x("v") }, "m" to { x -> 2 * x("Ek") / (x("v") * x("v")) },
            "v" to { x -> sqrt(2 * x("Ek") / x("m")) },
        ),
        relation(
            "Eₚ = m·g·h",
            "Ep" to { x -> x("m") * x("g") * x("h") }, "m" to { x -> x("Ep") / (x("g") * x("h")) },
            "g" to { x -> x("Ep") / (x("m") * x("h")) }, "h" to { x -> x("Ep") / (x("m") * x("g")) },
        ),
        relation(
            "W = F·d",
            "W" to { x -> x("F") * x("d") }, "F" to { x -> x("W") / x("d") }, "d" to { x -> x("W") / x("F") },
        ),
        relation(
            "P = W/t",
            "P" to { x -> x("W") / x("t") }, "W" to { x -> x("P") * x("t") }, "t" to { x -> x("W") / x("P") },
        ),
    ),
    inputsNeeded = 2,
)

private val waves = FormulaSet(
    id = "waves",
    title = "Waves",
    variables = listOf(
        Variable("f", "f", "Frequency", FREQUENCY, "Hz"),
        Variable("lambda", "λ", "Wavelength", LENGTH, "m"),
        Variable("v", "v", "Wave speed", VELOCITY, "m/s"),
        Variable("T", "T", "Period", TIME, "s"),
    ),
    relations = listOf(
        relation(
            "v = f·λ",
            "v" to { x -> x("f") * x("lambda") }, "f" to { x -> x("v") / x("lambda") },
            "lambda" to { x -> x("v") / x("f") },
        ),
        relation("T = 1/f", "T" to { x -> 1 / x("f") }, "f" to { x -> 1 / x("T") }),
    ),
    inputsNeeded = 2,
)

private val gravity = FormulaSet(
    id = "gravity",
    title = "Gravitation and orbits",
    variables = listOf(
        Variable("M", "M", "Central mass", MASS, "kg"),
        Variable("m", "m", "Second mass", MASS, "kg"),
        Variable("r", "r", "Distance from centre", LENGTH, "m"),
        Variable("F", "F", "Attraction", FORCE, "N"),
        Variable("vOrbit", "v_orbit", "Circular orbit speed", VELOCITY, "m/s"),
        Variable("TOrbit", "T_orbit", "Orbital period", TIME, "s"),
        Variable("vEscape", "v_esc", "Escape speed", VELOCITY, "m/s"),
    ),
    relations = listOf(
        relation(
            "F = G·M·m/r²",
            "F" to { x -> G * x("M") * x("m") / (x("r") * x("r")) },
            "M" to { x -> x("F") * x("r") * x("r") / (G * x("m")) },
            "m" to { x -> x("F") * x("r") * x("r") / (G * x("M")) },
            "r" to { x -> sqrt(G * x("M") * x("m") / x("F")) },
        ),
        relation(
            "v_orbit = √(GM/r)",
            "vOrbit" to { x -> sqrt(G * x("M") / x("r")) },
            "M" to { x -> x("vOrbit") * x("vOrbit") * x("r") / G },
            "r" to { x -> G * x("M") / (x("vOrbit") * x("vOrbit")) },
        ),
        relation(
            "T_orbit = 2π√(r³/GM)",
            "TOrbit" to { x -> 2 * PI * sqrt(x("r") * x("r") * x("r") / (G * x("M"))) },
            "M" to { x -> 4 * PI * PI * x("r") * x("r") * x("r") / (G * x("TOrbit") * x("TOrbit")) },
            "r" to { x -> cbrt(G * x("M") * (x("TOrbit") / (2 * PI)).let { it * it }) },
        ),
        relation(
            "v_esc = √(2GM/r)",
            "vEscape" to { x -> sqrt(2 * G * x("M") / x("r")) },
            "M" to { x -> x("vEscape") * x("vEscape") * x("r") / (2 * G) },
            "r" to { x -> 2 * G * x("M") / (x("vEscape") * x("vEscape")) },
        ),
    ),
    inputsNeeded = 2,
    note = "G = 6.67430×10⁻¹¹ m³·kg⁻¹·s⁻² (CODATA 2018).",
)

val physics = FormulaGroup(
    id = "physics",
    title = "Physics",
    sets = listOf(kinematics, projectile, pendulum, force, energy, waves, gravity),
)
