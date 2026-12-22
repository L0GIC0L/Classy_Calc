package com.l0gic0l.casiocalc.math.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger
import java.time.LocalDate
import kotlin.random.Random

class NumbersTest {
    /** Masses from the periodictable package, in g/mol. */
    @Test fun molarMasses() {
        val published = mapOf(
            "H2O" to 18.015, "NaCl" to 58.43977, "H2SO4" to 98.072, "C6H12O6" to 180.156, "Ca(OH)2" to 74.092, "CuSO4·5H2O" to 249.677,
            "KAl(SO4)2·12H2O" to 474.37184, "(NH4)2SO4" to 132.134, "K4[Fe(CN)6]" to 368.3462, "C8H10N4O2" to 194.194, "Fe2O3" to 159.687, "UF6" to 352.01933,
        )
        for ((formula, mass) in published) assertEquals(formula, mass, MolarMass.of(formula).mass, 2e-4)
        // The same formula written other ways.
        for (text in listOf("CuSO4.5H2O", "CuSO₄·5H₂O", "CuSO4 * 5 H2O", "CuSO4(H2O)5")) assertEquals(text, 249.677, MolarMass.of(text).mass, 1e-4)
        assertEquals(136.134 + 18.015 / 2, MolarMass.of("CaSO4·0.5H2O").mass, 2e-4)
        assertEquals(96.056, MolarMass.of("SO4^2-").mass, 1e-3)
        assertEquals(listOf("Cu", "S", "O", "H"), MolarMass.of("CuSO4·5H2O").parts.map { it.element.symbol })
        assertEquals(9.0, MolarMass.of("CuSO4·5H2O").parts.first { it.element.symbol == "O" }.count, 0.0)
        for (bad in listOf("", "Xx2", "Ca(OH", "h2o", "Ca2+", "2", "Na)")) assertThrows(bad, IllegalArgumentException::class.java) { MolarMass.of(bad) }
    }

    @Test fun elements() {
        assertEquals(118, Elements.all.size)
        assertEquals((1..118).toList(), Elements.all.map { it.number })
        assertEquals(118, Elements.all.map { it.row to it.column }.toSet().size)
        assertEquals(118, Elements.all.map { it.symbol }.toSet().size)
        // The electrons in every configuration, the core included, add up to the atomic number.
        fun electrons(text: String): Int = text.split(' ').sumOf { t ->
            if (t.startsWith('[')) Elements[t.trim('[', ']')]!!.number else t.drop(2).ifEmpty { "1" }.toInt()
        }
        for (e in Elements.all) assertEquals(e.name, e.number, electrons(e.configuration))
        val iron = Elements["Fe"]!!
        assertEquals(listOf(8, 4), listOf(iron.group, iron.period))
        assertEquals("Solid", iron.stateAt(298.15))
        assertEquals("Liquid", Elements["Hg"]!!.stateAt(298.15))
        assertEquals("Liquid", Elements["Br"]!!.stateAt(298.15))
        assertEquals("Gas", Elements["He"]!!.stateAt(298.15))
        assertEquals("Solid", Elements["C"]!!.stateAt(298.15))
        assertNull(Elements["Og"]!!.stateAt(298.15))
        // Exactly eleven elements are gases at room temperature and two are liquid.
        assertEquals(listOf("H", "He", "N", "O", "F", "Ne", "Cl", "Ar", "Kr", "Xe", "Rn"), Elements.all.filter { it.stateAt(298.15) == "Gas" }.map { it.symbol })
        assertEquals(listOf("Br", "Hg"), Elements.all.filter { it.stateAt(298.15) == "Liquid" }.map { it.symbol })
        for (e in Elements.all) if (e.melts != null && e.boils != null && !e.sublimes) assertTrue(e.name, e.melts!! < e.boils!!)
    }

