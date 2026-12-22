package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import com.l0gic0l.casiocalc.math.tools.FormulaSet

private const val LOWERED_FIRST = "½¼+−"

/** A formula with its subscripts lowered: V_out = V_in·R₂/(R₁ + R₂) is written with real subscripts. */
fun mathText(formula: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < formula.length) {
        val c = formula[i++]
        if (c != '_' || i == formula.length || !(formula[i].isLetterOrDigit() || formula[i] in LOWERED_FIRST)) {
            append(c)
            continue
        }
        val start = i++
        while (i < formula.length && formula[i].isLetterOrDigit()) i++
        withStyle(SpanStyle(fontSize = 0.7.em, baselineShift = BaselineShift(-0.25f))) { append(formula, start, i) }
    }
}

/** How TalkBack should say a formula or symbol: without the underscores. */
fun spokenFormula(formula: String): String = formula.replace('_', ' ')

/** What a set is mainly for: the left side of its first formula. */
internal fun mainSymbol(set: FormulaSet): String {
    val key = set.relations.first().solvers.keys.first()
    return set.variables.first { it.key == key }.symbol
}
