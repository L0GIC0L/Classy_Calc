package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.convert.ConvertScreen
import com.l0gic0l.casiocalc.ui.financial.FinancialScreen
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
