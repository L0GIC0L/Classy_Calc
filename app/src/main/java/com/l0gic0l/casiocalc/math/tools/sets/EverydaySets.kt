package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.atan
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tan

// ---- percentages -----------------------------------------------------------------------------

private val percentOf = FormulaSet(
    "percentof", "Part of a whole",
    listOf(v("p", "Percentage", RATIO, "%"), v("W", "Whole"), v("X", "Part")),
    listOf(product("X = p·W", "X", "p" to 1, "W" to 1)),
    2,
)

private val percentChange = FormulaSet(
    "percentchange", "Increase and decrease",
    listOf(v("A", "Before"), v("B", "After"), v("Δ", "Change"), v("p", "Change in per cent", RATIO, "%")),
    listOf(
        sum("Δ = B − A", "Δ", "B" to 1, "A" to -1),
        product("p = Δ/A", "p", "Δ" to 1, "A" to -1),
        relation("B = A·(1 + p)", "B" to { x -> x("A") * (1 + x("p")) }, "A" to { x -> x("B") / (1 + x("p")) }, "p" to { x -> x("B") / x("A") - 1 }),
    ),
    2, "A negative change is a decrease.",
)

private val discount = FormulaSet(
    "discount", "Discount and sales tax",
    listOf(
        v("P", "Price on the tag", MONEY), v("d", "Discount", RATIO, "%", default = 0.0), v("S", "You save", MONEY), v("N", "Price after the discount", MONEY),
        v("t", "Tax added at the till", RATIO, "%", default = 0.0), v("T", "Total to pay", MONEY),
    ),
    listOf(
        relation("N = P·(1 − d)", "N" to { x -> x("P") * (1 - x("d")) }, "P" to { x -> x("N") / (1 - x("d")) }, "d" to { x -> 1 - x("N") / x("P") }),
        sum("S = P − N", "S", "P" to 1, "N" to -1),
        relation("T = N·(1 + t)", "T" to { x -> x("N") * (1 + x("t")) }, "N" to { x -> x("T") / (1 + x("t")) }, "t" to { x -> x("T") / x("N") - 1 }),
    ),
    1,
)

private val margin = FormulaSet(
    "margin", "Margin and markup",
    listOf(v("C", "Cost", MONEY), v("P", "Selling price", MONEY), v("G", "Profit", MONEY), v("m", "Margin, of the price", RATIO, "%"), v("k", "Markup, on the cost", RATIO, "%")),
    listOf(
        sum("G = P − C", "G", "P" to 1, "C" to -1),
        product("m = G/P", "m", "G" to 1, "P" to -1),
        product("k = G/C", "k", "G" to 1, "C" to -1),
        relation("P = C/(1 − m)", "P" to { x -> x("C") / (1 - x("m")) }, "C" to { x -> x("P") * (1 - x("m")) }, "m" to { x -> 1 - x("C") / x("P") }),
        relation("P = C·(1 + k)", "P" to { x -> x("C") * (1 + x("k")) }, "C" to { x -> x("P") / (1 + x("k")) }, "k" to { x -> x("P") / x("C") - 1 }),
        relation("k = m/(1 − m)", "k" to { x -> x("m") / (1 - x("m")) }, "m" to { x -> x("k") / (1 + x("k")) }),
    ),
    2,
)

private val vat = FormulaSet(
    "vat", "Tax in or on top",
    listOf(v("N", "Without tax", MONEY), v("t", "Tax rate", RATIO, "%", presets = listOf(5, 7, 10, 19, 20, 21, 25).map { Preset("$it %", it / 100.0) }), v("T", "Tax", MONEY), v("G", "With tax", MONEY)),
    listOf(
        product("T = N·t", "T", "N" to 1, "t" to 1),
        sum("G = N + T", "G", "N" to 1, "T" to 1),
        relation("G = N·(1 + t)", "G" to { x -> x("N") * (1 + x("t")) }, "N" to { x -> x("G") / (1 + x("t")) }, "t" to { x -> x("G") / x("N") - 1 }),
    ),
    2,
)

private val proportion = FormulaSet(
    "proportion", "Proportion",
    listOf(v("a", "a"), v("b", "is to b"), v("c", "as c"), v("d", "is to d")),
    listOf(product("a/b = c/d", "a", "b" to 1, "c" to 1, "d" to -1)),
    3, "The rule of three: enter any three.",
)

