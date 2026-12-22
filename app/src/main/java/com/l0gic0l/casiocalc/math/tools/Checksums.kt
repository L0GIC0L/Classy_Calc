package com.l0gic0l.casiocalc.math.tools

import java.security.MessageDigest
import java.util.zip.Adler32

/**
 * A cyclic redundancy check in the terms of the CRC RevEng catalogue: [poly] without its top bit,
 * the register's [init], whether bits enter and leave [reflected] (least significant first), and what
 * the result is XORed with.
 */
class Crc(val name: String, val width: Int, val poly: Long, val init: Long, val reflected: Boolean, val xorOut: Long, val use: String) {
    private val mask = if (width == 64) -1L else (1L shl width) - 1

    fun of(data: ByteArray): Long {
        var r = init
        if (reflected) {
            val p = java.lang.Long.reverse(poly) ushr (64 - width)
            r = java.lang.Long.reverse(init) ushr (64 - width)
            for (b in data) {
                r = r xor (b.toLong() and 0xFF)
                repeat(8) { r = if (r and 1L == 1L) (r ushr 1) xor p else r ushr 1 }
            }
        } else {
            for (b in data) {
                r = r xor ((b.toLong() and 0xFF) shl (width - 8))
                repeat(8) { r = if ((r ushr (width - 1)) and 1L == 1L) (r shl 1) xor poly else r shl 1 }
                r = r and mask
            }
        }
        return (r xor xorOut) and mask
    }

    fun hex(data: ByteArray): String = Checksums.hex(of(data), width / 4)
}

object Checksums {
    /** Parameters from the CRC RevEng catalogue of parametrised CRC algorithms. */
    val crcs = listOf(
        Crc("CRC-16/MODBUS", 16, 0x8005, 0xFFFF, true, 0, "Modbus RTU, sent low byte first"),
        Crc("CRC-16/CCITT-FALSE", 16, 0x1021, 0xFFFF, false, 0, "Often just called CRC-CCITT"),
        Crc("CRC-16/XMODEM", 16, 0x1021, 0, false, 0, "XMODEM, bootloaders"),
        Crc("CRC-16/KERMIT", 16, 0x1021, 0, true, 0, "Kermit, Bluetooth"),
        Crc("CRC-16/X-25", 16, 0x1021, 0xFFFF, true, 0xFFFF, "HDLC, PPP"),
        Crc("CRC-16/ARC", 16, 0x8005, 0, true, 0, "ARC, LHA"),
        Crc("CRC-16/USB", 16, 0x8005, 0xFFFF, true, 0xFFFF, "USB data packets"),
        Crc("CRC-16/DNP", 16, 0x3D65, 0, true, 0xFFFF, "DNP3, IEC 60870-5"),
        Crc("CRC-8", 8, 0x07, 0, false, 0, "SMBus"),
        Crc("CRC-8/MAXIM", 8, 0x31, 0, true, 0, "1-Wire sensors"),
        Crc("CRC-8/SAE-J1850", 8, 0x1D, 0xFF, false, 0xFF, "Cars, CAN frames"),
        Crc("CRC-32", 32, 0x04C11DB7, 0xFFFFFFFF, true, 0xFFFFFFFF, "Ethernet, ZIP, PNG"),
        Crc("CRC-32C", 32, 0x1EDC6F41, 0xFFFFFFFF, true, 0xFFFFFFFF, "iSCSI, ext4, Btrfs"),
        Crc("CRC-32/MPEG-2", 32, 0x04C11DB7, 0xFFFFFFFF, false, 0, "Digital television, STM32"),
        Crc("CRC-64/XZ", 64, 0x42F0E1EBA9EA3693, -1, true, -1, "XZ files"),
    )

    fun hex(value: Long, digits: Int): String = java.lang.Long.toHexString(value).uppercase().padStart(digits, '0')

