package com.l0gic0l.casiocalc.math.numeric

import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.num.Real
import kotlin.math.abs
import kotlin.math.max

/** Polynomial inequalities such as x² − x − 2 > 0, as the fx-991EX's Inequality mode solves them. */
object Inequality {
    enum class Relation(val symbol: String) { GT(">"), GE("≥"), LT("<"), LE("≤") }

    /** One part of the solution set. A null end is ±∞. */
    sealed class Piece {
        data object All : Piece()
        data object None : Piece()
        data class Point(val x: Real) : Piece()
        data class Range(val lo: Real?, val loClosed: Boolean, val hi: Real?, val hiClosed: Boolean) : Piece()
    }

    /** Solves aₙxⁿ + … + a₀ [relation] 0 for real x; [coefficients] run from the highest power down. */
    fun solve(coefficients: List<Real>, relation: Relation): List<Piece> {
        if (coefficients.isEmpty() || coefficients[0].isZero) argError("the leading coefficient must not be 0")
        val doubles = coefficients.map { it.toDouble() }
        val roots = realRoots(coefficients)

        fun value(x: Double) = doubles.fold(0.0) { acc, c -> acc * x + c }
        fun holds(x: Double): Boolean {
            val v = value(x)
            return when (relation) {
                Relation.GT -> v > 0
                Relation.GE -> v >= 0
                Relation.LT -> v < 0
                Relation.LE -> v <= 0
            }
        }
        val strict = relation == Relation.GT || relation == Relation.LT
        val xs = roots.map { it.toDouble() }

        // The line splits into gaps and roots: gap 0, root 0, gap 1, root 1, …, gap n.
        // Each holds or not; runs that hold become one piece of the answer.
        val gapHolds = (0..roots.size).map { k ->
            val test = when {
                roots.isEmpty() -> 0.0
                k == 0 -> xs[0] - 1 - abs(xs[0])
                k == roots.size -> xs.last() + 1 + abs(xs.last())
                else -> (xs[k - 1] + xs[k]) / 2
            }
            holds(test)
        }
        val elements = buildList {
            for (k in 0..roots.size) {
                add(gapHolds[k])
                if (k < roots.size) add(!strict)
            }
        }
        val pieces = ArrayList<Piece>()
        var start = -1
        for (e in 0..elements.size) {
            val on = e < elements.size && elements[e]
            if (on && start < 0) start = e
            if (!on && start >= 0) {
                pieces += piece(start, e - 1, roots)
                start = -1
            }
        }
        return when {
            pieces.isEmpty() -> listOf(Piece.None)
            pieces.size == 1 && pieces[0] == Piece.Range(null, false, null, false) -> listOf(Piece.All)
            else -> pieces
        }
    }

    /** The piece made of elements [first]..[last] (even indices are gaps, odd ones roots). */
    private fun piece(first: Int, last: Int, roots: List<Real>): Piece {
        if (first == last && first % 2 == 1) return Piece.Point(roots[first / 2])
        val lo = if (first == 0) null else roots[(first - 1) / 2]
        val loClosed = first % 2 == 1
        val hi = if (last == 2 * roots.size) null else roots[last / 2]
        val hiClosed = last % 2 == 1
        return Piece.Range(lo, loClosed, hi, hiClosed)
    }

    /** Distinct real roots in increasing order, exact where the polynomial solver finds them so. */
    fun realRoots(coefficients: List<Real>): List<Real> {
        val all = Equations.polynomialRoots(coefficients)
        val real = all.filter { z ->
            z.isReal || (z.im is Real.Approx && abs(z.im.toDouble()) <= 1e-7 * max(1.0, abs(z.re.toDouble())))
        }.map { it.re }.sortedBy { it.toDouble() }
        val distinct = ArrayList<Real>()
        for (r in real) {
            val prev = distinct.lastOrNull()
            if (prev != null && abs(prev.toDouble() - r.toDouble()) <= 1e-9 * max(1.0, abs(r.toDouble()))) {
                // Keep the exact one of two equal roots.
                if (prev is Real.Approx && r is Real.Exact) distinct[distinct.size - 1] = r
                continue
            }
            distinct += r
        }
        return distinct
    }
}
