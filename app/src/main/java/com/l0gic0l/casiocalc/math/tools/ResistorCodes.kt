package com.l0gic0l.casiocalc.math.tools

import java.math.BigDecimal
import java.math.MathContext

/**
 * Resistor colour code, IEC 60062:2016 (values as tabulated on Wikipedia, "Electronic color code").
 * [digit] is the significant-figure value, [multiplier] the band's power of ten, [tolerance] is in
 * per cent and [tempco] in ppm/K; null means the colour is not valid in that role.
 */
enum class BandColour(
    val label: String, val argb: Long, val digit: Int?, val multiplier: Double?, val tolerance: Double?, val tempco: Int?,
) {
    BLACK("Black", 0xFF000000, 0, 1.0, null, 250),
    BROWN("Brown", 0xFF795548, 1, 10.0, 1.0, 100),
    RED("Red", 0xFFE53935, 2, 100.0, 2.0, 50),
    ORANGE("Orange", 0xFFFB8C00, 3, 1e3, 0.05, 15),
    YELLOW("Yellow", 0xFFFDD835, 4, 1e4, 0.02, 25),
    GREEN("Green", 0xFF43A047, 5, 1e5, 0.5, 20),
    BLUE("Blue", 0xFF1E88E5, 6, 1e6, 0.25, 10),
    VIOLET("Violet", 0xFF8E24AA, 7, 1e7, 0.1, 5),
    GREY("Grey", 0xFF9E9E9E, 8, 1e8, 0.01, 1),
    WHITE("White", 0xFFFAFAFA, 9, 1e9, null, null),
    GOLD("Gold", 0xFFC9A227, null, 0.1, 5.0, null),
    SILVER("Silver", 0xFFC0C0C0, null, 0.01, 10.0, null),
    PINK("Pink", 0xFFF48FB1, null, 0.001, null, null),
    NONE("None", 0x00000000, null, null, 20.0, null),
}

data class BandReading(val ohms: Double, val tolerance: Double, val tempco: Int?)

object ResistorCodes {
    private val digitColours = BandColour.entries.filter { it.digit != null }.sortedBy { it.digit }
    private val multiplierByExponent: Map<Int, BandColour> = BandColour.entries.mapNotNull { c ->
        c.multiplier?.let { Math.round(Math.log10(it)).toInt() to c }
    }.toMap()

    private fun times(digits: Int, multiplier: Double): Double =
        BigDecimal(digits).multiply(BigDecimal.valueOf(multiplier)).toDouble()

    /** Reads 3 (two digits, multiplier, +-20 %), 4, 5 or 6 (adds a temperature coefficient) bands; null for a colour not valid there. */
    fun read(bands: List<BandColour>): BandReading? {
        val digitCount = if (bands.size >= 5) 3 else if (bands.size in 3..4) 2 else return null
        if (bands.size > 6) return null
        var digits = 0
        for (i in 0 until digitCount) digits = digits * 10 + (bands[i].digit ?: return null)
        val multiplier = bands[digitCount].multiplier ?: return null
        val tolerance = if (bands.size == 3) 20.0 else (bands[digitCount + 1].tolerance ?: return null)
        val tempco = if (bands.size == 6) (bands[5].tempco ?: return null) else null
        return BandReading(times(digits, multiplier), tolerance, tempco)
    }

    /** [ohms] as mantissa digits and exponent, with trailing zeros stripped: ohms = mantissa x 10^exponent. */
    private fun split(ohms: Double): Pair<Long, Int>? {
        if (!ohms.isFinite() || ohms <= 0.0) return null
        val d = BigDecimal.valueOf(ohms).stripTrailingZeros()
        val unscaled = d.unscaledValue()
        if (unscaled.bitLength() > 60) return null
        return unscaled.toLong() to -d.scale()
    }

    /** [mantissa] x 10^[exponent] padded to exactly [digits] significant digits, or null if it needs more. */
    private fun padded(mantissa: Long, exponent: Int, digits: Int): Pair<Int, Int>? {
        val n = mantissa.toString().length
        if (n > digits) return null
        var m = mantissa
        repeat(digits - n) { m *= 10 }
        return m.toInt() to exponent - (digits - n)
    }

    /**
     * The bands that show [ohms] exactly: 2 significant digits for 3 and 4 bands, 3 for 5 and 6.
     * [tolerance] is the tolerance band (ignored for 3 bands) and [tempco] the sixth band. Null when
     * the value needs more digits, is out of range, or the colours are invalid in their role.
     */
    fun bandsFor(ohms: Double, bandCount: Int, tolerance: BandColour, tempco: BandColour = BandColour.BROWN): List<BandColour>? {
        if (bandCount !in 3..6) return null
        val digits = if (bandCount >= 5) 3 else 2
        val (mantissa, exponent) = split(ohms) ?: return null
        val (m, e) = padded(mantissa, exponent, digits) ?: return null
        val multiplier = multiplierByExponent[e] ?: return null
        val out = mutableListOf<BandColour>()
        m.toString().forEach { out += digitColours[it - '0'] }
        out += multiplier
        if (bandCount >= 4) {
            if (tolerance.tolerance == null) return null
            out += tolerance
        }
        if (bandCount == 6) {
            if (tempco.tempco == null) return null
            out += tempco
        }
        return out
    }

