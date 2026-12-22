@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.convert

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.units.Constant
import com.l0gic0l.casiocalc.math.units.Constants
import com.l0gic0l.casiocalc.math.units.Conversions
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.pressedStackShape
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.form.numberRow
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.math.spokenAs
import com.l0gic0l.casiocalc.ui.tools.ToolNote

private val CATEGORY = FormChoice("conv.category", "Quantity", Conversions.categories.map { it.name })

/** Each quantity remembers its own starting unit; metres, kilograms, °C and so on to begin with. */
private val FROM = Conversions.categories.associate { c ->
    val start = listOf("m", "m²", "L", "kg", "s", "km/h", "°C", "kPa", "J", "W", "N", "°", "B").firstNotNullOf { s ->
        c.units.indexOfFirst { it.symbol == s }.takeIf { it >= 0 }
    }
    c.name to FormChoice("conv.from.${c.name}", "From", c.units.map { "${it.name} (${it.symbol})" }, start)
}

private val VALUE = FormField("conv.value", "Value", "Value to convert", Value.of(1), hint = "in the unit above")

private fun category(input: FormInput) = Conversions.categories[input.choice(CATEGORY)]

private val units = FormTab(
    title = "Units",
    icon = Icons.Default.SwapHoriz,
    choices = { input -> listOf(CATEGORY, FROM.getValue(category(input).name)) },
    fields = { listOf(VALUE) },
    live = true,
    compute = { input ->
        val c = category(input)
        val from = c.units[input.choice(FROM.getValue(c.name))]
        val x = input.num(VALUE)
        FormResult(c.units.map { u -> item(u.symbol, Conversions.convert(x, from, u), u.name) })
    },
)

@Composable
private fun ConstantList(vm: CalcViewModel, onUse: () -> Unit) {
    val formatter = vm.formatter()
    ToolNote("CODATA 2022 values in SI units. Tap one to type it into Run-Matrix.")
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Constants.all.forEachIndexed { i, c ->
            ConstantRow(c, formatter, i, Constants.all.size) {
                vm.insertIntoInput(numberRow(c.value))
                onUse()
            }
        }
    }
}

private val outlines = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Cookie7Sided)

@Composable
private fun ConstantRow(c: Constant, formatter: Formatter, index: Int, count: Int, onClick: () -> Unit) {
    // Shown to the display's 10 digits; what is typed into Run-Matrix keeps every digit.
    val row = remember(c, formatter) { formatter.format(Value.of(Complex.approx(c.value)), Formatter.Style.DECIMAL) }
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Surface(onClick = onClick, shape = pressedStackShape(index, count, pressed), color = scheme.surfaceContainer, interactionSource = interaction, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Three kinds of badge colour take turns, and the outline turns round while it is pressed.
            val (container, content) = when (index % 3) {
                0 -> scheme.primaryContainer to scheme.onPrimaryContainer
                1 -> scheme.secondaryContainer to scheme.onSecondaryContainer
                else -> scheme.tertiaryContainer to scheme.onTertiaryContainer
            }
            Surface(shape = rememberMorphingShape(if (pressed) MaterialShapes.Circle else outlines[index % outlines.size]), color = container, contentColor = content, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(c.symbol, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(c.name, style = MaterialTheme.typography.titleMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    MathView(row, Modifier.spokenAs(row), fontSize = 16.sp)
                    if (c.unit.isNotEmpty()) Text("  " + c.unit, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            Icon(Icons.AutoMirrored.Filled.Input, contentDescription = "Type into Run-Matrix", tint = scheme.primary, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** Unit conversion and physical constants, like the fx-991EX's CONV and CONST menus. */
@Composable
fun ConvertScreen(vm: CalcViewModel, onBack: () -> Unit, onUseInRun: () -> Unit) {
    val tabs = remember(vm) {
        listOf(units, FormTab(title = "Constants", icon = Icons.Default.Science, action = null, header = { ConstantList(vm, onUseInRun) }))
    }
    FormScreen(vm, "Convert", tabs, onBack)
}
