package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.ui.graph.GridColors
import com.l0gic0l.casiocalc.ui.graph.Viewport
import com.l0gic0l.casiocalc.ui.graph.drawGridAndAxes
import com.l0gic0l.casiocalc.ui.graph.numbersWidth
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** A line of a chart: [values] at even steps from its left edge to its right one. With [points] each value is a dot. */
internal class Curve(val name: String, val values: FloatArray, val colour: Color, val width: Dp = 3.dp, val points: Boolean = false)

/** [count] evenly spaced values of [f] from [from] to [to], with a gap where [f] has no answer. */
internal fun sampled(from: Double, to: Double, count: Int = 160, f: (Double) -> Double) = FloatArray(count) {
    try { f(from + (to - from) * it / (count - 1)).toFloat() } catch (_: CalcException) { Float.NaN }
}

/**
 * Curves over a grid. They draw themselves the first time, and when their values change they bend
 * from the old shape into the new one. [level] is a dashed line across, and [dot] a point that glides
 * to where it is put, both in the chart's own units. [area] shades what lies between the first curve and
 * the x axis from one x to another, and [marks] are points that pop up as the curve passes them.
 */
@Composable
internal fun ToolChart(
    curves: List<Curve>, xMin: Double, xMax: Double, yMin: Double, yMax: Double, description: String,
    modifier: Modifier = Modifier, height: Dp = 230.dp, level: Double? = null, dot: Pair<Double, Double>? = null, caption: String? = null,
    area: Pair<Double, Double>? = null, marks: List<Pair<Double, Double>> = emptyList(), xStep: Double = 0.0,
) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val drawn by rememberDrawIn(true)
    val scale = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val low by animateFloatAsState(yMin.toFloat(), scale, label = "low")
    val high by animateFloatAsState(yMax.toFloat(), scale, label = "high")
    val shapes = curves.map { morphing(it.values) }
    val x by animateFloatAsState((dot?.first ?: 0.0).toFloat(), scale, label = "x")
    val y by animateFloatAsState((dot?.second ?: 0.0).toFloat(), scale, label = "y")
    val back = scheme.surfaceContainerLowest
    // A chart that starts at its y axis has the numbers beside it, clear of the curves.
    val beside = xMin >= 0
    val gutter by animateFloatAsState(if (beside) with(LocalDensity.current) { numbersWidth(yMin, yMax, height.toPx(), measurer) } else 0f, scale, label = "gutter")
    Surface(shape = corner(28.dp), color = back, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Canvas(Modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
                inset(gutter.coerceAtLeast(0f), 0f, if (beside) 10.dp.toPx() else 0f, 0f) {
                    val vp = Viewport(xMin, xMax, low.toDouble(), high.toDouble(), size.width, size.height)
                    val colours = GridColors(scheme.outlineVariant.copy(alpha = 0.5f), scheme.outline, scheme.onSurfaceVariant)
                    drawGridAndAxes(vp, xStep, 0.0, grid = true, axes = true, labels = true, colours, measurer, numbersLeft = beside, gutter = gutter + 1)
                    if (level != null) {
                        val at = vp.sy(level)
                        drawLine(scheme.outline, Offset(0f, at), Offset(size.width, at), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))
                    }
                    clipRect(right = size.width * drawn) {
                        if (area != null && shapes.isNotEmpty()) drawArea(vp, shapes[0](), area.first, area.second, curves[0].colour)
                        for ((curve, shape) in curves.zip(shapes)) {
                            val values = shape()
                            val path = Path()
                            var down = false
                            var last = 0f
                            values.forEachIndexed { i, v ->
                                if (!v.isFinite()) { down = false; return@forEachIndexed }
                                val px = size.width * i / (values.size - 1)
                                val py = vp.sy(v.toDouble()).coerceIn(-size.height, 2 * size.height)
                                // From out of sight above to out of sight below is a pole, not a line.
                                val pole = !curve.points && (py < 0 && last > size.height || last < 0 && py > size.height)
                                if (down && !pole) path.lineTo(px, py) else path.moveTo(px, py)
                                down = true
                                last = py
                            }
                            // Between separate points the line only leads the eye.
                            val colour = if (curve.points) curve.colour.copy(alpha = 0.45f) else curve.colour
                            drawPath(path, colour, style = Stroke(curve.width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    for ((curve, shape) in curves.zip(shapes)) {
                        if (!curve.points) continue
                        val values = shape()
                        val steps = (values.size - 1).coerceAtLeast(1)
                        val r = (size.width / steps * 0.35f).coerceIn(2.dp.toPx(), 5.dp.toPx())
                        values.forEachIndexed { i, v ->
                            val at = Offset(size.width * i / steps, vp.sy(v.toDouble()))
                            if (v.isFinite() && at.y in -r..size.height + r) drawMark(at, r, arrived(i.toFloat() / steps, drawn), curve.colour, back)
                        }
                    }
                    for ((mx, my) in marks) {
                        val at = Offset(vp.sx(mx), vp.sy(my))
                        drawMark(at, 7.dp.toPx(), arrived(at.x / size.width, drawn), scheme.tertiary, back)
                    }
                    if (dot != null && drawn >= 1f) {
                        val at = Offset(vp.sx(x.toDouble()), vp.sy(y.toDouble()))
                        drawCircle(scheme.tertiary.copy(alpha = 0.25f), 14.dp.toPx(), at)
                        drawCircle(scheme.tertiary, 7.dp.toPx(), at)
                    }
                }
            }
            if (curves.size > 1 || caption != null) ChartKey(if (curves.size > 1) curves.map { it.name to it.colour } else emptyList(), caption)
        }
    }
}

/** What the colours of a chart stand for, and a remark. */
@Composable
internal fun ChartKey(entries: List<Pair<String, Color>>, caption: String? = null) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    FlowRow(Modifier.padding(start = 6.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        for ((name, colour) in entries) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = corner(4.dp), color = colour, modifier = Modifier.size(12.dp)) { Box(Modifier) }
                Text(name, style = MaterialTheme.typography.labelMedium, color = quiet)
            }
        }
        caption?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = quiet) }
    }
}

