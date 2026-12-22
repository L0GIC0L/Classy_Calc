package com.l0gic0l.casiocalc.ui.stat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.morphing
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * What a distribution chart shows: the density (or, for a [discrete] distribution, the
 * probability of each whole number) over [from]..[to], with the area from [shadeFrom] to
 * [shadeTo] highlighted (an end may be infinite), or both tails [outside] them, or one [point] marked.
 */
internal class DistributionPlot(
    val title: String,
    val discrete: Boolean,
    val from: Double,
    val to: Double,
    val density: (Double) -> Double,
    val shadeFrom: Double? = null,
    val shadeTo: Double? = null,
    val point: Double? = null,
    val outside: Boolean = false,
) {
    val shaded get() = shadeFrom != null && shadeTo != null

    fun highlights(x: Double) = when {
        point != null -> x == point
        shaded -> x >= shadeFrom!! && x <= shadeTo!!
        else -> false
    }

    /** How far [x] is along the axis, from 0 at the left end to 1 at the right one. */
    fun along(x: Double): Float = ((x - from) / (to - from)).coerceIn(0.0, 1.0).toFloat()
}

/** A short number for an axis label: 1.96, −0.6745, 12. */
internal fun short(v: Double): String {
    val s = if (v == Math.rint(v) && abs(v) < 1e6) v.toLong().toString()
    else "%.4g".format(Locale.US, v).let { if ('e' in it) it else it.trimEnd('0').trimEnd('.') }
    return s.replace('-', '−')
}

private fun describe(p: DistributionPlot): String {
    val what = if (p.discrete) "bars" else "curve"
    return when {
        p.point != null -> "${p.title}: $what with x = ${short(p.point)} marked"
        p.shaded -> {
            val a = p.shadeFrom!!
            val b = p.shadeTo!!
            val range = when {
                p.outside -> "below ${short(a)} and above ${short(b)}"
                a.isInfinite() && b.isInfinite() -> "all of it"
                a.isInfinite() -> "up to ${short(b)}"
                b.isInfinite() -> "from ${short(a)} up"
                else -> "from ${short(a)} to ${short(b)}"
            }
            "${p.title}: $what with the area $range highlighted"
        }
        else -> "${p.title}: $what"
    }
}

/**
 * The plot as fractions of the chart: [heights] of the curve at even steps, or of the bars, and
 * [marks]: for bars how highlighted each is, for a curve where the shading starts and ends and where
 * the marked point stands.
 */
private class Samples(val heights: FloatArray, val marks: FloatArray)

private const val STEPS = 200

private fun sample(p: DistributionPlot): Samples {
    val count = if (p.discrete) (p.to - p.from).toInt() + 1 else STEPS + 1
    fun x(i: Int) = if (p.discrete) p.from + i else p.from + (p.to - p.from) * i / STEPS
    val ys = DoubleArray(count) { i -> p.density(x(i)).takeIf { it.isFinite() && it >= 0 } ?: 0.0 }
    val sorted = ys.sorted()
    val top = sorted.last()
    // A density that shoots up at an end (χ² with 1 df) would flatten the rest; cap the view instead.
    val p95 = sorted[(count * 0.95).toInt().coerceAtMost(count - 1)]
    val yMax = (if (p.discrete) top else min(top, p95 * 1.6).takeIf { it > 0 } ?: top).takeIf { it > 0 } ?: 1.0
    val heights = FloatArray(count) { (ys[it] / yMax).coerceAtMost(1.0).toFloat() }
    if (p.discrete) return Samples(heights, FloatArray(count) { if (p.highlights(x(it))) 1f else 0f })
    // Where nothing is shaded the shading waits at the point, and the point in the middle of the shading.
    val at = p.point?.let(p::along)
    val a = p.shadeFrom?.let(p::along) ?: at ?: 0.5f
    val b = (p.shadeTo?.let(p::along) ?: at ?: 0.5f).coerceAtLeast(a)
    return Samples(heights, floatArrayOf(a, b, at ?: ((a + b) / 2)))
}

/** The height of a curve of [heights] at [x], both fractions. */
private fun height(heights: FloatArray, x: Float): Float {
    val at = x.coerceIn(0f, 1f) * (heights.size - 1)
    val i = at.toInt().coerceAtMost(heights.size - 2)
    return heights[i] + (heights[i + 1] - heights[i]) * (at - i)
}

