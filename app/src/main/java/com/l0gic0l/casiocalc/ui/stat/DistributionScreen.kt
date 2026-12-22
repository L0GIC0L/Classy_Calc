package com.l0gic0l.casiocalc.ui.stat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.l0gic0l.casiocalc.math.num.BigRational
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Distributions
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.form.tiles
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sqrt

private enum class Dist(val label: String, val continuous: Boolean, val symmetric: Boolean = false) {
    NORMAL("Normal", true, true), T("Student-t", true, true), CHI("χ²", true), F("F", true),
    BINOMIAL("Binomial", false), POISSON("Poisson", false), GEOMETRIC("Geometric", false), HYPER("Hypergeometric", false),
}

private val KIND = FormChoice("dist.kind", "Distribution", Dist.entries.map { it.label })
private val FN = FormChoice("dist.fn", "Function", listOf("PD", "CD", "Inverse"))
private val TAIL2 = FormChoice("dist.tail", "Tail", listOf("Left", "Right"))
private val TAIL3 = FormChoice("dist.tail", "Tail", listOf("Left", "Right", "Central"))

private fun f(key: String, label: String, description: String, default: Double, hint: String, group: String? = null) =
    FormField("dist.$key", label, description, Value.of(Real.of(BigRational.parseDecimal(default.toString()))), hint = hint, group = group)

private const val PARAMETERS = "Parameters"

private val X = f("x", "x", "x — data value", 0.0, "data value")
private val LOWER = f("lower", "Lower", "Lower bound", -1.0, "lower bound")
private val UPPER = f("upper", "Upper", "Upper bound", 1.0, "upper bound")
private val AREA = f("area", "Area", "Area — cumulative probability", 0.95, "probability")
private val SIGMA = f("sigma", "σ", "σ — standard deviation", 1.0, "standard deviation", PARAMETERS)
private val MU = f("mu", "μ", "μ — mean", 0.0, "mean", PARAMETERS)
private val DF = f("df", "df", "df — degrees of freedom", 10.0, "degrees of freedom", PARAMETERS)
private val NDF = f("ndf", "n:df", "n:df — numerator degrees of freedom", 5.0, "numerator df", PARAMETERS)
private val DDF = f("ddf", "d:df", "d:df — denominator degrees of freedom", 10.0, "denominator df", PARAMETERS)
private val TRIALS = f("trials", "Numtrial", "Number of trials", 10.0, "number of trials", PARAMETERS)
private val P = f("p", "p", "p — probability of success", 0.5, "chance of success", PARAMETERS)
private val LAMBDA = f("lambda", "μ", "μ — mean number of events", 3.0, "mean number of events", PARAMETERS)
private val DRAWN = f("drawn", "n", "n — number of items drawn", 5.0, "items drawn", PARAMETERS)
private val SUCCESSES = f("successes", "M", "M — successes in the population", 10.0, "successes in population", PARAMETERS)
private val POPULATION = f("population", "N", "N — population size", 50.0, "population size", PARAMETERS)

private fun dist(input: FormInput) = Dist.entries[input.choice(KIND)]

private fun parameters(d: Dist) = when (d) {
    Dist.NORMAL -> listOf(SIGMA, MU)
    Dist.T, Dist.CHI -> listOf(DF)
    Dist.F -> listOf(NDF, DDF)
    Dist.BINOMIAL -> listOf(TRIALS, P)
    Dist.POISSON -> listOf(LAMBDA)
    Dist.GEOMETRIC -> listOf(P)
    Dist.HYPER -> listOf(DRAWN, SUCCESSES, POPULATION)
}

private fun pd(d: Dist, x: Double, i: FormInput): Double = when (d) {
    Dist.NORMAL -> Distributions.normPdf(x, i.num(SIGMA), i.num(MU))
    Dist.T -> Distributions.tPdf(x, i.num(DF))
    Dist.CHI -> Distributions.chiPdf(x, i.num(DF))
    Dist.F -> Distributions.fPdf(x, i.num(NDF), i.num(DDF))
    Dist.BINOMIAL -> Distributions.binomPdf(x, i.num(TRIALS), i.num(P))
    Dist.POISSON -> Distributions.poissonPdf(x, i.num(LAMBDA))
    Dist.GEOMETRIC -> Distributions.geoPdf(x, i.num(P))
    Dist.HYPER -> Distributions.hyperPdf(x, i.num(DRAWN), i.num(SUCCESSES), i.num(POPULATION))
}

