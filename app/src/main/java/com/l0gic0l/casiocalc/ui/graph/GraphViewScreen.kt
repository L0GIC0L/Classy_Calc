package com.l0gic0l.casiocalc.ui.graph

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.math.eval.Trig
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.graph.GraphSolve
import com.l0gic0l.casiocalc.math.numeric.Numeric
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.components.NumberFieldsDialog
import com.l0gic0l.casiocalc.ui.components.ToolBar
import com.l0gic0l.casiocalc.ui.components.ToolButton
import com.l0gic0l.casiocalc.ui.components.ToolMenu
import com.l0gic0l.casiocalc.ui.components.appBarInsets
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.pressedStackShape
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.math.spokenAs
import com.l0gic0l.casiocalc.ui.motion.Glide
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.motion.rememberSeconds
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.NothingYet
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.launch

/** What the canvas is doing: free pan/zoom, tracing a graph, or showing a G-Solv result. */
private sealed class Mode {
    data object Pan : Mode()
    data class Trace(val plot: Int, val param: Double) : Mode()
    data class Result(
        val title: String,
        val plot: Plot?,
        val points: List<Pair<Double, Double>>,
        val index: Int = 0,
        val area: Pair<Double, Double>? = null,
        /** The graph on the other side of the area, where that is not the x axis. */
        val other: Plot? = null,
        val value: String? = null,
        /** Works it out again once the graphs have moved. */
        val again: ((List<Plot>) -> Unit)? = null,
    ) : Mode()
}

private enum class Solve(val label: String) {
    ROOT("Root"), MAX("Max"), MIN("Min"), Y_ICEPT("Y-Intercept"), ISECT("Intersection"),
    Y_CAL("Y-Cal"), X_CAL("X-Cal"), INTEGRAL("∫dx"), AREA("Area between");

    /** How many graphs it is about. */
    val graphs get() = if (this == ISECT || this == AREA) 2 else 1
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraphViewScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val palette = graphPalette()
    // The functions may read letters from the memory.
    val (plots, errors) = remember(vm.graphFunctions.toList(), vm.settings, palette, vm.memory.version) {
        preparePlots(vm.graphFunctions, vm.memory, vm.settings, palette)
    }
    val letters = remember(vm.graphFunctions.toList()) { lettersOf(vm.graphFunctions) }
    var sliders by rememberSaveable { mutableStateOf(false) }
    var mode by remember { mutableStateOf<Mode>(Mode.Pan) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var zoomMenu by remember { mutableStateOf(false) }
    var solveMenu by remember { mutableStateOf(false) }
    var showWindow by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Solve?>(null) }
    var picked by remember { mutableStateOf<List<Plot>?>(null) }
    var message by remember { mutableStateOf<String?>(if (errors.isNotEmpty()) "Syntax ERROR in ${errors.joinToString()}" else null) }
    val formatter = vm.formatter()
    val unit = vm.settings.angle
    val yPlots = plots.filter { it.fn.type == GraphType.Y }

    fun fmt(v: Double) = if (v.isNaN()) "—" else formatter.decimalString(v).replace('-', '−')

    fun pointOf(p: Plot, t: Double) = pointOf(p, t, unit)

    // What is on the screen. A zoom or a new window glides there; a finger moves it at once.
    val shown = remember { Glide(vm.viewWindow.edges()) }
    val moving = decorativeMotion()
    val glide = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    LaunchedEffect(vm.viewWindow) {
        val edges = vm.viewWindow.edges()
        if (edges == shown.target) return@LaunchedEffect
        if (moving) shown.glide(edges, glide) else shown.jump(edges)
    }

    // The stored default window is square on the calculator's screen; make it square on this one.
    LaunchedEffect(size) {
        if (size.width > 0 && vm.viewWindow == ViewWindow()) {
            val square = Zoom.initial(vm.viewWindow, size.height.toDouble() / size.width)
            shown.jump(square.edges())
            vm.updateViewWindow(square)
        }
    }

