package com.l0gic0l.casiocalc.ui.stat

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.num.BigRational
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.math.numeric.Inference
import com.l0gic0l.casiocalc.math.numeric.Inference.Sample
import com.l0gic0l.casiocalc.math.numeric.Inference.Tail
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.form.FieldKind
import com.l0gic0l.casiocalc.ui.form.FormChoice
import com.l0gic0l.casiocalc.ui.form.FormField
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormScreen
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.Line

private enum class Test(val label: String, val samples: Int = 0, val hasData: Boolean = false) {
    Z1("1-Sample Z", 1, true), Z2("2-Sample Z", 2, true), PROP1("1-Prop Z"), PROP2("2-Prop Z"),
    T1("1-Sample t", 1, true), T2("2-Sample t", 2, true), F2("2-Sample F", 2, true),
    GOF("χ² GOF"), TWO_WAY("χ² 2-way"), LINREG("LinearReg t"),
}

private enum class Interval(val label: String, val test: Test) {
    Z1("1-Sample Z", Test.Z1), Z2("2-Sample Z", Test.Z2), PROP1("1-Prop Z", Test.PROP1),
    PROP2("2-Prop Z", Test.PROP2), T1("1-Sample t", Test.T1), T2("2-Sample t", Test.T2),
}

private val TEST = FormChoice("st.test", "Test", Test.entries.map { it.label })
private val INTERVAL = FormChoice("st.interval", "Interval", Interval.entries.map { it.label })
private val DATA = FormChoice("st.data", "Data", listOf("Summary", "List"))
private val POOLED = FormChoice("st.pooled", "Pooled variance", listOf("No", "Yes"))

private fun tail(symbol: String, null0: String) =
    FormChoice("st.tail", "Alternative", Tail.entries.map { "$symbol ${it.symbol} $null0" })

private fun tailChoice(t: Test) = when (t) {
    Test.Z1, Test.T1 -> tail("μ", "μ₀")
    Test.Z2, Test.T2 -> tail("μ₁", "μ₂")
    Test.PROP1 -> tail("p", "p₀")
    Test.PROP2 -> tail("p₁", "p₂")
    Test.F2 -> tail("σ₁", "σ₂")
    Test.LINREG -> tail("β", "0")
    else -> null
}

private fun num(key: String, label: String, description: String, default: Double, hint: String, group: String? = null) =
    FormField("st.$key", label, description, Value.of(Real.of(BigRational.parseDecimal(default.toString()))), hint = hint, group = group)

private fun listRow(n: Int) = MathRow(listOf(TokenNode(Tokens.list(n))))

private fun list(key: String, label: String, description: String, list: Int?, hint: String, optional: Boolean = false, group: String? = null) =
    FormField("st.$key", label, description, null, FieldKind.LIST, list?.let(::listRow), optional, hint, group)

private val MU0 = num("mu0", "μ₀", "μ₀ — mean under the null hypothesis", 0.0, "mean if H₀ is true")
private val P0 = num("p0", "p₀", "p₀ — proportion under the null hypothesis", 0.5, "proportion if H₀ is true")
private val LEVEL = num("level", "C-Level", "C-Level — confidence level", 0.95, "confidence level")
private val DF = num("df", "df", "df — degrees of freedom", 1.0, "degrees of freedom")
private val X = num("x", "x", "x — number of successes", 0.0, "successes")
private val N = num("n", "n", "n — sample size", 30.0, "sample size")
private val X1 = num("x1", "x₁", "x₁ — successes in sample 1", 0.0, "successes", "Sample 1")
private val N1P = num("np1", "n₁", "n₁ — size of sample 1", 30.0, "sample size", "Sample 1")
private val X2 = num("x2", "x₂", "x₂ — successes in sample 2", 0.0, "successes", "Sample 2")
private val N2P = num("np2", "n₂", "n₂ — size of sample 2", 30.0, "sample size", "Sample 2")
private val OBSERVED = list("observed", "Observed", "Observed counts: a list or List n", 1, "observed counts")
private val EXPECTED = list("expected", "Expected", "Expected counts: a list or List n", 2, "expected counts")
private val TABLE = FormField(
    "st.table", "Observed", "Observed counts: a matrix or Mat A", null, FieldKind.MATRIX,
    MathRow(listOf(TokenNode(Tokens.matrix('A')))), hint = "table of counts",
)
private val XLIST = list("xlist", "XList", "x values: a list or List n", 1, "x data")
private val YLIST = list("ylist", "YList", "y values: a list or List n", 2, "y data")
private val FREQ = list("freq", "Freq", "Frequencies (empty for 1 each)", null, "frequencies, optional", optional = true)

