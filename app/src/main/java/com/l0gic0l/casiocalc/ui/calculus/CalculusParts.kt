@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.calculus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.cas.Render
import com.l0gic0l.casiocalc.math.cas.Step
import com.l0gic0l.casiocalc.math.cas.Sym
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Node
import com.l0gic0l.casiocalc.math.editor.Tok
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.expressive.Badge
import com.l0gic0l.casiocalc.ui.expressive.ShapeBadge
import com.l0gic0l.casiocalc.ui.expressive.arriving
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.math.ScrollingMath
import com.l0gic0l.casiocalc.ui.math.rememberMathLayout
import com.l0gic0l.casiocalc.ui.motion.shaking
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.MainButton
import com.l0gic0l.casiocalc.ui.tools.SideButton
import com.l0gic0l.casiocalc.ui.tools.rememberCopy
import java.util.IdentityHashMap
import kotlinx.coroutines.delay

/** The problem as typed so far, in natural display; tapping it opens the editor. */
@Composable
internal fun ProblemCard(label: String, row: MathRow, selected: Boolean, description: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "problem")
    Surface(onClick = onClick, shape = corner(32.dp), color = container, modifier = Modifier.fillMaxWidth().semantics { contentDescription = "$label: $description" }) {
        Column(Modifier.padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleMedium, color = scheme.primary, modifier = Modifier.weight(1f))
                Surface(
                    shape = rememberMorphingShape(if (selected) MaterialShapes.Cookie9Sided else MaterialShapes.Circle),
                    color = if (selected) scheme.primary else scheme.secondaryContainer, contentColor = if (selected) scheme.onPrimary else scheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(20.dp)) } }
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 84.dp), contentAlignment = Alignment.CenterStart) { ScrollingMath(row, fontSize = 34.sp) }
        }
    }
}

/** A limit or a point, tapped to edit; [shape] joins it to its neighbours. */
@Composable
internal fun SmallInput(label: String, row: MathRow, selected: Boolean, modifier: Modifier = Modifier, shape: Shape = corner(24.dp), onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) scheme.primaryContainer else scheme.surfaceContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "input")
    Surface(
        onClick = onClick, shape = shape, color = container,
        modifier = modifier.semantics { contentDescription = "$label: " + if (row.isEmpty) "empty" else RowText.linear(row) },
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant)
            Box(Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.CenterStart) {
                if (row.isEmpty) Text("—", fontSize = 24.sp, color = scheme.outline) else ScrollingMath(row, fontSize = 24.sp)
            }
        }
    }
}

/** Solve and Clear, and a sign that a long solve is still going on. */
@Composable
internal fun Actions(canSolve: Boolean, solving: Boolean, onSolve: () -> Unit, onClear: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MainButton("Solve", Icons.Default.PlayArrow, Modifier.weight(1f), enabled = canSolve && !solving, onClick = onSolve)
            SideButton("Clear", onClick = onClear)
        }
        // Most answers come at once; only one that takes a while is worth announcing.
        var slow by remember { mutableStateOf(false) }
        LaunchedEffect(solving) {
            if (solving) delay(300)
            slow = solving
        }
        AnimatedVisibility(solving && slow, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                ContainedLoadingIndicator()
                Text("Working it out", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 14.dp))
            }
        }
    }
}

/** A menu of worked [examples] for the end of the title bar. */
@Composable
internal fun ExamplesButton(examples: List<MathRow>, onExample: (MathRow) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { menu = true }, shapes = ButtonDefaults.shapes()) {
            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Examples", modifier = Modifier.padding(start = 6.dp))
        }
        DropdownMenu(menu, { menu = false }, shape = corner(20.dp), containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            for (e in examples) {
                DropdownMenuItem(
                    text = { MathView(e, fontSize = 20.sp) },
                    onClick = {
                        menu = false
                        onExample(e)
                    },
                    modifier = Modifier.semantics { contentDescription = RowText.linear(e) },
                )
            }
        }
    }
}

