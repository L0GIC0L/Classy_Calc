package com.l0gic0l.casiocalc.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.layout.LayoutEngine
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.adaptive.EditorLayout
import com.l0gic0l.casiocalc.ui.adaptive.rememberEditSession
import com.l0gic0l.casiocalc.ui.components.EditorPanel
import com.l0gic0l.casiocalc.ui.expressive.ChoiceMenu
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.Stack
import com.l0gic0l.casiocalc.ui.expressive.TabPages
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.math.MathCanvas
import com.l0gic0l.casiocalc.ui.math.rememberMathLayout
import com.l0gic0l.casiocalc.ui.math.rememberMathTextCache
import com.l0gic0l.casiocalc.ui.tools.Cascade
import com.l0gic0l.casiocalc.ui.tools.ChoiceCard
import com.l0gic0l.casiocalc.ui.tools.InView
import com.l0gic0l.casiocalc.ui.tools.MainButton
import com.l0gic0l.casiocalc.ui.tools.SideButton
import com.l0gic0l.casiocalc.ui.tools.ToolNote
import com.l0gic0l.casiocalc.ui.tools.ToolPage
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold
import com.l0gic0l.casiocalc.ui.tools.rememberTap
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Reads and writes a form's inputs in the view model, so they are saved between launches. */
class VmFormStore(private val vm: CalcViewModel) : FormStore {
    override fun value(key: String) = vm.formValues[key]
    override fun row(key: String) = vm.formRows[key]
    override fun choice(key: String) = vm.formChoices[key]
    override fun evaluate(row: MathRow): Value = vm.evaluateCell(row).getOrThrow()
    override val settings: Settings get() = vm.settings
}

/** How dates are shown in date fields and results: Tue 1 Dec 2026, in the language the phone uses now. */
val formDate: DateTimeFormatter get() = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault())

