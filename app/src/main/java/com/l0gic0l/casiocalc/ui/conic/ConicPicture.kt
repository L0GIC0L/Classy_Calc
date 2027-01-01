package com.l0gic0l.casiocalc.ui.conic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.geometry.Conic
import com.l0gic0l.casiocalc.math.geometry.Spot
import com.l0gic0l.casiocalc.math.geometry.Straight
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.ui.equation.lineEnds
import com.l0gic0l.casiocalc.ui.graph.GridColors
import com.l0gic0l.casiocalc.ui.graph.Viewport
import com.l0gic0l.casiocalc.ui.graph.drawGridAndAxes
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.ChartKey
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt

private typealias Dot = Pair<Double, Double>

private const val STEPS = 160

/** Everything in the picture of a conic, in plain numbers. */
internal class ConicDrawing(
    val middle: Dot,
    /** How far it reaches from the [middle], up and down and to the sides. */
    val tall: Double,
    val wide: Double = tall,
    val curves: List<List<Dot>> = emptyList(),
    val lines: List<Straight> = emptyList(),
    /** Lines that help to read it: asymptotes or the directrix. */
    val guides: List<Straight> = emptyList(),
    val guide: String = "",
    val foci: List<Dot> = emptyList(),
    val corners: List<Dot> = emptyList(),
    val centre: Dot? = null,
)

internal fun drawingOf(conic: Conic): ConicDrawing {
    fun at(from: Spot, way: Spot, u: Double, v: Double): Dot {
        val (x, y) = from.plain
        val (c, s) = way.plain
        return x + u * c - v * s to y + u * s + v * c
    }
    fun ring(centre: Spot, way: Spot, a: Double, b: Double) = (0..STEPS).map { i -> (2 * PI * i / STEPS).let { at(centre, way, a * cos(it), b * sin(it)) } }
    return when (conic) {
        is Conic.Circle -> {
            val r = conic.radius.toDouble()
            val level = Spot(Real.ONE, Real.ZERO)
            ConicDrawing(conic.centre.plain, r * 1.25, curves = listOf(ring(conic.centre, level, r, r)), centre = conic.centre.plain)
        }
        is Conic.Ellipse -> {
            val a = conic.a.toDouble()
            val b = conic.b.toDouble()
            val (c, s) = conic.along.plain
            ConicDrawing(
                conic.centre.plain, 1.25 * hypot(a * s, b * c), 1.15 * hypot(a * c, b * s), listOf(ring(conic.centre, conic.along, a, b)),
                foci = listOf(conic.c, R.neg(conic.c)).map { conic.centre.plus(conic.along, it).plain },
                corners = listOf(conic.a, R.neg(conic.a)).map { conic.centre.plus(conic.along, it).plain }, centre = conic.centre.plain,
            )
        }
        is Conic.Hyperbola -> {
            val a = conic.a.toDouble()
            val b = conic.b.toDouble()
            val reach = 1.8 * conic.c.toDouble()
            val far = asinh(6 * reach / b)
            ConicDrawing(
                conic.centre.plain, reach,
                curves = listOf(1, -1).map { side -> (0..STEPS).map { i -> (far * (2.0 * i / STEPS - 1)).let { at(conic.centre, conic.along, side * a * cosh(it), b * sinh(it)) } } },
                guides = conic.asymptotes, guide = "asymptotes",
                foci = listOf(conic.c, R.neg(conic.c)).map { conic.centre.plus(conic.along, it).plain },
                corners = listOf(conic.a, R.neg(conic.a)).map { conic.centre.plus(conic.along, it).plain }, centre = conic.centre.plain,
            )
        }
        is Conic.Parabola -> {
            val p = conic.p.toDouble()
            val far = sqrt(4 * p * 24 * p)
            ConicDrawing(
                at(conic.vertex, conic.along, 1.5 * p, 0.0), 4 * p,
                curves = listOf((0..STEPS).map { i -> (far * (2.0 * i / STEPS - 1)).let { at(conic.vertex, conic.along, it * it / (4 * p), it) } }),
                guides = listOf(conic.directrix), guide = "directrix", foci = listOf(conic.focus.plain), corners = listOf(conic.vertex.plain),
            )
        }
        is Conic.Point -> conic.at.plain.let { ConicDrawing(it, max(3.0, 1.3 * max(abs(it.first), abs(it.second))), corners = listOf(it)) }
        is Conic.Lines -> {
            fun near(l: Straight): Dot = l.at.toDouble().let { n -> l.slope?.toDouble()?.let { m -> -m * n / (1 + m * m) to n / (1 + m * m) } ?: (n to 0.0) }
            val (p, q) = conic.lines.let { near(it.first()) to near(it.last()) }
            val apart = hypot(p.first - q.first, p.second - q.second)
            val cross = if (conic.lines.size == 2) crossing(conic.lines[0], conic.lines[1]) else null
            ConicDrawing(
                cross ?: ((p.first + q.first) / 2 to (p.second + q.second) / 2), if (cross != null) max(3.0, 1.3 * max(abs(cross.first), abs(cross.second))) else if (apart > 0) 1.5 * apart else 4.0,
                lines = conic.lines, corners = listOfNotNull(cross),
            )
        }
        Conic.Nothing -> ConicDrawing(0.0 to 0.0, 5.0)
    }
}

