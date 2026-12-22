package com.l0gic0l.casiocalc.math.tools

import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/** Reads the current SI value of a variable by key. */
typealias Values = (String) -> Double

/** A well-known value for a variable, such as copper's resistivity, offered as a chip. */
class Preset(val name: String, val si: Double)

/**
 * A quantity in a formula set. [defaultUnit] is a [UnitDef.symbol]; [default] (SI) is used when left
 * empty. [metricOnly] keeps [defaultUnit] even where US units are preferred (a wire's mm², say).
 */
class Variable(
    val key: String,
    val symbol: String,
    val name: String,
    val dimension: Dimension,
    val defaultUnit: String,
    val default: Double? = null,
    val presets: List<Preset> = emptyList(),
    val metricOnly: Boolean = false,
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

/** A variable whose key is its [symbol]; the unit is the SI base unit unless given. */
fun v(
    symbol: String,
    name: String,
    dimension: Dimension = Dimension.DIMENSIONLESS,
    unit: String = Units.base(dimension).symbol,
    default: Double? = null,
    presets: List<Preset> = emptyList(),
    metricOnly: Boolean = false,
): Variable = Variable(symbol, symbol, name, dimension, unit, default, presets, metricOnly)

/**
 * [result] = [k] · the product of every factor to its power, so P = I²·R is
 * `product("P = I²·R", "P", "I" to 2, "R" to 1)`. The inverse for each factor follows from the powers;
 * a square root takes the positive value.
 */
fun product(display: String, result: String, vararg factors: Pair<String, Number>, k: Double = 1.0): Relation {
    val powers = factors.associate { (key, p) -> key to p.toDouble() }
    fun rest(x: Values, except: String?): Double =
        powers.entries.fold(k) { acc, (key, p) -> if (key == except) acc else acc * raise(x(key), p) }
    val solvers = LinkedHashMap<String, (Values) -> Double>()
    solvers[result] = { x -> rest(x, null) }
    for ((key, p) in powers) solvers[key] = { x -> raise(x(result) / rest(x, key), 1 / p) }
    return Relation(display, solvers)
}

/** x to a power, exact for the whole numbers and halves that formulas are made of. */
private fun raise(x: Double, p: Double): Double = when (p) {
    1.0 -> x
    -1.0 -> 1 / x
    2.0 -> x * x
    -2.0 -> 1 / (x * x)
    0.5 -> sqrt(x)
    -0.5 -> 1 / sqrt(x)
    3.0 -> x * x * x
    1.0 / 3 -> cbrt(x)
    else -> x.pow(p)
}

/** [result] = the sum of the terms, each times its coefficient; every term can be solved for. */
fun sum(display: String, result: String, vararg terms: Pair<String, Number>, constant: Double = 0.0): Relation {
    val c = terms.associate { (key, n) -> key to n.toDouble() }
    fun rest(x: Values, except: String?): Double = c.entries.fold(constant) { acc, (key, n) -> if (key == except) acc else acc + n * x(key) }
    val solvers = LinkedHashMap<String, (Values) -> Double>()
    solvers[result] = { x -> rest(x, null) }
    for ((key, n) in c) solvers[key] = { x -> (x(result) - rest(x, key)) / n }
    return Relation(display, solvers)
}

/** 1/[result] = the sum of 1/term: resistors in parallel, capacitors in series, thin lenses. */
fun reciprocals(display: String, result: String, vararg terms: String): Relation {
    val solvers = LinkedHashMap<String, (Values) -> Double>()
    solvers[result] = { x -> 1 / terms.sumOf { 1 / x(it) } }
    for (key in terms) solvers[key] = { x -> 1 / (1 / x(result) - terms.sumOf { if (it == key) 0.0 else 1 / x(it) }) }
    return Relation(display, solvers)
}

/**
 * The value between [lo] and [hi] where [f] crosses zero, by bisection, or NaN if it does not change
 * sign: for the few formulas with no inverse in closed form. The search is on a logarithmic scale
 * when both ends are positive, as the unknown may be microfarads or megohms.
 */
fun crossing(lo: Double, hi: Double, f: (Double) -> Double): Double {
    val log = lo > 0 && hi > 0
    var a = if (log) ln(lo) else lo
    var b = if (log) ln(hi) else hi
    fun at(t: Double) = f(if (log) exp(t) else t)
    val low = at(a)
    if (low == 0.0) return lo
    if (!(low * at(b) <= 0)) return Double.NaN
    repeat(200) {
        val m = (a + b) / 2
        if (m == a || m == b) return@repeat
        if (at(m) * low > 0) a = m else b = m
    }
    return ((a + b) / 2).let { if (log) exp(it) else it }
}

object FormulaEngine {
    fun solve(set: FormulaSet, given: Map<String, Double>): Solution {
        val keys = set.variables.map { it.key }.toSet()
        val known = given.filter { (k, v) -> k in keys && v.isFinite() }
        val defaults = set.variables.filter { it.default != null && it.key !in known }.associate { it.key to it.default!! }
        val solution = solve(set, known, defaults)
        if (solution.conflict == null) return solution
        // A default is only an assumption: when it contradicts what was typed, work it out instead
        // (gravity from a pendulum's length and period, say).
        for (key in defaults.keys) {
            val without = solve(set, known, defaults - key)
            if (without.conflict == null && key in without.source) return without
        }
        return solution
    }

    private fun solve(set: FormulaSet, given: Map<String, Double>, defaults: Map<String, Double>): Solution {
        val values = LinkedHashMap<String, Double>(given)
        values.putAll(defaults)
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
