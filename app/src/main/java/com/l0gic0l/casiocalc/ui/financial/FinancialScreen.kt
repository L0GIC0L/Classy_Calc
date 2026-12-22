package com.l0gic0l.casiocalc.ui.financial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.l0gic0l.casiocalc.math.argError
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
import com.l0gic0l.casiocalc.ui.form.formDate
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.form.tiles
import java.time.LocalDate
import java.time.Period

// TVM values are shared by Compound Interest and Amortization, as on the calculator.
private val N = FormField("fin.n", "n", "n — number of payments", hint = "number of payments")
private val RATE = FormField("fin.rate", "I%", "I% — annual interest rate", hint = "annual interest rate")
private val PV = FormField("fin.pv", "PV", "PV — present value", hint = "present value")
private val PMT = FormField("fin.pmt", "PMT", "PMT — payment", hint = "payment each period")
private val FV = FormField("fin.fv", "FV", "FV — future value", hint = "future value")
private val PY = FormField("fin.py", "P/Y", "P/Y — payments per year", default = Value.of(12), hint = "payments per year")
private val CY = FormField("fin.cy", "C/Y", "C/Y — compoundings per year", default = Value.of(12), hint = "compoundings per year")
private val TVM = listOf(N, RATE, PV, PMT, FV)
private val UNKNOWN = FormChoice("fin.unknown", "Solve for", TVM.map { it.label }, default = 3)
private val TIMING = FormChoice("fin.begin", "Payments made", listOf("At end", "At start"))

private val SI_DAYS = FormField("fin.si.n", "Days", "Number of days", hint = "length of the loan")
private val SI_RATE = FormField("fin.si.rate", "I%", "I% — annual interest rate", hint = "annual interest rate")
private val SI_PV = FormField("fin.si.pv", "PV", "PV — principal", hint = "principal")
private val SI_YEAR = FormChoice("fin.si.year", "Year counted as", listOf("365 days", "360 days"))

private val CF_RATE = FormField("fin.cf.rate", "I%", "I% — interest rate per period", hint = "discount rate per period")
private val CF_CASH = FormField(
    "fin.cf.cash", "Csh", "Cash flows CF₀, CF₁ …: a list such as {−1000,300,400} or List 1",
    kind = FieldKind.LIST, defaultRow = MathRow(listOf(TokenNode(Tokens.list(1)))), hint = "cash flows, from time 0",
)

private val PM1 = FormField("fin.pm1", "PM1", "PM1 — first payment", default = Value.of(1), hint = "first payment", group = "Payments")
private val PM2 = FormField("fin.pm2", "PM2", "PM2 — last payment", default = Value.of(12), hint = "last payment", group = "Payments")
private val LOAN = listOf(RATE, PV, PMT, PY, CY).map { it.inGroup("Loan, as in Compound") }

private val CNV_N = FormField("fin.cnv.n", "n", "n — compoundings per year", default = Value.of(12), hint = "compoundings per year")
private val CNV_RATE = FormField("fin.cnv.rate", "I%", "I% — annual interest rate", hint = "annual interest rate")

private val COST = FormField("fin.cost", "Cost", "Cost", hint = "what it cost you")
private val SELL = FormField("fin.sell", "Sell", "Selling price", hint = "selling price")
private val MARGIN = FormField("fin.margin", "Margin%", "Margin %", hint = "profit as % of the price")
private val PRICES = listOf(COST, SELL, MARGIN)
private val FIND = FormChoice("fin.find", "Find", PRICES.map { it.label }, default = 2)

private val METHOD = FormChoice("fin.dep.method", "Method", listOf("Straight line", "Digits", "Declining"))
private val DEP_COST = FormField("fin.dep.cost", "Cost", "Cost when new", hint = "price when new")
private val DEP_SALVAGE = FormField("fin.dep.salvage", "Salvage", "Salvage value at the end of its life", hint = "worth at the end")
private val DEP_LIFE = FormField("fin.dep.life", "Life", "Life in years", default = Value.of(5), hint = "years of use")
private val DEP_FACTOR = FormField("fin.dep.factor", "Factor", "Factor of the declining balance", default = Value.of(2), hint = "2 for double declining")
private val DEP_YEAR = FormField("fin.dep.year", "Year", "Year to look at", default = Value.of(1), hint = "the year to look at")

