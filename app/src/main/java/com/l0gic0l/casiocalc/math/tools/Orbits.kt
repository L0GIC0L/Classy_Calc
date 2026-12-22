package com.l0gic0l.casiocalc.math.tools

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Where the planets are, from the orbital elements that JPL publishes for approximate positions from
 * 1800 to 2050 (E. M. Standish): good to a fifth of a degree, and to a degree for Pluto.
 */
object Orbits {
    /** Kilometres in an astronomical unit. */
    const val AU = 149_597_870.7

    /** Seen from the Sun, in astronomical units, with [z] above the plane of the Earth's orbit. */
    class Place(val x: Double, val y: Double, val z: Double) {
        val fromSun: Double get() = sqrt(x * x + y * y + z * z)

        fun to(other: Place): Double = Place(x - other.x, y - other.y, z - other.z).fromSun
    }

    // Semi-major axis (au), eccentricity, inclination, mean longitude, longitudes of the perihelion and of
    // the ascending node (degrees) in 2000, and after them what each changes by in a century.
    private val elements = mapOf(
        Planet.MERCURY to doubleArrayOf(0.38709927, 0.20563593, 7.00497902, 252.25032350, 77.45779628, 48.33076593, 0.00000037, 0.00001906, -0.00594749, 149472.67411175, 0.16047689, -0.12534081),
        Planet.VENUS to doubleArrayOf(0.72333566, 0.00677672, 3.39467605, 181.97909950, 131.60246718, 76.67984255, 0.00000390, -0.00004107, -0.00078890, 58517.81538729, 0.00268329, -0.27769418),
        Planet.EARTH to doubleArrayOf(1.00000261, 0.01671123, -0.00001531, 100.46457166, 102.93768193, 0.0, 0.00000562, -0.00004392, -0.01294668, 35999.37244981, 0.32327364, 0.0),
        Planet.MARS to doubleArrayOf(1.52371034, 0.09339410, 1.84969142, -4.55343205, -23.94362959, 49.55953891, 0.00001847, 0.00007882, -0.00813131, 19140.30268499, 0.44441088, -0.29257343),
        Planet.JUPITER to doubleArrayOf(5.20288700, 0.04838624, 1.30439695, 34.39644051, 14.72847983, 100.47390909, -0.00011607, -0.00013253, -0.00183714, 3034.74612775, 0.21252668, 0.20469106),
        Planet.SATURN to doubleArrayOf(9.53667594, 0.05386179, 2.48599187, 49.95424423, 92.59887831, 113.66242448, -0.00125060, -0.00050991, 0.00193609, 1222.49362201, -0.41897216, -0.28867794),
        Planet.URANUS to doubleArrayOf(19.18916464, 0.04725744, 0.77263783, 313.23810451, 170.95427630, 74.01692503, -0.00196176, -0.00004397, -0.00242939, 428.48202785, 0.40805281, 0.04240589),
        Planet.NEPTUNE to doubleArrayOf(30.06992276, 0.00859048, 1.77004347, -55.12002969, 44.96476227, 131.78422574, 0.00026291, 0.00005105, 0.00035372, 218.45945325, -0.32241464, -0.00508664),
        Planet.PLUTO to doubleArrayOf(39.48211675, 0.24882730, 17.14001206, 238.92903833, 224.06891629, 110.30393684, -0.00031596, 0.00005170, 0.00004818, 145.20780515, -0.04062942, -0.01183482),
    )

    /** The bodies that go round the Sun, from the inside out. */
    val planets: List<Planet> = elements.keys.toList()

    /** Where [planet] is [day] days after 1 January 1970, 0:00 UTC. */
    fun place(planet: Planet, day: Double): Place {
        val now = at(planet, day)
        return onOrbit(now, Math.toRadians(now[3] - now[4]))
    }

    /** The whole orbit of [planet] as it is on [day], in [points] places. */
    fun path(planet: Planet, day: Double, points: Int): List<Place> = at(planet, day).let { e -> List(points) { onOrbit(e, 2 * PI * it / points) } }

    private fun at(planet: Planet, day: Double): DoubleArray {
        val e = elements.getValue(planet)
        val centuries = (day - 10_957.5) / 36_525
        return DoubleArray(6) { e[it] + e[it + 6] * centuries }
    }

    private fun onOrbit(e: DoubleArray, meanAnomaly: Double): Place {
        val (a, ecc) = e
        // Kepler's equation, by Newton's method.
        var anomaly = meanAnomaly + ecc * sin(meanAnomaly)
        repeat(8) { anomaly -= (anomaly - ecc * sin(anomaly) - meanAnomaly) / (1 - ecc * cos(anomaly)) }
        val along = a * (cos(anomaly) - ecc)
        val across = a * sqrt(1 - ecc * ecc) * sin(anomaly)
        val tilt = Math.toRadians(e[2])
        val node = Math.toRadians(e[5])
        val perihelion = Math.toRadians(e[4] - e[5])
        // Turned within the orbit to the perihelion, tipped by the inclination, then turned to the node.
        val u = along * cos(perihelion) - across * sin(perihelion)
        val v = along * sin(perihelion) + across * cos(perihelion)
        return Place(u * cos(node) - v * cos(tilt) * sin(node), u * sin(node) + v * cos(tilt) * cos(node), v * sin(tilt))
    }
}
