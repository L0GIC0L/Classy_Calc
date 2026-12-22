package com.l0gic0l.casiocalc.math.numeric

import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.dimError
import com.l0gic0l.casiocalc.math.mathError
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Distributions.chiCdf
import com.l0gic0l.casiocalc.math.numeric.Distributions.fCdf
import com.l0gic0l.casiocalc.math.numeric.Distributions.phi
import com.l0gic0l.casiocalc.math.numeric.Distributions.tCdf
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sqrt

/** Hypothesis tests and confidence intervals from the CG50's STAT TEST and INTR menus. */
object Inference {
    /** The alternative hypothesis: the parameter differs from, is below or is above the null value. */
    enum class Tail(val symbol: String) { NE("≠"), LT("<"), GT(">") }

    /** Summary of one sample; [sd] is the sample standard deviation sx, null when not known. */
    class Sample(val mean: Double, val sd: Double?, val n: Double) {
        init {
            if (n < 1) argError("n must be at least 1")
        }

        companion object {
            fun of(data: List<Double>, freq: List<Double>? = null): Sample {
                val s = Stats.oneVar(data, freq)
                return Sample(s.mean, s.sampleSd.takeIf { !it.isNaN() }, s.n)
            }
        }
    }

    /** One labelled number (or list or matrix) in a result. */
    class Row(val label: String, val value: Value)

    private fun row(label: String, x: Double) = Row(label, Value.of(Complex.approx(x)))

    private fun sampleRows(s: Sample, suffix: String = ""): List<Row> =
        listOfNotNull(row("x̄$suffix", s.mean), s.sd?.let { row("sx$suffix", it) }, row("n$suffix", s.n))

    private fun pNormal(z: Double, tail: Tail) = when (tail) {
        Tail.NE -> 2 * phi(-abs(z))
        Tail.LT -> phi(z)
        Tail.GT -> phi(-z)
    }

    private fun pT(t: Double, df: Double, tail: Tail) = when (tail) {
        Tail.NE -> 2 * tCdf(abs(t), Double.POSITIVE_INFINITY, df)
        Tail.LT -> tCdf(Double.NEGATIVE_INFINITY, t, df)
        Tail.GT -> tCdf(t, Double.POSITIVE_INFINITY, df)
    }

    private fun sdOf(s: Sample): Double = s.sd ?: argError("sx is needed")

    private fun positive(x: Double, name: String) {
        if (!(x > 0)) argError("$name must be positive")
    }

    private fun proportion(x: Double, n: Double) {
        if (n < 1 || n != floor(n)) argError("n must be a whole number")
        if (x < 0 || x > n || x != floor(x)) argError("x must be a whole number from 0 to n")
    }

    // ---- Tests ---------------------------------------------------------------------------------

    fun zTest1(mu0: Double, sigma: Double, s: Sample, tail: Tail): List<Row> {
        positive(sigma, "σ")
        val z = (s.mean - mu0) / (sigma / sqrt(s.n))
        return listOf(row("z", z), row("p", pNormal(z, tail))) + sampleRows(s)
    }

    fun zTest2(sigma1: Double, sigma2: Double, s1: Sample, s2: Sample, tail: Tail): List<Row> {
        positive(sigma1, "σ₁"); positive(sigma2, "σ₂")
        val z = (s1.mean - s2.mean) / sqrt(sigma1 * sigma1 / s1.n + sigma2 * sigma2 / s2.n)
        return listOf(row("z", z), row("p", pNormal(z, tail))) + sampleRows(s1, "₁") + sampleRows(s2, "₂")
    }

    fun propZTest1(p0: Double, x: Double, n: Double, tail: Tail): List<Row> {
        if (!(p0 > 0 && p0 < 1)) argError("p₀ must be between 0 and 1")
        proportion(x, n)
        val pHat = x / n
        val z = (pHat - p0) / sqrt(p0 * (1 - p0) / n)
        return listOf(row("z", z), row("p", pNormal(z, tail)), row("p̂", pHat), row("n", n))
    }

    fun propZTest2(x1: Double, n1: Double, x2: Double, n2: Double, tail: Tail): List<Row> {
        proportion(x1, n1); proportion(x2, n2)
        val p1 = x1 / n1
        val p2 = x2 / n2
        val pooled = (x1 + x2) / (n1 + n2)
        val se = sqrt(pooled * (1 - pooled) * (1 / n1 + 1 / n2))
        if (se == 0.0) mathError("both samples are all successes or all failures")
        val z = (p1 - p2) / se
        return listOf(row("z", z), row("p", pNormal(z, tail)), row("p̂₁", p1), row("p̂₂", p2), row("p̂", pooled), row("n₁", n1), row("n₂", n2))
    }

    fun tTest1(mu0: Double, s: Sample, tail: Tail): List<Row> {
        val sd = sdOf(s)
        if (s.n < 2) argError("n must be at least 2")
        positive(sd, "sx")
        val df = s.n - 1
        val t = (s.mean - mu0) / (sd / sqrt(s.n))
        return listOf(row("t", t), row("p", pT(t, df, tail)), row("df", df)) + sampleRows(s)
    }