private val unitPrice = FormulaSet(
    "unitprice", "Which is cheaper",
    listOf(
        v("P₁", "Price of the first", MONEY), v("n₁", "How much you get"), v("P₂", "Price of the second", MONEY), v("n₂", "How much you get"), v("u₁", "First, per unit", MONEY),
        v("u₂", "Second, per unit", MONEY), v("s", "The second costs", RATIO, "%"),
    ),
    listOf(product("u₁ = P₁/n₁", "u₁", "P₁" to 1, "n₁" to -1), product("u₂ = P₂/n₂", "u₂", "P₂" to 1, "n₂" to -1), product("s = u₂/u₁", "s", "u₂" to 1, "u₁" to -1)),
    4, "Below 100 % the second is the better buy.",
)

private val growth = FormulaSet(
    "growth", "Growth and doubling",
    listOf(v("A", "Start"), v("r", "Growth each time", RATIO, "%"), v("n", "How many times"), v("B", "End"), v("D", "Times until it has doubled")),
    listOf(
        relation(
            "B = A·(1 + r)ⁿ",
            "B" to { x -> x("A") * (1 + x("r")).pow(x("n")) }, "A" to { x -> x("B") / (1 + x("r")).pow(x("n")) },
            "r" to { x -> (x("B") / x("A")).pow(1 / x("n")) - 1 }, "n" to { x -> ln(x("B") / x("A")) / ln(1 + x("r")) },
        ),
        relation("D = ln 2/ln(1 + r)", "D" to { x -> if (x("r") > 0) ln(2.0) / ln(1 + x("r")) else Double.NaN }, "r" to { x -> 2.0.pow(1 / x("D")) - 1 }),
    ),
    3, "In your head: 72 divided by the percentage is close to the times until doubled.",
)

private val grade = FormulaSet(
    "grade", "Grade needed on the final",
    listOf(v("c", "Grade so far", RATIO, "%"), v("w", "The final counts for", RATIO, "%"), v("g", "Grade for the course", RATIO, "%"), v("f", "Grade on the final", RATIO, "%")),
    listOf(
        relation(
            "g = c·(1 − w) + f·w",
            "f" to { x -> (x("g") - x("c") * (1 - x("w"))) / x("w") }, "g" to { x -> x("c") * (1 - x("w")) + x("f") * x("w") },
            "c" to { x -> (x("g") - x("f") * x("w")) / (1 - x("w")) }, "w" to { x -> (x("g") - x("c")) / (x("f") - x("c")) },
        ),
    ),
    3, "Works with points out of any total, too, as long as all three are on the same scale.",
)

val percent = FormulaGroup("percent", "Percentages", listOf(percentOf, percentChange, discount, margin, vat, proportion, unitPrice, growth, grade))

// ---- home and car ----------------------------------------------------------------------------

private val trip = FormulaSet(
    "trip", "Fuel and trip cost",
    listOf(
        v("d", "Distance", LENGTH, "km"), v("e", "Fuel economy", FUEL_ECONOMY, "L/100 km"), v("V", "Fuel", VOLUME, "L"), v("p", "Price of fuel", FUEL_PRICE, "/L"), v("C", "Cost", MONEY),
        v("n", "People sharing", default = 1.0), v("s", "Each pays", MONEY),
    ),
    listOf(product("V = d/e", "V", "d" to 1, "e" to -1), product("C = V·p", "C", "V" to 1, "p" to 1), product("s = C/n", "s", "C" to 1, "n" to -1)),
    2,
)

private val travel = FormulaSet(
    "travel", "Speed, distance and time",
    listOf(v("d", "Distance", LENGTH, "km"), v("v", "Average speed", VELOCITY, "km/h", presets = listOf(Preset("Walk", 5 / 3.6), Preset("Bike", 18 / 3.6), Preset("Car", 100 / 3.6), Preset("Airliner", 900 / 3.6))), v("t", "Time", TIME, "h")),
    listOf(product("d = v·t", "d", "v" to 1, "t" to 1)),
    2,
)

