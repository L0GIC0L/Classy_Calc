package com.l0gic0l.casiocalc.ui.vector

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.geometry.Vectors
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.morphing
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val DIMENSION = FormChoice("vec.dim", "Dimension", listOf("2D", "3D"), default = 1)

private val subscripts = listOf("₁", "₂", "₃")
private val axes = listOf("x", "y", "z")

private fun components(name: Char, start: List<Long>) = List(3) { i ->
    val label = "${name.lowercaseChar()}${subscripts[i]}"
    FormField("vec.$name$i", label, "Vector $name, component ${i + 1}", Value.of(start[i]), hint = "${axes[i]} component", group = "Vector $name")
}

// A = (1, 2, 3) and B = (4, 5, 6) to start with.
private val A = components('A', listOf(1, 2, 3))
private val B = components('B', listOf(4, 5, 6))

private fun dim(input: FormInput) = input.choice(DIMENSION) + 2

private val tab = FormTab(
    title = "Vector",
    header = { input ->
        val parts = runCatching { (A.take(dim(input)) + B.take(dim(input))).map { input.real(it).toDouble() } }.getOrNull()
        if (parts != null) VectorPicture(parts.take(dim(input)), parts.drop(dim(input)))
    },
    choices = { listOf(DIMENSION) },
    fields = { input -> A.take(dim(input)) + B.take(dim(input)) },
    note = { input -> "The angle is in ${input.settings.angle.label}, as set in SET UP." },
    compute = { input ->
        val a = A.take(dim(input)).map { input.real(it) }
        val b = B.take(dim(input)).map { input.real(it) }
        val unit = input.settings.angle
        fun vec(label: String, caption: String, f: () -> List<Real>) = line(label, caption) { Vectors.toValue(f()) }
        fun num(label: String, caption: String, f: () -> Real) = line(label, caption) { Value.of(f()) }
        // The numbers as tiles; a quantity that does not exist (the angle to a zero vector) as a row with a dash.
        fun pair(x: Line, y: Line): List<Line> =
            if (x is Line.Item && y is Line.Item) listOf(Line.Tiles(listOf(x, y))) else listOf(x, y)
        FormResult(
            pair(num("A · B", "dot product") { Vectors.dot(a, b) }, num("∠(A, B)", "angle between") { Vectors.angle(a, b, unit) }) +
                pair(num("|A|", "length of A") { Vectors.norm(a) }, num("|B|", "length of B") { Vectors.norm(b) }) +
                listOf(
                    vec("A + B", "sum") { Vectors.add(a, b) },
                    vec("A − B", "difference") { Vectors.sub(a, b) },
                    vec("A × B", "cross product") { Vectors.cross(a, b) },
                    vec("Â", "unit vector of A") { Vectors.unit(a) },
                    vec("proj", "A onto B") { Vectors.projection(a, b) },
                ),
        )
    },
)

/** A result that may not exist (the angle of a zero vector) shows a dash instead of stopping the rest. */
private fun line(label: String, caption: String, f: () -> Value): Line = try {
    Line.Item(label, f(), caption)
} catch (e: CalcException) {
    Line.Text(label, "—", caption)
}

/**
 * A and B drawn from one point with their sum, to scale. In space the picture turns into place and can
 * be turned further with a finger.
 */
