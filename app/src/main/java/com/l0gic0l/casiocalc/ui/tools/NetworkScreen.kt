package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.input.KeyboardType
import com.l0gic0l.casiocalc.math.tools.Dimension
import com.l0gic0l.casiocalc.math.tools.Networks
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.Units
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle

private val parts = listOf("Resistors" to Dimension.RESISTANCE, "Capacitors" to Dimension.CAPACITANCE, "Inductors" to Dimension.INDUCTANCE)
private val seriesNumbers = listOf(6, 12, 24, 48, 96)

/** Parts in series and in parallel, and pairs of standard values that make up one that is not sold. */
@Composable
fun NetworkScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "network", "list" to "10k 4k7 2k2", "target" to "7.5k", "series" to "2", "vin" to "5", "vout" to "3.3")
    ToolScreen("Series & parallel", onBack, form, listOf("Combine", "Find a pair", "Divider"), initialTab) { tab ->
        when (tab) {
            0 -> CombineTab(form)
            1 -> PairTab(form)
            else -> DividerTab(form)
        }
    }
}

@Composable
private fun partChoice(form: ToolForm): Int {
    val part = form.index("part", parts.size)
    ChoiceCard(null, parts.map { it.first }, part) { form["part"] = "$it" }
    return part
}

private fun percent(error: Double): String = when {
    Math.abs(error) < 5e-7 -> "exact"
    else -> (if (error > 0) "+" else "") + Quantity.figures(error * 100, 2) + " %"
}

@Composable
private fun CombineTab(form: ToolForm) {
    val part = partChoice(form)
    val dimension = parts[part].second
    val symbol = Units.base(dimension).symbol
    val words = form["list"].trim().split(Regex("[\\s;]+")).filter { it.isNotEmpty() && it != symbol }
    val values = words.map { Quantity.parse(it, symbol)?.value }
    val bad = words.zip(values).firstOrNull { it.second == null || it.second!! <= 0 }?.first
    ToolEntries(
        form,
        Entry("list", "Values, with spaces between them", if (part == 0) "e.g. 10k 4k7 220" else "e.g. 100n 10n", unit = symbol, keyboard = KeyboardType.Text, error = bad?.let { "“$it” is not a value" }, lines = 2),
    )
    val list = values.filterNotNull()
    if (bad != null || list.size < 2) {
        if (bad == null) ToolNote("Type two values or more. Prefixes work: 4k7, 100n, 2.2µ.")
        return
    }
    val sum = Networks.sum(list)
    val shared = Networks.reciprocal(list)
    // Capacitors add up side by side, the other two end to end.
    val (series, parallel) = if (part == 1) shared to sum else sum to shared
    AnswerCard("In series", Quantity.format(series, dimension))
    AnswerCard("In parallel", Quantity.format(parallel, dimension))
    SectionTitle("Share of each")
    AnswerLines(
        words.zip(list).mapIndexed { i, (_, v) ->
            // End to end the voltage divides, side by side the current does; for capacitors the charge takes the current's place.
            val part1 = if (part == 1) shared / v else v / sum
            val part2 = if (part == 1) v / sum else shared / v
            Line("${i + 1}: ${Quantity.format(v, dimension)}", "${Quantity.figures(part1 * 100, 3)} %", "In series, of the voltage. In parallel ${Quantity.figures(part2 * 100, 3)} % of the ${if (part == 1) "charge" else "current"}")
        },
    )
}

@Composable
private fun seriesChoice(form: ToolForm): Int {
    val i = form.index("series", seriesNumbers.size)
    ChoiceCard("Made in the series", seriesNumbers.map { "E$it" }, i, perRow = 5) { form["series"] = "$it" }
    return seriesNumbers[i]
}

@Composable
private fun PairTab(form: ToolForm) {
    val part = partChoice(form)
    val dimension = parts[part].second
    val symbol = Units.base(dimension).symbol
    val target = Quantity.parse(form["target"], symbol)?.value
    ToolEntries(
        form,
        Entry("target", "Value wanted", "e.g. 7.5k", unit = symbol, keyboard = KeyboardType.Text, error = "Not a value this field can read".takeIf { form["target"].isNotBlank() && (target == null || target <= 0) }),
    )
    val series = seriesChoice(form)
    if (target == null || target <= 0) return
    val found = remember(target, series) { Networks.pairs(target, series) }
    val best = found.firstOrNull() ?: return
    // For capacitors it is the pair side by side that adds.
    fun join(m: Networks.Match) = if (m.adding == (part != 1)) "in series" else "in parallel"
    fun pair(m: Networks.Match) = "${Quantity.format(m.a, dimension)} and ${Quantity.format(m.b, dimension)}"
    AnswerCard("Closest", pair(best), "${join(best).replaceFirstChar { it.uppercase() }}: ${Quantity.format(best.value, dimension)}, ${percent(best.error)}")
    SectionTitle("Also close")
    AnswerLines(found.drop(1).map { Line(pair(it), percent(it.error), "${join(it).replaceFirstChar { c -> c.uppercase() }}: ${Quantity.format(it.value, dimension)}") })
}

@Composable
private fun DividerTab(form: ToolForm) {
    val input = form.number("vin")
    val output = form.number("vout")
    val possible = input != null && output != null && output > 0 && output < input
    ToolEntries(
        form,
        Entry("vin", "Input voltage", unit = "V"),
        Entry("vout", "Output voltage wanted", unit = "V", error = "It has to lie between 0 and the input".takeIf { input != null && output != null && !possible }),
    )
    val series = seriesChoice(form)
    if (!possible) return
    val found = remember(input, output, series) { Networks.dividers(output!! / input!!, series) }
    val best = found.firstOrNull() ?: return
    fun ohms(x: Double) = Quantity.format(x, Dimension.RESISTANCE)
    AnswerCard("Closest", "${ohms(best.a)} over ${ohms(best.b)}", "Gives ${Quantity.format(input!! * best.value, Dimension.VOLTAGE)}, ${percent(best.error)}")
    SectionTitle("Also close")
    AnswerLines(found.drop(1).map { Line("${ohms(it.a)} over ${ohms(it.b)}", percent(it.error), "Gives ${Quantity.format(input * it.value, Dimension.VOLTAGE)}") })
    ToolNote("The upper resistor comes first. Both can be scaled by the same power of ten: larger values waste less current, smaller ones hold steadier under load.")
}