/** What went wrong. */
@Composable
internal fun ErrorCard(message: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = corner(28.dp), color = scheme.errorContainer, contentColor = scheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth().shaking(message).semantics { liveRegion = LiveRegionMode.Assertive },
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = rememberMorphingShape(MaterialShapes.SoftBurst), color = scheme.error, contentColor = scheme.onError, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.PriorityHigh, contentDescription = null) }
            }
            Text(message, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp))
        }
    }
}

@Composable
internal fun ResultCard(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = corner(32.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer,
        // TalkBack reads a new answer out when it arrives.
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Result", style = MaterialTheme.typography.titleMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.85f))
            content()
        }
    }
}

/** Math in a result or a step, which TalkBack reads in its linear form, as (X^4ln(X))/4. */
@Composable
internal fun SpokenMath(row: MathRow, modifier: Modifier = Modifier, fontSize: TextUnit = 24.sp) {
    ScrollingMath(row, modifier.semantics { contentDescription = RowText.linear(row) }, fontSize = fontSize)
}

/**
 * [left] = [answer] on two lines: what was asked for small, and the answer large under it, or a little
 * smaller where it is long. TalkBack reads them as one, and a tap copies the answer.
 */
@Composable
internal fun Equation(left: MathRow, answer: MathRow, sign: Tok = Tokens.EQ) {
    val copy = rememberCopy()
    val spoken = remember(left, answer) { RowText.linear(left) + "=" + RowText.linear(answer) }
    val right = remember(answer) { MathRow(listOf<Node>(TokenNode(sign)) + answer.nodes.map { it.copy() }) }
    Column(Modifier.fillMaxWidth().clip(corner(12.dp)).clickable(onClickLabel = "Copy") { copy(RowText.linear(answer)) }.clearAndSetSemantics { contentDescription = spoken }) {
        ScrollingMath(left, fontSize = 20.sp)
        FittingMath(right, 32.sp, Modifier.padding(top = 4.dp))
    }
}

/** [fontSize], or smaller where [row] needs it to fit into [room], down to a size that is still easy to read. */
@Composable
private fun fitting(row: MathRow, fontSize: TextUnit, room: Dp): TextUnit {
    val wide = rememberMathLayout(row, fontSize).width.coerceAtLeast(1f)
    return fontSize * (with(LocalDensity.current) { room.toPx() } / wide).coerceIn(0.62f, 1f)
}

/** Maths at [fontSize] where it fits, smaller where it does not, and where it is longer still it scrolls sideways. */
@Composable
internal fun FittingMath(row: MathRow, fontSize: TextUnit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) { ScrollingMath(row, fontSize = fitting(row, fontSize, maxWidth)) }
}

/** A note with a tick (checked) or a warning icon, used under results. */
@Composable
internal fun CheckNote(ok: Boolean, text: String) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = rememberMorphingShape(if (ok) MaterialShapes.Cookie9Sided else MaterialShapes.SoftBurst),
            color = if (ok) scheme.primary else scheme.error, contentColor = if (ok) scheme.onPrimary else scheme.onError,
            modifier = Modifier.size(26.dp),
        ) { Box(contentAlignment = Alignment.Center) { Icon(if (ok) Icons.Default.Check else Icons.Default.PriorityHigh, contentDescription = null, modifier = Modifier.size(15.dp)) } }
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
    }
}

