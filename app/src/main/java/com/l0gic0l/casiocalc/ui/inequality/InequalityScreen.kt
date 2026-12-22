package com.l0gic0l.casiocalc.ui.inequality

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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Inequality
import com.l0gic0l.casiocalc.math.numeric.Inequality.Piece
import com.l0gic0l.casiocalc.math.numeric.Inequality.Relation
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormProblem
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.graph.Viewport
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.stat.short
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

private val DEGREE = FormChoice("ineq.degree", "Degree", listOf("2", "3", "4"))
private val RELATION = FormChoice("ineq.rel", "Relation", Relation.entries.map { "${it.symbol} 0" })

// x² − x − 2 > 0 to start with.
private val COEFFICIENTS = listOf(1L, -1L, -2L, 0L, 0L).mapIndexed { i, d ->
    val name = "${'a' + i}"
    FormField("ineq.$name", name, "Coefficient $name", Value.of(d))
}

private val powers = listOf("", "x", "x²", "x³", "x⁴")

private fun degree(input: FormInput) = input.choice(DEGREE) + 2

/** The coefficients in use, each with what it multiplies. */
private fun coefficientFields(input: FormInput): List<FormField> {
    val d = degree(input)
    return COEFFICIENTS.take(d + 1).mapIndexed { i, f ->
        val power = d - i
        FormField(f.key, f.label, f.description, f.default, hint = if (power == 0) "constant term" else "coefficient of ${powers[power]}", group = "Coefficients")
    }
}

/** aₙxⁿ + … + a₀ written out with the actual coefficients, such as x² − x − 2 > 0. */
private fun inequalityParts(coefficients: List<Real>, relation: Relation): List<Any> {
    val d = coefficients.size - 1
    val parts = ArrayList<Any>()
    coefficients.forEachIndexed { i, c ->
        if (c.isZero) return@forEachIndexed
        val power = d - i
        val negative = c.signum() < 0
        val size = if (negative) R.neg(c) else c
        if (parts.isEmpty()) {
            if (negative) parts += "−"
        } else {
            parts += if (negative) " − " else " + "
        }
        if (power == 0 || size != Real.ONE) parts += Value.of(size)
        if (power > 0) parts += powers[power]
    }
    if (parts.isEmpty()) parts += "0"
    parts += " ${relation.symbol} 0"
    return parts
}

private val tab = FormTab(
    title = "Inequality",
    header = { input ->
        val coefficients = runCatching { COEFFICIENTS.take(degree(input) + 1).map { input.real(it) } }.getOrNull()
        if (coefficients != null) {
            val formatter = remember(input.settings) { Formatter(input.settings) }
            FormProblem("Find all x where", inequalityParts(coefficients, Relation.entries[input.choice(RELATION)]), formatter)
        }
    },
    choices = { listOf(DEGREE, RELATION) },
    fields = ::coefficientFields,
    action = "Solve",
    compute = { input ->
        val relation = Relation.entries[input.choice(RELATION)]
        val coefficients = COEFFICIENTS.take(degree(input) + 1).map { input.real(it) }
        val pieces = Inequality.solve(coefficients, relation)
        val plain = coefficients.map { it.toDouble() }
        FormResult(
            pieces.map { p ->
                when (p) {
                    Piece.All -> Line.Parts(listOf("All real numbers"))
                    Piece.None -> Line.Parts(listOf("No solution"))
                    is Piece.Point -> Line.Parts(listOf("x = ", Value.of(p.x)))
                    is Piece.Range -> Line.Parts(
                        buildList {
                            p.lo?.let {
                                add(Value.of(it)); add(if (p.loClosed) " ≤ " else " < ")
                            }
                            add("x")
                            p.hi?.let {
                                add(if (p.hiClosed) " ≤ " else " < "); add(Value.of(it))
                            }
                        },
                    )
                }
            } + Line.Figure { InequalityChart(plain, relation, pieces) },
            message = if (pieces.size > 1) "x can be in any of these" else null,
        )
    },
)

