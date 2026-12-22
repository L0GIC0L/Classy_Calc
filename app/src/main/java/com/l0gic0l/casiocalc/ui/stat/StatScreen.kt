package com.l0gic0l.casiocalc.ui.stat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ScatterPlot
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.StatSettings
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Stats
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.adaptive.EditorLayout
import com.l0gic0l.casiocalc.ui.adaptive.rememberEditSession
import com.l0gic0l.casiocalc.ui.components.EditorPanel
import com.l0gic0l.casiocalc.ui.components.HeaderCell
import com.l0gic0l.casiocalc.ui.components.ToolBar
import com.l0gic0l.casiocalc.ui.components.ToolButton
import com.l0gic0l.casiocalc.ui.components.ToolMenu
import com.l0gic0l.casiocalc.ui.components.ValueCell
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.form.FitMath
import com.l0gic0l.casiocalc.ui.form.FormAnswer
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.MainButton
import com.l0gic0l.casiocalc.ui.tools.SideButton
import com.l0gic0l.casiocalc.ui.tools.StepperCard
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold
import java.math.BigDecimal
import java.math.MathContext
import kotlinx.coroutines.launch

private data class Cell(val list: Int, val index: Int)

private const val LISTS = 26

/** What the results sheet shows. */
private class StatResult(val title: String, val lists: String, val lines: List<Line>, val regression: Stats.Regression? = null)

