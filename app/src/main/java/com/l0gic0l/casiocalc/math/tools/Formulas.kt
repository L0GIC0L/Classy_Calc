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

/** One equation, shown as [display], with a solver for each variable it can isolate. */
class Relation(val display: String, val solvers: Map<String, (Values) -> Double>)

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

object FormulaEngine {
    fun solve(set: FormulaSet, given: Map<String, Double>): Solution {
        val values = LinkedHashMap<String, Double>(given)
        for (v in set.variables) {
            val d = v.default
            if (v.key !in values && d != null) values[v.key] = d
        }
        val source = LinkedHashMap<String, Relation>()
        val problems = LinkedHashMap<String, String>()
        val read: Values = { k -> values[k] ?: Double.NaN }

        var changed = true
        while (changed) {
            changed = false
            for (r in set.relations) {
                val unknown = r.solvers.keys.filter { it !in values }
                if (unknown.size != 1) continue
                val key = unknown[0]
                val result = r.solvers.getValue(key)(read)
                if (result.isNaN() || result.isInfinite()) {
                    problems[key] = "No real value from ${r.display}"
                } else {
                    values[key] = result
                    source[key] = r
                    problems.remove(key)
                    changed = true
                }
            }
        }

        var conflict: Relation? = null
        loop@ for (r in set.relations) {
            if (!r.solvers.keys.all { it in values } || r.solvers.keys.none { it in given }) continue
            for ((key, solver) in r.solvers) {
                if (key !in given) continue
                val computed = solver(read)
                val g = given.getValue(key)
                if (abs(computed - g) > 1e-6 * max(max(abs(computed), abs(g)), 1e-300)) {
                    conflict = r
                    break@loop
                }
            }
        }

        val anyUnknown = set.variables.any { it.key !in values }
        val missing = if (anyUnknown) max(0, set.inputsNeeded - given.size) else 0
        return Solution(values, source, conflict, problems, missing)
    }
}
