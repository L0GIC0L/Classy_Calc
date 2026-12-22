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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.ui.graph.GridColors
import com.l0gic0l.casiocalc.ui.graph.Viewport
import com.l0gic0l.casiocalc.ui.graph.drawGridAndAxes
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.theme.corner

/** A line of a chart: [values] at even steps from its left edge to its right one. */
internal class Curve(val name: String, val values: FloatArray, val colour: Color, val width: Dp = 3.dp)

/** [count] evenly spaced values of [f] from [from] to [to]. */
internal fun sampled(from: Double, to: Double, count: Int = 160, f: (Double) -> Double) =
    FloatArray(count) { f(from + (to - from) * it / (count - 1)).toFloat() }

/**
 * Curves over a grid. They draw themselves the first time, and when their values change they bend
 * from the old shape into the new one. [level] is a dashed line across, and [dot] a point that glides
 * to where it is put, both in the chart's own units.
 */
@Composable
internal fun ToolChart(
    curves: List<Curve>, xMin: Double, xMax: Double, yMin: Double, yMax: Double, description: String,
    modifier: Modifier = Modifier, height: Dp = 230.dp, level: Double? = null, dot: Pair<Double, Double>? = null, caption: String? = null,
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
    Surface(shape = corner(28.dp), color = scheme.surfaceContainerLowest, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Canvas(Modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
                val vp = Viewport(xMin, xMax, low.toDouble(), high.toDouble(), size.width, size.height)
                drawGridAndAxes(vp, 0.0, 0.0, grid = true, axes = true, labels = true, GridColors(scheme.outlineVariant.copy(alpha = 0.5f), scheme.outline, scheme.onSurfaceVariant), measurer)
                if (level != null) {
                    val at = vp.sy(level)
                    drawLine(scheme.outline, Offset(0f, at), Offset(size.width, at), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))
                }
                clipRect(right = size.width * drawn) {
                    for ((curve, shape) in curves.zip(shapes)) {
                        val values = shape()
                        val path = Path()
                        var down = false
                        values.forEachIndexed { i, v ->
                            if (!v.isFinite()) { down = false; return@forEachIndexed }
                            val px = size.width * i / (values.size - 1)
                            val py = vp.sy(v.toDouble()).coerceIn(-size.height, 2 * size.height)
                            if (down) path.lineTo(px, py) else path.moveTo(px, py)
                            down = true
                        }
                        drawPath(path, curve.colour, style = Stroke(curve.width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                if (dot != null && drawn >= 1f) {
                    val at = Offset(vp.sx(x.toDouble()), vp.sy(y.toDouble()))
                    drawCircle(scheme.tertiary.copy(alpha = 0.25f), 14.dp.toPx(), at)
                    drawCircle(scheme.tertiary, 7.dp.toPx(), at)
                }
            }
            if (curves.size > 1 || caption != null) {
                FlowRow(Modifier.padding(start = 6.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (curves.size > 1) for (c in curves) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(shape = corner(4.dp), color = c.colour, modifier = Modifier.size(12.dp)) { Box(Modifier) }
                            Text(c.name, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                    caption?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant) }
                }
            }
        }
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
    return ::now
}
