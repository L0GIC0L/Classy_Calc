package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.graph.LetterRange
import com.l0gic0l.casiocalc.math.graph.exactValue
import com.l0gic0l.casiocalc.math.graph.lettersIn
import com.l0gic0l.casiocalc.math.num.BigRational
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import org.junit.Assert.assertEquals
import org.junit.Test

class LettersTest {
    @Test fun theLettersOfAFunction() {
        assertEquals(setOf("A", "B"), lettersIn(row("A*sin(BX)"), "X"))
        assertEquals(setOf("A", "X"), lettersIn(row("AX+Y"), "Y"))
        assertEquals(emptySet<String>(), lettersIn(row("X²+1"), "X"))
        assertEquals("not finished", emptySet<String>(), lettersIn(row("A+"), "X"))
        assertEquals(emptySet<String>(), lettersIn(row(""), "X"))
    }

    @Test fun aSliderStopsAtRoundNumbers() {
        val r = LetterRange()
        assertEquals(0.1, r.step, 1e-12)
        assertEquals(1.3, r.snap(1.26), 1e-12)
        assertEquals(1.26, r.snap(1.2638, fine = 10), 1e-12)
        assertEquals(5.0, r.snap(7.0), 0.0)
        assertEquals(10.0, LetterRange(0.0, 1000.0).step, 1e-9)
        assertEquals(LetterRange(-5.0, 12.0), r.around(12.0))
        assertEquals(r, r.around(Double.NaN))
    }

    @Test fun byItselfALetterGoesUpAndDown() {
        val r = LetterRange(0.0, 6.0)
        assertEquals(3.0, r.swing(3.0, 0.0), 1e-9)
        assertEquals(5.0, r.swing(3.0, 2.0), 1e-9)
        assertEquals("it turns at the end", 4.0, r.swing(3.0, 5.0), 1e-9)
        assertEquals(1.0, r.swing(3.0, 10.0), 1e-9)
        assertEquals("a whole round", 3.0, r.swing(3.0, 12.0), 1e-9)
    }

    @Test fun shortDecimalsAreExact() {
        assertEquals(Value.of(Real.of(BigRational.approximate(0.3, 10, 1e-9)!!)), exactValue(0.1 + 0.2))
        assertEquals(Value.of(0), exactValue(0.0))
        assertEquals(Value.of(-2), exactValue(-2.0))
    }
}
