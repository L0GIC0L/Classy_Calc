package com.l0gic0l.casiocalc.math.numeric

import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.dimError
import com.l0gic0l.casiocalc.math.eval.MatrixOps
import com.l0gic0l.casiocalc.math.num.BigRational
import com.l0gic0l.casiocalc.math.num.C
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import java.math.BigInteger
import kotlin.math.hypot
import kotlin.math.max

/** Eigenvalues and eigenvectors of a square matrix of real numbers. */
object Eigen {
    /** An eigenvalue, how many times it counts, and as many of its eigenvectors as are independent. */
    class Root(val value: Complex, val times: Int, val vectors: List<List<Complex>>)

    /**
     * Rational entries go through the characteristic polynomial, which gives exact values wherever they exist.
     * Rounded entries go through the QR algorithm, which does not make their round-off worse.
     */
    fun of(m: Value.Mat): List<Root> {
        if (m.rows != m.cols) dimError("square matrix required")
        if (m.cells.any { !it.isReal }) argError("the entries must be real")
        val n = m.rows
        val size = m.cells.maxOf { kotlin.math.abs(it.re.toDouble()) }
        val rational = m.cells.map { (it.re as? Real.Exact)?.takeIf { x -> x.isRational }?.a }
        val roots = if (null !in rational) {
            grouped(Equations.sortRoots(Equations.rationalRoots(characteristic(rational.filterNotNull(), n))))
        } else {
            val found = qr(Array(n) { i -> Array(n) { j -> Z(m[i, j].re.toDouble(), 0.0) } })
            // What lies this close to nothing is round-off.
            val dust = 1e-14 * n * size
            fun clean(x: Double) = if (kotlin.math.abs(x) <= dust) 0.0 else x
            val joined = Equations.joined(found) { max(1e-7 * it.abs, dust) }.map { (z, times) -> Complex.approx(clean(z.re), clean(z.im)) to times }
            Equations.sortRoots(joined.map { it.first }).map { z -> joined.first { it.first === z } }
        }
        return roots.map { (value, times) -> Root(value, times, vectors(m, value, size).take(times)) }
    }

    /** Equal values, each with the number of times it comes up. */
    private fun grouped(values: List<Complex>): List<Pair<Complex, Int>> {
        val out = ArrayList<Pair<Complex, Int>>()
        for (z in values) {
            val i = out.indexOfFirst { (o, _) -> if (z.isExact || o.isExact) o == z else size(C.sub(o, z)) <= 1e-13 * size(z) }
            if (i < 0) out += z to 1 else out[i] = out[i].first to out[i].second + 1
        }
        return out
    }

    private fun size(z: Complex) = hypot(z.re.toDouble(), z.im.toDouble())

    /** The coefficients of det(xI − A) from xⁿ down, by the Faddeev–LeVerrier method. */
    private fun characteristic(entries: List<BigRational>, n: Int): List<BigRational> {
        // Over a common denominator every step stays in whole numbers.
        val common = entries.fold(BigInteger.ONE) { acc, q -> acc * q.den / acc.gcd(q.den) }
        val a = entries.map { it.num * (common / it.den) }
        fun times(b: List<BigInteger>) = List(n * n) { k -> (0 until n).fold(BigInteger.ZERO) { sum, j -> sum + a[k / n * n + j] * b[j * n + k % n] } }
        val out = arrayListOf(BigRational.ONE)
        var product = a
        var scale = BigInteger.ONE
        for (k in 1..n) {
            val c = -(0 until n).fold(BigInteger.ZERO) { sum, i -> sum + product[i * (n + 1)] } / BigInteger.valueOf(k.toLong())
            scale *= common
            out += BigRational.of(c, scale)
            if (k < n) product = times(product.mapIndexed { i, x -> if (i % (n + 1) == 0) x + c else x })
        }
        return out
    }