/** The inputs for sample [k] (1 or 2): summary statistics or a list, with σ when it is known. */
private class SampleFields(k: Int) {
    private val s = if (k == 1) "₁" else "₂"
    private val g = "Sample $k"
    val sigma = num("sigma$k", "σ$s", "σ$s — population standard deviation", 1.0, "population SD", g)
    val mean = num("mean$k", "x̄$s", "x̄$s — sample mean", 0.0, "sample mean", g)
    val sd = num("sd$k", "sx$s", "sx$s — sample standard deviation", 1.0, "sample SD", g)
    val n = num("n$k", "n$s", "n$s — sample size", 30.0, "sample size", g)
    val list = list("list$k", "List$s", "Data$s: a list or List n", k, "data", group = g)
    val freq = list("freq$k", "Freq$s", "Frequencies$s (empty for 1 each)", null, "frequencies, optional", optional = true, group = g)

    /** [sigmaKnown]: Z procedures, which use σ and need no sx; [needMean]: all but the F test. */
    fun fields(useList: Boolean, sigmaKnown: Boolean, needMean: Boolean = true): List<FormField> = buildList {
        if (sigmaKnown) add(sigma)
        if (useList) {
            add(list); add(freq)
        } else {
            if (needMean) add(mean)
            if (!sigmaKnown) add(sd)
            add(n)
        }
    }

    fun sample(input: FormInput, useList: Boolean, sigmaKnown: Boolean): Sample =
        if (useList) Sample.of(input.list(list), input.optList(freq))
        else Sample(input.optNum(mean) ?: 0.0, if (sigmaKnown) null else input.num(sd), input.whole(n))
}

private val S1 = SampleFields(1)
private val S2 = SampleFields(2)

// The one-sample procedures use the same names without a subscript.
private val ONE = object {
    val sigma = num("sigma1", "σ", "σ — population standard deviation", 1.0, "population SD")
    val mean = num("mean1", "x̄", "x̄ — sample mean", 0.0, "sample mean")
    val sd = num("sd1", "sx", "sx — sample standard deviation", 1.0, "sample SD")
    val n = num("n1", "n", "n — sample size", 30.0, "sample size")
    val list = list("list1", "List", "Data: a list or List n", 1, "data")
    val freq = list("freq1", "Freq", "Frequencies (empty for 1 each)", null, "frequencies, optional", optional = true)

    fun fields(useList: Boolean, sigmaKnown: Boolean) = buildList {
        if (sigmaKnown) add(sigma)
        if (useList) {
            add(list); add(freq)
        } else {
            add(mean)
            if (!sigmaKnown) add(sd)
            add(n)
        }
    }

    fun sample(input: FormInput, useList: Boolean, sigmaKnown: Boolean): Sample =
        if (useList) Sample.of(input.list(list), input.optList(freq))
        else Sample(input.num(mean), if (sigmaKnown) null else input.num(sd), input.whole(n))
}

private fun fieldsFor(t: Test, useList: Boolean, interval: Boolean): List<FormField> = when (t) {
    Test.Z1 -> (if (interval) emptyList() else listOf(MU0)) + ONE.fields(useList, sigmaKnown = true)
    Test.T1 -> (if (interval) emptyList() else listOf(MU0)) + ONE.fields(useList, sigmaKnown = false)
    Test.Z2 -> S1.fields(useList, true) + S2.fields(useList, true)
    Test.T2 -> S1.fields(useList, false) + S2.fields(useList, false)
    Test.F2 -> S1.fields(useList, false, needMean = false) + S2.fields(useList, false, needMean = false)
    Test.PROP1 -> (if (interval) emptyList() else listOf(P0)) + listOf(X, N)
    Test.PROP2 -> listOf(X1, N1P, X2, N2P)
    Test.GOF -> listOf(OBSERVED, EXPECTED, DF)
    Test.TWO_WAY -> listOf(TABLE)
    Test.LINREG -> listOf(XLIST, YLIST, FREQ)
}

private val captions = mapOf(
    "z" to "test statistic", "t" to "test statistic", "F" to "test statistic", "χ²" to "test statistic", "p" to "p-value",
    "Left" to "lower bound", "Right" to "upper bound", "ME" to "margin of error", "df" to "degrees of freedom",
    "x̄" to "sample mean", "sx" to "sample SD", "n" to "sample size", "p̂" to "sample proportion", "sp" to "pooled SD",
    "a" to "intercept", "b" to "slope", "s" to "standard error", "r" to "correlation", "r²" to "coefficient of determination",
    "Contrib" to "share of χ² by category", "Expected" to "expected counts",
)

