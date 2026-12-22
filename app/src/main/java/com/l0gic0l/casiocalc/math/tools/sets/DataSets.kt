package com.l0gic0l.casiocalc.math.tools.sets

import com.l0gic0l.casiocalc.math.tools.Dimension.*
import com.l0gic0l.casiocalc.math.tools.FormulaGroup
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import com.l0gic0l.casiocalc.math.tools.Preset
import com.l0gic0l.casiocalc.math.tools.product
import com.l0gic0l.casiocalc.math.tools.relation
import com.l0gic0l.casiocalc.math.tools.sum
import com.l0gic0l.casiocalc.math.tools.v
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt

private val transfer = FormulaSet(
    "transfer", "Transfer time",
    listOf(
        v("D", "Size", DATA, "GB"), v("R", "Speed", DATA_RATE, "Mbit/s", presets = listOf(Preset("USB 2", 480e6), Preset("USB 3", 5e9), Preset("Gigabit", 1e9), Preset("100 Mbit", 1e8))),
        v("η", "Part of it that is data", RATIO, "%", default = 1.0), v("t", "Time", TIME),
    ),
    listOf(product("t = D/(R·η)", "t", "D" to 1, "R" to -1, "η" to -1)),
    2, "MB is 1000 kB; for the 1024 kind pick MiB.",
)

private val storage = FormulaSet(
    "storage", "Recording size",
    listOf(
        v("f_s", "Samples per second", FREQUENCY, "Hz"), v("b", "Bits per sample", default = 16.0, presets = listOf(8, 12, 16, 24, 32).map { Preset("$it", it.toDouble()) }), v("n", "Channels", default = 1.0),
        v("R", "Data rate", DATA_RATE), v("t", "Time", TIME), v("D", "Size", DATA),
    ),
    listOf(product("R = f_s·b·n", "R", "f_s" to 1, "b" to 1, "n" to 1), product("D = R·t", "D", "R" to 1, "t" to 1)),
    2,
)

private val bauds = listOf(9600, 19200, 38400, 57600, 115200, 921600).map { Preset("$it", it.toDouble()) }

private val serial = FormulaSet(
    "serial", "Serial port speed",
    listOf(
        v("B", "Baud rate", DATA_RATE, "bit/s", presets = bauds), v("d", "Data bits", default = 8.0), v("p", "Parity bits", default = 0.0), v("s", "Stop bits", default = 1.0),
        v("F", "Bits in a frame"), v("t_c", "Time for one character", TIME), v("n", "Characters"), v("t", "Time for them all", TIME),
    ),
    listOf(
        sum("F = 1 + d + p + s", "F", "d" to 1, "p" to 1, "s" to 1, constant = 1.0),
        product("t_c = F/B", "t_c", "F" to 1, "B" to -1),
        product("t = n·t_c", "t", "n" to 1, "t_c" to 1),
    ),
    1, "The 1 is the start bit. 8N1 makes ten bits for every eight sent.",
)

private val divisor = FormulaSet(
    "divisor", "Baud rate divisor",
    listOf(
        v("f", "Clock", FREQUENCY, "MHz"), v("B", "Baud rate wanted", DATA_RATE, "bit/s", presets = bauds), v("k", "Oversampling", default = 16.0, presets = listOf(Preset("×8", 8.0), Preset("×16", 16.0))),
        v("N", "Exact divisor"), v("N_r", "Nearest whole divisor"), v("B_r", "Baud rate you get", DATA_RATE, "bit/s"), v("e", "Error", RATIO, "%"),
    ),
    listOf(
        product("N = f/(k·B)", "N", "f" to 1, "k" to -1, "B" to -1),
        relation("N_r = N rounded", setOf("N"), "N_r" to { x -> maxOf(1.0, round(x("N"))) }),
        relation("B_r = f/(k·N_r)", setOf("f", "k", "N_r"), "B_r" to { x -> x("f") / (x("k") * x("N_r")) }),
        relation("e = B_r/B − 1", setOf("B_r", "B"), "e" to { x -> x("B_r") / x("B") - 1 }),
    ),
    2, "Keep the error within 2 %. An AVR's register takes the divisor less 1.",
)

