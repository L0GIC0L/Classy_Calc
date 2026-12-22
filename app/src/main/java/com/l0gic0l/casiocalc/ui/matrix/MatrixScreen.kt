package com.l0gic0l.casiocalc.ui.matrix

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.eval.MatrixOps
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Eigen
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.adaptive.EditSession
import com.l0gic0l.casiocalc.ui.adaptive.EditorLayout
import com.l0gic0l.casiocalc.ui.components.CellPlace
import com.l0gic0l.casiocalc.ui.components.EditorPanel
import com.l0gic0l.casiocalc.ui.components.HeaderCell
import com.l0gic0l.casiocalc.ui.components.ValueCell
import com.l0gic0l.casiocalc.ui.components.barRoom
import com.l0gic0l.casiocalc.ui.expressive.arriving
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.form.FormAnswer
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.tiles
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.Cascade
import com.l0gic0l.casiocalc.ui.tools.StepperCard
import com.l0gic0l.casiocalc.ui.tools.ToolNote
import com.l0gic0l.casiocalc.ui.tools.ToolPage
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold

/** Rows and columns that are shown and worked on; Run-Matrix can make larger matrices. */
private const val MOST = 10

/** Mat A to Mat Z, and an editor for the one that is tapped. */
@Composable
fun MatrixScreen(vm: CalcViewModel, onBack: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<Char?>(null) }
    val session = remember(selected) { EditSession<Int>() }
    BackHandler(enabled = selected != null) { selected = null }
    ToolScaffold(
        title = selected?.let { "Mat $it" } ?: "Matrix",
        onBack = { if (selected != null) selected = null else onBack() },
        typing = session.current != null,
        actions = {
            val c = selected
            if (c != null && vm.memory.getMatrix(c) != null) {
                IconButton(onClick = { vm.memory.setMatrix(c, null) }, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.Delete, contentDescription = "Delete Mat $c") }
            }
        },
    ) { m ->
        val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
        val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        AnimatedContent(
            selected, m.fillMaxSize(),
            transitionSpec = {
                // The editor comes in from the right and leaves to it.
                val side = if (targetState != null) 1 else -1
                (slideInHorizontally(slide) { side * it / 4 } + fadeIn(fade)) togetherWith (slideOutHorizontally(slide) { -side * it / 4 } + fadeOut(fade))
            },
            label = "matrix",
        ) { letter -> if (letter == null) Letters(vm) { selected = it } else MatrixEditor(vm, letter, session) }
    }
}

@Composable
private fun Letters(vm: CalcViewModel, onPick: (Char) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(148.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + barRoom),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(('A'..'Z').toList()) { i, letter -> MatrixTile(letter, vm.memory.getMatrix(letter), if (i < 16) Modifier.arriving(i / 2) else Modifier) { onPick(letter) } }
    }
}

/** One matrix: its name, its size and a picture of where its numbers are. */
@Composable
private fun MatrixTile(letter: Char, m: Value.Mat?, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val round by animateDpAsState(if (pressed) 12.dp else 24.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "tile")
    val container by animateColorAsState(if (m != null) scheme.secondaryContainer else scheme.surfaceContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "tileColour")
    Surface(
        onClick = onClick, shape = corner(round.coerceAtLeast(0.dp)), color = container, contentColor = if (m != null) scheme.onSecondaryContainer else scheme.onSurface,
        interactionSource = interaction, modifier = modifier.height(88.dp),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mat $letter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(m?.let { "${it.rows}×${it.cols}" } ?: "None", style = MaterialTheme.typography.bodyMedium, color = if (m != null) scheme.onSecondaryContainer else scheme.onSurfaceVariant)
            }
            if (m != null) EntriesPicture(m)
        }
    }
}

/** A dot for every entry, large where it is not zero. */
@Composable
private fun EntriesPicture(m: Value.Mat) {
    val colour = MaterialTheme.colorScheme.onSecondaryContainer
    Canvas(Modifier.size(44.dp)) {
        val rows = m.rows.coerceAtMost(MOST)
        val cols = m.cols.coerceAtMost(MOST)
        val pitch = size.width / maxOf(rows, cols, 3)
        val left = (size.width - pitch * cols) / 2
        val top = (size.height - pitch * rows) / 2
        for (r in 0 until rows) for (c in 0 until cols) {
            val zero = m[r, c] == Complex.ZERO
            drawCircle(colour.copy(alpha = if (zero) 0.4f else 1f), pitch * (if (zero) 0.14f else 0.36f), Offset(left + pitch * (c + 0.5f), top + pitch * (r + 0.5f)))
        }
    }
}