/** The statistic and its p-value (or an interval's two ends) as large tiles, the rest as rows. */
private fun rows(r: List<Inference.Row>): FormResult {
    fun item(row: Inference.Row) = Line.Item(row.label, row.value, captions[row.label.trimEnd('₁', '₂')])
    return FormResult(listOf(Line.Tiles(r.take(2).map(::item))) + r.drop(2).map(::item))
}

private val tests = FormTab(
    title = "Tests",
    icon = Icons.AutoMirrored.Filled.FactCheck,
    choices = { input ->
        val t = Test.entries[input.choice(TEST)]
        listOfNotNull(TEST, DATA.takeIf { t.hasData }, tailChoice(t), POOLED.takeIf { t == Test.T2 })
    },
    fields = { input ->
        val t = Test.entries[input.choice(TEST)]
        fieldsFor(t, t.hasData && input.choice(DATA) == 1, interval = false)
    },
    note = { input ->
        when (Test.entries[input.choice(TEST)]) {
            Test.GOF -> "Contrib lists each category's share of χ²."
            Test.TWO_WAY -> "Edit the table of counts in Matrix mode, or type a matrix."
            Test.LINREG -> "Tests the slope b of y = a + bx."
            else -> "Lists come from Statistics, or type one using SHIFT ( ) for { }."
        }
    },
    compute = { input ->
        val t = Test.entries[input.choice(TEST)]
        val useList = t.hasData && input.choice(DATA) == 1
        val tail = tailChoice(t)?.let { Tail.entries[input.choice(it)] } ?: Tail.NE
        rows(
            when (t) {
                Test.Z1 -> Inference.zTest1(input.num(MU0), input.num(ONE.sigma), ONE.sample(input, useList, true), tail)
                Test.T1 -> Inference.tTest1(input.num(MU0), ONE.sample(input, useList, false), tail)
                Test.Z2 -> Inference.zTest2(input.num(S1.sigma), input.num(S2.sigma), S1.sample(input, useList, true), S2.sample(input, useList, true), tail)
                Test.T2 -> Inference.tTest2(S1.sample(input, useList, false), S2.sample(input, useList, false), input.choice(POOLED) == 1, tail)
                Test.F2 -> Inference.fTest2(S1.sample(input, useList, false), S2.sample(input, useList, false), tail)
                Test.PROP1 -> Inference.propZTest1(input.num(P0), input.num(X), input.num(N), tail)
                Test.PROP2 -> Inference.propZTest2(input.num(X1), input.num(N1P), input.num(X2), input.num(N2P), tail)
                Test.GOF -> Inference.chiGof(input.list(OBSERVED), input.list(EXPECTED), input.num(DF))
                Test.TWO_WAY -> Inference.chiTwoWay(input.matrix(TABLE))
                Test.LINREG -> Inference.linRegTTest(input.list(XLIST), input.list(YLIST), input.optList(FREQ), tail)
            },
        )
    },
)

private val intervals = FormTab(
    title = "Intervals",
    icon = Icons.Default.Straighten,
    choices = { input ->
        val t = Interval.entries[input.choice(INTERVAL)].test
        listOfNotNull(INTERVAL, DATA.takeIf { t.hasData }, POOLED.takeIf { t == Test.T2 })
    },
    fields = { input ->
        val t = Interval.entries[input.choice(INTERVAL)].test
        listOf(LEVEL) + fieldsFor(t, t.hasData && input.choice(DATA) == 1, interval = true)
    },
    note = { "Left and Right bound the interval; ME is the margin of error. A C-Level of 95 means 95 %." },
    compute = { input ->
        val t = Interval.entries[input.choice(INTERVAL)].test
        val useList = t.hasData && input.choice(DATA) == 1
        val c = input.num(LEVEL)
        rows(
            when (t) {
                Test.Z1 -> Inference.zInterval1(c, input.num(ONE.sigma), ONE.sample(input, useList, true))
                Test.T1 -> Inference.tInterval1(c, ONE.sample(input, useList, false))
                Test.Z2 -> Inference.zInterval2(c, input.num(S1.sigma), input.num(S2.sigma), S1.sample(input, useList, true), S2.sample(input, useList, true))
                Test.T2 -> Inference.tInterval2(c, S1.sample(input, useList, false), S2.sample(input, useList, false), input.choice(POOLED) == 1)
                Test.PROP1 -> Inference.propZInterval1(c, input.num(X), input.num(N))
                else -> Inference.propZInterval2(c, input.num(X1), input.num(N1P), input.num(X2), input.num(N2P))
            },
        )
    },
)

/** Hypothesis tests and confidence intervals, the CG50's STAT TEST and INTR menus as a form. */
@Composable
fun StatTestScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val tabs = remember { listOf(tests, intervals) }
    FormScreen(vm, "Stat Tests", tabs, onBack)
}
