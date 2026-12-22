package com.l0gic0l.casiocalc.math.tools

/** An IPv4 address with the length of its network prefix, such as 192.168.1.10/24. */
data class Subnet(val address: Long, val prefix: Int) {
    val mask: Long get() = if (prefix == 0) 0 else (ALL shl (32 - prefix)) and ALL
    val wildcard: Long get() = mask xor ALL
    val network: Long get() = address and mask
    val broadcast: Long get() = network or wildcard
    val size: Long get() = 1L shl (32 - prefix)

    /** Addresses a device can have: all but the first and last, except in the smallest two networks (RFC 3021). */
    val hosts: Long get() = if (prefix >= 31) size else size - 2
    val firstHost: Long get() = if (prefix >= 31) network else network + 1
    val lastHost: Long get() = if (prefix >= 31) broadcast else broadcast - 1

    /** This network cut into parts with [longer] as their prefix. */
    fun split(longer: Int): Sequence<Subnet> {
        val count = 1L shl (longer - prefix)
        return (0 until count).asSequence().map { Subnet(network + it * (1L shl (32 - longer)), longer) }
    }

    /** What the block the address belongs to is set aside for (the IANA special-purpose registry). */
    val use: String get() = SPECIAL.firstOrNull { (net, _) -> address and net.mask == net.network }?.second ?: "Public"

    companion object {
        private const val ALL = 0xFFFFFFFFL

        private val SPECIAL: List<Pair<Subnet, String>> = listOf(
            "255.255.255.255/32" to "Limited broadcast",
            "10.0.0.0/8" to "Private", "172.16.0.0/12" to "Private", "192.168.0.0/16" to "Private",
            "127.0.0.0/8" to "Loopback, this device", "169.254.0.0/16" to "Link-local, no DHCP answer",
            "100.64.0.0/10" to "Shared by a provider (CGNAT)", "0.0.0.0/8" to "This network",
            "192.0.2.0/24" to "For documentation", "198.51.100.0/24" to "For documentation", "203.0.113.0/24" to "For documentation",
            "198.18.0.0/15" to "For benchmarks", "224.0.0.0/4" to "Multicast", "240.0.0.0/4" to "Reserved",
        ).map { (text, use) -> parse(text)!! to use }

        /** Reads "192.168.1.10/24", "192.168.1.10 255.255.255.0" or a bare address, which gets [prefix]. */
        fun parse(text: String, prefix: Int = 24): Subnet? {
            val parts = text.trim().split(Regex("\\s*/\\s*|\\s+"), limit = 2)
            val address = address(parts[0]) ?: return null
            val length = when {
                parts.size < 2 || parts[1].isEmpty() -> prefix
                '.' in parts[1] -> prefixOf(address(parts[1]) ?: return null) ?: return null
                else -> parts[1].toIntOrNull()?.takeIf { it in 0..32 } ?: return null
            }
            return Subnet(address, length)
        }

        fun address(text: String): Long? {
            val parts = text.trim().split('.')
            if (parts.size != 4) return null
            return parts.fold(0L) { sum, p ->
                if (p.length !in 1..3 || !p.all { it in '0'..'9' }) return null
                sum * 256 + (p.toLong().takeIf { it <= 255 } ?: return null)
            }
        }

        /** The prefix length of a mask such as 255.255.255.0; null when its ones are not all in front. */
        private fun prefixOf(mask: Long): Int? = (0..32).firstOrNull { Subnet(0, it).mask == mask }

        fun text(address: Long): String = (3 downTo 0).joinToString(".") { ((address shr (8 * it)) and 255).toString() }
    }
}
