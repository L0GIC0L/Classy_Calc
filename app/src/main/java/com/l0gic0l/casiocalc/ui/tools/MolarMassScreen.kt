package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.MolarMass
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.graph.graphPalette
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.theme.corner

private val examples = listOf("Water" to "H2O", "Salt" to "NaCl", "Sugar" to "C12H22O11", "Caffeine" to "C8H10N4O2", "Blue vitriol" to "CuSO4·5H2O", "Baking soda" to "NaHCO3")

/** What a formula weighs, what share each element has in it, and grams against moles. */
@Composable
fun MolarMassScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "molarmass", "formula" to "C8H10N4O2", "grams" to "10")
    ToolScreen("Molar mass", onBack, form) {
        val text = form["formula"]
        val read = remember(text) { runCatching { MolarMass.of(text) } }
        ToolEntries(
            form,
            Entry("formula", "Formula", "e.g. Ca(OH)2", keyboard = KeyboardType.Text, note = pretty(text).takeIf { text.any(Char::isDigit) }, error = read.exceptionOrNull()?.message?.takeIf { text.isNotBlank() }),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((name, formula) in examples) SuggestionChip(onClick = { form["formula"] = formula }, label = { Text(name) })
        }
        val r = read.getOrNull() ?: return@ToolScreen
        val palette = graphPalette()
        val parts = r.parts.sortedByDescending { it.mass }.mapIndexed { i, p -> p to palette[i % palette.size].copy(alpha = if (i < palette.size) 1f else 0.6f) }
        Ring(parts.map { (p, c) -> (p.mass / r.mass).toFloat() to c }, Quantity.figures(r.mass, 7))
        AnswerLines(
            parts.map { (p, c) ->
                Line("${Quantity.figures(p.count, 6)} × ${p.element.name.lowercase()}", "${Quantity.figures(p.mass / r.mass * 100, 4)} %", "${Quantity.figures(p.mass, 6)} g in a mole", mark = c)
            },
        )
        SectionTitle("Grams and moles")
        val (_, moles) = twoWay(form, Entry("grams", "Mass", unit = "g"), Entry("moles", "Amount", unit = "mol"), "Too large", { it / r.mass }, { it * r.mass })
        if (moles.isFinite()) {
            AnswerTiles(listOf("Molecules" to written(Quantity.figures(moles * 6.02214076e23, 4)), "Atoms in one" to Quantity.figures(r.atoms, 6)))
        }
        if (r.parts.any { it.element.longestLived }) ToolNote("An element here has no stable isotope, so its longest-lived one was counted.")
    }
}

/** The formula with its subscripts lowered, keeping the count in front of a hydrate's water. */
private fun pretty(formula: String): String {
    val out = StringBuilder()
    for ((i, c) in formula.withIndex()) {
        val before = formula.getOrNull(i - 1)
        val lower = c.isDigit() && before != null && (before.isLetter() || before in ")]}" || before.isDigit() && out.last() in '₀'..'₉')
        out.append(if (lower) '₀' + (c - '0') else c)
    }
    return out.toString()
}

/** The elements' shares as a ring, which sweeps open and shifts when the formula changes, round the molar mass. */
@Composable
private fun Ring(shares: List<Pair<Float, Color>>, mass: String) {
    val scheme = MaterialTheme.colorScheme
    val drawn by rememberDrawIn(true)
    val spring = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    // Always the same number of animations, so a formula with fewer elements shrinks the others away.
    val sizes = List(8) { i -> animateFloatAsState(shares.getOrNull(i)?.first ?: 0f, spring, label = "share") }
    Surface(shape = corner(32.dp), color = scheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(208.dp).clearAndSetSemantics {}) {
                val width = 26.dp.toPx()
                val box = Size(size.width - width, size.height - width)
                var from = -90f
                sizes.forEachIndexed { i, share ->
                    val sweep = 360f * share.value * drawn
                    val colour = shares.getOrNull(i)?.second ?: scheme.outlineVariant
                    if (sweep > 0.2f) drawArc(colour, from, (sweep - 2.5f).coerceAtLeast(0.5f), false, Offset(width / 2, width / 2), box, style = Stroke(width, cap = StrokeCap.Butt))
                    from += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Molar mass", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                RollingText(mass, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
                Text("g/mol", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
}