/**
 * A mode made of [tabs] of inputs and results. Tapping a row opens the calculator keypad to type its
 * value; EXE stores it and moves to the next row.
 * [decimal] shows inputs and results as decimals (0.95 rather than 19/20), for money, statistics
 * and measurements; otherwise exact values such as √2 stay exact, with S⇔D on each result.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(vm: CalcViewModel, title: String, tabs: List<FormTab>, onBack: () -> Unit, decimal: Boolean = true) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val current = tabIndex.coerceIn(0, tabs.lastIndex)
    val store = remember(vm) { VmFormStore(vm) }
    val input = FormInput(store)
    val fields = tabs[current].fields(input)
    val session = rememberEditSession<String>()
    val target = session.current
    var error by remember { mutableStateOf<String?>(null) }
    // The answer on each tab, until one of the inputs changes.
    val results = remember { mutableStateMapOf<Int, FormResult>() }
    val tap = rememberTap()
    var picking by remember { mutableStateOf<FormField?>(null) }
    val formatter = vm.formatter()
    val cellStyle = if (decimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO
    @Suppress("UNUSED_VARIABLE") val version = vm.memory.version

    fun field(key: String?) = fields.firstOrNull { it.key == key }

    fun changed() {
        results.clear()
        vm.scheduleSave()
    }

    fun calculate() {
        tap()
        session.close()
        val r = runForm(tabs[current], FormInput(store))
        r.updates.forEach { (f, v) -> vm.formValues[f.key] = v }
        if (r.updates.isNotEmpty()) changed()
        results[current] = r
    }

    // The row the editor starts from, and its revision, so EXE on an untouched value keeps every digit.
    val editing = remember(session.opened) {
        val f = field(session.shown)
        val initial = when {
            f == null -> MathRow()
            f.kind == FieldKind.NUMBER -> input.value(f)?.let { formatter.format(it, cellStyle) } ?: MathRow()
            else -> store.row(f.key) ?: f.defaultRow ?: MathRow()
        }
        InputState(initial).let { it to it.revision }
    }
    val editorInput = editing.first

    /** EXE moves on to the next field typed on the keypad; dates are picked, so they are skipped. */
    fun advance(f: FormField) {
        val next = fields.drop(fields.indexOf(f) + 1).firstOrNull { it.kind != FieldKind.DATE }
        if (next != null) session.open(next.key) else session.close()
    }

    /** Empties an optional field and puts any other back to its default. */
    fun clearField(f: FormField) {
        when {
            f.kind == FieldKind.NUMBER || f.kind == FieldKind.DATE -> vm.formValues.remove(f.key)
            // An empty row stored over the default row means "left empty".
            f.optional -> vm.formRows[f.key] = MathRow()
            else -> vm.formRows.remove(f.key)
        }
        changed()
    }

    /** Clear: every field of the tab back to its default (or empty), as when the mode was new. */
    fun clearAll() {
        session.close()
        error = null
        for (f in fields) {
            if (f.kind == FieldKind.NUMBER || f.kind == FieldKind.DATE) vm.formValues.remove(f.key) else vm.formRows.remove(f.key)
        }
        changed()
    }

    fun open(f: FormField) {
        error = null
        if (f.kind == FieldKind.DATE) {
            session.close()
            picking = f
        } else {
            session.open(f.key)
        }
    }

    fun commit() {
        val f = field(target) ?: return session.close()
        val row = editorInput.row
        if (editorInput.revision == editing.second && !row.isEmpty) {
            error = null
            advance(f)
            return
        }
        if (row.isEmpty) {
            if (!f.optional) {
                error = "Enter a value"
                return
            }
            clearField(f)
            error = null
            advance(f)
            return
        }
        val v = vm.evaluateCell(row).getOrElse {
            error = CalcViewModel.errorMessage(it)
            return
        }
        val problem = when (f.kind) {
            FieldKind.NUMBER, FieldKind.DATE -> when {
                v !is Value.Num -> ErrorKind.DIMENSION.message
                !v.z.isReal -> ErrorKind.NON_REAL.message
                else -> null
            }
            FieldKind.LIST -> if (v !is Value.Lst) "Enter a list" else null
            FieldKind.MATRIX -> if (v !is Value.Mat) "Enter a matrix" else null
        }
        if (problem != null) {
            error = problem
            return
        }
        if (f.kind == FieldKind.NUMBER) vm.formValues[f.key] = v else vm.formRows[f.key] = row.copy()
        error = null
        changed()
        advance(f)
    }

    /** Everything on one tab: its picture, choices, inputs, button and answer. */
    @Composable
    fun Page(index: Int) {
        val tab = tabs[index]
        val choices = tab.choices(input)
        val unknown = tab.answer(input)
        ToolPage(Modifier) {
            Cascade {
                tab.header?.invoke(input)
                if (choices.isNotEmpty()) {
                    Stack(choices) { c, shape ->
                        ChoiceItem(c, input.choice(c), shape) { i ->
                            vm.formChoices[c.key] = i
                            session.close()
                            changed()
                        }
                    }
                }
                for ((group, members) in grouped(tab.fields(input))) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (group != null) SectionTitle(group)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            members.forEachIndexed { i, f ->
                                FieldItem(
                                    field = f,
                                    shown = when (f.kind) {
                                        FieldKind.NUMBER -> input.value(f)?.let { formatter.format(it, cellStyle) }
                                        FieldKind.DATE -> null
                                        else -> input.rowOf(f)
                                    },
                                    date = if (f.kind == FieldKind.DATE) input.date(f) else null,
                                    selected = target == f.key || picking == f,
                                    unknown = unknown == f,
                                    index = i,
                                    count = members.size,
                                    onClick = { open(f) },
                                    onClear = { clearField(f) },
                                )
                            }
                        }
                    }
                }
                tab.note(input)?.let { ToolNote(it) }
                if (tab.action != null && !tab.live) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MainButton(tab.action, Icons.Default.PlayArrow, Modifier.weight(1f), onClick = ::calculate)
                        SideButton("Clear", onClick = ::clearAll)
                    }
                }
                val shown = if (tab.live) runForm(tab, input) else results[index]
                shown?.takeIf { it.message != null || it.lines.isNotEmpty() }?.let { r ->
                    if (tab.live) FormAnswer(r, formatter, decimal) else InView(r) { FormAnswer(r, formatter, decimal) }
                }
            }
        }
    }

    ToolScaffold(title, onBack, typing = target != null) { m ->
        EditorLayout(
            editing = target != null,
            modifier = m,
            content = { cm ->
                Column(cm) {
                    if (tabs.size > 1) {
                        FormTabs(tabs, current) { i ->
                            tabIndex = i
                            session.close()
                            error = null
                        }
                        TabPages(current, Modifier.weight(1f)) { Page(it) }
                    } else {
                        Page(0)
                    }
                }
            },
            editor = { shape, em ->
                field(session.shown)?.let { f ->
                    EditorPanel(
                        vm, f.description, editorInput, onDone = ::commit, onCancel = { session.close(); error = null },
                        shape = shape, modifier = em, error = error, active = session.current != null,
                    )
                }
            },
        )
    }

    picking?.let { f ->
        DateDialog(input.date(f), onDismiss = { picking = null }) { day ->
            vm.formValues[f.key] = Value.of(day.toEpochDay())
            picking = null
            changed()
        }
    }
}

