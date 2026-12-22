package com.l0gic0l.casiocalc.math.tools

import kotlin.math.ceil

/** A restaurant bill with its tip, shared out. */
object Tips {
    enum class Rounding(val label: String) { CENT("To the cent"), SHARE("Each share up"), TOTAL("The total up") }

    /** [percent] is what the tip comes to after rounding. */
    class Split(val tip: Double, val total: Double, val each: Double, val percent: Double)

    /**
     * Adds [percent] to [bill], leaving out the [tax] in it, and splits it between [people]. Shares go up
     * to the next cent, so that together they are never short; [rounding] takes them to whole units.
     */
    fun split(bill: Double, tax: Double, percent: Double, people: Int, rounding: Rounding): Split {
        val base = bill - tax
        val exact = bill + base * percent / 100
        val total = when (rounding) {
            Rounding.CENT -> up(exact, 100.0)
            Rounding.SHARE -> up(exact / people, 1.0) * people
            Rounding.TOTAL -> up(exact, 1.0)
        }
        val tip = total - bill
        return Split(tip, total, up(total / people, 100.0), if (base > 0) tip / base * 100 else 0.0)
    }

    /** The next multiple of 1/[parts], without going up a step for a rounding error in the last digit. */
    private fun up(x: Double, parts: Double) = ceil(x * parts - 1e-6) / parts
}
