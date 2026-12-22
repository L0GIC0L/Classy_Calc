package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Distributions
import com.l0gic0l.casiocalc.math.numeric.Inference
import com.l0gic0l.casiocalc.math.numeric.Inference.Sample
import com.l0gic0l.casiocalc.math.numeric.Inference.Tail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reference values from SciPy. */
class InferenceTest {
    private fun List<Inference.Row>.num(label: String) =
        ((first { it.label == label }.value as Value.Num).z.re.toDouble())

    @Test fun inverseDistributions() {
        assertEquals(2.228138851986274, Distributions.invT(0.975, 10.0), 1e-9)
        assertEquals(-2.228138851986274, Distributions.invT(0.025, 10.0), 1e-9)
        assertEquals(7.814727903251179, Distributions.invChi(0.95, 3.0), 1e-9)
        assertEquals(3.3258345304130104, Distributions.invF(0.95, 5.0, 10.0), 1e-9)
        assertEquals(5.0, Distributions.invBinom(0.5, 10.0, 0.5), 0.0)
        assertEquals(3.0, Distributions.invPoisson(0.5, 3.0), 0.0)
        assertEquals(1.0, Distributions.invGeo(0.5, 0.5), 0.0)
        assertEquals(2.0, Distributions.invGeo(0.75, 0.5), 0.0)
        // A large mean is found by bisection, not by counting up from 0.
        val big = Distributions.invPoisson(0.5, 1e7)
        assertEquals(1e7, big, 1.0)
        assertTrue(Distributions.poissonCdf(0.0, big, 1e7) >= 0.5)
        assertTrue(Distributions.poissonCdf(0.0, big - 1, 1e7) < 0.5)
        assertEquals(0.0, Distributions.invPoisson(0.01, 3.0), 0.0)
    }

    @Test fun hypergeometric() {
        assertEquals(0.43133719722856767, Distributions.hyperPdf(1.0, 5.0, 10.0, 50.0), 1e-12)
        assertEquals(1.0, Distributions.hyperCdf(0.0, 5.0, 5.0, 10.0, 50.0), 1e-12)
        assertEquals(1.0, Distributions.invHyper(0.5, 5.0, 10.0, 50.0), 0.0)
    }

    @Test fun zTests() {
        val one = Inference.zTest1(100.0, 15.0, Sample(105.0, null, 36.0), Tail.NE)
        assertEquals(2.0, one.num("z"), 1e-12)
        assertEquals(0.04550026389635839, one.num("p"), 1e-12)
        assertEquals(0.022750131948179195, Inference.zTest1(100.0, 15.0, Sample(105.0, null, 36.0), Tail.GT).num("p"), 1e-12)
        val prop = Inference.propZTest1(0.5, 60.0, 100.0, Tail.NE)
        assertEquals(2.0, prop.num("z"), 1e-12)
        val two = Inference.propZTest2(45.0, 100.0, 30.0, 100.0, Tail.NE)
        assertEquals(2.1908902300206647, two.num("z"), 1e-9)
        assertEquals(0.02845973691631055, two.num("p"), 1e-9)
    }

    @Test fun tTests() {
        val one = Inference.tTest1(5.0, Sample(5.1, 0.5, 25.0), Tail.NE)
        assertEquals(1.0, one.num("t"), 1e-12)
        assertEquals(0.327286881279785, one.num("p"), 1e-9)
        assertEquals(24.0, one.num("df"), 0.0)
        val pooled = Inference.tTest2(Sample(10.0, 2.0, 10.0), Sample(8.0, 2.0, 10.0), pooled = true, tail = Tail.NE)
        assertEquals(2.2360679775, pooled.num("t"), 1e-9)
        assertEquals(0.038249614516097694, pooled.num("p"), 1e-9)
        val welch = Inference.tTest2(Sample(10.0, 2.0, 10.0), Sample(8.0, 3.0, 15.0), pooled = false, tail = Tail.NE)
        assertEquals(22.992700729927005, welch.num("df"), 1e-9)
        assertEquals(2.0, welch.num("t"), 1e-12)
    }

