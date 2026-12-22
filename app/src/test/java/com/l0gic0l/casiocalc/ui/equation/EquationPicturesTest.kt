package com.l0gic0l.casiocalc.ui.equation

import com.l0gic0l.casiocalc.ui.graph.Viewport
import org.junit.Assert.assertEquals
import org.junit.Test

class EquationPicturesTest {
    private val view = Viewport(-6.0, 6.0, -4.0, 4.0, 300f, 200f)

    private fun check(a: Double, b: Double, c: Double) {
        val (p, q) = lineEnds(listOf(a, b, c), view)
        for ((x, y) in listOf(p, q)) assertEquals("$a x + $b y at ($x, $y)", c, a * x + b * y, 1e-9)
    }

    @Test fun linesRunFromEdgeToEdge() {
        // 2x + 3y = 12 is flat: from the left edge to the right.
        assertEquals((-6.0 to 8.0) to (6.0 to 0.0), lineEnds(listOf(2.0, 3.0, 12.0), view))
        // x = 3 is upright: from the bottom to the top.
        assertEquals((3.0 to -4.0) to (3.0 to 4.0), lineEnds(listOf(1.0, 0.0, 3.0), view))
        // y = −1 is level.
        assertEquals((-6.0 to -1.0) to (6.0 to -1.0), lineEnds(listOf(0.0, 1.0, -1.0), view))
    }

    @Test fun bothEndsLieOnTheLine() {
        check(2.0, 3.0, 12.0)
        check(-5.0, 0.001, 2.0)
        check(1e-6, -1e-6, 3e-6)
        check(1000.0, 1.0, -7.0)
    }
}
