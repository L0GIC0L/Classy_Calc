package com.l0gic0l.casiocalc.ui.equation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.Calculator
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.eval.Evaluator
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Equations
import com.l0gic0l.casiocalc.math.numeric.Numeric
import com.l0gic0l.casiocalc.math.parse.Expr
import com.l0gic0l.casiocalc.math.parse.Parser
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.adaptive.EditorLayout
import com.l0gic0l.casiocalc.ui.adaptive.rememberEditSession
import com.l0gic0l.casiocalc.ui.calculus.ProblemCard
import com.l0gic0l.casiocalc.ui.components.CellPlace
import com.l0gic0l.casiocalc.ui.components.EditorPanel
import com.l0gic0l.casiocalc.ui.components.HeaderCell
import com.l0gic0l.casiocalc.ui.components.ValueCell
import com.l0gic0l.casiocalc.ui.form.FormAnswer
import com.l0gic0l.casiocalc.ui.form.FormProblem
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.ValueRow
import com.l0gic0l.casiocalc.ui.form.coefficientOf
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.form.polynomialParts
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.tools.Cascade
import com.l0gic0l.casiocalc.ui.tools.ChoiceCard
import com.l0gic0l.casiocalc.ui.tools.InView
import com.l0gic0l.casiocalc.ui.tools.MainButton
import com.l0gic0l.casiocalc.ui.tools.StepperCard
import com.l0gic0l.casiocalc.ui.expressive.TabPages
import com.l0gic0l.casiocalc.ui.tools.ToolNote
import com.l0gic0l.casiocalc.ui.tools.ToolPage
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold
import com.l0gic0l.casiocalc.ui.tools.rememberTap
import com.l0gic0l.casiocalc.ui.tools.sampled
import kotlin.math.abs
import kotlin.math.max

private sealed class Target {
    data class Sim(val index: Int) : Target()
    data class Poly(val index: Int) : Target()
    data object Equation : Target()
    data class Variable(val name: String) : Target()
}

private const val SUBSCRIPTS = "₀₁₂₃₄₅₆₇₈₉"
private fun sub(n: Int) = n.toString().map { SUBSCRIPTS[it - '0'] }.joinToString("")

/** What a variable is called on screen. */
private fun shownName(name: String) = if (name == "theta") "θ" else name

private class Page(val title: String, val icon: ImageVector)

private val pages = listOf(
    Page("Simultaneous", Icons.Default.GridView),
    Page("Polynomial", Icons.Default.Functions),
    Page("Solver", Icons.Default.Calculate),
)

