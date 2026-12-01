package com.l0gic0l.casiocalc.ui.form

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.adaptive.EditorLayout
import com.l0gic0l.casiocalc.ui.adaptive.rememberEditSession
import com.l0gic0l.casiocalc.ui.components.EditorPanel
import com.l0gic0l.casiocalc.ui.components.appBarInsets
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.math.MathView

/** Reads and writes a form's inputs in the view model, so they are saved between launches. */
class VmFormStore(private val vm: CalcViewModel) : FormStore {
    override fun value(key: String) = vm.formValues[key]
    override fun row(key: String) = vm.formRows[key]
    override fun choice(key: String) = vm.formChoices[key]
    override fun evaluate(row: MathRow): Value = vm.evaluateCell(row).getOrThrow()
    override val settings: Settings get() = vm.settings
}

/**
 * A mode made of [tabs] of inputs and results. Tapping a cell opens the calculator keypad to type
 * its value; EXE stores it and moves to the next cell. [decimal] shows inputs and results as
 * decimals (0.95 rather than 19/20), for money, statistics and measurements; otherwise exact
 * values such as √2 stay exact, with S⇔D on each result.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(vm: CalcViewModel, title: String, tabs: List<FormTab>, onBack: () -> Unit, decimal: Boolean = true) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val tab = tabs[tabIndex.coerceIn(0, tabs.lastIndex)]
    val store = remember(vm) { VmFormStore(vm) }
    val input = FormInput(store)
    val choices = tab.choices(input)
    val fields = tab.fields(input)
    val session = rememberEditSession<String>()
    val target = session.current
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember(tabIndex) { mutableStateOf<FormResult?>(null) }
    val formatter = vm.formatter()
    val cellStyle = if (decimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO
    @Suppress("UNUSED_VARIABLE") val version = vm.memory.version

    fun field(key: String?) = fields.firstOrNull { it.key == key }

    fun apply(r: FormResult) {
        r.updates.forEach { (f, v) -> vm.formValues[f.key] = v }
        if (r.updates.isNotEmpty()) vm.scheduleSave()
        result = r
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

    fun advance(f: FormField) {
        val i = fields.indexOf(f)
        if (i >= 0 && i + 1 < fields.size) session.open(fields[i + 1].key) else session.close()
    }

    /** Empties an optional field and puts any other back to its default. */
    fun clearField(f: FormField) {
        when {
            f.kind == FieldKind.NUMBER -> vm.formValues.remove(f.key)
            // An empty row stored over the default row means "left empty".
            f.optional -> vm.formRows[f.key] = MathRow()
            else -> vm.formRows.remove(f.key)
        }
        result = null
        vm.scheduleSave()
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
            FieldKind.NUMBER -> when {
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
        result = null
        vm.scheduleSave()
        advance(f)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                windowInsets = appBarInsets,
                title = { Text(title) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        EditorLayout(
            editing = target != null,
            modifier = Modifier.padding(padding),
            content = { m ->
                Column(m) {
                    if (tabs.size > 1) {
                        val onTab = { i: Int -> tabIndex = i; session.close(); error = null }
                        if (tabs.size > 3) {
                            PrimaryScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 8.dp) {
                                tabs.forEachIndexed { i, t -> Tab(selected = tabIndex == i, onClick = { onTab(i) }, text = { Text(t.title, maxLines = 1) }) }
                            }
                        } else {
                            PrimaryTabRow(selectedTabIndex = tabIndex) {
                                tabs.forEachIndexed { i, t -> Tab(selected = tabIndex == i, onClick = { onTab(i) }, text = { Text(t.title, maxLines = 1) }) }
                            }
                        }
                    }
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        tab.header?.invoke()
                        for (c in choices) {
                            ChoiceRow(c, input.choice(c)) { i ->
                                vm.formChoices[c.key] = i
                                result = null
                                session.close()
                                vm.scheduleSave()
                            }
                        }
                        for (f in fields) {
                            FieldRow(
                                field = f,
                                row = when {
                                    f.kind == FieldKind.NUMBER -> input.value(f)?.let { formatter.format(it, cellStyle) }
                                    else -> input.rowOf(f)
                                },
                                selected = target == f.key,
                                onClick = { session.open(f.key); error = null },
                                onClear = { clearField(f) },
                                onSolve = { apply(runForm(tab, FormInput(store, solveFor = f))) },
                            )
                        }
                        tab.note(input)?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (tab.action != null && !tab.live) {
                            Button(onClick = { session.close(); apply(runForm(tab, FormInput(store))) }) { Text(tab.action) }
                        }
                        val shown = if (tab.live) runForm(tab, input) else result
                        shown?.takeIf { it.message != null || it.lines.isNotEmpty() }?.let { r ->
                            if (tab.live) ResultCard(r, formatter, decimal) else key(r) {
                                // Each new result fades in.
                                val appear = remember { MutableTransitionState(false).apply { targetState = true } }
                                AnimatedVisibility(appear, enter = fadeIn() + expandVertically()) { ResultCard(r, formatter, decimal) }
                            }
                        }
                    }
                }
            },
            editor = { shape, m ->
                field(session.shown)?.let { f ->
                    EditorPanel(
                        vm, f.description, editorInput, onDone = ::commit, onCancel = { session.close(); error = null },
                        shape = shape, modifier = m, error = error, active = session.current != null,
                    )
                }
            },
        )
    }
}

