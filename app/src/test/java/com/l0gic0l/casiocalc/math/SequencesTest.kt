package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Sequence
import com.l0gic0l.casiocalc.math.numeric.Sequences
import com.l0gic0l.casiocalc.math.numeric.Terms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SequencesTest {
    private val none = Sequence(true, MathRow(), MathRow())

    /** A rule in which n, a and b stand for the keys of the mode and / for ÷; squares are written with ². */
    private fun rule(text: String) = MathRow(
        text.flatMap { c ->
            when (c) {
                'n' -> listOf(TokenNode(Tokens.SEQ_N))
                'a' -> listOf(TokenNode(Tokens.SEQ_A))
                'b' -> listOf(TokenNode(Tokens.SEQ_B))
                '/' -> listOf(TokenNode(Tokens.DIV))
                else -> TestRows.row(c.toString()).nodes
            }
        },
    )

    private fun next(text: String, first: String = "") = Sequence(true, rule(text), rule(first))
    private fun term(text: String) = Sequence(false, rule(text), MathRow())
    private fun table(a: Sequence, b: Sequence, range: IntRange) = Sequences.table(a, b, range, Memory(), Settings())
    private fun List<Terms>.a() = map { it.a.toString() }
    private fun List<Terms>.b() = map { it.b.toString() }
    private fun values(vararg n: Long) = n.map { Value.of(it).toString() }

    @Test fun fibonacciNeedsBothSequences() {
        val t = table(next("a+b", "1"), next("a"), 1..10)
        assertEquals((1..10).toList(), t.map { it.n })
        assertEquals(values(1, 1, 2, 3, 5, 8, 13, 21, 34, 55), t.a())
        // b runs one behind, from 0 as no first term was given.
        assertEquals(values(0, 1, 1, 2, 3, 5, 8, 13, 21, 34), t.b())
        assertEquals(Value.of(143).toString(), Sequences.sum(t.map { it.a }).toString())
        assertEquals(Value.of(88).toString(), Sequences.sum(t.map { it.b }).toString())
    }

    @Test fun aRuleForEveryTermStartsAnywhere() {
        val t = table(term("n²"), none, 5..8)
        assertEquals(values(25, 36, 49, 64), t.a())
        assertTrue(t.all { it.b == null })
        assertNull(Sequences.sum(t.map { it.b }))
    }

    @Test fun oneSequenceCanAddUpTheOther() {
        // b at n + 1 is what the squares up to n add up to.
        val t = table(term("n²"), next("b+a", "0"), 1..6)
        assertEquals(values(0, 1, 5, 14, 30, 55), t.b())
        // And the other way round: a rule for bₙ may use aₙ of the same line.
        assertEquals(values(3, 5, 9, 17), table(next("2a", "1"), term("2a+1"), 1..4).b())
    }

    @Test fun termsStayExact() {
        // aₙ = 2 + 7/2ⁿ⁻¹, so ten of them add up to 34 − 7/512.
        val t = table(next("a/2+1", "9"), none, 1..10)
        val sum = Sequences.sum(t.map { it.a }) as Value.Num
        assertEquals("17401/512", sum.z.re.toString())
    }

    @Test fun nothingPastTheEndIsWorkedOut() {
        // The term after n = 3 would be 1 ÷ 0.
        val rule = next("1/(3-n)", "7")
        assertEquals(3, table(rule, none, 1..3).size)
        assertThrows(CalcException::class.java) { table(rule, none, 1..4) }
    }

    @Test fun noRuleNoTable() = assertTrue(table(none, none, 1..5).isEmpty())
}