@Composable
private fun VectorPicture(a: List<Double>, b: List<Double>) {
    val solid = a.size == 3
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val name = MaterialTheme.typography.titleMedium.copy(color = scheme.onSurface, fontWeight = FontWeight.Bold)
    val small = MaterialTheme.typography.labelMedium.copy(color = scheme.onSurfaceVariant)
    val sum = a.zip(b) { p, q -> p + q }
    val reach = listOf(a, b, sum).maxOf { v -> sqrt(v.sumOf { it * it }) }.takeIf { it > 0 && it.isFinite() } ?: 1.0
    // Everything is drawn in units of the longest arrow, so only its shape changes on the way.
    fun List<Double>.unit(i: Int) = ((getOrNull(i) ?: 0.0) / reach).toFloat()
    val parts = morphing(FloatArray(6) { if (it < 3) a.unit(it) else b.unit(it - 3) })
    val grown by rememberDrawIn(true, replay = solid)
    var turned by rememberSaveable { mutableFloatStateOf(0f) }
    val best = remember(a, b) { if (solid) clearestView(a, b) else 0f }
    val view by animateFloatAsState(best, MaterialTheme.motionScheme.slowSpatialSpec(), label = "view")
    val text = if (solid) "Vectors A, B and A + B in space. Drag sideways to turn them." else "Vectors A, B and A + B"
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(if (solid) "A, B and their sum · drag to turn" else "A, B and their sum", style = MaterialTheme.typography.titleMedium, color = scheme.primary)
            Canvas(
                Modifier.fillMaxWidth().height(230.dp).padding(top = 4.dp)
                    .then(if (solid) Modifier.pointerInput(Unit) { detectHorizontalDragGestures { change, dx -> change.consume(); turned += dx / size.width * 180f } } else Modifier)
                    .semantics { contentDescription = text },
            ) {
                val v = parts()
                val yaw = view + turned - 110f * (1 - grown)
                fun flat(x: Float, y: Float, z: Float) = if (solid) seen(x, y, z, yaw) else Offset(x, -y)
                val tipA = flat(v[0], v[1], v[2])
                val tipB = flat(v[3], v[4], v[5])
                val tipS = tipA + tipB
                val padX = 44.dp.toPx()
                val padY = 24.dp.toPx()
                val box: Rect
                // Half the side of the floor.
                val floor: Float
                if (solid) {
                    // Room for every direction it can be turned to, so turning does not zoom.
                    val tips = listOf(floatArrayOf(v[0], v[1], v[2]), floatArrayOf(v[3], v[4], v[5]), floatArrayOf(v[0] + v[3], v[1] + v[4], v[2] + v[5]))
                    fun out(t: FloatArray) = hypot(t[0], t[1])
                    floor = max(tips.maxOf(::out), 0.35f)
                    val wide = floor * 1.42f
                    box = Rect(
                        -wide, -max(wide * TILT.sin, tips.maxOf { it[2] * TILT.cos + out(it) * TILT.sin }),
                        wide, -min(-wide * TILT.sin, tips.minOf { it[2] * TILT.cos - out(it) * TILT.sin }),
                    )
                } else {
                    floor = 0f
                    val all = listOf(Offset.Zero, tipA, tipB, tipS)
                    box = Rect(all.minOf { it.x }, all.minOf { it.y }, all.maxOf { it.x }, all.maxOf { it.y })
                }
                val scale = min((size.width - 2 * padX) / max(box.width, 0.2f), (size.height - 2 * padY) / max(box.height, 0.2f))
                val origin = Offset(size.width / 2 - box.center.x * scale, size.height / 2 - box.center.y * scale)
                fun at(p: Offset) = origin + p * scale
                if (solid) {
                    // The floor and the three axes, for a sense of depth.
                    for (i in -4..4) {
                        val t = floor * i / 4
                        for ((p, q) in listOf(flat(t, -floor, 0f) to flat(t, floor, 0f), flat(-floor, t, 0f) to flat(floor, t, 0f))) drawLine(scheme.outlineVariant.copy(alpha = 0.55f), at(p), at(q), 1.dp.toPx())
                    }
                    val far = floor * 1.18f
                    listOf("x" to flat(far, 0f, 0f), "y" to flat(0f, far, 0f), "z" to flat(0f, 0f, far)).forEach { (axis, end) ->
                        drawLine(scheme.outline, origin, at(end * 0.88f), 1.5.dp.toPx())
                        val t = measurer.measure(axis, small)
                        drawText(t, topLeft = at(end) - Offset(t.size.width / 2f, t.size.height / 2f))
                    }
                    // Plumb lines from the tips down to the floor.
                    for ((x, y, z) in listOf(Triple(v[0], v[1], v[2]), Triple(v[3], v[4], v[5]))) {
                        drawLine(scheme.outline, at(flat(x, y, z) * grown), at(flat(x, y, 0f) * grown), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                    }
                } else {
                    drawLine(scheme.outlineVariant, Offset(0f, origin.y), Offset(size.width, origin.y), 1.dp.toPx())
                    drawLine(scheme.outlineVariant, Offset(origin.x, 0f), Offset(origin.x, size.height), 1.dp.toPx())
                }
                // The other two sides of the parallelogram show where the sum comes from.
                val dashes = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                val late = (grown * 2 - 1).coerceIn(0f, 1f)
                if (late > 0f) {
                    drawLine(scheme.tertiary.copy(alpha = 0.6f), at(tipA), at(tipA + tipB * late), 1.5.dp.toPx(), pathEffect = dashes)
                    drawLine(scheme.primary.copy(alpha = 0.6f), at(tipB), at(tipB + tipA * late), 1.5.dp.toPx(), pathEffect = dashes)
                    drawArrow(origin, at(tipS * late), scheme.onSurfaceVariant)
                }
                val early = (grown * 2).coerceAtMost(1f)
                drawArrow(origin, at(tipA * early), scheme.primary)
                drawArrow(origin, at(tipB * early), scheme.tertiary)
                for ((label, tip, shown) in listOf(Triple("A", tipA, early), Triple("B", tipB, early), Triple("A + B", tipS, late))) {
                    if (shown < 1f || tip.getDistance() < 1e-3f) continue
                    val t = measurer.measure(label, name)
                    val u = tip / tip.getDistance()
                    val p = at(tip) + u * (7.dp.toPx() + abs(u.x) * t.size.width / 2 + abs(u.y) * t.size.height / 2) - Offset(t.size.width / 2f, t.size.height / 2f)
                    drawText(t, topLeft = Offset(p.x.coerceIn(0f, size.width - t.size.width), p.y.coerceIn(0f, size.height - t.size.height)))
                }
                drawCircle(scheme.onSurface, 4.dp.toPx(), origin)
            }
        }
    }
}

