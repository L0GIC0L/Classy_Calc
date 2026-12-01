package com.l0gic0l.casiocalc.math.geometry

import com.l0gic0l.casiocalc.math.dimError
import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.math.eval.Trig
import com.l0gic0l.casiocalc.math.mathError
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value

/** Vector arithmetic in 2 or 3 dimensions, kept exact (|(1, 2, 3)| = √14) as the fx-991EX does. */
object Vectors {
    private fun check(a: List<Real>, b: List<Real>) {
        if (a.size != b.size) dimError("vectors must have the same dimension")
    }

    fun add(a: List<Real>, b: List<Real>) = a.zip(b) { x, y -> R.add(x, y) }.also { check(a, b) }

    fun sub(a: List<Real>, b: List<Real>) = a.zip(b) { x, y -> R.sub(x, y) }.also { check(a, b) }

    fun scale(a: List<Real>, k: Real) = a.map { R.mul(it, k) }

    fun dot(a: List<Real>, b: List<Real>): Real {
        check(a, b)
        return a.indices.fold(Real.ZERO as Real) { acc, i -> R.add(acc, R.mul(a[i], b[i])) }
    }

    /** a × b; 2D vectors are taken to lie in the xy-plane, so their product points along z. */
    fun cross(a: List<Real>, b: List<Real>): List<Real> {
        check(a, b)
        val (a1, a2, a3) = pad(a)
        val (b1, b2, b3) = pad(b)
        return listOf(
            R.sub(R.mul(a2, b3), R.mul(a3, b2)),
            R.sub(R.mul(a3, b1), R.mul(a1, b3)),
            R.sub(R.mul(a1, b2), R.mul(a2, b1)),
        )
    }

    private fun pad(a: List<Real>) = if (a.size == 3) a else a + Real.ZERO

    fun norm(a: List<Real>): Real = R.sqrt(dot(a, a))

    fun unit(a: List<Real>): List<Real> {
        val n = norm(a)
        if (n.isZero) mathError("the zero vector has no direction")
        return a.map { R.div(it, n) }
    }

    /** Angle between a and b in [unit]. */
    fun angle(a: List<Real>, b: List<Real>, unit: AngleUnit): Real {
        val n = R.mul(norm(a), norm(b))
        if (n.isZero) mathError("the zero vector has no direction")
        var cos = R.div(dot(a, b), n)
        val v = cos.toDouble()
        if (v > 1) cos = Real.ONE else if (v < -1) cos = R.neg(Real.ONE)
        return Trig.acos(cos, unit)
    }

    /** The projection of a onto b. */
    fun projection(a: List<Real>, b: List<Real>): List<Real> {
        val bb = dot(b, b)
        if (bb.isZero) mathError("cannot project onto the zero vector")
        return scale(b, R.div(dot(a, b), bb))
    }

    /** A vector as a one-row matrix, for natural display. */
    fun toValue(a: List<Real>): Value = Value.Mat(1, a.size, a.map { Complex(it) })
}
