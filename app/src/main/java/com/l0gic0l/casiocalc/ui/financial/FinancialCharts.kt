package com.l0gic0l.casiocalc.ui.financial

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.l0gic0l.casiocalc.math.finance.Finance
import com.l0gic0l.casiocalc.ui.tools.Curve
import com.l0gic0l.casiocalc.ui.tools.ToolChart
import com.l0gic0l.casiocalc.ui.tools.figures
import com.l0gic0l.casiocalc.ui.tools.heightsOf
import com.l0gic0l.casiocalc.ui.tools.sampled
import kotlin.math.abs

/** What is owed or saved from the first payment to the last. */
@Composable
internal fun BalanceChart(t: Finance.Tvm) {
    val signed = remember(t) { sampled(0.0, t.n) { Finance.balanceAfter(t, it) } }
    // At a very high rate the balance may outgrow every number.
    val known = signed.filter { it.isFinite() }
    if (known.size < 2) return
    val dust = known.maxOf { abs(it) } * 1e-6f
    val owed = known.all { it <= dust }
    val values = if (owed) FloatArray(signed.size) { -signed[it] } else signed
    val caption = when {
        owed -> "What is owed after each payment"
        known.all { it >= -dust } -> "What is saved after each payment"
        else -> "The balance after each payment, below 0 when it is owed"
    }
    val heights = heightsOf(values, whole = values.indices) ?: return
    ToolChart(
        listOf(Curve("Balance", values, MaterialTheme.colorScheme.primary)), 0.0, t.n, heights.low, heights.high,
        "$caption: ${figures(values.first().toDouble(), 4)} at first, ${if (values.last().isFinite()) figures(values.last().toDouble(), 4) else "too much to show"} after ${figures(t.n, 6)}",
        caption = caption, area = 0.0 to t.n,
    )
}

/** How the payments divide into interest and principal. */
@Composable
internal fun PaymentsChart(parts: List<Finance.Part>) {
    val scheme = MaterialTheme.colorScheme
    val interest = FloatArray(parts.size) { abs(parts[it].interest).toFloat() }
    val principal = FloatArray(parts.size) { abs(parts[it].principal).toFloat() }
    val heights = heightsOf(interest, principal, whole = parts.indices) ?: return
    val first = parts.first()
    val last = parts.last()
    ToolChart(
        listOf(Curve("Interest", interest, scheme.tertiary), Curve("Principal", principal, scheme.primary)),
        first.payment.toDouble(), last.payment.toDouble(), heights.low, heights.high,
        "Interest and principal of the payments ${first.payment} to ${last.payment}", caption = "in each payment",
    )
}

/** What [cash] is worth today at every interest rate, with the rate that was asked for and the one at which it is worth nothing. */
@Composable
internal fun PresentValueChart(cash: List<Double>, rate: Double, irr: Double?) {
    val high = maxOf(10.0, rate * 1.6, (irr ?: 0.0) * 1.6)
    val low = minOf(0.0, rate, (irr ?: 0.0) * 1.3).coerceAtLeast(-99.0)
    val values = remember(cash, low, high) { sampled(low, high) { Finance.npv(it, cash) } }
    val heights = heightsOf(values) ?: return
    val here = Finance.npv(rate, cash)
    ToolChart(
        listOf(Curve("NPV", values, MaterialTheme.colorScheme.primary)), low, high, heights.low, heights.high,
        "Net present value for interest rates from ${figures(low, 3)} to ${figures(high, 3)} %", dot = (rate to here).takeIf { rate >= low },
        caption = "NPV at each interest rate" + if (irr != null) ", 0 at the IRR" else "", marks = listOfNotNull(irr?.let { it to 0.0 }),
    )
}

/** What a thing is worth at the end of each year, from the day it is bought, with [year] picked out. */
@Composable
internal fun WorthChart(cost: Double, salvage: Double, losses: List<Double>, year: Int) {
    val worth = losses.runningFold(cost) { left, loss -> left - loss }
    val values = FloatArray(worth.size) { worth[it].toFloat() }
    val heights = heightsOf(values, whole = values.indices) ?: return
    ToolChart(
        listOf(Curve("Worth", values, MaterialTheme.colorScheme.primary, points = losses.size <= 60)), 0.0, losses.size.toDouble(), heights.low, heights.high,
        "Worth at the end of each year: ${figures(cost, 6)} new, ${figures(worth.last(), 6)} after ${losses.size} years", level = salvage.takeIf { it > 0 },
        dot = year.toDouble() to worth[year], caption = "What it is worth at the end of each year" + if (salvage > 0) ". Dashed: salvage value" else "",
    )
}

/** The price of a bond at the yields around [rate]: the more it is to earn, the less it may cost. */
@Composable
internal fun PriceChart(bond: Finance.Bond, rate: Double) {
    val low = if (rate >= 0) maxOf(0.0, rate - 5) else rate - 1
    val high = maxOf(low + 10, rate + 2)
    val values = remember(bond, low, high) { sampled(low, high) { bond.at(it).price } }
    val known = values.filter { it.isFinite() }
    val here = bond.at(rate).price
    // Towards a yield of −100 % the price runs off to infinity.
    if (known.size < 2 || here > 1e9) return
    val top = minOf(known.max().toDouble(), 10 * here)
    val bottom = known.min().toDouble()
    // The numbers of the yields stand at the bottom, below the curve.
    val span = (top - bottom).coerceAtLeast(1.0)
    ToolChart(
        listOf(Curve("Price", values, MaterialTheme.colorScheme.primary)), low, high, bottom - span * 0.2, top + span * 0.08,
        "Price for yields from ${figures(low, 3)} to ${figures(high, 3)} %", level = bond.redemption, dot = rate to here,
        caption = "Price at each yield. Dashed: redemption",
    )
}
