@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.ToolField
import com.l0gic0l.casiocalc.data.UnitSystem
import com.l0gic0l.casiocalc.math.tools.Dimension
import com.l0gic0l.casiocalc.math.tools.FormulaCatalog
import com.l0gic0l.casiocalc.math.tools.FormulaEngine
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.Relation
import com.l0gic0l.casiocalc.math.tools.Solution
import com.l0gic0l.casiocalc.math.tools.UnitDef
import com.l0gic0l.casiocalc.math.tools.Units
import com.l0gic0l.casiocalc.math.tools.Variable
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.Stack
import com.l0gic0l.casiocalc.ui.expressive.arriving
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlin.math.abs
import kotlin.math.truncate
import kotlinx.coroutines.launch

/** How one field's typed text reads: the unit in force, the SI value it gives (null if empty or unreadable). */
private class Reading(val unit: UnitDef, val unitChosen: Boolean, val si: Double?, val invalid: Boolean)

private fun read(v: Variable, field: ToolField?, system: UnitSystem): Reading {
    val chosen = field?.unit?.takeIf { it.isNotEmpty() }?.let { Units.find(v.dimension, it) }
    val unit = chosen ?: Units.default(v, system)
    val text = field?.text.orEmpty()
    if (text.isBlank()) return Reading(unit, chosen != null, null, false)
    // Only the base symbol is stripped, so a foreign unit typed into the box reads as invalid.
    val typed = Quantity.parse(text, Units.base(v.dimension).symbol) ?: return Reading(unit, chosen != null, null, true)
    val effective = if (typed.prefixed) Units.base(v.dimension) else unit
    return Reading(unit, chosen != null, effective.toSi(typed.value), false)
}

private fun editable(x: Double): String = Quantity.figures(x, 9).replace('−', '-')

/** True while a computed value picks its own unit, as the SI prefix that suits its size. */
private fun automatic(v: Variable, r: Reading) = !r.unitChosen && r.unit == Units.base(v.dimension)

/** A computed value as the row shows it: auto SI prefix until a unit is picked, then in that unit. */
private fun shown(v: Variable, r: Reading, si: Double, digits: Int): String {
    // A count is worth every one of its digits: 13983816 lottery tickets, not 13983800.
    if (v.dimension == Dimension.DIMENSIONLESS && si == truncate(si) && abs(si) < 1e12) return "${si.toLong()}".replace('-', '−')
    if (automatic(v, r)) return Quantity.format(si, v.dimension, digits)
    val unitText = if (r.unit.symbol.isEmpty()) "" else " ${r.unit.symbol}"
    return Quantity.figures(r.unit.fromSi(si), digits) + unitText
}

/** The same with its power of ten written out: 7.15 × 10⁻⁶ %. */
private fun pretty(value: String): String = value.substringBefore(' ').let { written(it) + value.drop(it.length) }

/** What a row holds, which sets its colours and the shape of its badge. */
private enum class RowState { EMPTY, TYPED, FOUND, WRONG }

@Composable
fun FormulaScreen(vm: CalcViewModel, set: FormulaSet, onBack: () -> Unit) {
    val prefs = vm.prefs
    val inputs = vm.toolInputs[set.id].orEmpty()
    val readings = set.variables.associate { it.key to read(it, inputs[it.key], prefs.toolUnits) }
    val given = readings.mapNotNull { (k, r) -> r.si?.let { k to it } }.toMap()
    val solution = remember(set, given) { FormulaEngine.solve(set, given) }
    val invalid = set.variables.filter { readings.getValue(it.key).invalid }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    fun copy(text: String) {
        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Classy Calc", text))) }
    }

    ToolScaffold(
        set.title, onBack,
        subtitle = remember(set) { FormulaCatalog.groups.values.firstOrNull { set in it.sets }?.title },
        actions = { TextButton(onClick = { vm.clearTool(set.id) }, shapes = ButtonDefaults.shapes()) { Text("Clear all") } },
    ) { m ->
        ToolPage(m) {
            FormulaHeader(set, solution, given, invalid, Modifier.arriving(0))
            Stack(set.variables) { v, shape ->
                val r = readings.getValue(v.key)
                val computed = if (v.key in given || r.invalid) null else solution.values[v.key]
                VariableRow(
                    variable = v,
                    reading = r,
                    field = inputs[v.key],
                    computed = computed,
                    caption = caption(v, solution, given[v.key], computed),
                    problem = solution.problems[v.key],
                    disputed = solution.conflict?.let { v.key in it.uses && v.key in given } == true,
                    shape = shape,
                    digits = prefs.toolDigits,
                    system = prefs.toolUnits,
                    onChange = { vm.setToolField(set.id, v.key, it) },
                    onCopy = ::copy,
                    modifier = Modifier.arriving(1 + set.variables.indexOf(v)),
                )
            }
        }
    }
}

