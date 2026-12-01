package com.l0gic0l.casiocalc.ui.inequality

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Inequality
import com.l0gic0l.casiocalc.math.numeric.Inequality.Piece
import com.l0gic0l.casiocalc.math.numeric.Inequality.Relation
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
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

private val tab = FormTab(
    title = "Inequality",
    choices = { listOf(DEGREE, RELATION) },
    fields = { input -> COEFFICIENTS.take(input.choice(DEGREE) + 3) },
    note = { input ->
        val d = input.choice(DEGREE) + 2
        (0..d).joinToString(" + ") { "${'a' + it}${powers[d - it]}" } + " " + Relation.entries[input.choice(RELATION)].symbol + " 0"
    },
    action = "Solve",
    compute = { input ->
        val d = input.choice(DEGREE) + 2
        val relation = Relation.entries[input.choice(RELATION)]
        val pieces = Inequality.solve(COEFFICIENTS.take(d + 1).map { input.real(it) }, relation)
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
        )
    },
)

/** Polynomial inequalities of degree 2 to 4, like the fx-991EX's Inequality mode, with exact bounds. */
@Composable
fun InequalityScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Inequality", tabs, onBack, decimal = false)
}