    @Test fun primesAndFactors() {
        val sieve = BooleanArray(20_000) { it >= 2 }
        for (i in 2 until 142) if (sieve[i]) for (j in i * i until sieve.size step i) sieve[j] = false
        for (n in sieve.indices) assertEquals("$n", sieve[n], NumberFacts.isPrime(n.toLong()))
        // Numbers that fool weaker tests, and the largest prime below 10^15.
        assertTrue(!NumberFacts.isPrime(3215031751) && !NumberFacts.isPrime(3474749660383) && !NumberFacts.isPrime(341550071728321))
        assertTrue(NumberFacts.isPrime(999_999_999_999_989))
        assertEquals(listOf(2L to 3, 3L to 2, 5L to 1), NumberFacts.factorise(360))
        assertEquals(listOf(999983L to 1, 1000003L to 1), NumberFacts.factorise(999983L * 1000003))
        assertEquals(listOf(31622743L to 2), NumberFacts.factorise(31622743L * 31622743))
        val random = Random(3)
        repeat(400) {
            val n = random.nextLong(1, NumberFacts.MAX)
            val factors = NumberFacts.factorise(n)
            assertEquals(n, factors.fold(1L) { p, (f, k) -> (1..k).fold(p) { q, _ -> q * f } })
            assertTrue(factors.all { NumberFacts.isPrime(it.first) })
        }
        for (n in 1L..500L) {
            val f = NumberFacts.factorise(n)
            val divisors = (1..n).filter { n % it == 0L }
            assertEquals(divisors, NumberFacts.divisors(f))
            assertEquals(divisors.size.toLong(), NumberFacts.divisorCount(f))
            assertEquals(BigInteger.valueOf(divisors.sum()), NumberFacts.divisorSum(f))
            assertEquals((1..n).count { BigInteger.valueOf(it).gcd(BigInteger.valueOf(n)) == BigInteger.ONE }.toLong(), NumberFacts.totient(n, f))
        }
        assertEquals(1009L, NumberFacts.nextPrime(1000))
        assertEquals(997L, NumberFacts.previousPrime(1000))
        assertNull(NumberFacts.previousPrime(2))
    }

    @Test fun numerals() {
        assertEquals("MCMXCIV", NumberFacts.roman(1994))
        assertEquals("MMXXVI", NumberFacts.roman(2026))
        assertNull(NumberFacts.roman(4000))
        for (n in 1L..3999L) assertEquals(n, NumberFacts.fromRoman(NumberFacts.roman(n)!!))
        for (bad in listOf("IIII", "VX", "IC", "ABC", "")) assertNull(bad, NumberFacts.fromRoman(bad))
        assertEquals("one million two hundred thirty-four thousand five hundred sixty-seven", NumberFacts.words(1_234_567))
        assertEquals("nineteen", NumberFacts.words(19))
        assertEquals("one hundred", NumberFacts.words(100))
        assertEquals("nine hundred ninety-nine trillion", NumberFacts.words(999_000_000_000_000))
    }

    @Test fun remarks() {
        fun has(n: Long, text: String) = assertTrue("$n: ${NumberFacts.remarks(n)}", NumberFacts.remarks(n).any { text in it })
        has(28, "Perfect"); has(28, "Triangular: 1 + 2 + … + 7"); has(8128, "Perfect"); has(1024, "2¹⁰"); has(144, "square of 12"); has(144, "Fibonacci")
        has(27, "cube of 3"); has(153, "sum of its digits"); has(9474, "sum of its digits"); has(120, "5!"); has(12321, "backwards"); has(7, "prime"); has(19, "Happy")
        has(1_304_969_544_928_657 / 2 * 0 + 498_454_011_879_264, "Fibonacci")
        assertTrue(NumberFacts.remarks(4).none { "Fibonacci" in it || "Happy" in it })
        assertEquals(111, NumberFacts.collatzSteps(27))
        assertEquals(0, NumberFacts.collatzSteps(1))
    }

