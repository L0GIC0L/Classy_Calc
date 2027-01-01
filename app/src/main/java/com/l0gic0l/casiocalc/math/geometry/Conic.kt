package com.l0gic0l.casiocalc.math.geometry

import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real
import kotlin.math.abs

/** A point of the plane, or a direction in it. */
data class Spot(val x: Real, val y: Real) {
    val plain get() = x.toDouble() to y.toDouble()
    fun plus(d: Spot, times: Real) = Spot(R.add(x, R.mul(d.x, times)), R.add(y, R.mul(d.y, times)))
    fun dot(o: Spot) = R.add(R.mul(x, o.x), R.mul(y, o.y))

    /** A quarter turn to the left. */
    fun turned() = Spot(R.neg(y), x)
}

/** The line y = [slope]·x + [at], or x = [at] when it is upright and has no slope. */
data class Straight(val slope: Real?, val at: Real) {
    companion object {
        fun through(p: Spot, way: Spot): Straight {
            if (abs(way.x.toDouble()) <= 1e-12 * abs(way.y.toDouble())) return Straight(null, p.x)
            val m = R.div(way.y, way.x)
            return Straight(m, R.sub(p.y, R.mul(m, p.x)))
        }
    }
}

/** What Ax² + Bxy + Cy² + Dx + Ey + F = 0 draws. Directions have length 1. */
sealed interface Conic {
    class Circle(val centre: Spot, val radius: Real) : Conic

    /** [a] is half the longer axis, which goes [along]; [b] half the shorter. */
    class Ellipse(val centre: Spot, val a: Real, val b: Real, val along: Spot) : Conic {
        val c = R.sqrt(R.sub(R.mul(a, a), R.mul(b, b)))
        val eccentricity = R.div(c, a)
    }

    /** Opens [along] both ways. */
    class Hyperbola(val centre: Spot, val a: Real, val b: Real, val along: Spot) : Conic {
        val c = R.sqrt(R.add(R.mul(a, a), R.mul(b, b)))
        val eccentricity = R.div(c, a)
        val asymptotes = listOf(b, R.neg(b)).map { Straight.through(centre, Spot(Real.ZERO, Real.ZERO).plus(along, a).plus(along.turned(), it)) }
    }

    /** Opens [along], with the focus [p] from the vertex. */
    class Parabola(val vertex: Spot, val p: Real, val along: Spot) : Conic {
        val focus = vertex.plus(along, p)
        val axis = Straight.through(vertex, along)
        val directrix = Straight.through(vertex.plus(along, R.neg(p)), along.turned())
    }

    /** One line, or two that cross or run side by side. */
    class Lines(val lines: List<Straight>) : Conic
    class Point(val at: Spot) : Conic
    data object Nothing : Conic