private val electricity = FormulaSet(
    "electricity", "Electricity cost",
    listOf(
        v("P", "Power", POWER, "W"), v("h", "Hours a day", TIME, "h", default = 86400.0), v("n", "Days", default = 30.0), v("E", "Energy", ENERGY, "kWh"), v("p", "Price", ENERGY_PRICE, "/kWh"), v("C", "Cost", MONEY),
    ),
    listOf(product("E = P·h·n", "E", "P" to 1, "h" to 1, "n" to 1), product("C = E·p", "C", "E" to 1, "p" to 1)),
    2,
)

private val waterHeating = FormulaSet(
    "waterheating", "Heating water",
    listOf(
        v("V", "Water", VOLUME, "L"), v("T₁", "From", TEMPERATURE, "°C", default = 288.15), v("T₂", "To", TEMPERATURE, "°C"), v("P", "Heater power", POWER, "kW"), v("η", "Efficiency", RATIO, "%", default = 0.9),
        v("E", "Energy", ENERGY, "kWh"), v("t", "Time", TIME), v("p", "Price", ENERGY_PRICE, "/kWh"), v("C", "Cost", MONEY),
    ),
    listOf(
        relation(
            "E = 4184·m·(T₂ − T₁)/η", setOf("η"),
            "E" to { x -> 1000 * x("V") * 4184 * (x("T₂") - x("T₁")) / x("η") }, "V" to { x -> x("E") * x("η") / (1000 * 4184 * (x("T₂") - x("T₁"))) },
            "T₂" to { x -> x("T₁") + x("E") * x("η") / (1000 * 4184 * x("V")) }, "T₁" to { x -> x("T₂") - x("E") * x("η") / (1000 * 4184 * x("V")) },
        ),
        product("t = E/P", "t", "E" to 1, "P" to -1),
        product("C = E·p", "C", "E" to 1, "p" to 1),
    ),
    2, "One litre of water weighs one kilogram.",
)

private val charging = FormulaSet(
    "charging", "Charging an electric car",
    listOf(
        v("B", "Battery", ENERGY, "kWh"), v("s₁", "Charge now", RATIO, "%", default = 0.2), v("s₂", "Charge wanted", RATIO, "%", default = 0.8), v("η", "Charging efficiency", RATIO, "%", default = 0.9),
        v("E", "Energy from the socket", ENERGY, "kWh"), v("P", "Charger", POWER, "kW", presets = listOf(Preset("Socket", 1.8e3), Preset("Wall box", 7.4e3), Preset("Three phase", 11e3), Preset("Fast", 150e3))), v("t", "Time", TIME),
        v("p", "Price", ENERGY_PRICE, "/kWh"), v("C", "Cost", MONEY),
    ),
    listOf(
        relation(
            "E = B·(s₂ − s₁)/η", setOf("η"),
            "E" to { x -> x("B") * (x("s₂") - x("s₁")) / x("η") }, "B" to { x -> x("E") * x("η") / (x("s₂") - x("s₁")) },
            "s₂" to { x -> x("s₁") + x("E") * x("η") / x("B") }, "s₁" to { x -> x("s₂") - x("E") * x("η") / x("B") },
        ),
        product("t = E/P", "t", "E" to 1, "P" to -1),
        product("C = E·p", "C", "E" to 1, "p" to 1),
    ),
    2, "Fast chargers slow down as the battery fills.",
)

private val paint = FormulaSet(
    "paint", "Paint",
    listOf(
        v("L", "Length of all the walls", LENGTH), v("H", "Height", LENGTH), v("A_o", "Doors and windows", AREA, default = 0.0), v("A", "Area to paint", AREA), v("n", "Coats", default = 2.0),
        v("c", "Coverage", COVERAGE, "m²/L", default = 10e3), v("V", "Paint", VOLUME, "L"),
    ),
    listOf(
        relation(
            "A = L·H − A_o", "A" to { x -> x("L") * x("H") - x("A_o") }, "A_o" to { x -> x("L") * x("H") - x("A") }, "L" to { x -> (x("A") + x("A_o")) / x("H") }, "H" to { x -> (x("A") + x("A_o")) / x("L") },
        ),
        product("V = n·A/c", "V", "n" to 1, "A" to 1, "c" to -1),
    ),
    2,
)

