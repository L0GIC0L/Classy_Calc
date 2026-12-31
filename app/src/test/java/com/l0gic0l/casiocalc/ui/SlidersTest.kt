package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.graph.GraphViewScreen
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SlidersTest {
    @get:Rule val compose = createComposeRule()

    private val vm by lazy {
        CalcViewModel(ApplicationProvider.getApplicationContext<Application>()).apply {
            updateSettings { it.copy(angle = AngleUnit.RAD) }
            for (i in graphFunctions.indices) setGraphFunction(i, GraphFunction(colorIndex = i % 6))
            updateViewWindow(ViewWindow(xmin = -6.0, xmax = 6.0, ymin = -10.0, ymax = 10.0))
        }
    }

    private fun show(theme: ThemeMode = ThemeMode.LIGHT) {
        compose.setContent { CasioCalcTheme(mode = theme, dynamicColor = false) { GraphViewScreen(vm, {}) } }
        compose.waitForIdle()
    }

    private fun number(letter: String) = (vm.memory.getVar(letter) as Value.Num).z.re.toDouble()
    private fun slide(letter: String, to: Float) {
        compose.onNodeWithContentDescription(letter).performSemanticsAction(SemanticsActions.SetProgress) { it(to) }
        compose.waitForIdle()
    }

    @Test fun withoutLettersThereIsNothingToSlide() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("X²"), colorIndex = 0))
        show()
        compose.onNodeWithText("Sliders").assertDoesNotExist()
    }

    @Test fun aSliderMovesTheLetterAndTheResult() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("X-A"), colorIndex = 0))
        vm.memory.setVar("A", Value.of(1))
        show()
        compose.onNodeWithText("G-Solv").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Root").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("X=1 ", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Sliders").performClick()
        compose.waitForIdle()
        slide("A", 3.02f)
        assertEquals(3.0, number("A"), 0.0)
        compose.waitUntil(10_000) { compose.onAllNodesWithText("X=3 ", substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun aLetterMovesByItself() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("AX²"), colorIndex = 0))
        vm.memory.setVar("A", Value.of(1))
        show()
        compose.onNodeWithText("Sliders").performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Move A by itself").performClick()
        compose.mainClock.advanceTimeBy(1500)
        val then = number("A")
        assertTrue("$then", then > 2 && then < 4)
        compose.onNodeWithContentDescription("Stop A").performClick()
        compose.mainClock.advanceTimeBy(100)
        val stopped = number("A")
        assertNotEquals(1.0, stopped, 0.1)
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(stopped, number("A"), 0.0)
    }

    private fun waves() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("A*sin(BX)+C"), colorIndex = 0))
        vm.setGraphFunction(1, GraphFunction(GraphType.Y, row("{frac:X²|A}-C"), colorIndex = 1))
        listOf("A" to 3L, "B" to 2L, "C" to -4L).forEach { (l, v) -> vm.memory.setVar(l, Value.of(v)) }
    }

    @Test fun light() {
        waves()
        show()
        compose.onNodeWithText("Sliders").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/graph_sliders.png")
    }

    @Config(qualifiers = "w841dp-h411dp-xxhdpi")
    @Test fun landscapeDark() {
        waves()
        show(ThemeMode.DARK)
        compose.onNodeWithText("Sliders").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/graph_sliders_landscape.png")
    }
}
