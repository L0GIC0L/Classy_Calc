package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.finance.Finance
import com.l0gic0l.casiocalc.math.finance.Finance.Bond
import com.l0gic0l.casiocalc.math.finance.Finance.Depreciation
import com.l0gic0l.casiocalc.math.finance.Finance.Tvm
import com.l0gic0l.casiocalc.math.finance.Finance.TvmVar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FinanceTest {
    // A 30-year mortgage of 100 000 at 6 % with monthly payments.
    private val mortgage = Tvm(n = 360.0, rate = 6.0, pv = 100000.0, pmt = -599.5505251527569, fv = 0.0)

    @Test fun tvmSolvesEachValue() {
        assertEquals(-599.5505251527569, Finance.solveTvm(mortgage, TvmVar.PMT), 1e-9)
        assertEquals(360.0, Finance.solveTvm(mortgage, TvmVar.N), 1e-9)
        assertEquals(100000.0, Finance.solveTvm(mortgage, TvmVar.PV), 1e-6)
        assertEquals(0.0, Finance.solveTvm(mortgage, TvmVar.FV), 1e-6)
        assertEquals(6.0, Finance.solveTvm(mortgage, TvmVar.RATE), 1e-9)
    }

    @Test fun tvmYearlyAndAnnuityDue() {
        val saving = Tvm(n = 10.0, rate = 5.0, pv = -1000.0, pmt = 0.0, fv = 0.0, py = 1.0, cy = 1.0)
        assertEquals(1628.894626777442, Finance.solveTvm(saving, TvmVar.FV), 1e-9)
        val due = Tvm(n = 10.0, rate = 5.0, pv = 0.0, pmt = -100.0, fv = 0.0, py = 1.0, cy = 1.0, begin = true)
        assertEquals(1320.6787162326282, Finance.solveTvm(due, TvmVar.FV), 1e-9)
        assertEquals(5.0, Finance.solveTvm(due.copy(fv = 1320.6787162326282), TvmVar.RATE), 1e-9)
    }

    @Test fun tvmAtZeroInterest() {
        val t = Tvm(n = 10.0, rate = 0.0, pv = 1000.0, pmt = -100.0, fv = 0.0)
        assertEquals(0.0, Finance.solveTvm(t, TvmVar.FV), 1e-9)
        assertEquals(10.0, Finance.solveTvm(t, TvmVar.N), 1e-12)
        assertEquals(0.0, Finance.solveTvm(t, TvmVar.RATE), 1e-9)
    }

    @Test fun tvmWithoutAnswer() {
        // Paying in and getting more back with no time to grow: no rate fits.
        assertThrows(CalcException::class.java) {
            Finance.solveTvm(Tvm(n = 10.0, rate = 0.0, pv = 100.0, pmt = 10.0, fv = 100.0), TvmVar.RATE)
        }
    }

    @Test fun amortization() {
        val a = Finance.amortization(1.0, 12.0, mortgage)
        assertEquals(-500.0, a.int, 1e-9)
        assertEquals(-99.5505251527569, a.prn, 1e-9)
        assertEquals(98771.98828772323, a.bal, 1e-6)
        assertEquals(-5966.594589556309, a.sumInt, 1e-6)
        assertEquals(-1228.011712276774, a.sumPrn, 1e-6)
        assertEquals(0.0, Finance.amortization(360.0, 360.0, mortgage).bal, 1e-6)
    }

    @Test fun simpleInterest() {
        val (si, sfv) = Finance.simpleInterest(120.0, 7.0, -10000.0, days360 = false)
        assertEquals(230.13698630136986, si, 1e-9)
        assertEquals(10230.13698630137, sfv, 1e-9)
    }

    @Test fun cashFlow() {
        val cash = listOf(-1000.0, 300.0, 400.0, 500.0, 200.0)
        assertEquals(115.56587664776976, Finance.npv(10.0, cash), 1e-9)
        assertEquals(115.56587664776976 * 1.1 * 1.1 * 1.1 * 1.1, Finance.nfv(10.0, cash), 1e-9)
        assertEquals(23.375192852825865, Finance.irr(listOf(-1000.0, 500.0, 500.0, 500.0)), 1e-9)
        assertEquals(10.0, Finance.irr(listOf(-100.0, 110.0)), 1e-9)
        assertEquals(2.0, Finance.paybackPeriod(0.0, listOf(-100.0, 50.0, 50.0, 50.0))!!, 1e-12)
        assertEquals(1.5, Finance.paybackPeriod(0.0, listOf(-100.0, 60.0, 80.0))!!, 1e-12)
        assertNull(Finance.paybackPeriod(0.0, listOf(-100.0, 10.0, 10.0)))
    }

    @Test fun rateConversion() {
        assertEquals(12.682503013196978, Finance.effectiveRate(12.0, 12.0), 1e-9)
        assertEquals(12.0, Finance.nominalRate(12.0, 12.682503013196978), 1e-9)
    }

    @Test fun costSellMargin() {
        assertEquals(50.0, Finance.sell(40.0, 20.0), 1e-12)
        assertEquals(40.0, Finance.cost(50.0, 20.0), 1e-12)
        assertEquals(20.0, Finance.margin(40.0, 50.0), 1e-12)
    }

    @Test fun days() {
        assertEquals(364, Finance.days(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
        assertEquals(366, Finance.days(LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1)))
        assertEquals(31, Finance.days360(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 3, 1)))
        assertEquals(360, Finance.days360(LocalDate.of(2025, 3, 31), LocalDate.of(2026, 3, 31)))
    }

    /** The worked examples of Excel's SLN, SYD and DDB functions. */
    @Test fun depreciation() {
        fun year(method: Depreciation, cost: Double, salvage: Double, life: Double, year: Int, factor: Double = 2.0) =
            Finance.depreciation(method, cost, salvage, life, factor)[year - 1]
        assertEquals(2250.0, year(Depreciation.STRAIGHT, 30000.0, 7500.0, 10.0, 1), 1e-9)
        assertEquals(4090.909090909091, year(Depreciation.DIGITS, 30000.0, 7500.0, 10.0, 1), 1e-9)
        assertEquals(409.0909090909091, year(Depreciation.DIGITS, 30000.0, 7500.0, 10.0, 10), 1e-9)
        assertEquals(480.0, year(Depreciation.DECLINING, 2400.0, 300.0, 10.0, 1), 1e-9)
        assertEquals(306.0, year(Depreciation.DECLINING, 2400.0, 300.0, 10.0, 2, factor = 1.5), 1e-9)
        assertEquals(22.12, year(Depreciation.DECLINING, 2400.0, 300.0, 10.0, 10), 0.005)
        assertEquals(40.0, year(Depreciation.DECLINING, 2400.0, 300.0, 120.0, 1), 1e-9)
        assertEquals(1.32, year(Depreciation.DECLINING, 2400.0, 300.0, 3650.0, 1), 0.005)
        for (method in Depreciation.entries) {
            val years = Finance.depreciation(method, 5000.0, 1200.0, 7.0, 2.0)
            assertEquals(7, years.size)
            assertEquals("$method ends at the salvage value", 3800.0, years.sum(), 1e-9)
        }
        assertThrows(CalcException::class.java) { Finance.depreciation(Depreciation.STRAIGHT, 100.0, 200.0, 5.0) }
        assertThrows(CalcException::class.java) { Finance.depreciation(Depreciation.STRAIGHT, 100.0, 20.0, 2.5) }
    }

    private fun bond(from: String, to: String, coupon: Double, times: Int, days360: Boolean, redemption: Double = 100.0) =
        Bond(LocalDate.parse(from), LocalDate.parse(to), coupon, redemption, times, days360)

    /** Worked out with QuantLib; the first, the third and the fourth are the examples of Excel's PRICE, DURATION and MDURATION. */
    @Test fun bondPrices() {
        fun check(b: Bond, yield: Double, price: Double, interest: Double, duration: Double? = null, modified: Double? = null) {
            val v = b.at(yield)
            assertEquals(price, v.price, 1e-9)
            assertEquals(interest, v.interest, 1e-9)
            duration?.let { assertEquals(it, v.duration, 1e-9) }
            modified?.let { assertEquals(it, v.modified, 1e-9) }
            assertEquals("the yield follows from the price", yield, b.yieldAt(price), 1e-8)
        }
        check(bond("2008-02-15", "2017-11-15", 5.75, 2, days360 = true), 6.5, 94.63436162132218, 1.4375, 7.416484696350573, 7.183036025521137)
        check(bond("2008-02-15", "2017-11-15", 5.75, 2, days360 = false), 6.5, 94.63544920787726, 1.4532967032967026, 7.413737443603316, 7.180375248041953)
        check(bond("2018-07-01", "2048-01-01", 8.0, 2, days360 = false), 9.0, 89.71663348503779, 0.0, 10.91914528159193, 10.44894285319802)
        check(bond("2008-01-01", "2016-01-01", 8.0, 2, days360 = false), 9.0, 94.38299247544694, 0.0, 5.9937749555451845, 5.735669813918837)
        check(bond("2025-03-10", "2031-09-20", 3.0, 1, days360 = true), 4.2, 93.25535081750802, 1.4166666666666667, 5.91863918401644, 5.680075992338234)
        check(bond("2025-03-10", "2031-09-20", 3.0, 1, days360 = false), 4.2, 93.25201444701196, 1.4054794520547945, 5.922368255553731, 5.683654755809722)
        check(bond("2025-03-10", "2031-09-20", 3.0, 2, days360 = false, redemption = 105.0), 4.2, 97.0216580921055, 1.4171270718232044, 5.888977454154317, 5.767852550591888)
        // A bond that ends on the last day of a month pays its coupons on the last day of theirs.
        check(bond("2026-04-12", "2030-08-31", 4.5, 2, days360 = false), 5.0, 98.04865986993828, 0.5258152173913043, 4.002121029235702, 3.9045083212055633)
        // By hand, with 180 days and a whole coupon in every half-year. QuantLib counts 178 from the end of August to that of
        // February, and shortens those coupons too, which gives 98.0573.
        check(bond("2026-04-12", "2030-08-31", 4.5, 2, days360 = true), 5.0, 98.0485931849975, 0.525)
        // Nothing is discounted at a yield of 0.
        check(bond("2026-04-12", "2030-08-20", 4.5, 2, days360 = true), 0.0, 119.6, 0.65, 4.0187572187572185)
        // In the last coupon period the interest is simple.
        check(bond("2025-10-01", "2026-01-20", 5.0, 2, days360 = false), 6.0, 99.6861001801053, 0.9918478260869565)
    }

    /** The example of Excel's YIELD function. */
    @Test fun bondYield() {
        assertEquals(6.5, bond("2008-02-15", "2016-11-15", 5.75, 2, days360 = true).yieldAt(95.04287), 1e-6)
        assertThrows(CalcException::class.java) { bond("2026-01-01", "2025-01-01", 5.0, 2, days360 = true).at(4.0) }
    }

    /** What is owed on the mortgage falls to nothing; the same sums as the amortization. */
    @Test fun balanceAfterEachPayment() {
        assertEquals(-100000.0, Finance.balanceAfter(mortgage, 0.0), 1e-9)
        assertEquals(-Finance.amortization(1.0, 12.0, mortgage).bal, Finance.balanceAfter(mortgage, 12.0), 1e-6)
        assertEquals(0.0, Finance.balanceAfter(mortgage, 360.0), 1e-6)
    }

    /** Nothing is left of a loan that is paid off, not a billionth. */
    @Test fun aPaidOffLoanIsSettled() {
        assertEquals(0.0, Finance.amortization(1.0, 360.0, mortgage).bal, 0.0)
        assertEquals(0.0, Finance.solveTvm(mortgage, TvmVar.FV), 0.0)
        assertEquals(-0.01, Finance.solveTvm(mortgage.copy(pv = mortgage.pv + 0.01 / 6.022575212263), TvmVar.FV), 1e-6)
    }

    /** But what is only small stays: a thousand to come in 500 years. */
    @Test fun aSmallValueIsNotRoundOff() {
        val far = Finance.Tvm(500.0, 10.0, 0.0, 0.0, 1000.0, 1.0, 1.0)
        assertEquals(-1000 * Math.pow(1.1, -500.0), Finance.solveTvm(far, TvmVar.PV), 1e-28)
        assertEquals(-100 / (Math.pow(1.1, 500.0) - 1), Finance.solveTvm(far, TvmVar.PMT), 1e-28)
        // The last answer still stands in the cell that is solved for; it must not matter.
        assertEquals(-599.5505251527569, Finance.solveTvm(mortgage.copy(pmt = 1e30, fv = 0.0), TvmVar.PMT), 1e-9)
    }

    @Test fun amortizationKeepsTheParts() {
        val a = Finance.amortization(3.0, 5.0, mortgage)
        assertEquals(listOf(3, 4, 5), a.parts.map { it.payment })
        assertEquals(a.sumInt, a.parts.sumOf { it.interest }, 1e-9)
        assertEquals(a.sumPrn, a.parts.sumOf { it.principal }, 1e-9)
        // Of many payments only some are kept, at even steps.
        val many = Finance.amortization(1.0, 5000.0, mortgage).parts
        assertTrue("${many.size}", many.size in 100..400)
        assertEquals(1, many.first().payment)
        assertEquals(1, many.zipWithNext { a, b -> b.payment - a.payment }.distinct().size)
    }

    /** The end of February counts as the 30th in the US rule. */
    @Test fun days360InFebruary() {
        assertEquals(42, Finance.days360(LocalDate.of(2026, 2, 28), LocalDate.of(2026, 4, 12)))
        assertEquals(360, Finance.days360(LocalDate.of(2027, 2, 28), LocalDate.of(2028, 2, 29)))
        assertEquals(43, Finance.days360(LocalDate.of(2028, 2, 28), LocalDate.of(2028, 4, 11)))
    }
}
