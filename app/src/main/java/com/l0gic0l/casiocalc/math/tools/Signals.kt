package com.l0gic0l.casiocalc.math.tools

import kotlin.math.sqrt

/** The standard signals an instrument sends its reading as. */
enum class Signal(val label: String, val unit: String, val low: Double, val high: Double) {
    MA_4_20("4–20 mA", "mA", 4.0, 20.0),
    MA_0_20("0–20 mA", "mA", 0.0, 20.0),
    MA_10_50("10–50 mA", "mA", 10.0, 50.0),
    V_1_5("1–5 V", "V", 1.0, 5.0),
    V_0_5("0–5 V", "V", 0.0, 5.0),
    V_0_10("0–10 V", "V", 0.0, 10.0),
    V_10_10("±10 V", "V", -10.0, 10.0),
    PSI_3_15("3–15 psi", "psi", 3.0, 15.0),
    BAR_02_1("0.2–1 bar", "bar", 0.2, 1.0);

    /** Where [x] lies between the ends: 0 at [low], 1 at [high]. */
    fun fraction(x: Double): Double = (x - low) / (high - low)
    fun at(fraction: Double): Double = low + fraction * (high - low)

    /** What a 4–20 mA loop outside its range means (NAMUR NE 43), or null inside it. */
    fun remark(x: Double): String? = when {
        this != MA_4_20 || x in 4.0..20.0 -> if (fraction(x) in 0.0..1.0) null else "Outside the range"
        x <= 3.6 -> "Fault: 3.6 mA or less (NAMUR NE 43)"
        x < 3.8 -> "Below what a working transmitter sends (NAMUR NE 43)"
        x < 4.0 -> "Under range, but still a reading (NAMUR NE 43)"
        x <= 20.5 -> "Over range, but still a reading (NAMUR NE 43)"
        x < 21.0 -> "Above what a working transmitter sends (NAMUR NE 43)"
        else -> "Fault: 21 mA or more (NAMUR NE 43)"
    }
}

/** An instrument's range in its own units, from [zero] to [full]; [root] when the signal follows the square root of the reading. */
class SignalScale(val zero: Double, val full: Double, val root: Boolean) {
    /** The reading for a signal at [fraction] of its range, and the other way round. A root needs a positive one. */
    fun reading(fraction: Double): Double = zero + (if (root) fraction * fraction else fraction) * (full - zero)
    fun fraction(reading: Double): Double = ((reading - zero) / (full - zero)).let { if (root) sqrt(it) else it }
}