    private val eia96Multiplier = mapOf(
        'Z' to 0.001, 'Y' to 0.01, 'R' to 0.01, 'X' to 0.1, 'S' to 0.1, 'A' to 1.0,
        'B' to 10.0, 'H' to 10.0, 'C' to 100.0, 'D' to 1e3, 'E' to 1e4, 'F' to 1e5,
    )
    private val eia96Encode = listOf('Z' to 0.001, 'Y' to 0.01, 'X' to 0.1, 'A' to 1.0, 'B' to 10.0, 'C' to 100.0, 'D' to 1e3, 'E' to 1e4, 'F' to 1e5)
    private val e96 by lazy { ESeries.mantissas(96) }

    /** Decodes "472", "4702", "4R7", "R10", "0" and EIA-96 codes such as "01C"; null for anything else. */
    fun smdDecode(code: String): Double? {
        val c = code.trim().uppercase()
        if (c.isEmpty()) return null
        if (c.all { it == '0' } && c.length <= 4) return 0.0
        // EIA-96: two digits 01..96 and a multiplier letter.
        // A trailing R always reads as R notation (47R is 47 ohms), so the rare EIA-96 multiplier letter R is not matched here.
        if (c.length == 3 && c[0].isDigit() && c[1].isDigit() && c[2] in eia96Multiplier && c[2] != 'R') {
            val multiplier = eia96Multiplier[c[2]] ?: return null
            val index = c.substring(0, 2).toInt()
            if (index !in 1..96) return null
            return times(Math.round(e96[index - 1] * 100).toInt(), multiplier)
        }
        if (c.length !in 3..4 && !(c.length == 2 && c.contains('R'))) return null
        val r = c.indexOf('R')
        if (r >= 0) {
            if (c.count { it == 'R' } != 1) return null
            val whole = c.substring(0, r)
            val frac = c.substring(r + 1)
            if (!(whole + frac).all { it.isDigit() } || (whole + frac).isEmpty()) return null
            return BigDecimal("${whole.ifEmpty { "0" }}.${frac.ifEmpty { "0" }}").toDouble()
        }
        if (!c.all { it.isDigit() }) return null
        val mantissa = c.dropLast(1).toInt()
        return times(mantissa, Math.pow(10.0, c.last().digitToInt().toDouble()))
    }

    /** Every code that marks [ohms]: 3-digit, 4-digit, R notation, then EIA-96 when the value is in E96. */
    fun smdEncode(ohms: Double): List<String> {
        if (ohms == 0.0) return listOf("0")
        val (mantissa, exponent) = split(ohms) ?: return emptyList()
        val out = mutableListOf<String>()
        for (digits in 2..3) {
            val (m, e) = padded(mantissa, exponent, digits) ?: continue
            if (e in 0..9) out += "$m$e"
        }
        rNotation(ohms)?.let { out += it }
        eia96(mantissa, exponent)?.let { out += it }
        return out.distinct()
    }

    private fun rNotation(ohms: Double): String? {
        if (ohms >= 100.0) return null
        val hundredths = BigDecimal.valueOf(ohms).movePointRight(2)
        if (hundredths.stripTrailingZeros().scale() > 0) return null
        val cents = hundredths.toBigInteger().toInt()
        return when {
            ohms < 1.0 -> "R" + cents.toString().padStart(2, '0')
            ohms < 10.0 -> "${cents / 100}R" + (cents % 100).toString().padStart(2, '0').trimEnd('0').ifEmpty { "0" }
            else -> "${cents / 100}R" + (cents % 100).toString().padStart(2, '0').trimEnd('0')
        }
    }

    private fun eia96(mantissa: Long, exponent: Int): String? {
        val (m, e) = padded(mantissa, exponent, 3) ?: return null
        val index = e96.indexOfFirst { Math.round(it * 100).toInt() == m }
        if (index < 0) return null
        val letter = eia96Encode.firstOrNull { Math.round(Math.log10(it.second)).toInt() == e } ?: return null
        return String.format(java.util.Locale.ROOT, "%02d%c", index + 1, letter.first)
    }

    /** The closest standard values of E[series] below and above [value] (both equal when it is one). */
    fun nearest(value: Double, series: Int): Pair<Double, Double> {
        if (!value.isFinite() || value <= 0.0) return value to value
        val mantissas = ESeries.mantissas(series)
        val decade = Math.floor(Math.log10(value)).toInt()
        val candidates = (decade - 1..decade + 1).flatMap { d ->
            mantissas.map { BigDecimal.valueOf(it).scaleByPowerOfTen(d).toDouble() }
        }
        val near = candidates.firstOrNull { Math.abs(it - value) <= value * 1e-9 }
        if (near != null) return near to near
        return candidates.filter { it < value }.max() to candidates.filter { it > value }.min()
    }
}

/** Preferred-number series of IEC 60063: E3 to E24 are listed, E48, E96 and E192 are rounded powers of ten. */
object ESeries {
    private val e24 = listOf(
        1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0, 2.2, 2.4, 2.7, 3.0,
        3.3, 3.6, 3.9, 4.3, 4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1,
    )
    private val cache = HashMap<Int, List<Double>>()

    fun mantissas(series: Int): List<Double> = cache.getOrPut(series) {
        when (series) {
            3, 6, 12 -> e24.filterIndexed { i, _ -> i % (24 / series) == 0 }
            24 -> e24
            48, 96, 192 -> List(series) { i ->
                // IEC 60063 prints 9.20 where the rounded power of ten would give 9.19.
                if (series == 192 && i == 185) 9.20
                else BigDecimal(Math.pow(10.0, i / series.toDouble())).round(MathContext(3)).toDouble()
            }
            else -> throw IllegalArgumentException("No E$series series")
        }
    }
}
