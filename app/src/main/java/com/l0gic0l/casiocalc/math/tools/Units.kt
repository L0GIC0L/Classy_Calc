package com.l0gic0l.casiocalc.math.tools

import com.l0gic0l.casiocalc.data.UnitSystem

/**
 * A unit of measure: `si = value * factor + offset`. [factor] is the size of one unit in SI base
 * units, so the offset is only needed for scales such as degrees Celsius. An [inverse] unit counts
 * the other way up, `si = factor / value`, like litres per 100 km against distance per volume.
 */
data class UnitDef(val symbol: String, val factor: Double = 1.0, val offset: Double = 0.0, val inverse: Boolean = false) {
    fun toSi(v: Double): Double = if (inverse) factor / v else v * factor + offset
    fun fromSi(si: Double): Double = if (inverse) factor / si else (si - offset) / factor

    /** What a unit menu calls it; a plain number has no symbol. */
    val label: String get() = symbol.ifEmpty { "×1" }
}

private const val INCH = 0.0254
private const val FOOT = 0.3048
private const val MILE = 1609.344
private const val POUND = 0.45359237
private const val G0 = 9.80665
private const val LBF = POUND * G0
private const val PSI = LBF / (INCH * INCH)
private const val GALLON = 3.785411784e-3
private const val BTU = 1055.05585262
private const val DEGREE = Math.PI / 180

private fun units(vararg defs: Any): List<UnitDef> {
    val out = ArrayList<UnitDef>()
    var i = 0
    while (i < defs.size) {
        if (defs[i] is UnitDef) out += defs[i++] as UnitDef
        else { out += UnitDef(defs[i] as String, (defs[i + 1] as Number).toDouble()); i += 2 }
    }
    return out
}

/**
 * Physical dimensions the toolbox formula screens work in, each with the units it offers; the first
 * is the SI base unit formulas are written in. While no unit has been picked, a [prefixed] dimension
 * shows a computed value with the SI prefix that suits it (4.7 kΩ), and [steps] names the units to
 * change to from a given size up (hours rather than kiloseconds).
 */
