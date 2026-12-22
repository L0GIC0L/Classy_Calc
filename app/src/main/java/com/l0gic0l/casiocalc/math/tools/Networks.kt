package com.l0gic0l.casiocalc.math.tools

import java.math.BigDecimal
import kotlin.math.abs

/** Parts in series and in parallel, and pairs of standard values that come close to one that is not made. */
object Networks {
    fun sum(values: List<Double>): Double = values.sum()

    /** One over the sum of the reciprocals: resistors and inductors in parallel, capacitors in series. */
    fun reciprocal(values: List<Double>): Double = if (values.any { it == 0.0 }) 0.0 else 1 / values.sumOf { 1 / it }

    /** Two standard values whose [value] together is [error] (a fraction) off the target; [adding] when they simply add. */
    class Match(val a: Double, val b: Double, val adding: Boolean, val value: Double, val error: Double)

    /** The values of E[series] from 10^[from] up to 10^[to]. */
    private fun standard(series: Int, from: Int, to: Int): List<Double> =
        (from until to).flatMap { d -> ESeries.mantissas(series).map { BigDecimal.valueOf(it).scaleByPowerOfTen(d).toDouble() } }

    /** The best [count] pairs for [target], closest first; each value of one half is matched with the nearest for the other. */
    fun pairs(target: Double, series: Int, count: Int = 6): List<Match> {
        if (!(target > 0) || !target.isFinite()) return emptyList()
        val decade = Math.floor(Math.log10(target)).toInt()
        val values = standard(series, decade - 3, decade + 4)
        val found = ArrayList<Match>()
        for (a in values) {
            for (b in around(values, target - a)) if (b <= a) (a + b).let { found += Match(a, b, true, it, it / target - 1) }
            if (a > target) for (b in around(values, 1 / (1 / target - 1 / a))) if (b >= a) (1 / (1 / a + 1 / b)).let { found += Match(a, b, false, it, it / target - 1) }
        }
        return found.sortedWith(compareBy({ Math.round(abs(it.error) * 1e9) }, { maxOf(it.a, it.b) / minOf(it.a, it.b) })).take(count)
    }

    /** The best pairs for a divider with [ratio] = V_out/V_in, the upper resistor first, between 1 kΩ and 1 MΩ. */
    fun dividers(ratio: Double, series: Int, count: Int = 6): List<Match> {
        if (!(ratio > 0 && ratio < 1)) return emptyList()
        // Both halves scale together, so one decade of the lower resistor holds every ratio there is.
        val upper = standard(series, 1, 8)
        val found = standard(series, 4, 5).flatMap { low ->
            around(upper, low * (1 / ratio - 1)).map { up -> (low / (low + up)).let { Match(up, low, true, it, it / ratio - 1) } }
        }
        return found.sortedWith(compareBy({ Math.round(abs(it.error) * 1e9) }, { it.b })).take(count)
    }

    /** The values just below and just above [x] in the sorted list. */
    private fun around(values: List<Double>, x: Double): List<Double> {
        if (!(x > 0)) return emptyList()
        val i = values.binarySearch(x).let { if (it < 0) -it - 1 else it }
        return listOfNotNull(values.getOrNull(i - 1), values.getOrNull(i))
    }
}
