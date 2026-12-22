package com.l0gic0l.casiocalc.math.tools

import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.roundToLong
import kotlin.math.sqrt

/** What is special about a whole number from 1 to [MAX]. */
object NumberFacts {
    const val MAX = 999_999_999_999_999L

    /** a·b mod m without overflow, for m below 2^50. */
    private fun mulMod(a: Long, b: Long, m: Long): Long {
        val q = (a.toDouble() * b / m).toLong()
        var r = a * b - q * m
        while (r < 0) r += m
        while (r >= m) r -= m
        return r
    }

    private fun powMod(base: Long, exponent: Long, m: Long): Long {
        var result = 1L
        var b = base % m
        var e = exponent
        while (e > 0) {
            if (e and 1L == 1L) result = mulMod(result, b, m)
            b = mulMod(b, b, m)
            e = e shr 1
        }
        return result
    }

    private val witnesses = longArrayOf(2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37)

    /** Miller–Rabin with the bases that settle every number below 3.3·10²⁴. */
    fun isPrime(n: Long): Boolean {
        if (n < 2) return false
        for (p in witnesses) if (n % p == 0L) return n == p
        var d = n - 1
        var s = 0
        while (d and 1L == 0L) { d = d shr 1; s++ }
        return witnesses.all { a ->
            var x = powMod(a, d, n)
            if (x == 1L || x == n - 1) return@all true
            repeat(s - 1) {
                x = mulMod(x, x, n)
                if (x == n - 1) return@all true
            }
            false
        }
    }

    /** The prime factors of [n] with their powers, smallest first. */
    fun factorise(n: Long): List<Pair<Long, Int>> {
        require(n in 1..MAX)
        val found = java.util.TreeMap<Long, Int>()
        var rest = n
        fun take(p: Long) { while (rest % p == 0L) { found.merge(p, 1, Int::plus); rest /= p } }
        take(2); take(3)
        var p = 5L
        // Past 10^5 what is left of a number below 10^15 has two prime factors at most.
        while (p <= 100_003 && p * p <= rest) { take(p); take(p + 2); p += 6 }
        if (rest > 1) {
            val other = if (p * p > rest || isPrime(rest)) 1L else divisorOf(rest)
            take(rest / other)
            if (rest > 1) take(rest)
        }
        return found.map { it.key to it.value }
    }

    /** One factor of the composite [n], by Pollard's rho. */
    private fun divisorOf(n: Long): Long {
        val root = sqrt(n.toDouble()).roundToLong()
        if (root * root == n) return root
        var c = 1L
        while (true) {
            var x = 2L; var y = 2L; var d = 1L
            while (d == 1L) {
                x = (mulMod(x, x, n) + c) % n
                y = (mulMod(y, y, n) + c) % n
                y = (mulMod(y, y, n) + c) % n
                d = gcd(abs(x - y), n)
            }
            if (d != n) return d
            c++
        }
    }

    private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

    fun divisorCount(factors: List<Pair<Long, Int>>): Long = factors.fold(1L) { n, (_, k) -> n * (k + 1) }

    /** The sum of all divisors, the number itself included. */
    fun divisorSum(factors: List<Pair<Long, Int>>): BigInteger = factors.fold(BigInteger.ONE) { sum, (p, k) ->
        val b = BigInteger.valueOf(p)
        sum * ((b.pow(k + 1) - BigInteger.ONE) / (b - BigInteger.ONE))
    }

    /** Every divisor in order. */
    fun divisors(factors: List<Pair<Long, Int>>): List<Long> =
        factors.fold(listOf(1L)) { list, (p, k) -> list.flatMap { d -> generateSequence(d) { it * p }.take(k + 1) } }.sorted()

    /** How many numbers up to [n] share no factor with it: Euler's φ. */
    fun totient(n: Long, factors: List<Pair<Long, Int>>): Long = factors.fold(n) { t, (p, _) -> t / p * (p - 1) }

    fun nextPrime(n: Long): Long = generateSequence(n + 1) { it + 1 }.first(::isPrime)
    fun previousPrime(n: Long): Long? = if (n <= 2) null else generateSequence(n - 1) { it - 1 }.first(::isPrime)

