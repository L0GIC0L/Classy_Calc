package com.l0gic0l.casiocalc.ui.graph

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumExtendedFloatingActionButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.Relation
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.parse.Parser
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.adaptive.EditorLayout
import com.l0gic0l.casiocalc.ui.adaptive.rememberEditSession
import com.l0gic0l.casiocalc.ui.components.EditorPanel
import com.l0gic0l.casiocalc.ui.components.barRoom
import com.l0gic0l.casiocalc.ui.expressive.arriving
import com.l0gic0l.casiocalc.ui.expressive.pressedStackShape
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold

private data class Editing(val index: Int, val second: Boolean)

/** The functions to draw, with a small picture of their graphs. */
@Composable
fun GraphListScreen(vm: CalcViewModel, onBack: () -> Unit, onDraw: () -> Unit, onTable: () -> Unit, onSettings: () -> Unit) {
    val session = rememberEditSession<Editing>()
    var showWindow by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val palette = graphPalette()

    val input = remember(session.opened) {
        val e = session.shown
        InputState(if (e == null) MathRow() else vm.graphFunctions[e.index].let { if (e.second) it.expr2 else it.expr })
    }

    fun save() {
        val e = session.current ?: return
        val row = input.row.copy()
        if (!row.isEmpty) {
            try {
                Parser.parse(row)
            } catch (ex: CalcException) {
                error = ex.kind.message
                return
            }
        }
        val f = vm.graphFunctions[e.index]
        vm.setGraphFunction(e.index, if (e.second) f.copy(expr2 = row, enabled = true) else f.copy(expr = row, enabled = true))
        error = null
        if (f.type == GraphType.PARAM && !e.second) session.open(Editing(e.index, true)) else session.close()
    }

    ToolScaffold(
        "Graph", onBack, typing = session.current != null,
        floating = {
            // Out of the way of the keypad.
            AnimatedVisibility(session.current == null, enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(), exit = scaleOut() + fadeOut()) {
                MediumExtendedFloatingActionButton(onClick = onDraw, icon = { Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null) }, text = { Text("Draw") })
            }
        },
    ) { m ->
        EditorLayout(
            editing = session.current != null,
            modifier = m,
            content = { cm ->
                Box(cm, contentAlignment = Alignment.TopCenter) {
                    LazyColumn(Modifier.widthIn(max = 720.dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp + barRoom), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        item(key = "preview") {
                            Overview(vm, palette, onDraw, onWindow = { showWindow = true }, onTable, Modifier.arriving(0).padding(bottom = 12.dp))
                        }
                        itemsIndexed(vm.graphFunctions, key = { i, _ -> i }) { i, _ ->
                            FunctionCard(
                                index = i,
                                vm = vm,
                                palette = palette,
                                editing = session.current,
                                // Only the first screenful arrives; the rest is there when it scrolls in.
                                modifier = if (i < 8) Modifier.arriving(i + 1) else Modifier,
                                onEdit = { second -> session.open(Editing(i, second)); error = null },
                            )
                        }
                    }
                }
            },
            editor = { shape, em ->
                session.shown?.let { e ->
                    val f = vm.graphFunctions[e.index]
                    val label = when (f.type) {
                        GraphType.PARAM -> if (e.second) "Yt${e.index + 1}=" else "Xt${e.index + 1}="
                        else -> f.type.label.dropLast(1) + "${e.index + 1}${f.side.sign}"
                    }
                    val xVar = when (f.type) {
                        GraphType.Y -> Tokens.X
                        GraphType.R -> Tokens.THETA
                        GraphType.PARAM -> Tokens.T
                        GraphType.X -> Tokens.letter('Y')
                    }
                    EditorPanel(
                        vm, label, input, onDone = ::save, onCancel = { session.close(); error = null }, active = session.current != null,
                        shape = shape, modifier = em, error = error, xVar = xVar, onSetup = onSettings,
                    )
                }
            },
        )
    }
    if (showWindow) ViewWindowDialog(vm, onDismiss = { showWindow = false })
}

