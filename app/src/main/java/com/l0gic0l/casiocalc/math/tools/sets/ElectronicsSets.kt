package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Variable
import com.l0gic0l.casiocalc.math.tools.relation
import kotlin.math.sqrt

/** V, I, R and P: enter any two and the rest follow. */
val ohmsLaw = FormulaSet(
    id = "ohm",
    title = "Ohm's law",
    variables = listOf(
        Variable("V", "V", "Voltage", Dimension.VOLTAGE, "V"),
        Variable("I", "I", "Current", Dimension.CURRENT, "A"),
        Variable("R", "R", "Resistance", Dimension.RESISTANCE, "Ω"),
        Variable("P", "P", "Power", Dimension.POWER, "W"),
    ),
    relations = listOf(
        relation(
            "V = I·R",
            "V" to { x -> x("I") * x("R") }, "I" to { x -> x("V") / x("R") }, "R" to { x -> x("V") / x("I") },
        ),
        relation(
            "P = V·I",
            "P" to { x -> x("V") * x("I") }, "V" to { x -> x("P") / x("I") }, "I" to { x -> x("P") / x("V") },
        ),
        relation(
            "P = I²·R",
            "P" to { x -> x("I") * x("I") * x("R") }, "I" to { x -> sqrt(x("P") / x("R")) },
            "R" to { x -> x("P") / (x("I") * x("I")) },
        ),
        relation(
            "P = V²/R",
            "P" to { x -> x("V") * x("V") / x("R") }, "V" to { x -> sqrt(x("P") * x("R")) },
            "R" to { x -> x("V") * x("V") / x("P") },
        ),
    ),
    inputsNeeded = 2,
)