    @Test fun music() {
        assertEquals(261.6256, Music.frequency(60.0), 1e-4)
        assertEquals(4186.009, Music.frequency(108.0), 1e-3)
        assertEquals("C4", Music.name(60)); assertEquals("A4", Music.name(69)); assertEquals("B-1".length, Music.name(11).length)
        assertEquals(61, Music.parse("C#4")); assertEquals(70, Music.parse("Bb")); assertEquals(59, Music.parse("Cb4")); assertNull(Music.parse("H4"))
        val (note, cents) = Music.nearest(445.0)
        assertEquals(69, note)
        assertEquals(19.56, cents, 0.01)
        assertEquals(500.0, Music.milliseconds(1.0, 120.0), 1e-9)
        assertEquals(listOf("C4", "E4", "G4"), Music.Chord.MAJOR.steps.map { Music.name(60 + it) })
        assertTrue(Music.isBlack(61) && !Music.isBlack(64))
    }

    /**
     * The NASA Planetary Fact Sheet as printed: mass, diameter, gravity, escape velocity, length of day,
     * distance and mean temperature.
     */
    @Test fun planets() {
        val printed = mapOf(
            Planet.MERCURY to listOf(0.330, 4879.0, 3.7, 4.3, 4222.6, 57.9, 167.0), Planet.VENUS to listOf(4.87, 12104.0, 8.9, 10.4, 2802.0, 108.2, 464.0),
            Planet.EARTH to listOf(5.97, 12756.0, 9.8, 11.2, 24.0, 149.6, 15.0), Planet.MOON to listOf(0.073, 3475.0, 1.6, 2.4, 708.7, 0.384, -20.0),
            Planet.MARS to listOf(0.642, 6792.0, 3.7, 5.0, 24.7, 228.0, -65.0), Planet.JUPITER to listOf(1898.0, 142984.0, 23.1, 59.5, 9.9, 778.5, -110.0),
            Planet.SATURN to listOf(568.0, 120536.0, 9.0, 35.5, 10.7, 1432.0, -140.0), Planet.URANUS to listOf(86.8, 51118.0, 8.7, 21.3, 17.2, 2867.0, -195.0),
            Planet.NEPTUNE to listOf(102.0, 49528.0, 11.0, 23.5, 16.1, 4515.0, -200.0), Planet.PLUTO to listOf(0.0130, 2376.0, 0.6, 1.2, 153.3, 5906.4, -225.0),
        )
        assertEquals(Planet.entries.toSet(), printed.keys)
        for (p in Planet.entries) {
            val mine = listOf(p.mass, 2 * p.radius, p.gravity, p.escapeSpeed, p.day, p.distance, p.celsius.toDouble())
            // Half a unit in the last digit printed, plus a hair for ties.
            val half = listOf(p.mass * 0.007, 2.0, 0.051, 0.051, 0.051, 0.06, 0.0)
            printed.getValue(p).forEachIndexed { i, x -> assertEquals("$p, column $i", x, mine[i], half[i]) }
            // Kepler's third law: a year squared goes with the distance cubed. The sheet gives the giants' orbits as they
            // are now, which is up to half a per cent off their mean.
            if (p != Planet.MOON) {
                val years = Math.pow(p.distance / Planet.EARTH.distance, 1.5)
                assertEquals(p.label, years, p.year / Planet.EARTH.year, years * 0.007)
            }
        }
        assertEquals(499.0, Planet.EARTH.lightSeconds, 0.1)
        assertEquals(1.28, Planet.MOON.lightSeconds, 0.01)
        assertEquals(26.5, Planet.MOON.weight(160.0), 0.4)
    }