    fun runSolve(kind: Solve, chosen: List<Plot>, inputs: List<Double> = emptyList(), before: Mode.Result? = null) {
        val w = vm.viewWindow
        val p = chosen.first()
        val found = when (kind) {
            Solve.ROOT -> Mode.Result("Root", p, GraphSolve.roots(p.f, w.xmin, w.xmax).map { it to 0.0 })
            Solve.MAX -> Mode.Result("Maximum", p, GraphSolve.extrema(p.f, w.xmin, w.xmax, true))
            Solve.MIN -> Mode.Result("Minimum", p, GraphSolve.extrema(p.f, w.xmin, w.xmax, false))
            Solve.Y_ICEPT -> Mode.Result("Y-Intercept", p, listOf(0.0 to p.f.eval(0.0)).filter { it.second.isFinite() })
            Solve.ISECT -> {
                val q = chosen[1]
                Mode.Result("Intersection", p, GraphSolve.intersections(p.f, q.f, w.xmin, w.xmax).map { it to p.f.eval(it) })
            }
            Solve.Y_CAL -> Mode.Result("Y-Cal", p, listOf(inputs[0] to p.f.eval(inputs[0])).filter { it.second.isFinite() })
            Solve.X_CAL -> Mode.Result("X-Cal", p, GraphSolve.xForY(p.f, inputs[0], w.xmin, w.xmax).map { it to inputs[0] })
            Solve.INTEGRAL -> {
                val a = min(inputs[0], inputs[1])
                val b = max(inputs[0], inputs[1])
                val v = runCatching { Numeric.integrate({ p.f.eval(it) }, inputs[0], inputs[1]) }.getOrNull()
                Mode.Result("∫dx", p, emptyList(), area = a to b, value = v?.let { "∫dx = " + fmt(it) } ?: "Math ERROR")
            }
            Solve.AREA -> {
                val v = GraphSolve.areaBetween(p.f, chosen[1].f, inputs[0], inputs[1])
                Mode.Result("to ${chosen[1].label}", p, emptyList(), area = min(inputs[0], inputs[1]) to max(inputs[0], inputs[1]), other = chosen[1], value = if (v.isFinite()) "Area = " + fmt(v) else "Math ERROR")
            }
        }
        val slots = chosen.map { it.index }
        mode = found.copy(
            index = (before?.index ?: 0).coerceIn(0, max(0, found.points.size - 1)),
            again = { moved -> slots.mapNotNull { i -> moved.firstOrNull { it.index == i } }.takeIf { it.size == slots.size }?.let { runSolve(kind, it, inputs, mode as? Mode.Result) } },
        )
        if (before == null && found.points.isEmpty() && found.value == null) message = "Not found"
    }

    // A result is about the graphs as they are, so it moves along when a letter changes.
    LaunchedEffect(plots) { (mode as? Mode.Result)?.let { r -> if (r.plot != null && r.plot !in plots) r.again?.invoke(plots) } }

    fun startSolve(kind: Solve) {
        if (yPlots.isEmpty()) {
            message = "G-Solv works on Y= graphs"
            return
        }
        val needed = kind.graphs
        if (yPlots.size < needed) {
            message = "Needs two Y= graphs"
            return
        }
        pending = kind
        picked = if (yPlots.size == needed) yPlots else null
    }

    val picture = rememberGraphicsLayer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val share: () -> Unit = { if (picture.size.width > 0) scope.launch { context.shareGraph(picture.toImageBitmap(), plots) } }

