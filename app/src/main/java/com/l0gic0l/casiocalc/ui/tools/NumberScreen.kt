@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.NumberFacts
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import java.math.BigInteger
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Digits in groups of three, for reading. */
private fun grouped(n: Any): String = n.toString().reversed().chunked(3).joinToString("\u202F").reversed()

/** What working through a large number takes a moment to find out. */
private class Found(val number: Long, val factors: List<Pair<Long, Int>>, val next: Long, val previous: Long?, val remarks: List<String>)

/** Everything there is to say about a whole number. */
@Composable
fun NumberScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "numbers", "number" to "1729")
    ToolScreen("Number facts", onBack, form) {
        val text = form["number"].filterNot { it.isWhitespace() || it == ',' || it == '\u202F' }
        val n = (text.toLongOrNull() ?: NumberFacts.fromRoman(text))?.takeIf { it in 0..NumberFacts.MAX }
        ToolEntries(
            form,
            Entry(
                "number", "Whole number", "e.g. 1729 or MDCCXXIX", keyboard = KeyboardType.Text, capitals = KeyboardCapitalization.Characters,
                error = "A whole number of up to 15 digits, or a Roman numeral".takeIf { text.isNotEmpty() && n == null }, note = "Roman numerals work as well",
            ),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tap = rememberTap()
            fun go(x: Long) {
                tap()
                form["number"] = "${x.coerceIn(0, NumberFacts.MAX)}"
            }
            FilledTonalButton({ go((n ?: 1) - 1) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f)) { Icon(Icons.Default.ChevronLeft, contentDescription = "One less") }
            FilledTonalButton({ go(Random.nextLong(listOf(100L, 10_000L, 1_000_000L).random())) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f)) { Icon(Icons.Default.Casino, contentDescription = "Any number") }
            FilledTonalButton({ go((n ?: -1) + 1) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f)) { Icon(Icons.Default.ChevronRight, contentDescription = "One more") }
        }
        if (n == null) return@ToolScreen
        // Long numbers take long enough to work through to be worth a thread of their own; the rest are there at once.
        val quick = remember(n) { if (n < 10_000_000_000) find(n) else null }
        val slow by produceState<Found?>(null, n) { if (quick == null) value = withContext(Dispatchers.Default) { find(n) } }
        val f = quick ?: slow?.takeIf { it.number == n }
        AnswerCard(grouped(n), NumberFacts.words(n).replaceFirstChar { it.uppercase() })
        if (f == null) Working()
        if (f != null && n >= 2) Primes(f)
        SectionTitle("Written in other ways")
        AnswerLines(
            listOfNotNull(
                NumberFacts.roman(n)?.let { Line("Roman", it) }, Line("Binary", n.toString(2).reversed().chunked(4).joinToString(" ").reversed()),
                Line("Octal", n.toString(8)), Line("Hexadecimal", n.toString(16).uppercase()), Line("Base 36", n.toString(36).uppercase()),
            ),
            code = true,
        )
        if (f != null && f.remarks.isNotEmpty()) {
            SectionTitle("Worth knowing")
            AnswerLines(f.remarks.map { r -> r.split(": ", limit = 2).let { Line(it[0], it.getOrElse(1) { "" }) } })
        }
        if (n >= 1) {
            SectionTitle("Sums with it")
            AnswerLines(
                listOf(
                    Line("Square", grouped(BigInteger.valueOf(n).pow(2))), Line("Cube", grouped(BigInteger.valueOf(n).pow(3))), Line("Square root", Quantity.figures(sqrt(n.toDouble()), 9)),
                    Line("Reciprocal", written(Quantity.figures(1.0 / n, 9))), Line("Sum of its digits", "${n.toString().sumOf { it - '0' }}"),
                ),
            )
        }
        if (n >= 2) Collatz(n)
    }
}

private fun find(n: Long) = Found(n, if (n >= 2) NumberFacts.factorise(n) else emptyList(), NumberFacts.nextPrime(n), NumberFacts.previousPrime(n), NumberFacts.remarks(n))

/** Holds the place of the verdict while a long number is being taken apart. */
@Composable
private fun Working() {
    Row(Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        LoadingIndicator()
        Text("Looking for factors", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Primes(f: Found) {
    val prime = f.factors.size == 1 && f.factors[0].second == 1
    val product = f.factors.joinToString(" × ") { (p, k) -> grouped(p) + if (k > 1) NumberFacts.superscript(k) else "" }
    Verdict(prime, if (prime) "It is prime" else "Not prime", if (prime) "Only 1 and itself divide it" else "It is $product", wrong = false)
    AnswerTiles(listOf("Prime before" to (f.previous?.let(::grouped) ?: "none"), "Prime after" to grouped(f.next)))
    if (!prime) {
        val count = NumberFacts.divisorCount(f.factors)
        AnswerLines(
            listOfNotNull(
                Line("Divisors", grouped(count), "Their sum is ${grouped(NumberFacts.divisorSum(f.factors))}"),
                if (count <= 48) Line("They are", NumberFacts.divisors(f.factors).joinToString(", ") { grouped(it) }) else null,
                Line("Smaller numbers with no common factor", grouped(NumberFacts.totient(f.number, f.factors)), "Euler's φ"),
            ),
        )
    }
}

/** The path a number takes under "halve it if even, else triple it and add one", on a logarithmic scale. */
@Composable
private fun Collatz(n: Long) {
    val path = remember(n) {
        generateSequence(BigInteger.valueOf(n)) { x -> if (x == BigInteger.ONE) null else if (x.testBit(0)) x * BigInteger.valueOf(3) + BigInteger.ONE else x shr 1 }.toList()
    }
    SectionTitle("Halve it if even, else triple it and add one")
    val heights = remember(path) { FloatArray(path.size) { log10(path[it].toDouble()).toFloat() } }
    val steps = path.size - 1
    ToolChart(
        listOf(Curve("", heights, MaterialTheme.colorScheme.primary)), 0.0, steps.toDouble(), -0.12 * heights.max(), heights.max() * 1.12, "The steps down to 1", height = 190.dp,
        caption = "$steps ${if (steps == 1) "step" else "steps"} down to 1, by way of ${grouped(path.max())}. Powers of ten upwards.",
    )
}