private val BOND_FIND = FormChoice("fin.bond.find", "Find", listOf("Price", "Yield"))
private val BOND_TIMES = FormChoice("fin.bond.times", "Coupons a year", listOf("1", "2", "4"), default = 1)
private val BOND_DAYS = FormChoice("fin.bond.days", "Days counted", listOf("30/360", "Actual"))
private val BOND_FROM = FormField("fin.bond.from", "Bought", "Settlement date", default = null, kind = FieldKind.DATE, hint = "settlement date")
private val BOND_TO = FormField("fin.bond.to", "Ends", "Maturity date", default = null, kind = FieldKind.DATE, hint = "maturity date", defaultDate = { LocalDate.now().plusYears(10) })
private val BOND_COUPON = FormField("fin.bond.cpn", "CPN%", "CPN — coupon rate % a year", hint = "coupon rate a year")
private val BOND_RDV = FormField("fin.bond.rdv", "RDV", "RDV — redemption value per 100", default = Value.of(100), hint = "paid back per 100")
private val BOND_PRICE = FormField("fin.bond.prc", "PRC", "PRC — price per 100", default = Value.of(100), hint = "price per 100")
private val BOND_YIELD = FormField("fin.bond.yld", "YLD%", "YLD — yield to maturity % a year", hint = "yield to maturity")

private val D1 = FormField("fin.d1", "Start", "Start date", default = null, kind = FieldKind.DATE, hint = "first date")
private val D2 = FormField("fin.d2", "End", "End date", default = null, kind = FieldKind.DATE, hint = "second date")
private val ADD_DAYS = FormField("fin.days.add", "Days ±", "Days to add or subtract", default = Value.of(30), hint = "added to the start")

private fun tvm(input: FormInput) = Finance.Tvm(
    n = input.num(N), rate = input.num(RATE), pv = input.num(PV), pmt = input.num(PMT), fv = input.num(FV),
    py = input.num(PY), cy = input.num(CY), begin = input.choice(TIMING) == 1,
)

/** A picture under the answer, when there is something to show. */
private fun figure(shown: Boolean, content: @Composable () -> Unit): Line? = if (shown) Line.Figure(content) else null

private fun money(x: Double) = Value.of(Complex.approx(x))

private val compound: FormTab = FormTab(
    title = "Compound",
    choices = { listOf(UNKNOWN, TIMING) },
    fields = { listOf(N, RATE, PV, PMT, FV, PY, CY) },
    answer = { input -> TVM[input.choice(UNKNOWN)] },
    note = { "Money you receive is positive and money you pay out negative, so a loan has a positive PV and a negative PMT." },
    action = "Solve",
    compute = { input ->
        val field = TVM[input.choice(UNKNOWN)]
        val given = tvm(input)
        val x = Finance.solveTvm(given, TvmVar.entries[input.choice(UNKNOWN)])
        val solved = when (field) {
            N -> given.copy(n = x)
            RATE -> given.copy(rate = x)
            PV -> given.copy(pv = x)
            PMT -> given.copy(pmt = x)
            else -> given.copy(fv = x)
        }
        FormResult(listOfNotNull(tiles(item(field.label, x, field.hint)), figure(solved.n > 0) { BalanceChart(solved) }), updates = mapOf(field to money(x)))
    },
)

private val simple: FormTab = FormTab(
    title = "Simple",
    choices = { listOf(SI_YEAR) },
    fields = { listOf(SI_DAYS, SI_RATE, SI_PV) },
    note = { "Both results carry the sign of money you receive." },
    compute = { input ->
        val (si, sfv) = Finance.simpleInterest(input.num(SI_DAYS), input.num(SI_RATE), input.num(SI_PV), input.choice(SI_YEAR) == 1)
        FormResult(listOf(tiles(item("SI", si, "interest"), item("SFV", sfv, "principal + interest"))))
    },
)

