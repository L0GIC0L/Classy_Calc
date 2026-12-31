package com.l0gic0l.casiocalc.ui.graph

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.Relation
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.Calculator
import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.eval.Trig
import com.l0gic0l.casiocalc.math.graph.FastCompiler
import com.l0gic0l.casiocalc.math.graph.RealFn
import com.l0gic0l.casiocalc.math.parse.Parser
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

private val lightPalette = listOf(
    Color(0xFF1E63D6), Color(0xFFD32F2F), Color(0xFF2E7D32), Color(0xFF8E24AA), Color(0xFFEF6C00), Color(0xFF00838F),
)
private val darkPalette = listOf(
    Color(0xFF82B1FF), Color(0xFFFF8A80), Color(0xFF81C784), Color(0xFFCE93D8), Color(0xFFFFB74D), Color(0xFF4DD0E1),
)

/** Graph line colours that read well on the current surface. */
@Composable
fun graphPalette(): List<Color> =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) darkPalette else lightPalette

/** A graph slot compiled for plotting. [g] is Yt for parametric graphs. */
class Plot(val index: Int, val fn: GraphFunction, val f: RealFn, val g: RealFn?, val color: Color) {
    val label: String
        get() = when (fn.type) {
            GraphType.Y -> "Y${index + 1}"
            GraphType.R -> "r${index + 1}"
            GraphType.PARAM -> "Xt${index + 1}"
            GraphType.X -> "X${index + 1}"
        }
}

/** Variable id each graph type is written in. */
fun GraphType.variableId() = when (this) {
    GraphType.Y -> "X"
    GraphType.R -> "theta"
    GraphType.PARAM -> "T"
    GraphType.X -> "Y"
}

fun compileRow(row: com.l0gic0l.casiocalc.math.editor.MathRow, variable: String, memory: Memory, settings: Settings): RealFn {
    val expr = Parser.parse(row)
    return FastCompiler(Calculator.evaluator(expr, memory, settings), variable).compile(expr)
}

/** Compiles the enabled functions; returns the plots plus labels of slots that failed to parse. */
fun preparePlots(functions: List<GraphFunction>, memory: Memory, settings: Settings, palette: List<Color>): Pair<List<Plot>, List<String>> {
    val plots = ArrayList<Plot>()
    val errors = ArrayList<String>()
    functions.forEachIndexed { i, fn ->
        if (!fn.enabled || fn.isEmpty) return@forEachIndexed
        try {
            val v = fn.type.variableId()
            val f = compileRow(fn.expr, v, memory, settings)
            val g = if (fn.type == GraphType.PARAM) compileRow(fn.expr2, v, memory, settings) else null
            plots += Plot(i, fn, f, g, palette[fn.colorIndex % palette.size])
        } catch (e: CalcException) {
            errors += "${fn.type.label.dropLast(1)}${i + 1}"
        }
    }
    return plots to errors
}

/** Where a plot is for its parameter: x for Y=, y for X=, and θ (in radians) or T for the others. */
fun pointOf(p: Plot, t: Double, unit: AngleUnit): Pair<Double, Double> = when (p.fn.type) {
    GraphType.Y -> t to p.f.eval(t)
    GraphType.X -> p.f.eval(t) to t
    GraphType.R -> {
        val r = p.f.eval(Trig.fromRadians(t, unit))
        r * cos(t) to r * sin(t)
    }
    GraphType.PARAM -> p.f.eval(t) to (p.g?.eval(t) ?: Double.NaN)
}

/** Maps between world coordinates and pixels for a canvas of [width]×[height]. */
class Viewport(val xmin: Double, val xmax: Double, val ymin: Double, val ymax: Double, val width: Float, val height: Float) {
    fun sx(x: Double) = ((x - xmin) / (xmax - xmin) * width).toFloat()
    fun sy(y: Double) = ((ymax - y) / (ymax - ymin) * height).toFloat()
    fun wx(px: Float) = xmin + px / width * (xmax - xmin)
    fun wy(py: Float) = ymax - py / height * (ymax - ymin)
}

/** A "nice" tick step (1, 2 or 5 × 10ⁿ) so ticks are at least [minPx] apart. */
fun niceStep(range: Double, pixels: Float, minPx: Float, preferred: Double): Double {
    if (preferred > 0 && preferred / range * pixels >= minPx) return preferred
    val raw = range / pixels * minPx
    val mag = 10.0.pow(floor(log10(raw)))
    val f = raw / mag
    val n = when {
        f <= 1 -> 1.0
        f <= 2 -> 2.0
        f <= 5 -> 5.0
        else -> 10.0
    }
    return n * mag
}