    /** Degrees of freedom and standard error for two samples, pooled or by Welch's approximation. */
    private class TwoSample(val df: Double, val se: Double, val sp: Double?)

    private fun twoSample(s1: Sample, s2: Sample, pooled: Boolean): TwoSample {
        val a = sdOf(s1)
        val b = sdOf(s2)
        if (s1.n < 2 || s2.n < 2) argError("each n must be at least 2")
        return if (pooled) {
            val df = s1.n + s2.n - 2
            val sp = sqrt(((s1.n - 1) * a * a + (s2.n - 1) * b * b) / df)
            TwoSample(df, sp * sqrt(1 / s1.n + 1 / s2.n), sp)
        } else {
            val v1 = a * a / s1.n
            val v2 = b * b / s2.n
            val df = (v1 + v2) * (v1 + v2) / (v1 * v1 / (s1.n - 1) + v2 * v2 / (s2.n - 1))
            TwoSample(df, sqrt(v1 + v2), null)
        }
    }

    fun tTest2(s1: Sample, s2: Sample, pooled: Boolean, tail: Tail): List<Row> {
        val two = twoSample(s1, s2, pooled)
        if (two.se == 0.0) mathError("both standard deviations are 0")
        val t = (s1.mean - s2.mean) / two.se
        return listOf(row("t", t), row("p", pT(t, two.df, tail)), row("df", two.df)) +
            sampleRows(s1, "₁") + sampleRows(s2, "₂") + listOfNotNull(two.sp?.let { row("sp", it) })
    }

    fun fTest2(s1: Sample, s2: Sample, tail: Tail): List<Row> {
        val a = sdOf(s1)
        val b = sdOf(s2)
        if (s1.n < 2 || s2.n < 2) argError("each n must be at least 2")
        positive(b, "sx₂")
        val f = a * a / (b * b)
        val d1 = s1.n - 1
        val d2 = s2.n - 1
        val lower = fCdf(0.0, f, d1, d2)
        val upper = fCdf(f, Double.POSITIVE_INFINITY, d1, d2)
        val p = when (tail) {
            Tail.NE -> minOf(1.0, 2 * minOf(lower, upper))
            Tail.LT -> lower
            Tail.GT -> upper
        }
        return listOf(row("F", f), row("p", p), row("df₁", d1), row("df₂", d2)) + sampleRows(s1, "₁") + sampleRows(s2, "₂")
    }

    /**
     * One-way analysis of variance: whether the means of [groups] differ by more than the spread inside the groups explains.
     * The sums of squares SS and mean squares MS are numbered 1 between the groups and 2 within them.
     */
    fun anova(groups: List<List<Double>>): List<Row> {
        if (groups.size < 2) argError("at least 2 groups are needed")
        if (groups.any { it.isEmpty() }) dimError("a group is empty")
        val n = groups.sumOf { it.size }
        if (n <= groups.size) argError("a group needs at least 2 values")
        val means = groups.map { it.average() }
        val mean = groups.sumOf { it.sum() } / n
        val between = groups.indices.sumOf { groups[it].size * (means[it] - mean).let { d -> d * d } }
        val within = groups.indices.sumOf { g -> groups[g].sumOf { x -> (x - means[g]).let { d -> d * d } } }
        if (within == 0.0) mathError("the values in each group are all equal")
        val df1 = groups.size - 1.0
        val df2 = n - groups.size.toDouble()
        val ms1 = between / df1
        val ms2 = within / df2
        val f = ms1 / ms2
        return listOf(
            row("F", f), row("p", fCdf(f, Double.POSITIVE_INFINITY, df1, df2)),
            row("df₁", df1), row("SS₁", between), row("MS₁", ms1),
            row("df₂", df2), row("SS₂", within), row("MS₂", ms2), row("sp", sqrt(ms2)),
            Row("Means", Value.Lst(means.map { Complex.approx(it) })),
        )
    }

    /** t test of the slope of y = a + bx (equivalently of the correlation ρ). */
    fun linRegTTest(xs: List<Double>, ys: List<Double>, freq: List<Double>?, tail: Tail): List<Row> {
        if (xs.size != ys.size) dimError("lists must be the same length")
        val reg = Stats.regression(Stats.RegType.LINEAR_ALT, xs, ys, freq)
        val w = freq ?: List(xs.size) { 1.0 }
        val n = w.sum()
        if (n < 3) argError("need at least 3 points")
        val (a, b) = reg.coefficients
        val sse = xs.indices.sumOf { w[it] * (ys[it] - (a + b * xs[it])).let { e -> e * e } }
        val df = n - 2
        val s = sqrt(sse / df)
        val r = reg.r ?: 0.0
        val t = if (abs(r) >= 1) (if (r > 0) Double.POSITIVE_INFINITY else Double.NEGATIVE_INFINITY) else r * sqrt(df / (1 - r * r))
        return listOf(
            row("t", t), row("p", pT(t, df, tail)), row("df", df),
            row("a", a), row("b", b), row("s", s), row("r", r), row("r²", r * r),
        )
    }

