package com.l0gic0l.casiocalc.ui.graph

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.TableRange
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.components.NumberFieldsDialog
import com.l0gic0l.casiocalc.ui.components.barRoom
import com.l0gic0l.casiocalc.ui.expressive.Badge
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.ShapeBadge
import com.l0gic0l.casiocalc.ui.expressive.arriving
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.motion.pressScale
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.NothingYet
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

/** Compact number text for table cells: up to 6 significant digits. */
fun compactNumber(v: Double): String = when {
    v.isNaN() || v.isInfinite() -> "ERROR"
    v == 0.0 -> "0"
    abs(v) >= 1e6 || abs(v) < 1e-4 -> "%.4e".format(Locale.US, v).replace("e+0", "E").replace("e-0", "E-").replace("e+", "E").replace("e-", "E-")
    else -> "%.6g".format(Locale.US, v).let { s -> if (s.contains('.')) s.trimEnd('0').trimEnd('.') else s }
}

/** The values of the Y= functions over a range of x. */
@Composable
fun TableScreen(vm: CalcViewModel, onBack: () -> Unit) {
    var showRange by remember { mutableStateOf(false) }
    val palette = graphPalette()
    val (plots, _) = remember(vm.graphFunctions.toList(), vm.settings, palette, vm.memory.version) {
        preparePlots(vm.graphFunctions, vm.memory, vm.settings, palette)
    }
    val yPlots = plots.filter { it.fn.type == GraphType.Y }
    val r = vm.tableRange
    val xs = remember(r) {
        val n = ((r.end - r.start) / r.step).toLong()
        if (r.step <= 0 || n < 0) emptyList() else (0..minOf(n, 999)).map { r.start + it * r.step }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    ToolScaffold("Table", onBack, actions = { if (yPlots.isNotEmpty() && xs.isNotEmpty()) ShareButton { scope.launch { context.shareTable(xs, yPlots) } } }) { m ->
        if (yPlots.isEmpty()) {
            Box(m.fillMaxSize(), contentAlignment = Alignment.Center) { NothingYet(Icons.Default.TableChart, "Enter Y= functions in Graph mode first.") }
            return@ToolScaffold
        }
        BoxWithConstraints(m.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            // The columns share the width, or scroll sideways together where there are too many.
            val room = min(maxWidth, 720.dp) - 32.dp
            val cell = ((room - 24.dp) / (yPlots.size + 1)).coerceAtLeast(96.dp)
            val scroll = rememberScrollState()
            Column(Modifier.width(room)) {
                RangeRow(r) { showRange = true }
                // x stays where it is.
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Heading("X", null, cell)
                    Row(Modifier.horizontalScroll(scroll)) { for (p in yPlots) Heading("Y${p.index + 1}", p.color, cell) }
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp + barRoom), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    itemsIndexed(xs) { i, x ->
                        Surface(shape = stackShape(i, xs.size), color = MaterialTheme.colorScheme.surfaceContainer, modifier = (if (i < 12) Modifier.arriving(i + 1) else Modifier).fillMaxWidth()) {
                            Row(Modifier.padding(horizontal = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                Cell(compactNumber(x), cell, first = true)
                                Row(Modifier.horizontalScroll(scroll)) { for (p in yPlots) Cell(compactNumber(p.f.eval(x)), cell) }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showRange) {
        NumberFieldsDialog(
            "Table range", listOf("Start", "End", "Step"), listOf(r.start, r.end, r.step), onDismiss = { showRange = false }, perRow = 3,
            problem = { v -> if (v[2] <= 0) "The step must be more than 0." else if (v[1] < v[0]) "The end must not come before the start." else null },
        ) { v -> vm.updateTableRange(TableRange(v[0], v[1], v[2])) }
    }
}

/** Which values of x are in the table; a tap changes them. */
@Composable
private fun RangeRow(r: TableRange, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Surface(onClick = onClick, shape = corner(24.dp), color = scheme.surfaceContainerHigh, interactionSource = interaction, modifier = Modifier.padding(top = 8.dp).fillMaxWidth().arriving(0).pressScale(interaction, 0.97f)) {
        Row(Modifier.heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            val pressed by interaction.collectIsPressedAsState()
            ShapeBadge(Icons.Default.Tune, Badge.GEM, scheme.secondaryContainer, scheme.onSecondaryContainer, size = 44.dp, active = pressed)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Table range", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                RollingText("${shownNumber(r.start)} … ${shownNumber(r.end)}, step ${shownNumber(r.step)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

internal fun shownNumber(v: Double) = compactNumber(v).replace('-', '−')

@Composable
private fun Heading(text: String, colour: Color?, width: Dp) {
    Row(Modifier.width(width).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        if (colour != null) Box(Modifier.size(12.dp).background(colour, CircleShape))
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun Cell(text: String, width: Dp, first: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val none = text == "ERROR"
    Text(
        if (none) text else text.replace('-', '−'),
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (first) FontWeight.Bold else FontWeight.Normal, fontSize = if (none) 13.sp else 17.sp),
        color = if (none) scheme.error else if (first) scheme.primary else scheme.onSurface,
        modifier = Modifier.width(width).padding(horizontal = 8.dp),
        maxLines = 1,
    )
}
