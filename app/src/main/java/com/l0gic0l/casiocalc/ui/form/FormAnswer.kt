package com.l0gic0l.casiocalc.ui.form

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.calculus.ErrorCard
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.Cascade
import com.l0gic0l.casiocalc.ui.tools.ToolNote
import com.l0gic0l.casiocalc.ui.tools.rememberCopy

/**
 * What a calculation gave, or what went wrong. The key numbers stand on coloured cards and the rest in a
 * stack, each springing up after the one before it. A tap copies a value.
 */
@Composable
internal fun FormAnswer(result: FormResult, formatter: Formatter, decimal: Boolean) {
    if (result.error) {
        ErrorCard(result.message ?: ErrorKind.MATH.message)
        return
    }
    // TalkBack reads a new answer out when it arrives.
    Cascade(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        result.message?.let { ToolNote(it) }
        for (run in runs(result.lines)) {
            when (run.first()) {
                is Line.Tiles -> TileRows(run.filterIsInstance<Line.Tiles>(), formatter, decimal)
                is Line.Parts -> PartRows(run.filterIsInstance<Line.Parts>(), formatter)
                is Line.Heading -> Column { for (h in run.filterIsInstance<Line.Heading>()) SectionTitle(h.text) }
                is Line.Figure -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { for (f in run.filterIsInstance<Line.Figure>()) f.content() }
                is Line.Item, is Line.Text -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    run.forEachIndexed { i, line -> PlainRow(line, stackShape(i, run.size), formatter, decimal) }
                }
            }
        }
    }
}

/** Lines of the same kind that follow one another share a card. */
private fun runs(lines: List<Line>): List<List<Line>> {
    fun kind(l: Line) = if (l is Line.Text) Line.Item::class else l::class
    val out = ArrayList<MutableList<Line>>()
    for (l in lines) if (out.isNotEmpty() && kind(out.last().first()) == kind(l)) out.last() += l else out += mutableListOf(l)
    return out
}

/** The value of [item] in natural display, and a switch to its other form where it has one. */
private class Shown(val row: MathRow, val switch: (() -> Unit)?)

@Composable
private fun shown(item: Line.Item, formatter: Formatter, decimal: Boolean): Shown {
    var showDecimal by remember(item.value) { mutableStateOf(decimal) }
    val row = remember(item.value, showDecimal, formatter) { formatter.format(item.value, if (showDecimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO) }
    val other = remember(item.value, formatter) { !decimal && item.value is Value.Num && formatter.hasAlternateForm(item.value) }
    return Shown(row, if (other) ({ showDecimal = !showDecimal }) else null)
}

@Composable
private fun TileRows(rows: List<Line.Tiles>, formatter: Formatter, decimal: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEachIndexed { r, line ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val alone = rows.size == 1 && line.items.size == 1
                line.items.forEachIndexed { i, item ->
                    val s = shown(item, formatter, decimal)
                    val spoken = "${item.label} = ${RowText.linear(s.row)}"
                    val copy = rememberCopy()
                    // One number is the answer; several alternate between two colours like a chessboard.
                    val (container, content) = when {
                        alone -> scheme.primaryContainer to scheme.onPrimaryContainer
                        (r + i) % 2 == 0 -> scheme.secondaryContainer to scheme.onSecondaryContainer
                        else -> scheme.tertiaryContainer to scheme.onTertiaryContainer
                    }
                    val shape = corner(if (alone) 32.dp else 24.dp)
                    Surface(shape = shape, color = container, contentColor = content, modifier = Modifier.weight(1f).fillMaxHeight().clip(shape).clickable(onClickLabel = "Copy") { copy(RowText.linear(s.row)) }) {
                        Column(Modifier.padding(horizontal = if (alone) 24.dp else 16.dp, vertical = if (alone) 20.dp else 14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.label, style = if (alone) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    item.caption?.let { Text(it, style = if (alone) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.8f)) }
                                }
                                s.switch?.let { SwitchForm(it, Modifier.height(32.dp)) }
                            }
                            // 24sp lets a 10-digit answer fit half the screen unshrunk, so paired tiles match in size.
                            ChangingMath(s.row, if (alone) 40.sp else 24.sp, Modifier.fillMaxWidth().padding(top = 10.dp).semantics { contentDescription = spoken }, fromStart = true)
                        }
                    }
                }
            }
        }
    }
}

/** Lines such as −√2 < x < √2, large. */
@Composable
private fun PartRows(rows: List<Line.Parts>, formatter: Formatter) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEachIndexed { i, line ->
            Surface(shape = if (rows.size == 1) corner(32.dp) else stackShape(i, rows.size), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
                MathParts(line.parts, formatter, 30.sp, Modifier.heightIn(min = 80.dp).padding(horizontal = 24.dp, vertical = 12.dp))
            }
        }
    }
}

/** label = value on a row of its own. */
@Composable
private fun PlainRow(line: Line, shape: Shape, formatter: Formatter, decimal: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val (label, caption) = when (line) {
        is Line.Item -> line.label to line.caption
        is Line.Text -> line.label to line.caption
        else -> return
    }
    val value = (line as? Line.Item)?.let { shown(it, formatter, decimal) }
    val text = (line as? Line.Text)?.text
    val plain = value?.let { RowText.linear(it.row) } ?: text.orEmpty()
    val copy = rememberCopy()
    Surface(shape = shape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClickLabel = "Copy") { copy(plain) }) {
        Row(Modifier.heightIn(min = 60.dp).padding(start = 20.dp, end = if (value?.switch != null) 8.dp else 20.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.widthIn(max = 168.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) }
            }
            val spoken = Modifier.weight(1f).padding(start = 12.dp).semantics { contentDescription = "$label = $plain" }
            if (value != null) ChangingMath(value.row, 22.sp, spoken)
            else Text(plain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = spoken)
            value?.switch?.let { SwitchForm(it) }
        }
    }
}

@Composable
private fun SwitchForm(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick, shapes = ButtonDefaults.shapes(), modifier = modifier) { Text("S⇔D", color = LocalContentColor.current) }
}

/** [FitMath] whose number is pushed out by the next one when it changes. */
@Composable
internal fun ChangingMath(row: MathRow, fontSize: TextUnit, modifier: Modifier = Modifier, fromStart: Boolean = false) {
    val slide = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        row, modifier,
        transitionSpec = {
            (slideInVertically(slide) { it / 2 } + fadeIn(fade)) togetherWith (slideOutVertically(slide) { -it / 2 } + fadeOut(fade)) using SizeTransform(clip = false)
        },
        contentAlignment = if (fromStart) Alignment.CenterStart else Alignment.CenterEnd,
        label = "value",
        contentKey = { RowText.linear(it) },
    ) { FitMath(it, fontSize, fromStart = fromStart) }
}