private val tiles = FormulaSet(
    "tiles", "Tiles and flooring",
    listOf(
        v("L", "Room length", LENGTH), v("W", "Room width", LENGTH), v("A", "Floor", AREA), v("a", "Tile length", LENGTH, "cm"), v("b", "Tile width", LENGTH, "cm"), v("w", "Extra for cuts", RATIO, "%", default = 0.1),
        v("n", "Tiles to buy"),
    ),
    listOf(
        product("A = L·W", "A", "L" to 1, "W" to 1),
        relation("n = A·(1 + w)/(a·b)", setOf("a", "b", "w"), "n" to { x -> x("A") * (1 + x("w")) / (x("a") * x("b")) }, "A" to { x -> x("n") * x("a") * x("b") / (1 + x("w")) }),
    ),
    4, "Round up, and buy whole boxes.",
)

private val concrete = FormulaSet(
    "concrete", "Concrete, gravel and soil",
    listOf(
        v("L", "Length", LENGTH), v("W", "Width", LENGTH), v("t", "Thickness", LENGTH, "cm"), v("V", "Volume", VOLUME),
        v("ρ", "Weight per volume", DENSITY, default = 2400.0, presets = listOf(Preset("Concrete", 2400.0), Preset("Gravel", 1700.0), Preset("Sand", 1600.0), Preset("Soil", 1300.0), Preset("Mulch", 300.0))), v("m", "Weight", MASS, "t"),
    ),
    listOf(product("V = L·W·t", "V", "L" to 1, "W" to 1, "t" to 1), product("m = ρ·V", "m", "ρ" to 1, "V" to 1)),
    3,
)

private val rain = FormulaSet(
    "rain", "Rain on a roof",
    listOf(v("A", "Roof area, seen from above", AREA), v("h", "Rainfall", LENGTH, "mm"), v("η", "Part collected", RATIO, "%", default = 0.8), v("V", "Water", VOLUME, "L")),
    listOf(product("V = A·h·η", "V", "A" to 1, "h" to 1, "η" to 1)),
    2, "One millimetre on one square metre is one litre.",
)

/** What a cup of it weighs in grams, from the US Department of Agriculture's food tables. */
private fun cup(name: String, grams: Double) = Preset(name, grams * 1e-3 / 2.365882365e-4)

private val cooking = FormulaSet(
    "cooking", "Cups to grams",
    listOf(
        v("V", "Volume", VOLUME, "cup"),
        v(
            "ρ", "What it is", DENSITY, "g/cm³", metricOnly = true,
            presets = listOf(
                cup("Flour", 125.0), cup("Sugar", 200.0), cup("Icing sugar", 120.0), cup("Brown sugar", 220.0), cup("Butter", 227.0), cup("Oats", 81.0), cup("Rice", 185.0),
                cup("Cocoa", 86.0), cup("Honey", 339.0), cup("Milk", 244.0), cup("Olive oil", 216.0), cup("Salt", 292.0), Preset("Water", 998.0),
            ),
        ),
        v("m", "Weight", MASS, "g"),
    ),
    listOf(product("m = ρ·V", "m", "ρ" to 1, "V" to 1)),
    2, "US cups of 237 mL and spoons of 14.8 and 4.9 mL. Flour and cocoa vary with how firmly they are packed.",
)

private val faster = FormulaSet(
    "faster", "Time saved by going faster",
    listOf(v("d", "Distance", LENGTH, "km"), v("v₁", "Slower", VELOCITY, "km/h"), v("v₂", "Faster", VELOCITY, "km/h"), v("Δt", "Time saved", TIME, "min")),
    listOf(
        relation(
            "Δt = d/v₁ − d/v₂",
            "Δt" to { x -> x("d") / x("v₁") - x("d") / x("v₂") }, "d" to { x -> x("Δt") / (1 / x("v₁") - 1 / x("v₂")) },
            "v₁" to { x -> 1 / (x("Δt") / x("d") + 1 / x("v₂")) }, "v₂" to { x -> 1 / (1 / x("v₁") - x("Δt") / x("d")) },
        ),
    ),
    3,
)

