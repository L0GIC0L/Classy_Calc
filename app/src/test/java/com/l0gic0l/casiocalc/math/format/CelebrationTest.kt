package com.l0gic0l.casiocalc.math.format

import com.l0gic0l.casiocalc.math.Calculator
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CelebrationTest {
    private fun answer(text: String) = Calculator.evaluate(row(text), Memory(), Settings()).value

    @Test
    fun famousAnswersAreCelebrated() {
        for (text in listOf("6*7", "1729", "111111111", "6174")) assertNotNull(text, Celebration.of(answer(text)))
    }

    @Test
    fun ordinaryAnswersAreNot() {
        for (text in listOf("0", "1", "2+2", "41", "43", "42.5", "-42")) assertNull(text, Celebration.of(answer(text)))
        assertNull(Celebration.of(Value.Lst(listOf(Complex.of(42)))))
    }
}