    @Test fun fAndRegressionTests() {
        val f = Inference.fTest2(Sample(0.0, 2.0, 11.0), Sample(0.0, 1.0, 11.0), Tail.NE)
        assertEquals(4.0, f.num("F"), 1e-12)
        assertEquals(0.039162880000000025, f.num("p"), 1e-9)
        val x = listOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0)
        val y = listOf(2.1, 3.9, 6.2, 7.8, 10.1, 12.2)
        val reg = Inference.linRegTTest(x, y, null, Tail.NE)
        assertEquals(47.238424508018625, reg.num("t"), 1e-6)
        assertEquals(1.201360256021816e-06, reg.num("p"), 1e-12)
        assertEquals(2.02, reg.num("b"), 1e-12)
        assertEquals(0.178885438199983, reg.num("s"), 1e-12)
    }

    @Test fun chiSquare() {
        val gof = Inference.chiGof(listOf(50.0, 30.0, 20.0), listOf(40.0, 40.0, 20.0), 2.0)
        assertEquals(5.0, gof.num("χ²"), 1e-12)
        assertEquals(0.0820849986238988, gof.num("p"), 1e-12)
        val table = Value.Mat(2, 2, listOf(10, 20, 20, 10).map { Complex.of(it.toLong()) })
        val two = Inference.chiTwoWay(table)
        assertEquals(20.0 / 3, two.num("χ²"), 1e-12)
        assertEquals(0.009823274507519235, two.num("p"), 1e-12)
        assertEquals(1.0, two.num("df"), 0.0)
    }

    @Test fun intervals() {
        val z = Inference.zInterval1(0.95, 15.0, Sample(105.0, null, 36.0))
        assertEquals(105 - 1.959963984540054 * 2.5, z.num("Left"), 1e-9)
        assertEquals(105 + 1.959963984540054 * 2.5, z.num("Right"), 1e-9)
        // 95 means 95 %.
        assertEquals(z.num("Left"), Inference.zInterval1(95.0, 15.0, Sample(105.0, null, 36.0)).num("Left"), 0.0)
        val t = Inference.tInterval1(0.95, Sample(5.1, 0.5, 25.0))
        assertEquals(2.0638985616280245 * 0.1, t.num("ME"), 1e-9)
        assertThrows(CalcException::class.java) { Inference.zInterval1(100.0, 15.0, Sample(105.0, null, 36.0)) }
        assertThrows(CalcException::class.java) { Inference.zInterval1(0.0, 15.0, Sample(105.0, null, 36.0)) }
    }

    @Test fun samplesFromLists() {
        val s = Sample.of(listOf(1.0, 2.0, 3.0, 4.0))
        assertEquals(2.5, s.mean, 1e-12)
        assertEquals(1.2909944487358056, s.sd!!, 1e-12)
        assertEquals(4.0, s.n, 0.0)
    }

    /** The example of the Wikipedia article on one-way analysis of variance, and unequal groups from SciPy's f_oneway. */
    @Test fun anova() {
        val a = listOf(6.0, 8.0, 4.0, 5.0, 3.0, 4.0)
        val b = listOf(8.0, 12.0, 9.0, 11.0, 6.0, 8.0)
        val c = listOf(13.0, 9.0, 11.0, 8.0, 7.0, 12.0)
        val r = Inference.anova(listOf(a, b, c))
        assertEquals(9.264705882352942, r.num("F"), 1e-9)
        assertEquals(0.0023987773293929083, r.num("p"), 1e-9)
        assertEquals(2.0, r.num("df₁"), 0.0)
        assertEquals(15.0, r.num("df₂"), 0.0)
        assertEquals(84.0, r.num("SS₁"), 1e-9)
        assertEquals(68.0, r.num("SS₂"), 1e-9)
        assertEquals(42.0, r.num("MS₁"), 1e-9)
        assertEquals(4.533333333333333, r.num("MS₂"), 1e-9)
        val unequal = Inference.anova(listOf(listOf(24.1, 23.8, 25.0, 24.4), listOf(25.5, 26.1, 25.9), listOf(23.9, 24.6, 24.2, 24.8, 24.0)))
        assertEquals(14.907887771307552, unequal.num("F"), 1e-8)
        assertEquals(0.0013917271104372316, unequal.num("p"), 1e-9)
        assertEquals(0.41821932930868655, unequal.num("sp"), 1e-9)
        // Two groups are the pooled t test: F = t².
        assertEquals(12.0, Inference.anova(listOf(a, b)).num("F"), 1e-9)
        assertEquals(0.0060808479270885365, Inference.anova(listOf(a, b)).num("p"), 1e-9)
        assertThrows(CalcException::class.java) { Inference.anova(listOf(a)) }
        assertThrows(CalcException::class.java) { Inference.anova(listOf(listOf(1.0), listOf(2.0))) }
        // Groups without any spread have no F.
        assertThrows(CalcException::class.java) { Inference.anova(listOf(listOf(1.0, 1.0), listOf(2.0, 2.0))) }
    }

    /** The areas on the two sides of any point make up the whole, wherever the point lies. */
    @Test fun bothSidesMakeOne() {
        val end = Double.POSITIVE_INFINITY
        val cdfs = mapOf<String, Pair<Double, (Double, Double) -> Double>>(
            "normal" to (-end to { a, b -> Distributions.normCdf(a, b, 1.0, 0.5) }),
            "t" to (-end to { a, b -> Distributions.tCdf(a, b, 4.5) }),
            "chi-square" to (0.0 to { a, b -> Distributions.chiCdf(a, b, 7.0) }),
            "F" to (0.0 to { a, b -> Distributions.fCdf(a, b, 3.0, 12.0) }),
        )
        for ((name, d) in cdfs) {
            val (start, cdf) = d
            assertEquals("$name, all of it", 1.0, cdf(start, end), 1e-14)
            for (x in listOf(-3.0, -0.2, 0.0, 1e-9, 0.4, 1.0, 1.7, 5.0, 40.0, 1e6)) {
                if (x < start) continue
                assertEquals("$name at $x", 1.0, cdf(start, x) + cdf(x, end), 1e-12)
                assertEquals("$name from $x to $x", 0.0, cdf(x, x), 0.0)
            }
        }
    }

    /** Very small areas keep their digits, on the right as well as on the left. SciPy's sf functions. */
    @Test fun smallAreas() {
        fun near(expected: Double, x: Double) = assertEquals(1.0, x / expected, 1e-10)
        val inf = Double.POSITIVE_INFINITY
        near(1.5239706048320995e-23, Distributions.chiCdf(100.0, inf, 1.0))
        near(5.878230727906921e-13, Distributions.chiCdf(60.0, inf, 3.0))
        near(5.018027541135014e-29, Distributions.fCdf(500.0, inf, 2.0, 40.0))
        near(1.4113708055801921e-11, Distributions.fCdf(0.0, 0.001, 8.0, 40.0))
        near(2.7900927075996303e-13, Distributions.tCdf(12.0, inf, 30.0))
        near(2.7900927075996303e-13, Distributions.tCdf(-inf, -12.0, 30.0))
        near(2.2571768119076647e-19, 2 * Distributions.normCdf(9.0, inf))
        near(4.9262933267345764e-08, Distributions.tCdf(8.0, 9.0, 20.0))
        // An upper bound typed as 1E99 is as good as none.
        near(1.5239706048320995e-23, Distributions.chiCdf(100.0, 1e99, 1.0))
        near(5.018027541135014e-29, Distributions.fCdf(500.0, 1e99, 2.0, 40.0))
        val observed = Value.Mat(2, 2, listOf(90L, 10L, 10L, 90L).map { Complex.of(it) })
        near(1.1224297172982905e-29, Inference.chiTwoWay(observed).num("p"))
    }
}
