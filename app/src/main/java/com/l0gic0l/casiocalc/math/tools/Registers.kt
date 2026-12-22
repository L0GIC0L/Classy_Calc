package com.l0gic0l.casiocalc.math.tools

/** What a run of 16-bit registers, as read over Modbus, stands for in each byte order. */
object Registers {
    /** The orders in use, named after the bytes ABCD of the number, most significant first. */
    enum class Order(val label: String, val note: String) {
        ABCD("ABCD", "Big-endian, the usual one"),
        CDAB("CDAB", "Words swapped"),
        BADC("BADC", "Bytes swapped"),
        DCBA("DCBA", "Little-endian"),
    }

    class Reading(val order: Order, val bits: Long, val float: String, val unsigned: String, val signed: String)

    /** Reads "4048 F5C3", "0x4048, 0xF5C3" or decimal register values such as "16456 62915" with [decimal] set. */
    fun parse(text: String, decimal: Boolean): List<Int>? {
        val parts = text.trim().split(Regex("[\\s,;]+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        if (decimal) return parts.map { p -> p.toIntOrNull()?.takeIf { it in -32768..65535 }?.and(0xFFFF) ?: return null }
        val words = parts.flatMap { p ->
            val h = p.removePrefix("0x").removePrefix("0X")
            // Eight or sixteen digits in one go are several registers written together.
            if (h.length > 4 && h.length % 4 == 0) h.chunked(4) else listOf(h)
        }
        return words.map { h -> if (h.length in 1..4) h.toIntOrNull(16) ?: return null else return null }
    }

    /** One, two or four registers put together in [order]. */
    fun read(registers: List<Int>, order: Order): Reading? {
        val count = registers.size
        if (count != 1 && count != 2 && count != 4) return null
        val words = if (order == Order.CDAB || order == Order.DCBA) registers.reversed() else registers
        val swap = order == Order.BADC || order == Order.DCBA
        val bits = words.fold(0L) { sum, w -> (sum shl 16) or (if (swap) ((w and 0xFF) shl 8) or (w shr 8) else w).toLong() }
        return when (count) {
            1 -> Reading(order, bits, "", bits.toString(), bits.toShort().toString())
            2 -> Reading(order, bits, java.lang.Float.intBitsToFloat(bits.toInt()).toString(), bits.toString(), bits.toInt().toString())
            else -> Reading(order, bits, java.lang.Double.longBitsToDouble(bits).toString(), java.lang.Long.toUnsignedString(bits), bits.toString())
        }
    }

    /** The [count] registers that hold [bits] in [order]. Swapping twice changes nothing, so this is [read] once more. */
    fun write(bits: Long, count: Int, order: Order): List<Int> = split(checkNotNull(read(split(bits, count), order)).bits, count)

    private fun split(bits: Long, count: Int) = (count - 1 downTo 0).map { ((bits shr (16 * it)) and 0xFFFF).toInt() }
}