private fun cd(d: Dist, lo: Double, hi: Double, i: FormInput): Double = when (d) {
    Dist.NORMAL -> Distributions.normCdf(lo, hi, i.num(SIGMA), i.num(MU))
    Dist.T -> Distributions.tCdf(lo, hi, i.num(DF))
    Dist.CHI -> Distributions.chiCdf(lo, hi, i.num(DF))
    Dist.F -> Distributions.fCdf(lo, hi, i.num(NDF), i.num(DDF))
    Dist.BINOMIAL -> Distributions.binomCdf(lo, hi, i.num(TRIALS), i.num(P))
    Dist.POISSON -> Distributions.poissonCdf(lo, hi, i.num(LAMBDA))
    Dist.GEOMETRIC -> Distributions.geoCdf(lo, hi, i.num(P))
    Dist.HYPER -> Distributions.hyperCdf(lo, hi, i.num(DRAWN), i.num(SUCCESSES), i.num(POPULATION))
}

/** The x whose lower-tail area is [p]. */
private fun inverse(d: Dist, p: Double, i: FormInput): Double = when (d) {
    Dist.NORMAL -> Distributions.invNorm(p, i.num(SIGMA), i.num(MU))
    Dist.T -> Distributions.invT(p, i.num(DF))
    Dist.CHI -> Distributions.invChi(p, i.num(DF))
    Dist.F -> Distributions.invF(p, i.num(NDF), i.num(DDF))
    Dist.BINOMIAL -> Distributions.invBinom(p, i.num(TRIALS), i.num(P))
    Dist.POISSON -> Distributions.invPoisson(p, i.num(LAMBDA))
    Dist.GEOMETRIC -> Distributions.invGeo(p, i.num(P))
    Dist.HYPER -> Distributions.invHyper(p, i.num(DRAWN), i.num(SUCCESSES), i.num(POPULATION))
}

/** The plotted range: most of the probability, as whole numbers for a discrete distribution. */
private fun range(d: Dist, i: FormInput): Pair<Double, Double> {
    // Mean ± 5 standard deviations of a discrete distribution, within its support, 4 to 100 bars.
    fun bars(min: Double, max: Double, mean: Double, sd: Double): Pair<Double, Double> {
        var a = maxOf(min, floor(mean - 5 * sd))
        var b = minOf(max, ceil(mean + 5 * sd))
        if (b - a < 4) {
            a = maxOf(min, a - 2); b = minOf(max, a + 4)
        }
        if (b - a > 100) {
            a = maxOf(min, floor(mean - 50)); b = a + 100
        }
        return a to b
    }
    return when (d) {
        Dist.NORMAL -> (i.num(MU) - 4 * i.num(SIGMA)) to (i.num(MU) + 4 * i.num(SIGMA))
        Dist.T -> Distributions.invT(0.99, i.num(DF)).coerceIn(4.0, 8.0).let { -it to it }
        Dist.CHI -> 0.0 to maxOf(Distributions.invChi(0.995, i.num(DF)), 1.0)
        Dist.F -> 0.0 to Distributions.invF(0.99, i.num(NDF), i.num(DDF)).coerceIn(2.0, 12.0)
        Dist.BINOMIAL -> {
            val n = i.whole(TRIALS)
            val p = i.num(P)
            bars(0.0, n, n * p, sqrt(n * p * (1 - p)))
        }
        Dist.POISSON -> i.num(LAMBDA).let { bars(0.0, Double.MAX_VALUE, it, sqrt(it)) }
        Dist.GEOMETRIC -> i.num(P).let { p -> bars(1.0, Double.MAX_VALUE, 1 / p, sqrt(1 - p) / p) }
        Dist.HYPER -> {
            val n = i.whole(DRAWN)
            val m = i.whole(SUCCESSES)
            val pop = i.whole(POPULATION)
            val q = m / pop
            bars(maxOf(0.0, n + m - pop), minOf(n, m), n * q, sqrt(n * q * (1 - q) * (pop - n) / maxOf(pop - 1, 1.0)))
        }
    }
}