    // In landscape the graph gets the height; the back button moves into the tool bar.
    val short = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < 480.dp
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (!short) TopAppBar(
                windowInsets = appBarInsets,
                title = { Text("Graph", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                actions = { if (plots.isNotEmpty()) ShareButton(share) },
            )
        },
        bottomBar = {
            ToolBar {
                if (short) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
                ToolButton(Icons.Default.TouchApp, "Trace", active = mode is Mode.Trace, onClick = {
                    mode = if (mode is Mode.Trace || plots.isEmpty()) Mode.Pan else {
                        val p = plots.first()
                        val w = vm.viewWindow
                        Mode.Trace(0, when (p.fn.type) {
                            GraphType.Y -> (w.xmin + w.xmax) / 2
                            GraphType.X -> (w.ymin + w.ymax) / 2
                            else -> w.tmin
                        })
                    }
                }, modifier = Modifier.weight(1f))
                Box(Modifier.weight(1f)) {
                    ToolButton(Icons.Default.ZoomIn, "Zoom", onClick = { zoomMenu = true }, active = zoomMenu, modifier = Modifier.fillMaxWidth())
                    val aspect = if (size.width > 0) size.height.toDouble() / size.width else 1.0
                    ToolMenu(
                        zoomMenu, { zoomMenu = false },
                        listOf<Pair<String, (ViewWindow) -> ViewWindow>>(
                            "Zoom in ×2" to { w -> Zoom.factor(w, 0.5) },
                            "Zoom out ×2" to { w -> Zoom.factor(w, 2.0) },
                            "Auto (fit Y)" to { w -> Zoom.auto(w, yPlots) },
                            "Standard ±10" to { w -> Zoom.standard(w) },
                            "Trig" to { w -> Zoom.trig(w, unit) },
                            "Initial" to { w -> Zoom.initial(w, aspect) },
                            "Square" to { w -> Zoom.square(w, aspect) },
                        ).map { (label, zoom) ->
                            label to {
                                vm.updateViewWindow(zoom(vm.viewWindow))
                                if (mode is Mode.Result) mode = Mode.Pan
                            }
                        },
                    )
                }
                Box(Modifier.weight(1f)) {
                    ToolButton(Icons.Default.Calculate, "G-Solv", onClick = { solveMenu = true }, active = solveMenu || mode is Mode.Result, modifier = Modifier.fillMaxWidth())
                    ToolMenu(solveMenu, { solveMenu = false }, Solve.entries.map { s -> s.label to { startSolve(s) } })
                }
                if (letters.isNotEmpty()) ToolButton(Icons.Default.Tune, "Sliders", active = sliders, onClick = { sliders = !sliders }, modifier = Modifier.weight(1f))
                ToolButton(Icons.Default.AspectRatio, "V-Win", onClick = { showWindow = true }, modifier = Modifier.weight(1f))
                if (short && plots.isNotEmpty()) ShareButton(share)
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            GraphCanvas(
                vm = vm,
                picture = picture,
                shown = shown,
                plots = plots,
                mode = mode,
                pointOf = ::pointOf,
                onSize = { size = it },
                onTrace = { t -> (mode as? Mode.Trace)?.let { mode = it.copy(param = t) } },
            )
            val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
            AnimatedContent(
                mode, Modifier.align(Alignment.TopCenter).padding(12.dp),
                transitionSpec = { (slideInVertically(slide) { -it } + fadeIn()) togetherWith (slideOutVertically(slide) { -it } + fadeOut()) using SizeTransform(clip = false) },
                contentAlignment = Alignment.TopCenter,
                // Moving along a curve is the same card with other numbers.
                contentKey = { it::class },
                label = "info",
            ) { m ->
                when (m) {
                    is Mode.Trace -> plots.getOrNull(m.plot)?.let { p ->
                        val (x, y) = pointOf(p, m.param)
                        InfoCard(
                            p = p,
                            lines = buildList {
                                if (p.fn.type == GraphType.R) add("θ=${fmt(Trig.fromRadians(m.param, unit))}   r=${fmt(p.f.eval(Trig.fromRadians(m.param, unit)))}")
                                if (p.fn.type == GraphType.PARAM) add("T=${fmt(m.param)}")
                                add("X=${fmt(x)}   Y=${fmt(y)}")
                            },
                            onPrev = { mode = m.copy(param = m.param - step(p, vm.viewWindow)) },
                            onNext = { mode = m.copy(param = m.param + step(p, vm.viewWindow)) },
                            onUp = { mode = m.copy(plot = (m.plot + plots.size - 1) % plots.size) },
                            onDown = { mode = m.copy(plot = (m.plot + 1) % plots.size) },
                            onClose = { mode = Mode.Pan },
                        )
                    }
                    is Mode.Result -> {
                        val pt = m.points.getOrNull(m.index)
                        InfoCard(
                            p = m.plot,
                            title = m.title + if (m.points.size > 1) "  ${m.index + 1}/${m.points.size}" else "",
                            roll = true,
                            lines = listOfNotNull(pt?.let { "X=${fmt(it.first)}   Y=${fmt(it.second)}" }, m.value),
                            onPrev = if (m.points.size > 1) ({ mode = m.copy(index = (m.index + m.points.size - 1) % m.points.size) }) else null,
                            onNext = if (m.points.size > 1) ({ mode = m.copy(index = (m.index + 1) % m.points.size) }) else null,
                            onClose = { mode = Mode.Pan },
                        )
                    }
                    Mode.Pan -> if (plots.isEmpty()) {
                        Surface(shape = corner(32.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            NothingYet(Icons.AutoMirrored.Filled.ShowChart, "No graphs selected. Enter functions on the Graph list.")
                        }
                    }
                }
            }
            AnimatedVisibility(
                sliders && letters.isNotEmpty(), Modifier.align(Alignment.BottomCenter).padding(12.dp),
                enter = slideInVertically(slide) { it } + fadeIn(), exit = slideOutVertically(slide) { it } + fadeOut(),
            ) { LetterSliders(vm, letters, with(LocalDensity.current) { (size.height * 0.4f).toDp() }.coerceAtLeast(72.dp)) }
        }
    }

    if (showWindow) ViewWindowDialog(vm, onDismiss = { showWindow = false })

    message?.let { msg ->
        AlertDialog(
            onDismissRequest = { message = null },
            confirmButton = { TextButton(onClick = { message = null }, shapes = ButtonDefaults.shapes()) { Text("OK") } },
            text = { Text(msg) },
        )
    }

    val kind = pending
    if (kind != null) {
        val chosen = picked
        if (chosen == null) {
            PlotPicker(yPlots, count = kind.graphs, onDismiss = { pending = null }) { picked = it }
        } else {
            when (kind) {
                Solve.Y_CAL -> NumberFieldsDialog("Y-Cal", listOf("X"), listOf(null), onDismiss = { pending = null }) { runSolve(kind, chosen, it) }
                Solve.X_CAL -> NumberFieldsDialog("X-Cal", listOf("Y"), listOf(null), onDismiss = { pending = null }) { runSolve(kind, chosen, it) }
                Solve.INTEGRAL -> NumberFieldsDialog("∫dx", listOf("Lower", "Upper"), listOf(null, null), onDismiss = { pending = null }, perRow = 2) { runSolve(kind, chosen, it) }
                Solve.AREA -> {
                    // From the first crossing on the screen to the last, unless told otherwise.
                    val ends = remember(chosen) { GraphSolve.intersections(chosen[0].f, chosen[1].f, vm.viewWindow.xmin, vm.viewWindow.xmax).takeIf { it.size > 1 } }
                    NumberFieldsDialog("Area between", listOf("Lower", "Upper"), listOf(ends?.first(), ends?.last()), onDismiss = { pending = null }, perRow = 2) { runSolve(kind, chosen, it) }
                }
                else -> {
                    runSolve(kind, chosen)
                    pending = null
                }
            }
        }
    }
}

@Composable
internal fun ShareButton(onClick: () -> Unit) = IconButton(onClick = onClick) { Icon(Icons.Default.Share, contentDescription = "Share") }

private fun step(p: Plot, w: ViewWindow): Double = when (p.fn.type) {
    GraphType.Y -> (w.xmax - w.xmin) / 126
    GraphType.X -> (w.ymax - w.ymin) / 126
    else -> w.tstep
}

@Composable
private fun PlotPicker(plots: List<Plot>, count: Int, onDismiss: () -> Unit, onPick: (List<Plot>) -> Unit) {
    var chosen by remember { mutableStateOf(listOf<Plot>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (count == 2) "Choose two graphs" else "Choose a graph") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                plots.forEachIndexed { i, p ->
                    PlotRow(p, p in chosen, i, plots.size) {
                        if (count == 1) onPick(listOf(p)) else chosen = if (p in chosen) chosen - p else (chosen + p).takeLast(count)
                    }
                }
            }
        },
        confirmButton = {
            if (count == 2) TextButton(enabled = chosen.size == 2, onClick = { onPick(chosen) }, shapes = ButtonDefaults.shapes()) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlotRow(plot: Plot, chosen: Boolean, index: Int, count: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val container by animateColorAsState(if (chosen) scheme.secondaryContainer else scheme.surfaceContainerHighest, MaterialTheme.motionScheme.fastEffectsSpec(), label = "plot")
    Surface(
        selected = chosen, onClick = onClick, shape = pressedStackShape(index, count, pressed), color = container, interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "${plot.label} ${plot.fn.side.sign} ${RowText.linear(plot.fn.expr)}" },
    ) {
        Row(Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).background(plot.color, rememberMorphingShape(if (chosen) MaterialShapes.Cookie9Sided else MaterialShapes.Circle)), contentAlignment = Alignment.Center) {
                if (chosen) Icon(Icons.Default.Check, contentDescription = null, tint = scheme.surface, modifier = Modifier.size(18.dp))
            }
            Text("${plot.label} ${plot.fn.side.sign} ", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 14.dp))
            MathView(plot.fn.expr, fontSize = 18.sp)
        }
    }
}

