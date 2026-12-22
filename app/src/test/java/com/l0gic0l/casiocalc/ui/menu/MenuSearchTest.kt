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

    @Test fun everydayWordsAreFound() {
        val words = """decibel color celsius fahrenheit mile feet mortgage savings quadratic pythagoras rtd 4-20 opamp hash crc sha256 ascii boolean ip cidr float hex
            isotope gold mars jupiter snell hooke e=mc2 birthday age calendar timestamp bpm note lottery grade gpa weather heat cooking cup recipe marathon calories bmi mpg
            t-test bell curve gaussian standard deviation spreadsheet horsepower solenoid cutoff barcode isbn iban meteor lightning aliens schwarzschild"""
        assertEquals(emptyList<String>(), words.split(Regex("\\s+")).filter { searchMenu(it).isEmpty() })
    }

    @Test fun otherNamesComeBeforePassingMentions() {
        assertEquals("Subnets", first("ip"))
        assertEquals("Music", first("note"))
        assertEquals("Convert", first("mile"))
        assertEquals("Periodic table", first("gold"))
        // Words for a calculator that is no longer there would mislead.
        val routes = subApps.map { it.route } + FormulaCatalog.sets.keys.map { "tool/$it" }
        assertEquals(emptySet<String>(), searchWords.keys - routes.toSet())
    }
}
