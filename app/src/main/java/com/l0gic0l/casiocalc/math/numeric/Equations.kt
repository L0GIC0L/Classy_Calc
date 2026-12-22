package com.l0gic0l.casiocalc.math.numeric

import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.eval.MatrixOps
import com.l0gic0l.casiocalc.math.num.BigRational
import com.l0gic0l.casiocalc.math.num.C
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** A complex number in doubles, for numeric work. */
internal data class Z(val re: Double, val im: Double) {
    operator fun plus(o: Z) = Z(re + o.re, im + o.im)
    operator fun minus(o: Z) = Z(re - o.re, im - o.im)
    operator fun unaryMinus() = Z(-re, -im)
    operator fun times(o: Z) = Z(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun div(o: Z): Z {
        val d = o.re * o.re + o.im * o.im
        return Z((re * o.re + im * o.im) / d, (im * o.re - re * o.im) / d)
    }
    val conjugate get() = Z(re, -im)
    val abs get() = hypot(re, im)
}

/** Solvers behind the Equation mode. */
object Equations {

    sealed class LinearResult {
        data class Unique(val values: List<Complex>) : LinearResult()
        data object Infinite : LinearResult()
        data object NoSolution : LinearResult()
    }

    /** Solves the n×(n+1) augmented system exactly when the coefficients are exact. */
    fun solveLinear(augmented: Value.Mat): LinearResult {
        val n = augmented.rows
        if (augmented.cols != n + 1) argError("augmented matrix")
        val reduced = MatrixOps.rref(augmented)
        fun zero(z: Complex) = z.re.isZero && z.im.isZero
        for (r in 0 until n) {
            val coeffZero = (0 until n).all { zero(reduced[r, it]) }
            if (coeffZero) {
                return if (zero(reduced[r, n])) LinearResult.Infinite else LinearResult.NoSolution
            }
        }
        return LinearResult.Unique((0 until n).map { reduced[it, n] })
    }

    // ---- polynomials -----------------------------------------------------------------------
    // Coefficients are listed from the highest power down.

    /**
     * All complex roots of a polynomial in doubles. The Durand–Kerner method finds them roughly, and then the same steps
     * with the polynomial worked out to 50 digits make them right to the last digit or two.
     */
    private fun numericRoots(p: List<BigRational>): List<Z> {
        val zeros = List(p.takeLastWhile { it.isZero }.size) { Z(0.0, 0.0) }
        val monic = p.dropLast(zeros.size).map { it / p[0] }
        val n = monic.size - 1
        if (n < 1) return zeros
        // Measured in units of about the largest root, 2 to the power [unit], nothing overflows.
        val unit = ceil((1..n).filter { !monic[it].isZero }.maxOf { j -> (monic[j].num.bitLength() - monic[j].den.bitLength()).toDouble() / j }).toInt()
        val digits = MathContext(50)
        val exact = monic.mapIndexed { j, c -> BigDecimal(c.num).divide(BigDecimal(c.den), digits).multiply(BigDecimal(2).pow(-unit * j, digits), digits) }
        val rough = exact.map { Z(it.toDouble(), 0.0) }
        val radius = 1 + rough.drop(1).maxOf { it.abs }
        var roots = List(n) { k ->
            val angle = 2 * Math.PI * k / n + 0.4
            Z(radius * cos(angle), radius * sin(angle))
        }

        /** Moves every root by one step, and gives the largest of the steps compared with its root. */
        fun step(value: (Z) -> Z): Double {
            var largest = 0.0
            roots = roots.mapIndexed { i, z ->
                var others = Z(1.0, 0.0)
                roots.forEachIndexed { j, o -> if (i != j) others *= z - o }
                val move = value(z) / others
                if (!move.abs.isFinite()) return@mapIndexed z
                largest = max(largest, move.abs / max(z.abs, 1e-300))
                z - move
            }
            return largest
        }

        /** The polynomial at [z] by Horner's rule, to 50 digits. */
        fun precise(z: Z): Z {
            val x = BigDecimal(z.re)
            val y = BigDecimal(z.im)
            var re = BigDecimal.ZERO
            var im = BigDecimal.ZERO
            for (c in exact) {
                val next = (re * x - im * y + c).round(digits)
                im = (re * y + im * x).round(digits)
                re = next
            }
            return Z(re.toDouble(), im.toDouble())
        }

        var left = 500
        while (step { z -> rough.fold(Z(0.0, 0.0)) { sum, c -> sum * z + c } } > 1e-12 && left > 0) left--
        left = 20
        while (step(::precise) > 1e-16 && left > 0) left--
        // The imaginary part of a real root is nothing but round-off.
        return zeros + roots.map { Z(Math.scalb(it.re, unit), if (abs(it.im) < 1e-14 * it.abs) 0.0 else Math.scalb(it.im, unit)) }
    }

    private fun evaluate(p: List<BigRational>, x: BigRational): BigRational = p.fold(BigRational.ZERO) { sum, c -> sum * x + c }

    /** Long division: the quotient, and the remainder without leading zeros. */
    private fun divide(p: List<BigRational>, by: List<BigRational>): Pair<List<BigRational>, List<BigRational>> {
        val rest = p.toMutableList()
        val quotient = (0..p.size - by.size).map { i ->
            val q = rest[i] / by[0]
            for (j in by.indices) rest[i + j] -= q * by[j]
            q
        }
        return quotient to rest.drop(quotient.size).dropWhile { it.isZero }
    }

