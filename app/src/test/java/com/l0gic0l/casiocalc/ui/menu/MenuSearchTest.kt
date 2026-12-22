package com.l0gic0l.casiocalc.ui.menu

import com.l0gic0l.casiocalc.math.tools.FormulaCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuSearchTest {
    private fun first(query: String) = searchMenu(query).firstOrNull()?.title

    @Test fun everySubAppAndSetIsFoundByItsName() {
        for (app in subApps) assertTrue(app.title, searchMenu(app.title).any { it.route == app.route })
        for (set in FormulaCatalog.sets.values) assertTrue(set.title, searchMenu(set.title).any { it.route == "tool/${set.id}" })
    }

    @Test fun nameStartingWithTheQueryComesFirst() {
        assertEquals("Graph", first("gra"))
        assertEquals("Ohm's law", first("ohms"))
        assertEquals("Pendulum", first("pend"))
    }

    @Test fun everyWordHasToMatch() {
        val hits = searchMenu("voltage divider").map { it.title }
        assertEquals("Voltage divider", hits.first())
        assertTrue(hits.none { it == "Pendulum" })
        assertEquals(emptyList<Hit>(), searchMenu("voltage giraffe"))
    }

    @Test fun quantitiesInsideASetAreSearchedToo() {
        // No set is called "young's modulus"; the beam and stress sets have a field with that name.
        assertTrue(searchMenu("youngs modulus").map { it.title }.contains("Beam deflection"))
    }

    @Test fun blankFindsNothing() {
        assertEquals(emptyList<Hit>(), searchMenu(""))
        assertEquals(emptyList<Hit>(), searchMenu("   "))
    }

    @Test fun noRouteIsListedTwice() {
        for (q in listOf("a", "e", "ohm", "power")) {
            val routes = searchMenu(q).map { it.route }
            assertEquals(q, routes.size, routes.toSet().size)
        }
    }
}