/** Rises from 0 to 1 and a little over, for bars that spring up. */
private fun springUp(t: Float): Float {
    val u = t - 1
    return 1 + 2.2f * u * u * u + 1.2f * u * u
}

/**
 * The distribution drawn the way the CG50 does after a DIST calculation: the area worked out
 * shaded under the curve, or the bars it covers in the accent colour with the rest in grey.
 * Single series, so no legend; the bounds are labelled under the axis and the exact value is in
 * the answer. The curve draws itself, bars spring up one after another, and a change of the inputs
 * bends one shape into the next.
 */
@Composable
internal fun DistributionChart(plot: DistributionPlot, caption: String? = null) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    // Half way between outline and outlineVariant: clearly apart from the accent for every kind of
    // colour vision in both themes (checked with the dataviz palette validator), yet recessive.
    val context = lerp(scheme.outline, scheme.outlineVariant, 0.5f)
    val axis = scheme.outlineVariant
    val ink = scheme.onSurfaceVariant
    val card = scheme.surfaceContainer
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = ink)
    val samples = remember(plot) { sample(plot) }
    val heights = morphing(samples.heights)
    val marks = morphing(samples.marks)
    // Another number of bars, or a curve after bars, starts afresh.
    val drawn by rememberDrawIn(true, replay = if (plot.discrete) samples.heights.size else 0)
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val shade by animateFloatAsState(if (plot.shaded) 1f else 0f, fade, label = "shade")
    val dot by animateFloatAsState(if (plot.point != null && plot.point >= plot.from && plot.point <= plot.to) 1f else 0f, fade, label = "dot")

    Surface(shape = corner(32.dp), color = card, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(plot.title, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
            Canvas(Modifier.fillMaxWidth().height(168.dp).padding(top = 8.dp).semantics { contentDescription = describe(plot) }) {
                // The canvas includes the band for the axis labels, so nothing is clipped.
                val labelBand = 24.dp.toPx()
                // Headroom above the highest point for the marker drawn on it.
                val top = 10.dp.toPx()
                val bottom = size.height - labelBand
                val width = size.width
                val line = 2.5.dp.toPx()
                val h = heights()
                val m = marks()
                fun y(fraction: Float) = bottom - fraction * (bottom - top)

                // Where each label goes, most important first; one that would collide is left out.
                val labels = ArrayList<Pair<Float, String>>()

                drawLine(axis, Offset(0f, bottom), Offset(width, bottom), strokeWidth = 1.dp.toPx())
                if (plot.discrete) {
                    val count = h.size
                    val slot = width / count
                    val gap = 2.dp.toPx()
                    val barWidth = min(28.dp.toPx(), slot - gap).coerceAtLeast(1f)
                    fun centre(i: Int) = slot * (i + 0.5f)
                    for (i in 0 until count) {
                        // Each bar starts a moment after the one before it.
                        val t = (drawn * 1.7f - 0.7f * i / count).coerceIn(0f, 1f)
                        val tall = bottom - y(h[i] * springUp(t))
                        if (tall <= 0f || t == 0f) continue
                        val r = CornerRadius(min(5.dp.toPx(), min(barWidth / 2, tall)))
                        val left = centre(i) - barWidth / 2
                        val bar = Path().apply {
                            addRoundRect(RoundRect(Rect(left, bottom - tall, left + barWidth, bottom), topLeft = r, topRight = r, bottomLeft = CornerRadius.Zero, bottomRight = CornerRadius.Zero))
                        }
                        drawPath(bar, lerp(context, accent, m.getOrElse(i) { 0f }.coerceIn(0f, 1f)))
                    }
                    fun at(x: Double): Float? = if (x >= plot.from && x <= plot.to) centre((x - plot.from).toInt()) else null
                    plot.point?.let { p -> at(floor(p))?.let { labels += it to short(p) } }
                    plot.shadeFrom?.takeIf { it.isFinite() }?.let { a -> at(ceil(a))?.let { labels += it to short(ceil(a)) } }
                    plot.shadeTo?.takeIf { it.isFinite() }?.let { b -> at(floor(b))?.let { labels += it to short(floor(b)) } }
                    labels += centre(0) to short(plot.from)
                    labels += centre(count - 1) to short(plot.to)
                } else {
                    fun curve(a: Float, b: Float): Path = Path().apply {
                        moveTo(a * width, y(height(h, a)))
                        for (i in h.indices) (i / (h.size - 1f)).let { x -> if (x > a && x < b) lineTo(x * width, y(h[i])) }
                        lineTo(b * width, y(height(h, b)))
                    }
                    fun area(a: Float, b: Float): Path = curve(a, b).apply {
                        lineTo(b * width, bottom)
                        lineTo(a * width, bottom)
                        close()
                    }
                    // Marks from bars have another meaning, so they wait until the curve's own are there.
                    val (a, b, p) = if (m.size == 3) m else samples.marks
                    clipRect(0f, 0f, width * drawn, bottom + line) {
                        val stroke = Stroke(width = line, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val whole = curve(0f, 1f)
                        // The whole curve is the accent's until part of it is; then the rest goes grey.
                        drawPath(whole, lerp(accent, context, shade), style = stroke)
                        if (shade > 0f && b > a) {
                            for ((from, to) in if (plot.outside) listOf(0f to a, b to 1f) else listOf(a to b)) {
                                drawPath(area(from, to), Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f * shade), accent.copy(alpha = 0.12f * shade)), top, bottom))
                                drawPath(curve(from, to), accent.copy(alpha = shade), style = stroke)
                                for (edge in listOf(from, to)) {
                                    if (edge > 0f && edge < 1f) drawLine(accent.copy(alpha = shade), Offset(edge * width, bottom), Offset(edge * width, y(height(h, edge))), strokeWidth = 1.5.dp.toPx())
                                }
                            }
                        }
                        if (dot > 0f) {
                            val at = Offset(p * width, y(height(h, p)))
                            // A reference line to the point, then the point with a ring in the card colour.
                            drawLine(
                                ink.copy(alpha = dot), Offset(at.x, bottom), at, strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                            )
                            drawCircle(card, radius = 8.dp.toPx() * dot, center = at)
                            drawCircle(accent, radius = 5.5.dp.toPx() * dot, center = at)
                        }
                    }
                    if (dot > 0f) plot.point?.let { labels += p * width to short(it) }
                    plot.shadeFrom?.takeIf { it > plot.from && it < plot.to }?.let { labels += a * width to short(it) }
                    plot.shadeTo?.takeIf { it > plot.from && it < plot.to }?.let { labels += b * width to short(it) }
                }

                val placed = ArrayList<ClosedFloatingPointRange<Float>>()
                val pad = 6.dp.toPx()
                for ((cx, text) in labels) {
                    val layout: TextLayoutResult = measurer.measure(text, labelStyle)
                    val w = layout.size.width.toFloat()
                    val left = (cx - w / 2).coerceIn(0f, max(0f, width - w))
                    val span = (left - pad)..(left + w + pad)
                    if (placed.any { it.start < span.endInclusive && span.start < it.endInclusive }) continue
                    placed += span
                    drawText(layout, topLeft = Offset(left, bottom + 4.dp.toPx()))
                }
            }
            caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

