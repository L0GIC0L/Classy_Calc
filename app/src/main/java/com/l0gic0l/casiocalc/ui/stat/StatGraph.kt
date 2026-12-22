package com.l0gic0l.casiocalc.ui.stat

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.ScatterPlot
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Node
import com.l0gic0l.casiocalc.math.editor.Template
import com.l0gic0l.casiocalc.math.editor.TemplateKind
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.numeric.Stats
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.ConnectedChoice
import com.l0gic0l.casiocalc.ui.graph.GridColors
import com.l0gic0l.casiocalc.ui.graph.Viewport
import com.l0gic0l.casiocalc.ui.graph.drawGridAndAxes
import com.l0gic0l.casiocalc.ui.graph.graphPalette
import com.l0gic0l.casiocalc.ui.graph.niceStep
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.ToolNote
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max

/** The regression equation as a Y= expression in X. */
fun regressionRow(reg: Stats.Regression): MathRow {
    val f = Formatter(Settings())
    val c = reg.coefficients
    val nodes = ArrayList<Node>()
    fun x() = TokenNode(Tokens.X)
    fun num(v: Double) = f.decimalNodes(v)
    fun signed(v: Double) {
        if (v < 0) {
            nodes += TokenNode(Tokens.SUB); nodes += num(-v)
        } else {
            nodes += TokenNode(Tokens.ADD); nodes += num(v)
        }
    }
    fun power(n: Int) = Template.create(TemplateKind.POWER, listOf(TokenNode(Tokens.digit(n))))
    when (reg.type) {
        Stats.RegType.LINEAR -> { nodes += num(c[0]); nodes += x(); signed(c[1]) }
        Stats.RegType.LINEAR_ALT -> { nodes += num(c[0]); signed(c[1]); nodes += x() }
        Stats.RegType.QUADRATIC, Stats.RegType.CUBIC, Stats.RegType.QUARTIC -> {
            val degree = c.size - 1
            c.forEachIndexed { i, k ->
                val p = degree - i
                if (i == 0) nodes += num(k) else signed(k)
                if (p >= 1) nodes += x()
                if (p >= 2) nodes += power(p)
            }
        }
        Stats.RegType.LOG -> {
            nodes += num(c[0]); signed(c[1]); nodes += TokenNode(Tokens.fn("ln")); nodes += x(); nodes += TokenNode(Tokens.RPAREN)
        }
        Stats.RegType.EXP -> {
            nodes += num(c[0]); nodes += TokenNode(Tokens.E)
            nodes += Template.create(TemplateKind.POWER, num(c[1]) + x())
        }
        Stats.RegType.AB_EXP -> {
            nodes += num(c[0]); nodes += TokenNode(Tokens.MUL); nodes += num(c[1])
            nodes += Template.create(TemplateKind.POWER, listOf(x()))
        }
        Stats.RegType.POWER -> {
            nodes += num(c[0]); nodes += x()
            nodes += Template.create(TemplateKind.POWER, num(c[1]))
        }
    }
    return MathRow(nodes)
}

private enum class StatPlot(val label: String, val icon: ImageVector, val paired: Boolean) {
    SCATTER("Scatter", Icons.Default.ScatterPlot, true),
    LINE("xyLine", Icons.AutoMirrored.Filled.ShowChart, true),
    HISTOGRAM("Histogram", Icons.Default.BarChart, false),
    BOX("Box", Icons.Default.CandlestickChart, false),
}

/** How far item [i] of [count] has come when the whole has come to [t]: each starts a moment after the one before. */
private fun turnOf(i: Int, count: Int, t: Float): Float = (t * 2f - i.toFloat() / count.coerceAtLeast(1)).coerceIn(0f, 1f)

/** Rises from 0 to 1 and a little over. */
private fun pop(t: Float): Float {
    val u = t - 1
    return 1 + 2.6f * u * u * u + 1.6f * u * u
}

