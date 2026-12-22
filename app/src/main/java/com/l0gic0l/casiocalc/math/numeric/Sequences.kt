package com.l0gic0l.casiocalc.math.numeric

import com.l0gic0l.casiocalc.math.Calculator
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.num.C
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.parse.Expr
import com.l0gic0l.casiocalc.math.parse.Parser

/** One sequence: aₙ = f(n), or [recursive]: aₙ₊₁ = f(n, aₙ, bₙ) from a [first] term on, which is 0 when left empty. */
class Sequence(val recursive: Boolean, val rule: MathRow, val first: MathRow)

/** The terms of both sequences at [n]; null for one that has no rule. */
class Terms(val n: Int, val a: Value?, val b: Value?)

/** The Recursion mode: tables of one or two sequences, which may refer to each other. */
object Sequences {
    /** The terms for each n in [range]; empty when neither sequence has a rule. */
    fun table(a: Sequence, b: Sequence, range: IntRange, memory: Memory, settings: Settings): List<Terms> {
        val ruleA = if (a.rule.isEmpty) null else Parser.parse(a.rule)
        val ruleB = if (b.rule.isEmpty) null else Parser.parse(b.rule)
        if (ruleA == null && ruleB == null) return emptyList()
        val all = listOfNotNull(ruleA, ruleB).fold<Expr, Expr>(Expr.Num(Real.ZERO)) { acc, e -> Expr.Binary("+", acc, e) }
        val ev = Calculator.evaluator(all, memory, settings)
        fun start(s: Sequence): Value? = if (!s.recursive) null else if (s.first.isEmpty) Value.of(0) else ev.eval(Parser.parse(s.first))
        fun term(rule: Expr, n: Int, an: Value?, bn: Value?): Value =
            ev.withLocal("seqN", Value.of(n.toLong())) { ev.withLocal("seqA", an ?: Value.of(0)) { ev.withLocal("seqB", bn ?: Value.of(0)) { ev.eval(rule) } } }
        var nextA = start(a)
        var nextB = start(b)
        return range.map { n ->
            val an = ruleA?.let { if (a.recursive) nextA else term(it, n, null, null) }
            val bn = ruleB?.let { if (b.recursive) nextB else term(it, n, an, null) }
            // On to n + 1, which past the end of the table nobody asked for and might not exist.
            if (n < range.last) {
                if (ruleA != null && a.recursive) nextA = term(ruleA, n, an, bn)
                if (ruleB != null && b.recursive) nextB = term(ruleB, n, an, bn)
            }
            Terms(n, an, bn)
        }
    }

    /** What the terms add up to; null when one of them is not a number. */
    fun sum(terms: List<Value?>): Value? = terms.fold<Value?, Complex?>(Complex.ZERO) { acc, v -> if (acc == null || v !is Value.Num) null else C.add(acc, v.z) }?.let { Value.Num(it) }
}
