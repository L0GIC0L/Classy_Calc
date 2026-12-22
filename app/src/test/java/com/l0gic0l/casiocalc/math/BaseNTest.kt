package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.basen.BaseN
import com.l0gic0l.casiocalc.math.basen.Radix
import org.junit.Assert.assertEquals
import org.junit.Test

class BaseNTest {
    @Test fun arithmeticAndLogic() {
        assertEquals(255, BaseN.evaluate("FF", Radix.HEX))
        assertEquals(10, BaseN.evaluate("1010", Radix.BIN))
        assertEquals(-1, BaseN.evaluate("FFFFFFFF", Radix.HEX))
        assertEquals(3, BaseN.evaluate("7÷2", Radix.DEC))
        assertEquals(26, BaseN.evaluate("h10 + b1010", Radix.DEC))
        assertEquals(0b1000, BaseN.evaluate("1100 and 1010", Radix.BIN))
        assertEquals(0b0110, BaseN.evaluate("1100 xor 1010", Radix.BIN))
        assertEquals(-6, BaseN.evaluate("not 5", Radix.DEC))
        assertEquals(-5, BaseN.evaluate("Neg 5", Radix.DEC))
        assertEquals("FFFFFFFF", BaseN.format(-1, Radix.HEX))
        assertEquals("0000 0000 0000 0000 0000 0000 0000 1010", BaseN.format(10, Radix.BIN))
    }

    /** A number written for typing: no zeros in front, and it reads back as the same number. */
    @Test fun literals() {
        assertEquals("FF", BaseN.literal(255, Radix.HEX))
        assertEquals("1010", BaseN.literal(10, Radix.BIN))
        assertEquals("0", BaseN.literal(0, Radix.OCT))
        assertEquals("−5", BaseN.literal(-5, Radix.DEC))
        assertEquals("FFFFFFFB", BaseN.literal(-5, Radix.HEX))
        for (v in listOf(0, 1, -1, 42, -42, 123456789, Int.MAX_VALUE, Int.MIN_VALUE)) for (r in Radix.entries) {
            assertEquals("$v in $r", v, BaseN.evaluate(BaseN.literal(v, r), r))
        }
    }

    @Test(expected = CalcException::class)
    fun overflow() {
        BaseN.evaluate("2147483647+1", Radix.DEC)
    }
}
