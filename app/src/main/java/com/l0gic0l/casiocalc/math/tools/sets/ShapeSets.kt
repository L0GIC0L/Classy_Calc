package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.Values
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private fun sq(x: Double) = x * x

private val circle = FormulaSet(
    "circle", "Circle",
    listOf(v("r", "Radius", LENGTH), v("d", "Diameter", LENGTH), v("C", "Circumference", LENGTH), v("A", "Area", AREA)),
    listOf(product("d = 2r", "d", "r" to 1, k = 2.0), product("C = 2πr", "C", "r" to 1, k = 2 * PI), product("A = πr²", "A", "r" to 2, k = PI)),
    1,
)

private val sector = FormulaSet(
    "sector", "Sector and segment",
    listOf(
        v("r", "Radius", LENGTH), v("θ", "Angle", ANGLE, "°"), v("s", "Arc", LENGTH), v("c", "Chord", LENGTH), v("h", "Height of the segment", LENGTH),
        v("A", "Area of the sector", AREA), v("A_s", "Area of the segment", AREA),
    ),
    listOf(
        product("s = r·θ", "s", "r" to 1, "θ" to 1),
        relation("c = 2r·sin(θ/2)", "c" to { x -> 2 * x("r") * sin(x("θ") / 2) }, "r" to { x -> x("c") / (2 * sin(x("θ") / 2)) }, "θ" to { x -> 2 * asin(x("c") / (2 * x("r"))) }),
        relation("h = r·(1 − cos(θ/2))", setOf("θ"), "h" to { x -> x("r") * (1 - cos(x("θ") / 2)) }, "r" to { x -> x("h") / (1 - cos(x("θ") / 2)) }),
        product("A = ½·r²·θ", "A", "r" to 2, "θ" to 1, k = 0.5),
        relation("A_s = ½·r²·(θ − sin θ)", setOf("θ"), "A_s" to { x -> 0.5 * sq(x("r")) * (x("θ") - sin(x("θ"))) }, "r" to { x -> sqrt(2 * x("A_s") / (x("θ") - sin(x("θ")))) }),
    ),
    2, "θ in radians in the formulas.",
)

private val rectangle = FormulaSet(
    "rectangle", "Rectangle",
    listOf(v("a", "Length", LENGTH), v("b", "Width", LENGTH), v("A", "Area", AREA), v("P", "Perimeter", LENGTH), v("d", "Diagonal", LENGTH)),
    listOf(
        product("A = a·b", "A", "a" to 1, "b" to 1),
        sum("P = 2a + 2b", "P", "a" to 2, "b" to 2),
        relation("d = √(a² + b²)", "d" to { x -> sqrt(sq(x("a")) + sq(x("b"))) }, "a" to { x -> sqrt(sq(x("d")) - sq(x("b"))) }, "b" to { x -> sqrt(sq(x("d")) - sq(x("a"))) }),
    ),
    2,
)

private val rightTriangle = FormulaSet(
    "righttriangle", "Right triangle",
    listOf(v("a", "Side opposite α", LENGTH), v("b", "Side next to α", LENGTH), v("c", "Hypotenuse", LENGTH), v("α", "Angle", ANGLE, "°"), v("A", "Area", AREA)),
    listOf(
        relation("c² = a² + b²", "c" to { x -> sqrt(sq(x("a")) + sq(x("b"))) }, "a" to { x -> sqrt(sq(x("c")) - sq(x("b"))) }, "b" to { x -> sqrt(sq(x("c")) - sq(x("a"))) }),
        relation("tan α = a/b", "α" to { x -> atan2(x("a"), x("b")) }, "a" to { x -> x("b") * tan(x("α")) }, "b" to { x -> x("a") / tan(x("α")) }),
        relation("sin α = a/c", "a" to { x -> x("c") * sin(x("α")) }, "c" to { x -> x("a") / sin(x("α")) }, "α" to { x -> asin(x("a") / x("c")) }),
        product("A = ½·a·b", "A", "a" to 1, "b" to 1, k = 0.5),
    ),
    2, "For any other triangle use Triangle on the main menu.",
)

private val trapezium = FormulaSet(
    "trapezium", "Trapezium",
    listOf(v("a", "First parallel side", LENGTH), v("b", "Second parallel side", LENGTH), v("h", "Height", LENGTH), v("A", "Area", AREA)),
    listOf(
        relation(
            "A = ½·(a + b)·h",
            "A" to { x -> 0.5 * (x("a") + x("b")) * x("h") }, "a" to { x -> 2 * x("A") / x("h") - x("b") }, "b" to { x -> 2 * x("A") / x("h") - x("a") },
            "h" to { x -> 2 * x("A") / (x("a") + x("b")) },
        ),
    ),
    3,
)