/** List 1 to List 26 side by side, and the statistics worked out from them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatScreen(vm: CalcViewModel, onBack: () -> Unit, onGraph: () -> Unit) {
    val session = rememberEditSession<Cell>()
    val editing = session.current
    var cellMenu by remember { mutableStateOf<Cell?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<StatResult?>(null) }
    var regMenu by remember { mutableStateOf(false) }
    var showSetup by remember { mutableStateOf(false) }
    val messages = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    @Suppress("UNUSED_VARIABLE") val version = vm.memory.version
    val formatter = vm.formatter()
    val lists = (1..LISTS).map { vm.memory.getList(it)?.items ?: emptyList() }
    val s = vm.statSettings

    val input = remember(session.opened) {
        val e = session.shown
        InputState(e?.let { c -> lists[c.list - 1].getOrNull(c.index)?.let { formatter.format(Value.Num(it), Formatter.Style.DECIMAL) } } ?: MathRow())
    }

    fun say(text: String) {
        scope.launch {
            messages.currentSnackbarData?.dismiss()
            messages.showSnackbar(text)
        }
    }

    fun setList(n: Int, items: List<Complex>) = vm.memory.setList(n, Value.Lst(items))

    fun change(c: Cell, edit: (MutableList<Complex>) -> Unit) = setList(c.list, lists[c.list - 1].toMutableList().also(edit))

    fun commit() {
        val c = editing ?: return
        val r = vm.evaluateCell(input.row)
        val v = r.getOrNull()
        val current = lists[c.list - 1].toMutableList()
        when (v) {
            is Value.Num -> {
                if (c.index < current.size) current[c.index] = v.z else current += v.z
                setList(c.list, current)
                session.open(Cell(c.list, minOf(c.index + 1, current.size)))
                error = null
            }
            is Value.Lst -> {
                // Entering a whole list such as {1,2,3} or Seq(...) fills the column.
                setList(c.list, v.items)
                session.close()
            }
            else -> error = r.exceptionOrNull()?.let { CalcViewModel.errorMessage(it) } ?: "Dimension ERROR"
        }
    }

    fun data(n: Int): List<Double> = lists[n - 1].ifEmpty { throw IllegalStateException("List $n is empty") }.map { if (it.isReal) it.re.toDouble() else Double.NaN }
    fun freq() = if (s.freqList == 0) null else data(s.freqList)
    val counted = if (s.freqList == 0) "" else ", counted by List ${s.freqList}"

    fun calc(block: () -> StatResult) {
        try {
            result = block()
        } catch (e: IllegalStateException) {
            say(e.message.orEmpty())
        } catch (e: Exception) {
            say(CalcViewModel.errorMessage(e))
        }
    }

    fun sort(n: Int, up: Boolean) {
        val others = pairedWith(n, s) { lists[it - 1].size }
        val order = lists[n - 1].indices.sortedBy { lists[n - 1][it].re.toDouble() }.let { if (up) it else it.reversed() }
        for (l in others + n) setList(l, order.map { lists[l - 1][it] })
        if (others.isNotEmpty()) say("${others.joinToString(" and ") { "List $it" }} moved along, so each row stays together")
    }

    /** What can be done with a whole list, from its heading. */
    fun listMenu(n: Int): List<Pair<String, () -> Unit>> = buildList {
        if (n != s.xList) add("Use for x" to { vm.updateStatSettings(s.copy(xList = n)) })
        if (n != s.yList) add("Use for y" to { vm.updateStatSettings(s.copy(yList = n)) })
        if (n == s.freqList) add("Count every value once" to { vm.updateStatSettings(s.copy(freqList = 0)) })
        else add("Use for frequencies" to { vm.updateStatSettings(s.copy(freqList = n)) })
        if (lists[n - 1].size > 1) {
            add("Sort, smallest first" to { sort(n, true) })
            add("Sort, largest first" to { sort(n, false) })
        }
        if (lists[n - 1].isNotEmpty()) add("Clear List $n" to { vm.memory.setList(n, null) })
    }

    ToolScaffold(
        "Statistics", onBack, messages = messages, typing = editing != null,
        actions = { IconButton(onClick = { showSetup = true }, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.Tune, contentDescription = "Calculation lists") } },
        bottomBar = {
            // The keypad takes the place of the tools.
            AnimatedVisibility(editing == null, enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(), exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut()) {
                ToolBar {
                    ToolButton(Icons.Default.Analytics, "1-Var", modifier = Modifier.weight(1f), onClick = {
                        calc { StatResult("One variable", "List ${s.xList}$counted", linesOf(Stats.oneVar(data(s.xList), freq()))) }
                    })
                    ToolButton(Icons.Default.ScatterPlot, "2-Var", modifier = Modifier.weight(1f), onClick = {
                        calc { StatResult("Two variables", "x from List ${s.xList}, y from List ${s.yList}$counted", linesOf(Stats.twoVar(data(s.xList), data(s.yList), freq()))) }
                    })
                    Box(Modifier.weight(1f)) {
                        ToolButton(Icons.Default.Timeline, "Reg", onClick = { regMenu = true }, active = regMenu, modifier = Modifier.fillMaxWidth())
                        ToolMenu(regMenu, { regMenu = false }, Stats.RegType.entries.map { t ->
                            "${t.label}   ${t.formula}" to {
                                calc {
                                    val reg = Stats.regression(t, data(s.xList), data(s.yList), freq())
                                    vm.lastRegression = reg
                                    StatResult("${t.label.substringBefore(' ')} regression", "x from List ${s.xList}, y from List ${s.yList}$counted", linesOf(reg), reg)
                                }
                            }
                        })
                    }
                    ToolButton(Icons.Default.BarChart, "Graph", onClick = onGraph, modifier = Modifier.weight(1f))
                }
            }
        },
    ) { m ->
        EditorLayout(
            editing = editing != null,
            modifier = m,
            content = { cm ->
                Lists(
                    lists, s, formatter, editing, cellMenu, cm, ::listMenu,
                    onEdit = { session.open(it); error = null },
                    onMenu = { cellMenu = it },
                    menuOf = { c ->
                        listOf(
                            "Delete this cell" to { change(c) { it.removeAt(c.index) } },
                            "Insert a cell above" to { change(c) { it.add(c.index, Complex.ZERO) } },
                            "Clear List ${c.list}" to { vm.memory.setList(c.list, null) },
                        )
                    },
                )
            },
            editor = { shape, em ->
                session.shown?.let { e ->
                    EditorPanel(
                        vm, "List ${e.list}[${e.index + 1}]", input, onDone = ::commit,
                        onCancel = { session.close(); error = null }, shape = shape, modifier = em, error = error, active = session.current != null,
                    )
                }
            },
        )
    }

    if (showSetup) {
        AlertDialog(
            onDismissRequest = { showSetup = false },
            title = { Text("Calculation lists") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    StepperCard("x", s.xList, 1..LISTS, { vm.updateStatSettings(s.copy(xList = it)) }, stackShape(0, 3))
                    StepperCard("y", s.yList, 1..LISTS, { vm.updateStatSettings(s.copy(yList = it)) }, stackShape(1, 3))
                    StepperCard("Frequency", s.freqList, 0..LISTS, { vm.updateStatSettings(s.copy(freqList = it)) }, stackShape(2, 3))
                    Text("With frequency list 0 every value counts once.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp, top = 8.dp))
                }
            },
            confirmButton = { TextButton(onClick = { showSetup = false }, shapes = ButtonDefaults.shapes()) { Text("Done") } },
        )
    }

    result?.let { res ->
        ModalBottomSheet(onDismissRequest = { result = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            ResultPage(
                res, formatter,
                onCopy = { reg ->
                    val slot = vm.graphFunctions.indexOfFirst { it.isEmpty }.takeIf { it >= 0 } ?: 0
                    vm.setGraphFunction(slot, GraphFunction(GraphType.Y, regressionRow(reg), colorIndex = slot % CalcViewModel.GRAPH_COLORS))
                    result = null
                    say("Copied to Y${slot + 1}")
                },
                onDraw = { result = null; onGraph() },
            )
        }
    }
}