enum class Dimension(val units: List<UnitDef>, val prefixed: Boolean = false, val steps: List<Pair<Double, String>> = emptyList()) {
    VOLTAGE(units("V", 1, "µV", 1e-6, "mV", 1e-3, "kV", 1e3), true),
    CURRENT(units("A", 1, "nA", 1e-9, "µA", 1e-6, "mA", 1e-3, "kA", 1e3), true),
    RESISTANCE(units("Ω", 1, "mΩ", 1e-3, "kΩ", 1e3, "MΩ", 1e6), true),
    RESISTANCE_PER_LENGTH(units("Ω/m", 1, "mΩ/m", 1e-3, "Ω/km", 1e-3, "Ω/1000 ft", 1 / (1000 * FOOT))),
    CONDUCTANCE(units("S", 1, "µS", 1e-6, "mS", 1e-3), true),
    POWER(units("W", 1, "µW", 1e-6, "mW", 1e-3, "kW", 1e3, "MW", 1e6, "hp", 550 * FOOT * LBF, "BTU/h", BTU / 3600), true),
    APPARENT_POWER(units("VA", 1, "kVA", 1e3, "MVA", 1e6), true),
    REACTIVE_POWER(units("var", 1, "kvar", 1e3, "Mvar", 1e6), true),
    ENERGY(
        units(
            "J", 1, "µJ", 1e-6, "mJ", 1e-3, "kJ", 1e3, "MJ", 1e6, "Wh", 3600, "kWh", 3.6e6, "eV", 1.602176634e-19,
            "cal", 4.184, "kcal", 4184, "BTU", BTU, "ft·lbf", FOOT * LBF,
        ),
        true,
    ),
    CHARGE(units("C", 1, "pC", 1e-12, "nC", 1e-9, "µC", 1e-6, "mC", 1e-3, "mAh", 3.6, "Ah", 3600), true),
    CAPACITANCE(units("F", 1, "pF", 1e-12, "nF", 1e-9, "µF", 1e-6, "mF", 1e-3), true),
    INDUCTANCE(units("H", 1, "nH", 1e-9, "µH", 1e-6, "mH", 1e-3), true),
    SLEW_RATE(units("V/s", 1, "V/ms", 1e3, "V/µs", 1e6)),
    ELECTRIC_FIELD(units("V/m", 1, "kV/m", 1e3, "V/mm", 1e3, "kV/mm", 1e6)),
    MAGNETIC_FLUX(units("Wb", 1, "mWb", 1e-3), true),
    MAGNETIC_FIELD(units("T", 1, "µT", 1e-6, "mT", 1e-3, "G", 1e-4), true),
    RESISTIVITY(units("Ω·m", 1, "Ω·mm²/m", 1e-6, "µΩ·cm", 1e-8, "Ω·cm", 1e-2)),
    TIME(units("s", 1, "ns", 1e-9, "µs", 1e-6, "ms", 1e-3, "min", 60, "h", 3600, "d", 86400, "yr", 31557600), true,
        listOf(120.0 to "min", 7200.0 to "h", 172800.0 to "d", 63115200.0 to "yr")),
    FREQUENCY(units("Hz", 1, "kHz", 1e3, "MHz", 1e6, "GHz", 1e9), true),
    ANGULAR_SPEED(units("rad/s", 1, "rpm", 2 * Math.PI / 60, "rev/s", 2 * Math.PI, "°/s", DEGREE)),
    ANGULAR_ACCELERATION(units("rad/s²", 1)),
    LENGTH(
        units(
            "m", 1, "nm", 1e-9, "µm", 1e-6, "mm", 1e-3, "cm", 1e-2, "km", 1e3,
            "mil", INCH / 1000, "in", INCH, "ft", FOOT, "yd", 3 * FOOT, "mi", MILE,
        ),
        true,
        listOf(1e4 to "km"),
    ),
    AREA(units("m²", 1, "mm²", 1e-6, "cm²", 1e-4, "ha", 1e4, "km²", 1e6, "in²", INCH * INCH, "ft²", FOOT * FOOT, "ac", 4046.8564224)),
    /** Second moment of area, how a beam's cross-section resists bending. */
    SECOND_MOMENT(units("m⁴", 1, "mm⁴", 1e-12, "cm⁴", 1e-8, "in⁴", INCH * INCH * INCH * INCH)),
    VOLUME(
        units(
            "m³", 1, "mL", 1e-6, "L", 1e-3, "cm³", 1e-6, "in³", INCH * INCH * INCH, "ft³", FOOT * FOOT * FOOT,
            "yd³", 27 * FOOT * FOOT * FOOT, "gal", GALLON, "fl oz", GALLON / 128,
            "cup", GALLON / 16, "tbsp", GALLON / 256, "tsp", GALLON / 768,
        ),
    ),
    MASS(
        units("kg", 1, "mg", 1e-6, "g", 1e-3, "t", 1e3, "oz", POUND / 16, "lb", POUND),
        steps = listOf(0.0 to "mg", 1e-3 to "g", 1.0 to "kg"),
    ),
    LINEAR_DENSITY(units("kg/m", 1, "g/m", 1e-3)),
    DENSITY(units("kg/m³", 1, "g/cm³", 1e3, "lb/ft³", POUND / (FOOT * FOOT * FOOT))),
    VELOCITY(units("m/s", 1, "km/h", 1 / 3.6, "mph", 0.44704, "ft/s", FOOT, "kn", 1852.0 / 3600, "km/s", 1e3, "c", 299792458)),
    PACE(units(UnitDef("m/s"), UnitDef("min/km", 1000.0 / 60, inverse = true), UnitDef("min/mi", MILE / 60, inverse = true), "km/h", 1 / 3.6, "mph", 0.44704)),
    ACCELERATION(units("m/s²", 1, "g₀", G0, "ft/s²", FOOT)),
    FORCE(units("N", 1, "kN", 1e3, "kgf", G0, "lbf", LBF), true),
    TORQUE(units("N·m", 1, "mN·m", 1e-3, "kN·m", 1e3, "lbf·ft", FOOT * LBF, "lbf·in", INCH * LBF)),
    PRESSURE(
        units(
            "Pa", 1, "kPa", 1e3, "MPa", 1e6, "GPa", 1e9, "mbar", 100, "bar", 1e5, "atm", 101325, "psi", PSI,
            "mmHg", 133.322387415, "inHg", 3386.389, "inH₂O", 249.08891, "mH₂O", 9806.65,
        ),
        true,
    ),
    FLOW(units("m³/s", 1, "m³/h", 1.0 / 3600, "L/s", 1e-3, "L/min", 1e-3 / 60, "gpm", GALLON / 60, "ft³/min", FOOT * FOOT * FOOT / 60)),
    MASS_FLOW(units("kg/s", 1, "kg/h", 1.0 / 3600, "lb/h", POUND / 3600)),
    MOMENTUM(units("kg·m/s", 1)),
    INERTIA(units("kg·m²", 1, "g·cm²", 1e-7, "lb·ft²", POUND * FOOT * FOOT)),
    STIFFNESS(units("N/m", 1, "N/mm", 1e3, "lbf/in", LBF / INCH)),
    VISCOSITY(units("Pa·s", 1, "mPa·s", 1e-3, "cP", 1e-3)),
    ANGLE(units("rad", 1, "°", DEGREE, "′", DEGREE / 60, "″", DEGREE / 3600)),
    TEMPERATURE(units(UnitDef("K"), UnitDef("°C", 1.0, 273.15), UnitDef("°F", 5.0 / 9, 459.67 * 5 / 9))),
    TEMPERATURE_DIFFERENCE(units("K", 1, "°C", 1, "°F", 5.0 / 9)),
    THERMAL_RESISTANCE(units("K/W", 1, "°C/W", 1)),
    THERMAL_CONDUCTIVITY(units("W/(m·K)", 1)),
    HEAT_TRANSFER(units("W/(m²·K)", 1)),
    SPECIFIC_HEAT(units("J/(kg·K)", 1, "kJ/(kg·K)", 1e3, "BTU/(lb·°F)", 4186.8)),
    LATENT_HEAT(units("J/kg", 1, "kJ/kg", 1e3, "BTU/lb", 2326)),
    EXPANSION(units("1/K", 1, "ppm/K", 1e-6)),
    AMOUNT(units("mol", 1, "mmol", 1e-3, "kmol", 1e3)),
    CONCENTRATION(units("mol/m³", 1, "mol/L", 1e3, "mmol/L", 1)),
    MOLAR_MASS(units("kg/mol", 1, "g/mol", 1e-3)),
    MOLAR_ENERGY(units("J/mol", 1, "kJ/mol", 1e3)),
    MOLAR_ENTROPY(units("J/(mol·K)", 1)),
    ABSORPTIVITY(units("m²/mol", 1, "L/(mol·cm)", 0.1)),
    INTENSITY(units("W/m²", 1, "mW/m²", 1e-3)),
    DATA(
        units(
            "bit", 1, "B", 8, "kB", 8e3, "MB", 8e6, "GB", 8e9, "TB", 8e12,
            "KiB", 8.0 * 1024, "MiB", 8.0 * 1048576, "GiB", 8.0 * 1073741824,
        ),
        steps = listOf(8.0 to "B", 8e3 to "kB", 8e6 to "MB", 8e9 to "GB", 8e12 to "TB"),
    ),
    DATA_RATE(units("bit/s", 1, "kbit/s", 1e3, "Mbit/s", 1e6, "Gbit/s", 1e9, "kB/s", 8e3, "MB/s", 8e6), true),
    DECIBEL(units("dB", 1)),
    /** A level against 1 mW; dBW counts from 1 W, 30 dB higher. */
    POWER_LEVEL(units(UnitDef("dBm"), UnitDef("dBW", 1.0, 30.0))),
    /** A level against 1 V; dBu counts from √0.6 V, dBmV from 1 mV. */
    VOLTAGE_LEVEL(units(UnitDef("dBV"), UnitDef("dBu", 1.0, 10 * kotlin.math.log10(0.6)), UnitDef("dBmV", 1.0, -60.0))),
    RATIO(units("", 1, "%", 1e-2, "ppm", 1e-6)),
    MONEY(units("", 1)),
    ENERGY_PRICE(units("/J", 1, "/kWh", 1 / 3.6e6)),
    FUEL_PRICE(units("/m³", 1, "/L", 1e3, "/gal", 1 / GALLON)),
    FUEL_ECONOMY(units("m/m³", 1, UnitDef("L/100 km", 1e8, inverse = true), "km/L", 1e6, "mpg", MILE / GALLON)),
    COVERAGE(units("m²/m³", 1, "m²/L", 1e3, "ft²/gal", FOOT * FOOT / GALLON)),
    DIMENSIONLESS(units("", 1)),
}

