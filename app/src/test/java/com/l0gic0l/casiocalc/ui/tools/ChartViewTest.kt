package com.l0gic0l.casiocalc.ui.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

/** What the charts choose to show of a curve. */
class ChartViewTest {
    private fun curve(from: Double, to: Double, f: (Double) -> Double) = sampled(from, to, 241, f)

    @Test fun humpsAreSeenWhole() {
        val h = heightsOf(curve(-7.0, 7.0, ::sin))!!
        assertTrue("${h.low} … ${h.high}", h.low < -1.02 && h.low > -1.5 && h.high > 1.02 && h.high < 1.5)
    }

    @Test fun aNarrowPeakIsNotCutOff() {
        // Most of the samples are 0, yet the peak at 1 is what there is to see.
        val h = heightsOf(curve(-5.0, 5.0) { x -> exp(-10 * x * x) })!!
        assertTrue("${h.high}", h.high >= 1.0)
    }

    @Test fun polesAreCutOff() {
        for (f in listOf<(Double) -> Double>({ 1 / it }, { 1 / (it * it) }, ::tan)) {
            val v = curve(-5.0, 5.0, f)
            val most = v.filter { it.isFinite() }.maxOf { kotlin.math.abs(it) }
            val h = heightsOf(v)!!
            assertTrue("$most is shown up to ${h.high}", h.high < most / 2)
        }
    }

    @Test fun anExponentialDoesNotFlattenTheRest() {
        val h = heightsOf(curve(-5.0, 5.0) { exp(it) })!!
        assertTrue("${h.high}", h.high < 40)
    }

    @Test fun whatWasAskedForIsShownInFull() {
        val v = curve(-5.0, 5.0) { exp(it) }
        assertTrue(heightsOf(v, whole = 0..240)!!.high >= exp(5.0))
    }

    @Test fun theAxisIsAlwaysInSight() {
        val above = heightsOf(curve(0.0, 1.0) { 100 + it })!!
        assertTrue(above.low < 0 && above.high > 101)
        val below = heightsOf(curve(0.0, 1.0) { -100 - it })!!
        assertTrue(below.high > 0 && below.low < -101)
        val flat = heightsOf(FloatArray(5))!!
        assertTrue(flat.low < 0 && flat.high > 0)
    }

    @Test fun nothingToDraw() {
        assertNull(heightsOf(FloatArray(9) { Float.NaN }))
        assertNull(heightsOf())
    }

    @Test fun polynomialsShowTheirRootsAndTurns() {
        // x³ − 7x + 6 is 0 at −3, 1 and 2, and turns at ±√(7/3).
        val cubic = polynomialView(listOf(1.0, 0.0, -7.0, 6.0), listOf(-3.0, 1.0, 2.0))
        assertTrue(cubic.from < -3 && cubic.to > 2)
        assertTrue(cubic.high > 13.13 && cubic.low < -1.13)
        // x⁴ − 3x² + 2x + 5 has no real root: its turns are at 0.15, 5.35 and 5.
        val quartic = polynomialView(listOf(1.0, 0.0, -3.0, 2.0, 5.0), emptyList())
        assertTrue("${quartic.high}", quartic.high > 5.35 && quartic.low < 0)
        assertTrue(quartic.from < -1.37 && quartic.to > 1)
    }

    @Test fun aSingleRootIsInTheMiddle() {
        val line = polynomialView(listOf(1.0, -4.0), listOf(4.0))
        assertEquals(4.0, (line.from + line.to) / 2, 1e-12)
        assertTrue(line.low < 0 && line.high > 0)
    }
}