/** How far a point [across] the chart has come up, from 0 to 1, when the curves are [drawn] so far. */
private fun arrived(across: Float, drawn: Float) = ((drawn * 1.25f - across.coerceIn(0f, 1f)) / 0.25f).coerceIn(0f, 1f)

/** A dot that pops up as [t] goes from 0 to 1, in a ring of the colour [back] that keeps it apart from what it lies on. */
private fun DrawScope.drawMark(at: Offset, radius: Float, t: Float, colour: Color, back: Color) {
    if (t <= 0f) return
    val u = t - 1
    val size = 1 + 2.6f * u * u * u + 1.6f * u * u
    drawCircle(back, (radius + 2.dp.toPx()) * size, at)
    drawCircle(colour, radius * size, at)
}

/** Shades what lies between a curve and the x axis from [a] to [b], with a line at each end. */
private fun DrawScope.drawArea(vp: Viewport, values: FloatArray, a: Double, b: Double, colour: Color) {
    val last = values.size - 1
    if (last < 1) return
    fun index(x: Double) = ((x - vp.xmin) / (vp.xmax - vp.xmin) * last).toFloat().coerceIn(0f, last.toFloat())
    fun height(i: Float): Float {
        val k = i.toInt().coerceIn(0, last - 1)
        return values[k] + (values[k + 1] - values[k]) * (i - k)
    }
    val from = index(min(a, b))
    val to = index(max(a, b))
    val axis = vp.sy(0.0).coerceIn(0f, size.height)
    val path = Path()
    var end = Float.NaN
    fun close() {
        if (end.isNaN()) return
        path.lineTo(end, axis)
        path.close()
        end = Float.NaN
    }
    for (i in listOf(from) + (from.toInt() + 1..to.toInt()).map { it.toFloat() }.filter { it < to } + to) {
        val v = height(i)
        if (!v.isFinite()) {
            close()
            continue
        }
        val px = size.width * i / last
        if (end.isNaN()) path.moveTo(px, axis)
        path.lineTo(px, vp.sy(v.toDouble()).coerceIn(-size.height, 2 * size.height))
        end = px
    }
    close()
    drawPath(path, colour.copy(alpha = 0.24f))
    for (i in listOf(from, to)) {
        val v = height(i)
        if (v.isFinite()) drawLine(colour, Offset(size.width * i / last, axis), Offset(size.width * i / last, vp.sy(v.toDouble()).coerceIn(0f, size.height)), 1.5.dp.toPx())
    }
}

