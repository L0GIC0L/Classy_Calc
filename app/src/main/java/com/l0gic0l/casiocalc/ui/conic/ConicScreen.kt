package com.l0gic0l.casiocalc.ui.conic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.eval.Trig
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.geometry.Conic
import com.l0gic0l.casiocalc.math.geometry.Spot
import com.l0gic0l.casiocalc.math.geometry.Straight
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormProblem
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.form.spokenParts
import com.l0gic0l.casiocalc.ui.form.sumParts
import com.l0gic0l.casiocalc.ui.form.tiles
import kotlin.math.atan2

private const val ANY = 0
private const val CIRCLE = 1
private const val ELLIPSE = 2
private const val HYPERBOLA = 3
private const val PARABOLA = 4

private val SHAPE = FormChoice("conic.shape", "Start from", listOf("Any equation", "Circle", "Ellipse", "Hyperbola", "Parabola"))
private val OPENS = FormChoice("conic.opens", "Opens", listOf("Sideways", "Up and down"))

private val TERMS = listOf("x²", "xy", "y²", "x", "y", "")

// 4x² + 9y² − 8x + 36y + 4 = 0 to start with, an ellipse around (1, −2).
private val GENERAL = listOf(4L, 0L, 9L, -8L, 36L, 4L).mapIndexed { i, d ->
    val name = "${'A' + i}"
    FormField("conic.$name", name, "Coefficient $name", Value.of(d), hint = if (TERMS[i].isEmpty()) "constant term" else "coefficient of ${TERMS[i]}", group = "Coefficients")
}

private fun number(key: String, label: String, hint: String, default: Long) = FormField("conic.$key", label, "$label, $hint", Value.of(default), hint = hint, group = "Shape")
private val H = number("h", "h", "x of the centre", 1)
private val K = number("k", "k", "y of the centre", 2)
private val VH = number("h", "h", "x of the vertex", 1)
private val VK = number("k", "k", "y of the vertex", 2)
private val RADIUS = number("r", "r", "radius", 3)
private val HALF_A = number("a", "a", "beside x", 3)
private val HALF_B = number("b", "b", "beside y", 2)
private val FOCAL = number("p", "p", "vertex to focus", 1)

private val two = Real.of(2)
private fun square(x: Real) = R.mul(x, x)
private fun FormInput.length(f: FormField) = real(f).also { if (it.isZero) argError("${f.label} must not be 0") }
private fun upright(input: FormInput) = input.choice(OPENS) == 1

/** A to F of the equation, whichever way it was given. */
internal fun conicTerms(input: FormInput): List<Real> {
    val shape = input.choice(SHAPE)
    if (shape == ANY) return GENERAL.map { input.real(it) }
    val h = input.real(H)
    val k = input.real(K)
    /** p(x − h)² + q(y − k)² + d·x + e·y = n, multiplied out. */
    fun centred(p: Real, q: Real, n: Real, d: Real = Real.ZERO, e: Real = Real.ZERO) = listOf(
        p, Real.ZERO, q,
        R.sub(d, R.mul(two, R.mul(p, h))), R.sub(e, R.mul(two, R.mul(q, k))),
        R.sub(R.add(R.mul(p, square(h)), R.mul(q, square(k))), n),
    )
    if (shape == CIRCLE) return centred(Real.ONE, Real.ONE, square(input.length(RADIUS)))
    if (shape == PARABOLA) {
        val four = R.mul(Real.of(-4), input.length(FOCAL))
        return if (upright(input)) centred(Real.ONE, Real.ZERO, R.mul(four, k), e = four) else centred(Real.ZERO, Real.ONE, R.mul(four, h), d = four)
    }
    val a = square(input.length(HALF_A))
    val b = square(input.length(HALF_B))
    return when {
        shape == ELLIPSE -> centred(b, a, R.mul(a, b))
        upright(input) -> centred(R.neg(b), a, R.mul(a, b))
        else -> centred(b, R.neg(a), R.mul(a, b))
    }
}

internal fun conicOf(input: FormInput) = conicTerms(input).let { Conic.of(it[0], it[1], it[2], it[3], it[4], it[5]) }

