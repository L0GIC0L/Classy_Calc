package com.l0gic0l.casiocalc.math.tools

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.Base64

/** Text written as numbers, Morse, Base64 and the like, and back again. */
object TextCodes {
    private val morse: Map<Char, String> = (
        "A .- B -... C -.-. D -.. E . F ..-. G --. H .... I .. J .--- K -.- L .-.. M -- N -. O --- P .--. Q --.- R .-. S ... T - " +
            "U ..- V ...- W .-- X -..- Y -.-- Z --.. 0 ----- 1 .---- 2 ..--- 3 ...-- 4 ....- 5 ..... 6 -.... 7 --... 8 ---.. 9 ----. " +
            ". .-.-.- , --..-- ? ..--.. ' .----. / -..-. ( -.--. ) -.--.- & .-... : ---... ; -.-.-. = -...- + .-.-. - -....- _ ..--.- \" .-..-. @ .--.-. ! -.-.--"
        ).split(' ').chunked(2).associate { (c, code) -> c[0] to code }
    private val fromMorse = morse.entries.associate { it.value to it.key }

    private val spelling = ("Alfa Bravo Charlie Delta Echo Foxtrot Golf Hotel India Juliett Kilo Lima Mike November Oscar Papa Quebec " +
        "Romeo Sierra Tango Uniform Victor Whiskey X-ray Yankee Zulu").split(' ')

    /** One way of writing text; [decode] returns null for text that is not written that way. */
    class Code(val name: String, val note: String, val encode: (String) -> String, val decode: ((String) -> String?)?)

    private fun bytes(text: String) = text.toByteArray(Charsets.UTF_8)

    /** Bytes as UTF-8 text, or null when they are not. */
    private fun text(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: java.nio.charset.CharacterCodingException) {
        null
    }

    /** Numbers in base [radix] between spaces or commas, as bytes of text. */
    private fun numbers(code: String, radix: Int): String? {
        val parts = code.trim().split(Regex("[\\s,]+")).filter { it.isNotEmpty() }
        val values = parts.map { it.toIntOrNull(radix)?.takeIf { v -> v in 0..255 } ?: return null }
        return if (values.isEmpty()) null else text(ByteArray(values.size) { values[it].toByte() })
    }

    private fun morseOf(text: String): String = text.uppercase().trim().split(Regex("\\s+")).joinToString(" / ") { word ->
        word.map { morse[it] ?: "?" }.joinToString(" ")
    }

    private fun fromMorse(code: String): String? {
        val t = code.trim().replace('·', '.').replace('•', '.').replace('−', '-').replace('–', '-').replace('_', '-')
        if (t.isEmpty() || !t.all { it in ".-/ \n" }) return null
        return t.split(Regex("\\s*/\\s*|\\s{3,}")).map { word ->
            word.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.map { fromMorse[it] ?: return null }.joinToString("")
        }.joinToString(" ")
    }

    private fun rot13(text: String) = text.map { c ->
        when (c) {
            in 'a'..'z' -> 'a' + (c - 'a' + 13) % 26
            in 'A'..'Z' -> 'A' + (c - 'A' + 13) % 26
            else -> c
        }
    }.joinToString("")

    val codes = listOf(
        Code("Hexadecimal", "UTF-8 bytes", { bytes(it).joinToString(" ") { b -> "%02X".format(b) } }, { Checksums.bytesOf(it)?.takeIf { b -> b.isNotEmpty() }?.let(::text) }),
        Code("Binary", "UTF-8 bytes", { bytes(it).joinToString(" ") { b -> (b.toInt() and 0xFF).toString(2).padStart(8, '0') } }) { code ->
            val digits = code.filterNot { it.isWhitespace() || it == ',' }
            if (digits.isEmpty() || digits.length % 8 != 0 || !digits.all { it == '0' || it == '1' }) null
            else text(digits.chunked(8).map { it.toInt(2).toByte() }.toByteArray())
        },
        Code("Decimal", "UTF-8 bytes", { bytes(it).joinToString(" ") { b -> (b.toInt() and 0xFF).toString() } }, { numbers(it, 10) }),
        Code("Unicode", "Code points", { t -> t.codePoints().toArray().joinToString(" ") { "U+%04X".format(it) } }) { code ->
            val points = Regex("U\\+([0-9A-Fa-f]{4,6})").findAll(code).map { it.groupValues[1].toInt(16) }.toList()
            if (points.isEmpty() || points.any { !Character.isValidCodePoint(it) }) null else points.joinToString("") { String(Character.toChars(it)) }
        },
        Code("Base64", "", { Base64.getEncoder().encodeToString(bytes(it)) }) { code ->
            try {
                Base64.getDecoder().decode(code.filterNot { it.isWhitespace() }).takeIf { it.isNotEmpty() }?.let(::text)
            } catch (_: IllegalArgumentException) {
                null
            }
        },
        Code("URL", "Percent encoding", { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }) { code ->
            try {
                if ('%' in code) URLDecoder.decode(code.replace("+", "%2B"), "UTF-8") else null
            } catch (_: IllegalArgumentException) {
                null
            }
        },
        Code("Morse", "/ between words", ::morseOf, ::fromMorse),
        Code("Spelling alphabet", "ICAO and NATO", { t -> t.uppercase().filter { !it.isWhitespace() }.map { c -> if (c in 'A'..'Z') spelling[c - 'A'] else c.toString() }.joinToString(" ") }, null),
        Code("ROT13", "Every letter 13 places on", ::rot13, ::rot13),
        Code("Backwards", "", { t -> StringBuilder(t).reverse().toString() }, null),
    )
}