    /** Eigenvalues by the QR algorithm with shifts, on complex numbers so that pairs need no special care. It uses [a] up. */
    private fun qr(a: Array<Array<Z>>): List<Z> {
        val out = ArrayList<Z>()
        for (last in a.size - 1 downTo 1) {
            var steps = 0
            while (true) {
                // When nothing is left beside it, the last number on the diagonal is an eigenvalue.
                val beside = (0 until last).sumOf { a[last][it].abs }
                if (beside <= 1e-16 * (0..last).sumOf { a[it][it].abs + a[it][last].abs }) break
                if (++steps > 1000) throw CalcException(ErrorKind.CANT_SOLVE)
                // Now and then another shift, for a matrix that the usual one leaves as it is.
                val shift = if (steps % 10 == 0) a[last][last] + Z(beside, beside / 3) else shift(a[last - 1][last - 1], a[last - 1][last], a[last][last - 1], a[last][last])
                for (i in 0..last) a[i][i] -= shift
                // A = QR by rotations of two rows at a time, and then RQ by the same rotations of columns.
                val turns = ArrayList<Turn>()
                for (j in 0 until last) for (i in j + 1..last) {
                    val h = hypot(a[j][j].abs, a[i][j].abs)
                    if (a[i][j].abs == 0.0) continue
                    val t = Turn(j, i, Z(a[j][j].re / h, a[j][j].im / h), Z(a[i][j].re / h, a[i][j].im / h))
                    turns += t
                    for (k in 0..last) {
                        val x = a[j][k]
                        val y = a[i][k]
                        a[j][k] = t.c.conjugate * x + t.s.conjugate * y
                        a[i][k] = t.c * y - t.s * x
                    }
                }
                for (t in turns) for (k in 0..last) {
                    val x = a[k][t.first]
                    val y = a[k][t.second]
                    a[k][t.first] = x * t.c + y * t.s
                    a[k][t.second] = y * t.c.conjugate - x * t.s.conjugate
                }
                for (i in 0..last) a[i][i] += shift
            }
            out += a[last][last]
        }
        return out + a[0][0]
    }

    /** A rotation of two rows that turns ([c], [s]) into (1, 0). */
    private class Turn(val first: Int, val second: Int, val c: Z, val s: Z)

    /** The eigenvalue of the 2×2 matrix (p, q; r, s) that lies nearest to s. */
    private fun shift(p: Z, q: Z, r: Z, s: Z): Z {
        val half = Z((p.re - s.re) / 2, (p.im - s.im) / 2)
        val root = squareRoot(half * half + q * r)
        val below = if ((half + root).abs >= (half - root).abs) half + root else half - root
        return if (below.abs == 0.0) s else s - q * r / below
    }

    private fun squareRoot(z: Z): Z {
        val size = z.abs
        val re = kotlin.math.sqrt((size + z.re).coerceAtLeast(0.0) / 2)
        val im = kotlin.math.sqrt((size - z.re).coerceAtLeast(0.0) / 2)
        return Z(re, if (z.im < 0) -im else im)
    }

    /** Independent solutions v of A·v = [value]·v. */
    private fun vectors(m: Value.Mat, value: Complex, size: Double): List<List<Complex>> {
        val n = m.rows
        val shifted = Value.Mat.build(n, n) { r, c -> if (r == c) C.sub(m[r, c], value) else m[r, c] }
        if (shifted.cells.all { it.isExact }) {
            val reduced = MatrixOps.rref(shifted)
            if (reduced.cells.all { it.isExact }) {
                val leading = (0 until n).mapNotNull { r -> (0 until n).firstOrNull { reduced[r, it] != Complex.ZERO } }
                return (0 until n).filter { it !in leading }.map { free ->
                    List(n) { i -> if (i == free) Complex.ONE else if (i in leading) C.neg(reduced[leading.indexOf(i), free]) else Complex.ZERO }
                }
            }
        }
        // Gauss–Jordan elimination with the largest number left as the pivot. One unknown stays free in any case.
        val a = Array(n) { i -> Array(n) { j -> shifted[i, j].let { Z(it.re.toDouble(), it.im.toDouble()) } } }
        val unknowns = IntArray(n) { it }
        var rank = 0
        while (rank < n - 1) {
            val (r, c) = (rank until n).flatMap { r -> (rank until n).map { r to it } }.maxBy { (r, c) -> a[r][c].abs }
            if (a[r][c].abs <= 1e-10 * size) break
            a[r] = a[rank].also { a[rank] = a[r] }
            for (row in a) row[c] = row[rank].also { row[rank] = row[c] }
            unknowns[c] = unknowns[rank].also { unknowns[rank] = unknowns[c] }
            for (i in 0 until n) {
                if (i == rank) continue
                val f = a[i][rank] / a[rank][rank]
                for (j in rank until n) a[i][j] -= f * a[rank][j]
            }
            rank++
        }
        return (rank until n).map { free ->
            val v = Array(n) { Z(0.0, 0.0) }
            v[unknowns[free]] = Z(1.0, 0.0)
            for (k in 0 until rank) v[unknowns[k]] = -(a[k][free] / a[k][k])
            // Its largest number is made 1.
            val largest = v.maxBy { it.abs }
            v.map { z -> (z / largest).let { Complex.approx(if (kotlin.math.abs(it.re) < 1e-15) 0.0 else it.re, if (kotlin.math.abs(it.im) < 1e-15) 0.0 else it.im) } }
        }
    }
}