private val stairs = FormulaSet(
    "stairs", "Stairs",
    listOf(
        v("H", "Floor to floor", LENGTH), v("n", "Steps up"), v("R", "Height of a step", LENGTH, "cm"), v("s", "Stride: twice the height and once the depth", LENGTH, "cm", default = 0.63),
        v("T", "Depth of a step", LENGTH, "cm"), v("L", "Length on the plan", LENGTH), v("α", "Slope", ANGLE, "°"),
    ),
    listOf(
        product("R = H/n", "R", "H" to 1, "n" to -1),
        sum("T = s − 2·R", "T", "s" to 1, "R" to -2),
        relation("L = (n − 1)·T", "L" to { x -> (x("n") - 1) * x("T") }, "T" to { x -> x("L") / (x("n") - 1) }, "n" to { x -> x("L") / x("T") + 1 }),
        relation("tan α = R/T", "α" to { x -> atan(x("R") / x("T")) }, "R" to { x -> x("T") * tan(x("α")) }, "T" to { x -> x("R") / tan(x("α")) }),
    ),
    2, "A stride of 60 to 65 cm (24 to 25 in) is comfortable. Building codes set limits of their own.",
)

val household = FormulaGroup("household", "Home & travel", listOf(trip, travel, faster, electricity, waterHeating, charging, cooking, paint, tiles, stairs, concrete, rain))

// ---- fitness ---------------------------------------------------------------------------------

private val races = listOf(Preset("5 km", 5000.0), Preset("10 km", 10000.0), Preset("Half marathon", 21097.5), Preset("Marathon", 42195.0))

private val running = FormulaSet(
    "pace", "Running pace",
    listOf(v("d", "Distance", LENGTH, "km", presets = races), v("t", "Time", TIME, "min"), v("p", "Pace", PACE, "min/km"), v("v", "Speed", VELOCITY, "km/h")),
    listOf(product("p = t/d", "p", "d" to 1, "t" to -1), product("v = d/t", "v", "d" to 1, "t" to -1), product("v = 1/p", "v", "p" to 1)),
    2,
)

private val race = FormulaSet(
    "race", "Race predictor",
    listOf(v("d₁", "Distance you ran", LENGTH, "km", presets = races), v("t₁", "Your time", TIME, "min"), v("d₂", "Next distance", LENGTH, "km", presets = races), v("t₂", "Predicted time", TIME, "min"), v("p", "Predicted pace", PACE, "min/km")),
    listOf(product("t₂ = t₁·(d₂/d₁)^1.06", "t₂", "t₁" to 1, "d₂" to 1.06, "d₁" to -1.06), product("p = t₂/d₂", "p", "d₂" to 1, "t₂" to -1)),
    3, "Riegel's formula, for runs between about 4 minutes and 4 hours.",
)

private val heartRate = FormulaSet(
    "heartrate", "Heart-rate zones",
    listOf(
        v("a", "Age"), v("H_max", "Highest heart rate"), v("H_r", "Resting heart rate", default = 60.0),
        v("i", "Effort", RATIO, "%", presets = listOf(Preset("Easy", 0.6), Preset("Steady", 0.7), Preset("Tempo", 0.8), Preset("Hard", 0.9))), v("H", "Target heart rate"),
    ),
    listOf(
        relation("H_max = 208 − 0.7·a", "H_max" to { x -> 208 - 0.7 * x("a") }, "a" to { x -> (208 - x("H_max")) / 0.7 }),
        relation(
            "H = H_r + i·(H_max − H_r)", setOf("H_r"),
            "H" to { x -> x("H_r") + x("i") * (x("H_max") - x("H_r")) }, "i" to { x -> (x("H") - x("H_r")) / (x("H_max") - x("H_r")) }, "H_max" to { x -> x("H_r") + (x("H") - x("H_r")) / x("i") },
        ),
    ),
    2, "Beats per minute. Tanaka's estimate; yours may be ten beats either way.",
)

private val lifting = FormulaSet(
    "lifting", "One-rep maximum",
    listOf(v("w", "Weight lifted", MASS), v("r", "Repetitions"), v("M", "One-rep maximum", MASS), v("p", "Percentage to train at", RATIO, "%", default = 0.8), v("W", "Training weight", MASS)),
    listOf(
        relation("M = w·(1 + r/30)", "M" to { x -> x("w") * (1 + x("r") / 30) }, "w" to { x -> x("M") / (1 + x("r") / 30) }, "r" to { x -> 30 * (x("M") / x("w") - 1) }),
        product("W = p·M", "W", "p" to 1, "M" to 1),
    ),
    2, "Epley's formula, best up to ten repetitions.",
)

