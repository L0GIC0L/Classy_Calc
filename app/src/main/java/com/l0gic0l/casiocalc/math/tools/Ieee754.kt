package com.l0gic0l.casiocalc.math.tools

import java.math.BigDecimal
import java.math.BigInteger

/** The interchange formats this tool can inspect. Patterns are held in the low [totalBits] bits of a Long. */
enum class FloatFormat(val label: String, val exponentBits: Int, val fractionBits: Int) {
    HALF("binary16", 5, 10),
    BFLOAT16("bfloat16", 8, 7),
    SINGLE("binary32", 8, 23),
    DOUBLE("binary64", 11, 52);

    val totalBits get() = 1 + exponentBits + fractionBits
    val bias get() = (1 shl (exponentBits - 1)) - 1
}

enum class FloatClass { ZERO, SUBNORMAL, NORMAL, INFINITE, QUIET_NAN, SIGNALING_NAN }

/**
 * A bit pattern taken apart. [exact] is the value the pattern stores (null for infinities and NaNs),
 * [exponent] the unbiased exponent and [ulp] the gap to the next pattern of the same sign.
 */
data class Decoded(
    val sign: Int,
    val biasedExponent: Int,
    val fraction: Long,
    val cls: FloatClass,
    val exact: BigDecimal?,
    val exponent: Int?,
    val ulp: BigDecimal?,
)

object Ieee754 {
    /** Beyond these decimal magnitudes every format overflows or underflows, so big exponents never build huge integers. */
    private const val OVERFLOW_DIGITS = 400
    private const val UNDERFLOW_DIGITS = -400

    private fun signBit(f: FloatFormat) = 1L shl (f.totalBits - 1)
    private fun fractionMask(f: FloatFormat) = (1L shl f.fractionBits) - 1
    private fun exponentMax(f: FloatFormat) = (1 shl f.exponentBits) - 1
    private fun allBits(f: FloatFormat) = if (f.totalBits == 64) -1L else (1L shl f.totalBits) - 1
    private fun infinityBits(f: FloatFormat) = exponentMax(f).toLong() shl f.fractionBits

    /** 2^k as an exact decimal (2^-k is 5^k / 10^k). */
    private fun pow2(k: Int): BigDecimal =
        if (k >= 0) BigDecimal(BigInteger.ONE.shiftLeft(k)) else BigDecimal(BigInteger.valueOf(5).pow(-k)).scaleByPowerOfTen(k)

    /**
     * Parses a decimal, "inf", "-inf" or "nan" and rounds it to the nearest pattern (ties to even) from its exact
     * value. Null when the text is not a number.
     */
    fun encode(text: String, format: FloatFormat): Long? {
        var t = text.trim().lowercase()
        if (t.isEmpty()) return null
        val negative = t.startsWith("-")
        if (t[0] == '-' || t[0] == '+') t = t.substring(1)
        val sign = if (negative) signBit(format) else 0L
        when (t) {
            "inf", "infinity", "∞" -> return sign or infinityBits(format)
            "nan" -> return sign or infinityBits(format) or (1L shl (format.fractionBits - 1))
        }
        if (t.isEmpty() || !(t[0].isDigit() || t[0] == '.')) return null
        val value = try { BigDecimal(t) } catch (_: NumberFormatException) { return null } catch (_: ArithmeticException) { return null }
        if (value.signum() == 0) return sign
        val magnitude = value.precision().toLong() - value.scale() // decimal digits before the point; Long so 1e2147483647 cannot wrap
        if (magnitude > OVERFLOW_DIGITS) return sign or infinityBits(format)
        if (magnitude < UNDERFLOW_DIGITS) return sign
        return sign or roundMagnitude(value, format)
    }

