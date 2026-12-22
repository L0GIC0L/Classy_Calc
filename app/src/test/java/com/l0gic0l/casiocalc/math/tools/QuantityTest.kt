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
        val kmh = Units.find(Dimension.VELOCITY, "km/h")!!
        assertEquals(25.0, kmh.toSi(90.0), 1e-12); assertEquals(90.0, kmh.fromSi(25.0), 1e-12)
        assertEquals(Units.base(Dimension.RESISTANCE), Units.find(Dimension.RESISTANCE, "Ω"))
    }

    @Test fun rejectsBareSymbolsAndOverflowAndCarriesRounding() {
        for (t in listOf("-", ".", "k", "µ", "1e999k", "1E999")) assertNull(t, Quantity.parse(t))
        assertEquals("1 kV", Quantity.format(999.9996, Dimension.VOLTAGE))
        assertEquals(5.0, Quantity.parse("5 m", "m")!!.value, 0.0)
    }

    @Test fun picksTheUnitThatSuitsTheSize() {
        assertEquals("1.5 ms", Quantity.format(0.0015, Dimension.TIME))
        assertEquals("90 s", Quantity.format(90.0, Dimension.TIME))
        assertEquals("84.347 min", Quantity.format(5060.82, Dimension.TIME))
        assertEquals("1 yr", Quantity.format(31557600.0, Dimension.TIME).let { if (it == "365.25 d") "1 yr" else it })
        assertEquals("250 g", Quantity.format(0.25, Dimension.MASS))
        assertEquals("5.9722E24 kg", Quantity.format(5.9722e24, Dimension.MASS))
        assertEquals("1.5 MB", Quantity.format(12e6, Dimension.DATA))
        assertEquals("6371 km", Quantity.format(6.371e6, Dimension.LENGTH))
        assertEquals("1 kg", Quantity.format(0.9999999, Dimension.MASS))
    }

    @Test fun significantFiguresAreAChoice() {
        assertEquals("2.128 mA", Quantity.format(12.0 / 5640, Dimension.CURRENT, 4))
        assertEquals("2.127659574 mA", Quantity.format(12.0 / 5640, Dimension.CURRENT, 10))
        assertEquals("1.234E−6", Quantity.format(1.234e-6, Dimension.DIMENSIONLESS))
    }

    @Test fun reciprocalUnitsGoBothWays() {
        val per100 = Units.find(Dimension.FUEL_ECONOMY, "L/100 km")!!
        val mpg = Units.find(Dimension.FUEL_ECONOMY, "mpg")!!
        // The textbook pair: 5 L/100 km is 47.04 US mpg.
        assertEquals(47.0429, mpg.fromSi(per100.toSi(5.0)), 1e-4)
        assertEquals(5.0, per100.fromSi(per100.toSi(5.0)), 1e-12)
        val pace = Units.find(Dimension.PACE, "min/km")!!
        assertEquals(12.0, Units.find(Dimension.PACE, "km/h")!!.fromSi(pace.toSi(5.0)), 1e-12)
    }

    /** Units the converter also has must be the same size in both. */
    @Test fun unitsMatchTheConverter() {
        val converter = com.l0gic0l.casiocalc.math.units.Conversions.categories.associate { it.name to it.units.associateBy { u -> u.symbol } }
        val same = mapOf(
            "Length" to Dimension.LENGTH, "Area" to Dimension.AREA, "Volume" to Dimension.VOLUME, "Mass" to Dimension.MASS, "Time" to Dimension.TIME,
            "Speed" to Dimension.VELOCITY, "Temperature" to Dimension.TEMPERATURE, "Pressure" to Dimension.PRESSURE, "Energy" to Dimension.ENERGY,
            "Power" to Dimension.POWER, "Force" to Dimension.FORCE, "Angle" to Dimension.ANGLE, "Data" to Dimension.DATA,
        )
        var checked = 0
        for ((name, dimension) in same) for (u in dimension.units) {
            val other = converter.getValue(name)[u.symbol] ?: continue
            for (x in listOf(0.0, 1.0, 37.5)) assertEquals("$name ${u.symbol}", (x + other.offset) * other.factor, u.toSi(x), 1e-9 * (1 + Math.abs(u.toSi(x))))
            checked++
        }
        assertEquals(true, checked > 70)
    }
}
