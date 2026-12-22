package com.l0gic0l.casiocalc.math.tools

/**
 * The truth table of a logic expression. [variables] are in alphabetical order, the first one being
 * the most significant bit of a row's number, and [outputs] holds the result of every row.
 */
class LogicTable private constructor(val variables: List<Char>, val outputs: BooleanArray) {
    val rows: Int get() = outputs.size
    val minterms: List<Int> get() = outputs.indices.filter { outputs[it] }
    val maxterms: List<Int> get() = outputs.indices.filter { !outputs[it] }

    /** Whether [variable] is 1 in [row]. */
    fun input(row: Int, variable: Int): Boolean = (row shr (variables.size - 1 - variable)) and 1 == 1

    /** The shortest sum of products, by Quine and McCluskey's method. */
    val sumOfProducts: String by lazy {
        if (minterms.isEmpty()) "0" else cover(minterms).let { terms -> if (terms.any { it.mask == rows - 1 }) "1" else terms.joinToString(" + ") { product(it) } }
    }

    /** The shortest product of sums: the zeros covered the same way, then turned round by De Morgan. */
    val productOfSums: String by lazy {
        if (maxterms.isEmpty()) "1" else cover(maxterms).let { terms -> if (terms.any { it.mask == rows - 1 }) "0" else terms.joinToString("") { sum(it) } }
    }

    /** Rows that agree with [bits] everywhere but in the positions of [mask]. */
    private data class Implicant(val bits: Int, val mask: Int) {
        fun covers(row: Int) = row and mask.inv() == bits
    }

    private fun literals(t: Implicant) = variables.indices.filter { t.mask shr (variables.size - 1 - it) and 1 == 0 }
    private fun one(t: Implicant, v: Int) = t.bits shr (variables.size - 1 - v) and 1 == 1
    private fun product(t: Implicant) = literals(t).joinToString("·") { "${variables[it]}${if (one(t, it)) "" else "′"}" }
    private fun sum(t: Implicant): String = literals(t).let { l ->
        l.joinToString(" + ", "(", ")") { "${variables[it]}${if (one(t, it)) "′" else ""}" }
    }

    /** The fewest prime implicants that cover all of [rows], with the fewest literals among those. */
    private fun cover(rows: List<Int>): List<Implicant> {
        var level = rows.map { Implicant(it, 0) }.toSet()
        val primes = LinkedHashSet<Implicant>()
        while (level.isNotEmpty()) {
            val next = LinkedHashSet<Implicant>()
            for (t in level) {
                var merged = false
                for (i in variables.indices) {
                    val bit = 1 shl i
                    if (t.mask and bit != 0) continue
                    if (Implicant(t.bits xor bit, t.mask) in level) {
                        next += Implicant(t.bits and bit.inv(), t.mask or bit)
                        merged = true
                    }
                }
                if (!merged) primes += t
            }
            level = next
        }
        // Few literals first, so the first cover of the smallest size found is also the plainest.
        val sorted = primes.sortedBy { literals(it).size }
        var best = greedy(sorted, rows)
        fun cost(l: List<Implicant>) = l.sumOf { literals(it).size }
        var budget = 200_000
        fun search(chosen: List<Implicant>, left: List<Int>) {
            if (left.isEmpty()) {
                if (chosen.size < best.size || chosen.size == best.size && cost(chosen) < cost(best)) best = chosen
                return
            }
            if (chosen.size + 1 > best.size || budget-- <= 0) return
            // The row with the fewest implicants to choose from: an essential one leaves no choice at all.
            val row = left.minBy { r -> sorted.count { it.covers(r) } }
            for (t in sorted) if (t.covers(row)) search(chosen + t, left.filterNot(t::covers))
        }
        search(emptyList(), rows)
        return best.sortedWith(compareBy({ literals(it).firstOrNull() ?: 0 }, { it.mask }, { -it.bits }))
    }

    private fun greedy(primes: List<Implicant>, rows: List<Int>): List<Implicant> {
        val out = ArrayList<Implicant>()
        var left = rows
        while (left.isNotEmpty()) {
            val t = primes.maxBy { p -> left.count(p::covers) }
            out += t
            left = left.filterNot(t::covers)
        }
        return out
    }

