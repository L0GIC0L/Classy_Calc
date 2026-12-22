package com.l0gic0l.casiocalc.math.tools

/** What a chemical formula such as Ca(OH)2 or CuSO4·5H2O weighs, and what it is made of. */
object MolarMass {
    /** [count] atoms of [element]; [mass] is what they add to a mole, in grams. */
    class Part(val element: Element, val count: Double) {
        val mass: Double get() = element.mass * count
    }

    class Result(val parts: List<Part>) {
        val mass: Double = parts.sumOf { it.mass }
        val atoms: Double = parts.sumOf { it.count }
    }

    /** @throws IllegalArgumentException with a message for the screen when [formula] cannot be read. */
    fun of(formula: String): Result {
        val total = LinkedHashMap<Element, Double>()
        for (piece in pieces(formula)) {
            val times = piece.takeWhile { it.isDigit() || it == '.' }
            val reader = Reader(piece.drop(times.length))
            val scale = if (times.isEmpty()) 1.0 else requireNotNull(times.toDoubleOrNull()) { "$times is not a number" }
            for ((element, n) in reader.atoms(null)) total.merge(element, n * scale, Double::plus)
        }
        return Result(total.filterValues { it > 0 }.map { (e, n) -> Part(e, n) }).also { require(it.parts.isNotEmpty()) { "Type a formula, such as H2O" } }
    }

    /** The parts between hydrate dots, with subscripts as plain digits and the charge left off. */
    private fun pieces(formula: String): List<String> {
        val text = formula.filterNot { it.isWhitespace() }.replace(Regex("\\^\\d*[+\\-−]?$"), "")
        require('+' !in text && '-' !in text && '−' !in text) { "Leave the charge out, or write it as ^2-" }
        val out = arrayListOf(StringBuilder())
        for (c in text) when (c) {
            in '₀'..'₉' -> out.last().append('0' + (c - '₀'))
            '·', '•', '*', '⋅', '∙' -> out += StringBuilder()
            // A full stop is the dot of a hydrate, as in CuSO4.5H2O, except inside its count: ·0.5H2O.
            '.' -> if (out.size > 1 && out.last().isNotEmpty() && out.last().all { it.isDigit() }) out.last().append('.') else out += StringBuilder()
            else -> out.last().append(c)
        }
        return out.map { it.toString() }.filter { it.isNotEmpty() }
    }

    private class Reader(private val text: String) {
        private var at = 0

        /** The atoms up to the bracket [closing], or to the end when it is null. */
        fun atoms(closing: Char?): Map<Element, Double> {
            val found = LinkedHashMap<Element, Double>()
            while (at < text.length) {
                val c = text[at]
                when {
                    c == '(' || c == '[' || c == '{' -> {
                        at++
                        val inside = atoms(if (c == '(') ')' else if (c == '[') ']' else '}')
                        val n = count()
                        for ((element, k) in inside) found.merge(element, k * n, Double::plus)
                    }
                    c == closing -> {
                        at++
                        return found
                    }
                    c in 'A'..'Z' -> found.merge(element(), count(), Double::plus)
                    c in 'a'..'z' -> throw IllegalArgumentException("Elements start with a capital, as in NaCl")
                    c.isDigit() -> throw IllegalArgumentException("A number goes after what it counts")
                    else -> throw IllegalArgumentException("“$c” does not belong here")
                }
            }
            require(closing == null) { "A bracket is not closed" }
            return found
        }

        private fun element(): Element {
            val end = if (at + 1 < text.length && text[at + 1] in 'a'..'z') at + 2 else at + 1
            val symbol = text.substring(at, end)
            return requireNotNull(Elements[symbol]) { "No element is called $symbol" }.also { at = end }
        }

        private fun count(): Double {
            val digits = text.drop(at).takeWhile { it.isDigit() }
            at += digits.length
            require(digits.length <= 6) { "$digits is too many" }
            return if (digits.isEmpty()) 1.0 else digits.toDouble()
        }
    }
}
