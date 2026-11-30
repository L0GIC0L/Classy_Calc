package com.l0gic0l.casiocalc.math.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuantityTest {
    @Test fun parsesPlainNumbersAndExpressions() {
        assertEquals(4.7, Quantity.parse("4.7")!!.value, 0.0)
        assertEquals(1.0 / 3, Quantity.parse("1/3")!!.value, 1e-15)
        assertEquals(-9.81, Quantity.parse("-9.81")!!.value, 0.0)
        assertEquals(1e-3, Quantity.parse("1E-3")!!.value, 0.0)
        assertNull(Quantity.parse("abc")); assertNull(Quantity.parse(""))
    }

    @Test fun parsesSiPrefixesAndResistorStyle() {
        assertEquals(Quantity.Typed(4700.0, true), Quantity.parse("4.7k"))
        assertEquals(Quantity.Typed(4700.0, true), Quantity.parse("4k7"))
        assertEquals(Quantity.Typed(2.2e6, true), Quantity.parse("2M2"))
        assertEquals(100e-9, Quantity.parse("100n")!!.value, 1e-22)
        assertEquals(2.2e-6, Quantity.parse("2.2u")!!.value, 1e-21)
        assertEquals(2.2e-6, Quantity.parse("2.2µ")!!.value, 1e-21)
        assertEquals(1e-3, Quantity.parse("1m")!!.value, 0.0)
        assertEquals(Quantity.Typed(1e6, true), Quantity.parse("1M"))
    }

    @Test fun parsesCommaSpacesAndTrailingUnit() {
        assertEquals(4700.0, Quantity.parse("4,7 k")!!.value, 1e-9)
        assertEquals(4700.0, Quantity.parse("4.7 kΩ", "Ω")!!.value, 1e-9)
        assertEquals(Quantity.Typed(12.0, false), Quantity.parse(" 12 "))
        assertEquals(Quantity.Typed(12.0, false), Quantity.parse("12V", "V"))
    }

    @Test fun formatsWithSiPrefixesAndSixFigures() {
        assertEquals("4.7 kΩ", Quantity.format(4700.0, Dimension.RESISTANCE))
        assertEquals("2.12766 mA", Quantity.format(12.0 / 5640, Dimension.CURRENT))
        assertEquals("0 V", Quantity.format(0.0, Dimension.VOLTAGE))
        assertEquals("−3.3 V", Quantity.format(-3.3, Dimension.VOLTAGE))
        assertEquals("100 nW", Quantity.format(100e-9, Dimension.POWER))
        assertEquals("1.5", Quantity.format(1.5, Dimension.DIMENSIONLESS))
    }

    @Test fun unitsConvertBothWays() {
        val kmh = Units.find("km/h")!!
        assertEquals(25.0, kmh.toSi(90.0), 1e-12); assertEquals(90.0, kmh.fromSi(25.0), 1e-12)
        assertEquals(Units.base(Dimension.RESISTANCE), Units.find("Ω"))
    }

    @Test fun rejectsBareSymbolsAndOverflowAndCarriesRounding() {
        for (t in listOf("-", ".", "k", "µ", "1e999k", "1E999")) assertNull(t, Quantity.parse(t))
        assertEquals("1 kV", Quantity.format(999.9996, Dimension.VOLTAGE))
        assertEquals(5.0, Quantity.parse("5 m", "m")!!.value, 0.0)
    }
}
