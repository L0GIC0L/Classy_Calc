package com.l0gic0l.casiocalc.ui.financial

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.finance.Finance
import com.l0gic0l.casiocalc.math.finance.Finance.TvmVar
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FieldKind
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.item
import java.time.LocalDate
import java.time.Period
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// TVM values are shared by Compound Interest and Amortization, as on the calculator.
private val N = FormField("fin.n", "n", "n — number of payments", solvable = true)
private val RATE = FormField("fin.rate", "I%", "I% — annual interest rate", solvable = true)
private val PV = FormField("fin.pv", "PV", "PV — present value", solvable = true)
private val PMT = FormField("fin.pmt", "PMT", "PMT — payment", solvable = true)
private val FV = FormField("fin.fv", "FV", "FV — future value", solvable = true)
private val PY = FormField("fin.py", "P/Y", "P/Y — payments per year", default = Value.of(12))
private val CY = FormField("fin.cy", "C/Y", "C/Y — compoundings per year", default = Value.of(12))
private val TIMING = FormChoice("fin.begin", "Payment", listOf("End", "Begin"))

private val SI_DAYS = FormField("fin.si.n", "Days", "Number of days")
private val SI_RATE = FormField("fin.si.rate", "I%", "I% — annual interest rate")
private val SI_PV = FormField("fin.si.pv", "PV", "PV — principal")
private val SI_YEAR = FormChoice("fin.si.year", "Year", listOf("365 days", "360 days"))

private val CF_RATE = FormField("fin.cf.rate", "I%", "I% — interest rate per period")
private val CF_CASH = FormField(
    "fin.cf.cash", "Csh", "Cash flows CF₀, CF₁ …: a list such as {−1000,300,400} or List 1",
    kind = FieldKind.LIST, defaultRow = MathRow(listOf(TokenNode(Tokens.list(1)))),
)

private val PM1 = FormField("fin.pm1", "PM1", "PM1 — first payment", default = Value.of(1))
private val PM2 = FormField("fin.pm2", "PM2", "PM2 — last payment", default = Value.of(12))
private val AM_RATE = FormField(RATE.key, RATE.label, RATE.description)
private val AM_PV = FormField(PV.key, PV.label, PV.description)
private val AM_PMT = FormField(PMT.key, PMT.label, PMT.description)

private val CNV_N = FormField("fin.cnv.n", "n", "n — compoundings per year", default = Value.of(12))
private val CNV_RATE = FormField("fin.cnv.rate", "I%", "I% — annual interest rate")

private val COST = FormField("fin.cost", "Cost", "Cost", solvable = true)
private val SELL = FormField("fin.sell", "Sell", "Selling price", solvable = true)
private val MARGIN = FormField("fin.margin", "Margin%", "Margin %", solvable = true)

private val ADD_DAYS = FormField("fin.days.add", "Days ±", "Days to add or subtract", default = Value.of(30))
private const val D1 = "fin.d1"
private const val D2 = "fin.d2"

private fun tvm(input: FormInput) = Finance.Tvm(
    n = input.num(N), rate = input.num(RATE), pv = input.num(PV), pmt = input.num(PMT), fv = input.num(FV),
    py = input.num(PY), cy = input.num(CY), begin = input.choice(TIMING) == 1,
)

private fun money(x: Double) = Value.of(Complex.approx(x))

private val compound: FormTab = FormTab(
    title = "Compound",
    choices = { listOf(TIMING) },
    fields = { listOf(N, RATE, PV, PMT, FV, PY, CY) },
    note = { "Tap Solve beside the value to work out. Money received is positive and money paid out is negative, so a loan has a positive PV and a negative PMT." },
    action = null,
    compute = { input ->
        val unknown = when (input.solveFor) {
            N -> TvmVar.N
            RATE -> TvmVar.RATE
            PV -> TvmVar.PV
            PMT -> TvmVar.PMT
            else -> TvmVar.FV
        }
        val field = input.solveFor ?: FV
        val x = Finance.solveTvm(tvm(input), unknown)
        FormResult(listOf(item(field.label, x)), updates = mapOf(field to money(x)))
    },
)

private val simple: FormTab = FormTab(
    title = "Simple",
    choices = { listOf(SI_YEAR) },
    fields = { listOf(SI_DAYS, SI_RATE, SI_PV) },
    note = { "SI is the interest and SFV the principal plus interest, with the sign of money received." },
    compute = { input ->
        val (si, sfv) = Finance.simpleInterest(input.num(SI_DAYS), input.num(SI_RATE), input.num(SI_PV), input.choice(SI_YEAR) == 1)
        FormResult(listOf(item("SI", si), item("SFV", sfv)))
    },
)

