package com.l0gic0l.casiocalc.ui.triangle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.l0gic0l.casiocalc.math.geometry.Triangle
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.item

private val SIDES = "abc".map { FormField("tri.$it", "$it", "Side $it", default = null, optional = true) }
private val ANGLES = "ABC".map { FormField("tri.$it", "$it", "Angle $it, opposite side ${it.lowercaseChar()}", default = null, optional = true) }

private val tab = FormTab(
    title = "Triangle",
    fields = { SIDES + ANGLES },
    note = { input ->
        "Enter any three values, at least one of them a side; leave the rest empty (long-press a cell to empty it). " +
            "Angles are in ${input.settings.angle.label}, as set in SET UP."
    },
    action = "Solve",
    compute = { input ->
        val solutions = Triangle.solve(SIDES.map { input.optReal(it) }, ANGLES.map { input.optReal(it) }, input.settings.angle)
        FormResult(
            solutions.flatMapIndexed { i, s ->
                listOfNotNull(if (solutions.size > 1) Line.Heading("Triangle ${i + 1}") else null) +
                    "abc".mapIndexed { k, c -> item("$c", s.sides[k]) } +
                    "ABC".mapIndexed { k, c -> item("$c", s.angles[k]) } +
                    listOf(item("Area", s.area), item("Perimeter", s.perimeter))
            },
            message = if (solutions.size > 1) "Two triangles fit" else null,
        )
    },
)

/** Solves a triangle from three of its sides and angles, like the HP Prime's Triangle Solver. */
@Composable
fun TriangleScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Triangle", tabs, onBack, decimal = false)
}