@Composable
private fun InfoCard(
    p: Plot?,
    lines: List<String>,
    title: String? = null,
    /** Numbers that change now and then roll; ones that follow a finger do not have the time. */
    roll: Boolean = false,
    onPrev: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onUp: (() -> Unit)? = null,
    onDown: (() -> Unit)? = null,
    onClose: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(28.dp), color = scheme.surfaceContainerHigh.copy(alpha = 0.95f), shadowElevation = 3.dp, modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    if (p != null) {
                        Box(Modifier.size(14.dp).background(p.color, CircleShape))
                        Text("  ${p.label}${p.fn.side.sign}", style = MaterialTheme.typography.titleSmall)
                        MathView(p.fn.expr, Modifier.weight(1f, fill = false).spokenAs(p.fn.expr), fontSize = 18.sp)
                    }
                    if (title != null) Text("  $title", style = MaterialTheme.typography.titleSmall, color = scheme.primary, maxLines = 1)
                }
                if (onUp != null) IconButton(onClick = onUp, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous graph") }
                if (onDown != null) IconButton(onClick = onDown, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next graph") }
                IconButton(onClick = onClose, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    lines.forEach { if (roll) RollingText(it, style = style) else Text(it, style = style, maxLines = 1) }
                }
                if (onPrev != null) FilledTonalIconButton(onClick = onPrev, shapes = IconButtonDefaults.shapes()) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous") }
                if (onNext != null) FilledTonalIconButton(onClick = onNext, shapes = IconButtonDefaults.shapes()) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next") }
            }
        }
    }
}