private val polygon = FormulaSet(
    "polygon", "Regular polygon",
    listOf(
        v("n", "Number of sides", presets = listOf(Preset("Triangle", 3.0), Preset("Square", 4.0), Preset("Pentagon", 5.0), Preset("Hexagon", 6.0), Preset("Octagon", 8.0))),
        v("s", "Side", LENGTH), v("P", "Perimeter", LENGTH), v("r", "Radius to the sides", LENGTH), v("R", "Radius to the corners", LENGTH), v("A", "Area", AREA),
        v("α", "Angle at each corner", ANGLE, "°"),
    ),
    listOf(
        product("P = n·s", "P", "n" to 1, "s" to 1),
        relation("r = s/(2·tan(π/n))", setOf("n"), "r" to { x -> x("s") / (2 * tan(PI / x("n"))) }, "s" to { x -> 2 * x("r") * tan(PI / x("n")) }),
        relation("R = s/(2·sin(π/n))", setOf("n"), "R" to { x -> x("s") / (2 * sin(PI / x("n"))) }, "s" to { x -> 2 * x("R") * sin(PI / x("n")) }),
        product("A = ½·P·r", "A", "P" to 1, "r" to 1, k = 0.5),
        relation("α = π − 2π/n", "α" to { x -> PI - 2 * PI / x("n") }, "n" to { x -> 2 * PI / (PI - x("α")) }),
        relation("A = n·s²/(4·tan(π/n))", setOf("n", "A"), "s" to { x -> sqrt(4 * x("A") * tan(PI / x("n")) / x("n")) }),
    ),
    2,
)

private val ellipse = FormulaSet(
    "ellipse", "Ellipse",
    listOf(v("a", "Longer half-axis", LENGTH), v("b", "Shorter half-axis", LENGTH), v("A", "Area", AREA), v("C", "Circumference, very nearly", LENGTH), v("e", "Eccentricity"), v("c", "Centre to focus", LENGTH)),
    listOf(
        product("A = π·a·b", "A", "a" to 1, "b" to 1, k = PI),
        relation(
            "C ≈ π·(a + b)·(1 + 3h/(10 + √(4 − 3h)))", setOf("a", "b"),
            "C" to { x -> sq((x("a") - x("b")) / (x("a") + x("b"))).let { h -> PI * (x("a") + x("b")) * (1 + 3 * h / (10 + sqrt(4 - 3 * h))) } },
        ),
        relation("c = √(a² − b²)", "c" to { x -> sqrt(sq(x("a")) - sq(x("b"))) }, "a" to { x -> sqrt(sq(x("c")) + sq(x("b"))) }, "b" to { x -> sqrt(sq(x("a")) - sq(x("c"))) }),
        product("e = c/a", "e", "c" to 1, "a" to -1),
    ),
    2, "h is (a − b)²/(a + b)². Ramanujan's second formula.",
)

private val cuboid = FormulaSet(
    "cuboid", "Box",
    listOf(v("a", "Length", LENGTH), v("b", "Width", LENGTH), v("c", "Height", LENGTH), v("V", "Volume", VOLUME), v("S", "Surface", AREA), v("d", "Corner to corner", LENGTH)),
    listOf(
        product("V = a·b·c", "V", "a" to 1, "b" to 1, "c" to 1),
        relation(
            "S = 2·(a·b + b·c + c·a)",
            "S" to { x -> 2 * (x("a") * x("b") + x("b") * x("c") + x("c") * x("a")) }, "a" to { x -> (x("S") / 2 - x("b") * x("c")) / (x("b") + x("c")) },
            "b" to { x -> (x("S") / 2 - x("a") * x("c")) / (x("a") + x("c")) }, "c" to { x -> (x("S") / 2 - x("a") * x("b")) / (x("a") + x("b")) },
        ),
        relation("d = √(a² + b² + c²)", setOf("a", "b", "c"), "d" to { x -> sqrt(sq(x("a")) + sq(x("b")) + sq(x("c"))) }),
    ),
    3,
)

private val sphere = FormulaSet(
    "sphere", "Sphere",
    listOf(v("r", "Radius", LENGTH), v("d", "Diameter", LENGTH), v("S", "Surface", AREA), v("V", "Volume", VOLUME)),
    listOf(product("d = 2r", "d", "r" to 1, k = 2.0), product("S = 4πr²", "S", "r" to 2, k = 4 * PI), product("V = 4πr³/3", "V", "r" to 3, k = 4 * PI / 3)),
    1,
)

