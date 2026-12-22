package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.Tips
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.ConnectedChoice
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.theme.corner
import java.util.Locale
import kotlin.math.roundToInt

private val presets = listOf(10, 15, 18, 20, 25)

private fun money(x: Double) = "%.2f".format(Locale.US, x)

/** A bill with the tip added and shared out. */
@Composable
fun TipScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "tip", "bill" to "48.50", "tip" to "18", "people" to "2")
    ToolScreen("Tip & split", onBack, form) {
        val bill = form.number("bill")
        val tax = form.number("tax") ?: 0.0
        val percent = form.index("tip", 101)
        val people = (form["people"].toIntOrNull() ?: 1).coerceIn(1, 24)
        val rounding = Tips.Rounding.entries[form.index("round", Tips.Rounding.entries.size)]
        if (bill != null && bill > 0 && tax in 0.0..bill) {
            val s = Tips.split(bill, tax, percent.toDouble(), people, rounding)
            AnswerCard(if (people == 1) "To pay" else "Each of $people pays", money(s.each), "The total is ${money(s.total)}, of which ${money(s.tip)} is the tip, ${Quantity.figures(s.percent, 3)} %")
        }
        ToolEntries(
            form,
            Entry("bill", "Bill"),
            Entry("tax", "Tax in it", "0", note = "Left out when the tip is worked out", error = "It cannot be more than the bill".takeIf { bill != null && tax > bill }),
        )
        TipCard(percent) { form["tip"] = "$it" }
        StepperCard("People", people, 1..24, { form["people"] = "$it" }) { Crowd(people) }
        ChoiceCard("Round", Tips.Rounding.entries.map { it.label }, rounding.ordinal, perRow = 3) { form["round"] = "$it" }
    }
}

@Composable
private fun TipCard(percent: Int, onChange: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(24.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Text("Tip", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                RollingText("$percent %", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            }
            Slider(value = percent.toFloat(), onValueChange = { onChange(it.roundToInt()) }, valueRange = 0f..40f, modifier = Modifier.semantics { contentDescription = "Tip in percent" })
            ConnectedChoice(presets.map { "$it %" }, presets.indexOf(percent), perRow = 5) { onChange(presets[it]) }
        }
    }
}

/** A figure for everyone at the table, who pop up and sit down again as the number changes. */
@Composable
private fun Crowd(people: Int) {
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val scheme = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until 24) {
            AnimatedVisibility(i < people, enter = scaleIn(spring), exit = scaleOut(spring)) {
                Icon(Icons.Default.Person, contentDescription = null, tint = listOf(scheme.primary, scheme.secondary, scheme.tertiary)[i % 3], modifier = Modifier.size(28.dp))
            }
        }
    }
}