private fun ViewWindow.edges() = listOf(xmin, xmax, ymin, ymax)

/** What the picture shows, for those who cannot see it. */
private fun spoken(plots: List<Plot>, w: ViewWindow): String {
    val graphs = plots.joinToString("; ") { p ->
        "${p.label} ${p.fn.side.sign} ${RowText.linear(p.fn.expr)}" + if (p.fn.type == GraphType.PARAM) ", Yt${p.index + 1} = ${RowText.linear(p.fn.expr2)}" else ""
    }
    return (if (plots.isEmpty()) "Empty graph" else "Graph of $graphs") +
        ". X from ${shownNumber(w.xmin)} to ${shownNumber(w.xmax)}, Y from ${shownNumber(w.ymin)} to ${shownNumber(w.ymax)}"
}

@Composable
private fun GraphCanvas(
    vm: CalcViewModel,
    /** Keeps what was drawn last, for sharing. */
    picture: GraphicsLayer,
    shown: Glide,
    plots: List<Plot>,
    mode: Mode,
    pointOf: (Plot, Double) -> Pair<Double, Double>,
    onSize: (IntSize) -> Unit,
    onTrace: (Double) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val scheme = MaterialTheme.colorScheme
    val colors = GridColors(scheme.outlineVariant.copy(alpha = 0.5f), scheme.onSurfaceVariant, scheme.onSurfaceVariant)
    val window by rememberUpdatedState(vm.viewWindow)
    val tracing = mode is Mode.Trace
    val tracePlot = (mode as? Mode.Trace)?.let { plots.getOrNull(it.plot) }
    val currentTracePlot by rememberUpdatedState(tracePlot)
    val prefs = vm.prefs
    val lineWidth = with(androidx.compose.ui.platform.LocalDensity.current) { prefs.graphLine.dp.dp.toPx() }
    val drawn = rememberDrawIn(prefs.graphDrawIn)

    val gestures = if (tracing) {
        Modifier.pointerInput(true) {
            fun traceTo(px: Float) {
                val p = currentTracePlot ?: return
                val w = window
                val t = when (p.fn.type) {
                    GraphType.Y -> w.xmin + px / size.width * (w.xmax - w.xmin)
                    GraphType.X -> w.ymax - px / size.width * (w.ymax - w.ymin)
                    else -> w.tmin + px / size.width * (w.tmax - w.tmin)
                }
                onTrace(t)
            }
            detectDragGestures { change, _ -> traceTo(change.position.x) }
        }.pointerInput("tap") {
            detectTapGestures { pos ->
                val p = currentTracePlot ?: return@detectTapGestures
                val w = window
                if (p.fn.type == GraphType.Y) onTrace(w.xmin + pos.x / size.width * (w.xmax - w.xmin))
            }
        }
    } else {
        Modifier.pointerInput(false) {
            // Pinch sideways to zoom x, up and down to zoom y, diagonally to zoom both.
            detectAxisZoomGestures { centroid, pan, zoomX, zoomY ->
                val w = window
                val sx = (w.xmax - w.xmin) / size.width
                val sy = (w.ymax - w.ymin) / size.height
                val cx = w.xmin + centroid.x * sx
                val cy = w.ymax - centroid.y * sy
                val nx0 = cx - (cx - w.xmin) / zoomX - pan.x * sx
                val nx1 = cx + (w.xmax - cx) / zoomX - pan.x * sx
                val ny0 = cy - (cy - w.ymin) / zoomY + pan.y * sy
                val ny1 = cy + (w.ymax - cy) / zoomY + pan.y * sy
                if (nx1 - nx0 > 1e-9 && ny1 - ny0 > 1e-9 && nx1 - nx0 < 1e12 && ny1 - ny0 < 1e12) {
                    shown.jump(listOf(nx0, nx1, ny0, ny1))
                    vm.updateViewWindow(w.copy(xmin = nx0, xmax = nx1, ymin = ny0, ymax = ny1))
                }
            }
        }
    }

    val result = mode as? Mode.Result
    val moving = decorativeMotion()
    // The mark travels from one result to the next; while tracing it stays under the finger.
    val place = when (mode) {
        is Mode.Trace -> tracePlot?.let { pointOf(it, mode.param) }
        is Mode.Result -> mode.points.getOrNull(mode.index)
        Mode.Pan -> null
    }?.takeIf { it.first.isFinite() && it.second.isFinite() }
    val mark = remember(tracing, result?.title, result?.plot) { place?.let { Glide(it.toList()) } }
    val hop = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    if (tracing) place?.let { mark?.jump(it.toList()) }
    LaunchedEffect(place) {
        val to = place?.toList() ?: return@LaunchedEffect
        if (mark != null && mark.target != to) if (moving) mark.glide(to, hop) else mark.jump(to)
    }
    val pulse by rememberSeconds(moving && place != null)
    // The area under a curve is filled from its lower limit on.
    val swept = remember(result?.area, result?.plot?.index) { Animatable(if (moving) 0f else 1f) }
    LaunchedEffect(swept) { swept.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }

    Canvas(
        Modifier
            .fillMaxSize()
            .semantics { contentDescription = spoken(plots, window) }
            .drawWithContent { picture.record { this@drawWithContent.drawContent() }; drawLayer(picture) }
            .background(scheme.surfaceContainerLowest)
            .onSizeChanged(onSize)
            .then(gestures),
    ) {
        val w = window
        val (xmin, xmax, ymin, ymax) = shown.now
        val vp = Viewport(xmin, xmax, ymin, ymax, size.width, size.height)
        drawGridAndAxes(vp, w.xscl, w.yscl, prefs.graphGrid, prefs.graphAxes, prefs.graphLabels, colors, measurer)

        val area = result?.area
        if (area != null && result.plot != null) shade(vp, result.plot, result.other, area.first, area.first + (area.second - area.first) * swept.value)
        for (p in plots) drawPlot(vp, p, w, lineWidth, drawn.value, pointOf)

        if (mark != null && place != null) {
            val (x, y) = mark.now
            val colour = tracePlot?.color ?: result?.plot?.color ?: scheme.primary
            val at = Offset(vp.sx(x), vp.sy(y))
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            drawLine(scheme.onSurface.copy(alpha = 0.5f), Offset(at.x, 0f), Offset(at.x, size.height), 1.5f, pathEffect = dash)
            drawLine(scheme.onSurface.copy(alpha = 0.5f), Offset(0f, at.y), Offset(size.width, at.y), 1.5f, pathEffect = dash)
            // A ring that spreads and fades, over and over.
            val ring = pulse / 1.6f % 1f
            if (pulse > 0f) drawCircle(colour.copy(alpha = 0.35f * (1f - ring)), radius = (8 + 16 * ring).dp.toPx(), center = at)
            drawCircle(colour, radius = 8.dp.toPx(), center = at)
            drawCircle(scheme.surface, radius = 3.dp.toPx(), center = at)
        }
    }
}