    /** Steps of "halve it if even, else triple it and add one" to reach 1. */
    fun collatzSteps(n: Long): Int {
        var x = BigInteger.valueOf(n)
        val three = BigInteger.valueOf(3)
        var steps = 0
        while (x != BigInteger.ONE) {
            x = if (x.testBit(0)) x * three + BigInteger.ONE else x.shiftRight(1)
            steps++
        }
        return steps
    }

    private val romans = listOf(
        1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC", 50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I",
    )

    /** Roman numerals, which stop at 3999. */
    fun roman(n: Long): String? {
        if (n !in 1..3999) return null
        var rest = n.toInt()
        return buildString { for ((value, letters) in romans) while (rest >= value) { append(letters); rest -= value } }
    }

    /** The number a Roman numeral stands for, or null if it is not written properly. */
    fun fromRoman(text: String): Long? {
        val t = text.trim().uppercase()
        var at = 0
        var n = 0L
        for ((value, letters) in romans) while (t.startsWith(letters, at)) { n += value; at += letters.length }
        return n.takeIf { at == t.length && roman(n) == t }
    }

    private val small = ("zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen " +
        "seventeen eighteen nineteen").split(' ')
    private val tens = "- - twenty thirty forty fifty sixty seventy eighty ninety".split(' ')
    private val scales = listOf(1_000_000_000_000L to "trillion", 1_000_000_000L to "billion", 1_000_000L to "million", 1000L to "thousand", 100L to "hundred")

    /** [n] in words: one hundred twenty-three. */
    fun words(n: Long): String {
        for ((size, name) in scales) if (n >= size) {
            val rest = n % size
            return words(n / size) + " $name" + if (rest > 0) " " + words(rest) else ""
        }
        if (n < 20) return small[n.toInt()]
        return tens[(n / 10).toInt()] + if (n % 10 > 0) "-" + small[(n % 10).toInt()] else ""
    }

    private fun root(n: Long): Long? = sqrt(n.toDouble()).roundToLong().takeIf { it * it == n }

    /** The remarkable things about [n], as short sentences. */
    fun remarks(n: Long): List<String> = buildList {
        val factors = factorise(n)
        val digits = n.toString()
        if (isPrime(n)) add("A prime number")
        root(n)?.let { if (n > 1) add("The square of $it") }
        cbrt(n.toDouble()).roundToLong().let { if (n > 1 && it * it * it == n) add("The cube of $it") }
        if (n > 1 && n and (n - 1) == 0L) add("A power of two: 2${superscript(n.countTrailingZeroBits())}")
        // n = k(k+1)/2 exactly when 8n+1 is a square.
        root(8 * n + 1)?.let { val k = (it - 1) / 2; if (n > 1) add("Triangular: 1 + 2 + … + $k") }
        if (generateSequence(1L to 2L) { (a, b) -> b to a + b }.first { it.first >= n }.first == n) add("In the Fibonacci sequence")
        var f = 1L
        for (k in 2..17) { f *= k; if (f == n) add("A factorial: $k!") }
        if (n > 1 && divisorSum(factors) == BigInteger.valueOf(2 * n)) add("Perfect: its smaller divisors add up to it")
        if (digits.length > 1 && digits == digits.reversed()) add("The same read backwards")
        if (digits.length > 1 && digits.sumOf { d -> power(d - '0', digits.length) } == n) add("The sum of its digits, each to the power ${digits.length}")
        if (happy(n)) add("Happy: squaring and adding its digits again and again leads to 1")
    }

    private fun power(d: Int, k: Int): Long { var r = 1L; repeat(k) { r *= d }; return r }

    private fun happy(n: Long): Boolean {
        var x = n
        while (x != 1L && x != 4L) x = x.toString().sumOf { (it - '0') * (it - '0') }.toLong()
        return x == 1L
    }

    /** [n] as raised digits: 12 is ¹². */
    fun superscript(n: Int): String = n.toString().map { "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")
}
