package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.geometry.Conic
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.ui.conic.conicLines
import com.l0gic0l.casiocalc.ui.conic.drawingOf
import com.l0gic0l.casiocalc.ui.form.Line
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/** Conic graphs: what an equation is, and that every point drawn for it fits it. */
class ConicTest {
    private fun conic(vararg c: Long) = c.map { Real.of(it) }.let { Conic.of(it[0], it[1], it[2], it[3], it[4], it[5]) }

    /** The answer's text rows, after its heading. */
    private fun told(vararg c: Long): Map<String, String> {
        val lines = conicLines(conic(*c), Settings())
        return lines.filterIsInstance<Line.Text>().associate { it.label to it.text } + ("" to (lines.first() as Line.Heading).text)
    }

    @Test fun circle() {
        val c = conic(1, 0, 1, -2, -4, -4) as Conic.Circle
        assertEquals(Real.of(3), c.radius)
        assertEquals("(1, 2)", told(1, 0, 1, -2, -4, -4)["Centre"])
        // Written with other signs it is the same.
        assertEquals(Real.of(3), (conic(-2, 0, -2, 4, 8, 8) as Conic.Circle).radius)
    }

    @Test fun ellipse() {
        val t = told(4, 0, 9, -8, 36, 4)
        assertEquals("Ellipse", t[""])
        assertEquals("(1, −2)", t["Centre"])
        assertEquals("(4, −2)\n(−2, −2)", t["Vertices"])
        assertEquals("(1+√5, −2)\n(1−√5, −2)", t["Foci"])
        // The long axis upright.
        assertEquals("(0, 3)\n(0, −3)", told(9, 0, 4, 0, 0, -36)["Vertices"])
    }

    @Test fun hyperbola() {
        val t = told(4, 0, -9, 0, 0, -36)
        assertEquals("Hyperbola", t[""])
        assertEquals("(3, 0)\n(−3, 0)", t["Vertices"])
        assertEquals("y = (2/3)x\ny = −(2/3)x", t["Asymptotes"])
        assertEquals("(0, 2)\n(0, −2)", told(4, 0, -9, 0, 0, 36)["Vertices"])
        // xy = 1, whose asymptotes are the axes.
        val turned = told(0, 1, 0, 0, 0, -1)
        assertEquals("(1, 1)\n(−1, −1)", turned["Vertices"])
        assertEquals(setOf("x = 0", "y = 0"), turned["Asymptotes"]!!.split("\n").toSet())
    }

    @Test fun parabola() {
        // y = x²
        var t = told(1, 0, 0, 0, -1, 0)
        assertEquals("Parabola", t[""])
        assertEquals("(0, 0)", t["Vertex"])
        assertEquals("(0, 1/4)", t["Focus"])
        assertEquals("y = −1/4", t["Directrix"])
        assertEquals("x = 0", t["Axis"])
        // (y − 2)² = −4(x − 1) opens to the left.
        t = told(0, 0, 1, 4, -4, 0)
        assertEquals("(1, 2)", t["Vertex"])
        assertEquals("(0, 2)", t["Focus"])
        assertEquals("x = 2", t["Directrix"])
        // (x + y)² = x − y lies aslant.
        assertTrue(conic(1, 2, 1, -1, 1, 0) is Conic.Parabola)
    }

    @Test fun whatIsNoCurve() {
        assertEquals("Two lines that cross", told(1, 0, -1, 0, 0, 0)[""])
        assertEquals(mapOf("" to "Two parallel lines", "Line 1" to "x = −2", "Line 2" to "x = 2"), told(1, 0, 0, 0, 0, -4))
        assertEquals(mapOf("" to "A straight line", "Line" to "y = −x"), told(1, 2, 1, 0, 0, 0))
        assertEquals(mapOf("" to "A straight line", "Line" to "y = 2x + 3"), told(0, 0, 0, 2, -1, 3))
        assertEquals("(1, −1)", told(1, 0, 1, -2, 2, 2)["Point"])
        assertEquals("Nothing to draw", told(1, 0, 1, 0, 0, 1)[""])
        assertEquals("Nothing to draw", told(1, 0, 0, 0, 0, 1)[""])
        assertThrows(CalcException::class.java) { conic(0, 0, 0, 0, 0, 1) }
    }

    /** Whatever the equation, the points drawn for it are on it. */
    @Test fun thePictureFitsTheEquation() {
        val random = Random(7)
        val kinds = HashMap<String, Int>()
        repeat(4000) {
            val c = LongArray(6) { random.nextLong(-6, 7) }
            if (c.take(5).all { it == 0L }) return@repeat
            // Every third one a perfect square, for parabolas and parallel lines that lie aslant.
            if (it % 3 == 0) { c[0] = c[1] * c[1]; c[2] = c[3] * c[3]; c[1] = 2 * c[1] * c[3] }
            if (c.take(5).all { it == 0L }) return@repeat
            val conic = conic(*c)
            kinds.merge(conic::class.simpleName!!, 1, Int::plus)
            val d = drawingOf(conic)
            val onLines = d.lines.flatMap { l -> listOf(-3.0, 0.5, 4.0).map { t -> l.slope?.let { m -> t to m.toDouble() * t + l.at.toDouble() } ?: (l.at.toDouble() to t) } }
            val points = d.curves.flatten() + onLines + listOfNotNull((conic as? Conic.Point)?.at?.plain)
            for ((x, y) in points) {
                val terms = listOf(c[0] * x * x, c[1] * x * y, c[2] * y * y, c[3] * x, c[4] * y, c[5].toDouble())
                assertTrue("${c.toList()} at $x, $y", abs(terms.sum()) <= 1e-8 * (1 + terms.sumOf { abs(it) }))
            }
        }
        assertEquals(kinds.toString(), setOf("Circle", "Ellipse", "Hyperbola", "Parabola", "Lines", "Point", "Nothing"), kinds.keys)
    }
}
