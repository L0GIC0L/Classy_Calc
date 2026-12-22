package com.l0gic0l.casiocalc.math.tools

import com.l0gic0l.casiocalc.data.UnitSystem
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.round
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every formula against its own inverses. A slip in one solver (a missing 2, a sign, an upside-down
 * fraction) cannot agree with the others, so this covers all of them without writing one test each;
 * FormulaReferenceTest checks that the formulas themselves are the right ones.
 */
class FormulaRoundTripTest {
    private fun sample(v: Variable, random: Random): Double {
        fun between(a: Double, b: Double) = exp(random.nextDouble(ln(a), ln(b)))
        return when (v.dimension) {
            Dimension.ANGLE -> between(0.1, 0.7)
            Dimension.RATIO -> between(0.05, 0.9)
            Dimension.TEMPERATURE -> random.nextDouble(260.0, 420.0)
            Dimension.DECIBEL, Dimension.POWER_LEVEL, Dimension.VOLTAGE_LEVEL -> random.nextDouble(-20.0, 40.0)
            // A polygon needs three sides; elsewhere n counts turns, stages or people.
            Dimension.DIMENSIONLESS -> when (v.key) {
                "n" -> between(3.0, 12.0)
                "Γ", "ζ", "pf", "pf₁", "pf₂", "α", "β", "e", "ε", "η" -> between(0.05, 0.9)
                else -> between(1.1, 12.0)
            }
            else -> v.default?.takeIf { it != 0.0 }?.let { it * between(0.5, 2.0) } ?: (Units.find(v.dimension, v.defaultUnit)!!.factor * between(0.2, 20.0))
        }
    }

    private fun close(a: Double, b: Double, tolerance: Double = 1e-6) = abs(a - b) <= tolerance * max(max(abs(a), abs(b)), 1e-300)

    @Test fun everySolverUndoesTheOthers() {
        val faults = mutableListOf<String>()
        for (set in FormulaCatalog.sets.values) for (r in set.relations) {
            val random = Random(set.id.hashCode() * 31 + r.display.hashCode())
            val variables = r.uses.map { key -> set.variables.firstOrNull { it.key == key } ?: error("${set.id}: ${r.display} uses $key, which the set does not have") }
            for ((key, solver) in r.solvers) solver { read ->
                if (read !in r.uses || read == key) faults += "${set.id}: ${r.display} reads $read to find $key"
                1.5
            }
            if (faults.isNotEmpty()) continue
            // Half a guest has no birthday, and half a number is not on a ticket.
            val whole = if (set.id in setOf("birthdays", "lottery")) setOf("n", "k") else emptySet()
            val (first, forward) = r.solvers.entries.first()
            var checked = 0
            repeat(4000) {
                if (checked >= 8) return@repeat
                val x = variables.associate { v -> v.key to sample(v, random).let { if (v.key in whole) round(it) else it } }.toMutableMap()
                x[first] = forward { k -> x.getValue(k) }.takeIf { it.isFinite() } ?: return@repeat
                val back = r.solvers.entries.drop(1).associate { (key, solver) -> key to solver { k -> x.getValue(k) } }
                // Outside its range (a diode drop above the supply, say) a formula has no answer.
                if (back.values.any { !it.isFinite() }) return@repeat
                checked++
                for ((key, value) in back) {
                    if (close(value, x.getValue(key))) continue
                    // The other root of an equation is as good, as long as it solves the equation.
                    val again = forward { k -> if (k == key) value else x.getValue(k) }
                    if (!close(again, x.getValue(first))) faults += "${set.id}: ${r.display} gives $key = $value, not ${x[key]}, from $x"
                }
            }
            if (checked == 0) faults += "${set.id}: ${r.display} never had an answer"
        }
        assertTrue(faults.joinToString("\n"), faults.isEmpty())
    }

    /** Whatever is typed in, the relations of a set must not contradict each other. */
    @Test fun theRelationsOfASetAgree() {
        val faults = mutableListOf<String>()
        for (set in FormulaCatalog.sets.values) {
            val random = Random(set.id.hashCode())
            var answers = 0
            repeat(400) {
                val given = set.variables.shuffled(random).take(set.inputsNeeded).associate { it.key to sample(it, random) }
                val s = FormulaEngine.solve(set, given)
                if (s.source.isEmpty() || s.problems.isNotEmpty()) return@repeat
                answers++
                val x: Values = { k -> s.values.getValue(k) }
                // Two typed values may contradict each other (both ends of one relation); that is reported.
                if (s.conflict != null) return@repeat
                for (r in set.relations) {
                    if (!r.uses.all { it in s.values }) continue
                    if (r.solvers.none { (key, solver) -> solver(x).let { close(it, x(key), 1e-5) || abs(it - x(key)) < 1e-9 } }) {
                        faults += "${set.id}: ${r.display} does not hold for ${s.values} from ${given.keys}"
                    }
                }
            }
            if (answers == 0) faults += "${set.id}: ${set.inputsNeeded} values never gave an answer"
        }
        assertTrue(faults.take(40).joinToString("\n"), faults.isEmpty())
    }

    @Test fun setsAreWellFormed() {
        val sets = FormulaCatalog.sets.values
        assertEquals("two sets share an id", FormulaCatalog.groups.values.sumOf { it.sets.size } + 1, sets.size)
        for (set in sets) {
            assertTrue(set.id, set.id.all { it in 'a'..'z' || it in '0'..'9' })
            assertEquals("${set.id}: two variables share a key", set.variables.size, set.variables.map { it.key }.toSet().size)
            assertTrue("${set.id}: inputs", set.inputsNeeded in 1 until set.variables.size)
            for (v in set.variables) {
                assertTrue("${set.id}: ${v.key} is in no formula", set.relations.any { v.key in it.uses })
                for (system in UnitSystem.entries) {
                    val unit = Units.default(v, system)
                    assertTrue("${set.id}.${v.key}: ${unit.symbol}", Units.find(v.dimension, unit.symbol) != null)
                }
                assertTrue("${set.id}.${v.key}: presets", v.presets.map { it.name }.toSet().size == v.presets.size)
            }
        }
    }
}
