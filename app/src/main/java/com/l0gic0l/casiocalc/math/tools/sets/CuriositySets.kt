package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.acosh
import kotlin.math.atanh
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tanh

/* Sums nobody needs and everybody wonders about. */

private const val YEAR = 365.25 * 86400
private const val LIGHT_YEAR = LIGHT_SPEED * YEAR
private const val GRAVITATIONAL_CONSTANT = 6.6743e-11

private val pizza = FormulaSet(
    "pizza", "Two small pizzas or one large?",
    listOf(
        v("d", "Small pizza, across", LENGTH, "cm"), v("n", "How many of them", default = 2.0), v("D", "Large pizza, across", LENGTH, "cm"),
        v("R", "The large one is this many times as much"),
    ),
    listOf(product("R = D²/(n·d²)", "R", "D" to 2, "n" to -1, "d" to -2)),
    2, "Above 1, the large one is more pizza.",
)

private val dogYears = FormulaSet(
    "dogyears", "Dog years",
    listOf(v("a", "The dog's age", TIME, "yr"), v("h", "The same in a person", TIME, "yr")),
    listOf(
        relation(
            "h = 16·ln(a) + 31, in years",
            "h" to { x -> (16 * ln(x("a") / YEAR) + 31).takeIf { it >= 0 }?.times(YEAR) ?: Double.NaN }, "a" to { x -> exp((x("h") / YEAR - 31) / 16) * YEAR },
        ),
    ),
    1, "From how DNA changes with age in Labradors (Wang and others, 2020). Small breeds live longer.",
)

private val thunder = FormulaSet(
    "thunder", "How far away is the storm?",
    listOf(v("t", "From flash to thunder", TIME, "s"), v("T", "Air temperature", TEMPERATURE, "°C", default = 293.15), v("d", "Distance", LENGTH, "km")),
    listOf(product("d = 331.3·√(T/273.15)·t", "d", "T" to 0.5, "t" to 1, k = 331.3 / sqrt(273.15))),
    1, "Lightning can strike well ahead of the rain: if you can hear it, go indoors.",
)

private val well = FormulaSet(
    "well", "How deep is the well?",
    listOf(v("t", "From letting go to the splash", TIME, "s"), v("c", "Speed of sound", VELOCITY, "m/s", default = 343.2), v("h", "Depth", LENGTH)),
    listOf(
        relation(
            "t = √(2·h/g) + h/c",
            "t" to { x -> sqrt(2 * x("h") / STANDARD_GRAVITY) + x("h") / x("c") },
            // A quadratic in √h.
            "h" to { x -> (2 / STANDARD_GRAVITY).let { k -> x("c") / 2 * (sqrt(k + 4 * x("t") / x("c")) - sqrt(k)) }.pow(2) },
            "c" to { x -> (x("h") / (x("t") - sqrt(2 * x("h") / STANDARD_GRAVITY))).takeIf { it > 0 } ?: Double.NaN },
        ),
    ),
    1, "The time the sound takes to come back up is allowed for; the air's drag on the stone is not, so deep wells come out too deep.",
)

private val folding = FormulaSet(
    "folding", "Folding paper",
    listOf(
        v("t", "Paper", LENGTH, "mm", default = 1e-4), v("n", "Folded in half this many times"),
        v("H", "Thickness", LENGTH, presets = listOf(Preset("Everest", 8848.86), Preset("To the Moon", 3.84399e8), Preset("To the Sun", 1.495978707e11))),
    ),
    listOf(relation("H = t·2ⁿ", "H" to { x -> x("t") * 2.0.pow(x("n")) }, "n" to { x -> log2(x("H") / x("t")) }, "t" to { x -> x("H") / 2.0.pow(x("n")) })),
    1, "Nobody has managed more than 13 folds.",
)

/** The chance that two of [n] people share a birthday, with 365 equally likely days. */
private fun shared(n: Int): Double {
    var none = 1.0
    for (i in 1 until n) none *= (365.0 - i).coerceAtLeast(0.0) / 365
    return 1 - none
}

private fun whole(x: Double, range: IntRange): Int? = x.toInt().takeIf { it.toDouble() == x && it in range }

private val birthdays = FormulaSet(
    "birthdays", "Shared birthdays",
    listOf(v("n", "People in the room"), v("N", "Pairs of people"), v("p", "Chance that two share a birthday", RATIO, "%")),
    listOf(
        relation(
            "p = 1 − 364/365·363/365·…",
            "p" to { x -> whole(x("n"), 1..10_000)?.let(::shared) ?: Double.NaN },
            // The fewest people with at least this chance.
            "n" to { x -> if (x("p") in 0.0..<1.0) generateSequence(1) { it + 1 }.first { shared(it) >= x("p") }.toDouble() else Double.NaN },
        ),
        relation("N = n·(n − 1)/2", "N" to { x -> x("n") * (x("n") - 1) / 2 }, "n" to { x -> (1 + sqrt(1 + 8 * x("N"))) / 2 }),
    ),
    1, "Every day of the year counts the same, and 29 February not at all.",
)

