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

private fun components(name: Char, start: List<Long>) = List(3) { i ->
    val label = "${name.lowercaseChar()}${subscripts[i]}"
    FormField("vec.$name$i", label, "Vector $name, component ${i + 1}", Value.of(start[i]))
}

// A = (1, 2, 3) and B = (4, 5, 6) to start with.
private val A = components('A', listOf(1, 2, 3))
private val B = components('B', listOf(4, 5, 6))

private fun dim(input: FormInput) = input.choice(DIMENSION) + 2

private val tab = FormTab(
    title = "Vector",
    choices = { listOf(DIMENSION) },
    fields = { input -> A.take(dim(input)) + B.take(dim(input)) },
    note = { input -> "Angles are in ${input.settings.angle.label}, as set in SET UP. Exact values stay exact: |(1, 1)| = √2." },
    compute = { input ->
        val a = A.take(dim(input)).map { input.real(it) }
        val b = B.take(dim(input)).map { input.real(it) }
        val unit = input.settings.angle
        fun vec(label: String, f: () -> List<Real>) = line(label) { Vectors.toValue(f()) }
        fun num(label: String, f: () -> Real) = line(label) { Value.of(f()) }
        FormResult(
            listOf(
                vec("A + B") { Vectors.add(a, b) },
                vec("A − B") { Vectors.sub(a, b) },
                num("A · B") { Vectors.dot(a, b) },
                vec("A × B") { Vectors.cross(a, b) },
                num("|A|") { Vectors.norm(a) },
                num("|B|") { Vectors.norm(b) },
                num("∠(A, B)") { Vectors.angle(a, b, unit) },
                vec("Unit A") { Vectors.unit(a) },
                vec("proj") { Vectors.projection(a, b) },
            ),
        )
    },
)

/** A result that may not exist (the angle of a zero vector) shows a dash instead of stopping the rest. */
private fun line(label: String, f: () -> Value): Line = try {
    Line.Item(label, f(), if (label == "proj") "A onto B" else null)
} catch (e: CalcException) {
    Line.Text(label, "—")
}

/** Vector arithmetic in 2D or 3D, like the fx-991EX's Vector mode. */
@Composable
fun VectorScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Vector", tabs, onBack, decimal = false)
}
