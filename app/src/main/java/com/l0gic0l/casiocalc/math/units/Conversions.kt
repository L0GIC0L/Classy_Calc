package com.l0gic0l.casiocalc.math.units

import kotlin.math.PI

/**
 * Unit conversion like the fx-991EX's CONV menu. Each unit is (x + [offset]) × [factor] in the
 * category's SI unit; only temperatures need an offset.
 */
class MeasureUnit(val name: String, val symbol: String, val factor: Double, val offset: Double = 0.0)

class UnitCategory(val name: String, val units: List<MeasureUnit>)

object Conversions {
    fun convert(x: Double, from: MeasureUnit, to: MeasureUnit): Double = (x + from.offset) * from.factor / to.factor - to.offset

    private const val INCH = 0.0254
    private const val FOOT = 0.3048
    private const val POUND = 0.45359237
    private const val G0 = 9.80665
    private const val US_GALLON = 3.785411784e-3
    private const val BTU = 1055.05585262
    private const val FT_LBF = FOOT * POUND * G0

    val categories = listOf(
        UnitCategory(
            "Length",
            listOf(
                MeasureUnit("nanometre", "nm", 1e-9), MeasureUnit("micrometre", "µm", 1e-6), MeasureUnit("millimetre", "mm", 1e-3),
                MeasureUnit("centimetre", "cm", 1e-2), MeasureUnit("metre", "m", 1.0), MeasureUnit("kilometre", "km", 1e3),
                MeasureUnit("thou (mil)", "mil", INCH / 1000), MeasureUnit("inch", "in", INCH), MeasureUnit("foot", "ft", FOOT),
                MeasureUnit("yard", "yd", 0.9144), MeasureUnit("mile", "mi", 1609.344), MeasureUnit("nautical mile", "nmi", 1852.0),
                MeasureUnit("ångström", "Å", 1e-10), MeasureUnit("astronomical unit", "au", 1.495978707e11),
                MeasureUnit("light-year", "ly", 9.4607304725808e15), MeasureUnit("parsec", "pc", 3.0856775814913673e16),
            ),
        ),
        UnitCategory(
            "Area",
            listOf(
                MeasureUnit("square millimetre", "mm²", 1e-6), MeasureUnit("square centimetre", "cm²", 1e-4), MeasureUnit("square metre", "m²", 1.0),
                MeasureUnit("hectare", "ha", 1e4), MeasureUnit("square kilometre", "km²", 1e6), MeasureUnit("square inch", "in²", INCH * INCH),
                MeasureUnit("square foot", "ft²", FOOT * FOOT), MeasureUnit("square yard", "yd²", 0.9144 * 0.9144),
                MeasureUnit("acre", "ac", 4046.8564224), MeasureUnit("square mile", "mi²", 1609.344 * 1609.344),
            ),
        ),
        UnitCategory(
            "Volume",
            listOf(
                MeasureUnit("millilitre", "mL", 1e-6), MeasureUnit("litre", "L", 1e-3), MeasureUnit("cubic centimetre", "cm³", 1e-6),
                MeasureUnit("cubic metre", "m³", 1.0), MeasureUnit("cubic inch", "in³", INCH * INCH * INCH), MeasureUnit("cubic foot", "ft³", FOOT * FOOT * FOOT),
                MeasureUnit("US teaspoon", "tsp", US_GALLON / 768), MeasureUnit("US tablespoon", "tbsp", US_GALLON / 256),
                MeasureUnit("US fluid ounce", "fl oz", US_GALLON / 128), MeasureUnit("US cup", "cup", US_GALLON / 16),
                MeasureUnit("US pint", "pt", US_GALLON / 8), MeasureUnit("US quart", "qt", US_GALLON / 4), MeasureUnit("US gallon", "gal", US_GALLON),
                MeasureUnit("imperial fluid ounce", "UK fl oz", 2.84130625e-5), MeasureUnit("imperial gallon", "UK gal", 4.54609e-3),
                MeasureUnit("oil barrel", "bbl", US_GALLON * 42),
            ),
        ),
        UnitCategory(
            "Mass",
            listOf(
                MeasureUnit("milligram", "mg", 1e-6), MeasureUnit("gram", "g", 1e-3), MeasureUnit("kilogram", "kg", 1.0), MeasureUnit("tonne", "t", 1e3),
                MeasureUnit("carat", "ct", 2e-4), MeasureUnit("grain", "gr", POUND / 7000), MeasureUnit("ounce", "oz", POUND / 16), MeasureUnit("pound", "lb", POUND),
                MeasureUnit("stone", "st", POUND * 14), MeasureUnit("short ton", "US ton", POUND * 2000), MeasureUnit("long ton", "UK ton", POUND * 2240),
                MeasureUnit("atomic mass unit", "u", 1.66053906892e-27),
            ),
        ),
        UnitCategory(
            "Time",
            listOf(
                MeasureUnit("nanosecond", "ns", 1e-9), MeasureUnit("microsecond", "µs", 1e-6), MeasureUnit("millisecond", "ms", 1e-3),
                MeasureUnit("second", "s", 1.0), MeasureUnit("minute", "min", 60.0), MeasureUnit("hour", "h", 3600.0), MeasureUnit("day", "d", 86400.0),
                MeasureUnit("week", "wk", 604800.0), MeasureUnit("year (365.25 days)", "yr", 31557600.0),
            ),
        ),
        UnitCategory(
            "Speed",
            listOf(
                MeasureUnit("metre per second", "m/s", 1.0), MeasureUnit("kilometre per hour", "km/h", 1 / 3.6), MeasureUnit("foot per second", "ft/s", FOOT),
                MeasureUnit("mile per hour", "mph", 0.44704), MeasureUnit("knot", "kn", 1852.0 / 3600), MeasureUnit("speed of light", "c", 299792458.0),
            ),
        ),
        UnitCategory(
            "Temperature",
            listOf(
                MeasureUnit("degree Celsius", "°C", 1.0, 273.15), MeasureUnit("degree Fahrenheit", "°F", 5.0 / 9, 459.67),
                MeasureUnit("kelvin", "K", 1.0), MeasureUnit("degree Rankine", "°R", 5.0 / 9),
            ),
        ),
        UnitCategory(
            "Pressure",
            listOf(
                MeasureUnit("pascal", "Pa", 1.0), MeasureUnit("kilopascal", "kPa", 1e3), MeasureUnit("megapascal", "MPa", 1e6),
                MeasureUnit("millibar", "mbar", 100.0), MeasureUnit("bar", "bar", 1e5), MeasureUnit("atmosphere", "atm", 101325.0),
                MeasureUnit("torr", "Torr", 101325.0 / 760), MeasureUnit("millimetre of mercury", "mmHg", 133.322387415),
                MeasureUnit("inch of mercury", "inHg", 3386.389), MeasureUnit("pound per square inch", "psi", POUND * G0 / (INCH * INCH)),
            ),
        ),
        UnitCategory(
            "Energy",
            listOf(
                MeasureUnit("joule", "J", 1.0), MeasureUnit("kilojoule", "kJ", 1e3), MeasureUnit("megajoule", "MJ", 1e6),
                MeasureUnit("calorie", "cal", 4.184), MeasureUnit("kilocalorie", "kcal", 4184.0), MeasureUnit("watt-hour", "Wh", 3600.0),
                MeasureUnit("kilowatt-hour", "kWh", 3.6e6), MeasureUnit("electronvolt", "eV", 1.602176634e-19),
                MeasureUnit("British thermal unit", "BTU", BTU), MeasureUnit("foot-pound", "ft·lbf", FT_LBF), MeasureUnit("erg", "erg", 1e-7),
            ),
        ),
        UnitCategory(
            "Power",
            listOf(
                MeasureUnit("watt", "W", 1.0), MeasureUnit("kilowatt", "kW", 1e3), MeasureUnit("megawatt", "MW", 1e6),
                MeasureUnit("horsepower", "hp", 550 * FT_LBF), MeasureUnit("metric horsepower", "PS", 75 * G0),
                MeasureUnit("BTU per hour", "BTU/h", BTU / 3600), MeasureUnit("foot-pound per second", "ft·lbf/s", FT_LBF),
            ),
        ),
        UnitCategory(
            "Force",
            listOf(
                MeasureUnit("newton", "N", 1.0), MeasureUnit("kilonewton", "kN", 1e3), MeasureUnit("dyne", "dyn", 1e-5),
                MeasureUnit("kilogram-force", "kgf", G0), MeasureUnit("pound-force", "lbf", POUND * G0),
            ),
        ),
        UnitCategory(
            "Angle",
            listOf(
                MeasureUnit("degree", "°", PI / 180), MeasureUnit("radian", "rad", 1.0), MeasureUnit("gradian", "grad", PI / 200),
                MeasureUnit("arcminute", "′", PI / 10800), MeasureUnit("arcsecond", "″", PI / 648000), MeasureUnit("revolution", "rev", 2 * PI),
            ),
        ),
        UnitCategory(
            "Data",
            listOf(
                MeasureUnit("bit", "bit", 1.0), MeasureUnit("byte", "B", 8.0), MeasureUnit("kilobyte", "kB", 8e3), MeasureUnit("megabyte", "MB", 8e6),
                MeasureUnit("gigabyte", "GB", 8e9), MeasureUnit("terabyte", "TB", 8e12), MeasureUnit("kibibyte", "KiB", 8.0 * 1024),
                MeasureUnit("mebibyte", "MiB", 8.0 * 1024 * 1024), MeasureUnit("gibibyte", "GiB", 8.0 * 1024 * 1024 * 1024),
                MeasureUnit("tebibyte", "TiB", 8.0 * 1024 * 1024 * 1024 * 1024),
            ),
        ),
    )
}

