package com.l0gic0l.casiocalc.ui.calculus

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.cas.Calculus
import com.l0gic0l.casiocalc.math.cas.Definite
import com.l0gic0l.casiocalc.math.cas.DerivativeSolution
import com.l0gic0l.casiocalc.math.cas.IntegralSolution
import com.l0gic0l.casiocalc.math.cas.Sym
import com.l0gic0l.casiocalc.math.cas.dependsOn
import com.l0gic0l.casiocalc.math.cas.eval
import com.l0gic0l.casiocalc.math.cas.otherVariables
import com.l0gic0l.casiocalc.ui.stat.short
import com.l0gic0l.casiocalc.ui.tools.Curve
import com.l0gic0l.casiocalc.ui.tools.Heights
import com.l0gic0l.casiocalc.ui.tools.ToolChart
import com.l0gic0l.casiocalc.ui.tools.heightsOf
import com.l0gic0l.casiocalc.ui.tools.sampled
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val SAMPLES = 241

/** Curves over a stretch of x picked for them, and the heights that show them well. */
internal class CurveView(val from: Double, val to: Double, val curves: List<FloatArray>, val heights: Heights)

/** Something with letters other than X has no one curve. */
private fun Sym.drawable() = otherVariables(Calculus.X).isEmpty()

/** The value of a limit or a point, where it is a plain number. */
private fun Sym.number(): Double? = if (dependsOn(Calculus.X) || !drawable()) null else eval(Calculus.X, 0.0).takeIf { it.isFinite() }

private fun view(from: Double, to: Double, functions: List<(Double) -> Double>, whole: ClosedFloatingPointRange<Double>? = null): CurveView? {
    val curves = functions.map { sampled(from, to, SAMPLES, it) }
    val inside = whole?.let { r -> (0 until SAMPLES).filter { i -> from + (to - from) * i / (SAMPLES - 1) in r } }.orEmpty()
    val heights = heightsOf(*curves.toTypedArray(), whole = if (inside.isEmpty()) IntRange.EMPTY else inside.first()..inside.last()) ?: return null
    return CurveView(from, to, curves, heights)
}

/** The limits of [s] in order, where both are numbers. */
internal fun limitsOf(s: IntegralSolution): Pair<Double, Double>? {
    val d = s.definite ?: return null
    val a = d.lower.number() ?: return null
    val b = d.upper.number() ?: return null
    return if (a == b) null else min(a, b) to max(a, b)
}

/** The integrand around its limits, or f and F where there are none. Null when there is no curve to draw. */
internal fun integralView(s: IntegralSolution): CurveView? {
    if (!s.integrand.drawable()) return null
    val f = { x: Double -> s.integrand.eval(Calculus.X, x) }
    limitsOf(s)?.let { (a, b) ->
        val margin = (b - a) * 0.3
        val endless = s.definite?.status == Definite.Status.DIVERGES || s.definite?.status == Definite.Status.UNKNOWN
        return view(a - margin, b + margin, listOf(f), if (endless) null else a..b)
    }
    val anti = s.antiderivative?.takeIf { it.drawable() }
    return view(-5.0, 5.0, listOfNotNull(f, anti?.let { F -> { x: Double -> F.eval(Calculus.X, x) } }))
}

/** The curve that was integrated with the area between the limits, or together with its antiderivative. */
@Composable
internal fun IntegralPicture(s: IntegralSolution) {
    val view = remember(s) { integralView(s) } ?: return
    val scheme = MaterialTheme.colorScheme
    val limits = remember(s) { limitsOf(s) }
    val curves = view.curves.mapIndexed { i, v -> if (i == 0) Curve("f(x)", v, scheme.primary) else Curve("F(x), with C = 0", v, scheme.tertiary) }
    val dips = limits != null && view.curves[0].withIndex().any { (i, v) -> v < 0 && view.from + (view.to - view.from) * i / (SAMPLES - 1) in limits.first..limits.second }
    ToolChart(
        curves, view.from, view.to, view.heights.low, view.heights.high,
        if (limits != null) "Curve of f with the area from ${short(limits.first)} to ${short(limits.second)} shaded" else if (curves.size > 1) "Curves of f and its antiderivative F" else "Curve of f",
        area = limits,
        caption = if (dips) "Area below the axis counts as negative." else null,
    )
}

/** f and its derivative, around the point where one was given. Null when there is no curve to draw. */
internal fun derivativeView(s: DerivativeSolution): CurveView? {
    if (!s.function.drawable()) return null
    val f = { x: Double -> s.function.eval(Calculus.X, x) }
    val d = { x: Double -> s.derivative.eval(Calculus.X, x) }
    val at = s.at?.number()
    // Close to a point, where its tangent shows; otherwise a wide view.
    val half = if (at == null) 5.0 else max(2.5, abs(at) * 0.5)
    val from = (at ?: 0.0) - half
    val slope = tangent(s)
    val line = slope?.let { m -> { x: Double -> f(at!!) + m * (x - at) } }
    val seen = view(from, from + 2 * half, listOf(f, d)) ?: return null
    // The tangent is drawn too, but does not decide how high the chart is.
    return if (line == null) seen else CurveView(seen.from, seen.to, seen.curves + sampled(seen.from, seen.to, SAMPLES, line), seen.heights)
}

/** The slope of f at the point, where the first derivative was asked for there. */
private fun tangent(s: DerivativeSolution): Double? {
    val at = s.at?.number() ?: return null
    if (s.order != 1 || s.symbolicAt == null || !s.function.eval(Calculus.X, at).isFinite()) return null
    return s.symbolicAt.number()
}

/** The function with its derivative and, at a point, the tangent whose slope the derivative gives. */
@Composable
internal fun DerivativePicture(s: DerivativeSolution) {
    val view = remember(s) { derivativeView(s) } ?: return
    val scheme = MaterialTheme.colorScheme
    val at = remember(s) { s.at?.number() }
    val curves = view.curves.mapIndexed { i, v ->
        when (i) {
            0 -> Curve("f(x)", v, scheme.primary)
            1 -> Curve("f" + "′".repeat(s.order) + "(x)", v, scheme.tertiary)
            else -> Curve("tangent at x = ${short(at!!)}", v, scheme.outline, width = 2.dp)
        }
    }
    val height = at?.let { s.function.eval(Calculus.X, it) }?.takeIf { it.isFinite() }
    ToolChart(
        curves, view.from, view.to, view.heights.low, view.heights.high,
        "Curves of f and its derivative" + if (curves.size > 2) ", with the tangent at x = ${short(at!!)}" else "",
        marks = if (at != null && height != null) listOf(at to height) else emptyList(),
    )
}
