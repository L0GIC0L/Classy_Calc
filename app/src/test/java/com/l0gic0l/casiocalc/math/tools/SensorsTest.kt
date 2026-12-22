package com.l0gic0l.casiocalc.math.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorsTest {
    /** Millivolts as printed in the NIST tables for ITS-90, to the last digit given there. */
    @Test fun thermocouplesMatchTheNistTables() {
        val printed = mapOf(
            Thermocouple.K to mapOf(-200 to -5.891, -100 to -3.554, 0 to 0.0, 100 to 4.096, 500 to 20.644, 1000 to 41.276),
            Thermocouple.J to mapOf(-100 to -4.633, 100 to 5.269, 500 to 27.393, 760 to 42.919, 1000 to 57.953),
            Thermocouple.T to mapOf(-100 to -3.379, 100 to 4.279, 300 to 14.862),
            Thermocouple.E to mapOf(100 to 6.319, 500 to 37.005, 1000 to 76.373),
            Thermocouple.N to mapOf(100 to 2.774, 500 to 16.748, 1000 to 36.256),
            Thermocouple.R to mapOf(100 to 0.647, 500 to 4.471, 1000 to 10.506, 1500 to 17.451),
            Thermocouple.S to mapOf(100 to 0.646, 500 to 4.233, 1000 to 9.587, 1500 to 15.582),
            Thermocouple.B to mapOf(500 to 1.242, 1000 to 4.834, 1500 to 10.099, 1800 to 13.591),
        )
        for ((type, table) in printed) for ((t, mv) in table) assertEquals("$type at $t °C", mv, type.millivolts(t.toDouble()), 0.00051)
    }

    @Test fun thermocouplesReadBackwards() {
        for (type in Thermocouple.entries) {
            var t = if (type == Thermocouple.B) 60.0 else type.low + 1
            while (t < type.high) {
                assertEquals("$type at $t °C", t, type.celsius(type.millivolts(t)), 1e-6)
                t += 7.3
            }
            assertTrue(type.celsius(type.millivolts(type.high) + 1).isNaN())
            assertTrue(type.millivolts(type.high + 1).isNaN())
        }
        // 41 µV/K at room temperature is the figure everyone remembers for type K.
        assertEquals(40.5, Thermocouple.K.sensitivity(25.0), 0.3)
        assertEquals(51.7, Thermocouple.J.sensitivity(25.0), 0.3)
    }

    /** Resistances as printed in IEC 60751 for a Pt100. */
    @Test fun platinumMatchesIec60751() {
        val printed = mapOf(-200 to 18.52, -100 to 60.26, -50 to 80.31, 0 to 100.0, 50 to 119.40, 100 to 138.51, 200 to 175.86, 400 to 247.09, 600 to 313.71, 850 to 390.48)
        for ((t, ohms) in printed) {
            assertEquals("$t °C", ohms, PlatinumSensor.ohms(t.toDouble(), 100.0), 0.0051)
            assertEquals("$ohms Ω", t.toDouble(), PlatinumSensor.celsius(PlatinumSensor.ohms(t.toDouble(), 100.0), 100.0), 1e-6)
        }
        assertEquals(1385.1, PlatinumSensor.ohms(100.0, 1000.0), 0.051)
        assertTrue(PlatinumSensor.celsius(500.0, 100.0).isNaN())
        // Class B at 100 °C is ±0.8 K, class A ±0.35 K.
        assertEquals(mapOf("AA" to 0.27, "A" to 0.35, "B" to 0.8, "C" to 1.6), PlatinumSensor.tolerances(100.0).associate { (k, v) -> k to Math.round(v * 100) / 100.0 })
    }

    @Test fun thermistor() {
        val t = Thermistor(10_000.0, 3950.0)
        assertEquals(10_000.0, t.ohms(25.0), 1e-9)
        // R = 10 kΩ·e^(3950·(1/323.15 − 1/298.15))
        assertEquals(3588.2, t.ohms(50.0), 0.5)
        assertEquals(50.0, t.celsius(t.ohms(50.0)), 1e-9)
    }

    @Test fun signals() {
        assertEquals(0.5, Signal.MA_4_20.fraction(12.0), 1e-12)
        assertEquals(3.0, Signal.V_1_5.at(0.5), 1e-12)
        assertEquals(0.0, Signal.V_10_10.at(0.5), 1e-12)
        val level = SignalScale(-50.0, 150.0, false)
        assertEquals(100.0, level.reading(Signal.MA_4_20.fraction(16.0)), 1e-12)
        assertEquals(16.0, Signal.MA_4_20.at(level.fraction(100.0)), 1e-12)
        // A quarter of the differential pressure is half of the flow.
        val flow = SignalScale(0.0, 80.0, true)
        assertEquals(8.0, Signal.MA_4_20.at(flow.reading(0.5) / 80), 1e-12)
        assertEquals(0.5, flow.fraction(20.0), 1e-12)
        assertNull(Signal.MA_4_20.remark(4.0))
        assertNull(Signal.V_1_5.remark(5.0))
        assertTrue(Signal.MA_4_20.remark(3.5)!!.startsWith("Fault"))
        assertTrue(Signal.MA_4_20.remark(21.0)!!.startsWith("Fault"))
        assertEquals("Over range, but still a reading (NAMUR NE 43)", Signal.MA_4_20.remark(20.3))
        assertEquals("Outside the range", Signal.V_1_5.remark(5.1))
    }

    private val process = Process(2.0, 3.0, 10.0)

    /** Worked out away from the app from the published formulas. */
    @Test fun tuningRules() {
        fun check(rule: TuningRule, kc: Double, ti: Double, td: Double) = rule.gains(process).let {
            assertEquals(rule.label, kc, it.kc, 1e-5)
            assertEquals(rule.label, ti, it.ti, 1e-5)
            assertEquals(rule.label, td, it.td, 1e-5)
        }
        check(TuningRule.LAMBDA, 0.38462, 10.0, 0.0)
        check(TuningRule.SIMC, 0.83333, 10.0, 0.0)
        check(TuningRule.AMIGO, 0.85, 6.9, 1.37615)
        check(TuningRule.COHEN_COON, 2.34722, 6.58442, 1.03448)
        check(TuningRule.ZN_PID, 2.0, 6.0, 1.5)
        check(TuningRule.ZN_PI, 1.5, 10.0, 0.0)
        val table = CriticalGain.table(8.0, 4.0).toMap()
        assertEquals(PidGains(4.8, 2.0, 0.5), table["Ziegler–Nichols PID"])
        assertEquals(PidGains(2.5, 8.8), table["Tyreus–Luyben PI"])
    }

    /** The same loops solved in the frequency domain, by integrating Re T(jω)·sin ωt / ω. */
    @Test fun stepResponsesMatchTheFrequencyDomain() {
        val times = listOf(5.0, 8.0, 12.0, 20.0, 30.0, 50.0)
        val expected = mapOf(
            TuningRule.LAMBDA to listOf(0.1538, 0.3728, 0.5878, 0.8229, 0.9384, 0.9925),
            TuningRule.SIMC to listOf(0.3333, 0.7778, 1.0208, 1.0098, 0.9991, 1.0),
            TuningRule.AMIGO to listOf(0.3543, 0.7999, 1.0626, 1.1451, 1.0354, 0.9952),
            TuningRule.COHEN_COON to listOf(0.9845, 1.724, 0.7773, 0.9429, 0.9653, 0.9975),
            TuningRule.ZN_PID to listOf(0.8499, 1.5071, 1.046, 0.962, 1.0041, 0.9991),
            TuningRule.ZN_PI to listOf(0.6, 1.32, 1.2015, 0.9503, 0.9839, 0.9993),
        )
        for ((rule, values) in expected) {
            val r = LoopResponse(process, rule.gains(process))
            times.zip(values).forEach { (t, y) -> assertEquals("${rule.label} at $t s", y, r.output[Math.round(t / r.dt).toInt()], 0.02) }
            assertTrue(rule.label, r.settles)
        }
        val lambda = LoopResponse(process, TuningRule.LAMBDA.gains(process))
        assertTrue(lambda.overshoot < 0.005)
        assertFalse(LoopResponse(process, PidGains(8.0, 5.0)).settles)
    }
}