/** The lists drawn as a scatter plot, a line, a histogram or a box plot. Each kind builds itself up. */
@Composable
fun StatGraphScreen(vm: CalcViewModel, onBack: () -> Unit) {
    var chosen by rememberSaveable { mutableIntStateOf(0) }
    var showReg by rememberSaveable { mutableStateOf(true) }
    val kind = StatPlot.entries[chosen]
    val s = vm.statSettings
    fun data(n: Int) = vm.memory.getList(n)?.items?.map { if (it.isReal) it.re.toDouble() else Double.NaN } ?: emptyList()
    val xs = data(s.xList)
    val ys = data(s.yList)
    val freq = if (s.freqList == 0) null else data(s.freqList)
    val palette = graphPalette()
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val reg = vm.lastRegression
    val drawn by rememberDrawIn(vm.prefs.graphDrawIn, replay = kind)
    val fit by animateFloatAsState(if (showReg) 1f else 0f, MaterialTheme.motionScheme.slowEffectsSpec(), label = "fit")
    ToolScaffold("Stat Graph", onBack) { m ->
        Column(m.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ConnectedChoice(StatPlot.entries.map { it.label }, chosen, icons = StatPlot.entries.map { it.icon }) { chosen = it }
            if (kind.paired && reg != null) {
                Surface(shape = corner(24.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth().clip(corner(24.dp)).toggleable(showReg, role = Role.Switch) { showReg = it }) {
                    Row(Modifier.padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = corner(4.dp), color = palette[1], modifier = Modifier.size(width = 22.dp, height = 5.dp)) {}
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text("Show ${reg.type.label}", style = MaterialTheme.typography.titleMedium)
                            Text(reg.type.formula, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Switch(showReg, onCheckedChange = null)
                    }
                }
            }
            val valid = if (kind.paired) xs.isNotEmpty() && xs.size == ys.size else xs.isNotEmpty()
            if (!valid) {
                ToolNote(if (kind.paired) "List ${s.xList} and List ${s.yList} need the same number of values." else "List ${s.xList} is empty.", wrong = true)
                return@Column
            }
            val description = when (kind) {
                StatPlot.SCATTER -> "Scatter plot of ${xs.size} points"
                StatPlot.LINE -> "Line through ${xs.size} points"
                StatPlot.HISTOGRAM -> "Histogram of List ${s.xList}"
                StatPlot.BOX -> "Box plot of List ${s.xList}"
            }
            Surface(shape = corner(32.dp), color = scheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp)) {
                Canvas(Modifier.fillMaxSize().padding(12.dp).semantics { contentDescription = description }) {
                    val colors = GridColors(scheme.outlineVariant.copy(alpha = 0.5f), scheme.onSurfaceVariant, scheme.onSurfaceVariant)
                    val dot = palette[0]
                    val line = palette[1]
                    fun padded(lo: Double, hi: Double): Pair<Double, Double> {
                        val span = if (hi - lo == 0.0) max(1.0, kotlin.math.abs(hi)) else hi - lo
                        return lo - span * 0.1 to hi + span * 0.1
                    }
                    when (kind) {
                        StatPlot.SCATTER, StatPlot.LINE -> {
                            val (x0, x1) = padded(xs.min(), xs.max())
                            val (y0, y1) = padded(ys.min(), ys.max())
                            val vp = Viewport(x0, x1, y0, y1, size.width, size.height)
                            drawGridAndAxes(vp, 0.0, 0.0, vm.prefs.graphGrid, true, vm.prefs.graphLabels, colors, measurer)
                            val order = xs.indices.sortedBy { xs[it] }
                            if (kind == StatPlot.LINE) {
                                val path = Path()
                                order.forEachIndexed { i, k ->
                                    if (i == 0) path.moveTo(vp.sx(xs[k]), vp.sy(ys[k])) else path.lineTo(vp.sx(xs[k]), vp.sy(ys[k]))
                                }
                                clipRect(right = size.width * drawn) { drawPath(path, dot, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                            }
                            // The fit goes under the points and grows from the left once they are there.
                            if (reg != null && fit > 0f) {
                                val path = Path()
                                var pen = false
                                var px = 0f
                                while (px <= size.width) {
                                    val y = reg.eval(vp.wx(px))
                                    if (y.isFinite()) {
                                        val py = vp.sy(y).coerceIn(-size.height, size.height * 2)
                                        if (pen) path.lineTo(px, py) else path.moveTo(px, py)
                                        pen = true
                                    } else pen = false
                                    px += 2f
                                }
                                clipRect(right = size.width * fit * (drawn * 2 - 1).coerceIn(0f, 1f)) { drawPath(path, line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                            }
                            order.forEachIndexed { i, k ->
                                val t = turnOf(i, order.size, drawn)
                                if (t <= 0f || !ys[k].isFinite() || !xs[k].isFinite()) return@forEachIndexed
                                val at = Offset(vp.sx(xs[k]), vp.sy(ys[k]))
                                // A ring in the card's colour keeps points apart where they overlap.
                                drawCircle(scheme.surfaceContainerLowest, 8.dp.toPx() * pop(t), at)
                                drawCircle(dot, 6.dp.toPx() * pop(t), at)
                            }
                        }
                        StatPlot.HISTOGRAM -> {
                            val w = freq ?: List(xs.size) { 1.0 }
                            val lo = xs.min()
                            val hi = xs.max()
                            val n = w.sum()
                            val bins = ceil(ln(max(n, 1.0)) / ln(2.0) + 1).toInt().coerceIn(1, 30)
                            val width = if (hi == lo) 1.0 else niceStep(hi - lo, bins.toFloat(), 1f, 0.0)
                            val start = floor(lo / width) * width
                            val count = ceil((hi - start) / width).toInt().coerceAtLeast(1) + if ((hi - start) % width == 0.0) 1 else 0
                            val heights = DoubleArray(count)
                            xs.indices.forEach { i ->
                                val b = ((xs[i] - start) / width).toInt().coerceIn(0, count - 1)
                                heights[b] += w[i]
                            }
                            val top = heights.max()
                            val vp = Viewport(start - width * 0.5, start + width * (count + 0.5), -top * 0.08, top * 1.15, size.width, size.height)
                            drawGridAndAxes(vp, width, 1.0, vm.prefs.graphGrid, true, vm.prefs.graphLabels, colors, measurer, numbersLeft = true)
                            val gap = 2.dp.toPx()
                            val base = vp.sy(0.0)
                            for (b in 0 until count) {
                                val t = turnOf(b, count, drawn)
                                val tall = (base - vp.sy(heights[b])) * pop(t)
                                if (t <= 0f || tall <= 0f) continue
                                val left = vp.sx(start + b * width) + gap / 2
                                val right = vp.sx(start + (b + 1) * width) - gap / 2
                                val r = CornerRadius(minOf(8.dp.toPx(), (right - left) / 2, tall))
                                val bar = Path().apply { addRoundRect(RoundRect(Rect(left, base - tall, right, base), topLeft = r, topRight = r)) }
                                drawPath(bar, dot)
                                if (vm.prefs.graphLabels && t >= 1f) {
                                    val label = measurer.measure(short(heights[b]), TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface))
                                    if (label.size.width < right - left) drawText(label, topLeft = Offset((left + right - label.size.width) / 2, base - tall - label.size.height - 2.dp.toPx()))
                                }
                            }
                        }
                        StatPlot.BOX -> {
                            val st = Stats.oneVar(xs, freq)
                            val (x0, x1) = padded(st.min, st.max)
                            val vp = Viewport(x0, x1, -1.0, 1.0, size.width, size.height)
                            drawGridAndAxes(vp, 0.0, 0.0, vm.prefs.graphGrid, false, vm.prefs.graphLabels, colors, measurer)
                            val stroke = 2.5.dp.toPx()
                            val y = vp.sy(0.0)
                            val h = minOf(size.height * 0.22f, 120.dp.toPx())
                            // The box opens from the median, and then the whiskers reach out.
                            val box = pop((drawn * 1.6f).coerceAtMost(1f))
                            val reach = (drawn * 2.4f - 1.4f).coerceIn(0f, 1f)
                            val mid = vp.sx(st.median)
                            val q1 = mid + (vp.sx(st.q1) - mid) * box
                            val q3 = mid + (vp.sx(st.q3) - mid) * box
                            val low = q1 + (vp.sx(st.min) - q1) * reach
                            val high = q3 + (vp.sx(st.max) - q3) * reach
                            drawLine(dot, Offset(low, y), Offset(q1, y), stroke, StrokeCap.Round)
                            drawLine(dot, Offset(q3, y), Offset(high, y), stroke, StrokeCap.Round)
                            for (end in listOf(low, high)) drawLine(dot, Offset(end, y - h / 4), Offset(end, y + h / 4), stroke, StrokeCap.Round)
                            val round = CornerRadius(minOf(14.dp.toPx(), (q3 - q1) / 2))
                            drawRoundRect(dot.copy(alpha = 0.28f), Offset(q1, y - h / 2), Size(q3 - q1, h), round)
                            drawRoundRect(dot, Offset(q1, y - h / 2), Size(q3 - q1, h), round, style = Stroke(stroke))
                            drawLine(line, Offset(mid, y - h / 2), Offset(mid, y + h / 2), stroke * 1.8f, StrokeCap.Round)
                            if (vm.prefs.graphLabels && drawn >= 1f) {
                                // The five numbers, on alternate sides so that close ones do not run into each other.
                                val style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                                listOf("min" to st.min, "Q₁" to st.q1, "median" to st.median, "Q₃" to st.q3, "max" to st.max).forEachIndexed { i, (name, v) ->
                                    val text = measurer.measure("$name\n${short(v)}", style.copy(textAlign = TextAlign.Center))
                                    val left = (vp.sx(v) - text.size.width / 2).coerceIn(0f, max(0f, size.width - text.size.width))
                                    drawText(text, topLeft = Offset(left, if (i % 2 == 0) y + h / 2 + 8.dp.toPx() else y - h / 2 - 8.dp.toPx() - text.size.height))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
