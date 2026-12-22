package com.l0gic0l.casiocalc.math.tools

import kotlin.math.sqrt

/**
 * A body of the solar system, from the NASA Planetary Fact Sheets: [mass] in 10²⁴ kg, equatorial [radius]
 * in km, mean [distance] from the Sun in 10⁶ km (from the Earth for the Moon), [year] in days, the
 * [day] from noon to noon in hours, the mean temperature in °C, and [gravity] at the equator in m/s²
 * (the giants': at the cloud tops), which is what is left after the pull lost to the spin.
 */
enum class Planet(
    val label: String, val symbol: String, val mass: Double, val radius: Double, val distance: Double, val year: Double, val day: Double, val celsius: Int,
    val gravity: Double, val argb: Long,
) {
    MERCURY("Mercury", "☿", 0.33010, 2440.5, 57.909, 87.969, 4222.6, 167, 3.70, 0xFF9E9A94),
    VENUS("Venus", "♀", 4.8673, 6051.8, 108.210, 224.701, 2802.0, 464, 8.87, 0xFFE3BB76),
    EARTH("Earth", "♁", 5.9722, 6378.137, 149.598, 365.256, 24.0, 15, 9.80, 0xFF4B8BD4),
    MOON("Moon", "☾", 0.07346, 1738.1, 0.3844, 27.3217, 708.7, -20, 1.62, 0xFFBDBDBD),
    MARS("Mars", "♂", 0.64169, 3396.2, 227.956, 686.980, 24.6597, -65, 3.71, 0xFFD2603A),
    JUPITER("Jupiter", "♃", 1898.13, 71492.0, 778.479, 4332.589, 9.9259, -110, 23.12, 0xFFD9A066),
    SATURN("Saturn", "♄", 568.32, 60268.0, 1432.041, 10759.22, 10.656, -140, 8.96, 0xFFE5CC8F),
    URANUS("Uranus", "♅", 86.811, 25559.0, 2867.043, 30685.4, 17.24, -195, 8.69, 0xFF8FD3DA),
    NEPTUNE("Neptune", "♆", 102.409, 24764.0, 4514.953, 60189.0, 16.11, -200, 11.00, 0xFF4468D9),
    PLUTO("Pluto", "♇", 0.01303, 1188.0, 5906.376, 90560.0, 153.2820, -225, 0.62, 0xFFC9A88B);

    /** The speed to leave it for good, km/s. */
    val escapeSpeed: Double get() = sqrt(2 * G * mass * 1e24 / (radius * 1e3)) / 1e3

    /** How long light takes over [distance], in seconds. */
    val lightSeconds: Double get() = distance * 1e9 / 299_792_458.0

    /** What [kilograms] of body mass read on scales made for the Earth. */
    fun weight(kilograms: Double): Double = kilograms * gravity / 9.80665

    /** An age of [days] in this planet's years. */
    fun age(days: Double): Double = days / year

    companion object {
        private const val G = 6.6743e-11
    }
}
