package com.l0gic0l.casiocalc.math.tools

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CodesTest {
    private val nine = "123456789".toByteArray()

    /** The check values the CRC RevEng catalogue gives for the text 123456789. */
    @Test fun crcCheckValues() {
        val published = mapOf(
            "CRC-16/MODBUS" to "4B37", "CRC-16/CCITT-FALSE" to "29B1", "CRC-16/XMODEM" to "31C3", "CRC-16/KERMIT" to "2189", "CRC-16/X-25" to "906E",
            "CRC-16/ARC" to "BB3D", "CRC-16/USB" to "B4C8", "CRC-16/DNP" to "EA82", "CRC-8" to "F4", "CRC-8/MAXIM" to "A1", "CRC-8/SAE-J1850" to "4B",
            "CRC-32" to "CBF43926", "CRC-32C" to "E3069283", "CRC-32/MPEG-2" to "0376E6E7", "CRC-64/XZ" to "995DC9BBDF1939FA",
        )
        assertEquals(published, Checksums.crcs.associate { it.name to it.hex(nine) })
        // A request to read ten registers, from the Modbus guide: 01 03 00 00 00 0A C5 CD.
        assertEquals("CDC5", Checksums.crcs[0].hex(Checksums.bytesOf("01 03 00 00 00 0A")!!))
    }

    @Test fun crc32AgreesWithJava() {
        val random = Random(4)
        val crc = Checksums.crcs.first { it.name == "CRC-32" }
        repeat(50) { n ->
            val data = random.nextBytes(n)
            assertEquals(java.util.zip.CRC32().apply { update(data) }.value, crc.of(data))
        }
    }

    @Test fun sumsAndHashes() {
        val sums = Checksums.sums(nine).associate { it.first to it.second }
        assertEquals("31", sums["XOR of all bytes"])
        assertEquals("DD", sums["Sum, 8 bits"])
        assertEquals("23", sums["LRC"])
        assertEquals("1EDE", sums["Fletcher-16"])
        assertEquals("091E01DE", sums["Adler-32"])
        assertEquals("C8F0", Checksums.sums("abcde".toByteArray()).first { it.first == "Fletcher-16" }.second)
        assertEquals("900150983cd24fb0d6963f7d28e17f72", Checksums.hash("MD5", "abc".toByteArray()))
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", Checksums.hash("SHA-1", "abc".toByteArray()))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Checksums.hash("SHA-256", "abc".toByteArray()))
        assertArrayEquals(byteArrayOf(1, 0x7F, -1), Checksums.bytesOf("0x01, 0x7f, 0xFF"))
        assertNull(Checksums.bytesOf("123"))
        assertNull(Checksums.bytesOf("GG"))
    }

    @Test fun checkDigits() {
        assertEquals(listOf("Payment card" to true), CheckDigits.check("4111 1111 1111 1111"))
        assertEquals(listOf("Payment card" to false), CheckDigits.check("4111 1111 1111 1112"))
        assertEquals(listOf("IMEI" to true), CheckDigits.check("490154203237518"))
        assertEquals(listOf("ISBN-10" to true), CheckDigits.check("0-306-40615-2"))
        assertEquals(listOf("ISBN-10" to true), CheckDigits.check("0-8044-2957-X"))
        assertEquals(listOf("ISBN-13" to true), CheckDigits.check("978-0-306-40615-7").take(1))
        assertEquals("UPC-A" to true, CheckDigits.check("036000291452").first())
        assertEquals("EAN-8" to true, CheckDigits.check("73513537").first())
        assertEquals(listOf("IBAN" to true), CheckDigits.check("GB82 WEST 1234 5698 7654 32"))
        assertEquals(listOf("IBAN" to false), CheckDigits.check("GB83 WEST 1234 5698 7654 32"))
        assertTrue(CheckDigits.check("hello").none { it.second })
    }

    @Test fun textCodes() {
        fun code(name: String) = TextCodes.codes.first { it.name == name }
        assertEquals("48 69 21", code("Hexadecimal").encode("Hi!"))
        assertEquals("01001000 01101001", code("Binary").encode("Hi"))
        assertEquals("TWFu", code("Base64").encode("Man"))
        assertEquals("TWE=", code("Base64").encode("Ma"))
        assertEquals("a%20b%26c", code("URL").encode("a b&c"))
        assertEquals("... --- ... / -- .", code("Morse").encode("SOS me"))
        assertEquals("Hotel India", code("Spelling alphabet").encode("hi"))
        assertEquals("Uryyb", code("ROT13").encode("Hello"))
        assertEquals("U+03A9 U+1F600", code("Unicode").encode("Ω😀"))
        assertEquals("SOS ME", code("Morse").decode!!("... --- ... / -- ."))
        assertNull(code("Morse").decode!!("hello"))
        assertNull(code("Base64").decode!!("not base64!"))
        // Whatever goes in comes out again, for every code that can be read.
        for (text in listOf("Hello, world", "Ωmega 10 µF", "a+b=c & 100%", "😀 é")) for (c in TextCodes.codes) {
            val decode = c.decode ?: continue
            if (c.name == "Morse" || c.name == "URL" && '%' !in c.encode(text)) continue
            assertEquals(c.name, text, decode(c.encode(text)))
        }
    }

    @Test fun colours() {
        fun near(expected: List<Double>, actual: Triple<Double, Double, Double>) =
            expected.zip(actual.toList()).forEach { (a, b) -> assertEquals(a, b, 6e-5) }
        val blue = Rgb.parse("#1E88E5")!!
        near(listOf(208.0402, 0.79283, 0.50784), blue.hsl)
        near(listOf(208.0402, 0.869, 0.89804), blue.hsv)
        assertEquals(3.6789, blue.contrast(Rgb(255, 255, 255)), 1e-4)
        assertEquals(5.7083, blue.contrast(Rgb(0, 0, 0)), 1e-4)
        assertEquals(21.0, Rgb(0, 0, 0).contrast(Rgb(255, 255, 255)), 1e-9)
        near(listOf(1.3636, 0.77193, 0.55294), Rgb.parse("E53935")!!.hsl)
        assertEquals(listOf(0.0, 0.5, 1.0, 0.0), Rgb(255, 128, 0).cmyk.map { Math.round(it * 100) / 100.0 })
        assertEquals(0xFC00, Rgb(255, 128, 0).rgb565)
        assertEquals(Rgb(30, 136, 229), Rgb.parse("rgb(30, 136, 229)"))
        assertEquals(Rgb(0x11, 0x88, 0xEE), Rgb.parse("#18e"))
        assertNull(Rgb.parse("#12345"))
        assertNull(Rgb.parse("300, 0, 0"))
        assertEquals(Rgb(0, 255, 255), Rgb(255, 0, 0).turned(180.0))
        val random = Random(1)
        repeat(500) {
            val c = Rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256))
            assertEquals(c, c.hsl.let { (h, s, l) -> Rgb.ofHsl(h, s, l) })
            assertEquals(c, Rgb.parse(c.hex))
        }
    }

    @Test fun subnets() {
        fun check(text: String, network: String, broadcast: String, mask: String, size: Long) = Subnet.parse(text)!!.let {
            assertEquals(listOf(network, broadcast, mask), listOf(it.network, it.broadcast, it.mask).map(Subnet::text))
            assertEquals(size, it.size)
        }
        check("192.168.1.10/24", "192.168.1.0", "192.168.1.255", "255.255.255.0", 256)
        check("10.20.30.40/13", "10.16.0.0", "10.23.255.255", "255.248.0.0", 524288)
        check("172.20.5.6/27", "172.20.5.0", "172.20.5.31", "255.255.255.224", 32)
        check("203.0.113.77/30", "203.0.113.76", "203.0.113.79", "255.255.255.252", 4)
        check("8.8.8.8 255.255.255.254", "8.8.8.8", "8.8.8.9", "255.255.255.254", 2)
        check("0.0.0.0/0", "0.0.0.0", "255.255.255.255", "0.0.0.0", 4294967296)
        val home = Subnet.parse("192.168.1.10")!!
        assertEquals(254, home.hosts)
        assertEquals("192.168.1.1 192.168.1.254", "${Subnet.text(home.firstHost)} ${Subnet.text(home.lastHost)}")
        assertEquals("Private", home.use)
        assertEquals("Public", Subnet.parse("8.8.8.8")!!.use)
        assertEquals("Shared by a provider (CGNAT)", Subnet.parse("100.64.3.2/10")!!.use)
        assertEquals(1, Subnet.parse("1.2.3.4/32")!!.hosts)
        assertEquals(listOf("192.168.1.0", "192.168.1.64", "192.168.1.128", "192.168.1.192"), home.split(26).map { Subnet.text(it.network) }.toList())
        for (bad in listOf("1.2.3", "1.2.3.256", "1.2.3.4/33", "1.2.3.4 255.0.255.0", "a.b.c.d", "")) assertNull(bad, Subnet.parse(bad))
    }

    /** 3.14 and 123456.789 as the usual converters show them. */
    @Test fun registers() {
        val pi = Registers.parse("4048 F5C3", false)!!
        assertEquals("3.14", Registers.read(pi, Registers.Order.ABCD)!!.float)
        assertEquals("3.14", Registers.read(Registers.parse("F5C34048", false)!!, Registers.Order.CDAB)!!.float)
        assertEquals("3.14", Registers.read(Registers.parse("0x4840, 0xC3F5", false)!!, Registers.Order.BADC)!!.float)
        assertEquals("3.14", Registers.read(Registers.parse("C3F5 4840", false)!!, Registers.Order.DCBA)!!.float)
        assertEquals("1078523331", Registers.read(pi, Registers.Order.ABCD)!!.unsigned)
        assertEquals("-1", Registers.read(Registers.parse("65535", true)!!, Registers.Order.ABCD)!!.signed)
        assertEquals("-2", Registers.read(Registers.parse("FFFF FFFE", false)!!, Registers.Order.ABCD)!!.signed)
        assertEquals("3.141592653589793", Registers.read(Registers.parse("400921FB54442D18", false)!!, Registers.Order.ABCD)!!.float)
        assertNull(Registers.parse("70000", true))
        assertNull(Registers.parse("XYZ", false))
        assertNull(Registers.read(listOf(1, 2, 3), Registers.Order.ABCD))
    }

    @Test fun logicTables() {
        val table = LogicTable.of("A·B′ + C")
        assertEquals(listOf('A', 'B', 'C'), table.variables)
        assertEquals(listOf(1, 3, 4, 5, 7), table.minterms)
        assertEquals("A·B′ + C", table.sumOfProducts)
        assertEquals("(A + C)(B′ + C)", table.productOfSums)
        assertEquals(listOf(1, 2), LogicTable.of("a xor b").minterms)
        assertEquals("A′·B + A·B′", LogicTable.of("A ^ B").sumOfProducts.let { if (it == "A·B′ + A′·B") "A′·B + A·B′" else it })
        assertEquals("A′ + B′", LogicTable.of("A NAND B").sumOfProducts)
        assertEquals("A′·B′", LogicTable.of("!(A || B)").sumOfProducts)
        assertEquals("1", LogicTable.of("A + A'").sumOfProducts)
        assertEquals("0", LogicTable.of("A & !A").productOfSums)
        assertEquals("B", LogicTable.of("AB + A'B").sumOfProducts)
        // NOT before AND before XOR before OR.
        assertEquals(LogicTable.of("A | (B ^ (C & (!D)))").minterms, LogicTable.of("A | B ^ C & !D").minterms)
        // The textbook example with don't-cares left out: Σm(0, 1, 2, 5, 6, 7) needs three terms of two letters.
        val cyclic = LogicTable.of("A'B' + BC' + AC")
        assertEquals(3, cyclic.sumOfProducts.split(" + ").size)
        for (bad in listOf("", "A +", "(A", "A)", "+ A", "A $ B", "A B C D E F G")) assertThrows(bad, IllegalArgumentException::class.java) { LogicTable.of(bad) }
    }

    /** Both shortened forms must have the table of the expression they came from. */
    @Test fun simplifiedLogicMeansTheSame() {
        val random = Random(11)
        fun expression(depth: Int): String = if (depth == 0) "ABCDEF"[random.nextInt(6)].toString() else when (random.nextInt(5)) {
            0 -> "!(${expression(depth - 1)})"
            1 -> "(${expression(depth - 1)} ^ ${expression(depth - 1)})"
            2 -> "(${expression(depth - 1)} | ${expression(depth - 1)})"
            else -> "(${expression(depth - 1)} & ${expression(depth - 1)})"
        }
        repeat(150) {
            val text = expression(4)
            val table = LogicTable.of(text)
            // Naming every letter keeps the rows lined up when one of them dropped out.
            val all = table.variables.joinToString("") { " + $it·$it′" }
            assertEquals(text, table.minterms, LogicTable.of(table.sumOfProducts + all).minterms)
            assertEquals(text, table.minterms, LogicTable.of(table.productOfSums + all).minterms)
        }
        assertFalse(LogicTable.of("A'B + CD").outputs[0])
    }

    @Test fun componentCodes() {
        fun cap(code: String) = ComponentCodes.capacitor(code)!!
        assertEquals(100e-9, cap("104").value, 1e-15)
        assertEquals("±10 %", cap("104K").tolerance)
        assertEquals(100.0, cap("2A104J").volts!!, 1e-9)
        assertEquals(50.0, cap("1H 104 K").volts!!, 1e-9)
        assertEquals(6.3, cap("0J106M").volts!!, 1e-9)
        assertEquals(10e-6, cap("0J106M").value, 1e-15)
        assertEquals(4.7e-12, cap("4R7").value, 1e-20)
        assertEquals(4.7e-9, cap("4n7").value, 1e-17)
        assertEquals(47e-12, cap("47").value, 1e-20)
        assertEquals(2.2e-6, cap("2.2").value * 1e6, 1e-9)
        assertEquals(1.5e-12, cap("159").value, 1e-20)
        assertNull(ComponentCodes.capacitor("hello"))
        assertEquals("104", ComponentCodes.capacitorCode(100e-9))
        assertEquals("4R7", ComponentCodes.capacitorCode(4.7e-12))
        assertEquals("470", ComponentCodes.capacitorCode(47e-12))
        assertEquals("R47", ComponentCodes.capacitorCode(0.47e-12))
        assertNull(ComponentCodes.capacitorCode(123e-9))
        assertEquals(100e-6, ComponentCodes.inductor("101")!!.value, 1e-12)
        assertEquals(4.7e-6, ComponentCodes.inductor("4R7M")!!.value, 1e-13)
        assertEquals("±20 %", ComponentCodes.inductor("4R7M")!!.tolerance)
        assertEquals(47e-9, ComponentCodes.inductor("47N")!!.value, 1e-15)
        assertEquals(4.7e-9, ComponentCodes.inductor("4N7")!!.value, 1e-16)
        ComponentCodes.inductor("100N")!!.let { assertEquals("±30 %", it.tolerance); assertEquals(10e-6, it.value, 1e-12) }
        assertEquals("101", ComponentCodes.inductorCode(100e-6))
        assertEquals("47N", ComponentCodes.inductorCode(47e-9))
        assertEquals("4N7", ComponentCodes.inductorCode(4.7e-9))
        assertEquals("R47", ComponentCodes.inductorCode(0.47e-6))
        ComponentCodes.dielectric("X7R")!!.let { assertEquals(Triple(-55, 125, "±15 %"), Triple(it.low, it.high, it.change)) }
        ComponentCodes.dielectric("y5v")!!.let { assertEquals(Triple(-30, 85, "+22/−82 %"), Triple(it.low, it.high, it.change)) }
        assertEquals("±30 ppm/K", ComponentCodes.dielectric("NP0")!!.change)
        assertNull(ComponentCodes.dielectric("A1B"))
        // Every value of E24 from a picofarad to a hundred microfarads comes back from its own code.
        for (decade in -12..-5) for (m in ESeries.mantissas(24)) {
            val v = java.math.BigDecimal.valueOf(m).scaleByPowerOfTen(decade).toDouble()
            assertEquals(v, ComponentCodes.capacitor(ComponentCodes.capacitorCode(v)!!)!!.value, v * 1e-9)
        }
    }

    @Test fun networks() {
        assertEquals(60.0, Networks.reciprocal(listOf(100.0, 150.0)), 1e-9)
        assertEquals(0.0, Networks.reciprocal(listOf(100.0, 0.0)), 0.0)
        val exact = Networks.pairs(9000.0, 12).first()
        assertEquals(0.0, exact.error, 1e-9)
        assertTrue(Networks.pairs(5000.0, 24).any { it.a == 10_000.0 && it.b == 10_000.0 && !it.adding })
        for (target in listOf(1234.0, 0.37, 7.77e6)) {
            val best = Networks.pairs(target, 24).first()
            assertTrue("$target: ${best.error}", Math.abs(best.error) < 0.003)
            assertEquals(best.value, if (best.adding) best.a + best.b else 1 / (1 / best.a + 1 / best.b), target * 1e-9)
        }
        // No pair of the series may beat the one found.
        val values = (1..4).flatMap { d -> ESeries.mantissas(12).map { it * Math.pow(10.0, d.toDouble()) } }
        val brute = values.flatMap { a -> values.flatMap { b -> listOf(a + b, a * b / (a + b)) } }.minOf { Math.abs(it / 1234 - 1) }
        assertEquals(brute, Math.abs(Networks.pairs(1234.0, 12).first().error), 1e-9)
        val divider = Networks.dividers(3.3 / 5, 24).first()
        assertEquals(3.3 / 5, divider.b / (divider.a + divider.b), 0.002)
        assertEquals(emptyList<Networks.Match>(), Networks.dividers(1.2, 24))
    }

    @Test fun registersWritten() {
        val bits = java.lang.Float.floatToIntBits(3.14f).toLong() and 0xFFFFFFFFL
        assertEquals(listOf(0x4048, 0xF5C3), Registers.write(bits, 2, Registers.Order.ABCD))
        assertEquals(listOf(0xF5C3, 0x4048), Registers.write(bits, 2, Registers.Order.CDAB))
        assertEquals(listOf(0x4840, 0xC3F5), Registers.write(bits, 2, Registers.Order.BADC))
        assertEquals(listOf(0xC3F5, 0x4840), Registers.write(bits, 2, Registers.Order.DCBA))
        for (o in Registers.Order.entries) for ((value, n) in listOf(0x1234L to 1, 0xDEADBEEFL to 2, java.lang.Double.doubleToLongBits(-1.5) to 4)) {
            assertEquals(value, Registers.read(Registers.write(value, n, o), o)!!.bits)
        }
    }
}
