package com.l0gic0l.casiocalc.math.tools

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every formula screen against answers worked out elsewhere: see formula-references.txt. */
class FormulaReferenceTest {
    private class Quantity(val key: String, val si: Double)
    private class Case(val text: String, val set: FormulaSet, val given: List<Quantity>, val expected: List<Quantity>, val tolerance: Double)

    private val cases: List<Case> by lazy {
        val text = checkNotNull(javaClass.classLoader!!.getResourceAsStream("formula-references.txt")).bufferedReader().readText()
        text.lines().filter { it.isNotBlank() && !it.startsWith("#") }.map(::case)
    }

    private fun case(line: String): Case {
        val (id, rest) = line.split(": ", limit = 2)
        val set = FormulaCatalog.sets[id] ?: error("no set $id")
        val body = rest.substringBefore(" ± ")
        val tolerance = if (" ± " in rest) rest.substringAfter(" ± ").removeSuffix(" %").toDouble() / 100 else 1e-6
        val (given, expected) = body.split(" -> ").map { side -> side.split(", ").map { quantity(set, it) } }
        return Case(line, set, given, expected, tolerance)
    }

    private fun quantity(set: FormulaSet, text: String): Quantity {
        val (key, value) = text.split("=")
        val variable = set.variables.firstOrNull { it.key == key } ?: error("${set.id} has no $key")
        val number = value.substringBefore(' ').toDouble()
        val symbol = value.substringAfter(' ', "")
        val unit = Units.find(variable.dimension, symbol) ?: error("${set.id}.$key has no unit '$symbol'")
        return Quantity(key, unit.toSi(number))
    }

    @Test fun answersMatchTheReferences() {
        val faults = mutableListOf<String>()
        for (c in cases) {
            val solution = FormulaEngine.solve(c.set, c.given.associate { it.key to it.si })
            solution.conflict?.let { faults += "${c.text}\n    contradicts ${it.display}" }
            for (e in c.expected) {
                val got = solution.values[e.key]
                if (got == null || abs(got - e.si) > c.tolerance * maxOf(abs(e.si), 1e-30)) faults += "${c.text}\n    ${e.key} is $got, not ${e.si} (SI)"
            }
        }
        assertTrue(faults.joinToString("\n", "${faults.size} wrong\n"), faults.isEmpty())
    }

    /** The older sets have their own tests in FormulaSetsTest and FormulaEngineTest. */
    @Test fun everySetHasAReference() {
        val elsewhere = setOf("ohm", "kinematics", "projectile", "pendulum", "force", "energy", "waves", "gravity")
        assertEquals(emptySet<String>(), FormulaCatalog.sets.keys - elsewhere - cases.map { it.set.id }.toSet())
    }
}
