package com.l0gic0l.casiocalc.math.finance

import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.mathError
import com.l0gic0l.casiocalc.math.numeric.Numeric
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.expm1
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.ln1p

/**
 * The CG50's Financial mode. Money follows its sign convention: money received is positive and
 * money paid out is negative, so a loan has a positive PV and negative payments.
 */
object Finance {

    // ---- Simple interest ----------------------------------------------------------------------

    /** Interest SI and future value SFV after [days] at [rate] % a year on [pv]. */
    fun simpleInterest(days: Double, rate: Double, pv: Double, days360: Boolean): Pair<Double, Double> {
        val siPrime = days / (if (days360) 360.0 else 365.0) * pv * rate / 100
        return -siPrime to -(pv + siPrime)
    }

    // ---- Compound interest (time value of money) ------------------------------------------------

    /** Interest rate per payment period from the annual rate [rate] %. */
    fun periodicRate(rate: Double, py: Double, cy: Double): Double {
        if (py <= 0) argError("P/Y must be positive")
        if (cy <= 0) argError("C/Y must be positive")
        val r = rate / 100
        if (r / cy <= -1) mathError("I% is too low")
        return expm1(cy / py * ln1p(r / cy))
    }

    /** The annual rate % that gives the periodic rate [i]. */
    fun annualRate(i: Double, py: Double, cy: Double): Double = 100 * cy * expm1(py / cy * ln1p(i))

    /** (1 − (1 + i)⁻ⁿ) / i, which is n when i = 0. */
    private fun annuity(i: Double, n: Double): Double = if (i == 0.0) n else -expm1(-n * ln1p(i)) / i

    private fun discount(i: Double, n: Double): Double = Math.exp(-n * ln1p(i))

    /** The TVM equation; zero when the five values agree. */
    private fun balance(n: Double, i: Double, pv: Double, pmt: Double, fv: Double, begin: Boolean): Double {
        val alpha = if (begin) 1 + i else 1.0
        return pv + alpha * pmt * annuity(i, n) + fv * discount(i, n)
    }

    enum class TvmVar { N, RATE, PV, PMT, FV }

    /** The five TVM values; P/Y and C/Y are payments and compoundings per year. */
    data class Tvm(
        val n: Double,
        val rate: Double,
        val pv: Double,
        val pmt: Double,
        val fv: Double,
        val py: Double = 12.0,
        val cy: Double = 12.0,
        val begin: Boolean = false,
    )

    /** Works out [unknown] from the other four values. */
    fun solveTvm(t: Tvm, unknown: TvmVar): Double {
        val result = if (unknown == TvmVar.RATE) solveRate(t) else {
            val i = periodicRate(t.rate, t.py, t.cy)
            val alpha = if (t.begin) 1 + i else 1.0
            when (unknown) {
                TvmVar.FV -> -(t.pv + alpha * t.pmt * annuity(i, t.n)) / discount(i, t.n)
                TvmVar.PV -> -(alpha * t.pmt * annuity(i, t.n) + t.fv * discount(i, t.n))
                TvmVar.PMT -> {
                    val a = alpha * annuity(i, t.n)
                    if (a == 0.0) mathError("n must not be 0")
                    -(t.pv + t.fv * discount(i, t.n)) / a
                }
                TvmVar.N -> {
                    if (i == 0.0) {
                        if (t.pmt == 0.0) mathError("PMT must not be 0")
                        -(t.pv + t.fv) / t.pmt
                    } else {
                        val k = alpha * t.pmt / i
                        val v = (t.pv + k) / (k - t.fv)
                        if (!(v > 0) || v.isInfinite()) mathError("no number of payments fits")
                        -ln(v) / ln1p(i)
                    }
                }
                TvmVar.RATE -> error("handled above")
            }
        }
        if (result.isNaN() || result.isInfinite()) mathError()
        return result
    }

    private fun solveRate(t: Tvm): Double {
        if (t.n <= 0) argError("n must be positive")
        if (t.py <= 0 || t.cy <= 0) argError("P/Y and C/Y must be positive")
        val i = periodicRoot { i -> balance(t.n, i, t.pv, t.pmt, t.fv, t.begin) }
        return annualRate(i, t.py, t.cy)
    }

    /**
     * A root of [f] for a periodic rate above −100 %. There can be several when the cash flows
     * change sign more than once; this picks the one closest to zero, as a person would expect.
     */
    private fun periodicRoot(f: (Double) -> Double): Double {
        val points = buildList {
            add(-0.999999)
            var x = -0.99
            while (x < -1e-6) {
                add(x); x /= 1.25
            }
            add(0.0)
            x = 1e-6
            while (x < 1e6) {
                add(x); x *= 1.25
            }
        }.sorted()
        val values = points.map { runCatching { f(it) }.getOrDefault(Double.NaN) }
        var best: Double? = null
        for (k in 0 until points.size - 1) {
            val a = values[k]
            val b = values[k + 1]
            if (a.isNaN() || b.isNaN() || a.isInfinite() || b.isInfinite()) continue
            val root = when {
                a == 0.0 -> points[k]
                a * b < 0 -> Numeric.brent(f, points[k], points[k + 1], a, b)
                else -> continue
            }
            if (best == null || abs(root) < abs(best)) best = root
        }
        return best ?: throw CalcException(ErrorKind.CANT_SOLVE)
    }

