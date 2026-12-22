package com.l0gic0l.casiocalc.ui.form

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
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
import com.l0gic0l.casiocalc.ui.calculus.Appearing
import com.l0gic0l.casiocalc.ui.calculus.ErrorCard
import com.l0gic0l.casiocalc.ui.calculus.ResultCard
import com.l0gic0l.casiocalc.ui.components.EditorPanel
import com.l0gic0l.casiocalc.ui.components.appBarInsets
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.math.MathCanvas
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.math.rememberMathLayout
import com.l0gic0l.casiocalc.ui.math.rememberMathTextCache
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.theme.LocalCorners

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
 * A mode made of [tabs] of inputs and results, laid out like the Settings screen. Tapping a row
 * opens the calculator keypad to type its value; EXE stores it and moves to the next row.
 * [decimal] shows inputs and results as decimals (0.95 rather than 19/20), for money, statistics
 * and measurements; otherwise exact values such as √2 stay exact, with S⇔D on each result.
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
    val answer = tab.answer(input)
    val session = rememberEditSession<String>()
    val target = session.current
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember(tabIndex) { mutableStateOf<FormResult?>(null) }
    var picking by remember { mutableStateOf<FormField?>(null) }
    val formatter = vm.formatter()
    val cellStyle = if (decimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO
    @Suppress("UNUSED_VARIABLE") val version = vm.memory.version

    fun field(key: String?) = fields.firstOrNull { it.key == key }

    fun changed() {
        result = null
        vm.scheduleSave()
    }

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
                        FormTabs(tabs, tabIndex) { i ->
                            tabIndex = i
                            session.close()
                            error = null
                        }
                    }
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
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
                        for ((group, members) in grouped(fields)) {
                            if (group != null) SectionTitle(group)
                            Stack(members) { f, shape ->
                                FieldItem(
                                    field = f,
                                    shown = when (f.kind) {
                                        FieldKind.NUMBER -> input.value(f)?.let { formatter.format(it, cellStyle) }
                                        FieldKind.DATE -> null
                                        else -> input.rowOf(f)
                                    },
                                    date = if (f.kind == FieldKind.DATE) input.date(f) else null,
                                    selected = target == f.key || picking == f,
                                    unknown = answer == f,
                                    shape = shape,
                                    onClick = { open(f) },
                                    onClear = { clearField(f) },
                                )
                            }
                        }
                        tab.note(input)?.let { Note(it) }
                        if (tab.action != null && !tab.live) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Button(onClick = { session.close(); apply(runForm(tab, FormInput(store))) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(tab.action, modifier = Modifier.padding(start = 6.dp))
                                }
                                if (fields.isNotEmpty()) OutlinedButton(onClick = ::clearAll) { Text("Clear") }
                            }
                        }
                        val shown = if (tab.live) runForm(tab, input) else result
                        shown?.takeIf { it.message != null || it.lines.isNotEmpty() }?.let { r ->
                            // A new answer is scrolled into view once it has grown in.
                            val requester = remember { BringIntoViewRequester() }
                            if (!tab.live) {
                                LaunchedEffect(r) {
                                    delay(350)
                                    requester.bringIntoView()
                                }
                            }
                            Box(Modifier.bringIntoViewRequester(requester)) {
                                if (tab.live) Outcome(r, formatter, decimal) else Appearing(r) { Outcome(r, formatter, decimal) }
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

/** Rows in a stack of rounded cards with a small gap between them, as in Android's Settings. */
@Composable
private fun <T> Stack(items: List<T>, content: @Composable (T, Shape) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.forEachIndexed { i, item ->
            val big = 24.dp * LocalCorners.current
            val small = 6.dp * LocalCorners.current
            val shape = RoundedCornerShape(
                topStart = if (i == 0) big else small,
                topEnd = if (i == 0) big else small,
                bottomStart = if (i == items.lastIndex) big else small,
                bottomEnd = if (i == items.lastIndex) big else small,
            )
            content(item, shape)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceItem(choice: FormChoice, selected: Int, shape: Shape, onSelect: (Int) -> Unit) {
    // A few short options are segmented buttons, like Settings; anything longer is a menu.
    val segmented = choice.options.size <= 5 && choice.options.sumOf { it.length } <= 24
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        if (segmented) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(choice.label, style = MaterialTheme.typography.bodyLarge)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    choice.options.forEachIndexed { i, o ->
                        SegmentedButton(
                            selected = selected == i,
                            onClick = { onSelect(i) },
                            shape = SegmentedButtonDefaults.itemShape(i, choice.options.size),
                            // The check mark only where there is room for it beside the text.
                            icon = { if (choice.options.size <= 3) SegmentedButtonDefaults.Icon(selected == i) },
                        ) { Text(o, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        } else {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = choice.options[selected],
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(choice.label) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    choice.options.forEachIndexed { i, o ->
                        DropdownMenuItem(
                            text = { Text(o) },
                            onClick = {
                                expanded = false
                                onSelect(i)
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                        )
                    }
                }
            }
        }
    }
}

/** One input: its symbol and what it means on the left, its value on the right. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FieldItem(
    field: FormField,
    shown: MathRow?,
    date: LocalDate?,
    selected: Boolean,
    unknown: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val background by animateColorAsState(
        when {
            selected -> scheme.primaryContainer
            unknown -> scheme.tertiaryContainer
            else -> scheme.surfaceContainer
        },
        label = "fieldColour",
    )
    val content = when {
        selected -> scheme.onPrimaryContainer
        unknown -> scheme.onTertiaryContainer
        else -> scheme.onSurface
    }
    // The row being edited stays in sight when the keypad slides up beneath it.
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) {
        if (selected) {
            delay(400)
            requester.bringIntoView()
        }
    }
    val value = date?.format(formDate) ?: shown?.let { RowText.linear(it) } ?: "empty"
    Surface(
        shape = shape,
        color = background,
        contentColor = content,
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onClear, onLongClickLabel = if (field.optional) "Empty" else "Reset")
            .clearAndSetSemantics { contentDescription = "${field.description}: $value" },
    ) {
        Row(Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.widthIn(max = 168.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(field.label, style = MaterialTheme.typography.titleMedium)
                    if (unknown) {
                        // The value a Solve works out.
                        Surface(shape = CircleShape, color = scheme.tertiary, contentColor = scheme.onTertiary, modifier = Modifier.padding(start = 8.dp)) {
                            Text("?", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp))
                        }
                    }
                }
                field.hint?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = if (selected || unknown) content.copy(alpha = 0.8f) else scheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(16.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                when {
                    date != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = scheme.primary, modifier = Modifier.padding(end = 8.dp).size(20.dp))
                        Text(date.format(formDate), style = MaterialTheme.typography.titleMedium)
                    }
                    shown != null -> FitMath(shown, 22.sp)
                    else -> Text("—", style = MaterialTheme.typography.titleLarge, color = scheme.outline)
                }
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 1.dp).size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L))) } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DatePicker(state) }
}

/** The result, or what went wrong. */
@Composable
private fun Outcome(r: FormResult, formatter: Formatter, decimal: Boolean) {
    if (r.error) {
        ErrorCard(r.message ?: ErrorKind.MATH.message)
        return
    }
    ResultCard {
        r.message?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer) }
        var previousRow = false
        for (line in r.lines) {
            val isRow = line is Line.Item || line is Line.Text
            if (isRow && previousRow) HorizontalDivider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f))
            previousRow = isRow
            when (line) {
                is Line.Tiles -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (t in line.items) Tile(t, formatter, decimal, large = line.items.size == 1, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                is Line.Item -> ItemRow(line, formatter, decimal)
                is Line.Text -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Label(line.label, line.caption, Modifier.widthIn(max = 168.dp))
                    Text(
                        line.text,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f).padding(start = 12.dp).semantics { contentDescription = "${line.label} = ${line.text}" },
                        textAlign = TextAlign.End,
                    )
                }
                is Line.Parts -> PartsTile(line, formatter)
                is Line.Heading -> Text(
                    line.text,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Label(text: String, caption: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)) }
    }
}

