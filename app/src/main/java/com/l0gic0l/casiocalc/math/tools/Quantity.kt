package com.l0gic0l.casiocalc.math.tools

import com.l0gic0l.casiocalc.math.parseNumberText
import java.math.BigDecimal
import java.math.MathContext

/** Parsing and display of engineering quantities such as "4k7", "2.2µ" or "12 V". */
object Quantity {
    /** A parsed number; [prefixed] is true when an SI prefix letter was applied. */
    data class Typed(val value: Double, val prefixed: Boolean)

    private val prefixExponent = mapOf(
        'p' to -12, 'n' to -9, 'u' to -6, 'µ' to -6, 'm' to -3, 'k' to 3, 'M' to 6, 'G' to 9, 'T' to 12,
    )
    private val plainNumber = Regex("[+-]?(\\d+\\.?\\d*|\\.\\d+)")
    private val resistorStyle = Regex("(\\d+)([pnuµmkMGT])(\\d+)")

    /**
     * Reads [text] as a number or short expression with an optional SI prefix ("4.7k", "4k7",
     * "100n") and an optional trailing [baseSymbol] ("4.7 kΩ"). A comma counts as a decimal point.
     * Returns null when the text is not a real number.
     */
    fun parse(text: String, baseSymbol: String = ""): Typed? {
        var t = text.trim().replace(',', '.')
        if (baseSymbol.isNotEmpty() && t.length > baseSymbol.length && t.endsWith(baseSymbol)) {
            t = t.dropLast(baseSymbol.length).trimEnd()
        }
        if (t.isEmpty()) return null
        resistorStyle.matchEntire(t)?.let { m ->
            return scaled("${m.groupValues[1]}.${m.groupValues[3]}", prefixExponent.getValue(m.groupValues[2][0]))
        }
        val exp = prefixExponent[t.last()]
        if (exp != null && t.length > 1) return scaled(t.dropLast(1).trimEnd(), exp)
        return parseNumberText(t)?.takeIf { it.isFinite() }?.let { Typed(it, false) }
    }

    /** Applies 10^[exp]; plain mantissas go through a decimal exponent so 4.7k is exactly 4700. */
    private fun scaled(mantissa: String, exp: Int): Typed? {
        val v = if (plainNumber.matches(mantissa)) parseNumberText("${mantissa}E$exp")
        else parseNumberText(mantissa)?.let { it * Math.pow(10.0, exp.toDouble()) }
        return v?.takeIf { it.isFinite() }?.let { Typed(it, true) }
    }

    private val prefixSymbols = mapOf(
        -12 to "p", -9 to "n", -6 to "µ", -3 to "m", 0 to "", 3 to "k", 6 to "M", 9 to "G", 12 to "T",
    )
    /**
     * Formats an SI value for [dimension] to [digits] significant figures, choosing an SI prefix that
     * leaves the mantissa in [1, 1000) where the dimension takes prefixes ("4.7 kΩ").
     */
    fun format(si: Double, dimension: Dimension, digits: Int = 6): String {
        val symbol = Units.base(dimension).symbol
        val unit = if (symbol.isEmpty()) "" else " $symbol"
        if (si.isNaN()) return "NaN"
        if (si.isInfinite()) return (if (si < 0) "−∞" else "∞") + unit
        if (si == 0.0) return "0$unit"
        // The largest unit it reaches, counting a value that rounds up to the next one as there already.
        val reached = Math.abs(si) * (1 + 0.5 * Math.pow(10.0, 1.0 - digits))
        dimension.steps.lastOrNull { (from, _) -> reached >= from }?.let { (_, step) ->
            return figures(checkNotNull(Units.find(dimension, step)).fromSi(si), digits) + " $step"
        }
        val exact = BigDecimal(Math.abs(si))
        var exp = 0
        if (dimension.prefixed) {
            exp = (Math.floor(Math.log10(Math.abs(si)) / 3).toInt() * 3).coerceIn(-12, 12)
            // Rounding can carry 999.9996 up to 1000, which belongs in the next prefix.
            if (exp < 12 && exact.scaleByPowerOfTen(-exp).round(MathContext(digits)) >= BigDecimal(1000)) exp += 3
        }
        val body = exact.scaleByPowerOfTen(-exp).round(MathContext(digits)).stripTrailingZeros().toPlainString()
        val label = if (symbol.isEmpty()) "" else " ${prefixSymbols.getValue(exp)}$symbol"
        // Without a prefix to help, the extremes are far easier to read as powers of ten.
        if (!dimension.prefixed && Math.abs(si) !in 1e-4..1e9) return figures(si, digits) + unit
        return (if (si < 0) "−" else "") + body + label
    }

    /** [digits] significant figures, plain where that is readable and in E notation for the extremes. */
    fun figures(x: Double, digits: Int = 6): String {
        if (x == 0.0) return "0"
        if (!x.isFinite()) return if (x.isNaN()) "NaN" else if (x < 0) "−∞" else "∞"
        val d = BigDecimal(x).round(MathContext(digits)).stripTrailingZeros()
        val exponent = d.precision() - d.scale() - 1
        val text = if (Math.abs(x) in 1e-4..1e9) d.toPlainString()
        else d.scaleByPowerOfTen(-exponent).stripTrailingZeros().toPlainString() + "E$exponent"
        return text.replace('-', '−')
    }
}
