package com.l0gic0l.casiocalc.math.tools

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/** One stretch of a thermocouple's reference function: millivolts as a polynomial in °C, lowest power first. */
class Piece(val from: Double, val to: Double, private val coefficients: DoubleArray) {
    fun millivolts(t: Double): Double = coefficients.foldRight(0.0) { c, sum -> sum * t + c }
}

/** Thermocouples by letter, with the ITS-90 reference functions of NIST Monograph 175 (NIST SRD 60). */
enum class Thermocouple(val materials: String, val use: String, private val pieces: List<Piece>) {
    K("Nickel-chromium and nickel", "The general-purpose one", listOf(
        Piece(-270.0, 0.0, doubleArrayOf(
            0.0, 0.039450128025, 2.3622373598e-05, -3.2858906784e-07, -4.9904828777e-09, -6.7509059173e-11,
            -5.7410327428e-13, -3.1088872894e-15, -1.0451609365e-17, -1.9889266878e-20, -1.6322697486e-23,
        )),
        Piece(0.0, 1372.0, doubleArrayOf(
            -0.017600413686, 0.038921204975, 1.8558770032e-05, -9.9457592874e-08, 3.1840945719e-10, -5.6072844889e-13,
            5.6075059059e-16, -3.2020720003e-19, 9.7151147152e-23, -1.2104721275e-26,
        )),
    )),
    J("Iron and copper-nickel", "Older plants; iron rusts above 550 °C", listOf(
        Piece(-210.0, 760.0, doubleArrayOf(
            0.0, 0.050381187815, 3.047583693e-05, -8.568106572e-08, 1.3228195295e-10, -1.7052958337e-13,
            2.0948090697e-16, -1.2538395336e-19, 1.5631725697e-23,
        )),
        Piece(760.0, 1200.0, doubleArrayOf(
            296.45625681, -1.4976127786, 0.0031787103924, -3.1847686701e-06, 1.5720819004e-09, -3.0691369056e-13,
        )),
    )),
    T("Copper and copper-nickel", "Cold and damp places", listOf(
        Piece(-270.0, 0.0, doubleArrayOf(
            0.0, 0.038748106364, 4.4194434347e-05, 1.1844323105e-07, 2.0032973554e-08, 9.0138019559e-10,
            2.2651156593e-11, 3.6071154205e-13, 3.8493939883e-15, 2.8213521925e-17, 1.4251594779e-19, 4.8768662286e-22,
            1.079553927e-24, 1.3945027062e-27, 7.9795153927e-31,
        )),
        Piece(0.0, 400.0, doubleArrayOf(
            0.0, 0.038748106364, 3.329222788e-05, 2.0618243404e-07, -2.1882256846e-09, 1.0996880928e-11,
            -3.0815758772e-14, 4.547913529e-17, -2.7512901673e-20,
        )),
    )),
    E("Nickel-chromium and copper-nickel", "The strongest signal", listOf(
        Piece(-270.0, 0.0, doubleArrayOf(
            0.0, 0.058665508708, 4.5410977124e-05, -7.7998048686e-07, -2.5800160843e-08, -5.9452583057e-10,
            -9.3214058667e-12, -1.0287605534e-13, -8.0370123621e-16, -4.3979497391e-18, -1.6414776355e-20,
            -3.9673619516e-23, -5.5827328721e-26, -3.4657842013e-29,
        )),
        Piece(0.0, 1000.0, doubleArrayOf(
            0.0, 0.05866550871, 4.5032275582e-05, 2.8908407212e-08, -3.3056896652e-10, 6.502440327e-13,
            -1.9197495504e-16, -1.2536600497e-18, 2.1489217569e-21, -1.4388041782e-24, 3.5960899481e-28,
        )),
    )),
    N("Nickel-chromium-silicon and nickel-silicon", "Steadier than K when hot", listOf(
        Piece(-270.0, 0.0, doubleArrayOf(
            0.0, 0.026159105962, 1.0957484228e-05, -9.3841111554e-08, -4.6412039759e-11, -2.6303357716e-12,
            -2.2653438003e-14, -7.6089300791e-17, -9.3419667835e-20,
        )),
        Piece(0.0, 1300.0, doubleArrayOf(
            0.0, 0.025929394601, 1.571014188e-05, 4.3825627237e-08, -2.5261169794e-10, 6.4311819339e-13,
            -1.0063471519e-15, 9.9745338992e-19, -6.0863245607e-22, 2.0849229339e-25, -3.0682196151e-29,
        )),
    )),
    R("Platinum with 13 % rhodium, and platinum", "Hot furnaces, laboratories", listOf(
        Piece(-50.0, 1064.18, doubleArrayOf(
            0.0, 0.00528961729765, 1.39166589782e-05, -2.38855693017e-08, 3.56916001063e-11, -4.62347666298e-14,
            5.00777441034e-17, -3.73105886191e-20, 1.57716482367e-23, -2.81038625251e-27,
        )),
        Piece(1064.18, 1664.5, doubleArrayOf(
            2.95157925316, -0.00252061251332, 1.59564501865e-05, -7.64085947576e-09, 2.05305291024e-12,
            -2.93359668173e-16,
        )),
        Piece(1664.5, 1768.1, doubleArrayOf(
            152.232118209, -0.268819888545, 0.000171280280471, -3.45895706453e-08, -9.34633971046e-15,
        )),
    )),
    S("Platinum with 10 % rhodium, and platinum", "Hot furnaces, standards", listOf(
        Piece(-50.0, 1064.18, doubleArrayOf(
            0.0, 0.00540313308631, 1.2593428974e-05, -2.32477968689e-08, 3.22028823036e-11, -3.31465196389e-14,
            2.55744251786e-17, -1.25068871393e-20, 2.71443176145e-24,
        )),
        Piece(1064.18, 1664.5, doubleArrayOf(
            1.32900444085, 0.00334509311344, 6.54805192818e-06, -1.64856259209e-09, 1.29989605174e-14,
        )),
        Piece(1664.5, 1768.1, doubleArrayOf(
            146.628232636, -0.258430516752, 0.000163693574641, -3.30439046987e-08, -9.43223690612e-15,
        )),
    )),
    B("Platinum with 30 % and with 6 % rhodium", "The hottest; no use below 250 °C", listOf(
        Piece(0.0, 630.615, doubleArrayOf(
            0.0, -0.00024650818346, 5.9040421171e-06, -1.3257931636e-09, 1.5668291901e-12, -1.694452924e-15,
            6.2990347094e-19,
        )),
        Piece(630.615, 1820.0, doubleArrayOf(
            -3.8938168621, 0.02857174747, -8.4885104785e-05, 1.5785280164e-07, -1.6835344864e-10, 1.1109794013e-13,
            -4.4515431033e-17, 9.8975640821e-21, -9.3791330289e-25,
        )),
    )),
    ;