private fun choose(n: Int, k: Int): Double = (1..minOf(k, n - k)).fold(1.0) { c, i -> c * (n - i + 1) / i }

private val lottery = FormulaSet(
    "lottery", "Winning the lottery",
    listOf(
        v("n", "Numbers to choose from"), v("k", "Numbers on a ticket"), v("m", "Tickets a week", default = 1.0), v("N", "Different tickets there are"),
        v("p", "Chance each week", RATIO, "%"), v("y", "Years of playing for an even chance", TIME, "yr"),
    ),
    listOf(
        relation(
            "N = n!/(k!·(n − k)!)", setOf("n", "k"),
            "N" to { x -> whole(x("n"), 1..1000)?.let { n -> whole(x("k"), 0..n)?.let { k -> choose(n, k) } } ?: Double.NaN },
        ),
        product("p = m/N", "p", "m" to 1, "N" to -1),
        relation("y = ln ½/ln(1 − p) weeks", setOf("p"), "y" to { x -> if (x("p") in 0.0..<1.0) ln(0.5) / kotlin.math.ln1p(-x("p")) * 7 * 86400 else Double.NaN }),
    ),
    2, "For all the numbers right, in any order. A bonus ball makes it rarer still.",
)

private val rope = FormulaSet(
    "rope", "A rope round the Earth",
    listOf(v("R", "Radius of the ball", LENGTH, "km", default = 6.371e6), v("L", "Rope that fits it exactly", LENGTH, "km"), v("Δ", "Rope added", LENGTH), v("h", "Gap, all the way round", LENGTH, "cm")),
    listOf(product("L = 2π·R", "L", "R" to 1, k = 2 * PI), product("h = Δ/(2π)", "h", "Δ" to 1, k = 1 / (2 * PI))),
    1, "One metre more lifts the rope 16 cm off the ground everywhere, whatever the size of the ball.",
)

private val balloons = FormulaSet(
    "balloons", "Carried off by balloons",
    listOf(
        v("d", "Balloon, across", LENGTH, "cm", default = 0.28), v("b", "The balloon itself weighs", MASS, "g", default = 3e-3), v("l", "Each one lifts", MASS, "g"),
        v("m", "To lift", MASS, presets = listOf(Preset("Cat", 4.5), Preset("Child", 25.0), Preset("Adult", 75.0), Preset("House", 45_000.0))), v("n", "Balloons"),
    ),
    listOf(
        // Air less helium at 20 °C and 1 atm, by the ideal gas law.
        relation(
            "l = (ρ_air − ρ_He)·π·d³/6 − b",
            "l" to { x -> (1.204 - 0.1664) * PI * x("d").pow(3) / 6 - x("b") }, "b" to { x -> (1.204 - 0.1664) * PI * x("d").pow(3) / 6 - x("l") },
            "d" to { x -> ((x("l") + x("b")) * 6 / (PI * (1.204 - 0.1664))).pow(1.0 / 3) },
        ),
        product("n = m/l", "n", "m" to 1, "l" to -1),
    ),
    1, "Helium at 20 °C, in party balloons of 28 cm or 11 inches. For wondering about, not for trying.",
)

private val shadow = FormulaSet(
    "shadow", "Height from a shadow",
    listOf(v("h", "A stick's height", LENGTH), v("s", "The stick's shadow", LENGTH), v("S", "The tree's shadow", LENGTH), v("H", "The tree's height", LENGTH)),
    listOf(product("H = h·S/s", "H", "h" to 1, "S" to 1, "s" to -1)),
    3, "Measure both shadows on level ground at the same time.",
)

private val drake = FormulaSet(
    "drake", "Is anybody out there?",
    listOf(
        v("R", "New stars a year in the Milky Way", default = 1.0), v("f_p", "Of them with planets", RATIO, "%", default = 0.2), v("n_e", "Planets fit for life, for each", default = 1.0),
        v("f_l", "Of them where life begins", RATIO, "%", default = 1.0), v("f_i", "Of them where it turns clever", RATIO, "%", default = 1.0), v("f_c", "Of them that send signals", RATIO, "%", default = 0.1),
        v("L", "Years they go on sending", presets = listOf(Preset("Us, so far", 130.0), Preset("1000", 1e3), Preset("A million", 1e6))), v("N", "Civilisations to hear from now"),
    ),
    listOf(product("N = R·f_p·n_e·f_l·f_i·f_c·L", "N", "R" to 1, "f_p" to 1, "n_e" to 1, "f_l" to 1, "f_i" to 1, "f_c" to 1, "L" to 1)),
    1, "Drake's equation. The values filled in are the cautious guesses made in 1961; the bold ones came to 50 million.",
)