@Composable
private fun MatrixEditor(vm: CalcViewModel, letter: Char, session: EditSession<Int>) {
    val formatter = vm.formatter()
    val m = vm.memory.getMatrix(letter)
    val rows = m?.rows ?: 2
    val cols = m?.cols ?: 2
    var error by remember { mutableStateOf<String?>(null) }
    val input = remember(session.opened) {
        InputState(session.shown?.let { i -> m?.cells?.getOrNull(i)?.let { formatter.format(Value.Num(it)) } } ?: MathRow())
    }

    fun resize(r: Int, c: Int) {
        val resized = Value.Mat.build(r, c) { i, j -> if (m != null && i < m.rows && j < m.cols) m[i, j] else Complex.ZERO }
        vm.memory.setMatrix(letter, resized)
        session.close()
    }

    // Deleting the matrix closes the editor, so it never writes into a matrix that is gone.
    LaunchedEffect(m == null) { if (m == null) session.close() }

    fun commit(index: Int) {
        // EXE pressed while the editor is already animating away does nothing.
        if (session.current != index) return
        val result = vm.evaluateCell(input.row)
        val v = result.getOrNull()
        if (v is Value.Num) {
            val current = vm.memory.getMatrix(letter) ?: Value.Mat.build(rows, cols) { _, _ -> Complex.ZERO }
            if (index !in current.cells.indices) {
                session.close()
                return
            }
            val cells = current.cells.toMutableList()
            cells[index] = v.z
            vm.memory.setMatrix(letter, Value.Mat(current.rows, current.cols, cells))
            error = null
            // Move on to the next cell, like the calculator.
            if (index + 1 < current.rows * current.cols) session.open(index + 1) else session.close()
        } else {
            error = result.exceptionOrNull()?.let { CalcViewModel.errorMessage(it) } ?: "Dimension ERROR"
        }
    }

    EditorLayout(
        editing = session.current != null,
        content = { contentModifier ->
            ToolPage(contentModifier) {
                Cascade {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        StepperCard("Rows", rows, 1..MOST, { resize(it, cols) }, stackShape(0, 2))
                        StepperCard("Columns", cols, 1..MOST, { resize(rows, it) }, stackShape(1, 2))
                    }
                    if (m == null) ToolNote("Empty. Set a size or tap a cell to create it.")
                    Cells(m, letter, rows, cols, formatter, session.current) { index ->
                        if (m == null) resize(rows, cols)
                        session.open(index)
                        error = null
                    }
                    if (m != null) if (maxOf(m.rows, m.cols) > MOST) ToolNote("Only the first $MOST rows and columns are shown.") else Facts(m, formatter)
                }
            }
        },
        editor = { shape, editorModifier ->
            session.shown?.let { index ->
                EditorPanel(
                    vm = vm,
                    title = "Mat $letter  [${index / cols + 1}, ${index % cols + 1}]",
                    input = input,
                    error = error,
                    shape = shape,
                    modifier = editorModifier,
                    onCancel = { session.close() },
                    active = session.current != null,
                    onDone = { commit(index) },
                )
            }
        },
    )
}

/** The entries, sharing the width where there are few of them and scrolling sideways where there are many. */
@Composable
private fun Cells(m: Value.Mat?, letter: Char, rows: Int, cols: Int, formatter: Formatter, editing: Int?, onEdit: (Int) -> Unit) {
    val shownRows = rows.coerceAtMost(MOST)
    val shownCols = cols.coerceAtMost(MOST)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val header = 28.dp
        val cell = ((maxWidth - header) / shownCols).coerceIn(88.dp, 160.dp)
        Row {
            Column {
                HeaderCell("", header)
                for (i in 0 until shownRows) HeaderCell("${i + 1}", header, 54.dp)
            }
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row { for (j in 0 until shownCols) HeaderCell("${j + 1}", cell) }
                for (i in 0 until shownRows) {
                    Row(Modifier.height(54.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (j in 0 until shownCols) {
                            val index = i * cols + j
                            ValueCell(
                                value = Value.Num(m?.cells?.getOrNull(index) ?: Complex.ZERO),
                                formatter = formatter,
                                selected = editing == index,
                                width = cell,
                                description = "Mat $letter row ${i + 1} column ${j + 1}",
                                place = CellPlace(i, j, shownRows, shownCols),
                                onClick = { onEdit(index) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** What follows from the entries: determinant, trace, rank, inverse, eigenvalues and eigenvectors. */
@Composable
private fun Facts(m: Value.Mat, formatter: Formatter) {
    val result = remember(m) { runCatching { FormResult(factsOf(m)) }.getOrElse { FormResult() } }
    FormAnswer(result, formatter, decimal = false)
}

private fun subscript(n: Int) = n.toString().map { '₀' + (it - '0') }.joinToString("")

internal fun factsOf(m: Value.Mat): List<Line> = buildList {
    val rank = Line.Item("Rank", Value.of(MatrixOps.rank(m).toLong()), "independent rows")
    if (m.rows != m.cols) {
        add(tiles(rank))
        return@buildList
    }
    val det = MatrixOps.det(m)
    add(tiles(Line.Item("Determinant", Value.of(det)), Line.Item("Trace", Value.of(MatrixOps.trace(m)), "sum of the diagonal")))
    add(rank)
    if (det == Complex.ZERO) add(Line.Text("Inverse", "None", "the determinant is 0")) else add(Line.Item("Inverse", MatrixOps.inverse(m)))
    if (m.rows == 1) return@buildList
    val roots = runCatching { Eigen.of(m) }.getOrNull() ?: return@buildList
    add(Line.Heading(if (roots.size == 1) "Eigenvalue" else "Eigenvalues"))
    roots.forEachIndexed { i, r ->
        val sub = if (roots.size == 1) "" else subscript(i + 1)
        add(Line.Item("λ$sub", Value.Num(r.value), if (r.times == 1) null else "counts ${r.times} times"))
    }
    add(Line.Heading("Eigenvectors"))
    var count = 0
    val all = roots.sumOf { it.vectors.size }
    roots.forEachIndexed { i, r ->
        for (v in r.vectors) add(Line.Item("v" + if (all == 1) "" else subscript(++count), Value.Mat(v.size, 1, v), if (roots.size == 1) null else "of λ${subscript(i + 1)}"))
    }
}