fun tickLabel(v: Double, step: Double): String {
    if (abs(v) < step * 1e-6) return "0"
    val decimals = (-floor(log10(step))).toInt().coerceIn(0, 6)
    return if (abs(v) >= 1e6 || abs(v) < 1e-4) "%.2e".format(Locale.US, v) else "%.${decimals}f".format(Locale.US, v).let { if (it.contains('.')) it.trimEnd('0').trimEnd('.') else it }
}

data class GridColors(val grid: Color, val axis: Color, val label: Color)

/** Every how many of the marks [step] apart a y axis has a number. */
private fun Density.numbersEvery(step: Double, span: Double, height: Float) = (40.dp.toPx() / (step / span * height)).toInt().coerceAtLeast(1)

/** How much room the numbers of a y axis from [low] to [high] take on its left, with its marks. */
fun Density.numbersWidth(low: Double, high: Double, height: Float, measurer: TextMeasurer): Float {
    val step = niceStep(high - low, height, 22.dp.toPx(), 0.0)
    val every = numbersEvery(step, high - low, height)
    val numbers = (ceil(low / step).toLong()..floor(high / step).toLong()).filter { it != 0L && it % every == 0L }
    val widest = numbers.maxOfOrNull { measurer.measure(tickLabel(it * step, step), TextStyle(fontSize = 10.sp)).size.width } ?: return 0f
    return widest + 4.dp.toPx() + 3
}

fun DrawScope.drawGridAndAxes(
    vp: Viewport,
    xscl: Double,
    yscl: Double,
    grid: Boolean,
    axes: Boolean,
    labels: Boolean,
    colors: GridColors,
    measurer: TextMeasurer,
    /** The numbers of the y axis on its left, where there is room, clear of bars that start at it. */
    numbersLeft: Boolean = false,
    /** Room for them beside the plot, as [numbersWidth] gives it. */
    gutter: Float = 0f,
) {
    val minPx = 22.dp.toPx()
    val xs = niceStep(vp.xmax - vp.xmin, vp.width, minPx, xscl)
    val ys = niceStep(vp.ymax - vp.ymin, vp.height, minPx, yscl)
    if (grid) {
        var x = ceil(vp.xmin / xs) * xs
        while (x <= vp.xmax) {
            val px = vp.sx(x)
            drawLine(colors.grid, Offset(px, 0f), Offset(px, vp.height), 1f)
            x += xs
        }
        var y = ceil(vp.ymin / ys) * ys
        while (y <= vp.ymax) {
            val py = vp.sy(y)
            drawLine(colors.grid, Offset(0f, py), Offset(vp.width, py), 1f)
            y += ys
        }
    }
    if (!axes) return
    val ax = vp.sx(0.0).coerceIn(0f, vp.width)
    val ay = vp.sy(0.0).coerceIn(0f, vp.height)
    val stroke = 1.5.dp.toPx()
    drawLine(colors.axis, Offset(0f, ay), Offset(vp.width, ay), stroke)
    drawLine(colors.axis, Offset(ax, 0f), Offset(ax, vp.height), stroke)
    val tick = 4.dp.toPx()
    val style = TextStyle(fontSize = 10.sp, color = colors.label)
    val labelEvery = ((56.dp.toPx() / (xs / (vp.xmax - vp.xmin) * vp.width)).toInt()).coerceAtLeast(1)
    var i = ceil(vp.xmin / xs).toLong()
    while (i * xs <= vp.xmax) {
        val px = vp.sx(i * xs)
        drawLine(colors.axis, Offset(px, ay - tick), Offset(px, ay + tick), stroke)
        if (labels && i != 0L && i % labelEvery == 0L) {
            val t = measurer.measure(tickLabel(i * xs, xs), style)
            val ty = if (ay + tick + t.size.height > vp.height) ay - tick - t.size.height else ay + tick
            drawText(t, topLeft = Offset(px - t.size.width / 2f, ty))
        }
        i++
    }
    val yLabelEvery = numbersEvery(ys, vp.ymax - vp.ymin, vp.height)
    var j = ceil(vp.ymin / ys).toLong()
    while (j * ys <= vp.ymax) {
        val py = vp.sy(j * ys)
        drawLine(colors.axis, Offset(ax - tick, py), Offset(ax + tick, py), stroke)
        if (labels && j != 0L && j % yLabelEvery == 0L) {
            val t = measurer.measure(tickLabel(j * ys, ys), style)
            val left = ax - tick - 2 - t.size.width
            val tx = if (ax + tick + 2 + t.size.width > vp.width || (numbersLeft && left >= -gutter)) left else ax + tick + 2
            drawText(t, topLeft = Offset(tx, py - t.size.height / 2f))
        }
        j++
    }
}

/**
 * Goes from 0 to 1 once, when a graph opens, for curves that draw themselves. It is 1 from the start
 * when [enabled] is false, when decoration may not move, and after turning the phone.
 */