/** Fields side by side in the list keep together while their group is the same. */
private fun grouped(fields: List<FormField>): List<Pair<String?, List<FormField>>> {
    val out = ArrayList<Pair<String?, List<FormField>>>()
    for (f in fields) {
        val last = out.lastOrNull()
        if (last != null && last.first == f.group) out[out.lastIndex] = last.first to last.second + f else out += f.group to listOf(f)
    }
    return out
}

@Composable
private fun FormTabs(tabs: List<FormTab>, selected: Int, onSelect: (Int) -> Unit) {
    if (tabs.size > 3) {
        PrimaryScrollableTabRow(selectedTabIndex = selected, edgePadding = 8.dp) {
            tabs.forEachIndexed { i, t -> Tab(selected = selected == i, onClick = { onSelect(i) }, text = { Text(t.title, maxLines = 1) }) }
        }
    } else {
        PrimaryTabRow(selectedTabIndex = selected) {
            tabs.forEachIndexed { i, t ->
                Tab(
                    selected = selected == i,
                    onClick = { onSelect(i) },
                    text = { Text(t.title, maxLines = 1) },
                    icon = t.icon?.let { { Icon(it, contentDescription = null) } },
                )
            }
        }
    }
}

@Composable
private fun ChoiceItem(choice: FormChoice, selected: Int, shape: Shape, onSelect: (Int) -> Unit) {
    // A few short options stand side by side; anything longer is a menu.
    if (choice.options.size <= 5 && choice.options.sumOf { it.length } <= 32) ChoiceCard(choice.label, choice.options, selected, perRow = 5, shape = shape, onSelect = onSelect)
    else ChoiceMenu(choice.label, choice.options, selected, shape, onSelect = onSelect)
}

@Composable
private fun FieldItem(
    field: FormField,
    shown: MathRow?,
    date: LocalDate?,
    selected: Boolean,
    unknown: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    val value = date?.format(formDate) ?: shown?.let { RowText.linear(it) } ?: "empty"
    ValueRow(
        field.label, shown, index, count, selected, "${field.description}: $value", field.hint, unknown,
        onLongClick = onClear, longClickLabel = if (field.optional) "Empty" else "Reset",
        other = date?.let { day ->
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp).size(20.dp))
                    Text(day.format(formDate), style = MaterialTheme.typography.titleMedium)
                }
            }
        },
        onClick = onClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(shapes = ButtonDefaults.shapes(), onClick = {
                state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L))) } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    ) { DatePicker(state) }
}

/**
 * Natural display that shrinks to fit the width it is given, down to [minScale] of [fontSize],
 * as a calculator's display does with a long answer; past that it is cut off at the start. It stands
 * at the right, or on the left with [fromStart].
 */
@Composable
fun FitMath(row: MathRow, fontSize: TextUnit, modifier: Modifier = Modifier, minScale: Float = 0.5f, fromStart: Boolean = false) {
    val cache = rememberMathTextCache()
    val layout = rememberMathLayout(row, fontSize, cache = cache)
    // On the left it lines up with the text over it, so the layout's own border goes outside.
    val border = if (fromStart) with(LocalDensity.current) { (fontSize.toPx() * LayoutEngine.MARGIN).toInt() } else null
    val policy = remember(layout, minScale, border) { FitPolicy(ceil(layout.width).toInt(), ceil(layout.height).toInt(), minScale, border) }
    Layout(content = { MathCanvas(layout, cache) }, modifier = modifier.clipToBounds(), measurePolicy = policy)
}

/**
 * Scales the maths down to the width available. The size is worked out from the maths' own size,
 * not by measuring, so rows that size themselves to their tallest item (tiles side by side) get
 * the true height.
 */
private class FitPolicy(private val width: Int, private val height: Int, private val minScale: Float, private val border: Int?) : MeasurePolicy {
    private fun scale(maxWidth: Int) =
        if (maxWidth != Constraints.Infinity && width > maxWidth) (maxWidth.toFloat() / width).coerceAtLeast(minScale) else 1f

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val p = measurables.first().measure(Constraints())
        val s = scale(constraints.maxWidth)
        val w = (width * s).roundToInt()
        val h = (height * s).roundToInt()
        val outW = w.coerceIn(constraints.minWidth, constraints.maxWidth)
        val outH = h.coerceIn(constraints.minHeight, constraints.maxHeight)
        return layout(outW, outH) {
            // Centred vertically.
            p.placeWithLayer(if (border != null) -(border * s).toInt() else outW - w, (outH - h) / 2) {
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = (width * minScale).roundToInt()
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = width
    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = (height * scale(width)).roundToInt()
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = (height * scale(width)).roundToInt()
}