/** Fills what lies between [p] and [other], or the x axis, from [a] to [b]. */
internal fun DrawScope.shade(vp: Viewport, p: Plot, other: Plot?, a: Double, b: Double) {
    val path = Path()
    val x0 = vp.sx(a)
    val x1 = vp.sx(b)
    val base = vp.sy(0.0)
    path.moveTo(x0, other?.f?.eval(a)?.takeIf { it.isFinite() }?.let { vp.sy(it).coerceIn(-size.height, size.height * 2) } ?: base)
    var px = x0
    while (px <= x1) {
        val y = p.f.eval(vp.wx(px))
        path.lineTo(px, if (y.isFinite()) vp.sy(y).coerceIn(-size.height, size.height * 2) else base)
        px += 1.5f
    }
    if (other == null) path.lineTo(x1, base) else while (px >= x0) {
        val y = other.f.eval(vp.wx(px.coerceAtMost(x1)))
        path.lineTo(px.coerceAtMost(x1), if (y.isFinite()) vp.sy(y).coerceIn(-size.height, size.height * 2) else base)
        px -= 1.5f
    }
    path.close()
    drawPath(path, p.color.copy(alpha = 0.28f))
}

/** View-window presets from the Zoom menu. */
object Zoom {
    fun factor(w: ViewWindow, f: Double): ViewWindow {
        val cx = (w.xmin + w.xmax) / 2
        val cy = (w.ymin + w.ymax) / 2
        val hx = (w.xmax - w.xmin) / 2 * f
        val hy = (w.ymax - w.ymin) / 2 * f
        return w.copy(xmin = cx - hx, xmax = cx + hx, ymin = cy - hy, ymax = cy + hy)
    }

