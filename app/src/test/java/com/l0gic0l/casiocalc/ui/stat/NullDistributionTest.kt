package com.l0gic0l.casiocalc.ui.stat

import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Inference
import com.l0gic0l.casiocalc.math.numeric.Inference.Sample
import com.l0gic0l.casiocalc.math.numeric.Inference.Tail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The picture under a hypothesis test shades exactly the area that the test gives as p. */
class NullDistributionTest {
    private val a = Sample(5.3, 1.1, 14.0)
    private val b = Sample(4.6, 0.7, 11.0)

    /** The shaded area by Simpson's rule, with the tails cut off where the density has died away. */
    private fun shaded(p: DistributionPlot): Double {
        val far = 400.0
        fun area(from: Double, to: Double): Double {
            if (to <= from) return 0.0
            val n = 200_000
            val h = (to - from) / n
            var sum = 0.0
            for (i in 0..n) {
                val y = p.density(from + i * h).takeIf { it.isFinite() } ?: 0.0
                sum += y * if (i == 0 || i == n) 1 else if (i % 2 == 1) 4 else 2
            }
            return sum * h / 3
        }
        val low = p.shadeFrom!!
        val high = p.shadeTo!!
        val start = if (p.from == 0.0) 0.0 else -far
        return if (p.outside) area(start, low) + area(high, far) else area(maxOf(low, start), minOf(high, far))
    }

    private fun check(name: String, rows: List<Inference.Row>, tail: Tail) {
        val plot = nullDistribution(rows, tail)
        assertNotNull(name, plot)
        val p = (rows.first { it.label == "p" }.value as Value.Num).z.re.toDouble()
        assertEquals("$name ${tail.name}", p, shaded(plot!!), 2e-5)
    }

    @Test fun shadedAreaIsP() {
        for (tail in Tail.entries) {
            check("z", Inference.zTest2(1.1, 0.7, a, b, tail), tail)
            check("t", Inference.tTest1(4.9, a, tail), tail)
            check("t pooled", Inference.tTest2(a, b, true, tail), tail)
            check("t Welch", Inference.tTest2(b, a, false, tail), tail)
            // Either sample may be the one that varies more.
            check("F", Inference.fTest2(a, b, tail), tail)
            check("F below 1", Inference.fTest2(b, a, tail), tail)
        }
        check("χ²", Inference.chiGof(listOf(18.0, 25.0, 17.0), listOf(20.0, 20.0, 20.0), 2.0), Tail.NE)
    }

    @Test fun nothingIsDrawnWhereTheStatisticIsInfinite() {
        // A perfect line has t = ∞.
        assertNull(nullDistribution(listOf(Inference.Row("t", Value.of(1)), Inference.Row("p", Value.of(0))), Tail.NE))
        assertNull(runCatching { nullDistribution(Inference.linRegTTest(listOf(1.0, 2.0, 3.0), listOf(2.0, 4.0, 6.0), null, Tail.NE), Tail.NE) }.getOrNull())
    }
}