    val low: Double get() = pieces.first().from
    val high: Double get() = pieces.last().to

    /** The voltage in mV with the measuring end at [t] °C and the other end at 0 °C; NaN outside the table. */
    fun millivolts(t: Double): Double {
        val piece = pieces.firstOrNull { t in it.from..it.to } ?: return Double.NaN
        // Type K has a small hump at the magnetic change of its nickel leg.
        val hump = if (this == K && t > 0) 0.1185976 * exp(-0.0001183432 * (t - 126.9686) * (t - 126.9686)) else 0.0
        return piece.millivolts(t) + hump
    }

    /** The temperature in °C that gives [mv] against 0 °C; NaN when none does. Type B only answers above 50 °C, where its voltage climbs. */
    fun celsius(mv: Double): Double {
        var a = if (this == B) 50.0 else low
        var b = high
        if (!(mv >= millivolts(a) && mv <= millivolts(b))) return Double.NaN
        repeat(60) {
            val m = (a + b) / 2
            if (millivolts(m) < mv) a = m else b = m
        }
        return (a + b) / 2
    }

    /** Microvolts per kelvin at [t] °C. */
    fun sensitivity(t: Double): Double {
        val a = (t - 0.01).coerceAtLeast(low)
        val b = (t + 0.01).coerceAtMost(high)
        return (millivolts(b) - millivolts(a)) / (b - a) * 1000
    }
}

/** Platinum resistance sensors to IEC 60751 (α = 0.00385), by the Callendar–Van Dusen equation. */
object PlatinumSensor {
    private const val A = 3.9083e-3
    private const val B = -5.775e-7
    private const val C = -4.183e-12
    const val LOW = -200.0
    const val HIGH = 850.0

    /** The resistance at [t] °C as a multiple of that at 0 °C. */
    private fun ratio(t: Double): Double = 1 + A * t + B * t * t + if (t < 0) C * (t - 100) * t * t * t else 0.0

    fun ohms(t: Double, r0: Double): Double = if (t in LOW..HIGH) r0 * ratio(t) else Double.NaN

    fun celsius(ohms: Double, r0: Double): Double {
        val x = ohms / r0
        if (!(x >= ratio(LOW) - 1e-12 && x <= ratio(HIGH) + 1e-12)) return Double.NaN
        // The quadratic is exact above 0 °C, and close enough below it for Newton's steps to finish the job.
        var t = (-A + sqrt(A * A - 4 * B * (1 - x))) / (2 * B)
        if (t < 0) repeat(12) { t -= (ratio(t) - x) / ((ratio(t + 1e-4) - ratio(t - 1e-4)) / 2e-4) }
        return t
    }

    /** The tolerance in kelvin of each accuracy class at [t] °C. */
    fun tolerances(t: Double): List<Pair<String, Double>> = abs(t).let { a ->
        listOf("AA" to 0.1 + 0.0017 * a, "A" to 0.15 + 0.002 * a, "B" to 0.3 + 0.005 * a, "C" to 0.6 + 0.01 * a)
    }
}

/** A thermistor (NTC) by its resistance [r25] at 25 °C and its constant [beta] in kelvin. */
class Thermistor(val r25: Double, val beta: Double) {
    fun ohms(t: Double): Double = r25 * exp(beta * (1 / (t + 273.15) - 1 / 298.15))
    fun celsius(ohms: Double): Double = 1 / (1 / 298.15 + ln(ohms / r25) / beta) - 273.15
}
