package com.l0gic0l.casiocalc.ui.triangle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    header = { input -> TriangleSketch(runCatching { solve(input).first().sides.map { it.toDouble() } }.getOrNull()) },
    fields = { input -> SIDES + ANGLES.map { it.inGroup("Angles (${input.settings.angle.label})") } },
    note = { "Enter any three, at least one of them a side, and leave the rest empty. Long-press a value to empty it." },
    action = "Solve",
    compute = { input ->
        val solutions = solve(input)
        FormResult(
            solutions.flatMapIndexed { i, s ->
                listOfNotNull(if (solutions.size > 1) Line.Heading("Triangle ${i + 1}") else null) +
                    (0..2).map { k -> tiles(item("abc"[k].toString(), s.sides[k]), item("ABC"[k].toString(), s.angles[k])) } +
                    tiles(item("Area", s.area), item("Perimeter", s.perimeter))
            },
            message = if (solutions.size > 1) "Two triangles fit these values." else null,
        )
    },
)

/**
 * The triangle drawn to scale once it is solved, otherwise a typical one, with each side named
 * beside the angle it faces, so a, b, c and A, B, C are clear.
 */
@Composable
private fun TriangleSketch(sides: List<Double>?) {
    val (a, b, c) = sides ?: listOf(6.0, 5.0, 7.0)
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val vertexStyle = MaterialTheme.typography.titleMedium.copy(color = scheme.onSurface, fontWeight = FontWeight.SemiBold)
    val sideStyle = MaterialTheme.typography.titleMedium.copy(color = scheme.tertiary, fontStyle = FontStyle.Italic)
    val described = remember(sides) {
        if (sides == null) "Triangle ABC: side a is opposite angle A, b opposite B, c opposite C"
        else "Triangle drawn to scale"
    }
    Surface(shape = RoundedCornerShape(24.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (sides == null) "Each side faces the angle of the same letter" else "Your triangle, to scale",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.primary,
            )
            Canvas(Modifier.fillMaxWidth().height(160.dp).padding(top = 4.dp).semantics { contentDescription = described }) {
                // A at the origin, B along the base, C above; y is flipped for the screen.
                val cosA = ((b * b + c * c - a * a) / (2 * b * c)).coerceIn(-1.0, 1.0)
                val sinA = sqrt(1 - cosA * cosA)
                val points = listOf(0.0 to 0.0, c to 0.0, b * cosA to b * sinA)
                val minX = points.minOf { it.first }
                val maxX = points.maxOf { it.first }
                val maxY = points.maxOf { it.second }
                val pad = 30.dp.toPx()
                val scale = min((size.width - 2 * pad) / max(maxX - minX, 1e-9), (size.height - 2 * pad) / max(maxY, 1e-9)).toFloat()
                val left = (size.width - (maxX - minX).toFloat() * scale) / 2
                val bottom = (size.height + maxY.toFloat() * scale) / 2
                val (pA, pB, pC) = points.map { (x, y) -> Offset(left + (x - minX).toFloat() * scale, bottom - y.toFloat() * scale) }
                val path = Path().apply {
                    moveTo(pA.x, pA.y)
                    lineTo(pB.x, pB.y)
                    lineTo(pC.x, pC.y)
                    close()
                }
                drawPath(path, scheme.primaryContainer)
                drawPath(path, scheme.primary, style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round))
                listOf(pA, pB, pC).forEach { drawCircle(scheme.primary, radius = 3.5.dp.toPx(), center = it) }

                // Labels sit just outside the triangle, pushed away from its centre.
                val centre = (pA + pB + pC) / 3f
                fun label(text: String, at: Offset, style: androidx.compose.ui.text.TextStyle) {
                    val away = at - centre
                    val length = away.getDistance().takeIf { it > 0f } ?: 1f
                    val layout = measurer.measure(text, style)
                    val p = at + away / length * 16.dp.toPx() - Offset(layout.size.width / 2f, layout.size.height / 2f)
                    drawText(layout, topLeft = p)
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

/** Solves a triangle from three of its sides and angles, like the HP Prime's Triangle Solver. */
@Composable
fun TriangleScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Triangle", tabs, onBack, decimal = false)
}