/** The graphs in small, as they will be drawn, with the part of the plane they show. */
@Composable
private fun Overview(vm: CalcViewModel, palette: List<Color>, onDraw: () -> Unit, onWindow: () -> Unit, onTable: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val version = vm.memory.version
    val (plots, _) = remember(vm.graphFunctions.toList(), vm.settings, palette, version) { preparePlots(vm.graphFunctions, vm.memory, vm.settings, palette) }
    val w = vm.viewWindow
    val unit = vm.settings.angle
    val drawn by rememberDrawIn(vm.prefs.graphDrawIn, replay = plots.joinToString { "${it.index}" })
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // Upright like the graph screen of a phone, so the curves have the same proportions here.
            Surface(onClick = onDraw, shape = corner(24.dp), color = scheme.surfaceContainerLowest) {
                Canvas(Modifier.size(132.dp, 188.dp).semantics { contentDescription = "Small picture of the graphs" }) {
                    val vp = Viewport(w.xmin, w.xmax, w.ymin, w.ymax, size.width, size.height)
                    val x = vp.sx(0.0)
                    val y = vp.sy(0.0)
                    val axis = scheme.outlineVariant
                    if (y in 0f..size.height) drawLine(axis, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    if (x in 0f..size.width) drawLine(axis, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                    for (p in plots) drawPlot(vp, p, w, 2.5.dp.toPx(), drawn) { q, t -> pointOf(q, t, unit) }
                }
            }
            Column(Modifier.weight(1f).height(188.dp).padding(end = 4.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        when (plots.size) { 0 -> "No graphs yet"; 1 -> "1 graph"; else -> "${plots.size} graphs" },
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    )
                    if (plots.isEmpty()) {
                        Text("Tap a line below to type a function.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    } else {
                        Span("x", w.xmin, w.xmax)
                        Span("y", w.ymin, w.ymax)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    OverviewButton(Icons.Default.AspectRatio, "View window", 0, onWindow)
                    OverviewButton(Icons.Default.TableChart, "Table", 1, onTable)
                }
            }
        }
    }
}

@Composable
private fun Span(name: String, from: Double, to: Double) {
    Text("$name from ${compactNumber(from).replace('-', '−')} to ${compactNumber(to).replace('-', '−')}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
}

@Composable
private fun OverviewButton(icon: ImageVector, text: String, index: Int, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Surface(
        onClick = onClick, shape = pressedStackShape(index, 2, pressed), color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        interactionSource = interaction, modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 12.dp))
        }
    }
}

/** One function: its badge, which changes kind and colour, what it is, and whether it is drawn. */
@Composable
private fun FunctionCard(index: Int, vm: CalcViewModel, palette: List<Color>, editing: Editing?, modifier: Modifier, onEdit: (Boolean) -> Unit) {
    val f = vm.graphFunctions[index]
    val scheme = MaterialTheme.colorScheme
    val chosen = editing?.index == index
    val count = vm.graphFunctions.size
    val container by animateColorAsState(if (chosen) scheme.primaryContainer else scheme.surfaceContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "function")
    Surface(shape = pressedStackShape(index, count, chosen), color = container, contentColor = if (chosen) scheme.onPrimaryContainer else scheme.onSurface, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.heightIn(min = 68.dp).padding(start = 12.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            FunctionBadge(index, f, palette) { vm.setGraphFunction(index, it) }
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                ExpressionLine(f.expr, if (f.type == GraphType.PARAM) "Xt${index + 1}" else "${f.type.label.dropLast(1)}${index + 1}", f.side.sign) { onEdit(false) }
                if (f.type == GraphType.PARAM) ExpressionLine(f.expr2, "Yt${index + 1}") { onEdit(true) }
            }
            if (!f.isEmpty) {
                Switch(
                    f.enabled, onCheckedChange = { vm.setGraphFunction(index, f.copy(enabled = it)) },
                    thumbContent = if (f.enabled) ({ Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }) else null,
                    modifier = Modifier.semantics { contentDescription = "Draw graph ${index + 1}" },
                )
            }
        }
    }
}

