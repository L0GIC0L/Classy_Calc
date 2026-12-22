package com.l0gic0l.casiocalc.math.tools

import java.math.BigDecimal
import java.math.MathContext

/** The codes printed on capacitors and inductors (IEC 60062, EIA-198). */
object ComponentCodes {
    /** What a code says: the [value] in farads or henries, the tolerance in words and the rated voltage. */
    class Reading(val value: Double, val tolerance: String?, val volts: Double?)

    private val tolerances = mapOf(
        'B' to "±0.1 pF", 'C' to "±0.25 pF", 'D' to "±0.5 pF", 'F' to "±1 %", 'G' to "±2 %", 'H' to "±3 %", 'J' to "±5 %",
        'K' to "±10 %", 'M' to "±20 %", 'S' to "−20/+50 %", 'Z' to "−20/+80 %",
    )
    private val inductorTolerances = mapOf(
        'B' to "±0.15 nH", 'C' to "±0.2 nH", 'S' to "±0.3 nH", 'D' to "±0.5 nH", 'F' to "±1 %", 'G' to "±2 %", 'H' to "±3 %", 'J' to "±5 %",
        'K' to "±10 %", 'L' to "±15 %", 'M' to "±20 %", 'N' to "±30 %",
    )
    /** The letter after a voltage code's digit; the digit is the power of ten. */
    private val voltages = mapOf(
        'A' to 1.0, 'B' to 1.25, 'C' to 1.6, 'D' to 2.0, 'E' to 2.5, 'V' to 3.5, 'F' to 3.15, 'G' to 4.0, 'H' to 5.0, 'J' to 6.3, 'K' to 8.0,
    )

    private val capacitor = Regex("(?:([0-3])([A-HJKV])\\s*)?(\\d+|\\d*[RPNU]\\d+|\\d+[PNU])\\s*F?\\s*([BCDFGHJKMSZ])?")
    private val inductor = Regex("(\\d{1,2}N|\\d*[RN]\\d+|\\d+)\\s*([BCDFGHJKLMNS])?")

    private fun scaled(digits: String, exponent: Int): Double = BigDecimal(digits).scaleByPowerOfTen(exponent).toDouble()

    /** Two figures and a number of zeros in units of 10^[unit]; 8 and 9 divide by 100 and 10. */
    private fun threeDigits(code: String, unit: Int): Double? = when (code.length) {
        1, 2 -> scaled(code, unit)
        3, 4 -> scaled(code.dropLast(1), unit + when (val zeros = code.last() - '0') { 8 -> -2; 9 -> -1; 7 -> return null; else -> zeros })
        else -> null
    }

    /** Reads 104, 104K, 2A104J, 4n7, 4R7 and 100n. */
    fun capacitor(code: String): Reading? {
        val t = code.trim().uppercase().replace('Μ', 'U').replace('µ', 'U').replace('.', 'R')
        val (power, letter, body, tolerance) = capacitor.matchEntire(t)?.destructured ?: return null
        val at = body.indexOfFirst { !it.isDigit() }
        val farads = if (at < 0) threeDigits(body, -12) else {
            val unit = when (body[at]) { 'N' -> -9; 'U' -> -6; else -> -12 }
            scaled(body.substring(0, at).ifEmpty { "0" } + "." + body.substring(at + 1).ifEmpty { "0" }, unit)
        }
        val volts = if (letter.isEmpty()) null else voltages.getValue(letter[0]) * listOf(1, 10, 100, 1000)[power.toInt()]
        return farads?.takeIf { it > 0 }?.let { Reading(it, tolerance.firstOrNull()?.let(tolerances::get), volts) }
    }

    /** Reads 101, 4R7K and 47N: microhenries, or nanohenries where there is an N. After three figures an N is the tolerance. */
    fun inductor(code: String): Reading? {
        val (body, tolerance) = inductor.matchEntire(code.trim().uppercase().replace('.', 'R'))?.destructured ?: return null
        val at = body.indexOfFirst { !it.isDigit() }
        val henries = if (at < 0) threeDigits(body, -6)
        else scaled(body.substring(0, at).ifEmpty { "0" } + "." + body.substring(at + 1).ifEmpty { "0" }, if (body[at] == 'N') -9 else -6)
        return henries?.takeIf { it > 0 }?.let { Reading(it, tolerance.firstOrNull()?.let(inductorTolerances::get), null) }
    }

    /** The three-figure code of [value] counted in units of 10^[unit]: 100 nF in pF is 104. Null when it needs more figures. */
    private fun code(value: Double, unit: Int): String? {
        if (!(value > 0) || !value.isFinite()) return null
        val d = BigDecimal(value).round(MathContext(12)).scaleByPowerOfTen(-unit).stripTrailingZeros()
        if (d.precision() > 2) return null
        val exponent = d.precision() - d.scale() - 2
        val digits = d.unscaledValue().toString().padEnd(2, '0')
        return when (exponent) {
            in 0..6 -> "$digits$exponent"
            -1 -> "${digits[0]}R${digits[1]}"
            -2 -> "R$digits"
            else -> null
        }
    }

    fun capacitorCode(farads: Double): String? = code(farads, -12)

    /** Microhenries, or nanohenries for values too small for them. */
    fun inductorCode(henries: Double): String? =
        if (henries >= 0.099e-6) code(henries, -6) else BigDecimal(henries * 1e9).round(MathContext(6)).stripTrailingZeros().let { d ->
            when {
                d.precision() > 2 || d.signum() <= 0 -> null
                d.scale() <= 0 -> "${d.toPlainString()}N"
                d.scale() == 1 && d.precision() == 2 -> "${d.toPlainString()[0]}N${d.toPlainString()[2]}"
                else -> null
            }
        }

    /** What a ceramic's code such as X7R promises: its temperature range and how far the value may move over it. */
    class Dielectric(val low: Int, val high: Int, val change: String)

    private val lows = mapOf('X' to -55, 'Y' to -30, 'Z' to 10)
    private val highs = mapOf('2' to 45, '4' to 65, '5' to 85, '6' to 105, '7' to 125, '8' to 150, '9' to 200)
    private val changes = mapOf(
        'A' to "±1.0 %", 'B' to "±1.5 %", 'C' to "±2.2 %", 'D' to "±3.3 %", 'E' to "±4.7 %", 'F' to "±7.5 %", 'P' to "±10 %", 'R' to "±15 %",
        'S' to "±22 %", 'T' to "+22/−33 %", 'U' to "+22/−56 %", 'V' to "+22/−82 %",
    )

    fun dielectric(code: String): Dielectric? {
        val t = code.trim().uppercase()
        if (t in listOf("C0G", "COG", "NP0", "NPO")) return Dielectric(-55, 125, "±30 ppm/K")
        if (t.length != 3) return null
        return Dielectric(lows[t[0]] ?: return null, highs[t[1]] ?: return null, changes[t[2]] ?: return null)
    }
}
