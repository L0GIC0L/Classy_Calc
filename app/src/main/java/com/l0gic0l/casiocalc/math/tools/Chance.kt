package com.l0gic0l.casiocalc.math.tools

import kotlin.random.Random

/** Dice, coins, numbers and lots, all drawn from [random]. */
class Chance(private val random: Random = Random.Default) {
    fun dice(count: Int, sides: Int): List<Int> = List(count) { random.nextInt(sides) + 1 }

    /** [count] whole numbers from [from] to [to], both included; [distinct] ones only when no number may come up twice. */
    fun numbers(from: Long, to: Long, count: Int, distinct: Boolean): List<Long> {
        require(to >= from) { "The largest is smaller than the smallest" }
        val size = to - from + 1
        if (!distinct) return List(count) { random.nextLong(from, to + 1) }
        require(count <= size) { "There are only $size different numbers" }
        val seen = LinkedHashSet<Long>()
        if (count * 2L > size) return (from..to).shuffled(random).take(count)
        while (seen.size < count) seen += random.nextLong(from, to + 1)
        return seen.toList()
    }

    fun <T> shuffled(items: List<T>): List<T> = items.shuffled(random)

    companion object {
        /** The chance, for [count] dice with [sides] sides, of a total of [total] or more. */
        fun atLeast(count: Int, sides: Int, total: Int): Double {
            var ways = doubleArrayOf(1.0)
            repeat(count) {
                val next = DoubleArray(ways.size + sides)
                for (i in ways.indices) for (s in 1..sides) next[i + s] += ways[i] / sides
                ways = next
            }
            return ways.filterIndexed { i, _ -> i >= total }.sum()
        }
    }
}