/** The small line under a value: where it came from, or the name of the common value it matches. */
private fun caption(v: Variable, solution: Solution, given: Double?, computed: Double?): AnnotatedString? {
    val value = given ?: computed ?: return null
    val source = solution.source[v.key]
    if (computed != null && source != null) return buildAnnotatedString { append("from "); append(mathText(source.display)) }
    val name = v.presets.firstOrNull { abs(it.si - value) <= 1e-6 * abs(it.si) }?.name
    return when {
        computed != null -> AnnotatedString("default value" + (name?.let { ": $it" } ?: ""))
        else -> name?.let(::AnnotatedString)
    }
}

/** What still has to be typed, or what is wrong, over the formulas; those in use light up. */
@Composable
private fun FormulaHeader(set: FormulaSet, solution: Solution, given: Map<String, Double>, invalid: List<Variable>, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val wrong = buildList {
        solution.conflict?.let { add(mathText("These values do not agree with ${it.display}.")) }
        for (v in invalid) add(AnnotatedString("${v.name}: not a number this field can read."))
        for ((key, message) in solution.problems) add(mathText("${set.variables.first { it.key == key }.symbol}: $message"))
    }
    val solved = set.variables.all { it.key in solution.values }
    val state = when {
        wrong.isNotEmpty() -> RowState.WRONG
        solution.missing > 0 -> RowState.EMPTY
        else -> RowState.FOUND
    }
    Surface(shape = corner(28.dp), color = scheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                StatusBadge(state, solution.missing)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    when {
                        wrong.isNotEmpty() -> for (w in wrong) Text(w, style = MaterialTheme.typography.titleMedium, color = scheme.error)
                        solution.missing > 0 -> Text(
                            "Enter ${solution.missing} more value${if (solution.missing == 1) "" else "s"}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        else -> Text(if (solved) "All worked out" else "Another value finds the rest", style = MaterialTheme.typography.titleMedium)
                    }
                    set.note?.let { Text(mathText(it), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in set.relations) {
                    FormulaChip(
                        r,
                        when {
                            r === solution.conflict -> RowState.WRONG
                            solution.source.values.any { it === r } -> RowState.FOUND
                            else -> RowState.EMPTY
                        },
                    )
                }
            }
        }
    }
}

/** How many values are still wanted, then a tick; it changes shape on the way. */
@Composable
private fun StatusBadge(state: RowState, missing: Int) {
    val scheme = MaterialTheme.colorScheme
    val shape = rememberMorphingShape(
        when (state) {
            RowState.WRONG -> MaterialShapes.SoftBurst
            RowState.FOUND -> MaterialShapes.Sunny
            else -> MaterialShapes.Cookie9Sided
        },
    )
    val container by animateColorAsState(
        when (state) {
            RowState.WRONG -> scheme.error
            RowState.FOUND -> scheme.primary
            else -> scheme.secondaryContainer
        },
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "status",
    )
    val content = when (state) {
        RowState.WRONG -> scheme.onError
        RowState.FOUND -> scheme.onPrimary
        else -> scheme.onSecondaryContainer
    }
    val pop = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    // The text beside it says the same, so TalkBack skips the badge.
    Box(Modifier.size(52.dp).background(container, shape).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        AnimatedContent(
            state to missing,
            transitionSpec = { (scaleIn(pop, 0.4f) + fadeIn()) togetherWith (scaleOut(pop, 0.4f) + fadeOut()) },
            label = "status",
        ) { (s, n) ->
            when (s) {
                RowState.WRONG -> Icon(Icons.Default.PriorityHigh, contentDescription = null, tint = content)
                RowState.FOUND -> Icon(Icons.Default.Check, contentDescription = null, tint = content)
                else -> Text("$n", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = content)
            }
        }
    }
}

