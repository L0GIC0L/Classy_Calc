package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.eval.MatrixOps
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MatrixOpsTest {
    private fun mat(rows: Int, cols: Int, vararg v: Long) = Value.Mat(rows, cols, v.map { Complex.of(it) })

    @Test fun trace() {
        assertEquals(Complex.of(5), MatrixOps.trace(mat(2, 2, 1, 2, 3, 4)))
        assertEquals(Complex.of(-4), MatrixOps.trace(mat(1, 1, -4)))
        assertThrows(CalcException::class.java) { MatrixOps.trace(mat(1, 2, 1, 2)) }
    }

    @Test fun rank() {
        assertEquals(2, MatrixOps.rank(mat(2, 2, 1, 2, 3, 4)))
        // The third row is twice the second less the first.
        assertEquals(2, MatrixOps.rank(mat(3, 3, 1, 2, 3, 4, 5, 6, 7, 8, 9)))
        assertEquals(1, MatrixOps.rank(mat(2, 3, 1, 2, 3, 2, 4, 6)))
        assertEquals(0, MatrixOps.rank(mat(2, 2, 0, 0, 0, 0)))
        assertEquals(2, MatrixOps.rank(mat(4, 2, 0, 1, 0, 2, 3, 0, 0, 5)))
    }
}