    @Test fun dates() {
        val today = LocalDate.of(2026, 12, 22)
        val age = Dates.age(LocalDate.of(2000, 2, 29), today)!!
        assertEquals(listOf(26, 9, 23), listOf(age.years, age.months, age.days))
        assertEquals(LocalDate.of(2027, 3, 1), age.nextBirthday)
        assertEquals(27, age.turning)
        assertEquals(0L, Dates.age(LocalDate.of(1990, 12, 22), today)!!.daysToGo)
        assertNull(Dates.age(today.plusDays(1), today))
        // 22 December 2026 is a Tuesday.
        assertEquals(3L, Dates.workdays(today, today.plusDays(3)))
        assertEquals(5L, Dates.workdays(today, today.plusDays(7)))
        assertEquals(LocalDate.of(2026, 12, 28), Dates.plusWorkdays(today, 4))
        val random = Random(5)
        repeat(300) {
            val from = today.plusDays(random.nextLong(-20, 20))
            val n = random.nextLong(1, 60)
            val to = Dates.plusWorkdays(from, n)
            // Counting the days one by one arrives at the same date, forwards and backwards.
            assertEquals("$from + $n", generateSequence(from.plusDays(1)) { it.plusDays(1) }.filter { it.dayOfWeek.value <= 5 }.elementAt((n - 1).toInt()), to)
            assertEquals("$from - $n", generateSequence(from.minusDays(1)) { it.minusDays(1) }.filter { it.dayOfWeek.value <= 5 }.elementAt((n - 1).toInt()), Dates.plusWorkdays(from, -n))
        }
        assertEquals(5400L, Dates.duration("1:30"))
        assertEquals(5415L, Dates.duration("1:30:15"))
        assertEquals(5400L, Dates.duration("1h 30m"))
        assertEquals(5400L, Dates.duration("90 min"))
        assertEquals(5400L, Dates.duration("90"))
        assertEquals(45L, Dates.duration("45 seconds"))
        assertEquals(-60L, Dates.duration("-1 min"))
        assertNull(Dates.duration("soon"))
        assertNull(Dates.duration("1:75"))
        assertEquals("27:05:09", Dates.clock(97509))
    }

    @Test fun chance() {
        val c = Chance(Random(8))
        val rolls = c.dice(6000, 6)
        assertEquals((1..6).toSet(), rolls.toSet())
        for (face in 1..6) assertEquals(1000.0, rolls.count { it == face }.toDouble(), 150.0)
        assertEquals((3L..9L).toSet(), c.numbers(3, 9, 7, true).toSet())
        assertEquals(200, c.numbers(1, 1_000_000, 200, true).toSet().size)
        assertThrows(IllegalArgumentException::class.java) { c.numbers(1, 5, 6, true) }
        assertThrows(IllegalArgumentException::class.java) { c.numbers(5, 1, 1, false) }
        // Two dice show 10 or more in 6 of 36 throws, three show 16 or more in 10 of 216.
        assertEquals(6 / 36.0, Chance.atLeast(2, 6, 10), 1e-12)
        assertEquals(10 / 216.0, Chance.atLeast(3, 6, 16), 1e-12)
        assertEquals(1.0, Chance.atLeast(4, 20, 4), 1e-12)
    }