private val timer = FormulaSet(
    "timer", "Timer and PWM",
    listOf(
        v("f_c", "Clock", FREQUENCY, "MHz"), v("P", "Prescaler", default = 1.0, presets = listOf(1, 8, 64, 256, 1024).map { Preset("$it", it.toDouble()) }), v("n", "Counts in a period"),
        v("f", "Frequency", FREQUENCY), v("T", "Period", TIME), v("t_c", "One count", TIME), v("b", "Resolution in bits"), v("D", "Duty cycle", RATIO, "%"), v("c", "Compare value"),
    ),
    listOf(
        product("f = f_c/(P·n)", "f", "f_c" to 1, "P" to -1, "n" to -1),
        product("T = 1/f", "T", "f" to -1),
        product("t_c = P/f_c", "t_c", "P" to 1, "f_c" to -1),
        relation("b = log₂ n", "b" to { x -> log2(x("n")) }, "n" to { x -> 2.0.pow(x("b")) }),
        product("c = D·n", "c", "D" to 1, "n" to 1),
    ),
    2, "Counting from 0, the top or reload value is n − 1.",
)

private val adc = FormulaSet(
    "adc", "ADC and DAC",
    listOf(
        v("b", "Bits", presets = listOf(8, 10, 12, 16, 24).map { Preset("$it", it.toDouble()) }), v("V_ref", "Full scale", VOLTAGE, presets = listOf(Preset("3.3 V", 3.3), Preset("5 V", 5.0), Preset("2.5 V", 2.5))),
        v("q", "One step", VOLTAGE), v("n", "Code"), v("V", "Voltage", VOLTAGE), v("SNR", "Best signal-to-noise", DECIBEL),
    ),
    listOf(
        relation("q = V_ref/2^b", "q" to { x -> x("V_ref") / 2.0.pow(x("b")) }, "V_ref" to { x -> x("q") * 2.0.pow(x("b")) }, "b" to { x -> log2(x("V_ref") / x("q")) }),
        product("V = n·q", "V", "n" to 1, "q" to 1),
        relation("SNR = 6.02·b + 1.76", "SNR" to { x -> 6.0206 * x("b") + 1.7609 }, "b" to { x -> (x("SNR") - 1.7609) / 6.0206 }),
    ),
    2, "Give the measured SNR (SINAD) alone to find the effective number of bits.",
)

private val sampling = FormulaSet(
    "sampling", "Sampling and aliasing",
    listOf(v("f_s", "Sampling rate", FREQUENCY), v("f_N", "Nyquist frequency", FREQUENCY), v("f", "Signal frequency", FREQUENCY), v("f_a", "Frequency you will see", FREQUENCY)),
    listOf(
        product("f_N = f_s/2", "f_N", "f_s" to 1, k = 0.5),
        relation("f_a = |f − f_s·round(f/f_s)|", setOf("f", "f_s"), "f_a" to { x -> abs(x("f") - x("f_s") * round(x("f") / x("f_s"))) }),
    ),
    1, "Above the Nyquist frequency a signal folds back and looks like a lower one.",
)

private val display = FormulaSet(
    "display", "Screen size and sharpness",
    listOf(
        v("w", "Pixels across"), v("h", "Pixels down"), v("d", "Diagonal", LENGTH, "in"), v("n", "Pixels along the diagonal"), v("ppi", "Pixels per inch"),
        v("p", "Pixel pitch", LENGTH, "mm", metricOnly = true), v("W", "Width", LENGTH, "cm"), v("H", "Height", LENGTH, "cm"), v("MP", "Megapixels"),
    ),
    listOf(
        relation("n = √(w² + h²)", setOf("w", "h"), "n" to { x -> sqrt(x("w") * x("w") + x("h") * x("h")) }),
        product("p = d/n", "p", "d" to 1, "n" to -1),
        product("ppi = 1 in/p", "ppi", "p" to -1, k = 0.0254),
        product("W = w·p", "W", "w" to 1, "p" to 1),
        product("H = h·p", "H", "h" to 1, "p" to 1),
        product("MP = w·h/10⁶", "MP", "w" to 1, "h" to 1, k = 1e-6),
    ),
    3,
)

private val video = FormulaSet(
    "video", "Video data rate",
    listOf(
        v("w", "Pixels across"), v("h", "Pixels down"), v("fps", "Frames per second", FREQUENCY, "Hz"), v("b", "Bits per pixel", default = 24.0), v("R", "Uncompressed", DATA_RATE),
        v("c", "Compressed by a factor of", default = 200.0), v("R_c", "Compressed", DATA_RATE), v("t", "Length", TIME, "min"), v("D", "File size", DATA),
    ),
    listOf(
        product("R = w·h·fps·b", "R", "w" to 1, "h" to 1, "fps" to 1, "b" to 1),
        product("R_c = R/c", "R_c", "R" to 1, "c" to -1),
        product("D = R_c·t", "D", "R_c" to 1, "t" to 1),
    ),
    3,
)

val dataTiming = FormulaGroup("datatiming", "Data & timing", listOf(transfer, storage, serial, divisor, timer, adc, sampling, display, video))
