package com.l0gic0l.casiocalc.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.data.AppMemory
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Tok
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.tools.StepperCard

/** Short text form of a value for menus and tables. */
fun Formatter.brief(v: Value): String = when (v) {
    is Value.Num -> RowText.linear(MathRow(real(v.z.re, decimal = true))).let { re ->
        if (v.z.isReal) re else RowText.linear(format(v, Formatter.Style.DECIMAL))
    }
    is Value.Lst -> "{${v.items.size} items}"
    is Value.Mat -> "${v.rows}×${v.cols}"
}

private fun matrices(memory: AppMemory, onPick: (Tok) -> Unit) = ('A'..'Z').map { c ->
    val size = memory.getMatrix(c)?.let { "${it.rows}×${it.cols}" }
    Pick("Mat $c", size ?: "—", size != null) { onPick(Tokens.matrix(c)) }
}

private fun lists(memory: AppMemory, onPick: (Tok) -> Unit) = (1..26).map { n ->
    val size = memory.getList(n)?.items?.size?.takeIf { it > 0 }
    Pick("List $n", size?.let { if (it == 1) "1 item" else "$it items" } ?: "—", size != null) { onPick(Tokens.list(n)) }
}

/** VARS: insert a variable, matrix or list, showing what each currently holds. */
@Composable
fun VarsSheet(memory: AppMemory, formatter: Formatter, onDismiss: () -> Unit, onPick: (Tok) -> Unit) {
    @Suppress("UNUSED_VARIABLE") val version = memory.version
    val variables = listOf(Pick("Ans", formatter.brief(memory.ans)) { onPick(Tokens.ANS) }) + Memory.variableNames.map { name ->
        val tok = Tokens.byId(name)!!
        val value = memory.variables[name]
        Pick(tok.display, value?.let { formatter.brief(it) } ?: "0", value != null) { onPick(tok) }
    }
    PickSheet(
        "VARS",
        listOf(
            PickPage("Variables", "What each holds", variables, 88.dp),
            PickPage("Matrices", "Mat A to Mat Z", matrices(memory, onPick), 88.dp),
            PickPage("Lists", "List 1 to List 26", lists(memory, onPick), 88.dp),
        ),
        onDismiss,
    )
}

/** Mat A to Mat Z (SHIFT 2). */
@Composable
fun MatrixSheet(memory: AppMemory, onDismiss: () -> Unit, onPick: (Tok) -> Unit) =
    PickSheet("Matrix", listOf(PickPage("Matrices", "Which one?", matrices(memory, onPick), 88.dp)), onDismiss)

/** List 1 to List 26 (SHIFT 1). */
@Composable
fun ListSheet(memory: AppMemory, onDismiss: () -> Unit, onPick: (Tok) -> Unit) =
    PickSheet("List", listOf(PickPage("Lists", "Which one?", lists(memory, onPick), 88.dp)), onDismiss)

private const val MOST = 6

/** Asks for the size of a new matrix: by a drag over its picture or with the buttons. */
@Composable
fun MatrixSizeDialog(onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit) {
    var rows by rememberSaveable { mutableIntStateOf(2) }
    var cols by rememberSaveable { mutableIntStateOf(2) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New matrix") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SizePicture(rows, cols, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp).size(168.dp)) { r, c ->
                    rows = r
                    cols = c
                }
                StepperCard("Rows", rows, 1..MOST, { rows = it }, stackShape(0, 2))
                StepperCard("Columns", cols, 1..MOST, { cols = it }, stackShape(1, 2))
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(rows, cols); onDismiss() }, shapes = ButtonDefaults.shapes()) { Text("Insert") } },
        dismissButton = { TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    )
}

/** The cells of the largest matrix; those of a [rows] by [cols] one are filled. TalkBack has the buttons below. */
@Composable
private fun SizePicture(rows: Int, cols: Int, modifier: Modifier, onSize: (Int, Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val high = animateFloatAsState(rows.toFloat(), spring, label = "rows")
    val wide = animateFloatAsState(cols.toFloat(), spring, label = "columns")
    val pick by rememberUpdatedState(onSize)
    Canvas(
        modifier.pointerInput(Unit) {
            fun at(p: Offset) = pick((p.y / size.height * MOST).toInt().coerceIn(0, MOST - 1) + 1, (p.x / size.width * MOST).toInt().coerceIn(0, MOST - 1) + 1)
            awaitEachGesture {
                val down = awaitFirstDown()
                at(down.position)
                drag(down.id) {
                    at(it.position)
                    it.consume()
                }
            }
        },
    ) {
        val pitch = size.width / MOST
        for (r in 0 until MOST) for (c in 0 until MOST) {
            // How far this cell is inside the matrix, from 0 to 1 as the matrix grows over it.
            val filled = (high.value - r).coerceIn(0f, 1f) * (wide.value - c).coerceIn(0f, 1f)
            val side = pitch * (0.62f + 0.24f * filled)
            drawRoundRect(
                lerp(scheme.outlineVariant, scheme.primary, filled),
                Offset((c + 0.5f) * pitch - side / 2, (r + 0.5f) * pitch - side / 2),
                Size(side, side),
                CornerRadius(side * (0.5f - 0.22f * filled)),
            )
        }
    }
}