    /** Longitude in degrees, distance from the Sun and from the Earth in au: from ERFA's ephemeris (astropy), Pluto's from PyEphem. */
    @Test fun orbits() {
        val expected = mapOf(
            LocalDate.of(2000, 1, 1) to mapOf(
                Planet.MERCURY to Triple(253.78, 0.4665, 1.4155), Planet.EARTH to Triple(100.38, 0.9833, 0.0), Planet.MARS to Triple(359.45, 1.3912, 1.8496), Planet.SATURN to Triple(45.73, 9.1829, 8.6517),
            ),
            LocalDate.of(2026, 12, 22) to mapOf(
                Planet.MERCURY to Triple(252.27, 0.4662, 1.4340), Planet.VENUS to Triple(126.04, 0.7185, 0.5816), Planet.EARTH to Triple(90.27, 0.9837, 0.0), Planet.MARS to Triple(124.23, 1.6405, 0.9916),
                Planet.JUPITER to Triple(137.67, 5.3328, 4.7229), Planet.SATURN to Triple(13.63, 9.4094, 9.2320), Planet.URANUS to Triple(63.60, 19.4257, 18.5519), Planet.NEPTUNE to Triple(3.15, 29.8766, 29.8434),
                Planet.PLUTO to Triple(304.95, 35.6682, 36.4827),
            ),
            LocalDate.of(2049, 6, 30) to mapOf(Planet.VENUS to Triple(344.86, 0.7274, 0.9857), Planet.JUPITER to Triple(101.86, 5.1745, 6.1897), Planet.PLUTO to Triple(338.04, 41.3178, 40.8148)),
        )
        for ((date, planets) in expected) for ((planet, e) in planets) {
            val day = date.toEpochDay() + 0.5
            val place = Orbits.place(planet, day)
            val far = if (planet == Planet.PLUTO) 0.75 else 0.2
            val turn = Math.toDegrees(kotlin.math.atan2(place.y, place.x)) - e.first
            assertEquals("$planet's longitude on $date", 0.0, (turn + 540).mod(360.0) - 180, far)
            assertEquals("$planet from the Sun on $date", e.second, place.fromSun, 0.0012 * e.second)
            assertEquals("$planet from the Earth on $date", e.third, place.to(Orbits.place(Planet.EARTH, day)), 0.01)
        }
        // The path is the ellipse the planet moves on.
        for (p in Orbits.planets) {
            val r = Orbits.path(p, 20_000.0, 360).map { it.fromSun }
            assertEquals(p.label, p.distance * 1e6 / Orbits.AU, (r.min() + r.max()) / 2, 0.01 * r.max())
        }
    }

    @Test fun electronShells() {
        for (e in Elements.all) assertEquals(e.name, e.number, e.shells.sum())
        assertEquals(listOf(2, 8, 18, 1), Elements["Cu"]!!.shells)
        assertEquals(listOf(2, 8, 18, 18), Elements["Pd"]!!.shells)
        assertEquals(listOf(2, 8, 18, 32, 18, 1), Elements["Au"]!!.shells)
        assertEquals(listOf(2, 8, 18, 32, 21, 9, 2), Elements["U"]!!.shells)
        assertEquals("[Ar] 3d⁶ 4s²", Elements["Fe"]!!.printed)
        assertEquals("1s¹", Elements["H"]!!.printed)
    }

    @Test fun sharedBills() {
        fun check(s: Tips.Split, tip: Double, total: Double, each: Double, percent: Double) {
            assertEquals(tip, s.tip, 1e-9); assertEquals(total, s.total, 1e-9); assertEquals(each, s.each, 1e-9); assertEquals(percent, s.percent, 0.001)
        }
        // Half of 57.23 is 28.615, and nobody can pay half a cent.
        check(Tips.split(48.50, 0.0, 18.0, 2, Tips.Rounding.CENT), 8.73, 57.23, 28.62, 18.0)
        check(Tips.split(48.50, 0.0, 18.0, 2, Tips.Rounding.TOTAL), 9.50, 58.0, 29.0, 19.588)
        // The tax in the bill earns no tip.
        check(Tips.split(100.0, 10.0, 20.0, 4, Tips.Rounding.CENT), 18.0, 118.0, 29.50, 20.0)
        check(Tips.split(100.0, 10.0, 20.0, 4, Tips.Rounding.SHARE), 20.0, 120.0, 30.0, 22.222)
        // A round share stays as it is, and no tip is no tip.
        check(Tips.split(60.0, 0.0, 0.0, 3, Tips.Rounding.SHARE), 0.0, 60.0, 20.0, 0.0)
        for (people in 1..20) for (cents in listOf(1, 999, 4850, 123_457)) {
            val s = Tips.split(cents / 100.0, 0.0, 17.5, people, Tips.Rounding.CENT)
            assertTrue("$people people fall short of ${s.total}", s.each * people >= s.total - 1e-9 && s.each * people < s.total + 0.01 * people)
        }
    }
}
