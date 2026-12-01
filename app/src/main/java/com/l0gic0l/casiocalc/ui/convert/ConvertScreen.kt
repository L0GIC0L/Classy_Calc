package com.l0gic0l.casiocalc.ui.convert

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private val VALUE = FormField("conv.value", "Value", "Value to convert", Value.of(1))

private fun category(input: FormInput) = Conversions.categories[input.choice(CATEGORY)]

private val units = FormTab(
    title = "Units",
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
    Text(
        "CODATA 2022 values in SI units. Tap one to type it into Run-Matrix.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (c in Constants.all) ConstantRow(c, formatter) {
            vm.insertIntoInput(numberRow(c.value))
            onUse()
        }
    }
}

@Composable
private fun ConstantRow(c: Constant, formatter: Formatter, onClick: () -> Unit) {
    // Shown to the display's 10 digits; what is typed into Run-Matrix keeps every digit.
    val row = remember(c, formatter) { formatter.format(Value.of(Complex.approx(c.value)), Formatter.Style.DECIMAL) }
    Surface(onClick = onClick, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(c.symbol, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(52.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    MathView(row, fontSize = 16.sp)
                    if (c.unit.isNotEmpty()) Text("  " + c.unit, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Unit conversion and physical constants, like the fx-991EX's CONV and CONST menus. */
@Composable
fun ConvertScreen(vm: CalcViewModel, onBack: () -> Unit, onUseInRun: () -> Unit) {
    val tabs = remember(vm) {
        listOf(units, FormTab(title = "Constants", action = null, header = { ConstantList(vm, onUseInRun) }))
    }
    FormScreen(vm, "Convert", tabs, onBack)
}