    fun standard(w: ViewWindow) = w.copy(xmin = -10.0, xmax = 10.0, xscl = 1.0, ymin = -10.0, ymax = 10.0, yscl = 1.0)

    fun trig(w: ViewWindow, unit: AngleUnit): ViewWindow {
        val (x, s) = when (unit) {
            AngleUnit.DEG -> 540.0 to 90.0
            AngleUnit.RAD -> 3 * Math.PI to Math.PI / 2
            AngleUnit.GRA -> 600.0 to 100.0
        }
        return w.copy(xmin = -x, xmax = x, xscl = s, ymin = -1.6, ymax = 1.6, yscl = 0.5)
    }

    fun initial(w: ViewWindow, aspect: Double) =
        w.copy(xmin = -6.3, xmax = 6.3, xscl = 1.0, ymin = -6.3 * aspect, ymax = 6.3 * aspect, yscl = 1.0)

    fun square(w: ViewWindow, aspect: Double): ViewWindow {
        val cy = (w.ymin + w.ymax) / 2
        val half = (w.xmax - w.xmin) * aspect / 2
        return w.copy(ymin = cy - half, ymax = cy + half)
    }

    fun auto(w: ViewWindow, plots: List<Plot>): ViewWindow {
        val ys = ArrayList<Double>()
        for (p in plots) for (i in 0..200) {
            val y = p.f.eval(w.xmin + (w.xmax - w.xmin) * i / 200)
            if (y.isFinite()) ys += y
        }
        if (ys.isEmpty()) return w
        ys.sort()
        // Ignore the extreme 2% so asymptotes do not flatten the picture.
        val lo = ys[(ys.size * 0.02).toInt()]
        val hi = ys[((ys.size - 1) * 0.98).toInt()]
        val pad = max((hi - lo) * 0.1, 1e-6)
        return w.copy(ymin = lo - pad, ymax = hi + pad)
    }
}
