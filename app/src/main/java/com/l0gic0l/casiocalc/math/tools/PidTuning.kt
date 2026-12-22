package com.l0gic0l.casiocalc.math.tools

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Controller settings: u = K_c·(e + ∫e dt/T_i − T_d·dy/dt). An infinite [ti] leaves the integral out. */
data class PidGains(val kc: Double, val ti: Double = Double.POSITIVE_INFINITY, val td: Double = 0.0) {
    val ki: Double get() = kc / ti
    val kd: Double get() = kc * td
}

/** A process as a step test shows it: gain [k], dead time [theta] and time constant [tau]. */
class Process(val k: Double, val theta: Double, val tau: Double)

/** Rules that turn a step test into controller settings. */
enum class TuningRule(val label: String, val note: String, val gains: (Process) -> PidGains) {
    LAMBDA("Lambda PI", "Smooth, hardly any overshoot", { p -> lambda(p, max(p.tau, 3 * p.theta)) }),
    SIMC("SIMC PI", "Skogestad: quick, and still steady", { p -> PidGains(p.tau / (p.k * 2 * p.theta), min(p.tau, 8 * p.theta)) }),
    AMIGO("AMIGO PID", "Åström and Hägglund: made for robust loops", { p ->
        PidGains(
            (0.2 + 0.45 * p.tau / p.theta) / p.k,
            p.theta * (0.4 * p.theta + 0.8 * p.tau) / (p.theta + 0.1 * p.tau),
            0.5 * p.theta * p.tau / (0.3 * p.theta + p.tau),
        )
    }),
    COHEN_COON("Cohen–Coon PID", "Fast, for long dead times", { p ->
        val r = p.theta / p.tau
        PidGains((4.0 / 3 + r / 4) / (p.k * r), p.theta * (32 + 6 * r) / (13 + 8 * r), 4 * p.theta / (11 + 2 * r))
    }),
    ZN_PID("Ziegler–Nichols PID", "The classic: fast, with a lot of overshoot", { p -> PidGains(1.2 * p.tau / (p.k * p.theta), 2 * p.theta, p.theta / 2) }),
    ZN_PI("Ziegler–Nichols PI", "The classic, without derivative action", { p -> PidGains(0.9 * p.tau / (p.k * p.theta), p.theta / 0.3) });

    companion object {
        /** Lambda tuning: the closed loop takes about 4·[lambda] to settle. */
        fun lambda(p: Process, lambda: Double) = PidGains(p.tau / (p.k * (lambda + p.theta)), p.tau)
    }
}

/** Rules for the other test: turn up the gain until the loop just keeps swinging, at [ku] with period [pu]. */
object CriticalGain {
    fun table(ku: Double, pu: Double): List<Pair<String, PidGains>> = listOf(
        "Ziegler–Nichols P" to PidGains(ku / 2),
        "Ziegler–Nichols PI" to PidGains(0.45 * ku, pu / 1.2),
        "Ziegler–Nichols PID" to PidGains(0.6 * ku, pu / 2, pu / 8),
        "Tyreus–Luyben PI" to PidGains(ku / 3.2, 2.2 * pu),
        "Tyreus–Luyben PID" to PidGains(ku / 2.2, 2.2 * pu, pu / 6.3),
    )
}

/** The loop's answer to a step of 1 in the setpoint, worked out step by step. */
class LoopResponse(process: Process, gains: PidGains) {
    val dt: Double
    val output: DoubleArray
    val control: DoubleArray

    init {
        val steps = 20_000
        dt = 14 * (process.theta + process.tau) / steps
        output = DoubleArray(steps + 1)
        control = DoubleArray(steps + 1)
        val delay = Math.round(process.theta / dt).toInt()
        var y = 0.0
        var integral = 0.0
        var last = 0.0
        // The derivative works on the measurement through a filter, as controllers do, so a step in the setpoint gives no kick.
        val filter = gains.td / 10
        var slope = 0.0
        for (i in 0..steps) {
            output[i] = y
            val error = 1 - y
            slope = if (gains.td == 0.0) 0.0 else (filter * slope + (y - last)) / (filter + dt)
            last = y
            control[i] = gains.kc * (error + integral - gains.td * slope)
            integral += error * dt / gains.ti
            val u = if (i >= delay) control[i - delay] else 0.0
            // Exact for an input held over the step, so a short time constant cannot upset it.
            y = process.k * u + (y - process.k * u) * Math.exp(-dt / process.tau)
        }
    }

    val span: Double get() = dt * (output.size - 1)
    private val settledAt: Int = output.indexOfLast { abs(it - 1) > 0.02 } + 1

    /** False when the swings grow, or it has not come to rest within the time simulated. */
    val settles: Boolean get() = settledAt < output.size - output.size / 20 && output.all { it.isFinite() }

    /** How far past the setpoint it goes, as a fraction of the step. */
    val overshoot: Double get() = max(0.0, output.max() - 1)

    /** When it stays within 2 % of the setpoint. */
    val settlingTime: Double get() = settledAt * dt

    /** From 10 % to 90 % of the way. */
    val riseTime: Double get() = (output.indexOfFirst { it >= 0.9 } - output.indexOfFirst { it >= 0.1 }) * dt
}
