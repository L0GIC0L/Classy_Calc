package com.l0gic0l.casiocalc.math.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormulaSetsTest {
    private fun set(id: String) = FormulaCatalog.sets.getValue(id)
    private fun solve(id: String, vararg given: Pair<String, Double>) = FormulaEngine.solve(set(id), given.toMap())

    @Test fun pendulumPeriod() = assertEquals(2.006409, solve("pendulum", "L" to 1.0).values["T"]!!, 1e-6)
    @Test fun pendulumLengthFromPeriod() = assertEquals(1.0, solve("pendulum", "T" to 2.006409).values["L"]!!, 1e-5)
    @Test fun projectileRange() =
        assertEquals(10.19716, solve("projectile", "v0" to 10.0, "theta" to Math.toRadians(45.0)).values["R"]!!, 1e-5)
    @Test fun projectileHeightAndFlightTime() {
        val s = solve("projectile", "v0" to 10.0, "theta" to Math.toRadians(30.0))
        assertEquals(1.274646, s.values["H"]!!, 1e-5)
        assertEquals(1.019716, s.values["T"]!!, 1e-5)
    }
    @Test fun angleFromRangeTakesTheLowerOfTheTwo() {
        // 10 m/s at 60° and at 30° both reach 8.831 m; the answer is the one up to 45°.
        val s = solve("projectile", "v0" to 10.0, "R" to 10.0 * 10.0 * Math.sin(Math.toRadians(60.0)) / 9.80665)
        assertEquals(30.0, Math.toDegrees(s.values["theta"]!!), 1e-6)
        assertTrue(set("projectile").note!!.contains("90° − θ"))
    }
    @Test fun speedFromRangeAndAngle() =
        assertEquals(10.0, solve("projectile", "R" to 10.19716, "theta" to Math.toRadians(45.0)).values["v0"]!!, 1e-4)
    @Test fun kinematicsFallingTime() {
        val s = solve("kinematics", "u" to 0.0, "a" to 9.80665, "s" to 20.0)
        assertEquals(2.019619, s.values["t"]!!, 1e-6)
    }
    @Test fun kinematicsKeepsTheSignOfAFallingSpeed() {
        // Falling 20 m with up positive: v comes from v = u + at, not the sign-losing square root.
        val s = solve("kinematics", "u" to 0.0, "a" to -9.80665, "s" to -20.0)
        assertEquals(-19.805706, s.values["v"]!!, 1e-5)
        assertNull(s.conflict)
    }
    @Test fun kinematicsAcceptsTheLaterRootAndANegativeSpeed() {
        // Thrown up at 10 m/s, back at the start after 2 s moving down at 10 m/s.
        assertNull(solve("kinematics", "u" to 10.0, "a" to -10.0, "s" to 0.0, "t" to 2.0).conflict)
        assertNull(solve("kinematics", "u" to 10.0, "a" to -10.0, "v" to -10.0, "s" to 0.0).conflict)
        assertTrue(solve("kinematics", "u" to 10.0, "a" to -10.0, "s" to 0.0, "t" to 3.0).conflict != null)
    }
    @Test fun newtonsSecondLaw() = assertEquals(6.0, solve("force", "m" to 2.0, "a" to 3.0).values["F"]!!, 1e-12)
    @Test fun impulseChain() {
        val s = solve("force", "m" to 2.0, "a" to 3.0, "dt" to 0.5)
        assertEquals(3.0, s.values["J"]!!, 1e-12)
    }
    @Test fun kineticAndPotentialEnergy() {
        assertEquals(100.0, solve("energy", "m" to 2.0, "v" to 10.0).values["Ek"]!!, 1e-12)
        assertEquals(2 * 9.80665 * 5, solve("energy", "m" to 2.0, "h" to 5.0).values["Ep"]!!, 1e-9)
    }
    @Test fun workAndPower() = assertEquals(25.0, solve("energy", "F" to 50.0, "d" to 10.0, "t" to 20.0).values["P"]!!, 1e-12)
    @Test fun waveSpeedAndPeriod() {
        val s = solve("waves", "f" to 440.0, "lambda" to 0.78)
        assertEquals(343.2, s.values["v"]!!, 1e-9)
        assertEquals(1 / 440.0, s.values["T"]!!, 1e-12)
    }
    @Test fun earthEscapeSpeed() =
        assertEquals(11186.0, solve("gravity", "M" to 5.9722e24, "r" to 6.371e6).values["vEscape"]!!, 1.0)
    @Test fun earthSurfaceOrbitSpeedAndPeriod() {
        val s = solve("gravity", "M" to 5.9722e24, "r" to 6.371e6)
        assertEquals(7909.813, s.values["vOrbit"]!!, 1e-2)
        assertEquals(5060.824, s.values["TOrbit"]!!, 1e-2)
    }
    @Test fun gravitationalAttraction() =
        assertEquals(6.6743e-11, solve("gravity", "M" to 1.0, "m" to 1.0, "r" to 1.0).values["F"]!!, 1e-16)
    @Test fun ohmsLawHasAllTwelveSolvers() =
        assertEquals(12, FormulaCatalog.sets.getValue("ohm").relations.sumOf { it.solvers.size })
    @Test fun catalogHoldsEveryGroup() {
        assertEquals(
            listOf(
                "circuits", "filters", "rf", "opamp", "semis", "wires", "acpower", "motors", "process", "control", "datatiming",
                "physics", "heat", "light", "fields", "modern", "shapes", "chemistry", "percent", "household", "fitness", "photo", "curiosities",
            ),
            FormulaCatalog.groups.keys.toList(),
        )
        assertTrue("${FormulaCatalog.sets.size} sets", FormulaCatalog.sets.size >= 200)
        assertTrue("ohm" in FormulaCatalog.sets)
    }
    @Test fun everyDefaultUnitExistsInItsDimension() {
        for (s in FormulaCatalog.sets.values) for (v in s.variables) {
            assertTrue("${s.id}.${v.key}", Units.find(v.dimension, v.defaultUnit) != null)
        }
    }
    @Test fun noSetEverReportsNaN() {
        val s = solve("projectile", "v0" to 10.0, "R" to 1000.0)
        assertNull(s.values["theta"]); assertTrue(s.problems.containsKey("theta"))
    }
}
