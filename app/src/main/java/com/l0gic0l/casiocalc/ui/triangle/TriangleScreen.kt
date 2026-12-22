package com.l0gic0l.casiocalc.ui.triangle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.geometry.Triangle
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.form.tiles
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.morphing
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private val SIDES = "abc".map {
    FormField("tri.$it", "$it", "Side $it", default = null, optional = true, hint = "opposite angle ${it.uppercaseChar()}", group = "Sides")
}
private val ANGLES = "ABC".map {
    FormField("tri.$it", "$it", "Angle $it, opposite side ${it.lowercaseChar()}", default = null, optional = true, hint = "opposite side ${it.lowercaseChar()}")
}

private fun solve(input: FormInput) =
    Triangle.solve(SIDES.map { input.optReal(it) }, ANGLES.map { input.optReal(it) }, input.settings.angle)

private val tab = FormTab(
    title = "Triangle",
    header = { input ->
        val sides = runCatching { solve(input).first().sides.map { it.toDouble() } }.getOrNull()
        TriangleSketch(sides, if (sides == null) "Each side faces the angle of the same letter" else "Your triangle, to scale")
    },
    fields = { input -> SIDES + ANGLES.map { it.inGroup("Angles (${input.settings.angle.label})") } },
    note = { "Enter any three, at least one of them a side, and leave the rest empty. Long-press a value to empty it." },
    action = "Solve",
    compute = { input ->
        val solutions = solve(input)
        FormResult(
            solutions.flatMapIndexed { i, s ->
                val sides = s.sides.map { it.toDouble() }
                // The picture at the top shows the first triangle, so only a second one needs its own.
                (if (solutions.size > 1) listOf(Line.Heading("Triangle ${i + 1}")) else emptyList()) +
                    (if (i > 0) listOf(Line.Figure { TriangleSketch(sides, "The other one, to scale") }) else emptyList()) +
                    (0..2).map { k -> tiles(item("abc"[k].toString(), s.sides[k]), item("ABC"[k].toString(), s.angles[k])) } +
                    tiles(item("Area", s.area), item("Perimeter", s.perimeter))
            },
            message = if (solutions.size > 1) "Two triangles fit these values." else null,
        )
    },
)

/**
 * The triangle drawn to scale once it is solved, otherwise a typical one, with each side named
 * beside the angle it faces, so a, b, c and A, B, C are clear. Its corners glide to where a new
 * triangle has them.
 */
@Composable
private fun TriangleSketch(sides: List<Double>?, title: String) {
    val (a, b, c) = sides ?: listOf(6.0, 5.0, 7.0)
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val vertexStyle = MaterialTheme.typography.titleMedium.copy(color = scheme.onSurface, fontWeight = FontWeight.Bold)
    val sideStyle = MaterialTheme.typography.titleMedium.copy(color = scheme.tertiary, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold)
    val described = if (sides == null) "Triangle ABC: side a is opposite angle A, b opposite B, c opposite C" else "Triangle drawn to scale"
    // A at the origin, B along the base, C above, with the longest side as the unit.
    val cosA = ((b * b + c * c - a * a) / (2 * b * c)).coerceIn(-1.0, 1.0)
    val longest = maxOf(a, b, c)
    val corners = morphing(floatArrayOf((c / longest).toFloat(), (b * cosA / longest).toFloat(), (b * sqrt(1 - cosA * cosA) / longest).toFloat()))
    val drawn by rememberDrawIn(true)
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
            Canvas(Modifier.fillMaxWidth().height(180.dp).padding(top = 4.dp).semantics { contentDescription = described }) {
                val (bx, cx, cy) = corners()
                val minX = min(0f, cx)
                val wide = max(bx, cx) - minX
                val pad = 30.dp.toPx()
                val scale = min((size.width - 2 * pad) / max(wide, 1e-6f), (size.height - 2 * pad) / max(cy, 1e-6f))
                val left = (size.width - wide * scale) / 2
                val bottom = (size.height + cy * scale) / 2
                fun at(x: Float, y: Float) = Offset(left + (x - minX) * scale, bottom - y * scale)
                val pA = at(0f, 0f)
                val pB = at(bx, 0f)
                val pC = at(cx, cy)
                val path = Path().apply {
                    moveTo(pA.x, pA.y)
                    lineTo(pB.x, pB.y)
                    lineTo(pC.x, pC.y)
                    close()
                }
                drawPath(path, scheme.primaryContainer, alpha = drawn)
                clipPath(path) { for ((v, p, q) in listOf(Triple(pA, pB, pC), Triple(pB, pC, pA), Triple(pC, pA, pB))) drawAngle(v, p, q, scheme.tertiary, drawn) }
                // The outline is drawn as with a pen, once round.
                val outline = PathMeasure().apply { setPath(path, false) }
                val line = Path().also { outline.getSegment(0f, outline.length * drawn, it, true) }
                drawPath(if (drawn >= 1f) path else line, scheme.primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                // Labels sit just outside the triangle, pushed away from its centre.
                val centre = (pA + pB + pC) / 3f
                fun label(text: String, at: Offset, style: TextStyle) {
                    val away = at - centre
                    val length = away.getDistance().takeIf { it > 0f } ?: 1f
                    val layout = measurer.measure(text, style)
                    drawText(layout, topLeft = at + away / length * 17.dp.toPx() - Offset(layout.size.width / 2f, layout.size.height / 2f), alpha = drawn)
                }
                label("A", pA, vertexStyle)
                label("B", pB, vertexStyle)
                label("C", pC, vertexStyle)
                label("a", (pB + pC) / 2f, sideStyle)
                label("b", (pA + pC) / 2f, sideStyle)
                label("c", (pA + pB) / 2f, sideStyle)
            }
        }
    }
}

/** Marks the angle at [v] between the sides to [p] and [q]: an arc, or a square corner for a right angle. */
private fun DrawScope.drawAngle(v: Offset, p: Offset, q: Offset, colour: Color, alpha: Float) {
    val toP = p - v
    val toQ = q - v
    if (toP.getDistance() < 1f || toQ.getDistance() < 1f) return
    val u = toP / toP.getDistance()
    val w = toQ / toQ.getDistance()
    val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (abs(u.x * w.x + u.y * w.y) < 2e-3f) {
        val s = 13.dp.toPx()
        drawPath(
            Path().apply {
                val a = v + u * s
                val b = a + w * s
                val c = v + w * s
                moveTo(a.x, a.y)
                lineTo(b.x, b.y)
                lineTo(c.x, c.y)
            },
            colour, alpha, stroke,
        )
        return
    }
    val r = 20.dp.toPx()
    val start = Math.toDegrees(atan2(u.y, u.x).toDouble()).toFloat()
    var sweep = Math.toDegrees(atan2(w.y, w.x).toDouble()).toFloat() - start
    if (sweep > 180) sweep -= 360
    if (sweep < -180) sweep += 360
    drawArc(colour.copy(alpha = 0.25f * alpha), start, sweep, true, v - Offset(r, r), Size(2 * r, 2 * r))
    drawArc(colour, start, sweep, false, v - Offset(r, r), Size(2 * r, 2 * r), alpha, stroke)
}

/** Solves a triangle from three of its sides and angles, like the HP Prime's Triangle Solver. */
@Composable
fun TriangleScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Triangle", tabs, onBack, decimal = false)
}
