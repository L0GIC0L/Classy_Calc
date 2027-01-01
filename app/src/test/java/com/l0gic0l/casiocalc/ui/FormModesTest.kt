package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.conic.ConicScreen
import com.l0gic0l.casiocalc.ui.convert.ConvertScreen
import com.l0gic0l.casiocalc.ui.financial.FinancialScreen
import com.l0gic0l.casiocalc.ui.form.FormInput
import com.l0gic0l.casiocalc.ui.form.FormResult
import com.l0gic0l.casiocalc.ui.form.FormStore
import com.l0gic0l.casiocalc.ui.form.FormTab
import com.l0gic0l.casiocalc.ui.form.Line
import com.l0gic0l.casiocalc.ui.form.item
import com.l0gic0l.casiocalc.ui.form.runForm
import com.l0gic0l.casiocalc.ui.form.tiles
import com.l0gic0l.casiocalc.ui.inequality.InequalityScreen
import com.l0gic0l.casiocalc.ui.stat.DistributionScreen
import com.l0gic0l.casiocalc.ui.stat.StatTestScreen
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import com.l0gic0l.casiocalc.ui.triangle.TriangleScreen
import com.l0gic0l.casiocalc.ui.vector.VectorScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The form-style modes: typing into cells, Solve buttons, results, and their screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class FormModesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val vm by lazy {
        CalcViewModel(ApplicationProvider.getApplicationContext<Application>()).apply { updatePrefs { UiPrefs(dynamicColor = false) } }
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) { content() } }
        compose.waitForIdle()
    }

    private fun shot(name: String) = compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")

    private fun spoken(text: String) = compose.onAllNodes(hasContentDescription(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    private fun num(key: String) = (vm.formValues[key] as Value.Num).z.re.toDouble()

    private fun set(key: String, x: Long) {
        vm.formValues[key] = Value.of(x)
    }

    @Test fun tvmSolveWritesTheAnswerIntoItsCell() {
        set("fin.n", 360); set("fin.rate", 6); set("fin.pv", 100000); set("fin.fv", 0)
        show { FinancialScreen(vm, {}) }
        // PMT is the unknown to begin with.
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(-599.5505251527569, num("fin.pmt"), 1e-9)
        assertTrue(spoken("PMT = −599.5505252"))
        shot("financial")
        // Solving n from the payment gives back 360 (n is changed first, so the solve must set it).
        vm.formValues["fin.n"] = Value.of(1)
        compose.onNodeWithText("n").performScrollTo().performClick()
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(360.0, num("fin.n"), 1e-9)
        assertTrue(spoken("n = 360"))
    }

    @Test fun typingIntoCellsMovesToTheNextOne() {
        show { TriangleScreen(vm, {}) }
        compose.onNodeWithContentDescription("Side a: empty").assert(hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("3").performClick()
        compose.onNodeWithContentDescription("Execute").performClick()
        compose.onNodeWithText("4").performClick()
        compose.onNodeWithContentDescription("Execute").performClick()
        compose.onNodeWithText("5").performClick()
        compose.onNodeWithContentDescription("Execute").performClick()
        compose.waitForIdle()
        assertEquals(3.0, num("tri.a"), 0.0)
        assertEquals(4.0, num("tri.b"), 0.0)
        assertEquals(5.0, num("tri.c"), 0.0)
        // EXE on an empty optional cell leaves it empty and moves on.
        compose.onNodeWithContentDescription("Execute").performClick()
        compose.waitForIdle()
        assertNull(vm.formValues["tri.A"])
        compose.onNodeWithContentDescription("Close editor").performClick()
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("C = 90"))
        assertTrue(spoken("Area = 6"))
    }

    @Config(qualifiers = "w411dp-h1500dp-xxhdpi")
    @Test fun ambiguousTriangle() {
        set("tri.a", 6); set("tri.b", 10); set("tri.A", 30)
        show { TriangleScreen(vm, {}) }
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("B = 56.44269024"))
        assertTrue(spoken("B = 123.5573098"))
        shot("triangle")
    }

    @Config(qualifiers = "w411dp-h1100dp-xxhdpi")
    @Test fun distribution() {
        show { DistributionScreen(vm, {}) }
        compose.onNodeWithText("CD").performClick()
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("p = 0.6826894921"))
        shot("distribution")
        compose.onNodeWithText("Inverse").performClick()
        compose.onNodeWithText("Central").performClick()
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("x₂ = 1.959963985"))
    }

    /** The chart above the Distribution form shades what is worked out, and says so to TalkBack. */
    @Test fun distributionCharts() {
        fun case(name: String, kind: Int, fn: Int, tail: Int, expected: String) {
            vm.formChoices["dist.kind"] = kind
            vm.formChoices["dist.fn"] = fn
            vm.formChoices["dist.tail"] = tail
            compose.waitForIdle()
            assertTrue("$name: $expected", spoken(expected))
            compose.onRoot().captureRoboImage("build/qa/chart_$name.png")
        }
        show { DistributionScreen(vm, {}) }
        case("normal_cd", 0, 1, 0, "Normal distribution: curve with the area from −1 to 1 highlighted")
        case("normal_pd", 0, 0, 0, "Normal distribution: curve with x = 0 marked")
        case("t_central", 1, 2, 2, "Student-t distribution: curve with the area from −2.228 to 2.228 highlighted")
        case("chi_right", 2, 2, 1, "χ² distribution: curve with the area from 3.94 up highlighted")
        case("binomial_pd", 4, 0, 0, "Binomial distribution: bars with x = 0 marked")
        case("binomial_cd", 4, 1, 0, "Binomial distribution: bars with the area from −1 to 1 highlighted")
        case("poisson_inverse", 5, 2, 0, "Poisson distribution: bars with the area up to 6 highlighted")
    }

    @Config(qualifiers = "w411dp-h1300dp-xxhdpi")
    @Test fun statTestFromAList() {
        vm.memory.setList(1, Value.Lst(listOf(5.2, 4.8, 5.5, 5.1, 4.9, 5.3, 5.0, 5.4).map { Complex.approx(it) }))
        vm.formChoices["st.test"] = 4 // 1-Sample t
        vm.formChoices["st.data"] = 1 // List
        vm.formValues["st.mu0"] = Value.of(5)
        show { StatTestScreen(vm, {}) }
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("x̄ = 5.15"))
        assertTrue(spoken("df = 7"))
        shot("stat_test")
        // A list field follows later changes to the list.
        vm.memory.setList(1, Value.Lst(listOf(1.0, 2.0, 3.0).map { Complex.of(it.toLong()) }))
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("x̄ = 2"))
    }

    @Test fun inequalityKeepsExactBounds() {
        vm.formValues["ineq.b"] = Value.of(0)
        show { InequalityScreen(vm, {}) }
        compose.onNodeWithText("< 0").performClick()
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("−√2 < x < √2"))
        shot("inequality")
    }

    @Config(qualifiers = "w411dp-h1900dp-xxhdpi")
    @Test fun conics() {
        show { ConicScreen(vm, {}) }
        assertTrue(spoken("Ellipse, drawn to scale"))
        assertTrue(spoken("Foci = (1+√5, −2)"))
        shot("conic")
        vm.formChoices["conic.shape"] = 3
        compose.waitForIdle()
        assertTrue(spoken("Hyperbola, drawn to scale"))
        assertTrue(spoken("(x − 1)² / 9 − (y − 2)² / 4 = 1"))
        assertTrue(spoken("Multiplied out = 4x² − 9y² − 8x + 36y − 68 = 0"))
        shot("conic_hyperbola")
        vm.formChoices["conic.shape"] = 4
        compose.waitForIdle()
        assertTrue(spoken("(y − 2)² = 4(x − 1)"))
        assertTrue(spoken("Directrix = x = 0"))
        compose.onRoot().captureRoboImage("build/qa/conic_parabola.png")
        // A radius of nothing is no circle.
        vm.formChoices["conic.shape"] = 1
        set("conic.r", 0)
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("r must not be 0", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Config(qualifiers = "w411dp-h1100dp-xxhdpi")
    @Test fun vector() {
        show { VectorScreen(vm, {}) }
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("A · B = 32"))
        shot("vector")
    }

    @Config(qualifiers = "w411dp-h1100dp-xxhdpi")
    @Test fun convertUnitsAndConstants() {
        vm.formChoices["conv.category"] = 6 // Temperature, from °C
        vm.formValues["conv.value"] = Value.of(100)
        var usedInRun = false
        show { ConvertScreen(vm, {}, onUseInRun = { usedInRun = true }) }
        assertTrue(spoken("°F = 212"))
        assertTrue(spoken("K = 373.15"))
        shot("convert")
        compose.onNodeWithText("Constants").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/qa/constants.png")
        compose.onNodeWithText("Planck constant").performClick()
        compose.waitForIdle()
        assertTrue(usedInRun)
        assertEquals("6.62607015E~34", RowText.structural(vm.runInput.row).replace("−", "~"))
        assertEquals(6.62607015e-34, (vm.evaluateCell(vm.runInput.row).getOrThrow() as Value.Num).z.re.toDouble(), 1e-45)
    }

    @Config(qualifiers = "w411dp-h1300dp-xxhdpi")
    @Test fun otherFinancialTabs() {
        set("fin.rate", 6); set("fin.pv", 100000)
        vm.formValues["fin.pmt"] = Value.of(Complex.approx(-599.5505251527569))
        vm.formValues["fin.cf.rate"] = Value.of(10)
        vm.formRows["fin.cf.cash"] = row("[~1000,300,400,500,200]")
        show { FinancialScreen(vm, {}) }
        compose.onNodeWithText("Cash flow").performScrollTo().performClick()
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("NPV = 115.5658766"))
        assertTrue(spoken("IRR = 15.32213788"))
        compose.onNodeWithText("Amortization").performScrollTo().performClick()
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("BAL = 98771.98829"))
        assertTrue(spoken("INT = −500"))
        compose.onNodeWithText("Days").performScrollTo().performClick()
        compose.waitForIdle()
        // Both dates start as today; the result updates without a button.
        compose.onRoot().captureRoboImage("build/qa/days.png")
        assertTrue(spoken("Days = 0"))
    }

    @Config(qualifiers = "w411dp-h1300dp-xxhdpi")
    @Test fun chiSquareTwoWayFromAMatrix() {
        vm.memory.setMatrix('A', Value.Mat(2, 2, listOf(10, 20, 20, 10).map { Complex.of(it.toLong()) }))
        vm.formChoices["st.test"] = 8 // χ² 2-way
        show { StatTestScreen(vm, {}) }
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("χ² = 6.666666667"))
        assertTrue(spoken("p = 9.823274508"))
        compose.onRoot().captureRoboImage("build/qa/chi2way.png")
    }

    @Config(qualifiers = "w411dp-h1900dp-xhdpi")
    @Test fun anovaFromThreeLists() {
        val groups = listOf(listOf(6, 8, 4, 5, 3, 4), listOf(8, 12, 9, 11, 6, 8), listOf(13, 9, 11, 8, 7, 12))
        groups.forEachIndexed { i, g -> vm.memory.setList(i + 1, Value.Lst(g.map { Complex.of(it.toLong()) })) }
        vm.formChoices["st.test"] = 10 // ANOVA
        show { StatTestScreen(vm, {}) }
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("F = 9.264705882"))
        assertTrue(spoken("p = 2.398777329"))
        assertTrue(spoken("SS₁ = 84"))
        assertTrue(spoken("Means = {5,9,10}"))
        assertTrue(spoken("Means of the groups: 5, 9, 10. Mean of all values: 8"))
        shot("anova")
        // With two groups the third list is left out.
        compose.onNodeWithText("2").performScrollTo().performClick()
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("F = 12"))
    }

    /** The first year of Excel's DDB example, and the second one with another factor. */
    @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    @Test fun depreciation() {
        set("fin.dep.cost", 2400); set("fin.dep.salvage", 300); set("fin.dep.life", 10)
        show { FinancialScreen(vm, {}) }
        compose.onNodeWithText("Depreciation").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Declining").performScrollTo().performClick()
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("Loss = 480"))
        assertTrue(spoken("Worth = 1920"))
        shot("depreciation")
        set("fin.dep.year", 11)
        compose.waitForIdle()
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("the year must be from 1 to 10", substring = true).assertExists()
    }

    /** The example of Excel's PRICE function, and back from the price to the yield. */
    @Config(qualifiers = "w411dp-h2000dp-xhdpi")
    @Test fun bond() {
        vm.formValues["fin.bond.from"] = Value.of(java.time.LocalDate.of(2008, 2, 15).toEpochDay())
        vm.formValues["fin.bond.to"] = Value.of(java.time.LocalDate.of(2017, 11, 15).toEpochDay())
        vm.formValues["fin.bond.cpn"] = Value.of(Complex.approx(5.75))
        vm.formValues["fin.bond.yld"] = Value.of(Complex.approx(6.5))
        show { FinancialScreen(vm, {}) }
        compose.onNodeWithText("Bond").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("PRC = 94.63436162"))
        assertTrue(spoken("INT = 1.4375"))
        assertTrue(spoken("Coupons = 20"))
        assertEquals(94.63436162132218, num("fin.bond.prc"), 1e-9)
        shot("bond")
        compose.onNodeWithText("Yield").performScrollTo().performClick()
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(6.5, num("fin.bond.yld"), 1e-9)
    }

    /** What is no number is an error, not a crash. */
    @Test fun anOverflowIsAnError() {
        val store = object : FormStore {
            override fun value(key: String): Value? = null
            override fun row(key: String) = null
            override fun choice(key: String): Int? = null
            override fun evaluate(row: MathRow) = Value.of(0)
            override val settings = Settings()
        }
        fun run(line: Line) = runForm(FormTab("Test", compute = { FormResult(listOf(line)) }), FormInput(store))
        for (x in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            for (line in listOf(item("x", x), tiles(item("x", 1.0), item("y", x)), Line.Parts(listOf("x = ", Value.of(Complex.approx(x)))))) {
                assertEquals("Math ERROR: overflow", run(line).message)
            }
        }
        assertNull(run(item("x", 1e300)).message)
    }

    /** Answers so large that their chart has gaps or cannot be drawn at all still come out. */
    @Config(qualifiers = "w411dp-h2000dp-xhdpi")
    @Test fun hugeAnswersDoNotStopTheCharts() {
        set("fin.n", 100000); set("fin.rate", 1200); set("fin.pv", 1000)
        show { FinancialScreen(vm, {}) }
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("PMT = −1000"))
        vm.formValues["fin.bond.yld"] = Value.of(Complex.approx(-199.5))
        compose.onNodeWithText("Bond").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("Coupons = 20"))
        // Below −100 % for each half-year there is no price.
        vm.formValues["fin.bond.yld"] = Value.of(Complex.approx(-201.0))
        compose.waitForIdle()
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("the yield is too low", substring = true).assertExists()
        vm.formRows["fin.cf.cash"] = row("[~1000,300,400,500,200]"); set("fin.cf.rate", -99)
        compose.onNodeWithText("Cash flow").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Calculate").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("IRR = 15.32213788"))
    }

    /** A bond that has not been filled in runs from today for ten years. */
    @Config(qualifiers = "w411dp-h2000dp-xhdpi")
    @Test fun aNewBondWorks() {
        show { FinancialScreen(vm, {}) }
        compose.onNodeWithText("Bond").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Solve").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(spoken("PRC = 100"))
        assertTrue(spoken("Coupons = 20"))
    }

    @Test fun inputsAreSavedBetweenLaunches() {
        vm.formValues["fin.rate"] = Value.of(7)
        vm.formRows["fin.cf.cash"] = row("[~100,110]")
        vm.formChoices["fin.begin"] = 1
        vm.scheduleSave()
        Thread.sleep(600)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(600))
        Thread.sleep(200)
        val again = CalcViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertEquals(Value.of(7), again.formValues["fin.rate"])
        assertEquals(1, again.formChoices["fin.begin"])
        assertEquals(RowText.structural(row("[~100,110]")), RowText.structural(again.formRows["fin.cf.cash"]!!))
    }
}