/** label = value on one line of the Result card, with S⇔D where the value has another form. */
@Composable
private fun ItemRow(item: Line.Item, formatter: Formatter, decimal: Boolean) {
    var showDecimal by remember(item.value) { mutableStateOf(decimal) }
    val row = remember(item.value, showDecimal, formatter) { formatter.format(item.value, if (showDecimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO) }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Label(item.label, item.caption, Modifier.widthIn(max = 168.dp))
        FitMath(
            row, 22.sp,
            Modifier.weight(1f).padding(start = 12.dp).semantics { contentDescription = "${item.label} = ${RowText.linear(row)}" },
        )
        if (!decimal && item.value is Value.Num && formatter.hasAlternateForm(item.value)) {
            TextButton(onClick = { showDecimal = !showDecimal }) { Text("S⇔D") }
        }
    }
}

/** A key number, large, on its own little card. */
@Composable
private fun Tile(item: Line.Item, formatter: Formatter, decimal: Boolean, large: Boolean, modifier: Modifier) {
    var showDecimal by remember(item.value) { mutableStateOf(decimal) }
    val row = remember(item.value, showDecimal, formatter) { formatter.format(item.value, if (showDecimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO) }
    Surface(shape = corner(20.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(item.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    item.caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                if (!decimal && item.value is Value.Num && formatter.hasAlternateForm(item.value)) {
                    TextButton(onClick = { showDecimal = !showDecimal }, modifier = Modifier.height(32.dp)) { Text("S⇔D") }
                }
            }
            // 24sp lets a 10-digit answer fit half the card unshrunk, so paired tiles match in size.
            FitMath(
                row, if (large) 34.sp else 24.sp,
                Modifier.fillMaxWidth().padding(top = 10.dp).semantics { contentDescription = "${item.label} = ${RowText.linear(row)}" },
            )
        }
    }
}

/** A line such as −√2 < x < √2, large, on its own little card. */
@Composable
private fun PartsTile(line: Line.Parts, formatter: Formatter) {
    Surface(shape = corner(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        MathParts(line.parts, formatter, 26.sp, Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp))
    }
}

/** What [parts] say, for TalkBack. */
fun spokenParts(parts: List<Any>, formatter: Formatter): String = parts.joinToString("") { p ->
    when (p) {
        is Value -> RowText.linear(formatter.format(p))
        is MathRow -> RowText.linear(p)
        else -> p.toString()
    }
}

/** Text and maths run together on one line, such as x² − x − 2 > 0. Parts are Strings, Values or MathRows. */
@Composable
fun MathParts(parts: List<Any>, formatter: Formatter, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()).clearAndSetSemantics { contentDescription = spokenParts(parts, formatter) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (p in parts) {
            when (p) {
                is Value -> MathView(remember(p, formatter) { formatter.format(p) }, fontSize = fontSize)
                is MathRow -> MathView(p, fontSize = fontSize)
                else -> Text(p.toString(), fontSize = fontSize)
            }
        }
    }
}