private val cashFlow: FormTab = FormTab(
    title = "Cash flow",
    fields = { listOf(CF_RATE, CF_CASH) },
    note = { "Csh is the list of cash flows, starting with the investment at time 0. Type a list with SHIFT ( ) for { }, or use a list from Statistics." },
    compute = { input ->
        val rate = input.num(CF_RATE)
        val cash = input.list(CF_CASH)
        val irr = runCatching { Finance.irr(cash) }.getOrNull()
        val pbp = Finance.paybackPeriod(rate, cash)
        FormResult(
            listOf(
                item("NPV", Finance.npv(rate, cash), "net present value"),
                item("NFV", Finance.nfv(rate, cash), "net future value"),
                if (irr != null) item("IRR", irr, "internal rate of return %") else Line.Text("IRR", "none"),
                if (pbp != null) item("PBP", pbp, "payback period") else Line.Text("PBP", "never"),
            ),
        )
    },
)

private val amortization: FormTab = FormTab(
    title = "Amortization",
    choices = { listOf(TIMING) },
    fields = { listOf(PM1, PM2, AM_RATE, AM_PV, AM_PMT, PY, CY) },
    note = { "Uses I%, PV and PMT from Compound, so solve the payment there first. INT and PRN are the parts of payment PM1; BAL is what is owed after PM2." },
    compute = { input ->
        val a = Finance.amortization(input.whole(PM1), input.whole(PM2), tvm(input))
        FormResult(
            listOf(
                item("BAL", a.bal, "balance after PM2"),
                item("INT", a.int, "interest in PM1"),
                item("PRN", a.prn, "principal in PM1"),
                item("ΣINT", a.sumInt, "interest, PM1 to PM2"),
                item("ΣPRN", a.sumPrn, "principal, PM1 to PM2"),
            ),
        )
    },
)

private val conversion: FormTab = FormTab(
    title = "Conversion",
    fields = { listOf(CNV_N, CNV_RATE) },
    note = { "EFF reads I% as a nominal rate and gives the effective rate; APR reads I% as an effective rate and gives the nominal one." },
    compute = { input ->
        val n = input.num(CNV_N)
        val rate = input.num(CNV_RATE)
        FormResult(listOf(item("EFF", Finance.effectiveRate(n, rate), "effective %"), item("APR", Finance.nominalRate(n, rate), "nominal %")))
    },
)

private val cost: FormTab = FormTab(
    title = "Cost/Sell/Margin",
    fields = { listOf(COST, SELL, MARGIN) },
    note = { "Enter two of the three and tap Solve beside the third." },
    action = null,
    compute = { input ->
        val f = input.solveFor ?: MARGIN
        val x = when (f) {
            COST -> Finance.cost(input.num(SELL), input.num(MARGIN))
            SELL -> Finance.sell(input.num(COST), input.num(MARGIN))
            else -> Finance.margin(input.num(COST), input.num(SELL))
        }
        FormResult(listOf(item(f.label, x)), updates = mapOf(f to money(x)))
    },
)

private val dateText = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault())

private fun date(vm: CalcViewModel, key: String): LocalDate =
    (vm.formValues[key] as? Value.Num)?.let { LocalDate.ofEpochDay(it.z.re.toDouble().toLong()) } ?: LocalDate.now()

private fun period(p: Period): String = buildList {
    if (p.years != 0) add("${p.years} y")
    if (p.months != 0) add("${p.months} m")
    if (p.days != 0 || isEmpty()) add("${p.days} d")
}.joinToString(" ")

private fun daysTab(vm: CalcViewModel) = FormTab(
    title = "Days",
    header = {
        DateRow("Start", date(vm, D1)) { vm.formValues[D1] = Value.of(it.toEpochDay()); vm.scheduleSave() }
        DateRow("End", date(vm, D2)) { vm.formValues[D2] = Value.of(it.toEpochDay()); vm.scheduleSave() }
    },
    fields = { listOf(ADD_DAYS) },
    live = true,
    compute = { input ->
        val d1 = date(vm, D1)
        val d2 = date(vm, D2)
        val days = Finance.days(d1, d2)
        val add = input.whole(ADD_DAYS).toLong()
        val p = if (days >= 0) Period.between(d1, d2) else Period.between(d2, d1)
        FormResult(
            listOf(
                Line.Item("Days", Value.of(days), "start to end"),
                Line.Item("Days 360", Value.of(Finance.days360(d1, d2)), "30/360 basis"),
                Line.Text("Weeks", "${days / 7} w ${days % 7} d"),
                Line.Text("Period", period(p)),
                Line.Text("Start + n", d1.plusDays(add).format(dateText)),
                Line.Text("Start − n", d1.minusDays(add).format(dateText)),
            ),
        )
    },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRow(label: String, date: LocalDate, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(96.dp))
        OutlinedButton(onClick = { open = true }) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text(date.format(dateText))
        }
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L))) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

/** The CG50's Financial mode: interest, cash flows, amortization, conversion, margins and days. */
@Composable
fun FinancialScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember(vm) { listOf(compound, simple, cashFlow, amortization, conversion, cost, daysTab(vm)) }
    FormScreen(vm, "Financial", tabs, onBack)
}
