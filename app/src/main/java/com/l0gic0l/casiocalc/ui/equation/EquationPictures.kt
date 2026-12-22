package com.l0gic0l.casiocalc.ui.equation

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.ui.graph.GridColors
import com.l0gic0l.casiocalc.ui.graph.Viewport
import com.l0gic0l.casiocalc.ui.graph.drawGridAndAxes
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.stat.short
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.ChartKey
import com.l0gic0l.casiocalc.ui.tools.Curve
import com.l0gic0l.casiocalc.ui.tools.ToolChart
import com.l0gic0l.casiocalc.ui.tools.heightsOf
import com.l0gic0l.casiocalc.ui.tools.polynomialView
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/** Where a line a·x₁ + b·x₂ = c, given as three numbers, enters and leaves a [view]. */
internal fun lineEnds(row: List<Double>, view: Viewport): Pair<Pair<Double, Double>, Pair<Double, Double>> {
    val (a, b, c) = row
    // A flat line crosses the left and right edges, a steep one the top and the bottom.
    return if (abs(a) * (view.xmax - view.xmin) <= abs(b) * (view.ymax - view.ymin)) {
        (view.xmin to (c - a * view.xmin) / b) to (view.xmax to (c - a * view.xmax) / b)
    } else {
        ((c - b * view.ymin) / a to view.ymin) to ((c - b * view.ymax) / a to view.ymax)
    }
}

/** Two equations in two unknowns as two lines, and the point [at] which both hold. */
@Composable
internal fun LinesPicture(rows: List<List<Double>>, at: Pair<Double, Double>?) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val drawn by rememberDrawIn(true)
    val label = MaterialTheme.typography.labelLarge.copy(color = scheme.onSurface, fontWeight = FontWeight.Bold)
    val axis = MaterialTheme.typography.labelMedium.copy(color = scheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
    // Wide enough for the origin and the crossing, or for lines that never meet.
    val reach = if (at != null) max(abs(at.first), abs(at.second)) else rows.maxOf { (a, b, c) -> abs(c) / hypot(a, b) }
    val half = if (reach > 0) 1.5 * reach else 5.0
    val colours = listOf(scheme.primary, scheme.tertiary)
    val told = if (at != null) "Two lines that cross at (${short(at.first)}, ${short(at.second)})" else "Two lines that do not cross at one point"
    Surface(shape = corner(28.dp), color = scheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Canvas(Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = told }) {
                // The same scale both ways, so slopes look as steep as they are.
                val wide = half * size.width / size.height
                val vp = Viewport(-wide, wide, -half, half, size.width, size.height)
                drawGridAndAxes(vp, 0.0, 0.0, grid = true, axes = true, labels = true, GridColors(scheme.outlineVariant.copy(alpha = 0.5f), scheme.outline, scheme.onSurfaceVariant), measurer)
                val x1 = measurer.measure("x₁", axis)
                drawText(x1, topLeft = Offset(size.width - x1.size.width, vp.sy(0.0) - x1.size.height - 4.dp.toPx()))
                val x2 = measurer.measure("x₂", axis)
                drawText(x2, topLeft = Offset(vp.sx(0.0) - x2.size.width - 8.dp.toPx(), 0f))
                rows.forEachIndexed { i, row ->
                    val (p, q) = lineEnds(row, vp)
                    val from = Offset(vp.sx(p.first), vp.sy(p.second))
                    val to = Offset(vp.sx(q.first), vp.sy(q.second))
                    // The second sets off a little after the first, from the other side.
                    val t = (drawn * 1.4f - 0.4f * i).coerceIn(0f, 1f)
                    clipRect { if (i == 0) drawLine(colours[0], from, from + (to - from) * t, 3.dp.toPx(), StrokeCap.Round) else drawLine(colours[1], to, to + (from - to) * t, 3.dp.toPx(), StrokeCap.Round) }
                }
                if (at != null && drawn > 0.7f) {
                    val t = (drawn - 0.7f) / 0.3f
                    val dot = Offset(vp.sx(at.first), vp.sy(at.second))
                    drawCircle(scheme.surfaceContainerLowest, 9.dp.toPx() * t, dot)
                    drawCircle(scheme.onSurface, 7.dp.toPx() * t, dot)
                    val text = measurer.measure("(${short(at.first)}, ${short(at.second)})", label)
                    val left = (dot.x + 12.dp.toPx()).coerceAtMost(size.width - text.size.width)
                    val top = (dot.y - text.size.height - 10.dp.toPx()).coerceAtLeast(0f)
                    // On a patch of the card's colour, as a line may run behind it.
                    drawRoundRect(scheme.surfaceContainerLowest.copy(alpha = 0.85f * t), Offset(left - 4.dp.toPx(), top), Size(text.size.width + 8.dp.toPx(), text.size.height.toFloat()), CornerRadius(6.dp.toPx()))
                    drawText(text, topLeft = Offset(left, top), alpha = t)
                }
            }
            ChartKey(listOf("equation 1" to colours[0], "equation 2" to colours[1]))
        }
    }
}

/** The curve of the polynomial, which crosses the x axis at its real [roots]. */
@Composable
internal fun RootsPicture(coefficients: List<Double>, roots: List<Double>) {
    val scheme = MaterialTheme.colorScheme
    val view = remember(coefficients, roots) { polynomialView(coefficients, roots.distinct()) }
    ToolChart(
        listOf(Curve("y", FloatArray(view.values.size) { view.values[it].toFloat() }, scheme.primary)), view.from, view.to, view.low, view.high,
        if (roots.isEmpty()) "Curve of the polynomial, which does not meet the x axis" else "Curve of the polynomial with its real roots marked",
        marks = roots.distinct().map { it to 0.0 },
        caption = if (roots.isEmpty()) "The curve does not meet the x axis: no root is real." else null,
    )
}

/** Both sides of an equation as curves over the unknown, which meet where the equation holds. */
@Composable
internal fun SidesPicture(name: String, from: Double, to: Double, left: FloatArray, right: FloatArray, root: Double) {
    val scheme = MaterialTheme.colorScheme
    val heights = remember(left, right) { heightsOf(left, right, whole = 60..100) } ?: return
    val at = left[left.size / 2].takeIf { it.isFinite() } ?: right[right.size / 2]
    ToolChart(
        listOf(Curve("left side", left, scheme.primary), Curve("right side", right, scheme.tertiary)), from, to, heights.low, heights.high,
        "Curves of both sides of the equation, which meet at $name = ${short(root)}",
        marks = listOf(root to at.toDouble()),
        caption = "over $name",
    )
}