@Composable
fun rememberDrawIn(enabled: Boolean, replay: Any? = Unit): State<Float> {
    var played by rememberSaveable(replay) { mutableStateOf(false) }
    val moving = enabled && decorativeMotion()
    val progress = remember(replay) { Animatable(if (played || !moving) 1f else 0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        played = true
    }
    return progress.asState()
}

/**
 * Draws the first [progress] of a plot, with a dot where the pen is until it is whole. [pointOf]
 * gives the point for a value of the parameter in polar and parametric graphs.
 */
fun DrawScope.drawPlot(vp: Viewport, p: Plot, w: ViewWindow, lineWidth: Float, progress: Float = 1f, pointOf: (Plot, Double) -> Pair<Double, Double>) {
    if (progress <= 0f) return
    if (p.fn.side != Relation.EQUAL) fillSide(vp, p, progress)
    val path = Path()
    var penDown = false
    var lastX = 0f
    var lastY = 0f
    val limit = size.height * 4
    fun add(px: Float, py: Float) {
        if (!px.isFinite() || !py.isFinite()) {
            penDown = false
            return
        }
        val jump = penDown && (abs(py - lastY) > size.height * 1.5f && (abs(px - lastX) < 4f))
        val cx = px.coerceIn(-limit, size.width + limit)
        val cy = py.coerceIn(-limit, size.height + limit)
        if (!penDown || jump) path.moveTo(cx, cy) else path.lineTo(cx, cy)
        penDown = true
        lastX = px
        lastY = py
    }
    when (p.fn.type) {
        GraphType.Y -> {
            var px = 0f
            while (px <= size.width * progress) {
                val y = p.f.eval(vp.wx(px))
                if (y.isFinite()) add(px, vp.sy(y)) else penDown = false
                px += 1.5f
            }
        }
        GraphType.X -> {
            var py = 0f
            while (py <= size.height * progress) {
                val x = p.f.eval(vp.wy(py))
                if (x.isFinite()) {
                    val sx = vp.sx(x)
                    if (penDown && abs(sx - lastX) > size.width * 1.5f) penDown = false
                    if (!penDown) path.moveTo(sx.coerceIn(-limit, size.width + limit), py) else path.lineTo(sx.coerceIn(-limit, size.width + limit), py)
                    penDown = true
                    lastX = sx
                    lastY = py
                } else penDown = false
                py += 1.5f
            }
        }
        GraphType.R, GraphType.PARAM -> {
            val steps = ((w.tmax - w.tmin) / w.tstep).toInt().coerceIn(1, 20_000)
            for (i in 0..(steps * progress).toInt()) {
                val t = w.tmin + (w.tmax - w.tmin) * i / steps
                val (x, y) = pointOf(p, t)
                if (x.isFinite() && y.isFinite()) {
                    val sx = vp.sx(x)
                    val sy = vp.sy(y)
                    val cx = sx.coerceIn(-limit, size.width + limit)
                    val cy = sy.coerceIn(-limit, size.height + limit)
                    if (!penDown) path.moveTo(cx, cy) else path.lineTo(cx, cy)
                    penDown = true
                    lastX = sx
                    lastY = sy
                } else penDown = false
            }
        }
    }
    // Where the line itself does not belong to it, it is dashed.
    val dash = if (p.fn.side.strict) PathEffect.dashPathEffect(floatArrayOf(lineWidth * 3, lineWidth * 3)) else null
    drawPath(path, p.color, style = Stroke(lineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
    if (progress < 1f && penDown) drawCircle(p.color, lineWidth * 2.2f, Offset(lastX, lastY))
}

/** Fills the part of the picture where an inequality holds. There is none where the function has no value. */
private fun DrawScope.fillSide(vp: Viewport, p: Plot, progress: Float) {
    val upright = p.fn.type == GraphType.Y
    val along = if (upright) size.width else size.height
    val across = if (upright) size.height else size.width
    // Y grows upwards, but pixels grow downwards.
    val edge = if (p.fn.side.less == upright) across else 0f
    val path = Path()
    fun add(at: Float, to: Float, first: Boolean) { val (x, y) = if (upright) at to to else to to at; if (first) path.moveTo(x, y) else path.lineTo(x, y) }
    var open = false
    var last = 0f
    fun close() { if (open) { add(last, edge, false); path.close() }; open = false }
    var at = 0f
    while (at <= along * progress + 1.5f) {
        val v = p.f.eval(if (upright) vp.wx(at) else vp.wy(at))
        if (v.isFinite()) {
            if (!open) add(at, edge, true)
            add(at, (if (upright) vp.sy(v) else vp.sx(v)).coerceIn(0f, across), false)
            open = true
            last = at
        } else close()
        at += 1.5f
    }
    close()
    drawPath(path, p.color.copy(alpha = 0.18f))
}