/** Simultaneous equations, roots of polynomials, and a solver for any one variable of an equation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquationScreen(vm: CalcViewModel, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val session = rememberEditSession<Target>()
    val target = session.current
    var error by remember { mutableStateOf<String?>(null) }
    // The answer on each tab, until one of the inputs changes.
    val answers = remember { mutableStateMapOf<Int, FormResult>() }
    val formatter = vm.formatter()

    val input = remember(session.opened) {
        val initial = when (val t = session.shown) {
            is Target.Sim -> formatter.format(vm.simCoefficients[t.index])
            is Target.Poly -> formatter.format(vm.polyCoefficients[t.index])
            Target.Equation -> vm.solverEquation
            is Target.Variable -> formatter.format(vm.memory.getVar(t.name))
            null -> MathRow()
        }
        InputState(initial)
    }

    fun commit() {
        val t = target ?: return
        if (t == Target.Equation) {
            vm.solverEquation = input.row.copy()
            vm.scheduleSave()
            session.close()
            answers.clear()
            return
        }
        val result = vm.evaluateCell(input.row)
        val v = result.getOrNull()
        if (v !is Value.Num) {
            error = result.exceptionOrNull()?.let { CalcViewModel.errorMessage(it) } ?: ErrorKind.DIMENSION.message
            return
        }
        error = null
        answers.clear()
        when (t) {
            is Target.Sim -> {
                vm.simCoefficients[t.index] = v
                val n = vm.simUnknowns
                val r = t.index / 7
                val c = t.index % 7
                when {
                    c < n -> session.open(Target.Sim(r * 7 + c + 1))
                    r + 1 < n -> session.open(Target.Sim((r + 1) * 7))
                    else -> session.close()
                }
            }
            is Target.Poly -> {
                vm.polyCoefficients[t.index] = v
                if (t.index < vm.polyDegree) session.open(Target.Poly(t.index + 1)) else session.close()
            }
            is Target.Variable -> {
                vm.memory.setVar(t.name, v)
                session.close()
            }
            Target.Equation -> {}
        }
        vm.scheduleSave()
    }

    ToolScaffold("Equation", onBack, typing = target != null) { m ->
        EditorLayout(
            editing = target != null,
            modifier = m,
            content = { cm ->
                Column(cm) {
                    PrimaryTabRow(selectedTabIndex = tab) {
                        pages.forEachIndexed { i, p ->
                            Tab(selected = tab == i, onClick = { tab = i; session.close() }, text = { Text(p.title, maxLines = 1) }, icon = { Icon(p.icon, contentDescription = null) })
                        }
                    }
                    TabPages(tab, Modifier.weight(1f)) { page ->
                        ToolPage(Modifier) {
                            Cascade {
                                val select: (Target) -> Unit = { session.open(it); error = null }
                                fun answer(r: FormResult) {
                                    session.close()
                                    answers[page] = r
                                }
                                when (page) {
                                    0 -> Simultaneous(vm, target, select, onChange = { session.close(); answers.clear() }) { answer(solveSimultaneous(vm)) }
                                    1 -> Polynomial(vm, target, select, onChange = { session.close(); answers.clear() }) { answer(solvePolynomial(vm)) }
                                    else -> Solver(vm, target, select) { name -> answer(solveEquation(vm, name)) }
                                }
                                answers[page]?.let { r -> InView(r) { FormAnswer(r, formatter, decimal = false) } }
                            }
                        }
                    }
                }
            },
            editor = { shape, em ->
                session.shown?.let { t ->
                    val title = when (t) {
                        is Target.Sim -> "Row ${t.index / 7 + 1}, " + if (t.index % 7 == vm.simUnknowns) "b" else "a${sub(t.index % 7 + 1)}"
                        is Target.Poly -> "Coefficient ${'a' + t.index}"
                        Target.Equation -> "Equation (use = between the sides)"
                        is Target.Variable -> "Value of ${shownName(t.name)}"
                    }
                    EditorPanel(vm, title, input, onDone = ::commit, onCancel = { session.close(); error = null }, shape = shape, modifier = em, error = error, active = session.current != null)
                }
            },
        )
    }
}

@Composable
private fun Solve(enabled: Boolean = true, onSolve: () -> Unit) {
    val tap = rememberTap()
    MainButton("Solve", Icons.Default.PlayArrow, enabled = enabled) { tap(); onSolve() }
}

@Composable
private fun Simultaneous(vm: CalcViewModel, target: Target?, onSelect: (Target) -> Unit, onChange: () -> Unit, onSolve: () -> Unit) {
    val n = vm.simUnknowns
    val formatter = vm.formatter()
    StepperCard("Unknowns", n, 2..6, { vm.simUnknowns = it; vm.scheduleSave(); onChange() }, below = {
        Text(
            "a₁x₁ + a₂x₂" + (if (n > 3) " + …" else "") + (if (n > 2) " + a${sub(n)}x${sub(n)}" else "") + " = b",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    })
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // The columns fill the page, or scroll sideways where there are too many for that.
        val width = (maxWidth / (n + 1)).coerceAtLeast(84.dp)
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            Row {
                for (c in 0 until n) HeaderCell("a${sub(c + 1)}", width)
                HeaderCell("b", width)
            }
            for (r in 0 until n) {
                Row {
                    for (c in 0..n) {
                        val cell = Target.Sim(r * 7 + c)
                        ValueCell(
                            vm.simCoefficients[cell.index], formatter, target == cell, width, height = 56.dp, description = "Row ${r + 1} " + if (c == n) "b" else "a${c + 1}",
                            place = CellPlace(r, c, n, n + 1), accent = c == n, onClick = { onSelect(cell) },
                        )
                    }
                }
            }
        }
    }
    Solve(onSolve = onSolve)
}

private fun realCoefficients(vm: CalcViewModel): List<Real>? {
    val all = (0..vm.polyDegree).map { (vm.polyCoefficients[it] as? Value.Num)?.z ?: Complex.ZERO }
    return if (all.all { it.isReal }) all.map { it.re } else null
}

@Composable
private fun Polynomial(vm: CalcViewModel, target: Target?, onSelect: (Target) -> Unit, onChange: () -> Unit, onSolve: () -> Unit) {
    val d = vm.polyDegree
    val formatter = vm.formatter()
    realCoefficients(vm)?.let { FormProblem("Find x where", polynomialParts(it) + " = 0", formatter) }
    StepperCard("Degree", d, 2..6, { vm.polyDegree = it; vm.scheduleSave(); onChange() })
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0..d) {
            val shown = formatter.format(vm.polyCoefficients[i])
            ValueRow("${'a' + i}", shown, i, d + 1, target == Target.Poly(i), "Coefficient ${'a' + i}: ${RowText.linear(shown)}", coefficientOf(d - i)) { onSelect(Target.Poly(i)) }
        }
    }
    Solve(onSolve = onSolve)
}

@Composable
private fun Solver(vm: CalcViewModel, target: Target?, onSelect: (Target) -> Unit, onSolve: (String) -> Unit) {
    val eq = vm.solverEquation
    val formatter = vm.formatter()
    val variables = remember(eq) { variablesIn(eq) }
    var solveFor by rememberSaveable(variables) { mutableStateOf(variables.firstOrNull { it == "X" } ?: variables.firstOrNull() ?: "X") }
    @Suppress("UNUSED_VARIABLE") val version = vm.memory.version
    ProblemCard("Equation", eq, target == Target.Equation, if (eq.isEmpty) "empty" else RowText.linear(eq)) { onSelect(Target.Equation) }
    if (eq.isEmpty) ToolNote("Tap the card to type an equation such as X² = 2X + 3. Any letters can stand in it.")
    if (variables.size > 1) ChoiceCard("Solve for", variables.map(::shownName), variables.indexOf(solveFor).coerceAtLeast(0), perRow = 6) { solveFor = variables[it] }
    if (variables.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            variables.forEachIndexed { i, name ->
                val shown = formatter.format(vm.memory.getVar(name))
                ValueRow(
                    shownName(name), shown, i, variables.size, target == Target.Variable(name), "Value of ${shownName(name)}: ${RowText.linear(shown)}",
                    hint = if (name == solveFor) "the search starts here" else "stored value", unknown = name == solveFor,
                ) { onSelect(Target.Variable(name)) }
            }
        }
    }
    Solve(enabled = !eq.isEmpty) { onSolve(solveFor) }
}

/** Runs a solve, turning what goes wrong into a message as the calculator shows it. */
private fun solving(solve: () -> FormResult): FormResult = try {
    solve()
} catch (e: Exception) {
    FormResult(message = CalcViewModel.errorMessage(e), error = true)
}