/** A physical constant; [value] is in SI units given by [unit]. */
class Constant(val name: String, val symbol: String, val value: Double, val unit: String)

/** CODATA 2022 recommended values, like the fx-991EX's CONST menu. Values marked exact are defined. */
object Constants {
    val all = listOf(
        Constant("Speed of light in vacuum", "c", 299792458.0, "m s⁻¹"),
        Constant("Planck constant", "h", 6.62607015e-34, "J s"),
        Constant("Reduced Planck constant", "ħ", 1.054571817e-34, "J s"),
        Constant("Elementary charge", "e", 1.602176634e-19, "C"),
        Constant("Boltzmann constant", "k", 1.380649e-23, "J K⁻¹"),
        Constant("Avogadro constant", "Nᴀ", 6.02214076e23, "mol⁻¹"),
        Constant("Molar gas constant", "R", 8.314462618, "J mol⁻¹ K⁻¹"),
        Constant("Faraday constant", "F", 96485.33212, "C mol⁻¹"),
        Constant("Newtonian constant of gravitation", "G", 6.67430e-11, "m³ kg⁻¹ s⁻²"),
        Constant("Standard acceleration of gravity", "g", 9.80665, "m s⁻²"),
        Constant("Standard atmosphere", "atm", 101325.0, "Pa"),
        Constant("Electron mass", "mₑ", 9.1093837139e-31, "kg"),
        Constant("Proton mass", "mₚ", 1.67262192595e-27, "kg"),
        Constant("Neutron mass", "mₙ", 1.67492750056e-27, "kg"),
        Constant("Atomic mass constant", "u", 1.66053906892e-27, "kg"),
        Constant("Vacuum electric permittivity", "ε₀", 8.8541878188e-12, "F m⁻¹"),
        Constant("Vacuum magnetic permeability", "μ₀", 1.25663706127e-6, "N A⁻²"),
        Constant("Coulomb constant", "kₑ", 8.9875517862e9, "N m² C⁻²"),
        Constant("Characteristic impedance of vacuum", "Z₀", 376.730313412, "Ω"),
        Constant("Fine-structure constant", "α", 7.2973525643e-3, ""),
        Constant("Rydberg constant", "R∞", 10973731.568157, "m⁻¹"),
        Constant("Bohr radius", "a₀", 5.29177210544e-11, "m"),
        Constant("Classical electron radius", "rₑ", 2.8179403205e-15, "m"),
        Constant("Compton wavelength", "λc", 2.42631023538e-12, "m"),
        Constant("Bohr magneton", "μB", 9.2740100657e-24, "J T⁻¹"),
        Constant("Nuclear magneton", "μN", 5.0507837393e-27, "J T⁻¹"),
        Constant("Magnetic flux quantum", "Φ₀", 2.067833848e-15, "Wb"),
        Constant("Conductance quantum", "G₀", 7.748091729e-5, "S"),
        Constant("Josephson constant", "Kᴊ", 4.835978484e14, "Hz V⁻¹"),
        Constant("von Klitzing constant", "Rᴋ", 25812.80745, "Ω"),
        Constant("Stefan–Boltzmann constant", "σ", 5.670374419e-8, "W m⁻² K⁻⁴"),
        Constant("Wien displacement constant", "b", 2.897771955e-3, "m K"),
        Constant("First radiation constant", "c₁", 3.741771852e-16, "W m²"),
        Constant("Second radiation constant", "c₂", 1.438776877e-2, "m K"),
        Constant("Molar volume of ideal gas (273.15 K, 101.325 kPa)", "Vm", 22.41396954e-3, "m³ mol⁻¹"),
        Constant("Electron volt", "eV", 1.602176634e-19, "J"),
    )
}