private val energyUse = FormulaSet(
    "met", "Energy used in exercise",
    listOf(
        v(
            "M", "Intensity in MET",
            presets = listOf(Preset("Walking", 3.5), Preset("Cycling", 7.5), Preset("Swimming", 6.0), Preset("Running", 9.8), Preset("Weights", 5.0), Preset("Yoga", 2.5)),
        ),
        v("m", "Body mass", MASS), v("t", "Time", TIME, "min"), v("E", "Energy", ENERGY, "kcal"),
    ),
    // 1 MET is taken as 1 kcal per kilogram per hour.
    listOf(product("E = M·m·t", "E", "M" to 1, "m" to 1, "t" to 1, k = 4184.0 / 3600)),
    3, "m in kilograms and t in hours give kilocalories.",
)

private val bmi = FormulaSet(
    "bmi", "Body mass index (BMI)",
    listOf(v("m", "Body mass", MASS), v("h", "Height", LENGTH, "cm"), v("B", "Body mass index")),
    listOf(product("B = m/h²", "B", "m" to 1, "h" to -2)),
    2, "A rough measure for groups of adults; it cannot tell muscle from fat.",
)

val fitness = FormulaGroup("fitness", "Fitness", listOf(running, race, heartRate, lifting, energyUse, bmi))

// ---- photography -----------------------------------------------------------------------------

private val sensors = listOf(Preset("Full frame", 36e-3), Preset("APS-C", 23.5e-3), Preset("Four Thirds", 17.3e-3), Preset("1-inch", 13.2e-3))
private val circles = listOf(Preset("Full frame", 0.030e-3), Preset("APS-C", 0.020e-3), Preset("Four Thirds", 0.015e-3), Preset("1-inch", 0.011e-3))
private fun mm(symbol: String, name: String, presets: List<Preset> = emptyList(), default: Double? = null) = v(symbol, name, LENGTH, "mm", default, presets, metricOnly = true)

private val depthOfField = FormulaSet(
    "dof", "Depth of field",
    listOf(
        mm("f", "Focal length"), v("N", "Aperture, f/"), mm("c", "Blur that still looks sharp", circles, 0.03e-3), v("s", "Focus distance", LENGTH), v("H", "Hyperfocal distance", LENGTH),
        v("D_n", "Sharp from", LENGTH), v("D_f", "Sharp to", LENGTH), v("D", "Depth of field", LENGTH),
    ),
    listOf(
        relation(
            "H = f²/(N·c) + f", setOf("f"),
            "H" to { x -> x("f") * x("f") / (x("N") * x("c")) + x("f") }, "N" to { x -> x("f") * x("f") / (x("c") * (x("H") - x("f"))) }, "c" to { x -> x("f") * x("f") / (x("N") * (x("H") - x("f"))) },
        ),
        relation("D_n = s·(H − f)/(H + s − 2f)", setOf("s", "H", "f"), "D_n" to { x -> x("s") * (x("H") - x("f")) / (x("H") + x("s") - 2 * x("f")) }),
        relation("D_f = s·(H − f)/(H − s)", setOf("s", "H", "f"), "D_f" to { x -> if (x("s") >= x("H")) Double.NaN else x("s") * (x("H") - x("f")) / (x("H") - x("s")) }),
        sum("D = D_f − D_n", "D", "D_f" to 1, "D_n" to -1),
    ),
    3, "Focused at the hyperfocal distance or beyond, everything to the horizon is sharp and D_f has no value.",
)

