package com.l0gic0l.casiocalc.math.tools

import kotlin.math.abs
import kotlin.math.max

/** Reads the current SI value of a variable by key. */
typealias Values = (String) -> Double

/** A quantity in a formula set. [defaultUnit] is a [UnitDef.symbol]; [default] (SI) is used when left empty. */
class Variable(
    val key: String,
    val symbol: String,
    val name: String,
    val dimension: Dimension,
    val defaultUnit: String,
    val default: Double? = null,
)

/**
 * One equation, shown as [display], with a solver for each variable it can isolate. [uses] lists
 * every variable it reads; it defaults to the solver keys and must be given when the equation
 * involves a variable it cannot solve for (such as an angle with two roots).
 */
class Relation(
    val display: String,
    val solvers: Map<String, (Values) -> Double>,
    val uses: Set<String> = solvers.keys,
)

class FormulaSet(
    val id: String,
    val title: String,
    val variables: List<Variable>,
    val relations: List<Relation>,
    val inputsNeeded: Int,
    val note: String? = null,
)

class FormulaGroup(val id: String, val title: String, val sets: List<FormulaSet>)

data class Solution(
    val values: Map<String, Double>,
    val source: Map<String, Relation>,
    val conflict: Relation?,
    val problems: Map<String, String>,
    val missing: Int,
)

fun relation(display: String, vararg solvers: Pair<String, (Values) -> Double>): Relation =
    Relation(display, solvers.toMap())

/** A relation that also reads variables it has no solver for. */
fun relation(display: String, uses: Set<String>, vararg solvers: Pair<String, (Values) -> Double>): Relation =
    Relation(display, solvers.toMap(), uses + solvers.map { it.first })

object FormulaEngine {
    fun solve(set: FormulaSet, given: Map<String, Double>): Solution {
        val keys = set.variables.map { it.key }.toSet()
        val given = given.filter { (k, v) -> k in keys && v.isFinite() }
        val values = LinkedHashMap<String, Double>(given)
        for (v in set.variables) {
            val d = v.default
            if (v.key !in values && d != null) values[v.key] = d
        }
        val source = LinkedHashMap<String, Relation>()
        val problems = LinkedHashMap<String, String>()
        val read: Values = { k -> values[k] ?: Double.NaN }

        // Earlier relations take priority: after each new value the scan starts again from the top, so
        // a set can list its sign-safe forms (v = u + at) ahead of square-root ones (v² = u² + 2as).
        var changed = true
        while (changed) {
            changed = false
            for (r in set.relations) {
                val unknown = r.uses.filter { it !in values }
                if (unknown.size != 1 || unknown[0] !in r.solvers) continue
                val key = unknown[0]
                val result = r.solvers.getValue(key)(read)
                if (result.isNaN() || result.isInfinite()) {
                    problems[key] = "No real value from ${r.display}"
                } else {
                    values[key] = result
                    source[key] = r
                    problems.remove(key)
                    changed = true
                    break
                }
            }
        }

        // A relation holds when any of its solvers gives back the value already known. Checking every
        // form, not only the given variable's, keeps a square root's lost sign (v = −19.6 m/s) or a
        // quadratic's other root (t = 2 s, not 0 s) from reading as a contradiction.
        val conflict = set.relations.firstOrNull { r ->
            r.uses.all { it in values } && r.solvers.keys.any { it in given } &&
                r.solvers.none { (key, solver) -> agrees(solver(read), values.getValue(key)) }
        }

        val anyUnknown = set.variables.any { it.key !in values }
        val missing = if (anyUnknown) max(0, set.inputsNeeded - given.size) else 0
        return Solution(values, source, conflict, problems, missing)
    }

    private fun agrees(computed: Double, known: Double): Boolean {
        if (!computed.isFinite()) return false
        // Rounding noise around an exact zero (u = 0 recomputed as 1e-15) is not a contradiction.
        val noise = if (known == 0.0 || computed == 0.0) 1e-12 else 0.0
        return abs(computed - known) <= max(noise, 1e-6 * max(max(abs(computed), abs(known)), 1e-300))
    }
}
