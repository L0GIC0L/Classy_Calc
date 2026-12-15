package com.l0gic0l.casiocalc.ui.inequality

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
        val pieces = Inequality.solve(COEFFICIENTS.take(degree(input) + 1).map { input.real(it) }, relation)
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
            },
            message = if (pieces.size > 1) "x can be in any of these" else null,
        )
    },
)

/** Polynomial inequalities of degree 2 to 4, like the fx-991EX's Inequality mode, with exact bounds. */
@Composable
fun InequalityScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Inequality", tabs, onBack, decimal = false)
}
