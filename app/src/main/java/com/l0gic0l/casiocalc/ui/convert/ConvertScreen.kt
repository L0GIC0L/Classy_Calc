package com.l0gic0l.casiocalc.ui.convert

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.units.Constant
import com.l0gic0l.casiocalc.math.units.Constants
import com.l0gic0l.casiocalc.math.units.Conversions
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.form.numberRow
import com.l0gic0l.casiocalc.ui.math.MathView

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
    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 1.dp).size(18.dp))
        Text(
            "CODATA 2022 values in SI units. Tap one to type it into Run-Matrix.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 10.dp),
        )
    }
    // A stack of rounded rows, like Settings.
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val last = Constants.all.lastIndex
        Constants.all.forEachIndexed { i, c ->
            val shape = RoundedCornerShape(
                topStart = if (i == 0) 24.dp else 6.dp,
                topEnd = if (i == 0) 24.dp else 6.dp,
                bottomStart = if (i == last) 24.dp else 6.dp,
                bottomEnd = if (i == last) 24.dp else 6.dp,
            )
            ConstantRow(c, formatter, shape) {
                vm.insertIntoInput(numberRow(c.value))
                onUse()
            }
        }
    }
}

@Composable
private fun ConstantRow(c: Constant, formatter: Formatter, shape: Shape, onClick: () -> Unit) {
    // Shown to the display's 10 digits; what is typed into Run-Matrix keeps every digit.
    val row = remember(c, formatter) { formatter.format(Value.of(Complex.approx(c.value)), Formatter.Style.DECIMAL) }
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = shape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(c.symbol, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            }
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(c.name, style = MaterialTheme.typography.bodyLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    MathView(row, fontSize = 16.sp)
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