@Composable
private fun FormulaChip(r: Relation, state: RowState) {
    val scheme = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<androidx.compose.ui.graphics.Color>()
    val container by animateColorAsState(
        when (state) {
            RowState.WRONG -> scheme.errorContainer
            RowState.FOUND -> scheme.primaryContainer
            else -> scheme.surfaceContainerLowest
        },
        effects, label = "chip",
    )
    val content by animateColorAsState(
        when (state) {
            RowState.WRONG -> scheme.onErrorContainer
            RowState.FOUND -> scheme.onPrimaryContainer
            else -> scheme.onSurfaceVariant
        },
        effects, label = "chipText",
    )
    // A formula in use turns from a tag into a pill.
    val round by animateDpAsState(if (state == RowState.FOUND) 18.dp else 8.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chipShape")
    Surface(shape = corner(round.coerceAtLeast(0.dp)), color = container, contentColor = content) {
        Text(
            mathText(r.display),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp).semantics { contentDescription = spokenFormula(r.display) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VariableRow(
    variable: Variable,
    reading: Reading,
    field: ToolField?,
    computed: Double?,
    caption: AnnotatedString?,
    problem: String?,
    disputed: Boolean,
    shape: Shape,
    digits: Int,
    system: UnitSystem,
    onChange: (ToolField) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val units = Units.of(variable.dimension)
    val state = when {
        reading.invalid || problem != null || disputed -> RowState.WRONG
        reading.si != null -> RowState.TYPED
        computed != null -> RowState.FOUND
        else -> RowState.EMPTY
    }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val container by animateColorAsState(
        when (state) {
            RowState.WRONG -> scheme.errorContainer
            RowState.FOUND -> scheme.secondaryContainer
            else -> scheme.surfaceContainer
        },
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "row",
    )
    val content = when (state) {
        RowState.WRONG -> scheme.onErrorContainer
        RowState.FOUND -> scheme.onSecondaryContainer
        else -> scheme.onSurface
    }
    val quiet = if (state == RowState.WRONG || state == RowState.FOUND) content.copy(alpha = 0.85f) else scheme.onSurfaceVariant
    val focus = remember { FocusRequester() }

    /** Stores what was typed with its unit, so a later change of unit system cannot change its meaning. */
    fun type(text: String) {
        val standard = Units.default(variable, system).symbol
        val prefixed = Quantity.parse(text, Units.base(variable.dimension).symbol)?.prefixed == true
        val unit = when {
            // A typed SI prefix is in base units, so the unit goes back to the base unit.
            prefixed -> Units.base(variable.dimension).symbol
            else -> field?.unit?.ifEmpty { null } ?: standard
        }
        onChange(ToolField(text, if (text.isEmpty() && unit == standard) "" else unit))
    }

    Surface(
        shape = shape,
        color = container,
        contentColor = content,
        border = if (focused) BorderStroke(2.dp, scheme.primary) else null,
        // A tap beside the text still starts typing.
        modifier = modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { runCatching { focus.requestFocus() } } },
    ) {
        Row(
            Modifier.heightIn(min = 76.dp).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SymbolBadge(variable.symbol, state)
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp)) {
                // The field below carries the name for TalkBack and tests, so the title is not read twice.
                Text(variable.name, style = MaterialTheme.typography.labelLarge, color = quiet, modifier = Modifier.clearAndSetSemantics {})
                if (computed != null) {
                    val text = shown(variable, reading, computed, digits)
                    RollingText(
                        pretty(text),
                        Modifier
                            .fillMaxWidth()
                            .clip(corner(8.dp))
                            .combinedClickable(
                                onClickLabel = "Type over it",
                                onLongClickLabel = "Copy",
                                onClick = { onChange(ToolField(editable(reading.unit.fromSi(computed)), reading.unit.symbol)) },
                                onLongClick = { onCopy(text) },
                            )
                            .padding(vertical = 3.dp),
                        style = fitting(pretty(text)),
                        color = content,
                    )
                } else {
                    val style = MaterialTheme.typography.titleLarge.copy(color = content)
                    BasicTextField(
                        value = field?.text.orEmpty(),
                        onValueChange = ::type,
                        singleLine = true,
                        textStyle = style,
                        cursorBrush = SolidColor(scheme.primary),
                        interactionSource = interaction,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        decorationBox = { inner ->
                            Box(Modifier.padding(vertical = 4.dp)) {
                                if (field?.text.isNullOrEmpty()) Text("Enter value", style = style, color = scheme.outline, modifier = Modifier.clearAndSetSemantics {})
                                inner()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics {
                            contentDescription = variable.name
                            if (reading.invalid) error("Not a number this field can read")
                        },
                    )
                }
                caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = quiet) }
                problem?.let { Text(mathText(it), style = MaterialTheme.typography.bodySmall, color = content) }
            }
            if (!field?.text.isNullOrEmpty()) {
                IconButton(onClick = { type("") }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Clear ${variable.name}", modifier = Modifier.size(20.dp))
                }
            } else if (variable.presets.isNotEmpty()) {
                PresetMenu(variable, reading.unit, digits) { onChange(ToolField(editable(reading.unit.fromSi(it)), reading.unit.symbol)) }
            }
            if (units.size > 1) {
                UnitMenu(
                    label = if (computed != null && automatic(variable, reading)) "Auto" else reading.unit.label,
                    description = "${variable.name} unit",
                    units = units,
                    onPick = { onChange(ToolField(field?.text.orEmpty(), it.symbol)) },
                )
            }
        }
    }
}

/** The style for a computed value: smaller for long ones, so they stay on one line beside the buttons. */
@Composable
private fun fitting(text: String) = MaterialTheme.typography.titleLarge.let { style ->
    val length = text.length * LocalDensity.current.fontScale
    style.copy(
        fontWeight = FontWeight.Bold,
        fontSize = when {
            length <= 12 -> 24.sp
            length <= 15 -> 20.sp
            length <= 19 -> 16.sp
            else -> 13.sp
        },
    )
}

/** The variable's symbol on a shape that tells typed, found and empty rows apart. */
@Composable
private fun SymbolBadge(symbol: String, state: RowState) {
    val scheme = MaterialTheme.colorScheme
    val shape = rememberMorphingShape(
        when (state) {
            RowState.EMPTY -> MaterialShapes.Circle
            RowState.TYPED -> MaterialShapes.Cookie7Sided
            RowState.FOUND -> MaterialShapes.Cookie12Sided
            RowState.WRONG -> MaterialShapes.SoftBurst
        },
    )
    val container by animateColorAsState(
        when (state) {
            RowState.EMPTY -> scheme.surfaceContainerHighest
            RowState.TYPED -> scheme.primary
            RowState.FOUND -> scheme.tertiary
            RowState.WRONG -> scheme.error
        },
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "symbol",
    )
    val content = when (state) {
        RowState.EMPTY -> scheme.onSurfaceVariant
        RowState.TYPED -> scheme.onPrimary
        RowState.FOUND -> scheme.onTertiary
        RowState.WRONG -> scheme.onError
    }
    Box(Modifier.size(48.dp).background(container, shape).padding(6.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Text(
            mathText(symbol),
            style = MaterialTheme.typography.titleMedium,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 18.sp, stepSize = 1.sp),
        )
    }
}

/** The unit in force, opening the list of the others. */
@Composable
private fun UnitMenu(label: String, description: String, units: List<UnitDef>, onPick: (UnitDef) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val round by animateDpAsState(if (expanded) 10.dp else 20.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "unitShape")
    val turn by animateFloatAsState(if (expanded) 180f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "unitArrow")
    Box {
        Surface(
            onClick = { expanded = true },
            shape = corner(round.coerceAtLeast(0.dp)),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics {
                contentDescription = description
                role = Role.DropdownList
            },
        ) {
            Row(Modifier.heightIn(min = 40.dp).widthIn(min = 64.dp).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp).rotate(turn))
            }
        }
        DropdownMenu(expanded, { expanded = false }, shape = corner(20.dp)) {
            for (u in units) {
                DropdownMenuItem(
                    text = { Text(u.label) },
                    trailingIcon = if (u.label == label) ({ Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }) else null,
                    onClick = {
                        expanded = false
                        onPick(u)
                    },
                )
            }
        }
    }
}

/** Common values, such as the resistivity of copper, that fill the field in. */
@Composable
private fun PresetMenu(variable: Variable, unit: UnitDef, digits: Int, onPick: (Double) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Common values for ${variable.name}", modifier = Modifier.size(22.dp))
        }
        DropdownMenu(expanded, { expanded = false }, shape = corner(20.dp)) {
            for (p in variable.presets) {
                val value = (Quantity.figures(unit.fromSi(p.si), minOf(digits, 5)) + " " + unit.symbol).trim()
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(p.name)
                            // A name that is the value itself (16 bits) needs no second line.
                            if (value != p.name) Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    onClick = {
                        expanded = false
                        onPick(p.si)
                    },
                )
            }
        }
    }
}