/** The name of a function in its colour: a cookie when it is drawn, a plain circle when it is not. Its menu has the kinds and colours. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FunctionBadge(index: Int, f: GraphFunction, palette: List<Color>, onChange: (GraphFunction) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    val drawn = f.enabled && !f.isEmpty
    val colour by animateColorAsState(if (drawn) palette[f.colorIndex % palette.size] else scheme.surfaceContainerHighest, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "badge")
    val name = f.type.label.let { if (f.type == GraphType.PARAM) "T" else it.dropLast(1) } + "${index + 1}"
    Box {
        Surface(
            onClick = { menu = true },
            shape = rememberMorphingShape(if (menu) MaterialShapes.SoftBurst else if (drawn) MaterialShapes.Cookie9Sided else MaterialShapes.Circle),
            color = colour,
            contentColor = if (drawn) scheme.surface else scheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "$name: kind and colour" },
        ) {
            Box(contentAlignment = Alignment.Center) { Text(name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.clearAndSetSemantics {}) }
        }
        DropdownMenu(menu, { menu = false }, shape = corner(20.dp), containerColor = scheme.surfaceContainerLow, modifier = Modifier.padding(horizontal = 4.dp)) {
            GraphType.entries.forEachIndexed { i, t ->
                SelectableDropdownMenuItem(
                    selected = t == f.type,
                    onClick = { onChange(f.copy(type = t)); menu = false },
                    text = { Text(kindName(t)) },
                    shapes = MenuDefaults.itemShape(i, GraphType.entries.size),
                    selectedLeadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp)) },
                )
            }
            if (f.sided) Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Relation.entries.forEach { r -> SignButton(r, r == f.relation) { onChange(f.copy(relation = r)) } }
            }
            Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                palette.forEachIndexed { i, c -> ColourDot(c, i == f.colorIndex % palette.size, "Colour ${i + 1}") { onChange(f.copy(colorIndex = i)) } }
            }
        }
    }
}

private fun kindName(t: GraphType) = when (t) {
    GraphType.Y -> "Y = f(X)"
    GraphType.R -> "r = f(θ), polar"
    GraphType.PARAM -> "X and Y = f(T)"
    GraphType.X -> "X = f(Y)"
}

/** One of the signs between the letter and the function: anything but = shades a side of the graph. */
@Composable
private fun SignButton(r: Relation, chosen: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(48.dp).padding(2.dp).clip(corner(if (chosen) 22.dp else 12.dp)).background(if (chosen) scheme.primary else scheme.surfaceContainerHighest)
            .selectable(chosen, role = Role.RadioButton, onClick = onClick).semantics { contentDescription = r.spoken.replaceFirstChar { it.uppercase() } },
        contentAlignment = Alignment.Center,
    ) { Text(r.sign, style = MaterialTheme.typography.titleLarge, color = if (chosen) scheme.onPrimary else scheme.onSurface, modifier = Modifier.clearAndSetSemantics {}) }
}

@Composable
private fun ColourDot(colour: Color, chosen: Boolean, name: String, onClick: () -> Unit) {
    val size by animateFloatAsState(if (chosen) 32f else 24f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "dot")
    Box(Modifier.size(40.dp).clip(CircleShape).selectable(chosen, role = Role.RadioButton, onClick = onClick).semantics { contentDescription = name }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(size.dp).background(colour, CircleShape), contentAlignment = Alignment.Center) {
            if (chosen) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ExpressionLine(row: MathRow, name: String, sign: String = "=", onClick: () -> Unit) {
    val spoken = if (row.isEmpty) "$name: empty" else "$name $sign ${RowText.linear(row)}"
    Box(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(corner(16.dp)).clickable(onClickLabel = "Edit", onClick = onClick).clearAndSetSemantics { contentDescription = spoken }
            .padding(horizontal = 8.dp).horizontalScroll(rememberScrollState()),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (row.isEmpty) Text("—", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.outline) else Row(verticalAlignment = Alignment.CenterVertically) {
            if (sign != "=") Text("$sign ", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            MathView(row, fontSize = 22.sp)
        }
    }
}
