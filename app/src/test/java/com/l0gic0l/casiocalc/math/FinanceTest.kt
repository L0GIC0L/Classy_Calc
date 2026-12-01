package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.finance.Finance
import com.l0gic0l.casiocalc.math.finance.Finance.Tvm
import com.l0gic0l.casiocalc.math.finance.Finance.TvmVar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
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
}