private fun crossing(a: Straight, b: Straight): Dot? {
    val m = a.slope?.toDouble()
    val n = b.slope?.toDouble()
    val p = a.at.toDouble()
    val q = b.at.toDouble()
    return when {
        m == n -> null
        m == null -> p to n!! * p + q
        n == null -> q to m * q + p
        else -> ((q - p) / (m - n)).let { it to m * it + p }
    }
}

/** The curve to scale, with its foci, vertices and the lines that go with it. */
@Composable
internal fun ConicPicture(conic: Conic) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val drawn by rememberDrawIn(true)
    val d = remember(conic) { drawingOf(conic) }
    Surface(shape = corner(28.dp), color = scheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Canvas(Modifier.fillMaxWidth().height(250.dp).semantics { contentDescription = "${conic.title}, drawn to scale" }) {
                // The same scale both ways, so a circle is round.
                val ratio = size.width / size.height
                val half = max(d.tall, d.wide / ratio)
                val (x, y) = d.middle
                val vp = Viewport(x - half * ratio, x + half * ratio, y - half, y + half, size.width, size.height)
                fun px(p: Dot) = Offset(vp.sx(p.first), vp.sy(p.second))
                drawGridAndAxes(vp, 0.0, 0.0, grid = true, axes = true, labels = true, GridColors(scheme.outlineVariant.copy(alpha = 0.5f), scheme.outline, scheme.onSurfaceVariant), measurer)
                fun ends(l: Straight) = (l.slope?.let { listOf(it.toDouble(), -1.0, -l.at.toDouble()) } ?: listOf(1.0, 0.0, l.at.toDouble())).let { lineEnds(it, vp) }
                clipRect {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                    for (l in d.guides) ends(l).let { (p, q) -> drawLine(scheme.tertiary, px(p), px(q), 1.5.dp.toPx(), pathEffect = dash) }
                    for (l in d.lines) ends(l).let { (p, q) -> drawLine(scheme.primary, px(p), px(p) + (px(q) - px(p)) * drawn, 3.dp.toPx(), StrokeCap.Round) }
                    for (curve in d.curves) {
                        val path = Path()
                        curve.take((curve.size * drawn).toInt()).forEachIndexed { i, p -> px(p).let { if (i == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) } }
                        drawPath(path, scheme.primary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    val t = ((drawn - 0.7f) / 0.3f).coerceIn(0f, 1f)
                    fun dot(p: Dot, colour: Color, radius: Float) {
                        drawCircle(scheme.surfaceContainerLowest, (radius + 2.dp.toPx()) * t, px(p))
                        drawCircle(colour, radius * t, px(p))
                    }
                    d.centre?.let { dot(it, scheme.outline, 3.5.dp.toPx()) }
                    for (p in d.corners) dot(p, scheme.primary, 5.dp.toPx())
                    for (p in d.foci) dot(p, scheme.tertiary, 5.dp.toPx())
                }
            }
            val key = listOfNotNull(
                (if (conic is Conic.Parabola) "vertex" else "vertices").takeIf { d.corners.isNotEmpty() && d.foci.isNotEmpty() }?.to(scheme.primary),
                (if (d.foci.size == 1) "focus" else "foci").takeIf { d.foci.isNotEmpty() }?.let { if (d.guide.isEmpty()) it else "$it and ${d.guide}" }?.to(scheme.tertiary),
                "centre".takeIf { d.centre != null }?.to(scheme.outline),
            )
            if (key.isNotEmpty()) ChartKey(key)
        }
    }
}