/** The problem being worked on, large, as the Integral screen shows it: a form's header. */
@Composable
fun FormProblem(label: String, parts: List<Any>, formatter: Formatter, caption: String? = null) {
    Surface(shape = corner(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            MathParts(parts, formatter, 28.sp, Modifier.heightIn(min = 64.dp))
            caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/**
 * Natural display that shrinks to fit the width it is given, down to [minScale] of [fontSize],
 * as a calculator's display does with a long answer; past that it is cut off at the start.
 */
@Composable
fun FitMath(row: MathRow, fontSize: TextUnit, modifier: Modifier = Modifier, minScale: Float = 0.5f) {
    val cache = rememberMathTextCache()
    val layout = rememberMathLayout(row, fontSize, cache = cache)
    val policy = remember(layout, minScale) { FitPolicy(ceil(layout.width).toInt(), ceil(layout.height).toInt(), minScale) }
    Layout(content = { MathCanvas(layout, cache) }, modifier = modifier.clipToBounds(), measurePolicy = policy)
}

/**
 * Scales the maths down to the width available. The size is worked out from the maths' own size,
 * not by measuring, so rows that size themselves to their tallest item (tiles side by side) get
 * the true height.
 */
private class FitPolicy(private val width: Int, private val height: Int, private val minScale: Float) : MeasurePolicy {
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
            // Right-aligned, like a calculator's display, and centred vertically.
            p.placeWithLayer(outW - w, (outH - h) / 2) {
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
