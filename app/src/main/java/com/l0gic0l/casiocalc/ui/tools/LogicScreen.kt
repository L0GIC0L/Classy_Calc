package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.LogicTable
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.theme.corner

/** A Boolean expression with its truth table, its Karnaugh map and its shortest forms. */
@Composable
fun LogicScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "logic", "expression" to "A·B + A′·C + B·C")
    ToolScreen("Logic", onBack, form) {
        val text = form["expression"]
        val read = remember(text) { runCatching { LogicTable.of(text) } }
        ToolEntries(form, Entry("expression", "Expression", "e.g. A·B + C′", keyboard = KeyboardType.Text, capitals = KeyboardCapitalization.Characters, error = read.exceptionOrNull()?.message?.takeIf { text.isNotBlank() }))
        // Signs that phone keyboards hide.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((sign, name) in listOf("·" to "and", "+" to "or", "′" to "not", "⊕" to "exclusive or", "(" to "open bracket", ")" to "close bracket")) {
                FilledTonalButton(onClick = { form["expression"] = text + sign }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).semantics { contentDescription = "Add $name" }) {
                    Text(sign, style = MaterialTheme.typography.titleMedium, modifier = Modifier.clearAndSetSemantics {})
                }
            }
        }
        val table = read.getOrNull() ?: return@ToolScreen
        AnswerCard("Shortest sum of products", table.sumOfProducts)
        AnswerLines(
            listOf(
                Line("Shortest product of sums", table.productOfSums),
                Line("Minterms", if (table.minterms.isEmpty()) "none" else "Σm(${table.minterms.joinToString(", ")})"),
                Line("Maxterms", if (table.maxterms.isEmpty()) "none" else "ΠM(${table.maxterms.joinToString(", ")})"),
            ),
        )
        if (table.variables.size in 2..4) {
            SectionTitle("Karnaugh map")
            Karnaugh(table)
        }
        SectionTitle("Truth table")
        Truth(table)
        ToolNote("AND, OR, NOT, XOR, NAND, NOR and XNOR work as words too. ! or ~ in front means not, as ′ does behind.")
    }
}

/** An output: 1 filled, 0 empty. The colour changes softly while the expression is typed. */
@Composable
private fun Output(on: Boolean, modifier: Modifier, note: String? = null) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (on) scheme.primary else scheme.surfaceContainerHighest, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "output")
    val ink = if (on) scheme.onPrimary else scheme.onSurfaceVariant
    Box(modifier.background(fill, corner(10.dp)), contentAlignment = Alignment.Center) {
        Text(if (on) "1" else "0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
        note?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.75f), modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 2.dp).clearAndSetSemantics {}) }
    }
}

/** Neighbours in this order differ in one variable, which is what makes groups visible. */
private fun gray(bits: Int) = List(1 shl bits) { it xor (it shr 1) }

@Composable
private fun Karnaugh(table: LogicTable) {
    val names = table.variables
    val down = names.size / 2
    val across = names.size - down
    fun word(value: Int, bits: Int) = value.toString(2).padStart(bits, '0')
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(shape = corner(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${names.take(down).joinToString("")} \\ ${names.drop(down).joinToString("")}", style = MaterialTheme.typography.labelMedium, color = quiet, modifier = Modifier.width(56.dp))
                for (c in gray(across)) Text(word(c, across), style = MaterialTheme.typography.labelLarge, color = quiet, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
            for (r in gray(down)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(word(r, down), style = MaterialTheme.typography.labelLarge, color = quiet, textAlign = TextAlign.Center, modifier = Modifier.width(56.dp))
                    for (c in gray(across)) (r shl across or c).let { Output(table.outputs[it], Modifier.weight(1f).height(52.dp), "$it") }
                }
            }
        }
    }
}

@Composable
private fun Truth(table: LogicTable) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(24.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("", Modifier.width(36.dp))
                for (v in table.variables) Text("$v", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = scheme.primary)
                Text("Output", Modifier.weight(1.6f), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, color = scheme.primary)
            }
            for (row in 0 until table.rows) {
                val inputs = table.variables.indices.map { table.input(row, it) }
                Row(
                    Modifier.height(34.dp).clearAndSetSemantics {
                        contentDescription = table.variables.zip(inputs).joinToString { (v, on) -> "$v ${if (on) 1 else 0}" } + " gives " + if (table.outputs[row]) "1" else "0"
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("$row", Modifier.width(36.dp), style = MaterialTheme.typography.labelMedium, color = scheme.outline)
                    for (on in inputs) Text(if (on) "1" else "0", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = if (on) scheme.onSurface else scheme.outline)
                    Output(table.outputs[row], Modifier.weight(1.6f).padding(horizontal = 8.dp).height(30.dp))
                }
            }
        }
    }
}
