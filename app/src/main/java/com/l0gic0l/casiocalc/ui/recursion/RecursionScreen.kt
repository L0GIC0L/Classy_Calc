package com.l0gic0l.casiocalc.ui.recursion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Sequence
import com.l0gic0l.casiocalc.math.numeric.Sequences
import com.l0gic0l.casiocalc.math.numeric.Terms
import com.l0gic0l.casiocalc.math.parse.Parser
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.adaptive.EditorLayout
import com.l0gic0l.casiocalc.ui.adaptive.rememberEditSession
import com.l0gic0l.casiocalc.ui.calculus.ErrorCard
import com.l0gic0l.casiocalc.ui.components.EditorPanel
import com.l0gic0l.casiocalc.ui.components.NumberFieldsDialog
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.arriving
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.form.FitMath
import com.l0gic0l.casiocalc.ui.form.FormAnswer
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.ValueRow
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.math.spokenAs
import com.l0gic0l.casiocalc.ui.tools.Cascade
import com.l0gic0l.casiocalc.ui.tools.ChoiceCard
import com.l0gic0l.casiocalc.ui.tools.Curve
import com.l0gic0l.casiocalc.ui.tools.InView
import com.l0gic0l.casiocalc.ui.tools.MainButton
import com.l0gic0l.casiocalc.ui.tools.SideButton
import com.l0gic0l.casiocalc.ui.tools.ToolChart
import com.l0gic0l.casiocalc.ui.tools.ToolPage
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold
import com.l0gic0l.casiocalc.ui.tools.rememberTap
import kotlin.math.abs

/** What can be typed in for a sequence: its rule and its first term. The keys are where they are saved. */
private enum class Field(val key: String) { A_RULE("rec.a"), A_FIRST("rec.a0"), B_RULE("rec.b"), B_FIRST("rec.b0") }

private const val PAGE = 25