    companion object {
        private val two = Real.of(2)
        private val four = Real.of(4)

        /** Rounding can leave a little where there should be nothing; exact numbers leave none. */
        private fun tidy(x: Real, scale: Double) = if (x is Real.Approx && abs(x.v) <= 1e-12 * scale) Real.ZERO else x

        private fun half(x: Real) = R.div(x, two)

        fun of(a: Real, b: Real, c: Real, d: Real, e: Real, f: Real): Conic {
            val size = listOf(a, b, c).maxOf { abs(it.toDouble()) }
            if (size == 0.0) {
                if (d.isZero && e.isZero) argError("x and y are missing")
                // Dx + Ey + F = 0, from the point of it nearest the origin.
                val way = Spot(R.neg(e), d)
                val k = R.neg(R.div(f, R.add(R.mul(d, d), R.mul(e, e))))
                return Lines(listOf(Straight.through(Spot(R.mul(d, k), R.mul(e, k)), way)))
            }
            val delta = tidy(R.sub(R.mul(b, b), R.mul(four, R.mul(a, c))), size * size)
            return if (delta.isZero) withoutCentre(a, b, c, d, e, f) else withCentre(a, b, c, d, e, f, delta)
        }

        /** The unit vector at half the angle whose cosine is [cos2], on the side [sin2] says. */
        private fun halfway(cos2: Real, sin2: Real): Spot {
            fun root(x: Real) = if (x.signum() <= 0) Real.ZERO else R.sqrt(half(x))
            val s = root(R.sub(Real.ONE, cos2))
            return Spot(root(R.add(Real.ONE, cos2)), if (sin2.signum() < 0) R.neg(s) else s)
        }

        private fun withCentre(a: Real, b: Real, c: Real, d: Real, e: Real, f: Real, delta: Real): Conic {
            val centre = Spot(
                R.div(R.sub(R.mul(two, R.mul(c, d)), R.mul(b, e)), delta),
                R.div(R.sub(R.mul(two, R.mul(a, e)), R.mul(b, d)), delta),
            )
            // Seen from the centre along its own axes the curve is l·u² + m·v² = n.
            val shift = half(R.add(R.mul(d, centre.x), R.mul(e, centre.y)))
            val n = tidy(R.neg(R.add(f, shift)), maxOf(abs(f.toDouble()), abs(shift.toDouble())))
            val l: Real
            val m: Real
            val along: Spot
            if (b.isZero) {
                l = a
                m = c
                along = Spot(Real.ONE, Real.ZERO)
            } else {
                val dif = R.sub(a, c)
                val r = R.sqrt(R.add(R.mul(dif, dif), R.mul(b, b)))
                l = half(R.add(R.add(a, c), r))
                m = half(R.sub(R.add(a, c), r))
                along = halfway(R.div(dif, r), b)
            }
            if (delta.signum() < 0) {
                if (n.isZero) return Point(centre)
                if (n.signum() != l.signum()) return Nothing
                val p = R.sqrt(R.div(n, l))
                val q = R.sqrt(R.div(n, m))
                return when {
                    R.cmp(p, q) == 0 -> Circle(centre, p)
                    R.cmp(p, q) > 0 -> Ellipse(centre, p, q, along)
                    else -> Ellipse(centre, q, p, along.turned())
                }
            }
            if (n.isZero) {
                val p = R.sqrt(R.div(Real.ONE, R.abs(l)))
                val q = R.sqrt(R.div(Real.ONE, R.abs(m)))
                return Lines(listOf(q, R.neg(q)).map { Straight.through(centre, Spot(Real.ZERO, Real.ZERO).plus(along, p).plus(along.turned(), it)) })
            }
            val p = R.sqrt(R.abs(R.div(n, l)))
            val q = R.sqrt(R.abs(R.div(n, m)))
            return if (n.signum() == l.signum()) Hyperbola(centre, p, q, along) else Hyperbola(centre, q, p, along.turned())
        }

        private fun withoutCentre(a: Real, b: Real, c: Real, d: Real, e: Real, f: Real): Conic {
            // l·t² + g·t + h·s + f = 0, with t measured along [across] and s along [axis].
            val l = R.add(a, c)
            val across = when {
                !b.isZero -> halfway(R.div(R.sub(a, c), l), R.div(b, l))
                a.isZero -> Spot(Real.ZERO, Real.ONE)
                else -> Spot(Real.ONE, Real.ZERO)
            }
            val axis = across.turned()
            val linear = Spot(d, e)
            val g = linear.dot(across)
            val h = tidy(linear.dot(axis), abs(d.toDouble()) + abs(e.toDouble()))
            val t = R.neg(R.div(g, R.mul(two, l)))
            val origin = Spot(Real.ZERO, Real.ZERO)
            if (h.isZero) {
                val gg = R.mul(g, g)
                val lf = R.mul(four, R.mul(l, f))
                val under = tidy(R.sub(gg, lf), maxOf(abs(gg.toDouble()), abs(lf.toDouble())))
                if (under.signum() < 0) return Nothing
                val apart = R.abs(R.div(R.sqrt(under), R.mul(two, l)))
                return Lines((if (apart.isZero) listOf(t) else listOf(R.sub(t, apart), R.add(t, apart))).map { Straight.through(origin.plus(across, it), axis) })
            }
            val s = R.div(R.sub(R.mul(l, R.mul(t, t)), f), h)
            val p = R.neg(R.div(h, R.mul(four, l)))
            val vertex = origin.plus(across, t).plus(axis, s)
            return Parabola(vertex, R.abs(p), if (p.signum() > 0) axis else Spot(R.neg(axis.x), R.neg(axis.y)))
        }
    }
}