    companion object {
        const val MAX_VARIABLES = 6

        /**
         * Reads an expression such as A·B′ + C, !(A & B) | C or A XOR B. Letters side by side are ANDed.
         * NOT binds tightest, then AND and NAND, XOR and XNOR, and OR and NOR.
         * @throws IllegalArgumentException with a message for the screen.
         */
        fun of(expression: String): LogicTable {
            val tokens = tokens(expression)
            require(tokens.isNotEmpty()) { "Type an expression, such as A·B + C" }
            val names = tokens.filter { it.length == 1 && it[0] in 'A'..'Z' }.map { it[0] }.distinct().sorted()
            require(names.size <= MAX_VARIABLES) { "At most $MAX_VARIABLES different letters" }
            val parser = LogicParser(tokens)
            val root = parser.whole()
            return LogicTable(names, BooleanArray(1 shl names.size) { row -> root { c -> (row shr (names.size - 1 - names.indexOf(c))) and 1 == 1 } })
        }

        private val words = mapOf("AND" to "&", "OR" to "|", "NOT" to "!", "XOR" to "^", "NAND" to "!&", "NOR" to "!|", "XNOR" to "!^")

        private fun tokens(text: String): List<String> {
            val out = ArrayList<String>()
            var i = 0
            while (i < text.length) {
                val c = text[i]
                when {
                    c.isWhitespace() -> i++
                    c in 'a'..'z' || c in 'A'..'Z' -> {
                        val run = text.drop(i).takeWhile { it in 'a'..'z' || it in 'A'..'Z' }.uppercase()
                        val word = words[run]
                        if (word != null) out += word else run.forEach { out += it.toString() }
                        i += run.length
                    }
                    else -> {
                        out += when (c) {
                            '·', '*', '&', '∧', '×', '.' -> "&"
                            '+', '|', '∨' -> "|"
                            '^', '⊕' -> "^"
                            '!', '¬', '~', '/' -> "!"
                            '\'', '′', '’' -> "'"
                            '(', ')', '0', '1' -> c.toString()
                            else -> throw IllegalArgumentException("“$c” does not belong here")
                        }
                        i++
                        // && and || are one operator each.
                        if ((c == '&' || c == '|') && i < text.length && text[i] == c) i++
                    }
                }
            }
            return out
        }
    }
}

private typealias Logic = ((Char) -> Boolean) -> Boolean

private class LogicParser(private val tokens: List<String>) {
    private var at = 0
    private fun peek() = tokens.getOrNull(at)

    fun whole(): Logic = or().also { require(at == tokens.size) { if (peek() == ")") "A bracket closes that was never opened" else "Something is missing before “${shown(peek()!!)}”" } }

    private fun or(): Logic = chain(::xor, "|", "!|") { a, b -> a || b }
    private fun xor(): Logic = chain(::and, "^", "!^") { a, b -> a != b }

    /** Operands joined by [plain], or by [negated], whose result is turned round. */
    private fun chain(operand: () -> Logic, plain: String, negated: String, join: (Boolean, Boolean) -> Boolean): Logic {
        var left = operand()
        while (peek() == plain || peek() == negated) {
            val not = tokens[at++] == negated
            val a = left
            val b = operand()
            left = { v -> join(a(v), b(v)) != not }
        }
        return left
    }

    private fun and(): Logic {
        var left = not()
        while (true) {
            val t = peek() ?: return left
            val negated = t == "!&"
            // Two operands side by side are ANDed as well.
            if (negated || t == "&") at++ else if (!(t[0] in 'A'..'Z' || t in listOf("(", "!", "0", "1"))) return left
            val a = left
            val b = not()
            left = { v -> (a(v) && b(v)) != negated }
        }
    }

    private fun not(): Logic {
        var inner: Logic = when (val t = peek()) {
            "!" -> { at++; val x = not(); { v -> !x(v) } }
            "(" -> {
                at++
                val x = or()
                require(peek() == ")") { "A bracket is not closed" }
                at++
                x
            }
            "0", "1" -> { at++; { t == "1" } }
            null -> throw IllegalArgumentException("Something is missing at the end")
            else -> {
                require(t[0] in 'A'..'Z') { "Something is missing before “${shown(t)}”" }
                at++
                { v -> v(t[0]) }
            }
        }
        while (peek() == "'") { at++; val x = inner; inner = { v -> !x(v) } }
        return inner
    }

    private fun shown(token: String) = mapOf("&" to "·", "|" to "+", "!&" to "NAND", "!|" to "NOR", "!^" to "XNOR", "^" to "⊕", "'" to "′")[token] ?: token
}