/**
 * The lists that move along when list [n] is sorted: the others in use that are as long, as a row of x, y
 * and frequency belongs together.
 */
internal fun pairedWith(n: Int, s: StatSettings, sizeOf: (Int) -> Int): List<Int> {
    val used = listOf(s.xList, s.yList, s.freqList).filter { it > 0 }.distinct()
    return if (n in used) used.filter { it != n && sizeOf(it) == sizeOf(n) } else emptyList()
}

/** The table of lists. Only the columns on the screen exist, as there are twenty-six. */
@Composable
private fun Lists(
    lists: List<List<Complex>>,
    s: StatSettings,
    formatter: Formatter,
    editing: Cell?,
    menu: Cell?,
    modifier: Modifier,
    listMenu: (Int) -> List<Pair<String, () -> Unit>>,
    onEdit: (Cell) -> Unit,
    onMenu: (Cell?) -> Unit,
    menuOf: (Cell) -> List<Pair<String, () -> Unit>>,
) {
    val rowCount = (lists.maxOf { it.size } + 1).coerceAtLeast(12)
    val scroll = rememberScrollState()
    val header = 36.dp
    BoxWithConstraints(modifier.fillMaxSize()) {
        val cell = 108.dp
        val pitch = with(LocalDensity.current) { cell.toPx() }
        val fit = (maxWidth / cell).toInt() + 1
        val columns by remember(pitch, fit) {
            derivedStateOf {
                val first = (scroll.value / pitch).toInt().coerceIn(0, LISTS - 1)
                first..(first + fit).coerceAtMost(LISTS - 1)
            }
        }

        @Composable
        fun Columns(content: @Composable (Int) -> Unit) {
            Row(Modifier.horizontalScroll(scroll).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(cell * columns.first))
                for (i in columns) key(i) { content(i + 1) }
                Spacer(Modifier.width(cell * (LISTS - 1 - columns.last)))
            }
        }

        Column {
            Row(Modifier.padding(start = 4.dp, bottom = 4.dp)) {
                Spacer(Modifier.width(header))
                Columns { n -> ListHeading(n, rolesOf(n, s), cell, listMenu(n)) }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 4.dp, bottom = 16.dp)) {
                items(rowCount) { i ->
                    Row(Modifier.height(50.dp), verticalAlignment = Alignment.CenterVertically) {
                        HeaderCell("${i + 1}", header)
                        Columns { n ->
                            val items = lists[n - 1]
                            val value = items.getOrNull(i)
                            val here = Cell(n, i)
                            Box {
                                ValueCell(
                                    value = value?.let { Value.Num(it) },
                                    formatter = formatter,
                                    selected = editing == here || menu == here,
                                    width = cell,
                                    height = 48.dp,
                                    decimal = true,
                                    description = "List $n, row ${i + 1}",
                                    hint = if (i == items.size) "+" else null,
                                    enabled = i <= items.size,
                                    onClick = { onEdit(here) },
                                    onLongClick = { if (value != null) onMenu(here) },
                                )
                                if (value != null) ToolMenu(menu == here, { onMenu(null) }, menuOf(here))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** What list [n] is used for. */
private fun rolesOf(n: Int, s: StatSettings) = listOfNotNull("x".takeIf { n == s.xList }, "y".takeIf { n == s.yList }, "freq".takeIf { n == s.freqList })

/** The name of a list and what it is used for; a tap opens what can be done with it. */
@Composable
private fun ListHeading(n: Int, roles: List<String>, width: Dp, items: List<Pair<String, () -> Unit>>) {
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val used = roles.isNotEmpty()
    val container by animateColorAsState(if (open) scheme.primary else if (used) scheme.secondaryContainer else scheme.surfaceContainerHigh, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "heading")
    val round by animateDpAsState(if (open) 10.dp else 20.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "heading")
    Box {
        Surface(
            onClick = { open = true }, shape = corner(round.coerceAtLeast(0.dp)), color = container,
            contentColor = if (open) scheme.onPrimary else if (used) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 1.dp).size(width - 2.dp, 40.dp),
        ) {
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("List $n", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (used) Text("  " + roles.joinToString(), style = MaterialTheme.typography.labelLarge)
            }
        }
        ToolMenu(open, { open = false }, items)
    }
}

/** The results, on their sheet. */
@Composable
private fun ResultPage(res: StatResult, formatter: Formatter, onCopy: (Stats.Regression) -> Unit, onDraw: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            Text(res.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(res.lists, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (res.regression != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MainButton("Draw", Icons.AutoMirrored.Filled.ShowChart, Modifier.weight(1f), onClick = onDraw)
                SideButton("Copy to Y=") { onCopy(res.regression) }
            }
        }
        FormAnswer(FormResult(res.lines), formatter, decimal = true)
    }
}

private val MEANING = mapOf(
    "x̄" to "mean of x", "ȳ" to "mean of y", "Σx" to "sum", "Σy" to "sum", "Σx²" to "sum of the squares", "Σy²" to "sum of the squares", "Σxy" to "sum of the products",
    "σx" to "standard deviation, whole population", "σy" to "standard deviation, whole population", "sx" to "standard deviation, sample", "sy" to "standard deviation, sample",
    "n" to "how many values", "Med" to "median", "Q1" to "first quartile", "Q3" to "third quartile", "minX" to "smallest", "maxX" to "largest", "minY" to "smallest", "maxY" to "largest",
    "Mod" to "mode, the most frequent", "Mod:F" to "how often the mode occurs",
)

/** The rows of the calculator's own result list, [first] of them on tiles. */
private fun linesOf(rows: List<Pair<String, Double>>, vararg first: String): List<Line> {
    fun line(row: Pair<String, Double>): Line.Item = item(row.first, row.second, MEANING[row.first])
    // A sample of one has no standard deviation.
    val known = rows.filter { !it.second.isNaN() }
    val tiles = first.mapNotNull { name -> known.find { it.first == name } }
    return tiles.chunked(2).map { row -> Line.Tiles(row.map(::line)) } + (known - tiles.toSet()).map(::line)
}

private fun linesOf(r: Stats.OneVar) = linesOf(r.rows(), "x̄", "Med", "sx", "n")
private fun linesOf(r: Stats.TwoVar) = linesOf(r.rows(), "x̄", "ȳ", "sx", "sy")

/** A fitted curve: its equation with short numbers, how well it fits, and its coefficients in full. */
private fun linesOf(reg: Stats.Regression): List<Line> = buildList {
    val short = Stats.Regression(reg.type, reg.coefficients.map(::fiveFigures), reg.r, reg.r2)
    add(Line.Figure { EquationCard(regressionRow(short)) })
    if (reg.r2.isFinite()) add(Line.Figure { FitCard(reg.r2) })
    for ((name, value) in reg.rows()) add(item(name, value, when (name) { "r" -> "correlation"; "r²" -> "coefficient of determination"; else -> null }))
}

private fun fiveFigures(v: Double) = if (v == 0.0 || !v.isFinite()) v else BigDecimal(v).round(MathContext(5)).toDouble()

@Composable
private fun EquationCard(row: MathRow) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(32.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 20.dp).clearAndSetSemantics { contentDescription = "Y = ${RowText.linear(row)}" }, verticalAlignment = Alignment.CenterVertically) {
            Text("Y = ", fontSize = 28.sp)
            FitMath(row, 28.sp, Modifier.weight(1f), fromStart = true)
        }
    }
}

/** How much of the spread in y the curve accounts for, on a bar that fills up. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FitCard(r2: Double) {
    val scheme = MaterialTheme.colorScheme
    val moving = decorativeMotion()
    val filled = remember(r2) { Animatable(if (moving) 0f else r2.toFloat()) }
    LaunchedEffect(filled) { filled.animateTo(r2.toFloat().coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing)) }
    Surface(shape = corner(24.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("The curve accounts for ${short(r2 * 100)} % of the spread in y", style = MaterialTheme.typography.titleMedium)
            LinearWavyProgressIndicator(progress = { filled.value }, modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}, waveSpeed = 0.dp, amplitude = { if (moving) 1f else 0f })
        }
    }
}