/** Tables and a chart of one or two sequences, which may be given by a rule for n or for the next term. */
@Composable
fun RecursionScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val session = rememberEditSession<Field>()
    val editing = session.current
    var rangeDialog by remember { mutableStateOf(false) }
    var table by remember { mutableStateOf<List<Terms>?>(null) }
    // What is wrong with the line being typed, and with the table that was asked for.
    var error by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf<String?>(null) }
    val formatter = vm.formatter()
    val tap = rememberTap()

    fun row(f: Field) = vm.formRows[f.key] ?: MathRow()
    fun recursive(name: String) = vm.formChoices["rec.$name.kind"] != 0
    fun sequence(name: String, rule: Field, first: Field) = Sequence(recursive(name), row(rule), row(first))
    val a = sequence("a", Field.A_RULE, Field.A_FIRST)
    val b = sequence("b", Field.B_RULE, Field.B_FIRST)
    val start = vm.formChoices["rec.from"] ?: 1
    val end = (vm.formChoices["rec.to"] ?: 10).coerceIn(start, start + 199)

    val input = remember(session.opened) { InputState(session.shown?.let(::row) ?: MathRow()) }

    fun changed() {
        table = null
        failed = null
        vm.scheduleSave()
    }

    fun commit() {
        val field = session.current ?: return
        val typed = input.row.copy()
        if (!typed.isEmpty) {
            try {
                Parser.parse(typed)
            } catch (e: CalcException) {
                error = e.kind.message
                return
            }
        }
        vm.formRows[field.key] = typed
        error = null
        changed()
        // A rule for the next term needs one to start from.
        when {
            field == Field.A_RULE && a.recursive && !typed.isEmpty -> session.open(Field.A_FIRST)
            field == Field.B_RULE && b.recursive && !typed.isEmpty -> session.open(Field.B_FIRST)
            else -> session.close()
        }
    }

    fun compute() {
        tap()
        session.close()
        table = null
        failed = null
        if (a.rule.isEmpty && b.rule.isEmpty) {
            failed = "Enter aₙ or bₙ first"
            return
        }
        try {
            table = Sequences.table(a, b, start..end, vm.memory, vm.settings)
        } catch (e: Exception) {
            failed = CalcViewModel.errorMessage(e)
        }
    }

    ToolScaffold("Recursion", onBack, typing = editing != null) { m ->
        EditorLayout(
            editing = editing != null,
            modifier = m,
            content = { cm ->
                ToolPage(cm) {
                    Cascade {
                        SequenceCards("a", a, editing, Field.A_RULE, Field.A_FIRST, start, onKind = { vm.formChoices["rec.a.kind"] = it; session.close(); changed() }) { session.open(it); error = null }
                        SequenceCards("b", b, editing, Field.B_RULE, Field.B_FIRST, start, onKind = { vm.formChoices["rec.b.kind"] = it; session.close(); changed() }) { session.open(it); error = null }
                        ValueRow(
                            "n", null, 0, 1, selected = false, spoken = "Range of n: $start to $end", hint = "first and last term",
                            other = { RollingText("$start … $end", style = MaterialTheme.typography.titleLarge) },
                        ) { session.close(); rangeDialog = true }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MainButton("Table", Icons.Default.TableRows, Modifier.weight(1f), onClick = ::compute)
                            SideButton("Clear") {
                                session.close()
                                Field.entries.forEach { vm.formRows.remove(it.key) }
                                changed()
                            }
                        }
                        failed?.let { ErrorCard(it) }
                        table?.let { terms ->
                            key(terms) {
                                Cascade {
                                    InView(terms) { SequenceChart(terms) }
                                    Sums(terms, formatter)
                                    TermRows(terms, formatter)
                                }
                            }
                        }
                    }
                }
            },
            editor = { shape, em ->
                session.shown?.let { field ->
                    Column(em) {
                        // The keys of the mode: n and the current terms.
                        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (tok in listOf(Tokens.SEQ_N, Tokens.SEQ_A, Tokens.SEQ_B)) {
                                val symbol = MathRow(listOf(TokenNode(tok)))
                                FilledTonalButton(onClick = { tap(); input.edit { insert(tok) } }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).semantics { contentDescription = RowText.linear(symbol) }) {
                                    MathView(symbol, fontSize = 18.sp)
                                }
                            }
                        }
                        val title = when (field) {
                            Field.A_RULE -> if (a.recursive) "aₙ₊₁ =" else "aₙ ="
                            Field.B_RULE -> if (b.recursive) "bₙ₊₁ =" else "bₙ ="
                            Field.A_FIRST -> "a at n = $start"
                            Field.B_FIRST -> "b at n = $start"
                        }
                        EditorPanel(
                            vm, title, input, onDone = ::commit, onCancel = { session.close(); error = null }, active = session.current != null,
                            shape = shape, modifier = Modifier.weight(1f), error = error, xVar = Tokens.SEQ_N,
                        )
                    }
                }
            },
        )
    }
    if (rangeDialog) {
        NumberFieldsDialog(
            "Range of n", listOf("Start", "End"), listOf(start.toDouble(), end.toDouble()), onDismiss = { rangeDialog = false }, perRow = 2,
            problem = { (from, to) ->
                when {
                    from % 1.0 != 0.0 || to % 1.0 != 0.0 || abs(from) > 1e6 -> "Both must be whole numbers, up to a million."
                    to < from -> "The end must not come before the start."
                    to - from > 199 -> "That is more than 200 terms."
                    else -> null
                }
            },
        ) { (from, to) ->
            vm.formChoices["rec.from"] = from.toInt()
            vm.formChoices["rec.to"] = to.toInt()
            changed()
        }
    }
}

/** How a sequence is given, its rule and, where that is for the next term, the first one. */
@Composable
private fun SequenceCards(name: String, s: Sequence, editing: Field?, rule: Field, first: Field, start: Int, onKind: (Int) -> Unit, onEdit: (Field) -> Unit) {
    val count = if (s.recursive) 3 else 2
    fun spoken(row: MathRow) = if (row.isEmpty) "empty" else RowText.linear(row)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Sequence $name")
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ChoiceCard(null, listOf("${name}ₙ = f(n)", "${name}ₙ₊₁ = f(${name}ₙ)"), if (s.recursive) 1 else 0, shape = stackShape(0, count), onSelect = onKind)
            val label = if (s.recursive) "${name}ₙ₊₁" else "${name}ₙ"
            ValueRow(label, s.rule, 1, count, editing == rule, "$label: ${spoken(s.rule)}", if (s.recursive) "the next term" else "every term") { onEdit(rule) }
            if (s.recursive) {
                val at = "${name} at n = $start"
                ValueRow(at, s.first, 2, count, editing == first, "$at: ${spoken(s.first)}", "0 when left empty") { onEdit(first) }
            }
        }
    }
}