    // ---- Amortization --------------------------------------------------------------------------

    /**
     * Payment [pm1]'s interest and principal parts, the balance after payment [pm2] and the
     * interest and principal paid from [pm1] to [pm2]. INT and PRN take the sign of PMT.
     */
    class Amortization(val bal: Double, val int: Double, val prn: Double, val sumInt: Double, val sumPrn: Double)

    fun amortization(pm1: Double, pm2: Double, t: Tvm): Amortization {
        if (pm1 != floor(pm1) || pm2 != floor(pm2) || pm1 < 1 || pm2 < pm1) argError("need 1 ≤ PM1 ≤ PM2, whole numbers")
        if (pm2 > 1_000_000) argError("PM2 is too large")
        val i = periodicRate(t.rate, t.py, t.cy)
        var bal = t.pv
        var int1 = 0.0
        var prn1 = 0.0
        var sumInt = 0.0
        var sumPrn = 0.0
        val last = pm2.toInt()
        for (j in 1..last) {
            val prn = if (t.begin && j == 1) t.pmt else t.pmt + bal * i
            val int = t.pmt - prn
            bal += prn
            if (j == pm1.toInt()) {
                int1 = int; prn1 = prn
            }
            if (j >= pm1) {
                sumInt += int; sumPrn += prn
            }
        }
        return Amortization(bal, int1, prn1, sumInt, sumPrn)
    }

    // ---- Cash flow -----------------------------------------------------------------------------

    /** Net present value of [cash] (CF₀, CF₁ …) at [rate] % per period. */
    fun npv(rate: Double, cash: List<Double>): Double {
        if (cash.isEmpty()) argError("the cash flow list is empty")
        val i = rate / 100
        if (i <= -1) mathError("I% is too low")
        return cash.indices.sumOf { cash[it] * discount(i, it.toDouble()) }
    }

    /** Net future value: the NPV carried to the end of the last period. */
    fun nfv(rate: Double, cash: List<Double>): Double = npv(rate, cash) / discount(rate / 100, (cash.size - 1).toDouble())

    /** Internal rate of return in %: the rate that makes the NPV zero. */
    fun irr(cash: List<Double>): Double {
        if (cash.size < 2) argError("need at least two cash flows")
        return 100 * periodicRoot { i -> cash.indices.sumOf { cash[it] * discount(i, it.toDouble()) } }
    }

    /**
     * Payback period: when the running NPV first reaches zero, interpolated within that period.
     * Zero when CF₀ is not negative; null when the investment never pays back.
     */
    fun paybackPeriod(rate: Double, cash: List<Double>): Double? {
        if (cash.isEmpty()) argError("the cash flow list is empty")
        if (cash[0] >= 0) return 0.0
        val i = rate / 100
        var running = cash[0]
        for (k in 1 until cash.size) {
            val next = running + cash[k] * discount(i, k.toDouble())
            if (next >= 0) return (k - 1) - running / (next - running)
            running = next
        }
        return null
    }

    // ---- Interest conversion -------------------------------------------------------------------

    /** Effective annual rate % from nominal [apr] % compounded [n] times a year. */
    fun effectiveRate(n: Double, apr: Double): Double {
        if (n <= 0) argError("n must be positive")
        if (apr / 100 / n <= -1) mathError()
        return 100 * expm1(n * ln1p(apr / 100 / n))
    }

    /** Nominal annual rate % compounded [n] times a year that gives the effective rate [eff] %. */
    fun nominalRate(n: Double, eff: Double): Double {
        if (n <= 0) argError("n must be positive")
        if (eff <= -100) mathError()
        return 100 * n * expm1(ln1p(eff / 100) / n)
    }

    // ---- Cost, selling price and margin -----------------------------------------------------------

    fun cost(sell: Double, margin: Double): Double = sell * (1 - margin / 100)

    fun sell(cost: Double, margin: Double): Double {
        if (margin == 100.0) mathError("margin of 100 % has no selling price")
        return cost / (1 - margin / 100)
    }

    fun margin(cost: Double, sell: Double): Double {
        if (sell == 0.0) mathError("selling price must not be 0")
        return (1 - cost / sell) * 100
    }

    // ---- Days ----------------------------------------------------------------------------------

    /** Actual days from [d1] to [d2] (negative when [d2] is earlier). */
    fun days(d1: LocalDate, d2: LocalDate): Long = ChronoUnit.DAYS.between(d1, d2)

    /** Days on the 30/360 basis (US), as banks count them for some loans and bonds. */
    fun days360(d1: LocalDate, d2: LocalDate): Long {
        var day1 = d1.dayOfMonth
        var day2 = d2.dayOfMonth
        if (day1 == 31) day1 = 30
        if (day2 == 31 && day1 == 30) day2 = 30
        return (d2.year - d1.year) * 360L + (d2.monthValue - d1.monthValue) * 30L + (day2 - day1)
    }
}
