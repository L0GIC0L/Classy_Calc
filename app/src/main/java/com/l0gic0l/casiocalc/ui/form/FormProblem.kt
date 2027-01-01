package com.l0gic0l.casiocalc.ui.form

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.R
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.theme.corner

/** What [parts] say, for TalkBack. */
fun spokenParts(parts: List<Any>, formatter: Formatter): String = parts.joinToString("") { p ->
    when (p) {
        is Value -> RowText.linear(formatter.format(p))
        is MathRow -> RowText.linear(p)
        else -> p.toString()
    }
}

/** Text and maths run together on one line, such as x² − x − 2 > 0. Parts are Strings, Values or MathRows. */
@Composable
fun MathParts(parts: List<Any>, formatter: Formatter, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()).clearAndSetSemantics { contentDescription = spokenParts(parts, formatter) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (p in parts) {
            when (p) {
                is Value -> {
                    val row = remember(p, formatter) { formatter.format(p) }
                    // A plain number is set like the text around it, without the margins maths has.
                    if (row.nodes.all { it is TokenNode }) Text(RowText.linear(row), fontSize = fontSize) else MathView(row, fontSize = fontSize)
                }
                is MathRow -> MathView(p, fontSize = fontSize)
                else -> Text(p.toString(), fontSize = fontSize)
            }
        }
    }
}

/** The problem being worked on, large, as the Integral screen shows it: a form's header. */
@Composable
fun FormProblem(label: String, parts: List<Any>, formatter: Formatter, caption: String? = null, fontSize: TextUnit = 30.sp) {
    Surface(shape = corner(32.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            MathParts(parts, formatter, fontSize, Modifier.heightIn(min = 72.dp))
            caption?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

private val powers = listOf("", "x", "x²", "x³", "x⁴", "x⁵", "x⁶")

/** What the coefficient of x to the [power] is called under its name. */
internal fun coefficientOf(power: Int): String = if (power == 0) "constant term" else "coefficient of ${powers[power]}"

/** aₙxⁿ + … + a₀ written out with the actual coefficients, such as x² − x − 2. */
internal fun polynomialParts(coefficients: List<Real>): List<Any> = sumParts(coefficients.mapIndexed { i, c -> c to powers[coefficients.size - 1 - i] })

/** A sum of numbers times names, such as 4x² − 8x + 9, without those that are zero. A name may be empty. */
internal fun sumParts(terms: List<Pair<Real, String>>): List<Any> {
    val parts = ArrayList<Any>()
    for ((c, name) in terms) {
        if (c.isZero) continue
        val negative = c.signum() < 0
        val size = if (negative) R.neg(c) else c
        if (parts.isEmpty()) {
            if (negative) parts += "−"
        } else {
            parts += if (negative) " − " else " + "
        }
        if (name.isEmpty() || size != Real.ONE) parts += Value.of(size)
        if (name.isNotEmpty()) parts += name
    }
    if (parts.isEmpty()) parts += "0"
    return parts
}
