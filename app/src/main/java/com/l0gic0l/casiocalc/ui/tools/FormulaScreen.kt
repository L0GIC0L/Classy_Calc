package com.l0gic0l.casiocalc.ui.tools

import android.content.ClipData
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.data.ToolField
import com.l0gic0l.casiocalc.math.tools.FormulaEngine
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.UnitDef
import com.l0gic0l.casiocalc.math.tools.Units
import com.l0gic0l.casiocalc.math.tools.Variable
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.calculus.CheckNote
import com.l0gic0l.casiocalc.ui.calculus.ResultCard
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.MathContext

/** How one field's typed text reads: the unit in force, the SI value it gives (null if empty or unreadable). */
private class Reading(val unit: UnitDef, val unitChosen: Boolean, val si: Double?, val invalid: Boolean)

private fun read(v: Variable, field: ToolField?): Reading {
    val chosen = field?.unit?.takeIf { it.isNotEmpty() }?.let(Units::find)?.takeIf { it.dimension == v.dimension }
    val unit = chosen ?: checkNotNull(Units.find(v.defaultUnit))
    val text = field?.text.orEmpty()
    if (text.isBlank()) return Reading(unit, chosen != null, null, false)
    // Only the base symbol is stripped, so a foreign unit typed into the box reads as invalid.
    val typed = Quantity.parse(text, Units.base(v.dimension).symbol) ?: return Reading(unit, chosen != null, null, true)
    val effective = if (typed.prefixed) Units.base(v.dimension) else unit
    return Reading(unit, chosen != null, effective.toSi(typed.value), false)
}

/** Six significant figures, plain where that is readable and in E notation for the extremes. */
private fun sixFigures(x: Double): String {
    if (x == 0.0) return "0"
    val d = BigDecimal(x).round(MathContext(6)).stripTrailingZeros()
    val a = Math.abs(x)
    return (if (a in 1e-4..1e9) d.toPlainString() else d.toString()).replace("E+", "E").replace('-', '−')
}

private fun editable(x: Double): String = sixFigures(x).replace('−', '-')

/** A computed value as the card shows it: auto SI prefix until a unit is picked, then in that unit. */
private fun shown(v: Variable, r: Reading, si: Double): String {
    val base = Units.base(v.dimension)
    if (!r.unitChosen && r.unit == base) return Quantity.format(si, v.dimension)
    val unitText = if (r.unit.symbol.isEmpty()) "" else " ${r.unit.symbol}"
    return sixFigures(r.unit.fromSi(si)) + unitText
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FormulaScreen(vm: CalcViewModel, set: FormulaSet, onBack: () -> Unit) {
    val inputs = vm.toolInputs[set.id].orEmpty()
    val readings = set.variables.associate { it.key to read(it, inputs[it.key]) }
    val given = readings.mapNotNull { (k, r) -> r.si?.let { k to it } }.toMap()
    val solution = remember(set, given) { FormulaEngine.solve(set, given) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    fun copy(text: String) {
        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Classy Calc", text))) }
    }

    ToolScaffold(
        set.title, onBack,
        actions = { TextButton(onClick = { vm.clearTool(set.id) }) { Text("Clear all") } },
    ) { m ->
        ToolPage(m) {
            set.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            for (v in set.variables) {
                val r = readings.getValue(v.key)
                val computed = if (v.key in given) null else solution.values[v.key]
                VariableCard(
                    variable = v,
                    reading = r,
                    field = inputs[v.key],
                    computed = computed,
                    caption = when {
                        computed == null -> null
                        solution.source[v.key] != null -> "from ${solution.source.getValue(v.key).display}"
                        else -> "default value"
                    },
                    problem = solution.problems[v.key],
                    onChange = { vm.setToolField(set.id, v.key, it) },
                    onCopy = ::copy,
                )
            }
            val invalid = set.variables.filter { readings.getValue(it.key).invalid }
            ResultCard {
                solution.conflict?.let { CheckNote(false, "These values do not agree with ${it.display}.") }
                for (v in invalid) CheckNote(false, "${v.name}: not a number this field can read.")
                for ((key, msg) in solution.problems) {
                    val symbol = set.variables.first { it.key == key }.symbol
                    CheckNote(false, "$symbol: $msg")
                }
                if (solution.missing > 0) {
                    CheckNote(false, "Enter ${solution.missing} more value${if (solution.missing == 1) "" else "s"}")
                } else if (solution.conflict == null && solution.problems.isEmpty() && invalid.isEmpty() && given.isNotEmpty()) {
                    CheckNote(true, "The values agree with each other.")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun VariableCard(
    variable: Variable,
    reading: Reading,
    field: ToolField?,
    computed: Double?,
    caption: String?,
    problem: String?,
    onChange: (ToolField) -> Unit,
    onCopy: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val units = Units.of(variable.dimension)
    val auto = computed != null && !reading.unitChosen && reading.unit == Units.base(variable.dimension)
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The field below carries the name for TalkBack and tests, so the title is not read twice.
                Text(variable.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).clearAndSetSemantics {})
                Text(variable.symbol, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (computed != null) {
                    val text = shown(variable, reading, computed)
                    Text(
                        text,
                        style = MaterialTheme.typography.headlineSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp).combinedClickable(
                            onClick = {
                                onChange(ToolField(editable(reading.unit.fromSi(computed)), reading.unit.symbol))
                            },
                            onLongClick = { onCopy(text) },
                        ).padding(vertical = 12.dp),
                    )
                } else {
                    OutlinedTextField(
                        value = field?.text.orEmpty(),
                        onValueChange = { text ->
                            val typed = Quantity.parse(text, Units.base(variable.dimension).symbol)
                            // A typed SI prefix is in base units, so the unit goes back to the base unit.
                            val unit = if (typed?.prefixed == true) Units.base(variable.dimension).symbol else field?.unit.orEmpty()
                            onChange(ToolField(text, unit))
                        },
                        singleLine = true,
                        isError = reading.invalid || problem != null,
                        placeholder = { Text("Enter value") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        trailingIcon = {
                            if (!field?.text.isNullOrEmpty()) {
                                IconButton(onClick = { onChange(ToolField(unit = field.unit)) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear ${variable.name}")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).semantics { contentDescription = variable.name },
                    )
                }
                if (units.size > 1) {
                    UnitMenu(
                        label = if (auto) "Auto" else reading.unit.symbol,
                        description = "${variable.name} unit",
                        units = units,
                        onPick = { onChange(ToolField(field?.text.orEmpty(), it.symbol)) },
                    )
                }
            }
            if (computed != null && caption != null) {
                Text(caption, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            if (problem != null) Text(problem, style = MaterialTheme.typography.bodySmall, color = scheme.error)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitMenu(label: String, description: String, units: List<UnitDef>, onPick: (UnitDef) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded, { expanded = it }, modifier = Modifier.width(112.dp)) {
        Row(
            Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                .padding(start = 12.dp, end = 4.dp)
                .semantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, modifier = Modifier.weight(1f))
            ExposedDropdownMenuDefaults.TrailingIcon(expanded)
        }
        ExposedDropdownMenu(expanded, { expanded = false }) {
            for (u in units) {
                DropdownMenuItem(text = { Text(u.symbol) }, onClick = { expanded = false; onPick(u) })
            }
        }
    }
}