private val cylinder = FormulaSet(
    "cylinder", "Cylinder",
    listOf(v("r", "Radius", LENGTH), v("h", "Height", LENGTH), v("V", "Volume", VOLUME), v("M", "Curved surface", AREA), v("S", "Whole surface", AREA)),
    listOf(
        product("V = π·r²·h", "V", "r" to 2, "h" to 1, k = PI),
        product("M = 2π·r·h", "M", "r" to 1, "h" to 1, k = 2 * PI),
        relation("S = M + 2π·r²", "S" to { x -> x("M") + 2 * PI * sq(x("r")) }, "M" to { x -> x("S") - 2 * PI * sq(x("r")) }, "r" to { x -> sqrt((x("S") - x("M")) / (2 * PI)) }),
        relation("S = 2π·r·(r + h)", setOf("r", "S"), "h" to { x -> x("S") / (2 * PI * x("r")) - x("r") }),
    ),
    2,
)

private val cone = FormulaSet(
    "cone", "Cone",
    listOf(v("r", "Radius", LENGTH), v("h", "Height", LENGTH), v("s", "Slant height", LENGTH), v("V", "Volume", VOLUME), v("M", "Curved surface", AREA), v("S", "Whole surface", AREA)),
    listOf(
        relation("s = √(r² + h²)", "s" to { x -> sqrt(sq(x("r")) + sq(x("h"))) }, "r" to { x -> sqrt(sq(x("s")) - sq(x("h"))) }, "h" to { x -> sqrt(sq(x("s")) - sq(x("r"))) }),
        product("V = π·r²·h/3", "V", "r" to 2, "h" to 1, k = PI / 3),
        product("M = π·r·s", "M", "r" to 1, "s" to 1, k = PI),
        relation("S = M + π·r²", setOf("r"), "S" to { x -> x("M") + PI * sq(x("r")) }, "M" to { x -> x("S") - PI * sq(x("r")) }),
    ),
    2,
)

private val pyramid = FormulaSet(
    "pyramid", "Square pyramid",
    listOf(v("a", "Side of the base", LENGTH), v("h", "Height", LENGTH), v("s", "Slant height", LENGTH), v("V", "Volume", VOLUME), v("S", "Whole surface", AREA)),
    listOf(
        product("V = a²·h/3", "V", "a" to 2, "h" to 1, k = 1.0 / 3),
        relation("s = √(h² + a²/4)", "s" to { x -> sqrt(sq(x("h")) + sq(x("a")) / 4) }, "h" to { x -> sqrt(sq(x("s")) - sq(x("a")) / 4) }, "a" to { x -> 2 * sqrt(sq(x("s")) - sq(x("h"))) }),
        relation("S = a² + 2·a·s", setOf("a"), "S" to { x -> sq(x("a")) + 2 * x("a") * x("s") }, "s" to { x -> (x("S") - sq(x("a"))) / (2 * x("a")) }),
    ),
    2,
)

private val torus = FormulaSet(
    "torus", "Ring (torus)",
    listOf(v("R", "Centre to the middle of the tube", LENGTH), v("r", "Radius of the tube", LENGTH), v("V", "Volume", VOLUME), v("S", "Surface", AREA)),
    listOf(product("V = 2π²·R·r²", "V", "R" to 1, "r" to 2, k = 2 * PI * PI), product("S = 4π²·R·r", "S", "R" to 1, "r" to 1, k = 4 * PI * PI)),
    2,
)

private val pipe = FormulaSet(
    "pipe", "Tube and its weight",
    listOf(
        v("D", "Outer diameter", LENGTH, "mm"), v("t", "Wall thickness", LENGTH, "mm"), v("d", "Inner diameter", LENGTH, "mm"), v("L", "Length", LENGTH), v("V", "Volume of material", VOLUME, "cm³"),
        v("ρ", "Density", DENSITY, default = 7850.0, presets = densities), v("m", "Mass", MASS), v("V_i", "Volume it holds", VOLUME, "L"),
    ),
    listOf(
        sum("d = D − 2t", "d", "D" to 1, "t" to -2),
        relation(
            "V = π·(D² − d²)·L/4", setOf("D", "d"),
            "V" to { x -> PI * (sq(x("D")) - sq(x("d"))) * x("L") / 4 }, "L" to { x -> 4 * x("V") / (PI * (sq(x("D")) - sq(x("d")))) },
        ),
        product("m = ρ·V", "m", "ρ" to 1, "V" to 1),
        product("V_i = π·d²·L/4", "V_i", "d" to 2, "L" to 1, k = PI / 4),
    ),
    3, "For a solid bar make the wall half of the diameter.",
)

private val weight = FormulaSet(
    "weight", "Mass and density",
    listOf(v("ρ", "Density", DENSITY, presets = densities), v("V", "Volume", VOLUME, "L"), v("m", "Mass", MASS)),
    listOf(product("m = ρ·V", "m", "ρ" to 1, "V" to 1)),
    2,
)

