package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Node
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.num.Value
import java.util.Locale

/**
 * Evaluates short typed text such as "-2π", "1/3" or "2.5E3" for dialogs that take a number.
 * Returns null when the text is not a real number.
 */
fun parseNumberText(text: String, settings: Settings = Settings()): Double? {
    val nodes = ArrayList<Node>()
    var i = 0
    val t = text.trim().replace("pi", "π")
    if (t.isEmpty()) return null
    while (i < t.length) {
        val c = t[i]
        val tok = when {
            c.isDigit() -> Tokens.digit(c - '0')
            c == '.' -> Tokens.POINT
            c == '-' || c == '−' -> Tokens.SUB
            c == '+' -> Tokens.ADD
            c == '*' || c == '×' -> Tokens.MUL
            c == '/' || c == '÷' -> Tokens.DIV
            c == '(' -> Tokens.LPAREN
            c == ')' -> Tokens.RPAREN
            c == 'π' -> Tokens.PI
            (c == 'E' || c == 'e') && i > 0 && (t[i - 1].isDigit() || t[i - 1] == '.') -> Tokens.EXP10
            c == 'e' -> Tokens.E
            c == ' ' -> null
            else -> return null
        }
        if (tok != null) nodes += TokenNode(tok)
        i++
    }
    return runCatching {
        val v = Calculator.evaluate(MathRow(nodes), Memory(), settings).value
        val z = (v as Value.Num).z
        if (!z.isReal) null else z.re.toDouble()
    }.getOrNull()
}

fun formatNumberText(v: Double): String {
    if (v == Math.rint(v) && kotlin.math.abs(v) < 1e12) return v.toLong().toString()
    return "%.10g".format(Locale.US, v).let { s -> if (s.contains('e')) s else s.trimEnd('0').trimEnd('.') }
}
