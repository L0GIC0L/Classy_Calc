package com.l0gic0l.casiocalc.ui.menu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SubAppsTest {
    @Test fun numbersRunOneToNineThenLetters() {
        assertEquals("1", menuNumber(0)); assertEquals("9", menuNumber(8))
        assertEquals("A", menuNumber(9)); assertEquals("Z", menuNumber(34)); assertEquals("", menuNumber(35))
    }

    @Test fun hidingKeepsOrderAndNeverHidesSettings() {
        val v = visibleSubApps(setOf("stat", "ohm", "settings"))
        assertFalse(v.any { it.id == "stat" || it.id == "ohm" })
        assertEquals("settings", v.last().id)
        assertEquals(subApps.filter { it.id !in setOf("stat", "ohm") }.map { it.id }, v.map { it.id })
    }

    @Test fun idsAndRoutesAreUnique() {
        assertEquals(subApps.size, subApps.map { it.id }.toSet().size)
        assertEquals(subApps.size, subApps.map { it.route }.toSet().size)
    }
}
