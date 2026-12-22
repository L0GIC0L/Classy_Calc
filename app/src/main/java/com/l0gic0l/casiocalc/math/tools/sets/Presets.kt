package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Preset

/*
 * Values that come up again and again. Properties of materials are typical ones for room
 * temperature, the kind printed in the tables at the back of a textbook.
 */

internal const val STANDARD_GRAVITY = 9.80665
internal const val LIGHT_SPEED = 299792458.0
internal const val PLANCK = 6.62607015e-34
internal const val ELEMENTARY_CHARGE = 1.602176634e-19
internal const val BOLTZMANN = 1.380649e-23
internal const val AVOGADRO = 6.02214076e23
internal const val GAS_CONSTANT = 8.31446261815324
internal const val FARADAY = 96485.33212331
internal const val STEFAN_BOLTZMANN = 5.670374419e-8

/** CODATA 2022. */
internal const val ELECTRIC_CONSTANT = 8.8541878188e-12
internal const val MAGNETIC_CONSTANT = 1.25663706127e-6
internal const val ELECTRON_MASS = 9.1093837139e-31

internal val gravities = listOf(
    Preset("Earth", STANDARD_GRAVITY), Preset("Moon", 1.625), Preset("Mars", 3.721), Preset("Jupiter", 24.79),
)

internal val bodyMasses = listOf(
    Preset("Sun", 1.98841e30), Preset("Earth", 5.9722e24), Preset("Moon", 7.346e22), Preset("Mars", 6.4171e23), Preset("Jupiter", 1.89813e27),
)

/** At 20 °C: annealed copper by the IACS definition, aluminium at 61 % of it. */
internal val resistivities = listOf(
    Preset("Copper", 1.7241e-8), Preset("Aluminium", 2.8264e-8), Preset("Silver", 1.59e-8), Preset("Gold", 2.44e-8),
    Preset("Iron", 9.71e-8), Preset("Nichrome", 1.10e-6),
)

internal val densities = listOf(
    Preset("Water", 1000.0), Preset("Sea water", 1025.0), Preset("Air", 1.204), Preset("Aluminium", 2700.0), Preset("Steel", 7850.0),
    Preset("Copper", 8960.0), Preset("Lead", 11340.0), Preset("Gold", 19300.0),
)

internal val fluidDensities = listOf(
    Preset("Water", 1000.0), Preset("Sea water", 1025.0), Preset("Petrol", 745.0), Preset("Diesel", 835.0), Preset("Mercury", 13534.0), Preset("Air", 1.204),
)

internal val specificHeats = listOf(
    Preset("Water", 4184.0), Preset("Ice", 2090.0), Preset("Air", 1005.0), Preset("Aluminium", 897.0), Preset("Steel", 490.0), Preset("Copper", 385.0),
)

internal val relativePermittivities = listOf(
    Preset("Vacuum", 1.0), Preset("PTFE", 2.1), Preset("Polyethylene", 2.25), Preset("FR-4", 4.4), Preset("Water", 80.0),
)
