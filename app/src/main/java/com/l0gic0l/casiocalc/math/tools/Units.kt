package com.l0gic0l.casiocalc.math.tools

import com.l0gic0l.casiocalc.math.tools.Dimension.*

/** Physical dimensions the toolbox formula screens work in; each has one SI base unit. */
enum class Dimension {
    VOLTAGE, CURRENT, RESISTANCE, POWER, TIME, FREQUENCY, LENGTH, MASS, VELOCITY,
    ACCELERATION, FORCE, ENERGY, MOMENTUM, ANGLE, DIMENSIONLESS,
}

/**
 * A unit of measure: `si = value * factor + offset`. [factor] is the size of one unit in SI base
 * units, so the offset is only needed for scales such as degrees Celsius.
 */
data class UnitDef(val symbol: String, val dimension: Dimension, val factor: Double, val offset: Double = 0.0) {
    fun toSi(v: Double): Double = v * factor + offset
    fun fromSi(si: Double): Double = (si - offset) / factor
}

/** Registry of the units offered in the toolbox, base unit first within each dimension. */
object Units {
    private fun u(symbol: String, d: Dimension, factor: Double = 1.0) = UnitDef(symbol, d, factor)

    private val all: Map<Dimension, List<UnitDef>> = run {
        mapOf(
            VOLTAGE to listOf(u("V", VOLTAGE), u("µV", VOLTAGE, 1e-6), u("mV", VOLTAGE, 1e-3), u("kV", VOLTAGE, 1e3)),
            CURRENT to listOf(u("A", CURRENT), u("µA", CURRENT, 1e-6), u("mA", CURRENT, 1e-3), u("kA", CURRENT, 1e3)),
            RESISTANCE to listOf(
                u("Ω", RESISTANCE), u("mΩ", RESISTANCE, 1e-3), u("kΩ", RESISTANCE, 1e3), u("MΩ", RESISTANCE, 1e6),
            ),
            POWER to listOf(u("W", POWER), u("mW", POWER, 1e-3), u("kW", POWER, 1e3), u("MW", POWER, 1e6)),
            TIME to listOf(
                u("s", TIME), u("µs", TIME, 1e-6), u("ms", TIME, 1e-3), u("min", TIME, 60.0), u("h", TIME, 3600.0),
            ),
            FREQUENCY to listOf(
                u("Hz", FREQUENCY), u("kHz", FREQUENCY, 1e3), u("MHz", FREQUENCY, 1e6), u("GHz", FREQUENCY, 1e9),
            ),
            LENGTH to listOf(
                u("m", LENGTH), u("mm", LENGTH, 1e-3), u("cm", LENGTH, 1e-2), u("km", LENGTH, 1e3),
                u("in", LENGTH, 0.0254), u("ft", LENGTH, 0.3048), u("mi", LENGTH, 1609.344),
            ),
            MASS to listOf(u("kg", MASS), u("g", MASS, 1e-3), u("t", MASS, 1e3), u("lb", MASS, 0.45359237)),
            VELOCITY to listOf(
                u("m/s", VELOCITY), u("km/h", VELOCITY, 1.0 / 3.6), u("mph", VELOCITY, 0.44704),
                u("kn", VELOCITY, 1852.0 / 3600.0),
            ),
            ACCELERATION to listOf(u("m/s²", ACCELERATION), u("g₀", ACCELERATION, 9.80665)),
            FORCE to listOf(u("N", FORCE), u("kN", FORCE, 1e3), u("lbf", FORCE, 4.4482216152605)),
            ENERGY to listOf(
                u("J", ENERGY), u("kJ", ENERGY, 1e3), u("MJ", ENERGY, 1e6), u("Wh", ENERGY, 3600.0),
                u("kWh", ENERGY, 3.6e6), u("eV", ENERGY, 1.602176634e-19), u("kcal", ENERGY, 4184.0),
            ),
            MOMENTUM to listOf(u("kg·m/s", MOMENTUM)),
            ANGLE to listOf(u("rad", ANGLE), u("°", ANGLE, Math.PI / 180.0)),
            DIMENSIONLESS to listOf(u("", DIMENSIONLESS)),
        )
    }

    /** Units of [d]; the first is the SI base unit. */
    fun of(d: Dimension): List<UnitDef> = all.getValue(d)

    fun base(d: Dimension): UnitDef = of(d).first()

    /** The unit with exactly this symbol, or null. Symbols are unique across dimensions. */
    fun find(symbol: String): UnitDef? = all.values.firstNotNullOfOrNull { l -> l.firstOrNull { it.symbol == symbol } }
}