/** An exact value with a button to switch to its decimal form, as S⇔D does. */
@Composable
internal fun ValueLine(prefix: MathRow, value: Value, formatter: Formatter) {
    var decimal by remember(value) { mutableStateOf(false) }
    val row = remember(value, decimal, formatter) { formatter.format(value, if (decimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Equation(prefix, row) }
        if (formatter.hasAlternateForm(value)) TextButton(onClick = { decimal = !decimal }, shapes = ButtonDefaults.shapes()) { Text("S⇔D", color = LocalContentColor.current) }
    }
}

/**
 * prefix = value. A symbolic answer such as −π² or 2ln(2) is shown as it is, with its decimal
 * value on the line below; a plain number gets the S⇔D button instead.
 */
@Composable
internal fun ExactValue(prefix: MathRow, symbolic: Sym?, value: Value, formatter: Formatter) {
    if (symbolic == null || symbolic is Sym.Num) {
        ValueLine(prefix, value, formatter)
        return
    }
    Equation(prefix, remember(symbolic) { Render().row(symbolic) })
    val approx = remember(value, formatter) {
        MathRow(listOf<Node>(TokenNode(Render.label("≈"))) + formatter.format(value, Formatter.Style.DECIMAL).nodes)
    }
    SpokenMath(approx, fontSize = 24.sp)
}

/** The worked solution: one card of steps, the first two levels open. */
@Composable
internal fun StepsCard(steps: List<Step>) {
    if (steps.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    // Steps come in one after another, in the order they are read.
    val order = remember(steps) { IdentityHashMap<Step, Int>().also { m -> inOrder(steps).forEachIndexed { i, s -> m[s] = i } } }
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.padding(20.dp)) {
            val room = maxWidth
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShapeBadge(Icons.AutoMirrored.Filled.MenuBook, Badge.CLOVER, scheme.tertiaryContainer, scheme.onTertiaryContainer, size = 44.dp)
                    Text("Steps", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp))
                }
                for (s in steps) StepItem(s, depth = 0, room, order)
            }
        }
    }
}

private fun inOrder(steps: List<Step>): List<Step> = steps.flatMap { listOf(it) + inOrder(it.children) }

private val markers = listOf(MaterialShapes.Cookie6Sided, MaterialShapes.Cookie4Sided, MaterialShapes.Clover4Leaf)

@Composable
private fun StepItem(step: Step, depth: Int, room: Dp, order: Map<Step, Int>) {
    val inner = room - INDENT
    var open by remember(step) { mutableStateOf(depth < 2) }
    val scheme = MaterialTheme.colorScheme
    val colour = when (depth % 3) {
        0 -> scheme.primary
        1 -> scheme.tertiary
        else -> scheme.secondary
    }
    val hasDetail = step.children.isNotEmpty()
    val turn by animateFloatAsState(if (open) 180f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "arrow")
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    Column(Modifier.fillMaxWidth().padding(top = 14.dp).arriving(order[step] ?: 0)) {
        Row(
            Modifier.fillMaxWidth().clip(corner(12.dp)).clickable(enabled = hasDetail) { open = !open }.heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(MARKER).background(colour, rememberMorphingShape(if (hasDetail && !open) MaterialShapes.Circle else markers[depth % markers.size])))
            Text(step.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 12.dp))
            if (hasDetail) {
                Icon(Icons.Default.ExpandMore, contentDescription = if (open) "Hide details" else "Show details", tint = scheme.onSurfaceVariant, modifier = Modifier.rotate(turn))
            }
        }
        // A line down the left joins a step to its details.
        Column(
            Modifier
                .drawBehind {
                    if (hasDetail && open) {
                        val x = MARKER.toPx() / 2
                        drawLine(colour.copy(alpha = 0.35f), Offset(x, 4.dp.toPx()), Offset(x, size.height), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
                .padding(start = INDENT),
        ) {
            step.text?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
            for (m in step.math) SpokenMath(m, Modifier.padding(top = 6.dp), fontSize = fitting(m, 21.sp, inner))
            if (hasDetail) {
                AnimatedVisibility(open, enter = fadeIn() + expandVertically(spatial), exit = fadeOut() + shrinkVertically(spatial)) {
                    Column { for (c in step.children) StepItem(c, depth + 1, inner, order) }
                }
            }
        }
    }
}

private val MARKER = 18.dp
private val INDENT = MARKER + 12.dp
