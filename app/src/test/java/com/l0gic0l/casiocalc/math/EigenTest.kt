package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.eval.MatrixOps
import com.l0gic0l.casiocalc.math.num.BigRational
import com.l0gic0l.casiocalc.math.num.C
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Eigen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class EigenTest {
    private fun mat(n: Int, vararg v: Long) = Value.Mat(n, n, v.map { Complex.of(it) })
    private fun approx(n: Int, f: (Int, Int) -> Double) = Value.Mat.build(n, n) { r, c -> Complex.approx(f(r, c)) }
    private fun size(z: Complex) = hypot(z.re.toDouble(), z.im.toDouble())

    /** Every vector v of an eigenvalue x must satisfy A·v = x·v, and the eigenvalues must add up to the trace and multiply to the determinant. */
    private fun check(a: Value.Mat, tolerance: Double = 1e-9): List<Eigen.Root> {
        val roots = Eigen.of(a)
        assertEquals(a.rows, roots.sumOf { it.times })
        for (root in roots) {
            assertTrue("vectors of ${root.value}", root.vectors.size in 1..root.times)
            for (v in root.vectors) {
                val largest = v.maxOf(::size)
                assertTrue("a vector of zeros", largest > 0)
                for (i in 0 until a.rows) {
                    val left = (0 until a.cols).fold(Complex.ZERO) { sum, j -> C.add(sum, C.mul(a[i, j], v[j])) }
                    assertEquals("$i of A·v for ${root.value}", 0.0, size(C.sub(left, C.mul(root.value, v[i]))) / largest, tolerance)
                }
            }
        }
        val scale = a.cells.maxOf(::size).coerceAtLeast(1.0)
        val sum = roots.fold(Complex.ZERO) { s, r -> C.add(s, C.mul(Complex.of(r.times.toLong()), r.value)) }
        assertEquals("trace", 0.0, size(C.sub(sum, MatrixOps.trace(a))) / scale, tolerance)
        return roots
    }

    private fun values(a: Value.Mat) = check(a).flatMap { r -> List(r.times) { r.value } }

    @Test fun wholeNumbers() {
        val r = check(mat(2, 2, 1, 1, 2))
        assertEquals(listOf(Complex.of(1), Complex.of(3)), r.map { it.value })
        assertEquals(listOf(listOf(Complex.of(-1), Complex.of(1))), r[0].vectors)
        assertEquals(listOf(listOf(Complex.of(1), Complex.of(1))), r[1].vectors)
    }

    /** The golden ratio, in full. */
    @Test fun roots() {
        val root5 = R.sqrt(Real.of(5))
        val golden = R.div(R.add(Real.of(1), root5), Real.of(2))
        assertEquals(listOf(Complex(R.sub(Real.of(1), golden)), Complex(golden)), values(mat(2, 1, 1, 1, 0)))
    }

    @Test fun aQuarterTurnHasComplexOnes() {
        val i = Complex(Real.of(0), Real.of(1))
        assertEquals(listOf(i, C.neg(i)), values(mat(2, 0, -1, 1, 0)))
    }

    @Test fun repeatedValues() {
        val twice = check(mat(3, 2, 0, 0, 0, 2, 0, 0, 0, 3))
        assertEquals(listOf(2, 1), twice.map { it.times })
        assertEquals(2, twice[0].vectors.size)
        // A shear has only one direction that stays.
        val shear = check(mat(2, 1, 1, 0, 1)).single()
        assertEquals(2, shear.times)
        assertEquals(listOf(listOf(Complex.of(1), Complex.of(0))), shear.vectors)
        assertEquals(3, check(mat(3, 0, 0, 0, 0, 0, 0, 0, 0, 0)).single().vectors.size)
    }

    /** Irrational values that come up two or three times, which plain root finding gets wrong from the eighth digit on. */
    @Test fun repeatedRoots() {
        val golden = (1 + Math.sqrt(5.0)) / 2
        for (blocks in 2..3) {
            val n = 2 * blocks
            val a = Value.Mat.build(n, n) { r, c -> Complex.of(if (r / 2 == c / 2 && r % 2 + c % 2 < 2) 1 else 0) }
            val found = check(a)
            assertEquals(listOf(blocks, blocks), found.map { it.times })
            assertEquals(listOf(blocks, blocks), found.map { it.vectors.size })
            assertEquals(1 - golden, found[0].value.re.toDouble(), 1e-14)
            assertEquals(golden, found[1].value.re.toDouble(), 1e-14)
        }
    }

    /** NumPy's linalg.eig. */
    @Test fun againstNumPy() {
        val a = values(mat(3, 4, 1, 2, 1, 3, 0, 2, 0, 5)).map { it.re.toDouble() }
        listOf(1.85489731, 3.4760236, 6.66907909).zip(a).forEach { (e, x) -> assertEquals(e, x, 1e-8) }
        val entries = listOf("1.5", "0.2", "0.1", "0.3", "2.5", "0.4", "0.7", "0.1", "3.5")
        val b = values(Value.Mat(3, 3, entries.map { Complex(Real.of(BigRational.parseDecimal(it))) })).map { it.re.toDouble() }
        listOf(1.43540317, 2.46663492, 3.59796191).zip(b).forEach { (e, x) -> assertEquals(e, x, 1e-8) }
    }

    /** The second difference matrix, whose eigenvalues are known in closed form: 2 − 2cos(kπ/(n + 1)). */
    @Test fun secondDifferences() {
        for (n in 2..10) {
            val a = Value.Mat.build(n, n) { r, c -> Complex.of(if (r == c) 2 else if (r - c in -1..1) -1 else 0) }
            val found = values(a)
            for (k in 1..n) assertEquals("n = $n, k = $k", 2 - 2 * cos(k * PI / (n + 1)), found[k - 1].re.toDouble(), 1e-14)
        }
    }

    @Test fun anyMatrix() {
        val random = Random(7)
        for (n in 2..10) {
            check(Value.Mat.build(n, n) { _, _ -> Complex.of(random.nextLong(-9, 10)) })
            check(approx(n) { _, _ -> random.nextDouble(-50.0, 50.0) }, 1e-8)
        }
    }

    /** Two equal eigenvalues hidden by rounding: diag(1, 1, 2) turned by an odd angle. */
    @Test fun roundedRepeats() {
        val c = cos(0.7)
        val s = sin(0.7)
        val a = approx(3) { i, j -> (if (i == j) 1.0 else 0.0) + listOf(c, 0.6 * s, 0.8 * s).let { it[i] * it[j] } }
        val found = check(a)
        assertEquals(listOf(2, 1), found.map { it.times })
        assertEquals(1.0, found[0].value.re.toDouble(), 1e-12)
        assertEquals(2, found[0].vectors.size)
        assertEquals(2.0, found[1].value.re.toDouble(), 1e-12)
    }

    /** Turns that the QR algorithm would leave as they are without its odd shifts, and nothing where nothing should be. */
    @Test fun roundedTurnsAndShadows() {
        val k = cos(0.3)
        for (n in 3..6) {
            val turn = check(approx(n) { i, j -> if (i == (j + 1) % n) k else 0.0 })
            assertEquals(n, turn.size)
            for (r in turn) assertEquals(k, size(r.value), 1e-12)
        }
        // The shadow on a line: 1 along it and nothing across it.
        val line = listOf(cos(0.7), 0.6 * sin(0.7), 0.8 * sin(0.7))
        val shadow = check(approx(3) { i, j -> line[i] * line[j] })
        assertEquals(listOf(0.0, 1.0), shadow.map { it.value.re.toDouble() }.map { Math.rint(it * 1e13) / 1e13 })
        assertEquals(0.0, shadow[0].value.re.toDouble(), 0.0)
        assertEquals(2, shadow[0].vectors.size)
    }

    @Test fun onlySquareAndReal() {
        assertThrows(CalcException::class.java) { Eigen.of(Value.Mat(1, 2, listOf(Complex.of(1), Complex.of(2)))) }
        assertThrows(CalcException::class.java) { Eigen.of(Value.Mat(1, 1, listOf(Complex(Real.of(0), Real.of(1))))) }
    }
}