/** The values to draw now, on their way from the last ones to [target]. A change in their number is a cut. */
@Composable
internal fun morphing(target: FloatArray): () -> FloatArray {
    val progress = remember { Animatable(1f) }
    // A new array with the same values is no change, and must not stop a change on its way.
    val goal = remember { arrayOf(target) }
    if (!goal[0].contentEquals(target)) goal[0] = target
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val moving = decorativeMotion()
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    fun now(): FloatArray {
        val p = progress.value
        if (p == 1f || from.size != to.size) return to
        return FloatArray(to.size) { from[it] + (to[it] - from[it]) * p }
    }
    LaunchedEffect(goal[0]) {
        val next = goal[0]
        if (next === to) return@LaunchedEffect
        val start = now()
        if (moving) progress.snapTo(0f)
        from = start
        to = next
        if (moving) progress.animateTo(1f, spec)
    }
    return remember { ::now }
}

/** The heights a chart shows: from [low] to [high]. */
internal class Heights(val low: Double, val high: Double)

/**
 * Heights that show what matters about [curves]: their humps and dips, and the part from index
 * [whole].first to [whole].last in full, while a curve that runs off to infinity is cut off. The x axis is always
 * in sight. Null when there is nothing to draw.
 */
internal fun heightsOf(vararg curves: FloatArray, whole: IntRange = IntRange.EMPTY): Heights? {
    val seen = curves.flatMap { v -> v.filter { it.isFinite() } }
    if (seen.isEmpty()) return null
    var cap = 0f
    for (v in curves) {
        val sizes = v.filter { it.isFinite() }.map { abs(it) }.sorted()
        if (sizes.isEmpty()) continue
        cap = max(cap, 3 * sizes[sizes.size / 2])
        for (i in v.indices) {
            val y = v[i]
            if (!y.isFinite()) continue
            val before = v.getOrElse(i - 1) { y }
            val after = v.getOrElse(i + 1) { y }
            val turn = i in 1 until v.size - 1 && (y >= before && y >= after || y <= before && y <= after)
            // Beside a pole the values jump; on a real hump the next ones are nearly as high.
            val smooth = listOf(before, after).all { it.isFinite() && abs(y) <= 1.5f * abs(it) }
            if ((turn || i in whole) && smooth) cap = max(cap, abs(y) * 1.15f)
        }
    }
    val low = max(seen.min(), -cap).coerceAtMost(0f).toDouble()
    val high = min(seen.max(), cap).coerceAtLeast(0f).toDouble()
    val span = (high - low).takeIf { it > 0 } ?: 2.0
    return Heights(low - span * 0.09, high + span * 0.09)
}

/** The curve of a polynomial with [coefficients] from the highest power down, wide enough to show the points [at] on the x axis. */
internal class PolynomialView(val from: Double, val to: Double, val low: Double, val high: Double, val values: DoubleArray)

internal fun polynomialView(coefficients: List<Double>, at: List<Double>): PolynomialView {
    fun f(x: Double) = coefficients.fold(0.0) { acc, c -> acc * x + c }
    val n = coefficients.size - 1
    val from: Double
    val to: Double
    if (at.isEmpty()) {
        // Nothing to show on the axis: look at the middle of the curve, wide enough to see it bend.
        val centre = -coefficients[1] / (n * coefficients[0])
        val half = maxOf(1.0, 1.5 * abs(f(centre) / coefficients[0]).pow(1.0 / n))
        from = centre - half
        to = centre + half
    } else {
        val margin = if (at.max() > at.min()) (at.max() - at.min()) * 0.45 else maxOf(1.0, abs(at.min()) * 0.5)
        from = at.min() - margin
        to = at.max() + margin
    }
    val values = DoubleArray(161) { f(from + (to - from) * it / 160) }
    // Where it turns the curve is seen; beyond that it may run off the top or the bottom.
    val inner = (1..159).filter { (values[it] - values[it - 1]) * (values[it + 1] - values[it]) <= 0 }.maxOfOrNull { abs(values[it]) } ?: 0.0
    val cap = maxOf(inner * 1.3, values.map { abs(it) }.sorted()[96], 1e-300)
    return PolynomialView(from, to, minOf(maxOf(values.min(), -cap), -0.22 * cap), maxOf(minOf(values.max(), cap), 0.22 * cap), values)
}
