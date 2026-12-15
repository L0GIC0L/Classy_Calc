package com.l0gic0l.casiocalc.ui.vector

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

/** Vector arithmetic in 2D or 3D, like the fx-991EX's Vector mode. */
@Composable
fun VectorScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Vector", tabs, onBack, decimal = false)
}
