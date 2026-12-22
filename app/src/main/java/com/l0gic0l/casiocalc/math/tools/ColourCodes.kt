package com.l0gic0l.casiocalc.math.tools

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/** A screen colour with 8 bits each of red, green and blue, in the notations people use for it. */
data class Rgb(val r: Int, val g: Int, val b: Int) {
    val hex: String get() = "#%02X%02X%02X".format(r, g, b)
    val argb: Int get() = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    /** Hue in degrees, then saturation and lightness from 0 to 1. */
    val hsl: Triple<Double, Double, Double> get() {
        val max = maxOf(r, g, b) / 255.0
        val min = minOf(r, g, b) / 255.0
        val l = (max + min) / 2
        val s = if (max == min) 0.0 else (max - min) / (1 - abs(2 * l - 1))
        return Triple(hue, s, l)
    }

    /** Hue in degrees, then saturation and value from 0 to 1. */
    val hsv: Triple<Double, Double, Double> get() {
        val max = maxOf(r, g, b)
        return Triple(hue, if (max == 0) 0.0 else (max - minOf(r, g, b)) / max.toDouble(), max / 255.0)
    }

    private val hue: Double get() {
        val max = maxOf(r, g, b)
        val span = (max - minOf(r, g, b)).toDouble()
        if (span == 0.0) return 0.0
        val sixth = when (max) {
            r -> (g - b) / span
            g -> 2 + (b - r) / span
            else -> 4 + (r - g) / span
        }
        return (sixth * 60).mod(360.0)
    }

    /** Cyan, magenta, yellow and black from 0 to 1, by the plain formula; a printer's profile gives others. */
    val cmyk: List<Double> get() {
        val k = 1 - maxOf(r, g, b) / 255.0
        return if (k == 1.0) listOf(0.0, 0.0, 0.0, 1.0) else listOf(r, g, b).map { (1 - it / 255.0 - k) / (1 - k) } + k
    }

    /** The 16-bit form small displays use: 5 bits red, 6 green, 5 blue. */
    val rgb565: Int get() = (r shr 3 shl 11) or (g shr 2 shl 5) or (b shr 3)

    /** How light it looks, from 0 for black to 1 for white (WCAG relative luminance). */
    val luminance: Double get() = 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)

    private fun linear(c: Int): Double = (c / 255.0).let { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }

    /** From 1, the same, to 21, black on white. WCAG asks for 4.5 for text and 3 for large text. */
    fun contrast(other: Rgb): Double {
        val (dark, light) = listOf(luminance, other.luminance).sorted()
        return (light + 0.05) / (dark + 0.05)
    }

    /** The same colour [degrees] further round the colour wheel. */
    fun turned(degrees: Double): Rgb = hsl.let { (h, s, l) -> ofHsl(h + degrees, s, l) }

    companion object {
        fun ofHsl(h: Double, s: Double, l: Double): Rgb {
            val c = (1 - abs(2 * l - 1)) * s
            val sector = h.mod(360.0) / 60
            val x = c * (1 - abs(sector.mod(2.0) - 1))
            val (r, g, b) = when (sector.toInt()) {
                0 -> Triple(c, x, 0.0)
                1 -> Triple(x, c, 0.0)
                2 -> Triple(0.0, c, x)
                3 -> Triple(0.0, x, c)
                4 -> Triple(x, 0.0, c)
                else -> Triple(c, 0.0, x)
            }
            val m = l - c / 2
            fun byte(v: Double) = ((v + m) * 255).roundToInt().coerceIn(0, 255)
            return Rgb(byte(r), byte(g), byte(b))
        }

        private val triple = Regex("(?:rgb)?\\(?\\s*(\\d{1,3})[\\s,]+(\\d{1,3})[\\s,]+(\\d{1,3})\\s*\\)?")

        /** Reads #1E88E5, 1E88E5, #18E and rgb(30, 136, 229). */
        fun parse(text: String): Rgb? {
            val t = text.trim().lowercase(Locale.ROOT)
            triple.matchEntire(t)?.let { m ->
                val (r, g, b) = m.groupValues.drop(1).map { it.toInt() }
                return if (maxOf(r, g, b) <= 255) Rgb(r, g, b) else null
            }
            val h = t.removePrefix("#").removePrefix("0x")
            if (!h.all { it.isDigit() || it in 'a'..'f' }) return null
            return when (h.length) {
                3 -> Rgb(h.substring(0, 1).repeat(2).toInt(16), h.substring(1, 2).repeat(2).toInt(16), h.substring(2, 3).repeat(2).toInt(16))
                6 -> Rgb(h.substring(0, 2).toInt(16), h.substring(2, 4).toInt(16), h.substring(4, 6).toInt(16))
                else -> null
            }
        }
    }
}
