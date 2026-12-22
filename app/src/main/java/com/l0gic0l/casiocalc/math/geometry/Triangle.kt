package com.l0gic0l.casiocalc.math.geometry

import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.math.eval.Trig
import com.l0gic0l.casiocalc.math.mathError
import com.l0gic0l.casiocalc.math.num.BigRational
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real

/**
 * Solves a triangle from any three of its sides a, b, c and the angles A, B, C opposite them,
 * like the HP Prime's Triangle Solver. Arithmetic stays exact where it can (a 3-4-5 triangle has
 * a right angle of exactly 90°). Angles are in the calculator's angle unit.
 */
object Triangle {
    class Solution(val sides: List<Real>, val angles: List<Real>, val area: Real, val perimeter: Real)

    private val two = Real.of(2)

    /**
     * [sides] and [angles] hold three entries each, null where unknown. Returns one solution, or two
     * in the ambiguous side-side-angle case.
     */
    fun solve(sides: List<Real?>, angles: List<Real?>, unit: AngleUnit): List<Solution> {
        require(sides.size == 3 && angles.size == 3)
        val known = sides.count { it != null } + angles.count { it != null }
        if (known != 3) argError("enter exactly three values")
        if (sides.all { it == null }) argError("at least one side is needed")
        val half = Trig.fromDegrees(BigRational.of(180), unit)
        sides.forEach { if (it != null && it.signum() <= 0) argError("sides must be positive") }
        angles.forEach { if (it != null && (it.signum() <= 0 || R.cmp(it, half) >= 0)) argError("angles must be between 0 and ${halfTurnText(unit)}") }

        val s = sides.toMutableList()
        val g = angles.toMutableList()
        val knownSides = s.count { it != null }
        val solutions: List<Pair<List<Real>, List<Real>>> = when (knownSides) {
            3 -> listOf(sss(s.map { it!! }, unit))
            2 -> {
                val missing = s.indexOfFirst { it == null }
                val k = g.indexOfFirst { it != null }
                if (k == missing) {
                    // Side-angle-side: the angle sits between the two known sides.
                    val (j, l) = others(k)
                    s[k] = lawOfCosinesSide(s[j]!!, s[l]!!, g[k]!!, unit)
                    listOf(sss(s.map { it!! }, unit))
                } else ssa(s, g, k, half, unit)
            }
            else -> {
                // One side and two angles: the third angle makes a half turn.
                val missing = g.indexOfFirst { it == null }
                val (j, l) = others(missing)
                g[missing] = R.sub(R.sub(half, g[j]!!), g[l]!!)
                if (g[missing]!!.signum() <= 0) mathError("the angles add up to a half turn or more")
                val k = s.indexOfFirst { it != null }
                val ratio = R.div(s[k]!!, Trig.sin(g[k]!!, unit))
                listOf(List(3) { i -> s[i] ?: R.mul(ratio, Trig.sin(g[i]!!, unit)) } to g.map { it!! })
            }
        }
        return solutions.map { (sd, an) ->
            val area = R.div(R.mul(R.mul(sd[1], sd[2]), Trig.sin(an[0], unit)), two)
            Solution(sd, an, area, R.add(R.add(sd[0], sd[1]), sd[2]))
        }
    }

    private fun halfTurnText(unit: AngleUnit) = when (unit) {
        AngleUnit.DEG -> "180°"
        AngleUnit.RAD -> "π"
        AngleUnit.GRA -> "200 grad"
    }

    private fun others(i: Int) = ((i + 1) % 3) to ((i + 2) % 3)

    /** The side opposite angle [angle] between sides [p] and [q]. */
    private fun lawOfCosinesSide(p: Real, q: Real, angle: Real, unit: AngleUnit): Real {
        val sq = R.sub(R.add(R.mul(p, p), R.mul(q, q)), R.mul(R.mul(R.mul(two, p), q), Trig.cos(angle, unit)))
        return R.sqrt(if (sq.signum() < 0) Real.ZERO else sq)
    }

    /** The angle opposite [p], between sides [q] and [r]. */
    private fun lawOfCosinesAngle(p: Real, q: Real, r: Real, unit: AngleUnit): Real {
        val cos = R.div(R.sub(R.add(R.mul(q, q), R.mul(r, r)), R.mul(p, p)), R.mul(R.mul(two, q), r))
        return Trig.acos(clamp(cos), unit)
    }

    /** Rounding can push a cosine or sine just past ±1; nothing larger is let through. */
    private fun clamp(x: Real): Real {
        val v = x.toDouble()
        return when {
            v > 1 && v < 1 + 1e-12 -> Real.ONE
            v < -1 && v > -1 - 1e-12 -> R.neg(Real.ONE)
            else -> x
        }
    }

    private fun sss(s: List<Real>, unit: AngleUnit): Pair<List<Real>, List<Real>> {
        val d = s.map { it.toDouble() }
        for (i in 0..2) {
            val (j, l) = others(i)
            if (d[i] >= (d[j] + d[l]) * (1 - 1e-12)) mathError("no triangle has these sides")
        }
        return s to List(3) { i -> others(i).let { (j, l) -> lawOfCosinesAngle(s[i], s[j], s[l], unit) } }
    }

    /** Two sides and an angle opposite one of them: none, one or two triangles. */
    private fun ssa(s: List<Real?>, g: List<Real?>, k: Int, half: Real, unit: AngleUnit): List<Pair<List<Real>, List<Real>>> {
        // k: the known angle, opposite the known side s[k]; j: the other known side; l: the unknown side.
        val j = (0..2).first { it != k && s[it] != null }
        val l = 3 - k - j
        val sinJ = clamp(R.div(R.mul(s[j]!!, Trig.sin(g[k]!!, unit)), s[k]!!))
        if (sinJ.toDouble() > 1) mathError("no triangle fits")
        val first = Trig.asin(sinJ, unit)
        val candidates = listOf(first, R.sub(half, first))
        val out = ArrayList<Pair<List<Real>, List<Real>>>()
        for (angleJ in candidates) {
            val angleL = R.sub(R.sub(half, g[k]!!), angleJ)
            if (angleL.toDouble() <= 1e-12 * half.toDouble() || angleJ.signum() <= 0) continue
            if (out.any { kotlin.math.abs(it.second[j].toDouble() - angleJ.toDouble()) <= 1e-12 * half.toDouble() }) continue
            val angles = MutableList<Real?>(3) { null }
            angles[k] = g[k]; angles[j] = angleJ; angles[l] = angleL
            val sides = s.toMutableList()
            sides[l] = R.mul(R.div(s[k]!!, Trig.sin(g[k]!!, unit)), Trig.sin(angleL, unit))
            out += sides.map { it!! } to angles.map { it!! }
        }
        if (out.isEmpty()) mathError("no triangle fits")
        return out
    }
}