    /** The simple sums serial protocols use, as name, value in hex and what it is for. */
    fun sums(data: ByteArray): List<Triple<String, String, String>> {
        val sum = data.sumOf { it.toInt() and 0xFF }
        val xor = data.fold(0) { x, b -> x xor (b.toInt() and 0xFF) }
        var a = 0
        var b = 0
        for (d in data) { a = (a + (d.toInt() and 0xFF)) % 255; b = (b + a) % 255 }
        val adler = Adler32().apply { update(data) }.value
        return listOf(
            Triple("XOR of all bytes", hex(xor.toLong(), 2), "BCC, NMEA 0183"),
            Triple("Sum, 8 bits", hex(sum.toLong() and 0xFF, 2), "All bytes added"),
            Triple("LRC", hex((-sum).toLong() and 0xFF, 2), "Two's complement of the sum: Modbus ASCII, Intel HEX"),
            Triple("Fletcher-16", hex((b shl 8 or a).toLong(), 4), ""),
            Triple("Adler-32", hex(adler, 8), "zlib"),
        )
    }

    val hashes = listOf("MD5", "SHA-1", "SHA-256", "SHA-512")

    fun hash(name: String, data: ByteArray): String =
        MessageDigest.getInstance(name).digest(data).joinToString("") { "%02x".format(it) }

    /** Reads "01 03 00 0A", "0x01,0x03" or "0103000A"; null when it is not whole bytes of hex. */
    fun bytesOf(hex: String): ByteArray? {
        val digits = hex.replace(Regex("0[xX]|[\\s,;:\\-]"), "")
        if (digits.length % 2 != 0 || !digits.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
        return digits.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}

/** The check digits that catch a mistyped number. */
object CheckDigits {
    /** Luhn's formula, for payment cards and phone IMEIs: the digit that makes [body] valid. */
    fun luhn(body: String): Int {
        val sum = body.reversed().mapIndexed { i, c -> (c - '0').let { d -> if (i % 2 == 0) (2 * d).let { if (it > 9) it - 9 else it } else d } }.sum()
        return (10 - sum % 10) % 10
    }

    /** The last digit of a barcode or ISBN-13, from the digits before it. */
    fun ean(body: String): Int {
        val sum = body.reversed().mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 3 else 1 }.sum()
        return (10 - sum % 10) % 10
    }

    /** The last character of an ISBN-10, which can be X for ten. */
    fun isbn10(body: String): Char {
        val sum = body.mapIndexed { i, c -> (c - '0') * (10 - i) }.sum()
        val d = (11 - sum % 11) % 11
        return if (d == 10) 'X' else '0' + d
    }

    /** The two check digits of an IBAN: 98 less the rest with 00 in their place, mod 97. */
    fun iban(text: String): Boolean {
        if (text.length !in 15..34 || !text.take(2).all { it in 'A'..'Z' } || !text.all { it in 'A'..'Z' || it in '0'..'9' }) return false
        return (text.drop(4) + text.take(4)).fold(0) { r, c -> val v = Character.digit(c, 36); (if (v > 9) r * 100 + v else r * 10 + v) % 97 } == 1
    }

    /** What [number] could be, each with whether its check digit is right. */
    fun check(number: String): List<Pair<String, Boolean>> {
        val t = number.filterNot { it.isWhitespace() || it == '-' }.uppercase()
        if (t.length < 2) return emptyList()
        if (t.length == 10 && t.dropLast(1).all { it.isDigit() } && (t.last().isDigit() || t.last() == 'X')) {
            return listOf("ISBN-10" to (isbn10(t.dropLast(1)) == t.last()))
        }
        if (t.take(2).all { it in 'A'..'Z' }) return listOf("IBAN" to iban(t))
        if (!t.all { it.isDigit() }) return emptyList()
        val body = t.dropLast(1)
        val last = t.last() - '0'
        return buildList {
            if (t.length == 13 && (t.startsWith("978") || t.startsWith("979"))) add("ISBN-13" to (ean(body) == last))
            else if (t.length in listOf(8, 12, 13, 14)) add(mapOf(8 to "EAN-8", 12 to "UPC-A", 13 to "EAN-13", 14 to "GTIN-14").getValue(t.length) to (ean(body) == last))
            if (t.length == 15) add("IMEI" to (luhn(body) == last))
            if (t.length in 12..19 && t.length != 15 || t.length == 15 && t[0] == '3') add("Payment card" to (luhn(body) == last))
        }
    }
}