private val fieldOfView = FormulaSet(
    "fov", "Field of view",
    listOf(
        mm("w", "Sensor width", sensors, 36e-3), mm("f", "Focal length"), v("α", "Angle of view", ANGLE, "°"), v("s", "Distance to the subject", LENGTH), v("W", "Width it covers there", LENGTH),
        mm("f_35", "Full-frame equivalent"),
    ),
    listOf(
        relation("α = 2·atan(w/(2f))", "α" to { x -> 2 * atan(x("w") / (2 * x("f"))) }, "f" to { x -> x("w") / (2 * tan(x("α") / 2)) }, "w" to { x -> 2 * x("f") * tan(x("α") / 2) }),
        product("W = w·s/f", "W", "w" to 1, "s" to 1, "f" to -1),
        product("f_35 = 36 mm·f/w", "f_35", "f" to 1, "w" to -1, k = 36e-3),
    ),
    1,
)

private val exposure = FormulaSet(
    "exposure", "Exposure",
    listOf(
        v("N", "Aperture, f/"), v("t", "Shutter time", TIME), v("S", "ISO", default = 100.0, presets = listOf(100, 400, 1600, 6400).map { Preset("$it", it.toDouble()) }),
        v("EV", "Exposure value at ISO 100", presets = listOf(Preset("Sun", 15.0), Preset("Cloudy", 12.0), Preset("Indoors", 7.0), Preset("City at night", 4.0), Preset("Full moon", -2.0))),
    ),
    listOf(
        relation(
            "EV = log₂(N²/t) − log₂(S/100)",
            "EV" to { x -> log2(x("N") * x("N") / x("t") * 100 / x("S")) }, "t" to { x -> x("N") * x("N") * 100 / x("S") / 2.0.pow(x("EV")) },
            "N" to { x -> sqrt(2.0.pow(x("EV")) * x("t") * x("S") / 100) }, "S" to { x -> x("N") * x("N") * 100 / (x("t") * 2.0.pow(x("EV"))) },
        ),
    ),
    2, "One EV is one stop: double or half the light.",
)

private val filter = FormulaSet(
    "ndfilter", "Neutral-density filter",
    listOf(
        v("t₀", "Shutter time without it", TIME), v("n", "Strength in stops", presets = listOf(Preset("ND8", 3.0), Preset("ND64", 6.0), Preset("ND1000", 9.965784))), v("t", "Shutter time with it", TIME),
        v("ND", "Filter factor"), v("OD", "Optical density"),
    ),
    listOf(
        relation("ND = 2^n", "ND" to { x -> 2.0.pow(x("n")) }, "n" to { x -> log2(x("ND")) }),
        product("t = t₀·ND", "t", "t₀" to 1, "ND" to 1),
        product("OD = 0.301·n", "OD", "n" to 1, k = kotlin.math.log10(2.0)),
    ),
    2,
)

private val flash = FormulaSet(
    "flash", "Flash guide number",
    listOf(v("GN", "Guide number at ISO 100", LENGTH, "m"), v("S", "ISO", default = 100.0), v("d", "Distance", LENGTH), v("N", "Aperture, f/")),
    listOf(product("N = GN·√(S/100)/d", "N", "GN" to 1, "S" to 0.5, "d" to -1, k = 0.1)),
    2,
)

private val print = FormulaSet(
    "print", "Print size",
    listOf(
        v("w", "Pixels across"), v("h", "Pixels down"), v("dpi", "Dots per inch", default = 300.0), v("W", "Print width", LENGTH, "cm"), v("H", "Print height", LENGTH, "cm"),
    ),
    listOf(product("W = w/dpi in", "W", "w" to 1, "dpi" to -1, k = 0.0254), product("H = h/dpi in", "H", "h" to 1, "dpi" to -1, k = 0.0254)),
    2, "300 dpi for a book, 150 for a poster.",
)

private val timeLapse = FormulaSet(
    "timelapse", "Time-lapse",
    listOf(v("T", "Length of the event", TIME, "min"), v("t", "Length of the clip", TIME, "s"), v("fps", "Frames per second", FREQUENCY, "Hz", default = 25.0), v("n", "Photos to take"), v("i", "Time between photos", TIME, "s"), v("k", "Speeded up by")),
    listOf(product("n = t·fps", "n", "t" to 1, "fps" to 1), product("i = T/n", "i", "T" to 1, "n" to -1), product("k = T/t", "k", "T" to 1, "t" to -1)),
    2,
)

val photography = FormulaGroup("photo", "Photography", listOf(depthOfField, fieldOfView, exposure, filter, flash, print, timeLapse))