private val impact = FormulaSet(
    "impact", "Asteroid impact",
    listOf(
        v("d", "Across", LENGTH, "m", presets = listOf(Preset("Chelyabinsk", 19.8), Preset("Tunguska", 60.0), Preset("End of the dinosaurs", 1e4))),
        v("ρ", "Density", DENSITY, default = 3000.0, presets = listOf(Preset("Stone", 3000.0), Preset("Iron", 7800.0), Preset("Comet", 600.0))), v("v", "Speed", VELOCITY, "km/s", default = 20e3),
        v("m", "Mass", MASS, "t"), v("E", "Energy", ENERGY), v("M", "In megatons of TNT"),
    ),
    listOf(
        product("m = ρ·π·d³/6", "m", "ρ" to 1, "d" to 3, k = PI / 6),
        product("E = ½·m·v²", "E", "m" to 1, "v" to 2, k = 0.5),
        product("M = E/(4.184 PJ)", "M", "E" to 1, k = 1 / 4.184e15),
    ),
    1, "The bomb on Hiroshima was 0.015 megatons.",
)

private val starFlight = FormulaSet(
    "starflight", "Flying to a star",
    listOf(
        v("d", "Distance in light years", presets = listOf(Preset("Proxima", 4.2465), Preset("Sirius", 8.6), Preset("Vega", 25.0), Preset("Centre of the galaxy", 26_700.0), Preset("Andromeda", 2.5e6))),
        v("a", "Acceleration", ACCELERATION, "g₀", default = STANDARD_GRAVITY), v("t", "Time on board", TIME, "yr"), v("T", "Time on the Earth", TIME, "yr"), v("v", "Top speed", VELOCITY, "c"),
    ),
    listOf(
        relation(
            "t = 2·c/a·arcosh(1 + a·d/(2·c²))", setOf("a"),
            "t" to { x -> 2 * LIGHT_SPEED / x("a") * acosh(1 + x("a") * x("d") * LIGHT_YEAR / (2 * LIGHT_SPEED * LIGHT_SPEED)) },
            "d" to { x -> 2 * LIGHT_SPEED * LIGHT_SPEED / x("a") * (cosh(x("a") * x("t") / (2 * LIGHT_SPEED)) - 1) / LIGHT_YEAR },
        ),
        relation(
            "T = 2·c/a·sinh(a·t/(2·c))", setOf("a"),
            "T" to { x -> 2 * LIGHT_SPEED / x("a") * sinh(x("a") * x("t") / (2 * LIGHT_SPEED)) },
            "t" to { x -> 2 * LIGHT_SPEED / x("a") * kotlin.math.asinh(x("a") * x("T") / (2 * LIGHT_SPEED)) },
        ),
        relation(
            "v = c·tanh(a·t/(2·c))", setOf("a"),
            "v" to { x -> LIGHT_SPEED * tanh(x("a") * x("t") / (2 * LIGHT_SPEED)) }, "t" to { x -> 2 * LIGHT_SPEED / x("a") * atanh(x("v") / LIGHT_SPEED) },
        ),
    ),
    1, "Speeding up for the first half and braking for the second. At one g it feels like home.",
)

private val blackHole = FormulaSet(
    "blackhole", "If it were a black hole",
    listOf(
        v("M", "Mass", MASS, presets = bodyMasses + Preset("Heart of the galaxy", 4.3e6 * 1.98841e30)), v("r", "Radius of no return", LENGTH), v("T", "Temperature", TEMPERATURE, "K", metricOnly = true),
        v("t", "Until it has evaporated", TIME, "yr"),
    ),
    listOf(
        product("r = 2·G·M/c²", "r", "M" to 1, k = 2 * GRAVITATIONAL_CONSTANT / (LIGHT_SPEED * LIGHT_SPEED)),
        product("T = h·c³/(16π²·G·M·k)", "T", "M" to -1, k = PLANCK * LIGHT_SPEED.pow(3) / (16 * PI * PI * GRAVITATIONAL_CONSTANT * BOLTZMANN)),
        product("t = 10 240·π²·G²·M³/(h·c⁴)", "t", "M" to 3, k = 10240 * PI * PI * GRAVITATIONAL_CONSTANT.pow(2) / (PLANCK * LIGHT_SPEED.pow(4))),
    ),
    1, "The Earth would be the size of a marble.",
)

val curiosities = FormulaGroup(
    "curiosities", "Curiosities",
    listOf(pizza, dogYears, thunder, well, folding, birthdays, lottery, shadow, rope, balloons, drake, impact, starFlight, blackHole),
)
