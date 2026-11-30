package com.l0gic0l.casiocalc.math.tools

import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormulaEngineTest {
    private fun v(key: String, d: Dimension, unit: String) = Variable(key, key, key, d, unit)

    private val ohm = FormulaSet(
        id = "ohm", title = "Ohm's law",
        variables = listOf(
            v("V", Dimension.VOLTAGE, "V"), v("I", Dimension.CURRENT, "A"),
            v("R", Dimension.RESISTANCE, "Ω"), v("P", Dimension.POWER, "W"),
        ),
        relations = listOf(
            relation("V = I·R",
                "V" to { x -> x("I") * x("R") }, "I" to { x -> x("V") / x("R") }, "R" to { x -> x("V") / x("I") }),
            relation("P = V·I",
                "P" to { x -> x("V") * x("I") }, "V" to { x -> x("P") / x("I") }, "I" to { x -> x("P") / x("V") }),
            relation("P = I²R",
                "P" to { x -> x("I") * x("I") * x("R") }, "I" to { x -> sqrt(x("P") / x("R")) },
                "R" to { x -> x("P") / (x("I") * x("I")) }),
            relation("P = V²/R",
                "P" to { x -> x("V") * x("V") / x("R") }, "V" to { x -> sqrt(x("P") * x("R")) },
                "R" to { x -> x("V") * x("V") / x("P") }),
        ),
        inputsNeeded = 2,
    )

    private val kinematics = FormulaSet(
        id = "kin", title = "Kinematics",
        variables = listOf(
            v("u", Dimension.VELOCITY, "m/s"), v("v", Dimension.VELOCITY, "m/s"),
            v("a", Dimension.ACCELERATION, "m/s²"), v("t", Dimension.TIME, "s"), v("s", Dimension.LENGTH, "m"),
        ),
        relations = listOf(
            relation("v = u + at",
                "v" to { x -> x("u") + x("a") * x("t") }, "u" to { x -> x("v") - x("a") * x("t") },
                "a" to { x -> (x("v") - x("u")) / x("t") }, "t" to { x -> (x("v") - x("u")) / x("a") }),
            relation("s = ut + ½at²",
                "s" to { x -> x("u") * x("t") + 0.5 * x("a") * x("t") * x("t") },
                "u" to { x -> (x("s") - 0.5 * x("a") * x("t") * x("t")) / x("t") },
                "a" to { x -> 2 * (x("s") - x("u") * x("t")) / (x("t") * x("t")) },
                "t" to { x ->
                    val a = 0.5 * x("a"); val b = x("u"); val c = -x("s")
                    val roots = if (a == 0.0) listOf(-c / b) else {
                        val d = b * b - 4 * a * c
                        if (d < 0) emptyList() else listOf((-b - sqrt(d)) / (2 * a), (-b + sqrt(d)) / (2 * a))
                    }
                    roots.filter { it >= 0 }.minOrNull() ?: Double.NaN
                }),
            relation("v² = u² + 2as",
                "v" to { x -> sqrt(x("u") * x("u") + 2 * x("a") * x("s")) },
                "u" to { x -> sqrt(x("v") * x("v") - 2 * x("a") * x("s")) },
                "a" to { x -> (x("v") * x("v") - x("u") * x("u")) / (2 * x("s")) },
                "s" to { x -> (x("v") * x("v") - x("u") * x("u")) / (2 * x("a")) }),
            relation("s = ½(u + v)t",
                "s" to { x -> 0.5 * (x("u") + x("v")) * x("t") }, "u" to { x -> 2 * x("s") / x("t") - x("v") },
                "v" to { x -> 2 * x("s") / x("t") - x("u") }, "t" to { x -> 2 * x("s") / (x("u") + x("v")) }),
        ),
        inputsNeeded = 3,
    )

    @Test fun ohmsLawFillsInTheRestAndSaysWhere() {
        val s = FormulaEngine.solve(ohm, mapOf("V" to 12.0, "R" to 4700.0))
        assertEquals(12.0 / 4700, s.values["I"]!!, 1e-15)
        assertEquals(144.0 / 4700, s.values["P"]!!, 1e-15)
        assertEquals("V = I·R", s.source["I"]!!.display)
        assertNull(s.conflict); assertEquals(0, s.missing)
    }
    @Test fun overSpecifiedInputsReportTheContradictedRelation() {
        val s = FormulaEngine.solve(ohm, mapOf("V" to 12.0, "I" to 1.0, "R" to 1.0))
        assertEquals("V = I·R", s.conflict!!.display)
    }
    @Test fun consistentOverSpecifiedInputsAreFine() {
        assertNull(FormulaEngine.solve(ohm, mapOf("V" to 12.0, "I" to 2.0, "R" to 6.0, "P" to 24.0)).conflict)
    }
    @Test fun tooFewValuesSayHowManyMore() { assertEquals(1, FormulaEngine.solve(ohm, mapOf("V" to 5.0)).missing) }
    @Test fun zeroAndNegativeInputsGiveMessagesNotNaN() {
        val s = FormulaEngine.solve(ohm, mapOf("V" to 5.0, "R" to 0.0))
        assertFalse(s.values.values.any { it.isNaN() || it.isInfinite() })
        assertTrue(s.problems.containsKey("I"))
    }
    @Test fun fallingTimeTakesThePositiveRoot() {
        val s = FormulaEngine.solve(kinematics, mapOf("u" to 0.0, "a" to 9.80665, "s" to 20.0))
        assertEquals(2.019619, s.values["t"]!!, 1e-6); assertEquals(19.805706, s.values["v"]!!, 1e-5)
    }
    @Test fun noRealSpeedIsAProblemNotAValue() {
        val s = FormulaEngine.solve(kinematics, mapOf("u" to 0.0, "a" to -9.8, "s" to 10.0))
        assertNull(s.values["v"]); assertTrue(s.problems.containsKey("v"))
    }

    @Test fun unsolvableVariableWaitsInsteadOfFailing() {
        // x = p·q, solvable for x and p but not q: with only p given it must wait, not report NaN.
        val set = FormulaSet("t", "t", listOf(v("x", Dimension.DIMENSIONLESS, ""), v("p", Dimension.DIMENSIONLESS, ""),
            v("q", Dimension.DIMENSIONLESS, "")),
            listOf(relation("x = p·q", setOf("q"), "x" to { x -> x("p") * x("q") }, "p" to { x -> x("x") / x("q") })), 2)
        val s = FormulaEngine.solve(set, mapOf("p" to 2.0))
        assertTrue(s.problems.isEmpty()); assertNull(s.values["x"]); assertEquals(1, s.missing)
        assertEquals(6.0, FormulaEngine.solve(set, mapOf("p" to 2.0, "q" to 3.0)).values["x"]!!, 0.0)
    }

    @Test fun ignoresForeignKeysAndNonFiniteGivens() {
        val s = FormulaEngine.solve(ohm, mapOf("V" to 5.0, "bogus" to 1.0, "I" to Double.NaN))
        assertNull(s.values["bogus"]); assertNull(s.values["I"]); assertEquals(1, s.missing)
    }
    @Test fun aGivenZeroIsNotContradictedByRoundingNoise() {
        assertNull(FormulaEngine.solve(kinematics, mapOf("u" to 0.0, "a" to 9.80665, "s" to 20.0)).conflict)
    }
}
