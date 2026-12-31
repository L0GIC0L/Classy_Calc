package com.l0gic0l.casiocalc.math.graph

import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.num.BigRational
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.parse.Expr
import com.l0gic0l.casiocalc.math.parse.Parser
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlinx.serialization.Serializable

/** The letters of the memory that a function of [variable] reads, such as A and B in A·sin(BX). */
fun lettersIn(row: MathRow, variable: String): Set<String> {
    if (row.isEmpty) return emptySet()
    val expr = try { Parser.parse(row) } catch (e: CalcException) { return emptySet() }
    val names = LinkedHashSet<String>()
    // A letter that a sum counts with is not read from the memory.
    val counted = HashSet<String>()
    expr.walk { if (it is Expr.Var) names += it.name else if (it is Expr.Tpl) it.variable?.let(counted::add) }
    return names - counted - variable
}

/** The numbers a letter can be moved through. */
@Serializable
data class LetterRange(val from: Double = -5.0, val to: Double = 5.0) {
    val span: Double get() = to - from

    /** Wide enough for [value] too, which may have been stored elsewhere. */
    fun around(value: Double) = if (!value.isFinite() || value in from..to) this else LetterRange(minOf(from, value), maxOf(to, value))

    /** A round number between 50 and 500 of which make up the whole range. */
    val step: Double get() = 10.0.pow(floor(log10(span / 50)))

    /** The round number closest to [value]; [fine] times as many of them are allowed. */
    fun snap(value: Double, fine: Int = 1): Double = (round(value / step * fine) * (step / fine)).coerceIn(from, to)

    /** Where a letter that started at [start] is after [seconds] of going up and down, once each way in [sweep] seconds. */
    fun swing(start: Double, seconds: Double, sweep: Double = 6.0): Double {
        val at = ((start - from) / span + seconds / sweep).mod(2.0)
        return from + span * (if (at <= 1) at else 2 - at)
    }
}

/** A number as the memory keeps it: a short decimal stays exact, so that it is 0.3 in Run-Matrix too. */
fun exactValue(v: Double): Value {
    if (v == 0.0) return Value.of(0)
    val q = BigRational.approximate(v, 1_000_000, 1e-12)
    return Value.of(if (q != null) Real.of(q) else Real.approx(v))
}