/** One end of a part of the answer, on the x axis: a filled dot where the end belongs to it, a ring where it does not. */
private class End(val x: Double, val closed: Boolean)

/**
 * The curve of the polynomial with the part that satisfies the inequality picked out, and the answer
 * marked along the x axis.
 */
@Composable
private fun InequalityChart(coefficients: List<Double>, relation: Relation, pieces: List<Piece>) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelLarge.copy(color = scheme.onSurface, fontWeight = FontWeight.Bold)
    val drawn by rememberDrawIn(true)
    val chart = remember(coefficients, pieces) { layOut(coefficients, pieces) }
    fun holds(y: Double) = when (relation) {
        Relation.GT, Relation.GE -> y > 0
        Relation.LT, Relation.LE -> y < 0
    }
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("Where the curve is ${if (relation == Relation.GT || relation == Relation.GE) "above" else "below"} the axis", style = MaterialTheme.typography.titleMedium, color = scheme.primary)
            Canvas(Modifier.fillMaxWidth().height(190.dp).padding(top = 8.dp).semantics { contentDescription = "Curve of the polynomial with the answer marked on the x axis" }) {
                val vp = Viewport(chart.from, chart.to, chart.low, chart.high, size.width, size.height)
                val axis = vp.sy(0.0)
                drawLine(scheme.outline, Offset(0f, axis), Offset(size.width, axis), 1.5.dp.toPx())
                val grey = lerp(scheme.outline, scheme.outlineVariant, 0.5f)
                clipRect(right = size.width * (drawn * 1.6f).coerceAtMost(1f)) {
                    // The curve in runs that do and do not satisfy the inequality.
                    val n = chart.ys.size - 1
                    var i = 0
                    while (i < n) {
                        val on = holds((chart.ys[i] + chart.ys[i + 1]) / 2)
                        val start = i
                        while (i < n && holds((chart.ys[i] + chart.ys[i + 1]) / 2) == on) i++
                        val path = Path()
                        for (k in start..i) {
                            val x = size.width * k / n
                            val y = vp.sy(chart.ys[k]).coerceIn(-size.height, 2 * size.height)
                            if (k == start) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        if (on) {
                            val area = Path().apply {
                                addPath(path)
                                lineTo(size.width * i / n, axis)
                                lineTo(size.width * start / n, axis)
                                close()
                            }
                            drawPath(area, scheme.primary.copy(alpha = 0.18f))
                        }
                        drawPath(path, if (on) scheme.primary else grey, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                // The answer on the axis comes after the curve.
                val late = (drawn * 2 - 1).coerceIn(0f, 1f)
                if (late == 0f) return@Canvas
                for (p in pieces) {
                    val (lo, hi) = when (p) {
                        Piece.All -> null to null
                        is Piece.Range -> p.lo?.toDouble() to p.hi?.toDouble()
                        else -> continue
                    }
                    val a = lo?.let(vp::sx) ?: 0f
                    val b = hi?.let(vp::sx) ?: size.width
                    val middle = if (lo == null) b else if (hi == null) a else (a + b) / 2
                    drawLine(scheme.tertiary, Offset(middle + (a - middle) * late, axis), Offset(middle + (b - middle) * late, axis), 7.dp.toPx(), StrokeCap.Round)
                    // An arrow where it goes on for ever.
                    for ((end, way) in listOf(a to -1, b to 1)) {
                        if ((if (way < 0) lo else hi) != null) continue
                        val tip = end - way * 1.dp.toPx()
                        val back = tip - way * 14.dp.toPx()
                        drawPath(Path().apply { moveTo(tip, axis); lineTo(back, axis - 9.dp.toPx()); lineTo(back, axis + 9.dp.toPx()); close() }, scheme.tertiary, late)
                    }
                }
                val taken = ArrayList<Rect>()
                for (e in chart.ends) {
                    val at = Offset(vp.sx(e.x), axis)
                    drawCircle(scheme.tertiary, 8.dp.toPx() * late, at)
                    if (!e.closed) drawCircle(scheme.surfaceContainer, 4.5.dp.toPx() * late, at)
                    val t = measurer.measure(short(e.x), label)
                    val size = Size(t.size.width.toFloat(), t.size.height.toFloat())
                    fun curveAt(px: Float) = chart.ys[(px / this.size.width * (chart.ys.size - 1)).toInt().coerceIn(0, chart.ys.size - 1)]
                    // Beside the end, on the side of the axis where the curve is not; the first place that is free.
                    val gap = 10.dp.toPx()
                    val places = listOf(-1, 1).map { side ->
                        val above = curveAt(at.x + side * gap) > 0
                        Rect(Offset((at.x + side * (gap / 2 + size.width / 2) - size.width / 2).coerceIn(0f, max(0f, this.size.width - size.width)), if (above) axis + gap else axis - gap - size.height), size)
                    }
                    val place = places.firstOrNull { p -> taken.none { it.overlaps(p.inflate(3.dp.toPx())) } } ?: continue
                    taken += place
                    drawText(t, topLeft = place.topLeft, alpha = late)
                }
            }
            if (chart.ends.isNotEmpty()) {
                val closed = chart.ends.first().closed
                Text(if (closed) "Filled dots: these values belong to the answer." else "Open rings: these values do not belong to the answer.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

/** What an [InequalityChart] shows: from where to where, and the curve in between. */
private class CurveView(val from: Double, val to: Double, val low: Double, val high: Double, val ys: DoubleArray, val ends: List<End>)

private fun layOut(coefficients: List<Double>, pieces: List<Piece>): CurveView {
    fun f(x: Double) = coefficients.fold(0.0) { acc, c -> acc * x + c }
    val ends = pieces.flatMap { p ->
        when (p) {
            is Piece.Point -> listOf(End(p.x.toDouble(), true))
            is Piece.Range -> listOfNotNull(p.lo?.let { End(it.toDouble(), p.loClosed) }, p.hi?.let { End(it.toDouble(), p.hiClosed) })
            else -> emptyList()
        }
    }.distinctBy { it.x }
    val n = coefficients.size - 1
    val from: Double
    val to: Double
    if (ends.isEmpty()) {
        // Nothing to show on the axis: look at the middle of the curve, wide enough to see it bend.
        val centre = -coefficients[1] / (n * coefficients[0])
        val half = maxOf(1.0, 1.5 * abs(f(centre) / coefficients[0]).pow(1.0 / n))
        from = centre - half
        to = centre + half
    } else {
        val lo = ends.minOf { it.x }
        val hi = ends.maxOf { it.x }
        val margin = if (hi > lo) (hi - lo) * 0.45 else maxOf(1.0, abs(lo) * 0.5)
        from = lo - margin
        to = hi + margin
    }
    val ys = DoubleArray(161) { f(from + (to - from) * it / 160) }
    // Between the ends the curve is seen whole; outside them it may run off the top or the bottom.
    val inner = ys.indices.filter { i -> ends.size > 1 && (from + (to - from) * i / 160) in ends.minOf { it.x }..ends.maxOf { it.x } }.maxOfOrNull { abs(ys[it]) } ?: 0.0
    val cap = maxOf(inner * 1.3, ys.map { abs(it) }.sorted()[96], 1e-300)
    return CurveView(from, to, minOf(maxOf(ys.min(), -cap), -0.22 * cap), maxOf(minOf(ys.max(), cap), 0.22 * cap), ys, ends)
}

/** Polynomial inequalities of degree 2 to 4, like the fx-991EX's Inequality mode, with exact bounds. */
@Composable
fun InequalityScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Inequality", tabs, onBack, decimal = false)
}
