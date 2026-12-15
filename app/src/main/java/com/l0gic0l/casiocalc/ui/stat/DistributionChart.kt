package com.l0gic0l.casiocalc.ui.stat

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * What a distribution chart shows: the density (or, for a [discrete] distribution, the
 * probability of each whole number) over [from]..[to], with the area from [shadeFrom] to
 * [shadeTo] highlighted (an end may be infinite) or one [point] marked.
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
) {
    val shaded get() = shadeFrom != null && shadeTo != null

    fun highlights(x: Double) = when {
        point != null -> x == point
        shaded -> x >= shadeFrom!! && x <= shadeTo!!
        else -> false
    }
}

/** A short number for an axis label: 1.96, −0.6745, 12. */
private fun short(v: Double): String {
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

/** Curve samples (or bar heights) and the height of the plot's top. */
private class Samples(val xs: DoubleArray, val ys: DoubleArray, val yMax: Double)

private fun sample(p: DistributionPlot): Samples {
    val xs = if (p.discrete) {
        DoubleArray((p.to - p.from).toInt() + 1) { p.from + it }
    } else {
        val n = 200
        DoubleArray(n + 1) { p.from + (p.to - p.from) * it / n }
    }
    val ys = DoubleArray(xs.size) { i -> p.density(xs[i]).takeIf { it.isFinite() && it >= 0 } ?: 0.0 }
    val finite = ys.sorted()
    val top = finite.lastOrNull() ?: 0.0
    // A density that shoots up at an end (χ² with 1 df) would flatten the rest; cap the view instead.
    val p95 = finite.getOrElse((finite.size * 0.95).toInt().coerceAtMost(finite.lastIndex)) { top }
    val yMax = if (p.discrete) top else min(top, p95 * 1.6).takeIf { it > 0 } ?: top
    return Samples(xs, ys, if (yMax > 0) yMax else 1.0)
}

/**
 * The distribution drawn the way the CG50 does after a DIST calculation: the area worked out
 * shaded under the curve, or the bars it covers in the accent colour with the rest in grey.
 * Single series, so no legend; the bounds are labelled under the axis and the exact value is in
 * the Result card.
 */
@Composable
internal fun DistributionChart(plot: DistributionPlot) {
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

    Surface(shape = RoundedCornerShape(24.dp), color = card, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(plot.title, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
            Canvas(Modifier.fillMaxWidth().height(156.dp).padding(top = 8.dp).semantics { contentDescription = describe(plot) }) {
                // The canvas includes the band for the axis labels, so nothing is clipped.
                val labelBand = 24.dp.toPx()
                // Headroom above the highest point for the marker drawn on it.
                val top = 10.dp.toPx()
                val bottom = size.height - labelBand
                val height = bottom - top
                val width = size.width
                val line = 2.dp.toPx()
                fun y(v: Double) = (bottom - v / samples.yMax * height).toFloat().coerceAtLeast(top)

                // Where each label goes, most important first; one that would collide is left out.
                val labels = ArrayList<Pair<Float, String>>()

                if (plot.discrete) {
                    val count = samples.xs.size
                    val slot = width / count
                    val gap = 2.dp.toPx()
                    val barWidth = min(24.dp.toPx(), slot - gap).coerceAtLeast(1f)
                    fun centre(i: Int) = slot * (i + 0.5f)
                    drawLine(axis, Offset(0f, bottom), Offset(width, bottom), strokeWidth = 1.dp.toPx())
                    for (i in 0 until count) {
                        val h = bottom - y(samples.ys[i])
                        if (h <= 0f) continue
                        val r = min(4.dp.toPx(), min(barWidth / 2, h))
                        val left = centre(i) - barWidth / 2
                        val bar = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    Rect(left, bottom - h, left + barWidth, bottom),
                                    topLeft = CornerRadius(r), topRight = CornerRadius(r),
                                    bottomLeft = CornerRadius.Zero, bottomRight = CornerRadius.Zero,
                                ),
                            )
                        }
                        drawPath(bar, if (plot.highlights(samples.xs[i])) accent else context)
                    }
                    fun at(x: Double): Float? = if (x >= plot.from && x <= plot.to) centre((x - plot.from).toInt()) else null
                    plot.point?.let { p -> at(floor(p))?.let { labels += it to short(p) } }
                    plot.shadeFrom?.takeIf { it.isFinite() }?.let { a -> at(ceil(a))?.let { labels += it to short(ceil(a)) } }
                    plot.shadeTo?.takeIf { it.isFinite() }?.let { b -> at(floor(b))?.let { labels += it to short(floor(b)) } }
                    labels += centre(0) to short(plot.from)
                    labels += centre(count - 1) to short(plot.to)
                } else {
                    val xs = samples.xs
                    val ys = samples.ys
                    fun x(v: Double) = ((v - plot.from) / (plot.to - plot.from) * width).toFloat()
                    fun curve(a: Double, b: Double): Path = Path().apply {
                        moveTo(x(a), y(plot.density(a).takeIf { it.isFinite() } ?: 0.0))
                        for (i in xs.indices) if (xs[i] > a && xs[i] < b) lineTo(x(xs[i]), y(ys[i]))
                        lineTo(x(b), y(plot.density(b).takeIf { it.isFinite() } ?: 0.0))
                    }
                    clipRect(0f, 0f, width, bottom + line) {
                        val stroke = Stroke(width = line, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        drawLine(axis, Offset(0f, bottom), Offset(width, bottom), strokeWidth = 1.dp.toPx())
                        if (plot.shaded) {
                            val a = max(plot.shadeFrom!!, plot.from)
                            val b = min(plot.shadeTo!!, plot.to)
                            // The rest of the curve in grey, the part worked out over a light wash in the accent.
                            drawPath(curve(plot.from, plot.to), context, style = stroke)
                            if (a < b) {
                                val area = curve(a, b).apply {
                                    lineTo(x(b), bottom)
                                    lineTo(x(a), bottom)
                                    close()
                                }
                                drawPath(area, accent.copy(alpha = 0.14f))
                                drawPath(curve(a, b), accent, style = stroke)
                                for (edge in listOf(a, b)) {
                                    if (edge > plot.from && edge < plot.to) {
                                        drawLine(accent, Offset(x(edge), bottom), Offset(x(edge), y(plot.density(edge))), strokeWidth = 1.5.dp.toPx())
                                    }
                                }
                            }
                        } else {
                            drawPath(curve(plot.from, plot.to), accent, style = stroke)
                        }
                        plot.point?.takeIf { it >= plot.from && it <= plot.to }?.let { p ->
                            val px = x(p)
                            val py = y(plot.density(p))
                            // A reference line to the point, then the point with a ring in the card colour.
                            drawLine(
                                ink, Offset(px, bottom), Offset(px, py), strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                            )
                            drawCircle(card, radius = 6.dp.toPx(), center = Offset(px, py))
                            drawCircle(accent, radius = 4.dp.toPx(), center = Offset(px, py))
                        }
                    }
                    plot.point?.takeIf { it >= plot.from && it <= plot.to }?.let { labels += x(it) to short(it) }
                    plot.shadeFrom?.takeIf { it > plot.from && it < plot.to }?.let { labels += x(it) to short(it) }
                    plot.shadeTo?.takeIf { it > plot.from && it < plot.to }?.let { labels += x(it) to short(it) }
                }

                val placed = ArrayList<ClosedFloatingPointRange<Float>>()
                val pad = 6.dp.toPx()
                for ((cx, text) in labels) {
                    val layout: TextLayoutResult = measurer.measure(text, labelStyle)
                    val w = layout.size.width.toFloat()
                    val left = (cx - w / 2).coerceIn(0f, width - w)
                    val span = (left - pad)..(left + w + pad)
                    if (placed.any { it.start < span.endInclusive && span.start < it.endInclusive }) continue
                    placed += span
                    drawText(layout, topLeft = Offset(left, bottom + 4.dp.toPx()))
                }
            }
        }
    }
}
