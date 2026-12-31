package com.l0gic0l.casiocalc.ui.graph

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.graph.LetterRange
import com.l0gic0l.casiocalc.math.graph.exactValue
import com.l0gic0l.casiocalc.math.graph.lettersIn
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.components.NumberFieldsDialog
import com.l0gic0l.casiocalc.ui.theme.corner

/** The letters in the functions that are drawn, in the order of the alphabet. */
internal fun lettersOf(functions: List<GraphFunction>): List<String> = functions.filter { it.enabled && !it.isEmpty }.flatMap { f ->
    val v = f.type.variableId()
    lettersIn(f.expr, v) + if (f.type == GraphType.PARAM) lettersIn(f.expr2, v) else emptySet()
}.distinct().sortedBy { Memory.variableNames.indexOf(it) }

private fun Memory.number(letter: String): Double = (getVar(letter) as? Value.Num)?.z?.takeIf { it.isReal }?.re?.toDouble() ?: Double.NaN
private fun shownLetter(id: String) = if (id == "theta") "θ" else id

/** A slider for each of the [letters], which moves the graphs as it goes. Each can also swing up and down by itself. */
@Composable
internal fun LetterSliders(vm: CalcViewModel, letters: List<String>, maxHeight: Dp, modifier: Modifier = Modifier) {
    var playing by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<String?>(null) }
    fun set(letter: String, v: Double) = vm.memory.setVar(letter, exactValue(v))

    LaunchedEffect(playing) {
        val letter = playing ?: return@LaunchedEffect
        val range = vm.letterRange(letter).around(vm.memory.number(letter))
        val start = vm.memory.number(letter).takeIf { it.isFinite() } ?: range.from
        val began = withFrameNanos { it }
        while (true) withFrameNanos { now -> set(letter, range.snap(range.swing(start, (now - began) / 1e9), fine = 10)) }
    }

    Surface(shape = corner(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f), shadowElevation = 3.dp, modifier = modifier.widthIn(max = 560.dp).fillMaxWidth()) {
        Column(Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
            for (letter in letters) {
                val value = vm.memory.number(letter)
                val range = vm.letterRange(letter).around(value)
                val name = shownLetter(letter)
                Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(onClick = { playing = if (playing == letter) null else letter }, shapes = IconButtonDefaults.shapes()) {
                        if (playing == letter) Icon(Icons.Default.Pause, contentDescription = "Stop $name") else Icon(Icons.Default.PlayArrow, contentDescription = "Move $name by itself")
                    }
                    Slider(
                        value = (if (value.isFinite()) value else range.from).toFloat(),
                        onValueChange = { if (playing == letter) playing = null; set(letter, range.snap(it.toDouble())) },
                        valueRange = range.from.toFloat()..range.to.toFloat(),
                        modifier = Modifier.weight(1f).semantics { contentDescription = name; stateDescription = shownNumber(value) },
                    )
                    TextButton(onClick = { playing = null; editing = letter }, shapes = ButtonDefaults.shapes(), modifier = Modifier.widthIn(min = 92.dp).semantics { contentDescription = "$name = ${shownNumber(value)}, change it or its range" }) {
                        Text("$name = ${shownNumber(value)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1)
                    }
                }
            }
        }
    }

    editing?.let { letter ->
        val value = vm.memory.number(letter)
        val range = vm.letterRange(letter).around(value)
        NumberFieldsDialog(
            shownLetter(letter), listOf("Value", "From", "To"), listOf(value.takeIf { it.isFinite() }, range.from, range.to), onDismiss = { editing = null },
            problem = { (_, from, to) -> if (from < to) null else "From has to be less than To." },
        ) { (v, from, to) ->
            vm.setLetterRange(letter, LetterRange(from, to).around(v))
            set(letter, v)
        }
    }
}