/** (x − 1)², or x² when there is nothing to take off. */
private fun shifted(name: String, by: Real): List<Any> =
    if (by.isZero) listOf("$name²") else listOf("($name ${if (by.signum() < 0) "+" else "−"} ", Value.of(R.abs(by)), ")²")

/** The equation as it is usually written for the chosen shape. */
private fun equation(input: FormInput): List<Any> {
    val shape = input.choice(SHAPE)
    if (shape == ANY) return sumParts(conicTerms(input).zip(TERMS)) + " = 0"
    val x = shifted("x", input.real(H))
    val y = shifted("y", input.real(K))
    fun over(top: List<Any>, half: FormField) = square(input.length(half)).let { if (it == Real.ONE) top else top + " / " + Value.of(it) }
    return when (shape) {
        CIRCLE -> x + " + " + y + " = " + Value.of(square(input.length(RADIUS)))
        ELLIPSE -> over(x, HALF_A) + " + " + over(y, HALF_B) + " = 1"
        HYPERBOLA -> if (upright(input)) over(y, HALF_B) + " − " + over(x, HALF_A) + " = 1" else over(x, HALF_A) + " − " + over(y, HALF_B) + " = 1"
        else -> {
            val four = R.mul(Real.of(4), input.length(FOCAL))
            fun side(name: String, by: Real): List<Any> = when {
                by.isZero -> sumParts(listOf(four to name))
                else -> (if (four == Real.ONE) emptyList() else listOf(Value.of(four))) + "($name ${if (by.signum() < 0) "+" else "−"} " + Value.of(R.abs(by)) + ")"
            }
            if (upright(input)) x + " = " + side("y", input.real(K)) else y + " = " + side("x", input.real(H))
        }
    }
}

/** What the picture and the answer call a conic. */
internal val Conic.title
    get() = when (this) {
        is Conic.Circle -> "Circle"
        is Conic.Ellipse -> "Ellipse"
        is Conic.Hyperbola -> "Hyperbola"
        is Conic.Parabola -> "Parabola"
        is Conic.Point -> "A single point"
        is Conic.Lines -> if (lines.size == 1) "A straight line" else if (lines[0].slope == lines[1].slope) "Two parallel lines" else "Two lines that cross"
        Conic.Nothing -> "Nothing to draw"
    }

/** Writes points, lines and angles the way the settings want numbers. */
internal class ConicText(private val settings: Settings) {
    private val formatter = Formatter(settings)
    private fun text(x: Real) = spokenParts(listOf(Value.of(x)), formatter)
    fun point(p: Spot) = "(${text(p.x)}, ${text(p.y)})"
    fun line(l: Straight): String {
        val m = l.slope ?: return "x = ${text(l.at)}"
        // A slope such as 2/3 goes in brackets, so that x does not look like part of it.
        val size = text(R.abs(m)).let { if (it.all { c -> c.isDigit() || c == '.' }) it else "($it)" }
        val steep = if (m.isZero) "" else (if (m.signum() < 0) "−" else "") + (if (R.abs(m) == Real.ONE) "" else size) + "x"
        val up = text(R.abs(l.at))
        return "y = " + when {
            steep.isEmpty() -> (if (l.at.signum() < 0) "−" else "") + up
            l.at.isZero -> steep
            else -> "$steep ${if (l.at.signum() < 0) "−" else "+"} $up"
        }
    }

    /** How far a slanting [way] is turned from the x axis; null when it is not slanting. */
    fun tilt(way: Spot, caption: String): List<Line> {
        if (way.x.isZero || way.y.isZero) return emptyList()
        val (x, y) = way.plain
        val turn = if (x < 0) atan2(-y, -x) else atan2(y, x)
        return listOf(item("Tilt", Trig.fromRadians(turn, settings.angle), "$caption, in ${settings.angle.label.lowercase()}"))
    }
}