private val cashFlow: FormTab = FormTab(
    title = "Cash flow",
    fields = { listOf(CF_RATE, CF_CASH) },
    note = { "Start the list with the investment at time 0, for example {−1000, 300, 400}, typed with SHIFT ( ), or use a list from Statistics." },
    compute = { input ->
        val rate = input.num(CF_RATE)
        val cash = input.list(CF_CASH)
        val irr = runCatching { Finance.irr(cash) }.getOrNull()
        val pbp = Finance.paybackPeriod(rate, cash)
        val lines = mutableListOf<Line>(
            tiles(item("NPV", Finance.npv(rate, cash), "net present value"), item("NFV", Finance.nfv(rate, cash), "net future value")),
        )
        if (irr != null && pbp != null) {
            lines += tiles(item("IRR", irr, "internal rate %"), item("PBP", pbp, "payback period"))
        } else {
            // A rate or a payback that does not exist is said in words.
            lines += if (irr != null) item("IRR", irr, "internal rate %") else Line.Text("IRR", "none", "internal rate %")
            lines += if (pbp != null) item("PBP", pbp, "payback period") else Line.Text("PBP", "never", "payback period")
        }
        lines += Line.Figure { PresentValueChart(cash, rate, irr) }
        FormResult(lines)
    },
)

private val amortization: FormTab = FormTab(
    title = "Amortization",
    choices = { listOf(TIMING) },
    fields = { listOf(PM1, PM2) + LOAN },
    note = { "Solve the payment in Compound first. INT and PRN split payment PM1; BAL is what is owed after PM2." },
    compute = { input ->
        val a = Finance.amortization(input.whole(PM1), input.whole(PM2), tvm(input))
        FormResult(
            listOfNotNull(
                tiles(item("BAL", a.bal, "balance after PM2")),
                tiles(item("INT", a.int, "interest in PM1"), item("PRN", a.prn, "principal in PM1")),
                tiles(item("ΣINT", a.sumInt, "interest, PM1–PM2"), item("ΣPRN", a.sumPrn, "principal, PM1–PM2")),
                figure(a.parts.size > 2) { PaymentsChart(a.parts) },
            ),
        )
    },
)

private val conversion: FormTab = FormTab(
    title = "Conversion",
    fields = { listOf(CNV_N, CNV_RATE) },
    note = { "EFF reads I% as a nominal rate (APR) and gives the effective one; APR goes the other way." },
    compute = { input ->
        val n = input.num(CNV_N)
        val rate = input.num(CNV_RATE)
        FormResult(listOf(tiles(item("EFF", Finance.effectiveRate(n, rate), "effective rate %"), item("APR", Finance.nominalRate(n, rate), "nominal rate %"))))
    },
)

private val cost: FormTab = FormTab(
    title = "Cost/Sell/Margin",
    choices = { listOf(FIND) },
    fields = { PRICES },
    answer = { input -> PRICES[input.choice(FIND)] },
    note = { "Enter the other two, then Solve." },
    action = "Solve",
    compute = { input ->
        val f = PRICES[input.choice(FIND)]
        val x = when (f) {
            COST -> Finance.cost(input.num(SELL), input.num(MARGIN))
            SELL -> Finance.sell(input.num(COST), input.num(MARGIN))
            else -> Finance.margin(input.num(COST), input.num(SELL))
        }
        FormResult(listOf(tiles(item(f.label, x, f.hint))), updates = mapOf(f to money(x)))
    },
)