    /** The greatest common divisor of two polynomials. */
    private fun commonDivisor(p: List<BigRational>, q: List<BigRational>): List<BigRational> {
        var a = p
        var b = q
        while (b.isNotEmpty()) {
            val rest = divide(a, b).second
            a = b
            // A leading 1 keeps the numbers small.
            b = rest.map { it / rest[0] }
        }
        return a
    }

    /**
     * The roots of a polynomial with rational coefficients: exact where they are rational or belong to a rational
     * quadratic factor, and otherwise numeric. Numeric methods are poor at repeated roots, so those are taken apart first.
     */
    internal fun rationalRoots(p: List<BigRational>): List<Complex> {
        val n = p.size - 1
        if (n < 1) return emptyList()
        // A root that comes up m times is one of the derivative m − 1 times.
        val repeated = commonDivisor(p, p.dropLast(1).mapIndexed { i, c -> c * BigRational.of((n - i).toLong()) })
        if (repeated.size > 1) return rationalRoots(divide(p, repeated).first) + rationalRoots(repeated)
        val roots = ArrayList<Complex>()
        val numeric = numericRoots(p).toMutableList()
        var rest = p
        // Rational roots are guessed from the numeric ones and confirmed exactly.
        for (z in numeric.toList()) {
            val guess = if (z.im == 0.0) BigRational.approximate(z.re, 100_000, 1e-9) else null
            if (guess == null || !evaluate(rest, guess).isZero) continue
            roots += Complex(Real.of(guess))
            numeric -= z
            rest = divide(rest, listOf(BigRational.ONE, -guess)).first
        }
        // So are quadratic factors, from two roots that have a rational sum and product.
        search@ while (rest.size > 3) {
            for (i in numeric.indices) for (j in i + 1 until numeric.size) {
                val s = numeric[i] + numeric[j]
                val m = numeric[i] * numeric[j]
                if (abs(s.im) > 1e-9 * numeric[i].abs || abs(m.im) > 1e-9 * m.abs) continue
                val sum = if (s.abs < 1e-12 * numeric[i].abs) BigRational.ZERO else BigRational.approximate(s.re, 10_000, 1e-9) ?: continue
                val product = BigRational.approximate(m.re, 10_000, 1e-9) ?: continue
                val (quotient, remainder) = divide(rest, listOf(BigRational.ONE, -sum, product))
                if (remainder.isNotEmpty()) continue
                roots += quadraticExact(BigRational.ONE, -sum, product)
                numeric.removeAt(j)
                numeric.removeAt(i)
                rest = quotient
                continue@search
            }
            break
        }
        return roots + when (rest.size) {
            1 -> emptyList()
            2 -> listOf(Complex(Real.of(-rest[1] / rest[0])))
            3 -> quadraticExact(rest[0], rest[1], rest[2])
            else -> numeric.map { Complex.approx(it.re, it.im) }
        }
    }

    /** Values that lie as close together as [near] allows are one value that round-off has split: their mean, and how many they are. */
    internal fun joined(values: List<Z>, near: (Z) -> Double): List<Pair<Z, Int>> {
        val left = values.toMutableList()
        val out = ArrayList<Pair<Z, Int>>()
        while (left.isNotEmpty()) {
            val group = left.filter { (it - left[0]).abs <= near(left[0]) }
            left -= group.toSet()
            out += Z(group.sumOf { it.re } / group.size, group.sumOf { it.im } / group.size) to group.size
        }
        return out
    }

    /** Exact roots of a·x² + b·x + c. */
    fun quadraticExact(a: BigRational, b: BigRational, c: BigRational): List<Complex> {
        val disc = b * b - BigRational.of(4) * a * c
        val twoA = BigRational.TWO * a
        val base = Real.of(-b / twoA)
        return if (disc.signum >= 0) {
            val s = R.div(R.sqrt(Real.of(disc)), Real.of(twoA))
            listOf(Complex(R.sub(base, s)), Complex(R.add(base, s))).sortedWith { x, y -> R.cmp(x.re, y.re) }
        } else {
            val s = R.div(R.sqrt(Real.of(-disc)), Real.of(twoA.abs()))
            listOf(Complex(base, s), Complex(base, R.neg(s)))
        }
    }

    /**
     * Roots of a polynomial given highest degree first. Exact rational coefficients give exact roots
     * wherever they exist (rational roots and quadratic factors); the rest are numeric.
     */
    fun polynomialRoots(coefficients: List<Real>): List<Complex> {
        val p = coefficients.dropWhile { it.isZero }
        if (p.size < 2) argError("polynomial degree")
        val exact = p.map { (it as? Real.Exact)?.takeIf { x -> x.isRational }?.a }
        if (null !in exact) return sortRoots(exact.filterNotNull().let(::rationalRoots))
        val rounded = numericRoots(p.mapIndexed { i, c -> exact[i] ?: BigRational.of(BigDecimal(c.toDouble())) })
        return sortRoots(joined(rounded) { 1e-7 * it.abs }.flatMap { (z, times) -> List(times) { Complex.approx(z.re, z.im) } })
    }

    /** Real roots ascending, then complex roots by real part with the positive imaginary part first. */
    internal fun sortRoots(roots: List<Complex>): List<Complex> {
        val (real, complex) = roots.partition { it.isReal }
        return real.sortedBy { it.re.toDouble() } +
            complex.sortedWith(compareBy<Complex>({ it.re.toDouble() }, { -it.im.toDouble() }))
    }

    /** Evaluates the polynomial at a complex point; used to check results. */
    fun evaluate(coefficients: List<Real>, x: Complex): Complex {
        var acc = Complex.ZERO
        for (c in coefficients) acc = C.add(C.mul(acc, x), Complex(c))
        return acc
    }
}