internal fun conicLines(conic: Conic, settings: Settings): List<Line> {
    val t = ConicText(settings)
    fun spots(centre: Spot, way: Spot, far: Real) = t.point(centre.plus(way, far)) + "\n" + t.point(centre.plus(way, R.neg(far)))
    return listOf(Line.Heading(conic.title)) + when (conic) {
        is Conic.Circle -> listOf(
            tiles(item("r", conic.radius, "radius")),
            Line.Text("Centre", t.point(conic.centre)),
            item("Area", R.mul(Real.PI, square(conic.radius))),
            item("Circumference", R.mul(Real.PI, R.mul(two, conic.radius))),
        )
        is Conic.Ellipse -> listOf(
            tiles(item("a", conic.a, "half the long axis"), item("b", conic.b, "half the short axis")),
            Line.Text("Centre", t.point(conic.centre)),
            Line.Text("Vertices", spots(conic.centre, conic.along, conic.a), "ends of the long axis"),
            Line.Text("Foci", spots(conic.centre, conic.along, conic.c)),
        ) + t.tilt(conic.along, "of the long axis") + listOf(
            item("Eccentricity", conic.eccentricity, "0 is a circle, 1 a parabola"),
            item("Area", R.mul(Real.PI, R.mul(conic.a, conic.b))),
        )
        is Conic.Hyperbola -> listOf(
            tiles(item("a", conic.a, "centre to vertex"), item("b", conic.b, "sets the asymptotes")),
            Line.Text("Centre", t.point(conic.centre)),
            Line.Text("Vertices", spots(conic.centre, conic.along, conic.a)),
            Line.Text("Foci", spots(conic.centre, conic.along, conic.c)),
            Line.Text("Asymptotes", conic.asymptotes.joinToString("\n", transform = t::line)),
        ) + t.tilt(conic.along, "of the axis through the foci") + item("Eccentricity", conic.eccentricity, "above 1 for a hyperbola")
        is Conic.Parabola -> listOf(
            tiles(item("p", conic.p, "vertex to focus")),
            Line.Text("Vertex", t.point(conic.vertex)),
            Line.Text("Focus", t.point(conic.focus)),
            Line.Text("Axis", t.line(conic.axis)),
            Line.Text("Directrix", t.line(conic.directrix), "as far away as the focus"),
        ) + t.tilt(conic.along, "of the axis")
        is Conic.Lines -> conic.lines.mapIndexed { i, l -> Line.Text(if (conic.lines.size == 1) "Line" else "Line ${i + 1}", t.line(l)) }
        is Conic.Point -> listOf(Line.Text("Point", t.point(conic.at), "the only x and y that fit"))
        Conic.Nothing -> listOf(Line.Text("Solutions", "none", "no real x and y fit"))
    }
}

private val tab = FormTab(
    title = "Conic",
    header = { input ->
        val formatter = remember(input.settings) { Formatter(input.settings) }
        val parts = runCatching { equation(input) }.getOrNull()
        val conic = runCatching { conicOf(input) }.getOrNull()
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (parts != null) FormProblem("Every x and y where", parts, formatter, fontSize = 24.sp)
            if (conic != null && conic != Conic.Nothing) ConicPicture(conic)
        }
    },
    choices = { listOfNotNull(SHAPE, OPENS.takeIf { _ -> it.choice(SHAPE) == HYPERBOLA || it.choice(SHAPE) == PARABOLA }) },
    fields = {
        when (it.choice(SHAPE)) {
            ANY -> GENERAL
            CIRCLE -> listOf(H, K, RADIUS)
            PARABOLA -> listOf(VH, VK, FOCAL)
            else -> listOf(H, K, HALF_A, HALF_B)
        }
    },
    action = null,
    live = true,
    compute = { input ->
        val formatter = Formatter(input.settings)
        val written = if (input.choice(SHAPE) == ANY) emptyList() else listOf(Line.Text("Multiplied out", spokenParts(sumParts(conicTerms(input).zip(TERMS)), formatter) + " = 0"))
        FormResult(conicLines(conicOf(input), input.settings) + written)
    },
)

/** Conic sections like the CG50's Conic Graphs mode, and any equation of the second degree besides. */
@Composable
fun ConicScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Conic graphs", tabs, onBack, decimal = false)
}
