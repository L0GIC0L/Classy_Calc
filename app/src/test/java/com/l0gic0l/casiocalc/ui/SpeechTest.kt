package com.l0gic0l.casiocalc.ui

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.ui.convert.ConvertScreen
import com.l0gic0l.casiocalc.ui.graph.GraphViewScreen
import com.l0gic0l.casiocalc.ui.run.RunScreen
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What TalkBack finds where the app draws its maths itself, so that there is no text for it to read. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SpeechTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val vm by lazy {
        CalcViewModel(ApplicationProvider.getApplicationContext<Application>()).apply {
            clearHistory()
            updatePrefs { UiPrefs(dynamicColor = false) }
        }
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) { content() } }
        compose.waitForIdle()
    }

    private fun spoken(text: String) = compose.onAllNodes(hasContentDescription(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    private fun press(vararg keys: String) = keys.forEach { compose.onNode(hasText(it) and hasClickAction()).performClick() }

    private fun execute() {
        compose.onNodeWithContentDescription("Execute").performClick()
        // The answer comes from another thread and is handed over on this one.
        compose.waitUntil(10_000) { shadowOf(Looper.getMainLooper()).idle(); !vm.computing }
        compose.waitForIdle()
    }

    /** The line being typed is read as [text]; [announced]: by itself, without a finger on it. */
    private fun assertLine(text: String, announced: Boolean) {
        val line = compose.onNode(hasContentDescription("Input: ", substring = true)).fetchSemanticsNode().config
        assertEquals(listOf(text), line[SemanticsProperties.ContentDescription])
        assertEquals(if (announced) LiveRegionMode.Polite else null, line.getOrNull(SemanticsProperties.LiveRegion))
    }

    @Test fun anAnswerIsReadOutWhenItArrives() {
        show { RunScreen(vm, {}, {}) }
        assertLine("Input: empty", announced = false)
        press("1", "+", "2")
        assertLine("Input: 1+2", announced = false)
        execute()
        compose.onNodeWithContentDescription("1+2 = 3").assertHasClickAction()
        assertLine("1+2 = 3. Input: empty", announced = true)
        // Typing on ends the news.
        press("5")
        assertLine("Input: 5", announced = false)
    }

    @Test fun anErrorIsReadOutWithTheLineItCameFrom() {
        show { RunScreen(vm, {}, {}) }
        press("4", "÷", "0")
        execute()
        assertLine("Math ERROR. Input: 4÷0", announced = true)
    }

    @Test fun aGraphSaysWhatItShows() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("X²"), colorIndex = 0))
        vm.setGraphFunction(1, GraphFunction(GraphType.PARAM, row("2T"), row("T+1"), colorIndex = 1))
        vm.updateViewWindow(ViewWindow(xmin = -8.0, xmax = 8.0, ymin = -4.5, ymax = 8.0))
        show { GraphViewScreen(vm, {}) }
        compose.onNodeWithContentDescription("Graph of Y1 = X^2; Xt2 = 2T, Yt2 = T+1. X from −8 to 8, Y from −4.5 to 8").assertExists()
        // The card that follows the finger names its graph too.
        compose.onNodeWithText("Trace").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("X^2").assertExists()
    }

    @Test fun aConstantIsReadWithItsValue() {
        show { ConvertScreen(vm, {}, onUseInRun = {}) }
        compose.onNodeWithText("Constants").performClick()
        compose.waitForIdle()
        assertTrue(spoken("6.62607015"))
    }
}