/** How far down one looks on the vectors. */
private object TILT {
    val sin = sin(Math.toRadians(24.0)).toFloat()
    val cos = cos(Math.toRadians(24.0)).toFloat()
}

/** A point in space from the front and a little above, with everything turned by [yaw] degrees about the z axis. */
private fun seen(x: Float, y: Float, z: Float, yaw: Float): Offset {
    val s = sin(Math.toRadians(yaw.toDouble())).toFloat()
    val c = cos(Math.toRadians(yaw.toDouble())).toFloat()
    return Offset(x * c - y * s, -(z * TILT.cos + (x * s + y * c) * TILT.sin))
}

/** The turn that shows [a] and [b] farthest apart, near the usual view with x to the right where several do. */
private fun clearestView(a: List<Double>, b: List<Double>): Float {
    fun unit(v: List<Double>): List<Float> = sqrt(v.sumOf { it * it }).let { n -> v.map { if (n > 0 && n.isFinite()) (it / n).toFloat() else 0f } }
    val (p, q) = unit(a) to unit(b)
    return (-180 until 180 step 6).maxBy { yaw ->
        val s = seen(p[0], p[1], p[2], yaw.toFloat())
        val t = seen(q[0], q[1], q[2], yaw.toFloat())
        abs(s.x * t.y - s.y * t.x) - abs(yaw + 30) / 1800f
    }.toFloat()
}

private fun DrawScope.drawArrow(from: Offset, to: Offset, colour: Color) {
    val along = to - from
    val length = along.getDistance()
    if (length < 1f) return
    val u = along / length
    val side = Offset(-u.y, u.x)
    val head = min(13.dp.toPx(), length * 0.6f)
    val neck = to - u * head
    drawLine(colour, from, neck, 3.5.dp.toPx(), StrokeCap.Round)
    drawPath(
        Path().apply {
            moveTo(to.x, to.y)
            (neck + side * head * 0.5f).let { lineTo(it.x, it.y) }
            (neck - side * head * 0.5f).let { lineTo(it.x, it.y) }
            close()
        },
        colour,
    )
}

/** Vector arithmetic in 2D or 3D, like the fx-991EX's Vector mode. */
@Composable
fun VectorScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Vector", tabs, onBack, decimal = false)
}