/** A confidence interval: a bar that opens from the estimate in the middle to its two ends. */
@Composable
internal fun IntervalChart(low: Double, high: Double, title: String) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelLarge.copy(color = scheme.onSurfaceVariant)
    val open = remember { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val moving = decorativeMotion()
    LaunchedEffect(Unit) { if (moving) open.animateTo(1f, spec) else open.snapTo(1f) }
    val middle = (low + high) / 2
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
            Canvas(Modifier.fillMaxWidth().height(72.dp).semantics { contentDescription = "Interval from ${short(low)} to ${short(high)} around ${short(middle)}" }) {
                val y = 26.dp.toPx()
                val centre = size.width / 2
                val half = size.width * 0.34f * open.value
                drawLine(scheme.outlineVariant, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round)
                drawLine(scheme.primary, Offset(centre - half, y), Offset(centre + half, y), 12.dp.toPx(), StrokeCap.Round)
                drawCircle(scheme.surfaceContainer, 11.dp.toPx(), Offset(centre, y))
                drawCircle(scheme.tertiary, 8.dp.toPx(), Offset(centre, y))
                for ((x, v) in listOf(centre - half to low, centre to middle, centre + half to high)) {
                    val text = measurer.measure(short(v), label)
                    drawText(text, topLeft = Offset((x - text.size.width / 2).coerceIn(0f, max(0f, size.width - text.size.width)), y + 16.dp.toPx()), alpha = open.value.coerceIn(0f, 1f))
                }
            }
        }
    }
}
