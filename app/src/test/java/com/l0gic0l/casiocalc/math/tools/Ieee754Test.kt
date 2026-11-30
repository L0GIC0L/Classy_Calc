package com.l0gic0l.casiocalc.math.tools

import com.l0gic0l.casiocalc.math.tools.FloatClass.INFINITE
import com.l0gic0l.casiocalc.math.tools.FloatClass.QUIET_NAN
import com.l0gic0l.casiocalc.math.tools.FloatClass.SIGNALING_NAN
import com.l0gic0l.casiocalc.math.tools.FloatClass.SUBNORMAL
import com.l0gic0l.casiocalc.math.tools.FloatFormat.BFLOAT16
import com.l0gic0l.casiocalc.math.tools.FloatFormat.DOUBLE
import com.l0gic0l.casiocalc.math.tools.FloatFormat.HALF
import com.l0gic0l.casiocalc.math.tools.FloatFormat.SINGLE
import java.math.BigDecimal
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Ieee754Test {
    @Test fun hugeExponentsOverflowInsteadOfWrapping() {
        assertEquals(0x7F800000L, Ieee754.encode("1e2147483647", FloatFormat.SINGLE))
        assertEquals(0xFF800000L, Ieee754.encode("-1.5e2147483647", FloatFormat.SINGLE))
        assertEquals(0L, Ieee754.encode("1e-2147483647", FloatFormat.SINGLE))
    }

    @Test fun knownPatterns() {
        assertEquals(0x3DCCCCCDL, Ieee754.encode("0.1", SINGLE)); assertEquals(0x3C00L, Ieee754.encode("1", HALF))
        assertEquals(0x7BFFL, Ieee754.encode("65504", HALF)); assertEquals(0x7C00L, Ieee754.encode("65520", HALF))
        assertEquals(0x0001L, Ieee754.encode("5.9604644775390625E-8", HALF)); assertEquals(0x3F80L, Ieee754.encode("1", BFLOAT16))
        assertEquals(0x4049L, Ieee754.encode("3.14159", BFLOAT16)); assertEquals(0x8000L, Ieee754.encode("-0", HALF))
        assertEquals(0x3FB999999999999AL, Ieee754.encode("0.1", DOUBLE))
    }

    @Test fun exactStoredValue() {
        assertEquals("0.1000000000000000055511151231257827021181583404541015625",
            Ieee754.decode(0x3FB999999999999AL, DOUBLE).exact!!.toPlainString())
        assertEquals("0.100000001490116119384765625", Ieee754.decode(0x3DCCCCCDL, SINGLE).exact!!.toPlainString())
        assertEquals("-1.5", Ieee754.decode(0xBE00L, HALF).exact!!.toPlainString())
        assertEquals("1", Ieee754.decode(0x3C00L, HALF).exact!!.toPlainString())
        assertEquals("65504", Ieee754.decode(0x7BFFL, HALF).exact!!.toPlainString())
        // 2^-1074 has 751 significant decimal digits.
        val tiny = Ieee754.decode(1L, DOUBLE)
        assertEquals(SUBNORMAL, tiny.cls); assertEquals(-1022, tiny.exponent); assertEquals(BigDecimal("4.9406564584124654E-324").round(java.math.MathContext(17)), tiny.exact!!.round(java.math.MathContext(17)))
        assertEquals(tiny.exact, tiny.ulp)
    }

    @Test fun classes() {
        assertEquals(QUIET_NAN, Ieee754.decode(0x7FC00000L, SINGLE).cls); assertEquals(SIGNALING_NAN, Ieee754.decode(0x7F800001L, SINGLE).cls)
        assertEquals(SUBNORMAL, Ieee754.decode(0x0001L, HALF).cls); assertEquals(INFINITE, Ieee754.decode(0xFC00L, HALF).cls)
        assertEquals(FloatClass.ZERO, Ieee754.decode(0x8000L, HALF).cls); assertEquals(1, Ieee754.decode(0x8000L, HALF).sign)
        assertEquals(QUIET_NAN, Ieee754.decode(0x7FF8000000000000L, DOUBLE).cls)
        assertEquals(INFINITE, Ieee754.decode(-0x10000000000000L, DOUBLE).cls)
    }

    @Test fun neighbours() {
        assertEquals(0x3F800001L, Ieee754.nextUp(0x3F800000L, SINGLE)); assertEquals(0x0001L, Ieee754.nextUp(0x0000L, HALF))
        assertEquals(0x8001L, Ieee754.nextDown(0x0000L, HALF))
        assertEquals(0x0001L, Ieee754.nextUp(0x8000L, HALF)); assertEquals(0x8000L, Ieee754.nextUp(0x8001L, HALF))
        assertEquals(0x7C00L, Ieee754.nextUp(0x7BFFL, HALF)); assertEquals(0x7C00L, Ieee754.nextUp(0x7C00L, HALF))
        assertEquals(0x7BFFL, Ieee754.nextDown(0x7C00L, HALF)); assertEquals(0xFC00L, Ieee754.nextDown(0xFC00L, HALF))
        assertEquals(0x7E00L, Ieee754.nextUp(0x7E00L, HALF))
        assertEquals(0x7FEFFFFFFFFFFFFFL, Ieee754.nextDown(0x7FF0000000000000L, DOUBLE))
        assertEquals(java.lang.Double.doubleToRawLongBits(Math.nextUp(-1.0)), Ieee754.nextUp(java.lang.Double.doubleToRawLongBits(-1.0), DOUBLE))
        assertEquals(java.lang.Double.doubleToRawLongBits(Math.nextDown(1.0)), Ieee754.nextDown(java.lang.Double.doubleToRawLongBits(1.0), DOUBLE))
    }

    @Test fun matchesJavaForDoubles() { for (t in listOf("1e-310", "123.456", "2.2250738585072014E-308", "1.7976931348623157E308"))
        assertEquals(java.lang.Double.doubleToRawLongBits(t.toDouble()), Ieee754.encode(t, DOUBLE)) }

    @Test fun matchesJavaOnRandomInputs() {
        val rnd = Random(7)
        repeat(3000) {
            val d = java.lang.Double.longBitsToDouble(rnd.nextLong())
            if (d.isNaN() || d.isInfinite()) return@repeat
            val t = d.toString()
            assertEquals(t, java.lang.Double.doubleToRawLongBits(t.toDouble()), Ieee754.encode(t, DOUBLE))
            val f = rnd.nextInt() and 0x7FFFFFFF
            val ff = java.lang.Float.intBitsToFloat(f)
            if (!ff.isNaN() && !ff.isInfinite()) {
                assertEquals(f.toLong(), Ieee754.encode(ff.toString(), SINGLE))
                // The exact midpoint of two neighbouring floats ties to even; a hair either side does not.
                val next = java.lang.Float.intBitsToFloat(f + 1)
                if (!next.isInfinite()) {
                    val mid = (BigDecimal(ff.toDouble()) + BigDecimal(next.toDouble())).divide(BigDecimal(2))
                    val eps = BigDecimal.ONE.movePointLeft(60)
                    assertEquals(mid.toPlainString(), (if (f and 1 == 0) f else f + 1).toLong(), Ieee754.encode(mid.toPlainString(), SINGLE))
                    assertEquals((f + 1).toLong(), Ieee754.encode((mid + eps).toPlainString(), SINGLE))
                    assertEquals(f.toLong(), Ieee754.encode((mid - eps).toPlainString(), SINGLE))
                }
            }
        }
    }

    @Test fun roundsFromTheExactDecimalNotViaDouble() {
        // Python (Fractions, ties to even) gave these.
        assertEquals(0x3C00L, Ieee754.encode("1.00048828125", HALF)) // exact tie -> even
        assertEquals(0x3C01L, Ieee754.encode("1.000488281250000000000001", HALF)) // a hair above: a double would tie
        assertEquals(0x3F800000L, Ieee754.encode("1.000000059604644775390625", SINGLE))
        assertEquals(0x3F800001L, Ieee754.encode("1.0000000596046447753906251", SINGLE))
        assertEquals(0x3F800000L, Ieee754.encode("1.0000000596046447753906249", SINGLE))
        assertEquals(0x3F80L, Ieee754.encode("1.00390625", BFLOAT16)); assertEquals(0x3F81L, Ieee754.encode("1.0039062500001", BFLOAT16))
        assertEquals(0x3F82L, Ieee754.encode("1.01171875", BFLOAT16)) // tie between odd 0x3F81 and even 0x3F82
    }

    @Test fun subnormalsAndOverflowEdges() {
        assertEquals(0x0000L, Ieee754.encode("2.98023223876953125e-8", HALF)) // half of the smallest subnormal: tie to zero
        assertEquals(0x0001L, Ieee754.encode("2.9802322387695313e-8", HALF))
        assertEquals(0x0400L, Ieee754.encode("6.103515625e-5", HALF)) // smallest normal
        assertEquals(0x7BFFL, Ieee754.encode("65519.99", HALF))
        assertEquals(0x0001L, Ieee754.encode("1.401298464324817e-45", SINGLE)); assertEquals(0L, Ieee754.encode("7.006492321624085e-46", SINGLE))
        assertEquals(1L, Ieee754.encode("7.006492321624086e-46", SINGLE))
        assertEquals(0x7F7FFFFFL, Ieee754.encode("3.4028235e38", SINGLE))
        assertEquals(0x7F800000L, Ieee754.encode("340282356779733661637539395458142568448", SINGLE)) // tie, rounds up to ∞
        assertEquals(0x7F7FFFFFL, Ieee754.encode("340282356779733661637539395458142568447", SINGLE))
        assertEquals(1L, Ieee754.encode("4.9406564584124654e-324", DOUBLE)); assertEquals(0L, Ieee754.encode("2.4703282292062327e-324", DOUBLE))
        assertEquals(1L, Ieee754.encode("2.4703282292062328e-324", DOUBLE))
        assertEquals(0xFC00L, Ieee754.encode("-1e30", HALF)); assertEquals(0x7FF0000000000000L, Ieee754.encode("1e400", DOUBLE))
        assertEquals(0x7C00L, Ieee754.encode("1e999999999", HALF)); assertEquals(0L, Ieee754.encode("1e-999999999", DOUBLE))
    }

    @Test fun outOfRangeHexAndPayloadInputs() {
        assertEquals(0x7F800000L, Ieee754.encode("1e39", SINGLE)); assertNull(Ieee754.fromHex("0x123456789", SINGLE))
        assertEquals(0x7FC00123L, Ieee754.fromHex("7FC00123", SINGLE)); assertEquals(0x123L, Ieee754.decode(0x7FC00123L, SINGLE).fraction and 0x3FF)
    }

    @Test fun textForms() {
        assertEquals(0x7C00L, Ieee754.encode("inf", HALF)); assertEquals(0xFC00L, Ieee754.encode("-inf", HALF))
        assertEquals(0x7E00L, Ieee754.encode("NaN", HALF)); assertNull(Ieee754.encode("abc", HALF)); assertNull(Ieee754.encode("", HALF))
        assertNull(Ieee754.encode("1,5", HALF)); assertNull(Ieee754.encode("1e", HALF)); assertNull(Ieee754.encode("--1", HALF))
        assertEquals(0xBC00L, Ieee754.encode("-1", HALF)); assertEquals(0x3C00L, Ieee754.encode("+1", HALF))
        assertEquals(0xFFFFFFFFFFFFFFFFUL.toLong(), Ieee754.fromHex("0xFFFFFFFFFFFFFFFF", DOUBLE))
        assertNull(Ieee754.fromHex("", HALF)); assertNull(Ieee754.fromHex("0x", HALF)); assertNull(Ieee754.fromHex("xyz", HALF))
        assertEquals("3DCCCCCD", Ieee754.hex(0x3DCCCCCDL, SINGLE)); assertEquals("0001", Ieee754.hex(1, HALF))
        assertEquals("BFF0000000000000", Ieee754.hex(java.lang.Double.doubleToRawLongBits(-1.0), DOUBLE))
    }
}