private val depreciation: FormTab = FormTab(
    title = "Depreciation",
    choices = { listOf(METHOD) },
    fields = { input -> listOfNotNull(DEP_COST, DEP_SALVAGE, DEP_LIFE, DEP_FACTOR.takeIf { input.choice(METHOD) == 2 }, DEP_YEAR) },
    note = { input ->
        when (input.choice(METHOD)) {
            0 -> "The same loss every year."
            1 -> "Sum of the years’ digits: over 5 years the losses go as 5, 4, 3, 2 and 1."
            else -> "Each year loses Factor ÷ Life of what is left, down to the salvage value."
        }
    },
    compute = { input ->
        val cost = input.num(DEP_COST)
        val salvage = input.num(DEP_SALVAGE)
        val losses = Finance.depreciation(Finance.Depreciation.entries[input.choice(METHOD)], cost, salvage, input.num(DEP_LIFE), if (input.choice(METHOD) == 2) input.num(DEP_FACTOR) else 2.0)
        val year = input.whole(DEP_YEAR).toInt()
        if (year !in 1..losses.size) argError("the year must be from 1 to ${losses.size}")
        val lost = losses.take(year).sum()
        FormResult(
            listOf(
                tiles(item("Loss", losses[year - 1], "in year $year"), item("Worth", cost - lost, "at the end of year $year")),
                item("Lost so far", lost, "since it was new"),
                Line.Figure { WorthChart(cost, salvage, losses, year) },
            ),
        )
    },
)

private val bond: FormTab = FormTab(
    title = "Bond",
    choices = { listOf(BOND_FIND, BOND_TIMES, BOND_DAYS) },
    fields = { listOf(BOND_FROM, BOND_TO, BOND_COUPON, BOND_RDV, BOND_YIELD, BOND_PRICE) },
    answer = { input -> if (input.choice(BOND_FIND) == 0) BOND_PRICE else BOND_YIELD },
    note = { "For each 100 of face value. The interest since the last coupon is paid to the seller on top of the price." },
    action = "Solve",
    compute = { input ->
        val b = Finance.Bond(
            input.date(BOND_FROM), input.date(BOND_TO), input.num(BOND_COUPON), input.num(BOND_RDV),
            times = 1 shl input.choice(BOND_TIMES), days360 = input.choice(BOND_DAYS) == 0,
        )
        val price = input.choice(BOND_FIND) == 0
        val rate = if (price) input.num(BOND_YIELD) else b.yieldAt(input.num(BOND_PRICE))
        val v = b.at(rate)
        FormResult(
            listOf(
                tiles(if (price) item("PRC", v.price, "price") else item("YLD%", rate, "yield to maturity")),
                tiles(item("INT", v.interest, "interest so far"), item("CST", v.cost, "price + interest")),
                Line.Figure { PriceChart(b, rate) },
                Line.Item("Coupons", Value.of(b.coupons.toLong()), "still to come"),
                item("Duration", v.duration, "Macaulay, in years"),
                item("Modified", v.modified, "% lost per % of yield"),
            ),
            updates = if (price) mapOf(BOND_PRICE to money(v.price)) else mapOf(BOND_YIELD to money(rate)),
        )
    },
)

private fun period(p: Period): String = buildList {
    if (p.years != 0) add("${p.years} y")
    if (p.months != 0) add("${p.months} m")
    if (p.days != 0 || isEmpty()) add("${p.days} d")
}.joinToString(" ")

private val days: FormTab = FormTab(
    title = "Days",
    fields = { listOf(D1, D2, ADD_DAYS) },
    live = true,
    compute = { input ->
        val d1 = input.date(D1)
        val d2 = input.date(D2)
        val n = Finance.days(d1, d2)
        val add = input.whole(ADD_DAYS).toLong()
        val p = if (n >= 0) Period.between(d1, d2) else Period.between(d2, d1)
        FormResult(
            listOf(
                tiles(Line.Item("Days", Value.of(n), "start to end"), Line.Item("Days 360", Value.of(Finance.days360(d1, d2)), "30/360 basis")),
                Line.Text("Weeks", "${n / 7} w ${n % 7} d"),
                Line.Text("Period", period(p), "years, months, days"),
                Line.Text("Start + n", d1.plusDays(add).format(formDate)),
                Line.Text("Start − n", d1.minusDays(add).format(formDate)),
            ),
        )
    },
)

/** The CG50's Financial mode: interest, cash flows, amortization, conversion, margins, depreciation, bonds and days. */
@Composable
fun FinancialScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(compound, simple, cashFlow, amortization, conversion, cost, depreciation, bond, days) }
    FormScreen(vm, "Financial", tabs, onBack)
}
