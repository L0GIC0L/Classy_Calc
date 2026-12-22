package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.Values
import com.l0gic0l.casiocalc.math.tools.Variable
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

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
        Variable("g", "g", "Gravity", ACCELERATION, "m/s²", default = STANDARD_GRAVITY, presets = gravities),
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
        Variable("g", "g", "Gravity", ACCELERATION, "m/s²", default = STANDARD_GRAVITY, presets = gravities),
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
        Variable("g", "g", "Gravity", ACCELERATION, "m/s²", default = STANDARD_GRAVITY, presets = gravities),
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

private val gravity = FormulaSet(
    id = "gravity",
    title = "Gravitation and orbits",
    variables = listOf(
        Variable("M", "M", "Central mass", MASS, "kg", presets = bodyMasses),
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

private val circular = FormulaSet(
    "circular", "Circular motion",
    listOf(
        v("r", "Radius", LENGTH), v("ω", "Angular speed", ANGULAR_SPEED), v("v", "Speed", VELOCITY), v("T", "Time for one turn", TIME),
        v("a", "Acceleration to the centre", ACCELERATION), v("m", "Mass", MASS), v("F", "Force to the centre", FORCE),
    ),
    listOf(
        product("v = ω·r", "v", "ω" to 1, "r" to 1),
        product("T = 2π/ω", "T", "ω" to -1, k = 2 * PI),
        product("a = v²/r", "a", "v" to 2, "r" to -1),
        product("F = m·a", "F", "m" to 1, "a" to 1),
    ),
    2,
)

private val slope = FormulaSet(
    "slope", "Friction and slopes",
    listOf(
        v("m", "Mass", MASS), v("θ", "Slope", ANGLE, "°"),
        v(
            "µ", "Friction coefficient",
            presets = listOf(Preset("Ice", 0.03), Preset("Wood on wood", 0.3), Preset("Steel on steel", 0.6), Preset("Tyre, wet road", 0.5), Preset("Tyre, dry road", 0.8)),
        ),
        v("g", "Gravity", ACCELERATION, default = STANDARD_GRAVITY, presets = gravities), v("N", "Force on the surface", FORCE),
        v("F_p", "Pull down the slope", FORCE), v("F_f", "Friction when sliding", FORCE), v("a", "Acceleration down the slope", ACCELERATION),
        v("θ_s", "Steepest slope that holds", ANGLE, "°"),
    ),
    listOf(
        relation(
            "N = m·g·cos θ", setOf("g", "θ"),
            "N" to { x -> x("m") * x("g") * cos(x("θ")) }, "m" to { x -> x("N") / (x("g") * cos(x("θ"))) },
        ),
        relation(
            "F_p = m·g·sin θ", setOf("g"),
            "F_p" to { x -> x("m") * x("g") * sin(x("θ")) }, "m" to { x -> x("F_p") / (x("g") * sin(x("θ"))) },
            "θ" to { x -> asin(x("F_p") / (x("m") * x("g"))) },
        ),
        product("F_f = µ·N", "F_f", "µ" to 1, "N" to 1),
        relation(
            "a = g·(sin θ − µ·cos θ)", setOf("g", "θ"),
            "a" to { x -> x("g") * (sin(x("θ")) - x("µ") * cos(x("θ"))) }, "µ" to { x -> (sin(x("θ")) - x("a") / x("g")) / cos(x("θ")) },
        ),
        relation("θ_s = atan µ", "θ_s" to { x -> atan(x("µ")) }, "µ" to { x -> tan(x("θ_s")) }),
    ),
    3, "A negative acceleration means friction wins: it slows down, or stays put.",
)

private val collision = FormulaSet(
    "collision", "Collision in a line",
    listOf(
        v("m₁", "First mass", MASS), v("u₁", "Its velocity before", VELOCITY), v("m₂", "Second mass", MASS), v("u₂", "Its velocity before", VELOCITY, default = 0.0),
        v("e", "Bounciness", default = 1.0, presets = listOf(Preset("Elastic", 1.0), Preset("Steel balls", 0.9), Preset("Tennis ball", 0.75), Preset("Stick together", 0.0))),
        v("v₁", "First, after", VELOCITY), v("v₂", "Second, after", VELOCITY), v("ΔE", "Kinetic energy lost", ENERGY),
    ),
    run {
        val before = setOf("m₁", "m₂", "u₁", "u₂", "e")
        fun momentum(x: Values) = x("m₁") * x("u₁") + x("m₂") * x("u₂")
        listOf(
            relation(
                "v₁ = (m₁u₁ + m₂u₂ + m₂·e·(u₂ − u₁))/(m₁ + m₂)", before,
                "v₁" to { x -> (momentum(x) + x("m₂") * x("e") * (x("u₂") - x("u₁"))) / (x("m₁") + x("m₂")) },
            ),
            relation(
                "v₂ = (m₁u₁ + m₂u₂ + m₁·e·(u₁ − u₂))/(m₁ + m₂)", before,
                "v₂" to { x -> (momentum(x) + x("m₁") * x("e") * (x("u₁") - x("u₂"))) / (x("m₁") + x("m₂")) },
            ),
            relation(
                "ΔE = ½·m₁m₂/(m₁ + m₂)·(1 − e²)·(u₁ − u₂)²", before,
                "ΔE" to { x ->
                    0.5 * x("m₁") * x("m₂") / (x("m₁") + x("m₂")) * (1 - x("e") * x("e")) * (x("u₁") - x("u₂")).let { it * it }
                },
            ),
        )
    },
    3, "Velocities one way are positive, the other way negative.",
)

private val spring = FormulaSet(
    "spring", "Spring and mass",
    listOf(
        v("k", "Stiffness", STIFFNESS), v("x", "Stretch", LENGTH, "cm"), v("F", "Force", FORCE), v("E", "Stored energy", ENERGY),
        v("m", "Mass", MASS), v("T", "Period of the bounce", TIME), v("f", "Frequency", FREQUENCY),
    ),
    listOf(
        product("F = k·x", "F", "k" to 1, "x" to 1),
        product("E = ½·k·x²", "E", "k" to 1, "x" to 2, k = 0.5),
        product("T = 2π·√(m/k)", "T", "m" to 0.5, "k" to -0.5, k = 2 * PI),
        product("f = 1/T", "f", "T" to -1),
    ),
    2,
)

private val rotation = FormulaSet(
    "rotation", "Torque and rotation",
    listOf(
        v("F", "Force", FORCE), v("r", "Lever arm", LENGTH), v("T", "Torque", TORQUE), v("I", "Moment of inertia", INERTIA),
        v("α", "Angular acceleration", ANGULAR_ACCELERATION), v("ω", "Angular speed", ANGULAR_SPEED), v("E", "Energy of rotation", ENERGY), v("P", "Power", POWER),
    ),
    listOf(
        product("T = F·r", "T", "F" to 1, "r" to 1),
        product("T = I·α", "T", "I" to 1, "α" to 1),
        product("E = ½·I·ω²", "E", "I" to 1, "ω" to 2, k = 0.5),
        product("P = T·ω", "P", "T" to 1, "ω" to 1),
    ),
    2, "The force at a right angle to the arm.",
)

private val stiffness = listOf(
    Preset("Steel", 200e9), Preset("Aluminium", 69e9), Preset("Copper", 117e9), Preset("Titanium", 110e9), Preset("Glass", 70e9), Preset("Oak", 11e9), Preset("ABS", 2.3e9),
)

private val stress = FormulaSet(
    "stress", "Stress and strain",
    listOf(
        v("F", "Force", FORCE), v("A", "Cross-section", AREA, "mm²"), v("σ", "Stress", PRESSURE, "MPa"), v("E", "Young's modulus", PRESSURE, "GPa", metricOnly = true, presets = stiffness),
        v("ε", "Strain", RATIO, "%"), v("L", "Length", LENGTH), v("ΔL", "Stretch", LENGTH, "mm"),
    ),
    listOf(
        product("σ = F/A", "σ", "F" to 1, "A" to -1),
        product("σ = E·ε", "σ", "E" to 1, "ε" to 1),
        product("ΔL = ε·L", "ΔL", "ε" to 1, "L" to 1),
    ),
    3,
)

private val beam = FormulaSet(
    "beam", "Beam deflection",
    listOf(
        v(
            "k", "How it is held and loaded",
            presets = listOf(
                Preset("Two ends, load in the middle", 1.0 / 48), Preset("Two ends, spread load", 5.0 / 384),
                Preset("One end, load at the tip", 1.0 / 3), Preset("One end, spread load", 1.0 / 8),
            ),
        ),
        v("F", "Total load", FORCE), v("L", "Length", LENGTH), v("b", "Width", LENGTH, "mm"), v("h", "Depth", LENGTH, "mm"),
        v("I", "Second moment of area", SECOND_MOMENT, "cm⁴"), v("E", "Young's modulus", PRESSURE, "GPa", metricOnly = true, presets = stiffness),
        v("δ", "Greatest deflection", LENGTH, "mm"),
    ),
    listOf(
        product("I = b·h³/12", "I", "b" to 1, "h" to 3, k = 1.0 / 12),
        product("δ = k·F·L³/(E·I)", "δ", "k" to 1, "F" to 1, "L" to 3, "E" to -1, "I" to -1),
    ),
    6, "A rectangular section. For any other shape enter its second moment of area.",
)

val physics = FormulaGroup(
    id = "physics",
    title = "Physics",
    sets = listOf(kinematics, projectile, circular, force, slope, collision, energy, spring, pendulum, rotation, gravity, stress, beam),
)