/** What the chart above the form shows for the current inputs; null when they are not valid yet. */
private fun plot(input: FormInput): DistributionPlot? = runCatching {
    val d = dist(input)
    var (from, to) = range(d, input)
    val support = from
    var shadeFrom: Double? = null
    var shadeTo: Double? = null
    var point: Double? = null
    when (input.choice(FN)) {
        0 -> point = input.num(X)
        1 -> {
            shadeFrom = input.num(LOWER)
            shadeTo = input.num(UPPER)
        }
        else -> {
            val area = input.num(AREA)
            val tail = if (d.continuous) input.choice(if (d.symmetric) TAIL3 else TAIL2) else 0
            when (tail) {
                0 -> {
                    shadeFrom = Double.NEGATIVE_INFINITY; shadeTo = inverse(d, area, input)
                }
                1 -> {
                    shadeFrom = inverse(d, 1 - area, input); shadeTo = Double.POSITIVE_INFINITY
                }
                else -> {
                    shadeFrom = inverse(d, (1 - area) / 2, input); shadeTo = inverse(d, (1 + area) / 2, input)
                }
            }
        }
    }
    // A bound just outside the usual view is brought into it; one far away is left at the edge.
    val span = to - from
    for (b in listOfNotNull(point, shadeFrom, shadeTo).filter { it.isFinite() }) {
        if (b < from && from - b <= span) from = if (d.continuous) b - span * 0.05 else maxOf(support, floor(b))
        if (b > to && b - to <= span) to = if (d.continuous) b + span * 0.05 else ceil(b)
    }
    if (!d.continuous && to - from > 120) to = from + 120
    DistributionPlot("${d.label} distribution", !d.continuous, from, to, { x -> pd(d, x, input) }, shadeFrom, shadeTo, point)
}.getOrNull()

private val tab = FormTab(
    title = "Distribution",
    header = { input -> plot(input)?.let { DistributionChart(it) } },
    choices = { input ->
        val d = dist(input)
        listOfNotNull(KIND, FN, if (input.choice(FN) == 2 && d.continuous) (if (d.symmetric) TAIL3 else TAIL2) else null)
    },
    fields = { input ->
        val d = dist(input)
        when (input.choice(FN)) {
            0 -> listOf(X)
            1 -> listOf(LOWER, UPPER)
            else -> listOf(AREA)
        } + parameters(d)
    },
    note = { input -> if (input.choice(FN) == 1) "For no bound on one side, use a large number such as 1E99." else null },
    compute = { input ->
        val d = dist(input)
        when (input.choice(FN)) {
            0 -> FormResult(listOf(tiles(item("p", pd(d, input.num(X), input), if (d.continuous) "density at x" else "P(X = x)"))))
            1 -> FormResult(listOf(tiles(item("p", cd(d, input.num(LOWER), input.num(UPPER), input), "P(Lower ≤ X ≤ Upper)"))))
            else -> {
                val area = input.num(AREA)
                if (!d.continuous) FormResult(listOf(tiles(item("x", inverse(d, area, input), "smallest with P(X ≤ x) ≥ Area"))))
                else when (input.choice(if (d.symmetric) TAIL3 else TAIL2)) {
                    0 -> FormResult(listOf(tiles(item("x", inverse(d, area, input), "P(X ≤ x) = Area"))))
                    1 -> FormResult(listOf(tiles(item("x", inverse(d, 1 - area, input), "P(X ≥ x) = Area"))))
                    else -> FormResult(
                        listOf(tiles(item("x₁", inverse(d, (1 - area) / 2, input), "lower"), item("x₂", inverse(d, (1 + area) / 2, input), "upper"))),
                    )
                }
            }
        }
    },
)

/** Probability distributions as a form, like the fx-991EX's Distribution mode and the CG50's DIST menu. */
@Composable
fun DistributionScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tab) }
    FormScreen(vm, "Distribution", tabs, onBack)
}
