package com.l0gic0l.casiocalc.math.format

import com.l0gic0l.casiocalc.math.num.Value
import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

/** Answers worth a little confetti, with the reason why. */
object Celebration {
    private val whole = mapOf(
        42L to "The answer to life, the universe and everything",
        1337L to "Leet!",
        1729L to "The taxicab number: 1³ + 12³ and 9³ + 10³",
        6174L to "Kaprekar's constant",
        12_345_679L to "Multiply it by 9",
        111_111_111L to "Now square it",
        123_456_789L to "All the digits in order",
        299_792_458L to "The speed of light in m/s",
        31_415_926L to "π without its point",
        8_675_309L to "Jenny, I got your number",
    )
    private val real = listOf(
        PI to "π, as good as it gets",
        2 * PI to "τ, a whole turn",
        E to "e, the base of natural growth",
        (1 + sqrt(5.0)) / 2 to "φ, the golden ratio",
        6.02214076e23 to "Avogadro's number: a mole of them",
        0.7734 to "Turn the phone upside down",
    )

    /** Why [value] deserves confetti, or null for an everyday number. */
    fun of(value: Value): String? {
        val z = (value as? Value.Num)?.z ?: return null
        if (z.im.toDouble() != 0.0) return null
        val x = z.re.toDouble()
        if (x == Math.rint(x) && abs(x) < 1e17) return whole[x.toLong()]
        return real.firstOrNull { (known, _) -> abs(x - known) <= 1e-9 * known }?.second
    }
}