/** Looks up the units offered in the toolbox. */
object Units {
    /** Units of [d]; the first is the SI base unit. */
    fun of(d: Dimension): List<UnitDef> = d.units

    fun base(d: Dimension): UnitDef = d.units.first()

    /** The unit of [d] with exactly this symbol, or null. */
    fun find(d: Dimension, symbol: String): UnitDef? = d.units.firstOrNull { it.symbol == symbol }

    private val american = mapOf(
        "m" to "ft", "mm" to "in", "cm" to "in", "cm⁴" to "in⁴", "km" to "mi", "m²" to "ft²", "cm²" to "in²", "L" to "gal", "m³" to "ft³", "mL" to "fl oz",
        "kg" to "lb", "g" to "oz", "kg/m³" to "lb/ft³", "m/s" to "ft/s", "km/h" to "mph", "min/km" to "min/mi",
        "N" to "lbf", "N·m" to "lbf·ft", "kPa" to "psi", "bar" to "psi", "L/min" to "gpm", "m³/h" to "gpm", "kg/h" to "lb/h",
        "°C" to "°F", "L/100 km" to "mpg", "/L" to "/gal", "m²/L" to "ft²/gal", "N/m" to "lbf/in",
    )

    /** The unit [v] starts in: its own, or the American one for it when [system] is US. */
    fun default(v: Variable, system: UnitSystem = UnitSystem.METRIC): UnitDef {
        val american = if (system == UnitSystem.US && !v.metricOnly) american[v.defaultUnit]?.let { find(v.dimension, it) } else null
        return american ?: checkNotNull(find(v.dimension, v.defaultUnit)) { "${v.name}: no unit ${v.defaultUnit} in ${v.dimension}" }
    }
}
