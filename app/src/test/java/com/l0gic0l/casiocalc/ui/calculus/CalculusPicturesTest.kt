package com.l0gic0l.casiocalc.ui.calculus

import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.cas.Calculus
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.eval.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which curves the Integral and Derivative screens draw, and how much of them. */
class CalculusPicturesTest {
    private fun integral(f: String, a: String? = null, b: String? = null) = Calculus.integral(row(f), a?.let(::row), b?.let(::row), Memory(), Settings())
    private fun derivative(f: String, at: String? = null, order: Int = 1) = Calculus.derivative(row(f), order, at?.let(::row), Memory(), Settings())
    private fun CurveView.at(curve: Int, x: Double): Float = curves[curve][Math.round((x - from) / (to - from) * (curves[curve].size - 1)).toInt()]

    @Test fun limitsComeInOrder() {
        assertEquals(1.0 to 3.0, limitsOf(integral("X", "3", "1")))
        assertNull(limitsOf(integral("X")))
        assertNull("nothing between them", limitsOf(integral("X", "2", "2")))
        assertNull("a letter has no place on the axis", limitsOf(integral("X", "0", "A")))
    }

    @Test fun aDefiniteIntegralShowsAllOfItsArea() {
        val v = integralView(integral("X{pow:3}", "0", "2"))!!
        assertEquals(1, v.curves.size)
        assertTrue(v.from < 0 && v.to > 2)
        assertTrue("${v.heights.high}", v.heights.high > 8)
        assertEquals(1f, v.at(0, 1.0), 0.05f)
    }

    @Test fun anIndefiniteOneShowsTheAntiderivativeToo() {
        val v = integralView(integral("2X"))!!
        assertEquals(2, v.curves.size)
        assertEquals(6f, v.at(0, 3.0), 1e-3f)
        assertEquals(9f, v.at(1, 3.0), 1e-3f)
    }

    @Test fun theDerivativeComesWithATangent() {
        // x² at 3: the slope is 6 and the tangent 6x − 9.
        val v = derivativeView(derivative("X{pow:2}", "3"))!!
        assertEquals(3, v.curves.size)
        assertEquals(3.0, (v.from + v.to) / 2, 1e-9)
        assertEquals(6f, v.at(1, 3.0), 1e-3f)
        assertEquals(9f, v.at(2, 3.0), 1e-3f)
        assertEquals(6f * v.to.toFloat() - 9f, v.curves[2].last(), 1e-3f)
        // Without a point, or for a second derivative, there is none.
        assertEquals(2, derivativeView(derivative("X{pow:2}"))!!.curves.size)
        assertEquals(2, derivativeView(derivative("X{pow:3}", "1", 2))!!.curves.size)
    }

    @Test fun otherLettersHaveNoCurve() {
        assertNull(integralView(integral("AX")))
        assertNull(derivativeView(derivative("AX")))
        assertNotNull(integralView(integral("πX")))
    }
}