private fun Value?.number(): Float = (this as? Value.Num)?.z?.takeIf { it.isReal }?.re?.toDouble()?.toFloat() ?: Float.NaN

/** The terms as points over n. */
@Composable
private fun SequenceChart(terms: List<Terms>) {
    if (terms.size < 2) return
    val scheme = MaterialTheme.colorScheme
    val curves = remember(terms) {
        // A step of room at either end, so the first and the last point are seen whole.
        fun line(term: (Terms) -> Value?) = (listOf(Float.NaN) + terms.map { term(it).number() } + Float.NaN).toFloatArray()
        listOf(line { it.a }, line { it.b })
    }.mapIndexedNotNull { i, v -> if (v.any { it.isFinite() }) Curve(if (i == 0) "aₙ" else "bₙ", v, if (i == 0) scheme.primary else scheme.tertiary, 2.dp, points = true) else null }
    val seen = curves.flatMap { c -> c.values.filter { it.isFinite() } }
    if (seen.isEmpty()) return
    // Zero is in sight unless all terms are far from it.
    var low = seen.min().toDouble()
    var high = seen.max().toDouble()
    if (low > 0 && low < high * 0.6) low = 0.0
    if (high < 0 && high > low * 0.6) high = 0.0
    val margin = (high - low).takeIf { it > 0 }?.times(0.09) ?: 1.0
    ToolChart(
        curves, terms.first().n - 1.0, terms.last().n + 1.0, low - margin, high + margin,
        "Chart of the terms from n = ${terms.first().n} to ${terms.last().n}", xStep = 1.0, caption = if (curves.size == 1) "${curves[0].name} over n" else "over n",
    )
}

/** What the terms add up to. */
@Composable
private fun Sums(terms: List<Terms>, formatter: Formatter) {
    val from = terms.first().n
    val to = terms.last().n
    fun tile(name: String, values: List<Value?>) = if (values.all { it == null }) null else Sequences.sum(values)?.let { Line.Item("Σ$name", it, "sum for n = $from … $to") }
    val items = remember(terms) { listOfNotNull(tile("aₙ", terms.map { it.a }), tile("bₙ", terms.map { it.b })) }
    if (items.isNotEmpty()) FormAnswer(FormResult(listOf(Line.Tiles(items))), formatter, decimal = false)
}

/** n and its terms, a page at a time as there can be 200. */
@Composable
private fun TermRows(terms: List<Terms>, formatter: Formatter) {
    val scheme = MaterialTheme.colorScheme
    var shown by remember(terms) { mutableIntStateOf(PAGE) }
    val rows = terms.take(shown)
    val showA = terms.any { it.a != null }
    val showB = terms.any { it.b != null }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            val heading = MaterialTheme.typography.titleSmall.copy(color = scheme.primary, fontWeight = FontWeight.Bold)
            Text("n", style = heading, modifier = Modifier.width(56.dp))
            if (showA) Text("aₙ", style = heading, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            if (showB) Text("bₙ", style = heading, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
        rows.forEachIndexed { i, t ->
            val a = t.a?.let { formatter.format(it) }
            val b = t.b?.let { formatter.format(it) }
            Surface(shape = stackShape(i, rows.size), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth().arriving(i).semantics(mergeDescendants = true) {}) {
                Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${t.n}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onSurfaceVariant, modifier = Modifier.width(56.dp))
                    for (value in listOf(a.takeIf { showA }, b.takeIf { showB })) {
                        if (value != null) FitMath(value, 20.sp, Modifier.weight(1f).padding(start = 8.dp).spokenAs(value))
                    }
                }
            }
        }
        if (shown < terms.size) {
            SideButton("Show more", Modifier.fillMaxWidth().padding(top = 6.dp), Icons.Default.ExpandMore) { shown += PAGE }
        }
    }
}