private fun solveSimultaneous(vm: CalcViewModel): FormResult = solving {
    val n = vm.simUnknowns
    val cells = List(n) { r -> List(n + 1) { c -> (vm.simCoefficients[r * 7 + c] as? Value.Num)?.z ?: Complex.ZERO } }
    val solved = Equations.solveLinear(Value.Mat.build(n, n + 1) { r, c -> cells[r][c] })
    // Two equations in two unknowns are two lines.
    fun lines(at: Pair<Double, Double>?): List<Line> {
        if (n != 2 || cells.flatten().any { !it.isReal }) return emptyList()
        val rows = cells.map { row -> row.map { it.re.toDouble() } }
        return if (rows.any { it[0] == 0.0 && it[1] == 0.0 }) emptyList() else listOf(Line.Figure { LinesPicture(rows, at) })
    }
    when (solved) {
        is Equations.LinearResult.Unique -> {
            val items = solved.values.mapIndexed { i, z -> Line.Item("x${sub(i + 1)}", Value.Num(z)) }
            FormResult(items.chunked(2).map { Line.Tiles(it) } + lines(solved.values.takeIf { v -> v.all { it.isReal } }?.let { it[0].re.toDouble() to it[1].re.toDouble() }))
        }
        Equations.LinearResult.Infinite -> FormResult(listOf(Line.Parts(listOf("Infinitely many solutions"))) + lines(null))
        Equations.LinearResult.NoSolution -> FormResult(listOf(Line.Parts(listOf("No solution"))) + lines(null))
    }
}

private fun solvePolynomial(vm: CalcViewModel): FormResult = solving {
    val coefficients = realCoefficients(vm) ?: return@solving FormResult(message = "Coefficients must be real", error = true)
    if (coefficients[0].isZero) return@solving FormResult(message = "Coefficient a must not be 0", error = true)
    val roots = Equations.polynomialRoots(coefficients).mapIndexed { i, z -> z to Line.Item("x${sub(i + 1)}", Value.Num(z)) }
    val (real, complex) = roots.partition { it.first.isReal }
    FormResult(
        real.map { it.second }.chunked(2).map { Line.Tiles(it) } + complex.map { it.second } +
            Line.Figure { RootsPicture(coefficients.map { it.toDouble() }, real.map { it.first.re.toDouble() }) },
    )
}

private fun variablesIn(row: MathRow): List<String> = runCatching {
    val names = LinkedHashSet<String>()
    Parser.parse(row).walk { if (it is Expr.Var) names += it.name }
    names.toList()
}.getOrDefault(emptyList())

private fun solveEquation(vm: CalcViewModel, name: String): FormResult = solving {
    val expr = Parser.parse(vm.solverEquation)
    val (lhs, rhs) = if (expr is Expr.Binary && expr.op == "=") expr.l to expr.r else expr to Expr.Num(Real.ZERO)
    val ev: Evaluator = Calculator.evaluator(expr, vm.memory, vm.settings)
    val guess = (vm.memory.getVar(name) as? Value.Num)?.z?.re?.toDouble() ?: 0.0
    val left = { x: Double -> ev.evalReal(lhs, name, x) }
    val right = { x: Double -> ev.evalReal(rhs, name, x) }
    val root = Numeric.solve({ x -> left(x) - right(x) }, guess)
    vm.memory.setVar(name, Value.of(Real.Approx(root)))
    // The curves are worked out now, with the values the other letters have now.
    val half = max(2.0, abs(root))
    fun curve(side: (Double) -> Double) = sampled(root - half, root + half, 161) { x -> runCatching { side(x) }.getOrDefault(Double.NaN) }
    val sides = curve(left) to curve(right)
    FormResult(
        listOf(
            Line.Tiles(listOf(item(shownName(name), root))),
            item("Lft", left(root), "the left side there"),
            item("Rgt", right(root), "the right side there"),
            Line.Figure { SidesPicture(shownName(name), root - half, root + half, sides.first, sides.second, root) },
        ),
    )
}