@Composable
private fun ChoiceRow(choice: FormChoice, selected: Int, onSelect: (Int) -> Unit) {
    val segmented = choice.options.size <= 4 && choice.options.sumOf { it.length } <= 24
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(choice.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(96.dp))
        if (segmented) {
            SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                choice.options.forEachIndexed { i, o ->
                    SegmentedButton(
                        selected = selected == i,
                        onClick = { onSelect(i) },
                        shape = SegmentedButtonDefaults.itemShape(i, choice.options.size),
                        icon = {},
                    ) { Text(o, maxLines = 1) }
                }
            }
        } else {
            var open by remember { mutableStateOf(false) }
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(choice.options[selected], modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    choice.options.forEachIndexed { i, o ->
                        DropdownMenuItem(text = { Text(o) }, onClick = { open = false; onSelect(i) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FieldRow(field: FormField, row: MathRow?, selected: Boolean, onClick: () -> Unit, onClear: () -> Unit, onSolve: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(field.label, fontSize = 18.sp, maxLines = 2, modifier = Modifier.width(96.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (selected) scheme.primaryContainer else scheme.surfaceContainerLow,
            border = BorderStroke(1.dp, if (selected) scheme.primary else scheme.outlineVariant),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .semantics {
                    contentDescription = "${field.description}: " + (row?.let { RowText.linear(it) } ?: "empty")
                }
                .combinedClickable(onClick = onClick, onLongClick = onClear),
        ) {
            Box(Modifier.padding(horizontal = 8.dp).horizontalScroll(rememberScrollState()), contentAlignment = Alignment.CenterEnd) {
                if (row != null) MathView(row, fontSize = 18.sp)
            }
        }
        if (field.solvable) {
            FilledTonalButton(onClick = onSolve, modifier = Modifier.padding(start = 6.dp)) { Text("Solve") }
        }
    }
}

@Composable
private fun ResultCard(r: FormResult, formatter: Formatter, alwaysDecimal: Boolean) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            r.message?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            for (line in r.lines) {
                when (line) {
                    is Line.Heading -> Text(line.text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
                    is Line.Text -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Label(line.label, null)
                        Text(line.text, fontSize = 20.sp)
                    }
                    is Line.Parts -> Row(
                        Modifier.horizontalScroll(rememberScrollState()).clearAndSetSemantics {
                            contentDescription = line.parts.joinToString("") { p -> if (p is Value) RowText.linear(formatter.format(p)) else p.toString() }
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (p in line.parts) {
                            if (p is Value) MathView(remember(p, formatter) { formatter.format(p) }, fontSize = 22.sp)
                            else Text(p.toString(), fontSize = 22.sp)
                        }
                    }
                    is Line.Item -> {
                        var decimal by remember(line.value) { mutableStateOf(alwaysDecimal) }
                        val row = remember(line.value, decimal, formatter) {
                            formatter.format(line.value, if (decimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Label(line.label, line.caption)
                            Row(
                                Modifier.weight(1f).horizontalScroll(rememberScrollState())
                                    .semantics { contentDescription = "${line.label} = ${RowText.linear(row)}" },
                            ) { MathView(row, fontSize = 22.sp) }
                            if (!alwaysDecimal && formatter.hasAlternateForm(line.value) && line.value is Value.Num) {
                                TextButton(onClick = { decimal = !decimal }) { Text("S⇔D") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String, caption: String?) {
    // A fixed column, so the values line up under one another.
    Column(Modifier.width(120.dp).padding(end = 8.dp)) {
        Text(if (text.isEmpty()) "" else "$text =", fontSize = 18.sp)
        if (caption != null) {
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
