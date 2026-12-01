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

private enum class Dist(val label: String, val continuous: Boolean, val symmetric: Boolean = false) {
    NORMAL("Normal", true, true), T("Student-t", true, true), CHI("χ²", true), F("F", true),
    BINOMIAL("Binomial", false), POISSON("Poisson", false), GEOMETRIC("Geometric", false), HYPER("Hypergeometric", false),
}

private val KIND = FormChoice("dist.kind", "Distribution", Dist.entries.map { it.label })
private val FN = FormChoice("dist.fn", "Function", listOf("PD", "CD", "Inverse"))
private val TAIL2 = FormChoice("dist.tail", "Tail", listOf("Left", "Right"))
private val TAIL3 = FormChoice("dist.tail", "Tail", listOf("Left", "Right", "Central"))

private fun f(key: String, label: String, description: String, default: Double) =
    FormField("dist.$key", label, description, Value.of(Real.of(BigRational.parseDecimal(default.toString()))))

private val X = f("x", "x", "x — data value", 0.0)
private val LOWER = f("lower", "Lower", "Lower bound", -1.0)
private val UPPER = f("upper", "Upper", "Upper bound", 1.0)
private val AREA = f("area", "Area", "Area — cumulative probability", 0.95)
private val SIGMA = f("sigma", "σ", "σ — standard deviation", 1.0)
private val MU = f("mu", "μ", "μ — mean", 0.0)
private val DF = f("df", "df", "df — degrees of freedom", 10.0)
private val NDF = f("ndf", "n:df", "n:df — numerator degrees of freedom", 5.0)
private val DDF = f("ddf", "d:df", "d:df — denominator degrees of freedom", 10.0)
private val TRIALS = f("trials", "Numtrial", "Number of trials", 10.0)
private val P = f("p", "p", "p — probability of success", 0.5)
private val LAMBDA = f("lambda", "μ", "μ — mean number of events", 3.0)
private val DRAWN = f("drawn", "n", "n — number of items drawn", 5.0)
private val SUCCESSES = f("successes", "M", "M — successes in the population", 10.0)
private val POPULATION = f("population", "N", "N — population size", 50.0)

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

private val tab = FormTab(
    title = "Distribution",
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
    note = { input ->
        val d = dist(input)
        when (input.choice(FN)) {
            0 -> if (d.continuous) "PD is the probability density at x." else "PD is the probability that X = x."
            1 -> "CD is the probability that Lower ≤ X ≤ Upper. Use a large number such as 1E99 for no bound."
            else -> if (d.continuous) "Inverse finds x for the area in the chosen tail${if (d.symmetric) " (Central: the middle area)" else ""}."
            else "Inverse finds the smallest x with P(X ≤ x) ≥ Area."
        }
    },
    compute = { input ->
        val d = dist(input)
        when (input.choice(FN)) {
            0 -> FormResult(listOf(item("p", pd(d, input.num(X), input))))
            1 -> FormResult(listOf(item("p", cd(d, input.num(LOWER), input.num(UPPER), input))))
            else -> {
                val area = input.num(AREA)
                if (!d.continuous) FormResult(listOf(item("x", inverse(d, area, input))))
                else when (input.choice(if (d.symmetric) TAIL3 else TAIL2)) {
                    0 -> FormResult(listOf(item("x", inverse(d, area, input))))
                    1 -> FormResult(listOf(item("x", inverse(d, 1 - area, input))))
                    else -> FormResult(
                        listOf(item("x₁", inverse(d, (1 - area) / 2, input)), item("x₂", inverse(d, (1 + area) / 2, input))),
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