    /** χ² goodness of fit; Contrib lists each category's share of χ². */
    fun chiGof(observed: List<Double>, expected: List<Double>, df: Double): List<Row> {
        if (observed.size != expected.size) dimError("lists must be the same length")
        if (observed.isEmpty()) dimError("the lists are empty")
        if (df < 1 || df != floor(df)) argError("df must be a whole number")
        if (expected.any { it <= 0 }) argError("expected counts must be positive")
        val contrib = observed.indices.map { (observed[it] - expected[it]).let { d -> d * d } / expected[it] }
        val chi = contrib.sum()
        return listOf(
            row("χ²", chi), row("p", chiCdf(chi, Double.POSITIVE_INFINITY, df)), row("df", df),
            Row("Contrib", Value.Lst(contrib.map { Complex.approx(it) })),
        )
    }

    /** χ² test of independence on a table of observed counts. */
    fun chiTwoWay(observed: Value.Mat): List<Row> {
        if (observed.rows < 2 || observed.cols < 2) dimError("the matrix needs at least 2 rows and 2 columns")
        val o = observed.cells.map {
            if (!it.isReal) argError("counts must be real")
            it.re.toDouble().also { v -> if (v < 0) argError("counts must not be negative") }
        }
        val r = observed.rows
        val c = observed.cols
        val rowSums = (0 until r).map { i -> (0 until c).sumOf { j -> o[i * c + j] } }
        val colSums = (0 until c).map { j -> (0 until r).sumOf { i -> o[i * c + j] } }
        val total = rowSums.sum()
        val expected = List(r * c) { k -> rowSums[k / c] * colSums[k % c] / total }
        if (expected.any { !(it > 0) }) mathError("a row or column adds up to 0")
        val chi = expected.indices.sumOf { (o[it] - expected[it]).let { d -> d * d } / expected[it] }
        val df = ((r - 1) * (c - 1)).toDouble()
        return listOf(
            row("χ²", chi), row("p", chiCdf(chi, Double.POSITIVE_INFINITY, df)), row("df", df),
            Row("Expected", Value.Mat(r, c, expected.map { Complex.approx(it) })),
        )
    }

    // ---- Intervals -----------------------------------------------------------------------------

    /** Confidence level as a fraction; 95 is read as 95 %. */
    fun level(c: Double): Double {
        val f = if (c >= 1 && c < 100) c / 100 else c
        if (!(f > 0 && f < 1)) argError("C-Level must be between 0 and 1")
        return f
    }

    private fun zStar(c: Double) = Distributions.invNorm((1 + level(c)) / 2)
    private fun tStar(c: Double, df: Double) = Distributions.invT((1 + level(c)) / 2, df)

    private fun interval(centre: Double, margin: Double) = listOf(row("Left", centre - margin), row("Right", centre + margin), row("ME", margin))

    fun zInterval1(c: Double, sigma: Double, s: Sample): List<Row> {
        positive(sigma, "σ")
        return interval(s.mean, zStar(c) * sigma / sqrt(s.n)) + sampleRows(s)
    }

    fun zInterval2(c: Double, sigma1: Double, sigma2: Double, s1: Sample, s2: Sample): List<Row> {
        positive(sigma1, "σ₁"); positive(sigma2, "σ₂")
        val se = sqrt(sigma1 * sigma1 / s1.n + sigma2 * sigma2 / s2.n)
        return interval(s1.mean - s2.mean, zStar(c) * se) + sampleRows(s1, "₁") + sampleRows(s2, "₂")
    }

    fun propZInterval1(c: Double, x: Double, n: Double): List<Row> {
        proportion(x, n)
        val p = x / n
        return interval(p, zStar(c) * sqrt(p * (1 - p) / n)) + listOf(row("p̂", p), row("n", n))
    }

    fun propZInterval2(c: Double, x1: Double, n1: Double, x2: Double, n2: Double): List<Row> {
        proportion(x1, n1); proportion(x2, n2)
        val p1 = x1 / n1
        val p2 = x2 / n2
        val se = sqrt(p1 * (1 - p1) / n1 + p2 * (1 - p2) / n2)
        return interval(p1 - p2, zStar(c) * se) + listOf(row("p̂₁", p1), row("p̂₂", p2), row("n₁", n1), row("n₂", n2))
    }

    fun tInterval1(c: Double, s: Sample): List<Row> {
        val sd = sdOf(s)
        if (s.n < 2) argError("n must be at least 2")
        return interval(s.mean, tStar(c, s.n - 1) * sd / sqrt(s.n)) + listOf(row("df", s.n - 1)) + sampleRows(s)
    }

    fun tInterval2(c: Double, s1: Sample, s2: Sample, pooled: Boolean): List<Row> {
        val two = twoSample(s1, s2, pooled)
        return interval(s1.mean - s2.mean, tStar(c, two.df) * two.se) + listOf(row("df", two.df)) +
            sampleRows(s1, "₁") + sampleRows(s2, "₂") + listOfNotNull(two.sp?.let { row("sp", it) })
    }
}