private val line = FormulaSet(
    "line", "Line through two points",
    listOf(
        v("x₁", "First point, x"), v("y₁", "First point, y"), v("x₂", "Second point, x"), v("y₂", "Second point, y"), v("d", "Distance"), v("m", "Slope"), v("b", "Crosses the y-axis at"),
        v("θ", "Angle to the x-axis", ANGLE, "°"), v("x_m", "Midpoint, x"), v("y_m", "Midpoint, y"),
    ),
    listOf(
        relation(
            "d = √((x₂ − x₁)² + (y₂ − y₁)²)", setOf("x₁", "y₁", "x₂", "y₂"),
            "d" to { x -> sqrt(sq(x("x₂") - x("x₁")) + sq(x("y₂") - x("y₁"))) },
        ),
        relation(
            "m = (y₂ − y₁)/(x₂ − x₁)", setOf("x₁", "x₂", "y₁"),
            "m" to { x -> (x("y₂") - x("y₁")) / (x("x₂") - x("x₁")) }, "y₂" to { x -> x("y₁") + x("m") * (x("x₂") - x("x₁")) },
        ),
        relation("b = y₁ − m·x₁", setOf("m", "x₁"), "b" to { x -> x("y₁") - x("m") * x("x₁") }, "y₁" to { x -> x("b") + x("m") * x("x₁") }),
        relation("θ = atan2(y₂ − y₁, x₂ − x₁)", setOf("x₁", "y₁", "x₂", "y₂"), "θ" to { x -> atan2(x("y₂") - x("y₁"), x("x₂") - x("x₁")) }),
        sum("x_m = (x₁ + x₂)/2", "x_m", "x₁" to 0.5, "x₂" to 0.5),
        sum("y_m = (y₁ + y₂)/2", "y_m", "y₁" to 0.5, "y₂" to 0.5),
    ),
    4,
)

private const val EARTH_RADIUS = 6371008.8

private val greatCircle = FormulaSet(
    "greatcircle", "Distance on the Earth",
    listOf(
        v("φ₁", "Start, latitude", ANGLE, "°"), v("λ₁", "Start, longitude", ANGLE, "°"), v("φ₂", "End, latitude", ANGLE, "°"), v("λ₂", "End, longitude", ANGLE, "°"),
        v("d", "Distance", LENGTH, "km"), v("θ", "Bearing at the start", ANGLE, "°"),
    ),
    run {
        val points = setOf("φ₁", "λ₁", "φ₂", "λ₂")
        listOf(
            relation(
                "sin²(d/2R) = sin²(Δφ/2) + cos φ₁·cos φ₂·sin²(Δλ/2)", points,
                "d" to { x ->
                    val h = sq(sin((x("φ₂") - x("φ₁")) / 2)) + cos(x("φ₁")) * cos(x("φ₂")) * sq(sin((x("λ₂") - x("λ₁")) / 2))
                    2 * EARTH_RADIUS * asin(minOf(1.0, sqrt(h)))
                },
            ),
            relation(
                "tan θ = sin Δλ·cos φ₂/(cos φ₁·sin φ₂ − sin φ₁·cos φ₂·cos Δλ)", points,
                "θ" to { x: Values ->
                    val dl = x("λ₂") - x("λ₁")
                    val angle = atan2(sin(dl) * cos(x("φ₂")), cos(x("φ₁")) * sin(x("φ₂")) - sin(x("φ₁")) * cos(x("φ₂")) * cos(dl))
                    (angle + 2 * PI) % (2 * PI)
                },
            ),
        )
    },
    4, "South and west are negative. The Earth is taken as a sphere, so distances are within 0.5 %.",
)

private val horizon = FormulaSet(
    "horizon", "Distance to the horizon",
    listOf(v("h", "Height of your eyes", LENGTH), v("d", "Distance to the horizon", LENGTH, "km")),
    listOf(
        relation(
            "d = √(2R·h + h²)",
            "d" to { x -> sqrt(2 * EARTH_RADIUS * x("h") + sq(x("h"))) }, "h" to { x -> sq(x("d")) / (EARTH_RADIUS + sqrt(sq(EARTH_RADIUS) + sq(x("d")))) },
        ),
    ),
    1, "Bending of light in the air adds about 8 %.",
)

val shapes = FormulaGroup(
    "shapes", "Shapes & geometry",
    listOf(circle, sector, rectangle, rightTriangle, trapezium, polygon, ellipse, cuboid, sphere, cylinder, cone, pyramid, torus, pipe, weight, line, greatCircle, horizon),
)
