package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.geometry.Triangle
import com.l0gic0l.casiocalc.math.geometry.Vectors
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Inequality
import com.l0gic0l.casiocalc.math.numeric.Inequality.Piece
import com.l0gic0l.casiocalc.math.numeric.Inequality.Relation
import com.l0gic0l.casiocalc.math.units.Conversions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Inequality, Vector, Triangle and Convert modes. */
class GeometryTest {
    private val f = Formatter(Settings())
    private fun show(r: Real) = RowText.structural(f.format(Value.of(r)))
    private fun show(v: List<Real>) = v.joinToString(",") { show(it) }
    private fun ints(vararg c: Long) = c.map { Real.of(it) }
    private fun ineq(rel: Relation, vararg c: Long) = Inequality.solve(ints(*c), rel).joinToString("; ") {
        when (it) {
            Piece.All -> "all"
            Piece.None -> "none"
            is Piece.Point -> "x=" + show(it.x)
            is Piece.Range -> (it.lo?.let { lo -> show(lo) + if (it.loClosed) "≤" else "<" } ?: "") + "x" +
                (it.hi?.let { hi -> (if (it.hiClosed) "≤" else "<") + show(hi) } ?: "")
        }
    }

    @Test fun quadraticInequalities() {
        assertEquals("x<−1; 2<x", ineq(Relation.GT, 1, -1, -2))
        assertEquals("−1≤x≤2", ineq(Relation.LE, 1, -1, -2))
        assertEquals("−{sqrt:2}<x<{sqrt:2}", ineq(Relation.LT, 1, 0, -2))
        // (x − 1)² touches zero at 1.
        assertEquals("x<1; 1<x", ineq(Relation.GT, 1, -2, 1))
        assertEquals("all", ineq(Relation.GE, 1, -2, 1))
        assertEquals("none", ineq(Relation.LT, 1, -2, 1))
        assertEquals("x=1", ineq(Relation.LE, 1, -2, 1))
        assertEquals("all", ineq(Relation.GT, 1, 0, 1))
        assertEquals("none", ineq(Relation.LE, 1, 0, 1))
    }

    @Test fun higherDegreeInequalities() {
        // (x − 1)²(x + 2) = x³ − 3x + 2
        assertEquals("−2≤x", ineq(Relation.GE, 1, 0, -3, 2))
        assertEquals("x<−2", ineq(Relation.LT, 1, 0, -3, 2))
        // (x² − 1)(x² − 4): roots ±1, ±2
        assertEquals("x<−2; −1<x<1; 2<x", ineq(Relation.GT, 1, 0, -5, 0, 4))
        // A negative leading coefficient flips the sign pattern.
        assertEquals("−1<x<2", ineq(Relation.GT, -1, 1, 2))
        assertThrows(CalcException::class.java) { Inequality.solve(ints(0, 1, 2), Relation.GT) }
    }

    @Test fun vectors() {
        val a = ints(1, 2, 3)
        val b = ints(4, 5, 6)
        assertEquals("{sqrt:14}", show(Vectors.norm(a)))
        assertEquals("32", show(Vectors.dot(a, b)))
        assertEquals("−3,6,−3", show(Vectors.cross(a, b)))
        assertEquals("5,7,9", show(Vectors.add(a, b)))
        assertEquals("45", show(Vectors.angle(ints(1, 0), ints(1, 1), AngleUnit.DEG)))
        assertEquals("{frac:π|2}", show(Vectors.angle(ints(1, 0), ints(0, 3), AngleUnit.RAD)))
        assertEquals("0,0,1", show(Vectors.cross(ints(1, 0), ints(0, 1))))
        assertEquals("{frac:3|5},{frac:4|5}", show(Vectors.unit(ints(3, 4))))
        assertEquals("2,0", show(Vectors.projection(ints(2, 3), ints(1, 0))))
        assertThrows(CalcException::class.java) { Vectors.unit(ints(0, 0)) }
    }

    private fun tri(vararg v: Long?, unit: AngleUnit = AngleUnit.DEG) =
        Triangle.solve(v.take(3).map { it?.let(Real::of) }, v.drop(3).map { it?.let(Real::of) }, unit)

    @Test fun triangles() {
        val sss = tri(3, 4, 5, null, null, null).single()
        assertEquals("90", show(sss.angles[2]))
        assertEquals("6", show(sss.area))
        assertEquals("12", show(sss.perimeter))
        val sas = tri(null, 1, 1, 60, null, null).single()
        assertEquals("1,1,1", show(sas.sides))
        assertEquals("60,60,60", show(sas.angles))
        assertEquals("{frac:{sqrt:3}|4}", show(sas.area))
        val aas = tri(1, null, null, 30, 60, null).single()
        assertEquals("1,{sqrt:3},2", show(aas.sides))
        assertEquals("90", show(aas.angles[2]))
        val rad = tri(3, 4, 5, null, null, null, unit = AngleUnit.RAD).single()
        assertEquals("{frac:π|2}", show(rad.angles[2]))
    }

    @Test fun ambiguousTriangle() {
        val two = tri(6, 10, null, 30, null, null)
        assertEquals(2, two.size)
        assertEquals(56.44269024, two[0].angles[1].toDouble(), 1e-8)
        assertEquals(123.55730976, two[1].angles[1].toDouble(), 1e-8)
        two.forEach { s -> assertEquals(180.0, s.angles.sumOf { it.toDouble() }, 1e-9) }
        // A right-angled case has only one triangle.
        assertEquals(1, tri(1, 2, null, 30, null, null).size)
        assertThrows(CalcException::class.java) { tri(2, 10, null, 30, null, null) }
        assertThrows(CalcException::class.java) { tri(1, 2, 5, null, null, null) }
        assertThrows(CalcException::class.java) { tri(null, null, null, 60, 60, 60) }
        assertThrows(CalcException::class.java) { tri(3, 4, null, null, null, null) }
    }

    @Test fun units() {
        fun conv(x: Double, cat: String, from: String, to: String): Double {
            val c = Conversions.categories.first { it.name == cat }
            return Conversions.convert(x, c.units.first { it.symbol == from }, c.units.first { it.symbol == to })
        }
        assertEquals(1.609344, conv(1.0, "Length", "mi", "km"), 1e-12)
        assertEquals(212.0, conv(100.0, "Temperature", "°C", "°F"), 1e-9)
        assertEquals(-40.0, conv(-40.0, "Temperature", "°F", "°C"), 1e-9)
        assertEquals(273.15, conv(0.0, "Temperature", "°C", "K"), 1e-9)
        assertEquals(14.695948775513449, conv(1.0, "Pressure", "atm", "psi"), 1e-9)
        assertEquals(745.6998715822702, conv(1.0, "Power", "hp", "W"), 1e-9)
        assertEquals(180.0, conv(Math.PI, "Angle", "rad", "°"), 1e-9)
        assertEquals(1024.0, conv(1.0, "Data", "MiB", "KiB"), 1e-9)
        assertEquals(236.5882365, conv(1.0, "Volume", "cup", "mL"), 1e-9)
    }
}