    /** Rounds a positive exact value; returns the pattern without the sign bit. */
    private fun roundMagnitude(value: BigDecimal, f: FloatFormat): Long {
        val unscaled = value.unscaledValue()
        val scale = value.scale()
        val n = if (scale >= 0) unscaled else unscaled.multiply(BigInteger.TEN.pow(-scale))
        val d = if (scale >= 0) BigInteger.TEN.pow(scale) else BigInteger.ONE

        // e with 2^e <= n/d < 2^(e+1)
        var e = n.bitLength() - d.bitLength()
        val below = if (e >= 0) n < d.shiftLeft(e) else n.shiftLeft(-e) < d
        if (below) e--

        val subnormal = e < 1 - f.bias
        val shift = if (subnormal) f.fractionBits - (1 - f.bias) else f.fractionBits - e
        val num = if (shift >= 0) n.shiftLeft(shift) else n
        val den = if (shift >= 0) d else d.shiftLeft(-shift)
        val qr = num.divideAndRemainder(den)
        var q = qr[0]
        val twice = qr[1].shiftLeft(1).compareTo(den)
        if (twice > 0 || (twice == 0 && q.testBit(0))) q += BigInteger.ONE

        if (subnormal) return q.toLong() // a carry to 2^fractionBits is exactly the smallest normal pattern
        val hidden = BigInteger.ONE.shiftLeft(f.fractionBits)
        if (q == hidden.shiftLeft(1)) { q = hidden; e++ }
        if (e > f.bias) return infinityBits(f)
        return ((e + f.bias).toLong() shl f.fractionBits) or (q - hidden).toLong()
    }

    /** Hex digits, with or without "0x", of at most totalBits/4 digits; null otherwise. */
    fun fromHex(text: String, format: FloatFormat): Long? {
        var t = text.trim()
        if (t.startsWith("0x") || t.startsWith("0X")) t = t.substring(2)
        if (t.isEmpty() || t.length > format.totalBits / 4) return null
        if (!t.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return java.lang.Long.parseUnsignedLong(t, 16)
    }

    fun decode(bits: Long, format: FloatFormat): Decoded {
        val b = bits and allBits(format)
        val sign = ((b ushr (format.totalBits - 1)) and 1L).toInt()
        val biased = ((b ushr format.fractionBits) and exponentMax(format).toLong()).toInt()
        val fraction = b and fractionMask(format)
        val f = format.fractionBits
        if (biased == exponentMax(format)) {
            val cls = when {
                fraction == 0L -> FloatClass.INFINITE
                fraction and (1L shl (f - 1)) != 0L -> FloatClass.QUIET_NAN
                else -> FloatClass.SIGNALING_NAN
            }
            return Decoded(sign, biased, fraction, cls, null, null, null)
        }
        val exponent = if (biased == 0) 1 - format.bias else biased - format.bias
        val mantissa = if (biased == 0) fraction else fraction or (1L shl f)
        val ulp = pow2(exponent - f)
        val magnitude = if (mantissa == 0L) BigDecimal.ZERO
        else BigDecimal(BigInteger.valueOf(mantissa)).multiply(ulp).stripTrailingZeros()
        val cls = when {
            biased == 0 && fraction == 0L -> FloatClass.ZERO
            biased == 0 -> FloatClass.SUBNORMAL
            else -> FloatClass.NORMAL
        }
        return Decoded(sign, biased, fraction, cls, if (sign == 1) magnitude.negate() else magnitude, exponent, ulp)
    }

    private fun isNaN(bits: Long, f: FloatFormat) = (bits and allBits(f) and signBit(f).inv()) > infinityBits(f)

    /** The next pattern towards +∞. NaNs and +∞ are returned unchanged; -0 and +0 both step to the smallest subnormal. */
    fun nextUp(bits: Long, format: FloatFormat): Long {
        val b = bits and allBits(format)
        if (isNaN(b, format)) return b
        val magnitude = b and signBit(format).inv()
        return if (b and signBit(format) == 0L) {
            if (magnitude == infinityBits(format)) b else b + 1
        } else {
            if (magnitude == 0L) 1L else b - 1
        }
    }

    /** The next pattern towards -∞. NaNs and -∞ are returned unchanged. */
    fun nextDown(bits: Long, format: FloatFormat): Long {
        val b = bits and allBits(format)
        if (isNaN(b, format)) return b
        val magnitude = b and signBit(format).inv()
        return if (b and signBit(format) == 0L) {
            if (magnitude == 0L) signBit(format) or 1L else b - 1
        } else {
            if (magnitude == infinityBits(format)) b else b + 1
        }
    }

    fun hex(bits: Long, format: FloatFormat): String =
        java.lang.Long.toHexString(bits and allBits(format)).uppercase().padStart(format.totalBits / 4, '0')
}
