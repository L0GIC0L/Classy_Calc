package com.l0gic0l.casiocalc.math.tools

import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

/** Notes, pitches and note lengths. Notes are counted as MIDI does, with middle C at 60. */
object Music {
    private val names = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

    /** The pitch of [note] in hertz, in equal temperament with the A above middle C at [a4]. */
    fun frequency(note: Double, a4: Double = 440.0): Double = a4 * 2.0.pow((note - 69) / 12)

    /** The note nearest to [hertz] and how far off it is, in hundredths of a semitone. */
    fun nearest(hertz: Double, a4: Double = 440.0): Pair<Int, Double> {
        val exact = 69 + 12 * log2(hertz / a4)
        val note = exact.roundToInt()
        return note to (exact - note) * 100
    }

    /** C4 for 60. */
    fun name(note: Int): String = names[note.mod(12)] + (note.floorDiv(12) - 1)

    fun isBlack(note: Int): Boolean = names[note.mod(12)].length > 1

    private val written = Regex("([A-Ga-g])([#♯b♭]?)(-?\\d+)?")

    /** Reads C#4, Bb3 or a (octave 4 when none is given). */
    fun parse(text: String): Int? {
        val (letter, sign, octave) = written.matchEntire(text.trim())?.destructured ?: return null
        val step = names.indexOf(letter.uppercase()) + when (sign) { "#", "♯" -> 1; "b", "♭" -> -1; else -> 0 }
        return (step + 12 * ((octave.ifEmpty { "4" }.toIntOrNull() ?: return null) + 1)).takeIf { it in 0..135 }
    }

    /** A chord as steps above its root. */
    enum class Chord(val label: String, val steps: List<Int>) {
        MAJOR("Major", listOf(0, 4, 7)), MINOR("Minor", listOf(0, 3, 7)), SEVENTH("7", listOf(0, 4, 7, 10)),
        MAJOR7("Maj 7", listOf(0, 4, 7, 11)), MINOR7("Min 7", listOf(0, 3, 7, 10)), DIMINISHED("Dim", listOf(0, 3, 6)),
        AUGMENTED("Aug", listOf(0, 4, 8)), SUS4("Sus 4", listOf(0, 5, 7)),
    }

    /** Note lengths as parts of a beat, a beat being a quarter note. */
    val lengths: List<Pair<String, Double>> = listOf(
        "Whole" to 4.0, "Half" to 2.0, "Dotted quarter" to 1.5, "Quarter" to 1.0, "Dotted eighth" to 0.75,
        "Quarter triplet" to 2.0 / 3, "Eighth" to 0.5, "Eighth triplet" to 1.0 / 3, "Sixteenth" to 0.25,
    )

    /** How long [beats] last at [bpm] beats a minute, in milliseconds. */
    fun milliseconds(beats: Double, bpm: Double): Double = beats * 60_000 / bpm
}
